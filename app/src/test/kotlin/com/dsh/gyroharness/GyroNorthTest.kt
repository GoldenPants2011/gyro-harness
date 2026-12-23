// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.harness.GyroNorth
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 双位置陀螺寻北的纯算法测试。
 *
 * 用解析构造的两组"静止窗口"（含任意偏置）验证：
 * 偏置被抵消、方位角正确、转角由物理约束反解、镜像解由陀螺符号定。
 */
class GyroNorthTest {

    private val omDegH = GyroNorth.RATE_EARTH_DEG_H
    private fun rad(degH: Double) = degH * Math.PI / 180.0 / 3600.0 // deg/h -> rad/s

    /** 平放手机，机头(+Y)方位 = psi；返回 (R_dw, up_device)。 */
    private fun frame(psiDeg: Double): Pair<Array<DoubleArray>, DoubleArray> {
        val p = Math.toRadians(psiDeg)
        val y = doubleArrayOf(sin(p), cos(p), 0.0)
        val z = doubleArrayOf(0.0, 0.0, 1.0)
        val x = doubleArrayOf(y[1] * z[2] - y[2] * z[1], y[2] * z[0] - y[0] * z[2], y[0] * z[1] - y[1] * z[0])
        // 列 = 设备轴在世界系
        val r = arrayOf(
            doubleArrayOf(x[0], y[0], z[0]),
            doubleArrayOf(x[1], y[1], z[1]),
            doubleArrayOf(x[2], y[2], z[2]),
        )
        // up_device = Rᵀ·(0,0,1) = 第三行
        return r to doubleArrayOf(r[2][0], r[2][1], r[2][2])
    }

    private fun window(psiDeg: Double, biasDegH: DoubleArray, latDeg: Double): GyroNorth.Window {
        val (r, up) = frame(psiDeg)
        val omh = omDegH * cos(Math.toRadians(latDeg))
        val omv = omDegH * sin(Math.toRadians(latDeg))
        val omWorld = doubleArrayOf(0.0, omh, omv) // ENU
        val omega = DoubleArray(3) { i ->
            rad(biasDegH[i] + (r[0][i] * omWorld[0] + r[1][i] * omWorld[1] + r[2][i] * omWorld[2]))
        }
        return GyroNorth.Window(omega, up, doubleArrayOf(1e-5, 1e-5, 1e-5), 15000)
    }

    @Test
    fun `任意偏置下都能解出方位角`() {
        val lat = 31.2
        val bias = doubleArrayOf(3.0, -2.0, 5.0) // deg/h
        for (psi in doubleArrayOf(37.0, -120.0, 200.0, 0.0)) {
            for (beta in doubleArrayOf(90.0, 180.0, -90.0)) {
                val r = GyroNorth.solve(window(psi, bias, lat), window(psi + beta, bias, lat), lat, beta)
                assertNotNull("psi=$psi beta=$beta 应能解出", r)
                val err = GyroNorth.wrap180(r!!.azDeg - psi)
                assertEquals("psi=$psi beta=$beta 方位误差", 0.0, err, 0.05)
                assertEquals("转角应被反解出来", beta, r.betaDeg, 0.05)
                assertEquals("垂直残差应≈0", 0.0, r.verticalResidualDegH, 1e-6)
                assertTrue("σ 应为正", r.sigmaDeg > 0)
            }
        }
    }

    @Test
    fun `偏置换一组也照样消掉`() {
        val lat = 31.2
        val r = GyroNorth.solve(
            window(120.0, doubleArrayOf(-40.0, 25.0, -12.0), lat),
            window(30.0, doubleArrayOf(-40.0, 25.0, -12.0), lat),
            lat,
            -90.0,
        )!!
        assertEquals(-90.0, r.betaDeg, 0.1)
        assertEquals(0.0, GyroNorth.wrap180(r.azDeg - 120.0), 0.05)
    }

    @Test
    fun `镜像解由陀螺符号决定`() {
        val lat = 31.2
        val w1 = window(37.0, doubleArrayOf(0.0, 0.0, 0.0), lat)
        val w2 = window(127.0, doubleArrayOf(0.0, 0.0, 0.0), lat)
        val plus = GyroNorth.solve(w1, w2, lat, +90.0)!!
        val minus = GyroNorth.solve(w1, w2, lat, -90.0)!!
        assertEquals(0.0, GyroNorth.wrap180(plus.azDeg - 37.0), 0.05)
        // 反号会给出镜像解，与真值差 2×(90°−?) 量级，总之不应吻合
        assertTrue(
            "反向符号应给出不同（错误）的解",
            abs(GyroNorth.wrap180(minus.azDeg - 37.0)) > 10.0,
        )
    }

    @Test
    fun `几乎没转时拒绝出解`() {
        val lat = 31.2
        assertNull(GyroNorth.solve(window(10.0, DoubleArray(3), lat), window(14.0, DoubleArray(3), lat), lat, 4.0))
    }

    @Test
    fun `纬度误差只按每度约06度影响方位`() {        // 纬度进的是 Ωh=|Ω|cosφ，而 β 由 |g|=2sin(β/2)Ωh 反解 → 纬度差 1° 约 1.1% 的 Ωh，
        // 折算 β 差 ~1.3°，方位差一半 ≈0.6°。城市级纬度（±0.2°）足够。
        val w1 = window(80.0, doubleArrayOf(1.0, 2.0, -3.0), 31.2)
        val w2 = window(170.0, doubleArrayOf(1.0, 2.0, -3.0), 31.2)
        val a = GyroNorth.solve(w1, w2, 31.2, 90.0)!!
        val b = GyroNorth.solve(w1, w2, 32.2, 90.0)!! // 纬度差 1°
        val d = abs(GyroNorth.wrap180(a.azDeg - b.azDeg))
        assertTrue("纬度差 1° 的方位影响应在 0.3–1.0°（实际 $d）", d in 0.3..1.0)
        val c = GyroNorth.solve(w1, w2, 31.4, 90.0)!! // 城市级误差 0.2°
        assertTrue(
            "城市级纬度误差 0.2° 应带来 <0.2° 方位误差",
            abs(GyroNorth.wrap180(a.azDeg - c.azDeg)) < 0.2,
        )
    }

    // ------------------------------------------------------------------ 会话层

    /**
     * 与上一项相同，但**逆时针**转 90°：β 应为负，方位角应减小。
     * 镜像二解只能靠陀螺符号区分，所以两个方向都必须验。
     */
    @Test
    fun `会话层端到端_逆时针转90度`() {
        val lat = 31.2
        val omh = omDegH * cos(Math.toRadians(lat))
        val omv = omDegH * sin(Math.toRadians(lat))
        val psi1 = 120.0
        val beta = -90.0 // 逆时针（方位角减小）
        val bias = doubleArrayOf(-1.0, 3.0, -2.0)

        val s = com.dsh.gyroharness.harness.GyroNorthSession()
        s.params = com.dsh.gyroharness.harness.GyroNorthSession.Params(
            settleMs = 500, avgMs = 1000, latDeg = lat,
        )
        val t0 = 1_000_000_000L
        val step = 5_000_000L
        var t = t0
        s.start(t)
        var confirmed = false
        while (t < t0 + 3_500_000_000L) {
            val ms = (t - t0) / 1_000_000.0
            val psi = when {
                ms < 1650 -> psi1
                ms < 2100 -> psi1 + beta * (ms - 1650) / 450
                else -> psi1 + beta
            }
            val p = Math.toRadians(psi)
            val rotRate = if (ms >= 1650 && ms < 2100) Math.toRadians(beta) / 0.45 else 0.0
            val om = doubleArrayOf(
                rad(-omh * sin(p) + bias[0]),
                rad(omh * cos(p) + bias[1]),
                rad(omv + bias[2]) - rotRate,
            )
            s.onGyro(t, om[0], om[1], om[2])
            s.onAccel(t, 0.0, 0.0, 9.80665)
            if (!confirmed && ms > 1600) {
                assertTrue(s.confirmPosition2(t))
                confirmed = true
            }
            t += step
        }
        val snap = s.snapshot()
        assertEquals(
            "应完成解算（phase=${snap.phase} err=${snap.error}）",
            com.dsh.gyroharness.harness.GyroNorthSession.Phase.DONE,
            snap.phase,
        )
        assertEquals("陀螺转角应为 −90°", beta, snap.betaGyroDeg, 1.0)
        val r = snap.result!!
        assertEquals("方位角应为 120°", 0.0, GyroNorth.wrap180(r.azDeg - psi1), 1.0)
        assertEquals("反解转角应为 −90°", beta, r.betaDeg, 2.0)
    }

    @Test
    fun `会话层端到端_顺时针转90度`() {
        val lat = 31.2
        val omh = omDegH * cos(Math.toRadians(lat))
        val omv = omDegH * sin(Math.toRadians(lat))
        val psi1 = 30.0
        val beta = 90.0 // 顺时针（方位角增大）
        val bias = doubleArrayOf(2.0, -1.5, 4.0) // deg/h

        val s = com.dsh.gyroharness.harness.GyroNorthSession()
        s.params = com.dsh.gyroharness.harness.GyroNorthSession.Params(
            settleMs = 500, avgMs = 1000, latDeg = lat,
        )
        val t0 = 1_000_000_000L
        val step = 5_000_000L // 200 Hz
        var t = t0
        var psi = psi1
        s.start(t)
        var confirmed = false
        // 时间线：0–500 静置 | 500–1500 采样1 | 1605 确认 | 1650–2100 转动 | 2105 起采样2
        while (t < t0 + 3_500_000_000L) {
            val ms = (t - t0) / 1_000_000.0
            psi = when {
                ms < 1650 -> psi1
                ms < 2100 -> psi1 + beta * (ms - 1650) / 450
                else -> psi1 + beta
            }
            val p = Math.toRadians(psi)
            // 翻转段叠加真实转动角速度（绕竖直轴顺时针 = 设备 +Z 负向）
            val rotRate = if (ms >= 1650 && ms < 2100) Math.toRadians(beta) / 0.45 else 0.0
            val om = doubleArrayOf(
                rad(-omh * sin(p) + bias[0]),
                rad(omh * cos(p) + bias[1]),
                rad(omv + bias[2]) - rotRate,
            )
            s.onGyro(t, om[0], om[1], om[2])
            s.onAccel(t, 0.0, 0.0, 9.80665)
            if (!confirmed && ms > 1600) {
                assertTrue("应在 BETWEEN 阶段", s.confirmPosition2(t))
                confirmed = true
            }
            t += step
        }
        val snap = s.snapshot()
        assertEquals(
            "应完成解算（phase=${snap.phase} betaGyro=${snap.betaGyroDeg} err=${snap.error}）",
            com.dsh.gyroharness.harness.GyroNorthSession.Phase.DONE,
            snap.phase,
        )
        assertEquals("陀螺转角应为 +90°（方位角增大的方向）", beta, snap.betaGyroDeg, 1.0)
        val r = snap.result!!
        assertEquals("方位角应为 30°", 0.0, GyroNorth.wrap180(r.azDeg - psi1), 1.0)
        assertEquals("反解转角应与陀螺一致", beta, r.betaDeg, 2.0)
    }
}
