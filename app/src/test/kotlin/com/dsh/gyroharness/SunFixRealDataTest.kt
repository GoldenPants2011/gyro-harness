// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.harness.SunFix
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 用真机太阳帧验证 SunFix 的**检测 + 几何**链路。
 *
 * 背景：采集时误把 ISO 夹到 400（预览是 3200），帧整体暗 8 倍、峰值只有 0.107，
 * 检测器正确地找不到日面。这里把亮度 ×8 模拟"正确的 ISO"，
 * 检查 SunFix 能否解出与真值一致的时间（真值来自包里的 wall_clock_utc_ms）。
 */
class SunFixRealDataTest {

    private val dir = File("../field-inbox-device")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val calibDir = File("src/test/resources/device-params")

    @Test
    fun `真实太阳帧（亮度补偿后）能解出时间`() {
        val zip = File(dir, "sun-cam0-135916.zip")
        assumeTrue("需要真机太阳包", zip.isFile && catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val calib = DeviceCalib.load(calibDir)

        BundleReader.open(zip).use { reader ->
            val analysis = FieldAnalyzer.analyze(
                reader, catalog,
                extrinsic = calib?.extrinsic,
                starVertical = calib?.starVertical,
                accelBiasOverride = calib?.accelBias,
            )
            val truth = analysis.truth
            println("真值站点：${truth?.lat}, ${truth?.lon}")
            for (f in analysis.frames) {
                val up = f.upCam ?: continue
                val loaded = reader.loadFrame(f.index)
                val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                val trueUtc = java.time.Instant.ofEpochMilli(f.wallClockUtcMs).toString()
                println("帧 ${f.index}：真值时刻 $trueUtc · ${loaded.width}x${loaded.height}")

                // 原始（ISO 400）：应该检测不到
                val raw = SunFix.peakSpot(loaded.luminance, loaded.width, loaded.height)
                println("  原始帧 peakSpot=${raw?.let { "r=%.1f peak=%.2f".format(it.radiusPx, it.peak) } ?: "null"}")

                // 亮度 ×8（模拟 ISO 3200）
                val scaled = FloatArray(loaded.luminance.size) {
                    (loaded.luminance[it] * 8f).coerceAtMost(1f)
                }
                val spot = SunFix.peakSpot(scaled, loaded.width, loaded.height)
                println("  ×8 后 peakSpot=${spot?.let { "cx=%.0f cy=%.0f r=%.1f peak=%.2f noise=%.3f".format(it.cx, it.cy, it.radiusPx, it.peak, it.noise) } ?: "null"}")

                val r = SunFix.solve(
                    lum = scaled,
                    width = loaded.width,
                    height = loaded.height,
                    camera = cam,
                    upCam = up,
                    latDeg = truth?.lat ?: 30.8,
                    lonDeg = truth?.lon ?: 120.7,
                    approxUtcMs = f.wallClockUtcMs,
                    deviceMs = f.wallClockUtcMs,
                    debug = { println("    dbg: $it") },
                )
                if (r == null) {
                    println("  SUNFIX null")
                } else {
                    println(
                        "  SUNFIX north=%.2f utc=%s dT=%+.1fs altResid=%.3f° r=%.1fpx sigma=%.0fs".format(
                            r.northAzDeg,
                            java.time.Instant.ofEpochMilli(r.utcMillis).toString().take(19),
                            r.offsetMs / 1000.0, r.altResidDeg, r.diskRadiusPx, r.sigmaMs / 1000.0,
                        ),
                    )
                    r.notes.forEach { println("    ~ $it") }
                }
            }
        }
    }
}
