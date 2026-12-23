// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.AstroTime
import com.dsh.gyroharness.astro.BlindTime
import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.transpose
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 盲对时框架：三条解算路径的离线验证（合成观测）。
 *
 * 都是"已知 UTC → 造观测 → 反解 UTC"，检验的是**反解与搜索逻辑**，
 * 天体位置的绝对精度由星表/历表测试负责。
 */
class BlindTimeTest {

    private val latDeg = 31.2
    private val lonDeg = 121.5
    private val site = Moon.Site(Math.toRadians(latDeg), Math.toRadians(lonDeg))

    private fun utcMs(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Double = 0.0): Long =
        AstroTime.unixMillisFromJd(AstroTime.julianDay(y, mo, d, h, mi, s))

    /** 用真值时刻造"天顶方向在 ICRS 中的单位向量"。 */
    private fun syntheticZenithIcrs(truthMs: Long): DoubleArray {
        val ctx = SkyContext.at(truthMs)
        val lst = ctx.gast + Math.toRadians(lonDeg)
        val phi = Math.toRadians(latDeg)
        val zTod = doubleArrayOf(cos(phi) * cos(lst), cos(phi) * sin(lst), sin(phi))
        // TOD → ICRS 用转置
        val m = transpose(ctx.icrsToTod)
        return doubleArrayOf(
            m[0][0] * zTod[0] + m[0][1] * zTod[1] + m[0][2] * zTod[2],
            m[1][0] * zTod[0] + m[1][1] * zTod[1] + m[1][2] * zTod[2],
            m[2][0] * zTod[0] + m[2][1] * zTod[1] + m[2][2] * zTod[2],
        )
    }

    private fun bodyAzEl(body: BlindTime.Body, truthMs: Long): Pair<Double, Double> {
        val ctx = SkyContext.at(truthMs)
        val ep = when (body) {
            BlindTime.Body.SUN -> Moon.sunEphemerisAt(truthMs)
            BlindTime.Body.MOON -> Moon.ephemerisAt(truthMs)
        }
        val alt = Math.toDegrees(Moon.altitudeRad(site, ep, truthMs, ctx.gast))
        val az = Math.toDegrees(Moon.azimuthRad(site, ep, ctx.gast))
        return az to alt
    }

    // ------------------------------------------------------------------ ① 星图法

    @Test
    fun `星图法_由天顶方向解出UTC`() {
        val truth = utcMs(2026, 6, 15, 12, 0, 0.0)
        val z = syntheticZenithIcrs(truth)
        // 设备钟偏了 3 小时
        val device = truth + 3 * 3_600_000L
        val solved = BlindTime.fromZenith(z, lonDeg, device, device)
        val errS = abs(solved.utcMillis - truth) / 1000.0
        assertEquals("星图法时间误差应 <2 s（实际 %.2f s）".format(errS), 0.0, errS, 2.0)
        assertEquals("对时量应约 −3 h", -3.0 * 3_600_000.0, solved.offsetMs.toDouble(), 2_000.0)
        assertTrue("应给出恒星时", !solved.lstDeg.isNaN())
    }

    @Test
    fun `星图法_不同季节不同时刻都能解`() {
        val cases = listOf(
            Triple(2026, 1, 10) to 3,
            Triple(2026, 4, 2) to 21,
            Triple(2026, 9, 20) to 6,
            Triple(2027, 2, 5) to 15,
        )
        for ((ymd, hour) in cases) {
            val truth = utcMs(ymd.first, ymd.second, ymd.third, hour, 17, 30.0)
            val z = syntheticZenithIcrs(truth)
            val solved = BlindTime.fromZenith(z, lonDeg, truth, truth + 5 * 3_600_000L)
            val errS = abs(solved.utcMillis - truth) / 1000.0
            assertTrue(
                "第 %s 次：误差 %.2f s 应 <3 s".format(ymd, errS),
                errS < 3.0,
            )
        }
    }

    // ------------------------------------------------------------------ ② 方位高度法

    @Test
    fun `太阳方位高度法_解出UTC`() {
        val truth = utcMs(2026, 6, 15, 4, 30, 0.0)
        val (az, el) = bodyAzEl(BlindTime.Body.SUN, truth)
        // 粗钟偏 2 小时
        val device = truth + 2 * 3_600_000L
        val solved = BlindTime.fromAzEl(az, el, latDeg, lonDeg, device, device, BlindTime.Body.SUN)
        assertNotNull("应解出结果", solved)
        solved!!
        val errS = abs(solved.utcMillis - truth) / 1000.0
        assertEquals("太阳法时间误差应 <60 s（实际 %.1f s）".format(errS), 0.0, errS, 60.0)
        assertTrue("残差应很小（%.3f°）".format(solved.residualDeg), solved.residualDeg < 0.05)
    }

    @Test
    fun `月亮方位高度法_解出UTC`() {
        // 找一个月亮在地平线以上的时刻：2026-06-15 12:00 UTC 附近
        val truth = utcMs(2026, 6, 15, 12, 0, 0.0)
        val (az, el) = bodyAzEl(BlindTime.Body.MOON, truth)
        if (el < 10.0) return // 月亮在地平线下就跳过（不影响框架）
        val device = truth + 3 * 3_600_000L
        val solved = BlindTime.fromAzEl(az, el, latDeg, lonDeg, device, device, BlindTime.Body.MOON)
        assertNotNull(solved)
        val errS = abs(solved!!.utcMillis - truth) / 1000.0
        assertEquals("月亮法时间误差应 <120 s（实际 %.1f s）".format(errS), 0.0, errS, 120.0)
    }

    // ------------------------------------------------------------------ ③ 只用高度

    /**
     * 高度法的**契约**：粗钟（手机钟，通常准到分钟）足够挑出晨昏分支。
     * 这里把钟偏 2 分钟，主解必须对。
     */
    @Test
    fun `只用高度角_粗钟准到分钟时主解正确`() {
        val truth = utcMs(2026, 6, 15, 3, 0, 0.0)
        val (_, el) = bodyAzEl(BlindTime.Body.SUN, truth)
        val device = truth + 120_000L
        val solved = BlindTime.fromAltitude(el, latDeg, lonDeg, device, device)
        assertNotNull("应解出结果", solved)
        solved!!
        val errS = abs(solved.utcMillis - truth) / 1000.0
        assertEquals("高度法时间误差应 <300 s（实际 %.0f s）".format(errS), 0.0, errS, 300.0)
        assertTrue("应给出晨昏另一解", solved.alternativeUtcMillis != Long.MIN_VALUE)
        assertTrue(
            "另一解应与主解相差 >30 min",
            abs(solved.alternativeUtcMillis - solved.utcMillis) > 30 * 60_000L,
        )
    }

    /**
     * 粗钟偏 2 小时时，晨昏二义可能把**主解**挑到另一支——这是高度法的固有限制，
     * 所以契约是"两个解里必有一个是对的"，并且必须把另一解一起返回。
     */
    @Test
    fun `只用高度角_粗钟偏大时两解中必有一个正确`() {
        val truth = utcMs(2026, 6, 15, 3, 0, 0.0)
        val (_, el) = bodyAzEl(BlindTime.Body.SUN, truth)
        val device = truth + 2 * 3_600_000L
        val solved = BlindTime.fromAltitude(el, latDeg, lonDeg, device, device)
        assertNotNull(solved)
        solved!!
        val errMain = abs(solved.utcMillis - truth) / 1000.0
        val errAlt = if (solved.alternativeUtcMillis != Long.MIN_VALUE) {
            abs(solved.alternativeUtcMillis - truth) / 1000.0
        } else {
            Double.MAX_VALUE
        }
        assertTrue(
            "两解中应有一个误差 <60 s（主 %.0f s，备 %.0f s）".format(errMain, errAlt),
            minOf(errMain, errAlt) < 60.0,
        )
    }

    @Test
    fun `方位高度与高度法给出一致的时间`() {
        val truth = utcMs(2026, 6, 15, 6, 0, 0.0)
        val (az, el) = bodyAzEl(BlindTime.Body.SUN, truth)
        val device = truth + 4 * 3_600_000L
        val a = BlindTime.fromAzEl(az, el, latDeg, lonDeg, device, device, BlindTime.Body.SUN)!!
        val b = BlindTime.fromAltitude(el, latDeg, lonDeg, device, device)!!
        val diff = abs(a.utcMillis - b.utcMillis) / 1000.0
        assertTrue("两种路径应一致（差 %.1f s）".format(diff), diff < 120.0)
    }

    // ------------------------------------------------------------------ 工具

    @Test
    fun `方位高度与单位向量互逆`() {
        val u = BlindTime.unitFromAzEl(37.0, 21.0)
        val az = Math.toDegrees(atan2(u[0], u[1]))
        val el = Math.toDegrees(Math.asin(u[2]))
        assertEquals(37.0, az, 1e-9)
        assertEquals(21.0, el, 1e-9)
        assertEquals(1.0, sqrt(u[0] * u[0] + u[1] * u[1] + u[2] * u[2]), 1e-12)
    }
    // ------------------------------------------------------------------ 星图解算桥接

    /**
     * 与星图解算直接对接：造一个真实的 TOD→相机 旋转（相机朝上、屏幕朝南），
     * 用 fromStarRotation 反解时间，验证桥接链路（含 ICRS/TOD 往返）。
     */
    @Test
    fun `星图解算桥接_由相机旋转解出UTC`() {
        val truth = utcMs(2026, 6, 15, 14, 0, 0.0)
        val ctx = SkyContext.at(truth)
        val lst = ctx.gast + Math.toRadians(lonDeg)
        val phi = Math.toRadians(latDeg)
        // 天顶在 TOD
        val zTod = doubleArrayOf(cos(phi) * cos(lst), cos(phi) * sin(lst), sin(phi))
        // 相机系取"天顶就在 +Z_cam"：则 cam→TOD 的第三列必须是 zTod，前两列取任意正交补
        val e1 = normalize(
            doubleArrayOf(-sin(lst), cos(lst), 0.0),
        )
        val e2 = doubleArrayOf(
            e1[1] * zTod[2] - e1[2] * zTod[1],
            e1[2] * zTod[0] - e1[0] * zTod[2],
            e1[0] * zTod[1] - e1[1] * zTod[0],
        )
        val rot = arrayOf(
            doubleArrayOf(e1[0], -e2[0], zTod[0]),
            doubleArrayOf(e1[1], -e2[1], zTod[1]),
            doubleArrayOf(e1[2], -e2[2], zTod[2]),
        )
        val zenithCam = doubleArrayOf(0.0, 0.0, 1.0)
        val device = truth - 5 * 3_600_000L
        val solved = BlindTime.fromStarRotation(rot, zenithCam, lonDeg, device, device)
        val errS = abs(solved.utcMillis - truth) / 1000.0
        assertEquals("桥接后时间误差应 <3 s（实际 %.2f s）".format(errS), 0.0, errS, 3.0)
    }

    private fun normalize(a: DoubleArray): DoubleArray {
        val n = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2])
        return doubleArrayOf(a[0] / n, a[1] / n, a[2] / n)
    }
}

