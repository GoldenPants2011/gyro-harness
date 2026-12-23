// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.harness.SunFix
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 回归（2026-12-24）：上游 FieldAnalyzer 只在星图有解时填 FrameAnalysis.upModelCam，
 * 太阳/月亮帧没有星解 → upModelCam=null。Activity.solveBundle 必须为这类帧回退
 * FieldAnalyzer.gravityAt 求天顶，否则 SunFix/MoonFix 会被跳过（历史太阳包会“无可用帧”）。
 */
class SolarUpFallbackTest {
    private val dir = File("../field-inbox-new-20261220")
    private val zip = File(dir, "sun-cam0-session-20261220-103913.zip")
    private val catalogFile = File("src/main/assets/stars.bin")

    @Test
    fun `太阳帧无星解时用 gravityAt 回退天顶并解出对时`() {
        assumeTrue("需要历史太阳包", zip.isFile && catalogFile.isFile)
        val calib = DeviceCalib(
            accelBias = doubleArrayOf(0.24842134229320845, -0.1919981363359815, 0.011382759580410351),
            extrinsic = com.dsh.gyroharness.field.ExtrinsicConfig.load(
                File("../docs/diagnostics/active-pair-20261222/extrinsic.json"),
            ),
            starVertical = null,
        )
        BundleReader.open(zip).use { reader ->
            val analysis = FieldAnalyzer.analyze(
                reader, StarCatalog.fromFile(catalogFile),
                extrinsic = calib.extrinsic, starVertical = null,
                accelBiasOverride = calib.accelBias,
            )
            val fr = analysis.frames.firstOrNull()
            assertNotNull("应有分析帧", fr)
            val meta = reader.frameMetas().firstOrNull() ?: return@use
            // 上游行为：没有星解 → upModelCam 为空；Activity 现在会走 gravityAt 回退
            val g = FieldAnalyzer.gravityAt(
                reader.readImu(), meta, reader.manifest.camera?.sensorOrientation ?: 90,
                extrinsic = calib.extrinsic, accelBias = calib.accelBias, accelMap = null,
            )
            assertTrue("太阳帧重力天顶应有效（sigma=%.3f°, static=%s, samples=%d）".format(g.sigmaDeg, g.isStatic, g.samples), g.valid)
            val up = fr!!.upCam ?: g.upCam
            val truth = analysis.truth
            assertNotNull("太阳包应有 GNSS 真值", truth)
            val loaded = reader.loadFrame(fr.index)
            val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
            val s = SunFix.solve(
                lum = loaded.luminance, width = loaded.width, height = loaded.height, camera = cam,
                upCam = up, latDeg = truth!!.lat, lonDeg = truth.lon,
                approxUtcMs = fr.wallClockUtcMs, deviceMs = fr.wallClockUtcMs,
                sigmaDeg = hypot(0.10, fr.gravitySigmaDeg),
            )
            assertNotNull("SunFix 用回退天顶应能解出（此前 upCam=null 直接跳过）", s)
            val errS = abs(s!!.utcMillis - fr.wallClockUtcMs) / 1000.0
            println("SolarUpFallback: upModelCam=%s gravityValid=%s dT=%.1fs north=%.2f".format(
                fr.upCam != null, g.valid, (s.utcMillis - fr.wallClockUtcMs) / 1000.0, s.northAzDeg))
            assertTrue("对时误差应在 10 分钟内（实际 %.1f s）".format(errS), errS < 600.0)
        }
    }
}
