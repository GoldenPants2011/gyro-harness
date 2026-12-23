// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.CameraIntrinsics
import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.harness.MoonFix
import com.dsh.gyroharness.harness.SunFix
import com.dsh.gyroharness.harness.TwoBodyCalib
import com.dsh.gyroharness.harness.TwoBodyFit
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 两体天顶拟合：用已有的日月采集包跑一遍，看能不能解出天顶偏差。
 */
class TwoBodyCalibTest {

    private val dir = File("../field-inbox-device")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val calibDir = File("src/test/resources/device-params")
    private val lat = 30.8
    private val lon = 120.7

    @Test
    fun `日月包拟合天顶偏差`() {
        assumeTrue("需要日月包与星表", catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val calib = DeviceCalib.load(calibDir)
        val zips = dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }
            ?.filter { it.name.startsWith("sun-") || it.name.startsWith("moon-") }
            ?.sortedBy { it.name }
            ?: emptyList()
        println("候选包 ${zips.size} 个")
        val samples = TwoBodyFit.scan(dir, lat, lon, catalog, calib)
        samples.forEach { s ->
            println("  %s az=%.1f° 实测=%.2f° 模型=%.2f° 残差=%+.3f°".format(s.name, s.azDeg, s.measuredAltDeg, s.modelAltDeg, s.residDeg))
        }
        println("可用观测 ${samples.size} 条")
        val r = TwoBodyCalib.fit(TwoBodyFit.toObs(samples))
        if (r == null) { println("拟合失败（观测不足或方位退化）"); return }
        println("天顶偏差：东 %+.3f° 北 %+.3f° · |%.3f°| · 方向 %.0f° · rms %.3f° · n=%d".format(
            r.eastDeg, r.northDeg, r.magnitudeDeg, TwoBodyCalib.directionDeg(r), r.rmsDeg, r.count))
        r.notes.forEach { println("  ~ $it") }
    }
}

