// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.Precession
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.astro.apply
import com.dsh.gyroharness.astro.mul
import com.dsh.gyroharness.astro.rotX
import com.dsh.gyroharness.astro.rotY
import com.dsh.gyroharness.astro.rotZ
import com.dsh.gyroharness.astro.transpose
import com.dsh.gyroharness.field.StarVertical
import com.dsh.gyroharness.harness.StarZenithFit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 回归 star-positioning 2026-12-21 修复的星垂拟合坐标系 bug：
 *  - 星解 rotation 是 camera→ICRS，真值天顶 upTod 是 TOD；必须 rotTod = P_icrsToTod(jdTt)·rotation 再转回相机系。
 *  - 旧写法直接用 ICRS 的 rotationᵀ 作用 TOD 天顶，漏掉 ~0.35° 岁差/章动（随天区/日期变化）。
 */
class StarZenithFitTest {
    private val jdTt = SkyContext.at(java.time.Instant.parse("2026-12-21T05:00:00Z").toEpochMilli()).jdTt

    @Test
    fun `星图天顶必须经ICRS到TOD岁差修正_旧写法差零点几度`() {
        val p = Precession.icrsToTod(jdTt)
        // 任取一个真实的自转姿态 R_tod（camera→TOD），反推 ICRS 下的 plate rotation：R_icrs = Pᵀ·R_tod
        val rTod = mul(mul(rotZ(0.7), rotY(-0.4)), rotX(0.25))
        val rIcrs = mul(transpose(p), rTod)
        val upTod = V.fromRaDec(Math.toRadians(123.0), Math.toRadians(30.0))
        val expected = V.unit(apply(transpose(rTod), upTod))

        val got = StarZenithFit.starZenithInCam(rIcrs, jdTt, upTod)
        assertEquals("修正后应与真值完全一致（度）", 0.0, Math.toDegrees(V.angle(got, expected)), 1e-6)

        // 旧 bug 写法（直接 ICRS rotationᵀ·upTod）的偏差
        val buggy = V.unit(apply(transpose(rIcrs), upTod))
        val errDeg = Math.toDegrees(V.angle(buggy, expected))
        println("旧写法天顶偏差 = %.3f°（岁差/章动），修正后 ≈ 0".format(errDeg))
        assertTrue("旧写法应差约 0.1–0.4°（实际 %.3f°）".format(errDeg), errDeg > 0.1 && errDeg < 0.6)
    }

    @Test
    fun `合成数据能恢复已知星垂dt`() {
        val trueDtDeg = doubleArrayOf(2.974, -0.034, -4.835)
        val trueSv = StarVertical(trueDtDeg.map { Math.toRadians(it) }.toDoubleArray())
        val pts = ArrayList<StarZenithFit.Point>()
        // 多方向、两会话（足够覆盖球面，避免退化方向）
        val dirs = listOf(
            Triple(10.0, 20.0, 0), Triple(80.0, 60.0, 0), Triple(150.0, 75.0, 0), Triple(220.0, 30.0, 0),
            Triple(300.0, 55.0, 0), Triple(45.0, 85.0, 1), Triple(130.0, 40.0, 1), Triple(200.0, 70.0, 1),
            Triple(260.0, 25.0, 1), Triple(330.0, 65.0, 1),
        )
        for ((i, d) in dirs.withIndex()) {
            val upGravity = V.fromRaDec(Math.toRadians(d.first), Math.toRadians(d.second))
            val upStar = trueSv.correctUp(upGravity, null, 90)
            pts.add(StarZenithFit.Point("s${d.third}", upGravity, upStar))
        }
        val fit = StarZenithFit.fit(pts, null, null)
        assertTrue("应能拟合", fit != null)
        fit!!
        println("fit dt=[%.3f, %.3f, %.3f]° rms=%.4f° before=%.4f°".format(
            Math.toDegrees(fit.dtRad[0]), Math.toDegrees(fit.dtRad[1]), Math.toDegrees(fit.dtRad[2]),
            fit.rmsDeg, fit.beforeRmsDeg,
        ))
        for (k in 0..2) assertEquals("dt[$k] 应恢复", trueDtDeg[k], Math.toDegrees(fit.dtRad[k]), 0.05)
        assertTrue("拟合后 RMS 应接近 0", fit.rmsDeg < 0.02)
        assertTrue("拟合前 RMS 应较大(≈星垂模长)", fit.beforeRmsDeg > 3.0)
        assertTrue("10 帧两会话应过安全闸", fit.safe)
    }

    @Test
    fun `安全闸规则与上游一致`() {
        assertTrue(StarZenithFit.safetyReasons(10, 2, 0.5, 1.0).isEmpty())
        assertTrue(StarZenithFit.safetyReasons(7, 2, 0.5, 1.0).any { it.contains("帧数不足") })
        assertTrue(StarZenithFit.safetyReasons(10, 1, 0.5, 1.0).any { it.contains("会话不足") })
        assertTrue(StarZenithFit.safetyReasons(10, 2, 1.2, 1.0).any { it.contains("> 1°") })
        assertTrue(StarZenithFit.safetyReasons(10, 2, 1.0, 0.9).any { it.contains("未优于") })
    }
}
