// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.ExtrinsicEstimator
import com.dsh.gyroharness.field.FieldAnalyzer
import java.io.File
import kotlin.math.abs
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 新旧外参对比：用同一批星图包，看哪个外参让"天顶赤纬差"（自检量）更小。
 */
class ExtrinsicCompareTest {

    private val inbox = File("../../star-positioning/field-inbox")
    private val dev = File("../field-inbox-device")
    private val backupExt = File("../../.private/starpos-device-params/extrinsic.json")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val lat = 30.8
    private val lon = 120.7

    @Test
    fun `新旧外参在同一批星图包上的天顶自检对比`() {
        assumeTrue("需要星表与旧外参", catalogFile.isFile && backupExt.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val oldExt = ExtrinsicConfig.load(backupExt)
        val extZip = File(dev, "ext-032514.zip")
        assumeTrue("需要新外参源包", extZip.isFile)
        val newExt = BundleReader.open(extZip).use { ExtrinsicEstimator.estimate(it, catalog) }.config
        println("旧外参 angle=${oldExt?.angleDeg ?: "无"} 新外参 angle=${newExt?.angleDeg ?: "无"}")

        val zips = inbox.listFiles { f -> f.isFile && f.name.endsWith(".zip") && f.length() > 8_000_000 }
            ?.sortedByDescending { it.lastModified() }
            ?.take(4)
            ?: emptyList()
        for (zip in zips) {
            val old = solve(zip, catalog, oldExt)
            val new = solve(zip, catalog, newExt)
            fun fmt(p: Pair<com.dsh.gyroharness.field.FrameAnalysis, SolveChain.Result>?): String {
                if (p == null) return "匹配失败"
                val zerr = abs(p.second.zenithDecDeg - lat)
                return "matched=%d 天顶差%.3f° 方位=%.2f° | utc=%s dT=%+.1fs σt=%.0fs".format(
                    p.first.matched, zerr, p.second.northAzDeg,
                    java.time.Instant.ofEpochMilli(p.second.utcMillis).toString().take(19),
                    p.second.offsetMs / 1000.0, p.second.sigmaMs / 1000.0,
                )
            }
            println("%s\n  旧: %s\n  新: %s".format(zip.name, fmt(old), fmt(new)))
        }
    }

    private fun solve(
        zip: File,
        catalog: StarCatalog,
        ext: ExtrinsicConfig?,
    ): Pair<com.dsh.gyroharness.field.FrameAnalysis, SolveChain.Result>? {
        return BundleReader.open(zip).use { reader ->
            val analysis = FieldAnalyzer.analyze(reader, catalog, extrinsic = ext)
            val best = analysis.frames.filter { it.reason == null && it.matched >= 4 && it.rotation != null && it.upCam != null }
                .maxByOrNull { it.matched } ?: return@use null
            val up = best.upCam ?: return@use null
            val chain = SolveChain.fromPlate(best.rotation!!, up, lon, lat, best.wallClockUtcMs, best.wallClockUtcMs)
            best to chain
        }
    }
}


