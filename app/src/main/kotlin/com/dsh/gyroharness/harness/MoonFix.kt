// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import com.dsh.gyroharness.astro.BlindTime
import com.dsh.gyroharness.astro.CameraIntrinsics
import com.dsh.gyroharness.astro.EphemerisProvider
import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.MoonObservation
import com.dsh.gyroharness.astro.MoonQuality
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.V
import kotlin.math.acos
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * **月亮定北 + 盲对时**：一帧月面 → 真北 + UTC。
 *
 * 与星图法同构，但用的是"月心方向 + 天顶"两矢量定姿：
 * ```
 * 月面圆拟合（fitDisk）           → 月心在相机系的方向
 * 天顶（标定后的加速度）           → 相机系的"上"
 * 月面质量门控（MoonQuality）      → 拒绝薄云/遮挡/贴边/过曝
 * 高度角 → 反查时刻（扫描+细化）    → UTC
 * 月心+天顶 两矢量 → 相机姿态       → 真北
 * ```
 *
 * 为什么必须有专用路径：月亮是**延展天体**，星图解法会被月面/月光冲淡
 * （实测 det=75 但 matched=4）；而月面圆拟合只需要一个亮盘。
 *
 * 适用：弦月、满月、白天可见的月亮（门控用的是**亮部占比**与**边缘对比度**，
 * 满月与娥眉月都能通过；白天只要月面比天空亮即可）。
 *
 * 局限：
 * - 需要**已知纬度**（本 App 有定位）；经度只影响时间；
 * - 单帧高度角在"中天附近"时间灵敏度低（dAlt/dt≈0），σ 会变大，会如实报告；
 * - 升/落两个时刻同一高度角：取离设备钟更近的那个，并报告另一个。
 *
 * 星历与高度约定（2026-12-25 统一）：用 `EphemerisProvider.moonApparentTopocentric` 得到
 * 含光行时/站心视差/周年光行差的 TOD 站心视位置；观测高度先扣大气折射，模型直接用
 * [Moon.geometricAltitudeRad]（不含折射/视差）。不要再对站心视位置调用 `Moon.altitudeRad`
 * （它会再加一次简化视差与折射）。
 */
object MoonFix {

    data class Result(
        /** 机头（设备 +Y）真北方位，度，[0,360)。 */
        val northAzDeg: Double,
        val utcMillis: Long,
        /** utc − 设备钟（正 = 手机钟慢）。 */
        val offsetMs: Long,
        val lstDeg: Double,
        val sigmaAzDeg: Double,
        val sigmaMs: Double,
        /** 实测高度 − 模型高度（度），应接近 0。 */
        val altResidDeg: Double,
        val diskRadiusPx: Double,
        val litFraction: Double,
        /** 同一高度角的另一个时刻（升/落对偶）；无则 Long.MIN_VALUE。 */
        val alternativeUtcMillis: Long,
        val notes: List<String>,
    )

    private const val DEFAULT_ORIENTATION = 90

    /**
     * @param upCam 天顶在相机系。生产分支（Activity/离线评测的日月帧）由 `gravityAt` 回退给出：
     *   只含 active 外参 + 加速度零偏 + AccelMap，**不叠星垂**（星垂只属星光分支）；测试也可传标定后的天顶。
     * @param latDeg 站点纬度（北正）；必需。
     * @param lonDeg 站点经度（东正）；只影响时间。
     * @param approxUtcMs 粗时刻（几小时内即可），用于选升/落分支。
     * @param deviceMs 设备钟（算对时量用）。
     */
    fun solve(
        lum: FloatArray,
        width: Int,
        height: Int,
        camera: CameraIntrinsics,
        upCam: DoubleArray,
        latDeg: Double,
        lonDeg: Double,
        approxUtcMs: Long,
        deviceMs: Long,
        sigmaDeg: Double = 0.05,
        debug: (String) -> Unit = {},
    ): Result? {
        if (latDeg.isNaN() || latDeg == 0.0) return null
        // 月亮盘很小：默认 minArea=w*h/500 会把它当噪声（分析器同款阈值）
        val minArea = maxOf(32, width * height / 20000)
        val disk = Moon.fitDisk(lum, width, height, minAreaPx = minArea, minRadiusPx = 2.5)
            ?: run { debug("fitDisk=null (minArea=$minArea)"); return null }
        val ephemApprox = runCatching {
            EphemerisProvider.moonApparentTopocentric(approxUtcMs, latDeg, lonDeg)
        }.getOrNull() ?: return null
        val expectedPx = tan(ephemApprox.angularRadiusRad) * camera.fx
        // 质量门控：云/雾/遮挡/贴边/过曝（沿用原项目 MoonQuality 的判据）
        val obs = MoonObservation(
            utcMillis = approxUtcMs,
            gast = SkyContext.at(approxUtcMs).gast,
            altRad = 0.0,
            disk = disk,
            expectedRadiusPx = expectedPx,
            expectedLitFraction = ephemApprox.illuminatedFraction,
        )
        val verdict = MoonQuality.check(obs, width, height, medianEdgeScore = 0.0)
        debug("disk r=%.1f expected=%.1f lit=%.2f edge=%.3f inl=%.2f accepted=%s %s".format(
            disk.radiusPx, expectedPx, disk.litFraction, disk.edgeScore, disk.inlierFrac,
            verdict.accepted, verdict.reasons,
        ))
        if (!verdict.accepted) {
            debug("moon-unusable: " + verdict.reasons.joinToString("；"))
            return null
        }
        // 过曝帧半径会撑大 10–20×，中心偏亮面：不用
        if (disk.radiusPx > 10.0 * expectedPx) run { debug("overexposed"); return null }
        if (disk.radiusPx < 0.3 * expectedPx) run { debug("too small"); return null }

        // 月心在相机系的方向 → 实测天顶距 → 视高度角 → 真高度角
        val moonCam = V.unit(camera.unproject(disk.cx, disk.cy))
        val up = V.unit(upCam)
        val cosZ = V.dot(moonCam, up).coerceIn(-1.0, 1.0)
        val altApp = Math.PI / 2 - acos(cosZ)
        val altTrue = altApp - Moon.refractionRad(altApp)
        debug("altTrue=%.2f°".format(Math.toDegrees(altTrue)))
        if (altTrue < Math.toRadians(-1.0)) return null

        val site = Moon.Site(Math.toRadians(latDeg), Math.toRadians(lonDeg))

        // 反查时刻：粗扫 ±10 h（2 min 步长），再细化（1 s + 0.05 s）
        fun predAlt(t: Long): Double {
            val e = runCatching { EphemerisProvider.moonApparentTopocentric(t, latDeg, lonDeg) }.getOrNull()
                ?: return Double.NaN
            return Moon.geometricAltitudeRad(site, e, SkyContext.at(t).gast)
        }

        // 升/落分支选择（2026-12-20 修复，与 SunFix 同款问题）：
        // 旧实现在 ±10h 里直接取全局最小残差的粗网格点；月升/月落两个候选都在窗口内时，
        // 粗网格残差的微小差别就可能选到离设备钟 10h 的另一个分支。
        // 现在：±12h 粗扫找全部局部极小 → 各自细化 → 在 ±3h 内的候选里选离设备钟最近的。
        data class Cand(val t: Long, val resid: Double)
        fun refine(t0: Long): Cand {
            var lo = t0 - 120_000L
            var hi = t0 + 120_000L
            var bt = t0
            var br = Double.MAX_VALUE
            repeat(3) {
                var bt2 = lo
                var br2 = Double.MAX_VALUE
                var s = lo
                while (s <= hi) {
                    val p = predAlt(s)
                    if (!p.isNaN()) {
                        val r = abs(p - altTrue)
                        if (r < br2) { br2 = r; bt2 = s }
                    }
                    s += 1_000L
                }
                bt = bt2; br = br2
                lo = bt - 1_000L
                hi = bt + 1_000L
            }
            return Cand(bt, br)
        }
        val coarseT = ArrayList<Long>()
        val coarseR = ArrayList<Double>()
        var t = approxUtcMs - 12 * 3_600_000L
        val endT = approxUtcMs + 12 * 3_600_000L
        while (t <= endT) {
            val p = predAlt(t)
            if (!p.isNaN()) { coarseT.add(t); coarseR.add(abs(p - altTrue)) }
            t += 120_000L
        }
        if (coarseT.isEmpty()) return null
        val minIdxs = ArrayList<Int>()
        for (i in 1 until coarseT.size - 1) {
            val r = coarseR[i]
            if (r <= coarseR[i - 1] && r <= coarseR[i + 1] && r < 0.06) minIdxs.add(i)
        }
        var cands = minIdxs.map { refine(coarseT[it]) }.filter { it.resid < 0.03 }
        if (cands.isEmpty()) {
            val gi = coarseR.indices.minByOrNull { coarseR[it] }!!
            cands = listOf(refine(coarseT[gi]))
        }
        val near3h = cands.filter { abs(it.t - approxUtcMs) <= 3 * 3_600_000L }
        val chosen = (if (near3h.isNotEmpty()) near3h else cands).minByOrNull { abs(it.t - approxUtcMs) }!!
        val finalT = chosen.t
        val bestResid = chosen.resid
        val alternative = cands.filter { abs(it.t - finalT) > 10 * 60_000L }
            .minByOrNull { abs(it.t - approxUtcMs) }?.t ?: Long.MIN_VALUE
        val finalEphem = runCatching {
            EphemerisProvider.moonApparentTopocentric(finalT, latDeg, lonDeg)
        }.getOrNull() ?: return null
        val gast = SkyContext.at(finalT).gast

        // 月心在 ENU（东-北-天）中的方向：方位角自北向东、高度角已扣折射与视差
        val azRad = Moon.azimuthRad(site, finalEphem, gast)
        val cosAlt = cos(altTrue)
        val moonEnu = doubleArrayOf(cosAlt * sin(azRad), cosAlt * cos(azRad), sin(altTrue))
        val upEnu = doubleArrayOf(0.0, 0.0, 1.0)

        // 两矢量定姿：相机系 → ENU
        fun frame(a1: DoubleArray, a2: DoubleArray): Array<DoubleArray> {
            val x = V.unit(a1)
            val t2 = V.unit(doubleArrayOf(
                a2[0] - x[0] * V.dot(a2, x),
                a2[1] - x[1] * V.dot(a2, x),
                a2[2] - x[2] * V.dot(a2, x),
            ))
            val y = doubleArrayOf(
                x[1] * t2[2] - x[2] * t2[1],
                x[2] * t2[0] - x[0] * t2[2],
                x[0] * t2[1] - x[1] * t2[0],
            )
            return arrayOf(x, t2, y)
        }
        val a = frame(moonCam, up)
        val b = frame(moonEnu, upEnu)
        // R = B·Aᵀ（相机 → ENU）
        // R = Bᵀ·A（A/B 的行 = 各自基向量）：把 v 从相机系搬到 ENU
        val rot = Array(3) { i -> DoubleArray(3) { j -> (0..2).sumOf { k -> b[k][i] * a[k][j] } } }

        val camFromDev = com.dsh.gyroharness.astro.DeviceFrame.cameraFromDevice(DEFAULT_ORIENTATION)
        val yCam = doubleArrayOf(
            camFromDev[0][0] * 0.0 + camFromDev[0][1] * 1.0 + camFromDev[0][2] * 0.0,
            camFromDev[1][0] * 0.0 + camFromDev[1][1] * 1.0 + camFromDev[1][2] * 0.0,
            camFromDev[2][0] * 0.0 + camFromDev[2][1] * 1.0 + camFromDev[2][2] * 0.0,
        )
        fun mv(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
            m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
            m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
            m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
        )
        val yEnu = mv(rot, yCam)
        var azDev = Math.toDegrees(atan2(yEnu[0], yEnu[1])) % 360.0
        if (azDev < 0) azDev += 360.0
        // 竖持时设备 +Y 接近天顶，机头方位对倾角极敏感：给提示，并给出稳定的"镜头朝向"方位
        val yElevDeg = Math.toDegrees(asin(yEnu[2].coerceIn(-1.0, 1.0)))
        val yHoriz = sqrt(yEnu[0] * yEnu[0] + yEnu[1] * yEnu[1])
        val fwdEnu = mv(rot, doubleArrayOf(0.0, 0.0, 1.0))
        val viewAz = ((Math.toDegrees(atan2(fwdEnu[0], fwdEnu[1])) % 360.0) + 360.0) % 360.0
        val viewAlt = Math.toDegrees(asin(fwdEnu[2].coerceIn(-1.0, 1.0)))

        // 时间不确定度：由高度角精度除以中天附近的时间灵敏度
        val dt = 60_000L
        val dAltDt = abs(predAlt(finalT + dt) - predAlt(finalT - dt)) / (2 * dt / 1000.0) // rad/s
        val sigmaMs = if (dAltDt > 1e-9) sigmaDeg * Math.PI / 180.0 / dAltDt * 1000.0 else 3600_000.0

        val notes = ArrayList<String>()
        notes.add("月亮法：月面半径 %.1f px（期望 %.1f）· 亮部 %.2f".format(
            disk.radiusPx, expectedPx, disk.litFraction,
        ))
        notes.add("高度角残差 %.3f° · 时间灵敏度 %.2f°/min".format(
            Math.toDegrees(bestResid), Math.toDegrees(dAltDt) * 60.0,
        ))
        if (sigmaMs > 600_000.0) notes.add("⚠ 月亮接近中天：高度角对时间不敏感，时间仅供参考")
        if (alternative != Long.MIN_VALUE) {
            notes.add("升/落对偶：另一个可行时刻 %s（已按设备钟取近）".format(
                java.time.Instant.ofEpochMilli(alternative).toString().take(19).replace('T', ' '),
            ))
        }
        if (abs(finalT - approxUtcMs) > 30 * 60_000L) {
            notes.add("⚠ 解算时刻与设备钟相差 %.1f 分钟：可能存在系统偏差或设备钟不准，请核对".format(
                (finalT - approxUtcMs) / 60_000.0))
        }
        if (yHoriz < 0.5) {
            notes.add("⚠ 拍摄时手机接近竖持（机头 +Y 仰角 %.0f°）：机头方位对倾角极敏感，仅供参考；北向指示请水平持机使用".format(yElevDeg))
        }
        notes.add("相机镜头朝向：真北方位 %.1f°（俯仰 %.1f°）".format(viewAz, viewAlt))
        notes.add("UT1−UTC 未建模（|dUT1|<0.9 s）")
        if (!EphemerisProvider.isDe440sActive()) notes.add("⚠ 旧星历回退：月亮为地心 TOD（不含站心视差/光行时，质量降级）")

        val lst = gast + Math.toRadians(lonDeg)
        return Result(
            northAzDeg = azDev,
            utcMillis = finalT,
            offsetMs = finalT - deviceMs,
            lstDeg = ((Math.toDegrees(lst) % 360.0) + 360.0) % 360.0,
            sigmaAzDeg = sigmaDeg,
            sigmaMs = sigmaMs,
            altResidDeg = Math.toDegrees(bestResid),
            diskRadiusPx = disk.radiusPx,
            litFraction = disk.litFraction,
            alternativeUtcMillis = alternative,
            notes = notes,
        )
    }

    /** 月亮是否在画面里（给 UI 提示用）：返回半径/期望半径比，None 表示没检测到。 */
    fun diskRatio(lum: FloatArray, width: Int, height: Int, camera: CameraIntrinsics, approxUtcMs: Long): Double? {
        val disk = Moon.fitDisk(lum, width, height) ?: return null
        val e = runCatching { Moon.ephemerisAt(approxUtcMs) }.getOrNull() ?: return null
        val expected = tan(e.angularRadiusRad) * camera.fx
        if (expected <= 0.0) return null
        return disk.radiusPx / expected
    }

    private fun unused() = BlindTime
}

