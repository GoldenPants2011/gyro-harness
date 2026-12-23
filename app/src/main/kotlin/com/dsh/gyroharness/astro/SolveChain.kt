// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.astro

import kotlin.math.*

/**
 * 一次星图观测 → **真北 + 盲对时**（两者同时出来）。
 *
 * 这是把 §170 的 BlindTime 与寻北接在一起的那一层：
 *
 * ```
 * PlateSolution.rotation (相机→真赤道)  ┐
 * 标定后的天顶 upCam（零偏+外参+星垂）    ├→  天顶在 TOD → 恒星时 LST → UTC
 * 相机朝向 / 外参                        ┘→  真北在设备系方向 → 机头真北方位
 * ```
 *
 * 关键点：**同一帧星图同时定住了"时间"和"方向"**，不需要 GNSS、不需要磁力计。
 * 天顶方向既给出当地时间（RA of zenith = LST），又给出当地北方（天极在地平上的投影）。
 *
 * 精度（姿态 0.03° 时）：方位 ≈0.03°、时间 ≈7 s。
 * **必须**用标定后的天顶：加速度零偏 0.31 m/s² 会带来 1.84° 天顶误差 → 方位错 1.8°、时间错 7 分钟。
 */
object SolveChain {

    data class Result(
        /** 机头（设备 +Y）的真北方位角，度，[0,360)。 */
        val northAzDeg: Double,
        /** 解出的 UTC。 */
        val utcMillis: Long,
        /** utc − 设备钟（正 = 设备钟慢）。 */
        val offsetMs: Long,
        /** 地方恒星时（度）。 */
        val lstDeg: Double,
        /** 方位不确定度（度，1σ）。 */
        val sigmaAzDeg: Double,
        /** 时间不确定度（ms，1σ）。 */
        val sigmaMs: Double,
        /** 天顶在 TOD 中的高度（应等于站点纬度）。 */
        val zenithDecDeg: Double,
        val notes: List<String>,
    )

    /**
     * @param rotationCamToTod `PlateSolution.rotation`：相机 → 当日真赤道。
     * @param upCam 天顶方向在**相机系**中的单位向量；必须是标定后（扣零偏 + 外参 + 星垂）。
     * @param lonDeg 站点经度（度，东正）。
     * @param latDeg 站点纬度（度，北正）；只用于自检，不参与解算。
     * @param deviceMs 设备钟（UTC 毫秒，用来算对时量）。
     * @param approxUtcMs 粗时间（误差几小时以内即可）。
     * @param sigmaArcsec 天顶方向的不确定度（角秒，1σ）。
     */
    fun fromPlate(
        rotationCamToTod: Array<DoubleArray>,
        upCam: DoubleArray,
        lonDeg: Double,
        latDeg: Double,
        deviceMs: Long,
        approxUtcMs: Long,
        sigmaArcsec: Double = 108.0,
    ): Result {
        // 天顶在 TOD：相机→TOD 直接作用在相机系天顶上
        val z = V.unit(matVec(rotationCamToTod, V.unit(upCam)))
        // LST = 天顶在赤道面上的赤经（天极在 TOD 中就是 +Z）
        val lst = norm2pi(atan2(z[1], z[0]))
        val utc = BlindTime.utcFromLst(lst, lonDeg, approxUtcMs)

        // 真北在 TOD：天极方向去掉天顶分量（即天极在地平面上的投影）
        val north = V.unit(doubleArrayOf(-z[0] * z[2], -z[1] * z[2], 1.0 - z[2] * z[2]))
        // 东 = 北 × 上（ENU 右手系）
        val east = doubleArrayOf(
            north[1] * z[2] - north[2] * z[1],
            north[2] * z[0] - north[0] * z[2],
            north[0] * z[1] - north[1] * z[0],
        )

        // 设备 +Y 在 TOD 中的方向：先到相机系（相机朝向 90° 默认），再过外参/相机→TOD 已经在 rotation 里
        val camFromDev = DeviceFrame.cameraFromDevice(DEFAULT_ORIENTATION)
        val yCam = matVec(camFromDev, doubleArrayOf(0.0, 1.0, 0.0))
        val yTod = matVec(rotationCamToTod, yCam)
        var az = Math.toDegrees(atan2(V.dot(east, yTod), V.dot(north, yTod))) % 360.0
        if (az < 0) az += 360.0

        val zenithDec = Math.toDegrees(asin(z[2].coerceIn(-1.0, 1.0)))
        val zdeg = sigmaArcsec / 3600.0
        val sigmaAz = zdeg
        // 时间 σ 的几何因子（2026-12-14 修复）：
        // 天顶方向误差 σ_z 投影到赤经方向会被放大 1/cos(dec)（dec ≈ 天顶赤纬 ≈ 纬度），
        // 再按恒星日 15.041067°/h（不是太阳日 15°/h）换算成 UTC。
        // 旧实现用固定的 σ/15/1000 ms，与纬度无关、也不随姿态/重力误差变化。
        val cosDec = if (latDeg.isNaN()) 1.0 else abs(cos(Math.toRadians(latDeg))).coerceAtLeast(0.05)
        val sigmaRaDeg = zdeg / cosDec
        val sigmaMs = sigmaRaDeg / 15.041067 * 3_600_000.0
        val notes = ArrayList<String>()
        notes.add("天顶赤纬 %.2f° / 站点纬度 %.2f°（差 %.2f° 来自标定与姿态误差）".format(
            zenithDec, latDeg, abs(zenithDec - latDeg),
        ))
        if (abs(zenithDec - latDeg) > 0.5) {
            notes.add("⚠ 天顶赤纬与纬度差 >0.5°：标定参数可能未加载或外参不对")
        }
        notes.add("UT1−UTC 未建模（|dUT1|<0.9 s）")
        notes.add("时间 σ≈%.1f s（天顶 σ=%.1f″ × 赤经几何 1/cosφ=%.2f，恒星日 15.041°/h）".format(
            sigmaMs / 1000.0, sigmaArcsec, 1.0 / cosDec,
        ))
        return Result(
            northAzDeg = az,
            utcMillis = utc,
            offsetMs = utc - deviceMs,
            lstDeg = Math.toDegrees(lst),
            sigmaAzDeg = sigmaAz,
            sigmaMs = sigmaMs,
            zenithDecDeg = zenithDec,
            notes = notes,
        )
    }

    private const val DEFAULT_ORIENTATION = 90

    private fun matVec(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(
        m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
        m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
        m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
    )
}
