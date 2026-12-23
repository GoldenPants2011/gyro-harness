// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.ExtrinsicEstimator
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.harness.StarVerticalFit
import com.dsh.gyroharness.harness.TwoBodyCalib
import java.io.File
import kotlin.math.abs
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 外参「表示方式」对比：
 *  A. m 矩阵（现行文件；显示 3.99°，真实转角 4.89°）
 *  B. 小旋转 rx/ry/rz（同一份文件的向量，模长 5.64°；m=null 时才走这条）
 *  C. 手眼标定（1.37°，来自 ext-cam0-20261207-032514）
 *
 * 评价：
 *  1) 星图包：|天顶赤纬 − 站点纬度|（越小越好）+ 匹配星数
 *  2) 日月包：视高度残差 rms（越小越好）
 */
class ExtrinsicReprCompareTest {

    private val dev = File("../field-inbox-device")
    private val backup = File("../../.private/starpos-device-params")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val lat = 30.8
    private val lon = 120.7

    @Test
    fun `三种外参表示在星图与日月数据上的表现`() {
        assumeTrue(
            "需要星表与设备参数",
            catalogFile.isFile && File(backup, "extrinsic.json").isFile,
        )
        val catalog = StarCatalog.fromFile(catalogFile)
        val calib = DeviceCalib.load(backup)
        val old = calib?.extrinsic
        assumeTrue("需要旧外参", old != null)
        val handEye = BundleReader.open(File(dev, "ext-032514.zip")).use {
            ExtrinsicEstimator.estimate(it, catalog)
        }.config
        assumeTrue("需要手眼外参", handEye != null)

        val variants = linkedMapOf(
            "A m矩阵(显示3.99/真实4.89)" to old!!,
            "B 小旋转(5.64)" to ExtrinsicConfig(old.rx, old.ry, old.rz, note = "rv-only", source = "test", m = null),
            "C 手眼(1.37)" to handEye!!,
        )

        // ---------- 1) 星图 ----------
        val starZips = (dev.listFiles { f -> f.isFile && f.name.endsWith(".zip") }?.toList() ?: emptyList())
            .filter { it.name.startsWith("star-") || it.name in setOf("s1912.zip", "star4217.zip", "star5615.zip") }
            .sortedBy { it.name }
            .take(12)
        println("星图包 ${starZips.size} 个：" + starZips.joinToString { it.name })

        for ((name, cfg) in variants) {
            val errs = ArrayList<Double>()
            val matches = ArrayList<Int>()
            for (z in starZips) {
                runCatching {
                    BundleReader.open(z).use { reader ->
                        val month = java.time.Instant.ofEpochMilli(reader.manifest.createdAtUtcMs)
                            .atZone(java.time.ZoneId.of("Asia/Shanghai")).monthValue
                        val a = FieldAnalyzer.analyze(reader, catalog, extrinsic = cfg, starVertical = null)
                        val best = a.frames.filter { it.reason == null && it.matched >= 4 && it.rotation != null && it.upCam != null }
                            .maxByOrNull { it.matched } ?: return@use
                        val ch = SolveChain.fromPlate(
                            best.rotation!!, best.upCam!!, lon, lat, best.wallClockUtcMs, best.wallClockUtcMs,
                        )
                        val e = abs(ch.zenithDecDeg - lat)
                        errs.add(e)
                        matches.add(best.matched)
                        println("    明细 %s [%d月] 天顶差 %.3f° 匹配 %d".format(z.name, month, e, best.matched))
                    }
                }
            }
            println(
                "星图 %s : n=%d 天顶差中位 %.3f° 平均 %.3f° | 匹配中位 %d".format(
                    name, errs.size, med(errs), errs.average(), medInt(matches),
                ),
            )
        }

        // ---------- 2) 日月 ----------
        val dmZips = (dev.listFiles { f ->
            f.isFile && f.name.endsWith(".zip") && (f.name.startsWith("sun-") || f.name.startsWith("moon-"))
        }?.toList() ?: emptyList()).sortedBy { it.name }
        println("日月包 ${dmZips.size} 个")

        for ((name, cfg) in variants) {
            val samples = runCatching {
                StarVerticalFit.scanFiles(dmZips, lat, lon, catalog, cfg, calib)
            }.getOrDefault(emptyList())
            if (samples.isEmpty()) {
                println("日月 %s : 无观测".format(name))
                continue
            }
            val site = Moon.Site(Math.toRadians(lat), Math.toRadians(lon))
            val obsList = samples.map { o ->
                val gast = SkyContext.at(o.utcMs).gast
                val eph = if (o.tag.startsWith("sun-")) Moon.sunEphemerisAt(o.utcMs) else Moon.ephemerisAt(o.utcMs)
                val model = Math.toDegrees(Moon.altitudeRad(site, eph, o.utcMs, gast))
                val az = Math.toDegrees(Moon.azimuthRad(site, eph, gast))
                TwoBodyCalib.Obs(az, o.altMeasDeg - model, 1.0, o.tag)
            }
            val resid = obsList.map { kotlin.math.abs(it.residualDeg) }
            val rms = kotlin.math.sqrt(resid.map { it * it }.average())
            val fit = TwoBodyCalib.fit(obsList)
            println(
                "日月 %s : n=%d 残差 rms %.3f° 中位 %.3f° | 两体拟合 |b| %s rms %s".format(
                    name, samples.size, rms, med(resid),
                    fit?.let { "%.3f°".format(it.magnitudeDeg) } ?: "—",
                    fit?.let { "%.3f°".format(it.rmsDeg) } ?: "—",
                ),
            )
        }
    }

    private fun med(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]
    private fun medInt(v: List<Int>): Int = if (v.isEmpty()) 0 else v.sorted()[v.size / 2]
}

