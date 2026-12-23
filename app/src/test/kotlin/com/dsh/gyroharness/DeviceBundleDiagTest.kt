// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 真机包的离线诊断：打印每帧的检测数/匹配数/rms/失败原因，
 * 用来定位"有月亮时解算失败"、"拍完预览无图"这类现场问题。
 */
class DeviceBundleDiagTest {

    private val dir = File("../field-inbox-device")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val calibDir = File("src/test/resources/device-params")

    @Test
    fun `诊断手机上的包`() {
        assumeTrue("需要真机包", dir.isDirectory && catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val calib = DeviceCalib.load(calibDir)
        val zips = dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }?.sortedBy { it.name }
            ?: emptyList()
        assumeTrue("没有 zip", zips.isNotEmpty())

        for (zip in zips) {
            println("======== ${zip.name} ========")
            BundleReader.open(zip).use { reader ->
                val m = reader.manifest
                println("manifest: created=${m.createdAtUtcMs} frames=${m.frames.size}")
                println("frames meta: " + m.frames.joinToString { "wall=${it.wallClockUtcMs}" })
                val analysis = FieldAnalyzer.analyze(
                    reader,
                    catalog,
                    extrinsic = calib?.extrinsic,
                    starVertical = calib?.starVertical,
                    accelBiasOverride = calib?.accelBias,
                    accelMapOverride = null,
                )
                println("truth=${analysis.truth?.lat},${analysis.truth?.lon}")
                for (f in analysis.frames) {
                    println(
                        "  frame#${f.index}: det=${f.detections} matched=${f.matched} rms=%.1f rot=%s up=%s".format(
                            f.rmsArcsec,
                            if (f.rotation == null) "null" else "ok",
                            if (f.upCam == null) "null" else "ok",
                        ),
                    )
                    println("    reason=${f.reason}")
                    // 帧亮度统计 + 圆盘拟合（太阳/月亮入镜时看这个）
                    runCatching {
                        val loaded = reader.loadFrame(f.index)
                        val lum = loaded.luminance
                        var mn = Float.MAX_VALUE; var mx = -Float.MAX_VALUE; var sum = 0.0
                        var sat = 0; var dark = 0
                        for (v in lum) {
                            if (v < mn) mn = v
                            if (v > mx) mx = v
                            sum += v
                            if (v > 0.95f) sat++
                            if (v < 0.05f) dark++
                        }
                        val mean = sum / lum.size
                        println(
                            "    LUM min=%.4f max=%.4f mean=%.4f sat=%.2f%% dark=%.2f%%".format(
                                mn, mx, mean, 100.0 * sat / lum.size, 100.0 * dark / lum.size,
                            ),
                        )
                        for (area in listOf(0, 200, 2000, 20000)) {
                            val d = com.dsh.gyroharness.astro.Moon.fitDisk(
                                lum, loaded.width, loaded.height,
                                minAreaPx = if (area == 0) loaded.width * loaded.height / 500 else loaded.width * loaded.height / area,
                                minRadiusPx = 2.5,
                            )
                            println(
                                "    fitDisk(minArea=w*h/%d): %s".format(
                                    if (area == 0) 500 else area,
                                    if (d == null) "null" else "cx=%.0f cy=%.0f r=%.1f lit=%.2f edge=%.3f inl=%.2f".format(
                                        d.cx, d.cy, d.radiusPx, d.litFraction, d.edgeScore, d.inlierFrac,
                                    ),
                                ),
                            )
                        }
                    }.onFailure { println("    亮度分析失败: ${it.message}") }
                    // 太阳路径：峰值法 + 日心两矢量定姿
                    if (zip.name.startsWith("sun-") && f.upCam != null) {
                        val loaded = runCatching { reader.loadFrame(f.index) }.getOrNull()
                        if (loaded != null) {
                            val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                            val s = com.dsh.gyroharness.harness.SunFix.solve(
                                lum = loaded.luminance,
                                width = loaded.width,
                                height = loaded.height,
                                camera = cam,
                                upCam = f.upCam!!,
                                latDeg = 30.8,
                                lonDeg = 120.7,
                                approxUtcMs = f.wallClockUtcMs,
                                deviceMs = f.wallClockUtcMs,
                                debug = { println("      sun-dbg: $it") },
                            )
                            if (s != null) {
                                println(
                                    "    SUNFIX north=%.2f utc=%s dT=%+.1fs sigma=%.0fs altResid=%.3f r=%.1f peak=%.2f".format(
                                        s.northAzDeg,
                                        java.time.Instant.ofEpochMilli(s.utcMillis).toString().take(19),
                                        s.offsetMs / 1000.0, s.sigmaMs / 1000.0,
                                        s.altResidDeg, s.diskRadiusPx, s.peak,
                                    ),
                                )
                                s.notes.forEach { println("      ~ $it") }
                            } else {
                                println("    SUNFIX null")
                            }
                        }
                    }
                    if (f.reason == null && f.matched >= 5 && f.rotation != null && f.upCam != null) {
                        val sc = com.dsh.gyroharness.astro.SolveChain.fromPlate(
                            rotationCamToTod = f.rotation!!,
                            upCam = f.upCam!!,
                            lonDeg = 120.7,
                            latDeg = 30.8,
                            deviceMs = f.wallClockUtcMs,
                            approxUtcMs = f.wallClockUtcMs,
                        )
                        println(
                            "    STARFIX north=%.2f utc=%s dT=%+.1fs decErr=%+.3f".format(
                                sc.northAzDeg,
                                java.time.Instant.ofEpochMilli(sc.utcMillis).toString().take(19),
                                sc.offsetMs / 1000.0,
                                sc.zenithDecDeg - 30.8,
                            ),
                        )
                    }
                    f.warnings.forEach { println("    · $it") }
                    // 月亮路径（独立于星图解法）
                    val up = f.upCam
                    if (up != null) {
                        val loaded = runCatching { reader.loadFrame(f.index) }.getOrNull()
                        if (loaded != null) {
                            val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                            val m = com.dsh.gyroharness.harness.MoonFix.solve(
                                lum = loaded.luminance,
                                width = loaded.width,
                                height = loaded.height,
                                camera = cam,
                                upCam = up,
                                latDeg = 30.8,
                                lonDeg = 120.7,
                                approxUtcMs = f.wallClockUtcMs,
                                deviceMs = f.wallClockUtcMs,
                                debug = { println("      dbg: $it") },
                            )
                            if (m != null) {
                                println(
                                    "    MOONFIX north=%.2f utc=%s dT=%+.1fs sigma=%.0fs altResid=%.3f".format(
                                        m.northAzDeg,
                                        java.time.Instant.ofEpochMilli(m.utcMillis).toString().take(19),
                                        m.offsetMs / 1000.0, m.sigmaMs / 1000.0, m.altResidDeg,
                                    ),
                                )
                                m.notes.forEach { println("      ~ $it") }
                            } else {
                                println("    MOONFIX null")
                            }
                        }
                    }
                }
            }
        }
    }
}






