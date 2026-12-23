// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import java.io.File
import kotlin.math.abs
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * **全量扫场**：把 field-inbox 里所有 session zip 都跑一遍，
 * 每帧用 [SolveChain] 从星图旋转 + 标定后天顶解出 UTC，与帧的墙钟比。
 *
 * 输出 `app/build/all-sessions-blindtime.tsv`（逐帧）+ `...-summary.tsv`（逐会话），
 * 并带上 manifest 里的钟状态，用来分离"钟偏差"与"星垂残差"。
 *
 * 耗时长（每个会话数秒），单独一个类，不放在常规回归里跑。
 */
class AllSessionsBlindTimeSweepTest {

    private val inbox = File("../../star-positioning/field-inbox")
    private val catalogFile = File("src/main/assets/stars.bin")
    private val calibDir = File("src/test/resources/device-params")
    private val outDir = File("build")

    @Test
    fun `全量会话盲对时扫描`() {
        assumeTrue("需要现场数据", inbox.isDirectory && catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val calib = DeviceCalib.load(calibDir)

        val zips = inbox.listFiles { f -> f.isFile && f.name.endsWith(".zip") }
            ?.sortedBy { it.name } ?: emptyList()
        assumeTrue("没有会话 zip", zips.isNotEmpty())
        println("共 ${zips.size} 个会话")

        val frameTsv = File(outDir, "all-sessions-blindtime.tsv")
        val sumTsv = File(outDir, "all-sessions-blindtime-summary.tsv")
        frameTsv.writeText(
            "session\tframe\tmatched\trms_arcsec\tdT_s\tdec_err_deg\tclock_unc_ms\tstale\tlast_sync_age_min\n",
            Charsets.UTF_8,
        )
        sumTsv.writeText(
            "session\tframes_solved\tmedian_dT_s\tmin_dT_s\tmax_dT_s\tmedian_dec_err_deg\tclock_unc_ms\tstale\tlast_sync_age_min\n",
            Charsets.UTF_8,
        )

        var done = 0
        for (zip in zips) {
            done++
            try {
                BundleReader.open(zip).use { reader ->
                    val analysis = FieldAnalyzer.analyze(
                        reader,
                        catalog,
                        extrinsic = calib?.extrinsic,
                        starVertical = calib?.starVertical,
                        accelBiasOverride = calib?.accelBias,
                        // 原项目 §97.3 用星空天顶拟合的 3×3 刻度/串扰映射（会话级 CV: 1.18°→0.49°）
                        // 消融实验结论：S 已被墙钟真值否定（p50 94→181 s），默认不启用；
                        // 需要复现时把下面这行改成 accelMapOverride = ACCEL_MAP_S
                        accelMapOverride = null,
                    )
                    val truth = analysis.truth
                    if (truth == null || truth.lat == 0.0) {
                        println("[$done/${zips.size}] ${zip.name}：无定位真值，跳过")
                        return@use
                    }
                    val clock = clockInfoOf(reader.manifest.clock, analysis.createdAtUtcMs)
                    val dTs = ArrayList<Double>()
                    val decErrs = ArrayList<Double>()
                    val lines = StringBuilder()
                    for (f in analysis.frames) {
                        val rot = f.rotation ?: continue
                        val up = f.upCam ?: continue
                        if (f.matched < 5 || f.wallClockUtcMs <= 0) continue
                        val r = SolveChain.fromPlate(
                            rotationCamToTod = rot,
                            upCam = up,
                            lonDeg = truth.lon,
                            latDeg = truth.lat,
                            deviceMs = f.wallClockUtcMs,
                            approxUtcMs = f.wallClockUtcMs,
                        )
                        val decErr = r.zenithDecDeg - truth.lat
                        if (abs(decErr) > 1.0) continue // 自检剔除坏帧
                        val dT = (r.utcMillis - f.wallClockUtcMs) / 1000.0
                        dTs.add(dT)
                        decErrs.add(decErr)
                        lines.append(
                            "%s\t%d\t%d\t%.1f\t%.2f\t%.3f\t%.0f\t%d\t%.1f\n".format(
                                zip.name.removeSuffix(".zip"), f.index, f.matched, f.rmsArcsec,
                                dT, decErr, clock.uncMs, if (clock.stale) 1 else 0, clock.syncAgeMin,
                            ),
                        )
                    }
                    if (dTs.isNotEmpty()) {
                        frameTsv.appendText(lines.toString(), Charsets.UTF_8)
                        val sorted = dTs.sorted()
                        val med = sorted[sorted.size / 2]
                        sumTsv.appendText(
                            "%s\t%d\t%.2f\t%.2f\t%.2f\t%.3f\t%.0f\t%d\t%.1f\n".format(
                                zip.name.removeSuffix(".zip"), dTs.size, med, sorted.first(), sorted.last(),
                                decErrs.sorted()[decErrs.size / 2], clock.uncMs,
                                if (clock.stale) 1 else 0, clock.syncAgeMin,
                            ),
                            Charsets.UTF_8,
                        )
                        println(
                            "[$done/${zips.size}] %s：%d 帧，中位 dT %+.1f s，倾角差 %.2f°".format(
                                zip.name, dTs.size, med, decErrs.sorted()[decErrs.size / 2],
                            ),
                        )
                    } else {
                        println("[$done/${zips.size}] ${zip.name}：无可用帧")
                    }
                }
            } catch (e: Throwable) {
                println("[$done/${zips.size}] ${zip.name}：异常 ${e::class.java.simpleName}: ${e.message}")
            }
        }
        println("完成：$frameTsv")
    }

    companion object {
        /** 原项目 §97.3 拟合出的加速度计刻度/串扰映射（行优先）。 */
        private val ACCEL_MAP_S = doubleArrayOf(
            1.0166, 0.0748, 0.0072,
            -0.0776, 0.9888, -0.0472,
            0.0069, 0.0423, 1.0018,
        )
    }

    private class ClockInfo(val uncMs: Double, val stale: Boolean, val syncAgeMin: Double)

    private fun clockInfoOf(m: Map<String, Any?>, created: Long): ClockInfo {
        fun num(k: String, d: Double): Double = (m[k] as? Number)?.toDouble() ?: d
        val unc = num("uncertainty_ms", -1.0)
        val stale = (m["stale"] as? Boolean) ?: false

        val lastSync = num("last_sync_utc_ms", 0.0)
        val ageMin = if (lastSync > 0) (created - lastSync) / 60_000.0 else -1.0
        return ClockInfo(unc, stale, ageMin)
    }
}




