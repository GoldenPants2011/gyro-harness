// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import com.dsh.gyroharness.astro.FrameAnalyzer
import com.dsh.gyroharness.astro.PlateSolution
import com.dsh.gyroharness.astro.PlateSolver
import com.dsh.gyroharness.astro.Precession
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.SkyIndex
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.astro.StarSolveParams
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.astro.apply
import com.dsh.gyroharness.astro.mul
import com.dsh.gyroharness.astro.transpose
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.field.StarVertical
import java.io.File
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 星图天顶法星垂拟合（移植自 star-positioning `StarVerticalTool.fit`，含 2026-12-21 ICRS→TOD 修复）。
 *
 * 观测：每帧「重力天顶 upGravity（相机系，未加星垂）」与「星图天顶 upStar（相机系）」配对；
 * 未知量：设备系小旋转 dt（星垂）；目标是 dt 修正后的重力天顶与星图天顶夹角平方均值最小。
 *
 * **2026-12-21 修复的坐标系 bug（star-positioning audit §8）**：
 *   - `PlateSolver.solve` 的 `sol.rotation` 是 camera→ICRS(J2000)；
 *   - 真值天顶 `upTod = fromRaDec(GAST+lon, lat)` 是 TOD（真赤道真春分点）；
 *   - 旧代码 `upStar = (sol.rotation)ᵀ · upTod` 漏了 `Precession.icrsToTod(jdTt)`，坐标系差约 0.35°
 *     （随天区/日期变化），会被误拟进星垂 dt；
 *   - 正确：`rotTod = Precession.icrsToTod(jdTt) · sol.rotation`，`upStar = unit(rotTodᵀ · upTod)`。
 * 与 `FieldAnalyzer` 星光定位（`rotTod = P·plate.rotation`）保持一致。
 */
object StarZenithFit {

    data class Point(
        val session: String,
        /** 重力方向（相机系，已扣零偏+外参，未加星垂）。 */
        val upGravity: DoubleArray,
        /** 星图天顶（相机系，TOD 修正后）。 */
        val upStar: DoubleArray,
        val orientation: Int = 90,
    )

    data class Result(
        /** 设备系小旋转（弧度），可直接写 star-vertical.json 的 dt_deg。 */
        val dtRad: DoubleArray,
        val frames: Int,
        val sessions: Int,
        val rmsDeg: Double,
        val beforeRmsDeg: Double,
        val magnitudeDeg: Double,
        /** 自动写入安全闸（帧数/会话数/RMS 不退化），空 = 通过。 */
        val reasons: List<String> = emptyList(),
    ) {
        val safe: Boolean get() = reasons.isEmpty()

        fun toStarVertical(extrinsicFingerprint: String = ""): StarVertical = StarVertical(
            dtRad = dtRad.copyOf(),
            note = "星图天顶法：%d 帧 / %d 包，星图天顶残差 %.2f°（修正前 %.2f°）".format(frames, sessions, rmsDeg, beforeRmsDeg),
            source = "star-zenith-fit",
            extrinsicFingerprint = extrinsicFingerprint,
        )

        fun summary(): String = "|%.2f°| dt=[%.3f, %.3f, %.3f]° · 星图天顶 RMS %.3f°（修正前 %.3f°）· %d 帧 / %d 包".format(
            magnitudeDeg,
            Math.toDegrees(dtRad[0]), Math.toDegrees(dtRad[1]), Math.toDegrees(dtRad[2]),
            rmsDeg, beforeRmsDeg, frames, sessions,
        )
    }

    /**
     * 星图天顶 → 相机系（正确版）：rotTod = P_icrsToTod(jdTt) · rotationIcrs；upStar = unit(rotTodᵀ · upTod)。
     * @param rotationIcrs PlateSolution.rotation（camera→ICRS J2000）
     * @param jdTt 观测时刻 TT 儒略日（SkyContext.at(utcMs).jdTt）
     * @param upTod 真值天顶（TOD），由 GAST+经度/纬度 得到
     */
    fun starZenithInCam(rotationIcrs: Array<DoubleArray>, jdTt: Double, upTod: DoubleArray): DoubleArray {
        val rotTod = mul(Precession.icrsToTod(jdTt), rotationIcrs)
        return V.unit(apply(transpose(rotTod), upTod))
    }

    /** 自动写入安全闸（与 star-positioning 保持一致）：空列表才通过。 */
    fun safetyReasons(frames: Int, sessions: Int, rmsDeg: Double, beforeRmsDeg: Double): List<String> {
        val reasons = ArrayList<String>()
        if (frames < 8) reasons.add("帧数不足（$frames < 8）")
        if (sessions < 2) reasons.add("会话不足（$sessions < 2）")
        if (rmsDeg > 1.0) reasons.add("星图天顶 RMS %.2f° > 1°".format(rmsDeg))
        if (rmsDeg > beforeRmsDeg + 0.01) {
            reasons.add("未优于当前星垂（%.2f° vs %.2f°）".format(rmsDeg, beforeRmsDeg))
        }
        return reasons
    }

    /**
     * 从星光采集包提取「重力天顶 vs 星图天顶」配对点。
     * 每包取可信 GNSS 真值（仅用于把星图天顶转到当地天顶），逐帧星图识别，匹配 ≥4 颗星的帧入样。
     */
    fun scanFiles(
        zips: List<File>,
        catalog: StarCatalog,
        extrinsic: ExtrinsicConfig?,
        calib: DeviceCalib? = null,
        accelMap: DoubleArray? = null,
        orientation: Int = 90,
        maxFrames: Int = 80,
    ): List<Point> {
        val index = SkyIndex(catalog)
        val out = ArrayList<Point>()
        for (zip in zips.sortedBy { it.name }) {
            runCatching {
                BundleReader.open(zip).use { r ->
                    val intr = r.manifest.intrinsics ?: return@use
                    val imu = r.readImu()
                    val truth = r.readGnss().lastOrNull { it.trusted } ?: return@use
                    val orient = r.manifest.camera?.sensorOrientation ?: orientation
                    for (meta in r.frameMetas()) {
                        if (out.size >= maxFrames) break
                        val f = runCatching { r.loadFrame(meta.index) }.getOrNull() ?: continue
                        val cam = intr.toCameraIntrinsics(f.width, f.height)
                        val gravity = FieldAnalyzer.gravityAt(
                            imu, meta, orient, extrinsic = extrinsic,
                            accelBias = calib?.accelBias, accelMap = accelMap,
                        )
                        if (!gravity.valid) continue
                        val solver = PlateSolver(
                            index, cam,
                            triangleMagLimit = StarSolveParams.triangleMag(cam),
                            maxResidualArcsec = max(60.0, 2.0 * 206264.8 / cam.fx),
                        )
                        var plate: PlateSolution? = null
                        for (sig in doubleArrayOf(7.0, 5.5, 4.0, 9.0)) {
                            val det = FrameAnalyzer.analyze(
                                f.luminance, f.width, f.height,
                                thresholdSigma = sig, medianPrefilter = false,
                            )
                            val p = runCatching {
                                solver.solve(
                                    det.detections.filter { StarSolveParams.accept(it, cam) },
                                    maxImageStars = StarSolveParams.maxImageStars(cam),
                                    matchToleranceDeg = StarSolveParams.matchToleranceDeg(cam),
                                    upCam = gravity.upCam,
                                )
                            }.getOrNull() ?: continue
                            if (plate == null || p.matchedStars > plate!!.matchedStars) plate = p
                            if (p.matchedStars >= 5) break
                        }
                        val sol = plate ?: continue
                        if (sol.matchedStars < 4) continue
                        val context = SkyContext.at(meta.utcMs)
                        val upTod = V.fromRaDec(
                            context.gast + Math.toRadians(truth.lon), Math.toRadians(truth.lat),
                        )
                        out.add(
                            Point(
                                session = zip.name.removeSuffix(".zip"),
                                upGravity = V.unit(gravity.upCam),
                                upStar = starZenithInCam(sol.rotation, context.jdTt, upTod),
                                orientation = orient,
                            ),
                        )
                    }
                }
            }
        }
        return out
    }

    /** 以当前星垂与零为初值做坐标下降，最小化星图天顶夹角 RMS。 */
    fun fit(
        points: List<Point>,
        extrinsic: ExtrinsicConfig?,
        current: StarVertical? = null,
        orientation: Int = 90,
    ): Result? {
        if (points.size < 5) return null
        fun cost(deg: DoubleArray): Double {
            val sv = StarVertical(
                doubleArrayOf(Math.toRadians(deg[0]), Math.toRadians(deg[1]), Math.toRadians(deg[2])),
            )
            var sum = 0.0
            for (p in points) {
                val up = sv.correctUp(p.upGravity, extrinsic, p.orientation)
                val a = V.angle(up, p.upStar)
                sum += a * a
            }
            return sum / points.size
        }
        val starts = ArrayList<DoubleArray>()
        if (current != null) {
            starts.add(
                doubleArrayOf(
                    Math.toDegrees(current.dtRad[0]),
                    Math.toDegrees(current.dtRad[1]),
                    Math.toDegrees(current.dtRad[2]),
                ),
            )
        }
        starts.add(doubleArrayOf(0.0, 0.0, 0.0))
        var best = starts.minByOrNull { cost(it) } ?: doubleArrayOf(0.0, 0.0, 0.0)
        var step = 2.0
        repeat(60) {
            var improved = false
            for (axis in 0..2) for (sign in doubleArrayOf(-1.0, 1.0)) {
                val cand = best.copyOf()
                cand[axis] += sign * step
                if (cost(cand) + 1e-12 < cost(best)) {
                    best = cand
                    improved = true
                }
            }
            if (!improved) step *= 0.5
            if (step < 0.01) return@repeat
        }
        val curDeg = current?.let {
            doubleArrayOf(
                Math.toDegrees(it.dtRad[0]),
                Math.toDegrees(it.dtRad[1]),
                Math.toDegrees(it.dtRad[2]),
            )
        }
        val before = Math.toDegrees(sqrt(cost(curDeg ?: doubleArrayOf(0.0, 0.0, 0.0))))
        val rms = Math.toDegrees(sqrt(cost(best)))
        // best 已经是度；这里不能再 toDegrees（否则 5.7° 会算成 325° 被误拒）
        val magnitude = sqrt(best[0] * best[0] + best[1] * best[1] + best[2] * best[2])
        if (magnitude > 15.0) return null
        val sessions = points.map { it.session }.distinct().size
        val reasons = safetyReasons(points.size, sessions, rms, before)
        return Result(
            dtRad = doubleArrayOf(Math.toRadians(best[0]), Math.toRadians(best[1]), Math.toRadians(best[2])),
            frames = points.size,
            sessions = sessions,
            rmsDeg = rms,
            beforeRmsDeg = before,
            magnitudeDeg = magnitude,
            reasons = reasons,
        )
    }
}
