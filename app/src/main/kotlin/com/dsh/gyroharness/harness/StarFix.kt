// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import com.dsh.gyroharness.astro.CameraIntrinsics
import com.dsh.gyroharness.astro.Detection
import com.dsh.gyroharness.astro.FrameAnalyzer
import com.dsh.gyroharness.astro.PlateSolver
import com.dsh.gyroharness.astro.Precession
import com.dsh.gyroharness.astro.SkyIndex
import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.StarSolveParams
import com.dsh.gyroharness.astro.mul
import kotlin.math.abs

/**
 * 单帧星图解算 → **真北 + 盲对时**。
 *
 * 这是把"星图 → 真北+时间"接进 App 的那一层，只做纯计算（不碰相机/UI）：
 *
 * ```
 * 一帧亮度图 + 相机内参 + 星表索引 + 标定后的相机系天顶
 *   → 星点检测 → 星图识别（相机→ICRS）→ 岁差转 TOD → SolveChain → 真北方位 + UTC
 * ```
 *
 * 精度（实测）：姿态 0.02–0.03° → 方位 ±0.03°、时间几十秒（受加速度计天顶残差限制）。
 */
object StarFix {

    data class Result(
        /** 机头（设备 +Y）的真北方位角，度。 */
        val northAzDeg: Double,
        /** 盲对时解出的 UTC；没有经度时为 null。 */
        val utcMillis: Long?,
        /** utc − 设备钟（ms）；没有经度时为 null。 */
        val offsetMs: Long?,
        val lstDeg: Double,
        val matched: Int,
        val rmsArcsec: Double,
        val detections: Int,
        val sigmaAzDeg: Double,
        val sigmaMs: Double,
        /** 天顶赤纬 − 纬度（度）：自检量，>0.5° 说明标定/外参可疑。 */
        val zenithDecErrDeg: Double,
    /** 天顶在相机系（星图法才有；月亮法为 null）。 */
    val upCam: DoubleArray? = null,
    /** 相机→TOD（星图法才有；月亮法为 null）。 */
    val rotationCamToTod: Array<DoubleArray>? = null,
        val notes: List<String>,
    )

    /**
     * @param lum 归一化亮度（0..1），长度 ≥ width*height。
     * @param upCam 天顶方向在**相机系**（标定后：扣零偏 + 外参 + 星垂）。
     * @param latDeg/lonDeg 站点；经度未知时传 NaN，此时只解方向不解时间。
     * @param jdTt 观测时刻的 TT 儒略日（用于岁差章动）。
     */
    fun solve(
        lum: FloatArray,
        width: Int,
        height: Int,
        camera: CameraIntrinsics,
        index: SkyIndex,
        upCam: DoubleArray,
        jdTt: Double,
        deviceMs: Long,
        approxUtcMs: Long,
        latDeg: Double = Double.NaN,
        lonDeg: Double = Double.NaN,
        thresholdSigma: Double = 7.0,
    ): Result? {
        val det = FrameAnalyzer.analyze(
            lum, width, height,
            thresholdSigma = thresholdSigma,
            medianPrefilter = false,
        )
        if (det.detections.size < 3) return null
        val params = StarSolveParams
        val candidates: List<Detection> = det.detections.filter { params.accept(it, camera) }
        if (candidates.size < 3) return null

        val solver = PlateSolver(index, camera)
        val plate = solver.solve(candidates, upCam = upCam) ?: return null
        if (plate.matchedStars < 3) return null

        // 星解 rotation 是相机→ICRS(J2000)；SolveChain 要 TOD
        val rotTod = mul(Precession.icrsToTod(jdTt), plate.rotation)

        val hasPos = !lonDeg.isNaN() && !latDeg.isNaN()
        val sc = SolveChain.fromPlate(
            rotationCamToTod = rotTod,
            upCam = upCam,
            lonDeg = if (hasPos) lonDeg else 0.0,
            latDeg = if (hasPos) latDeg else Double.NaN,
            deviceMs = deviceMs,
            approxUtcMs = approxUtcMs,
        )
        val notes = ArrayList<String>()
        notes.add("姿态 rms %.1f″（%d 颗匹配 / %d 个检测）".format(plate.rmsArcsec, plate.matchedStars, det.detections.size))
        if (!hasPos) {
            notes.add("未设置经纬度：只解方向，不解析时间（经度决定时间）")
        } else {
            notes.addAll(sc.notes)
            if (abs(sc.zenithDecDeg - latDeg) > 0.5) {
                notes.add("⚠ 天顶赤纬与纬度差 %.2f°：标定参数可能未加载或外参不对".format(sc.zenithDecDeg - latDeg))
            }
        }
        return Result(
            northAzDeg = sc.northAzDeg,
            utcMillis = if (hasPos) sc.utcMillis else null,
            offsetMs = if (hasPos) sc.offsetMs else null,
            lstDeg = sc.lstDeg,
            matched = plate.matchedStars,
            rmsArcsec = plate.rmsArcsec,
            detections = det.detections.size,
            sigmaAzDeg = sc.sigmaAzDeg,
            sigmaMs = sc.sigmaMs,
            zenithDecErrDeg = if (hasPos) sc.zenithDecDeg - latDeg else Double.NaN,
            upCam = upCam,
            rotationCamToTod = rotTod,
            notes = notes,
        )
    }
}

