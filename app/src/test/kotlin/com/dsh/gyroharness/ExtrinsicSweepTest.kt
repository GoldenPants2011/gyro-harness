// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.FieldAnalyzer
import java.io.File
import kotlin.math.abs
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 外参扫描：在 3.99°（两体拟合）与 1.37°（手眼标定）之间线性插值，
 * 分别对 **11 月历史星包** 与 **12 月星包** 评价，看各自的最优 t。
 *
 * 评价量：|天顶赤纬 − 站点纬度|（越小越好）与 真北方位。
 */
class ExtrinsicSweepTest {

    private val nov = File("../../star-positioning/field-inbox")
    private val dec = File("../field-inbox-device")
    private val backupExt = File("../../.private/starpos-device-params/extrinsic.json")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val lat = 30.8
    private val lon = 120.7

    @Test
    fun `外参线性扫描_对比11月与12月`() {
        assumeTrue("需要星表与外参", catalogFile.isFile && backupExt.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val oldCfg = ExtrinsicConfig.load(backupExt)
        assumeTrue("需要新外参源包", File(dec, "ext-032514.zip").isFile)
        val newCfg = BundleReader.open(File(dec, "ext-032514.zip"))
            .use { com.dsh.gyroharness.field.ExtrinsicEstimator.estimate(it, catalog) }.config
        println("旧 %.3f° 新 %.3f°".format(oldCfg?.angleDeg ?: 0.0, newCfg?.angleDeg ?: 0.0))
        if (oldCfg == null || newCfg == null) return

        val novBundles = nov.listFiles { f ->
            f.isFile && f.name.endsWith(".zip") && f.length() > 8_000_000 &&
                (f.name.startsWith("session-20261119") || f.name.startsWith("session-2026112"))
        }?.sortedBy { it.name }?.take(3) ?: emptyList()
        val decBundles = listOf("s1912.zip", "star4217.zip", "star5615.zip")
            .map { File(dec, it) }.filter { it.isFile }
        println("11月包 ${novBundles.size} 个；12月包 ${decBundles.size} 个")

        for (t in listOf(-1.0, -0.5, 0.0, 0.5, 1.0, 1.5, 2.0, 3.0)) {
            val cfg = ExtrinsicConfig(
                rx = oldCfg.rx + t * (newCfg.rx - oldCfg.rx),
                ry = oldCfg.ry + t * (newCfg.ry - oldCfg.ry),
                rz = oldCfg.rz + t * (newCfg.rz - oldCfg.rz),
                note = "sweep t=$t",
                source = "sweep",
            )
            val novE = novBundles.mapNotNull { eval(it, catalog, cfg) }
            val decE = decBundles.mapNotNull { eval(it, catalog, cfg) }
            println(
                "t=%.2f ang=%.2f° | 11月 天顶差中位 %.3f° 方位中位 %.2f° (n=%d) | 12月 天顶差中位 %.3f° 方位中位 %.2f° (n=%d)"
                    .format(
                        t, cfg.angleDeg,
                        med(novE.map { it.first }), med(novE.map { it.second }), novE.size,
                        med(decE.map { it.first }), med(decE.map { it.second }), decE.size,
                    ),
            )
        }
    }

    /** @return (天顶赤纬差, 真北方位) */
    private fun eval(zip: File, catalog: StarCatalog, cfg: ExtrinsicConfig): Pair<Double, Double>? =
        runCatching {
            BundleReader.open(zip).use { reader ->
                val a = FieldAnalyzer.analyze(reader, catalog, extrinsic = cfg)
                val best = a.frames.filter { it.reason == null && it.matched >= 4 && it.rotation != null && it.upCam != null }
                    .maxByOrNull { it.matched } ?: return@use null
                val ch = SolveChain.fromPlate(
                    best.rotation!!, best.upCam!!, lon, lat, best.wallClockUtcMs, best.wallClockUtcMs,
                )
                abs(ch.zenithDecDeg - lat) to ch.northAzDeg
            }
        }.getOrNull()

    private fun med(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]
}

