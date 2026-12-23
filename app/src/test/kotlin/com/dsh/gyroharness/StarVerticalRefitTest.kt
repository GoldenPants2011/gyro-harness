// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.ExtrinsicEstimator
import com.dsh.gyroharness.harness.StarVerticalFit
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 固定新外参（1.37° 手眼）后重拟星垂。
 */
class StarVerticalRefitTest {

    private val dev = File("../field-inbox-device")
    private val inbox = File("../../star-positioning/field-inbox")
    private val backup = File("../../.private/starpos-device-params")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val lat = 30.8
    private val lon = 120.7

    @Test
    fun `固定新外参重拟星垂`() {
        assumeTrue("需要星表与外参包", catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val calib = DeviceCalib.load(backup)
        val newExt = BundleReader.open(File(dev, "ext-032514.zip")).use {
            ExtrinsicEstimator.estimate(it, catalog)
        }.config
        assumeTrue("需要新外参", newExt != null)
        println("新外参 %.3f°（rx=%.5f ry=%.5f rz=%.5f）".format(newExt!!.angleDeg, newExt.rx, newExt.ry, newExt.rz))

        // 日月包：harness 拉回的一批 + 原版 field-inbox 里的 sun-/moon-
        val obsDev = StarVerticalFit.scan(dev, lat, lon, catalog, newExt, calib)
        println("harness 日月包观测 ${obsDev.size} 条")
        obsDev.forEach { println("  %s 实测 %.2f°".format(it.tag, it.altMeasDeg)) }

        val r = StarVerticalFit.fit(obsDev, lat, lon, newExt)
        if (r == null) {
            println("拟合失败（观测 <5）")
            return
        }
        println(
            "重拟星垂：dt=(%.3f, %.3f, %.3f)° · |%.3f°| · 钟差 %+.1f s · rms %.3f° · n=%d".format(
                Math.toDegrees(r.dtRad[0]), Math.toDegrees(r.dtRad[1]), Math.toDegrees(r.dtRad[2]),
                r.magnitudeDeg, r.clockOffsetSec, r.rmsDeg, r.count,
            ),
        )
        r.notes.forEach { println("  ~ $it") }
        println("JSON: " + r.toJson())
        println("（现行 star-vertical: 5.68°，dt_deg=[2.974,-0.034,-4.835]）")
    }
}
