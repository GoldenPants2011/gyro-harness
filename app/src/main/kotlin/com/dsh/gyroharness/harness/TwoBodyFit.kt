// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import java.io.File
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * **两体天顶拟合的观测提取**：只测「天体视高度」，**不反解时间**。
 *
 * 之前的坑：`SunFix/MoonFix.altResidDeg` 是"反解时间之后"的残差，恒等于 0，
 * 不能用于天顶拟合。这里用**参考时刻**（GNSS/设备钟）算模型高度，
 * 残差 = 实测 − 模型，才包含天顶偏差。
 */
object TwoBodyFit {

    data class Sample(
        val name: String,
        /** 天体方位（度，自北向东），用参考时刻算。 */
        val azDeg: Double,
        /** 实测视高度 − 模型视高度（度）。 */
        val residDeg: Double,
        val measuredAltDeg: Double,
        val modelAltDeg: Double,
    )

    /**
     * 从一批日月采集包里提取观测。
     *
     * @param refUtcFor 返回该包的参考时刻（毫秒）；默认用帧的 wallClockUtcMs。
     *                  设备钟有偏差时会同时污染模型高度（≈0.25°/min），
     *                  有 GNSS/NTP 真值时请传真值。
     */
    fun scan(
        dir: File,
        latDeg: Double,
        lonDeg: Double,
        catalog: StarCatalog,
        calib: DeviceCalib?,
        deviceClockOffsetMs: Long = 0L,
    ): List<Sample> = scanFiles(
        dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }?.toList() ?: emptyList(),
        latDeg, lonDeg, catalog, calib, deviceClockOffsetMs,
    )

    fun scanFiles(
        zips: List<File>,
        latDeg: Double,
        lonDeg: Double,
        catalog: StarCatalog,
        calib: DeviceCalib?,
        deviceClockOffsetMs: Long = 0L,
    ): List<Sample> {
        val out = ArrayList<Sample>()
        for (zip in zips.sortedBy { it.name }) {
            val isSun = zip.name.startsWith("sun-")
            val isMoon = zip.name.startsWith("moon-")
            if (!isSun && !isMoon) continue
            runCatching {
                BundleReader.open(zip).use { reader ->
                    val analysis = FieldAnalyzer.analyze(
                        reader, catalog,
                        extrinsic = calib?.extrinsic,
                        starVertical = calib?.starVertical,
                        accelBiasOverride = calib?.accelBias,
                    )
                    val fr = analysis.frames.firstOrNull { it.upCam != null } ?: return@use
                    val loaded = reader.loadFrame(fr.index)
                    val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                    val center = if (isSun) {
                        SunFix.matchedFilterSpot(
                            loaded.luminance, loaded.width, loaded.height,
                            kotlin.math.tan(Moon.SUN_RADIUS_KM / 1.496e8) * cam.fx,
                        )?.let { it.cx to it.cy }
                    } else {
                        Moon.fitDisk(
                            loaded.luminance, loaded.width, loaded.height,
                            minAreaPx = maxOf(32, loaded.width * loaded.height / 20000),
                            minRadiusPx = 2.5,
                        )?.let { it.cx to it.cy }
                    } ?: return@use
                    // 新包的 wallClockUtcMs 已是曝光中点修正 UTC（utcCorrected）；旧包才加钟差回退。
                    val refUtc = fr.wallClockUtcMs + if (fr.utcCorrected) 0L else deviceClockOffsetMs
                    val up = V.unit(fr.upCam!!)
                    val dirCam = V.unit(cam.unproject(center.first, center.second))
                    val altApp = Math.PI / 2 - acos(V.dot(dirCam, up).coerceIn(-1.0, 1.0))
                    val altTrue = altApp - Moon.refractionRad(altApp)
                    val site = Moon.Site(Math.toRadians(latDeg), Math.toRadians(lonDeg))
                    val gast = SkyContext.at(refUtc).gast
                    val eph = if (isSun) Moon.sunEphemerisAt(refUtc) else Moon.ephemerisAt(refUtc)
                    val modelAlt = Moon.altitudeRad(site, eph, refUtc, gast)
                    val az = Math.toDegrees(Moon.azimuthRad(site, eph, gast))
                    val residDeg = Math.toDegrees(altTrue - modelAlt)
                    if (altTrue > Math.toRadians(2.0)) {
                        out.add(Sample(zip.name, az, residDeg, Math.toDegrees(altTrue), Math.toDegrees(modelAlt)))
                    }
                }
            }
        }
        return out
    }

    /** 把观测转成拟合输入。 */
    fun toObs(samples: List<Sample>): List<TwoBodyCalib.Obs> =
        samples.map { TwoBodyCalib.Obs(it.azDeg, it.residDeg, 1.0, it.name) }
}

