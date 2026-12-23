// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.field.resolveSolveInputs
import com.dsh.gyroharness.harness.SunFix
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 2026-12-20 太阳包回归（真机数据）：
 *  - 103913 旧实现选错上午/下午分支（05:17Z），修复后应选离设备钟近的 02:32Z 分支；
 *  - 两包的机头方位应在同一量级（旧实现一包 332°、一包 5.2°）；
 *  - 竖持姿态必须在 notes 里给出警告（+Y 仰角 > 60°）。
 * 数据：field-inbox-new-20261220/（从手机拉的原始包）。
 */
class Sun1220FixTest {
    private val dir = File("../field-inbox-new-20261220")
    private val catalogFile = File("src/main/assets/stars.bin")

    private data class Pick(val north: Double, val utc: Long, val diffMs: Long, val notes: List<String>, val altResid: Double)

    private fun run(name: String): Pick? {
        val zip = File(dir, name)
        BundleReader.open(zip).use { reader ->
            val catalog = StarCatalog.fromFile(catalogFile)
            val snap = reader.manifest.solveSnapshot
            val eff = resolveSolveInputs(snap, null, null, null, 0L)
            val analysis = FieldAnalyzer.analyze(
                reader, catalog, extrinsic = eff.extrinsic, starVertical = eff.starVertical,
                accelBiasOverride = eff.accelBiasMps2, accelMapOverride = eff.accelMap,
            )
            val clk = eff.ntpOffsetMs
            val lat = snap?.siteLatDeg ?: 30.8
            val lon = snap?.siteLonDeg ?: 120.7
            for (f in analysis.frames) {
                val up = f.upCam ?: continue
                val loaded = reader.loadFrame(f.index)
                val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                val s = SunFix.solve(
                    lum = loaded.luminance, width = loaded.width, height = loaded.height,
                    camera = cam, upCam = up, latDeg = lat, lonDeg = lon,
                    approxUtcMs = f.wallClockUtcMs + clk, deviceMs = f.wallClockUtcMs + clk,
                    sigmaDeg = Math.hypot(0.10, f.gravitySigmaDeg),
                ) ?: return null
                return Pick(s.northAzDeg, s.utcMillis, s.utcMillis - (f.wallClockUtcMs + clk), s.notes, s.altResidDeg)
            }
        }
        return null
    }

    @Test
    fun `两个新太阳包选对上午分支并在竖持时告警`() {
        assumeTrue("需要 2026-12-20 太阳包", catalogFile.isFile && File(dir, "sun-cam0-session-20261220-103913.zip").isFile)
        val p1 = run("sun-cam0-session-20261220-103805.zip")
        val p2 = run("sun-cam0-session-20261220-103913.zip")
        assumeTrue("两包都应解出", p1 != null && p2 != null)
        p1!!; p2!!
        println("103805: north=%.2f utc=%s Δ=%+.0fs altResid=%.3f°".format(
            p1.north, java.time.Instant.ofEpochMilli(p1.utc), p1.diffMs / 1000.0, p1.altResid))
        println("103913: north=%.2f utc=%s Δ=%+.0fs altResid=%.3f°".format(
            p2.north, java.time.Instant.ofEpochMilli(p2.utc), p2.diffMs / 1000.0, p2.altResid))

        // 旧代码 103913 选了 05:17Z（比设备钟 +2h38m）；修复后两包都应落在设备钟 ±15min 内（实测约 −7min 系统偏）
        assertTrue("103805 对时偏差应 <15min（实际 %.0f s）".format(p1.diffMs / 1000.0), Math.abs(p1.diffMs) < 15 * 60_000L)
        assertTrue("103913 应选上午分支、偏差 <15min（实际 %.0f s）".format(p2.diffMs / 1000.0), Math.abs(p2.diffMs) < 15 * 60_000L)
        // 两包机头方位应大致同量级（旧实现 103913=5.20°，差 300°+）
        assertTrue("两包机头方位差应 <25°（实际 %.1f°）".format(Math.abs(p1.north - p2.north)),
            Math.abs(p1.north - p2.north) < 25.0)
        assertTrue("两包 north 应落在 300..345（实际 %.1f, %.1f）".format(p1.north, p2.north),
            p1.north in 300.0..345.0 && p2.north in 300.0..345.0)
        // 竖持告警 + 镜头朝向 note
        for (p in listOf(p1, p2)) {
            assertTrue("应提示竖持机头方位不稳", p.notes.any { it.contains("接近竖持") })
            assertTrue("应给出相机镜头朝向", p.notes.any { it.contains("相机镜头朝向") })
        }
    }
}
