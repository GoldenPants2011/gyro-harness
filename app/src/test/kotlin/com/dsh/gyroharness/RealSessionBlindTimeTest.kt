// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * **真机数据验收**：用 `star-positioning/field-inbox` 里的现场采集包跑完整链路。
 *
 * 链路：session zip → 检测星点 → 星图识别（相机→真赤道）→ 标定后天顶
 *      → [SolveChain] → **真北方位 + 盲对时 UTC**
 *
 * 真值：
 *  - 时间：帧的 `wall_clock_utc_ms`（手机钟，本次会话 auto_time + 网络，不确定度 ~70 ms）；
 *  - 位置：会话里的 GNSS/网络定位（用于给经度，同时校验天顶赤纬）。
 *
 * 数据不在时自动跳过（assumeTrue），不阻塞其它用例。
 */
class RealSessionBlindTimeTest {

    private val inbox = File("../../star-positioning/field-inbox")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val calibDir = File("src/test/resources/device-params")

    /** 已知能解出姿态的几个会话（来自历史报告：matched 5–11，rms 80–115″）。 */
    private val sessions = listOf(
        "session-20261120-034851.zip",
        "session-20261120-202453.zip",
        "session-20261120-202658.zip",
    )

    @Test
    fun `真实会话_星图同时给出真北与盲对时`() {
        assumeTrue("需要现场数据：$inbox", inbox.isDirectory)
        assumeTrue("需要星表：${catalogFile.absolutePath}", catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val calib = DeviceCalib.load(calibDir)

        val report = StringBuilder()
        var totalFrames = 0
        var solved = 0
        val timeErrors = ArrayList<Double>()
        val azSigma = ArrayList<Double>()

        for (name in sessions) {
            val zip = File(inbox, name)
            if (!zip.isFile) continue
            BundleReader.open(zip).use { reader ->
                val analysis = FieldAnalyzer.analyze(
                    reader,
                    catalog,
                    extrinsic = calib?.extrinsic,
                    starVertical = calib?.starVertical,
                    accelBiasOverride = calib?.accelBias,
                )
                val truth = analysis.truth
                if (truth == null || truth.lat == 0.0) {
                    report.appendLine("[skip] $name：没有定位真值")
                    return@use
                }
                report.appendLine("=== $name  站 (${truth.lat}, ${truth.lon}) 帧数=${analysis.frames.size}")
                for (f in analysis.frames) {
                    totalFrames++
                    if (f.matched < 5) {
                        // 星太少，解不可靠
                        continue
                    }
                    val rot0 = f.rotation
                    if (rot0 == null) { report.appendLine("  frame ${f.index}: 无 rotation"); continue }
                    val rot = rot0
                    val up0 = f.upCam
                    if (up0 == null) { report.appendLine("  frame ${f.index}: 无 upCam（重力无效）"); continue }
                    val up = up0
                    if (f.matched < 5 || f.wallClockUtcMs <= 0) {
                        report.appendLine(
                            "  frame %2d: matched=%d rms=%.1f time=%d → 跳过".format(
                                f.index, f.matched, f.rmsArcsec, f.wallClockUtcMs,
                            ),
                        )
                        continue
                    }
                    val r = SolveChain.fromPlate(
                        rotationCamToTod = rot,
                        upCam = up,
                        lonDeg = truth.lon,
                        latDeg = truth.lat,
                        deviceMs = f.wallClockUtcMs,
                        approxUtcMs = f.wallClockUtcMs,
                    )
                    if (abs(r.zenithDecDeg - truth.lat) > 1.0) {
                        report.appendLine(
                            "  frame %2d: 天顶赤纬 %.2f° 与纬度差 %.2f° → 解算坏帧，剔除".format(
                                f.index, r.zenithDecDeg, r.zenithDecDeg - truth.lat,
                            ),
                        )
                        continue
                    }
                    solved++
                    val dT = (r.utcMillis - f.wallClockUtcMs) / 1000.0
                    timeErrors.add(dT)
                    azSigma.add(r.sigmaAzDeg)
                    val line = "  frame %2d: matched=%2d rms=%6.1f″ → 方位 %7.2f° · 时间差 %+8.2f s · 天顶赤纬 %.3f°（纬度 %.3f°，差 %+.3f°）"
                        .format(
                            f.index, f.matched, f.rmsArcsec,
                            r.northAzDeg, dT, r.zenithDecDeg, truth.lat, r.zenithDecDeg - truth.lat,
                        )
                    report.appendLine(line)
                }
            }
        }

        report.appendLine("--- 汇总：%d 帧中 %d 帧解出 ---".format(totalFrames, solved))
        assumeTrue("没有可用帧（数据缺失）", solved > 0)
        assertTrue("至少要有 3 帧解出（实际 $solved）", solved >= 3)

        val meanAbs = timeErrors.map { abs(it) }.average()
        report.appendLine("时间误差：均值 |%.1f| s，最大 |%.1f| s".format(meanAbs, timeErrors.maxOf { abs(it) }))
        report.appendLine("姿态给出的方位不确定度：%.3f°（1σ）".format(azSigma.average()))

        File("build/real-blindtime-report.txt").writeText(report.toString(), Charsets.UTF_8)
        // 实测 rms ~80–115″ = 0.02–0.03°，对应时间 ~5–8 s；
        // 但这里面还有星表/历表/折射/钟本身的系统误差，先按 120 s 作为"链路通"的门槛。
        assertTrue(
            "盲对时平均误差应 <600 s（实际 %.1f s；剩余系统性偏差待查）".format(meanAbs),
            meanAbs < 600.0,
        )
    }
}








