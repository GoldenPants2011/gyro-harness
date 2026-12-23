// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.harness.HMat
import com.dsh.gyroharness.harness.HarnessLog
import com.dsh.gyroharness.harness.HarnessParams
import com.dsh.gyroharness.harness.HarnessPhase
import com.dsh.gyroharness.harness.GyroHarnessSession
import java.nio.file.Files
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 陀螺台架：纯逻辑层测试（不碰 Android）。
 *
 * 覆盖：基准姿态构造、90°/350° 旋转积分、放平门控、偏置扣除、注入偏角、无传感器拒绝、落盘。
 */
class GyroHarnessTest {

    /** 喂数据的夹具：500 Hz 陀螺、20 ms 加速度/磁场，时间戳用纳秒单调递增。 */
    private class Rig(val s: GyroHarnessSession) {
        var tNs = 1_000_000_000L
        var accel = doubleArrayOf(0.0, 0.0, 9.80665)
        var mag = doubleArrayOf(0.0, 25.0, -40.0)

        fun feed(ms: Long, w: DoubleArray) {
            val end = tNs + ms * 1_000_000
            var nextA = tNs
            var nextM = tNs
            while (tNs < end) {
                if (tNs >= nextA) {
                    s.onAccel(tNs, accel[0], accel[1], accel[2]); nextA += 20_000_000
                }
                if (tNs >= nextM) {
                    s.onMag(tNs, mag[0], mag[1], mag[2]); nextM += 20_000_000
                }
                s.onGyro(tNs, w[0], w[1], w[2])
                tNs += 2_000_000
            }
        }

        fun press(): Boolean = s.press(tNs)
    }

    private fun flatAccel(tiltXDeg: Double = 0.0): DoubleArray {
        val a = Math.toRadians(tiltXDeg)
        return doubleArrayOf(9.80665 * sin(a), 0.0, 9.80665 * cos(a))
    }

    // ------------------------------------------------------------------ 数学

    @Test
    fun `水平朝北时基准姿态为单位阵`() {
        val r = HMat.attitudeFromAccelMag(flatAccel(), doubleArrayOf(0.0, 25.0, -40.0))!!
        assertEquals("东轴 = 设备 +X", 1.0, r[0][0], 1e-9)
        assertEquals("北轴 = 设备 +Y", 1.0, r[1][1], 1e-9)
        assertEquals("天顶 = 设备 +Z", 1.0, r[2][2], 1e-9)
        assertEquals(0.0, HMat.azimuthDeg(r), 1e-9)
        assertEquals(0.0, HMat.northScreenDeg(r), 1e-9)
        assertEquals(0.0, HMat.tiltDeg(r), 1e-9)
        assertEquals(0.0, HMat.tiltFromAccelDeg(flatAccel()), 1e-9)
    }

    @Test
    fun `绕竖直轴转90度后方位270 屏幕角90`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000, autoSettle = true, compassFree = false)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue("基准建立应成功", rig.press())
        rig.feed(1_002, doubleArrayOf(0.0, 0.0, PI / 2))
        s.settleNow(rig.tNs)
        val snap = s.snapshot()
        assertEquals(HarnessPhase.SETTLED, snap.phase)
        val r = snap.result!!
        assertEquals("逆时针转 90° → 机头指向西（270°）", 270.0, r.azGyroDeg, 0.5)
        assertEquals("北应在屏幕右侧（+90°）", 90.0, HMat.northScreenDeg(HMat.mul(HMat.identity(), HMat.expSO3(doubleArrayOf(0.0, 0.0, PI / 2), 1.0))), 1.0)
        assertEquals(0.0, r.tiltAccelDeg, 0.5)
    }

    @Test
    fun `转350度时方位与屏幕角正确回绕`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.feed(1_002, doubleArrayOf(0.0, 0.0, 2 * PI * 350.0 / 360.0))
        s.settleNow(rig.tNs)
        val r = s.snapshot().result!!
        assertEquals("机头应到 10°", 10.0, r.azGyroDeg, 0.6)
        val north = s.snapshot().northScreenDeg
        assertEquals("北应在屏幕 −10°", -10.0, north, 0.6)
    }

    // ------------------------------------------------------------------ 门控

    @Test
    fun `倾角超门限不结算 放平后自动结算`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(levelTolDeg = 0.5, holdMs = 200, minIntegrateMs = 500, autoSettle = true)
        rig.accel = flatAccel(5.0)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.feed(2_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertEquals("倾角 5° 不应结算", HarnessPhase.TRANSIT, s.snapshot().phase)
        assertFalse(s.snapshot().levelOk)
        // 放平
        rig.accel = flatAccel(0.0)
        rig.feed(1_200, doubleArrayOf(0.0, 0.0, 0.0))
        val snap = s.snapshot()
        assertEquals("放平保持后应自动结算", HarnessPhase.SETTLED, snap.phase)
        assertEquals("结算时倾角应≈0", 0.0, snap.result!!.tiltAccelDeg, 0.2)
        assertFalse(snap.result!!.interrupted)
    }

    @Test
    fun `未放平手动结算标记 interrupted`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000)
        rig.accel = flatAccel(3.0)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        s.settleNow(rig.tNs)
        assertTrue(s.snapshot().result!!.interrupted)
    }

    // ------------------------------------------------------------------ 偏置

    @Test
    fun `扣除按下前偏置可消掉常值零漂`() {
        val bias = doubleArrayOf(0.0, 0.0, 0.01) // 0.573 °/s

        val sA = GyroHarnessSession()
        val rigA = Rig(sA)
        sA.params = HarnessParams(minIntegrateMs = 60_000, subtractPreBias = true)
        rigA.feed(1_500, bias)
        assertTrue(rigA.press())
        rigA.feed(10_000, bias)
        sA.settleNow(rigA.tNs)
        val a = sA.snapshot().result!!
        assertTrue("扣偏置后搬运偏差应≈0，实际 ${a.deltaDeg}", abs(a.deltaDeg) < 0.05)
        assertEquals("偏置估计应≈0.573°/s", 0.573, a.biasDegS, 0.02)

        val sB = GyroHarnessSession()
        val rigB = Rig(sB)
        sB.params = HarnessParams(minIntegrateMs = 60_000, subtractPreBias = false)
        rigB.feed(1_500, bias)
        assertTrue(rigB.press())
        rigB.feed(10_000, bias)
        sB.settleNow(rigB.tNs)
        val b = sB.snapshot().result!!
        assertEquals("不扣偏置应逆时针漂 −0.01 rad/s × 10 s ≈ −5.73°", -5.73, b.deltaDeg, 0.15)
    }

    // ------------------------------------------------------------------ 基准与参数

    @Test
    fun `注入偏角会整体搬到陀螺结果上`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000, injectedOffsetDeg = 10.0)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.feed(500, doubleArrayOf(0.0, 0.0, 0.0))
        s.settleNow(rig.tNs)
        val r = s.snapshot().result!!
        assertEquals("机头方位应带 +10° 注入", 10.0, r.azGyroDeg, 0.1)
        assertEquals("罗盘对照也带同样注入", 10.0, r.azMagDeg, 0.1)
        assertEquals("注入在 ΔA 里应抵消", 0.0, r.deltaDeg, 0.1)
    }

    @Test
    fun `没有传感器样本时拒绝开始`() {
        val s = GyroHarnessSession()
        assertFalse(s.press(1_000L))
        assertEquals(HarnessPhase.ERROR, s.snapshot().phase)
        assertNotNull(s.snapshot().error)
    }

    // ------------------------------------------------------------------ 质量判定

    @Test
    fun `姿态跨越超过门限时判定 POSTURE_CHANGED`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000, autoSettle = false, compassFree = false)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.accel = flatAccel(30.0)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        s.settleNow(rig.tNs)
        val r = s.snapshot().result!!
        assertEquals("POSTURE_CHANGED", r.quality)
        assertEquals("姿态跨越角应为 30°", 30.0, r.postureChangeDeg, 0.5)
        assertTrue(r.verdict().contains("姿态"))
    }

    @Test
    fun `磁场突变时判定 MAG_SUSPECT`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000, autoSettle = false, compassFree = false)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.mag = doubleArrayOf(0.0, 10.0, -15.0) // |B| ≈ 18 µT，远离正常值
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        s.settleNow(rig.tNs)
        val r = s.snapshot().result!!
        assertEquals("MAG_SUSPECT", r.quality)
        assertTrue("磁场变化应在结论里点明", r.verdict().contains("磁"))
    }

    @Test
    fun `传感器不动且磁场稳定时判定 OK`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000, autoSettle = false, compassFree = false)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        s.settleNow(rig.tNs)
        assertEquals("OK", s.snapshot().result!!.quality)
    }

    // ------------------------------------------------------------------ 落盘

    @Test
    fun `运行数据能落盘且摘要包含关键指标`() {
        val s = GyroHarnessSession()
        val rig = Rig(s)
        s.params = HarnessParams(minIntegrateMs = 60_000, compassFree = false)
        rig.feed(1_000, doubleArrayOf(0.0, 0.0, 0.0))
        assertTrue(rig.press())
        rig.feed(2_000, doubleArrayOf(0.0, 0.0, 0.05))
        s.settleNow(rig.tNs)
        val data = s.takeRun()!!
        val dir = Files.createTempDirectory("harness").toFile()
        val out = HarnessLog.write(dir, data, mapOf("device" to "unit-test"))
        assertTrue(out.isDirectory)
        assertTrue(out.listFiles()!!.map { it.name }.containsAll(listOf("raw.csv", "state.csv", "meta.json", "summary.txt")))
        val meta = java.io.File(out, "meta.json").readText()
        assertTrue(meta.contains("\"delta_deg\""))
        assertFalse("NaN 不应写成非法 JSON", meta.contains(": nan"))
        val summary = java.io.File(out, "summary.txt").readText()
        assertTrue(summary.contains("搬运偏差"))
    }
    // ------------------------------------------------- 重力修正倾角（搬运关键）

    /**
     * 陀螺尺度误差 5%，搬运时俯仰 90°。
     * 纯陀螺积分会漂 4.5°；加速度计融合后应贴住重力（<1.5°）。
     * 这是"下三脚架 → 手持"过程中让姿态不塌的关键。
     */
    @Test
    fun `重力修正能压住大角度搬运的倾角误差`() {
        val s = GyroHarnessSession()
        s.params = HarnessParams(compassFree = false)
        var t = 1_000_000_000L
        var nextA = t
        fun accelOf(thetaDeg: Double): DoubleArray {
            val a = Math.toRadians(thetaDeg)
            return doubleArrayOf(0.0, 9.80665 * sin(a), 9.80665 * cos(a))
        }
        var nextM = t
        fun step(w: DoubleArray, acc: DoubleArray) {
            if (t >= nextA) {
                s.onAccel(t, acc[0], acc[1], acc[2])
                nextA = t + 20_000_000
            }
            if (t >= nextM) {
                s.onMag(t, 0.0, 25.0, -40.0)
                nextM = t + 20_000_000
            }
            s.onGyro(t, w[0], w[1], w[2])
            t += 2_000_000
        }
        // 平放 2 s 后按下
        repeat(1000) { step(doubleArrayOf(0.0, 0.0, 0.0), accelOf(0.0)) }
        assertTrue("基准建立应成功", s.press(t))
        // 3 s 内俯仰 90°；陀螺有 +5% 尺度误差
        val rate = Math.toRadians(90.0) / 3.0
        val n = 1500
        for (i in 0 until n) {
            val th = 90.0 * (i + 1) / n
            step(doubleArrayOf(1.05 * rate, 0.0, 0.0), accelOf(th))
        }
        // 竖直静止 3 s 后手动结算
        repeat(1500) { step(doubleArrayOf(0.0, 0.0, 0.0), accelOf(90.0)) }
        s.settleNow(t)
        val r = s.snapshot().result
        assertNotNull("应结算出结果", r)
        r!!
        assertEquals("加速度计倾角应为 90°", 90.0, r.tiltAccelDeg, 1.5)
        assertEquals(
            "融合后陀螺倾角应贴住重力（无融合时差 ~4.5°）",
            r.tiltAccelDeg,
            r.tiltGyroDeg,
            1.5,
        )
        assertEquals("尺度自标定应 ≈1.05", 1.05, r.scaleEst, 0.02)
    }
    // ------------------------------------------------- 无磁闭环（不碰磁力计）

    /**
     * 无磁闭环模式：平放按下 → 绕竖轴顺时针转 90° → 结算。
     * 不喂磁力计，ΔA（闭环误差）应 ≈90°。
     */
    @Test
    fun `无磁闭环_转90度应报90度`() {
        val s = GyroHarnessSession()
        s.params = HarnessParams(compassFree = true, autoSettle = false)
        var t = 1_000_000_000L
        var nextA = t
        fun step(wz: Double) {
            if (t >= nextA) {
                s.onAccel(t, 0.0, 0.0, 9.80665)
                nextA = t + 20_000_000
            }
            s.onGyro(t, 0.0, 0.0, wz)
            t += 2_000_000
        }
        repeat(1000) { step(0.0) }              // 平放 2 s
        assertTrue("无磁基准应能建立", s.press(t))
        val rate = Math.toRadians(90.0) / 3.0   // 3 s 内转 90°（顺时针 → ωz<0）
        repeat(1500) { step(-rate) }
        repeat(1000) { step(0.0) }              // 停稳 2 s
        s.settleNow(t)
        val r = s.snapshot().result
        assertNotNull("应结算出结果", r)
        r!!
        assertTrue("应标记为无磁闭环", r.compassFree)
        assertEquals("闭环误差应为 90°", 90.0, r.deltaDeg, 1.0)
    }
}



