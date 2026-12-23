// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.harness.HoldSession
import kotlin.math.abs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 北向指示的两根指针（蓝=真北 / 红=磁北）能不能算出来。
 *
 * 之前 `Snapshot` 里声明了 `northNeedleDeg` / `magNorthScreenDeg`，
 * 但 `snapshot()` 从没赋值 → 永远 NaN → 界面上只有表盘、没有指针（真机截图实证）。
 */
class HoldNeedleTest {

    /** 平放：屏幕朝上，重力沿 +Z。 */
    private fun flatAccel() = doubleArrayOf(0.0, 0.0, 9.80665)
    /** 磁场指向设备 +X（即"北在手机右侧"）。 */
    private fun magEast() = doubleArrayOf(24.0, 0.0, -40.0)

    private fun freshSession(): HoldSession = HoldSession(
        HoldSession.Params(stillGateMs = 200),
    )

    @Test
    fun `锁定并声明真北后 蓝针指向真北`() {
        val s = freshSession()
        // 喂 1 秒静止数据
        var t = 1_000_000_000L
        repeat(50) {
            s.onAccel(t, 0.0, 0.0, 9.80665)
            s.onMag(t, 24.0, 0.0, -40.0)
            t += 20_000_000L
        }
        assertTrue("应当可以锁定", s.lock(t))
        // 声明：锁定时机头朝真北 90°（正东）
        s.declaredAzDeg = 90.0
        val snap = s.snapshot()
        println("蓝针=%.2f 红针=%.2f magB=%.1f 差=%.2f".format(
            snap.northNeedleDeg, snap.magNorthScreenDeg, snap.magB, snap.magVsTrueDeg,
        ))
        assertFalse("蓝针不能是 NaN", snap.northNeedleDeg.isNaN())
        // 机头朝东 90° → 北在屏幕的 −90°（左侧）
        assertTrue(
            "蓝针应约 −90°（得到 %.1f）".format(snap.northNeedleDeg),
            abs(snap.northNeedleDeg + 90.0) < 1.0,
        )
        assertFalse("红针不能是 NaN（磁力计已喂）", snap.magNorthScreenDeg.isNaN())
        assertFalse("磁场强度应有值", snap.magB.isNaN())
        assertTrue("磁场强度应约 46 µT（得到 %.1f）".format(snap.magB), abs(snap.magB - 46.6) < 5.0)
    }

    @Test
    fun `转手机 30 度 蓝针跟着反向转`() {
        val s = freshSession()
        var t = 1_000_000_000L
        repeat(50) {
            s.onAccel(t, 0.0, 0.0, 9.80665)
            t += 20_000_000L
        }
        assertTrue(s.lock(t))
        s.declaredAzDeg = 0.0
        val before = s.snapshot().northNeedleDeg
        // 绕竖直轴（+Z，屏幕法线）转 +30°/s，转 1 秒。
        // 注意：+Z 正向是俯视逆时针 → 罗盘航向**减小** 30°，北在屏幕角 +30°。
        repeat(50) {
            s.onGyro(t, 0.0, 0.0, Math.toRadians(30.0))
            t += 20_000_000L
        }
        val after = s.snapshot().northNeedleDeg
        println("转前 %.2f → 转后 %.2f".format(before, after))
        assertFalse(after.isNaN())
        // 航向减小 30° → 北在屏幕上从 0° 转到 +30°
        assertTrue(
            "蓝针应约 +30°（得到 %.1f）".format(after),
            abs(after - 30.0) < 2.0,
        )
    }

    @Test
    fun `没锁定也能出磁针`() {
        val s = freshSession()
        var t = 1_000_000_000L
        repeat(10) {
            s.onAccel(t, 0.0, 0.0, 9.80665)
            s.onMag(t, 24.0, 0.0, -40.0)
            t += 20_000_000L
        }
        val snap = s.snapshot()
        println("IDLE: 蓝针=%.2f 红针=%.2f".format(snap.northNeedleDeg, snap.magNorthScreenDeg))
        assertTrue("未锁定时蓝针应为 NaN", snap.northNeedleDeg.isNaN())
        assertFalse("磁针不依赖锁定，应当有值", snap.magNorthScreenDeg.isNaN())
        assertNotNull(snap)
    }

    @Test
    fun `没有磁力计时磁针为 NaN 而不崩`() {
        val s = freshSession()
        var t = 1_000_000_000L
        repeat(10) {
            s.onAccel(t, 0.0, 0.0, 9.80665)
            t += 20_000_000L
        }
        s.lock(t)
        s.declaredAzDeg = 45.0
        val snap = s.snapshot()
        assertFalse("蓝针仍可用", snap.northNeedleDeg.isNaN())
        assertTrue("红针应为 NaN", snap.magNorthScreenDeg.isNaN())
    }
}


