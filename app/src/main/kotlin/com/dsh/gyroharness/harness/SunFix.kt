// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import com.dsh.gyroharness.astro.CameraIntrinsics
import com.dsh.gyroharness.astro.DeviceFrame
import com.dsh.gyroharness.astro.EphemerisProvider
import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.V
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * **太阳定北 + 盲对时**：一帧日面 → 真北 + UTC。
 *
 * 与 [MoonFix] 同构（单天体高度 + 天顶两矢量定姿），区别在：
 * - 星历用 `EphemerisProvider.sunApparentTopocentric`（DE440s 时含光行时、WGS84 站心视差、
 *   周年光行差并统一到 TOD；无 DE 时回退 Meeus 地心 TOD），视半径用 `SUN_RADIUS_KM / distance`；
 * - 高度两边都按“真高度”比较：观测方向先扣大气折射，模型直接使用站心几何高度
 *   （[Moon.geometricAltitudeRad]，不含折射/视差），不再经 `Moon.altitudeRad` 重复加视差/折射；
 * - **日面检测用峰值法**：ND 滤镜下日面在画面上只有几 px，`fitDisk` 的 Otsu 连通域
 *   在噪声帧上会把整幅噪声当大圆（实测 r=220 px），峰值局部区域可靠得多；
 * - 不做 `MoonQuality` 门控（那套判据是给月相相位/亮部占比用的，太阳恒为满盘）。
 */
object SunFix {

    data class Result(
        /** 机头（设备 +Y）真北方位，度，[0,360)。 */
        val northAzDeg: Double,
        val utcMillis: Long,
        /** utc − 设备钟（正 = 手机钟慢）。 */
        val offsetMs: Long,
        val lstDeg: Double,
        val sigmaAzDeg: Double,
        val sigmaMs: Double,
        /** 实测高度 − 模型高度（度）。 */
        val altResidDeg: Double,
        /** 日面拟合半径（px）与峰值亮度。 */
        val diskRadiusPx: Double,
        val peak: Float,
        /** 同一高度角的另一个时刻（上午/下午对偶）；无则 Long.MIN_VALUE。 */
        val alternativeUtcMillis: Long,
        val notes: List<String>,
    )

    private const val DEFAULT_ORIENTATION = 90

    /**
     * @param upCam 天顶在相机系。生产分支（Activity/离线评测的日月帧）由 `gravityAt` 回退给出：
     *   只含 active 外参 + 加速度零偏 + AccelMap，**不叠星垂**（星垂只属星光分支）；测试也可传标定后的天顶。
     * @param latDeg 站点纬度（北正）；必需。
     * @param lonDeg 站点经度（东正）；只影响时间。
     * @param approxUtcMs 粗时刻（几小时内即可），用于选上午/下午分支。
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
        sigmaDeg: Double = 0.10,
        debug: (String) -> Unit = {},
    ): Result? {
        if (latDeg.isNaN() || latDeg == 0.0) return null
        // 先用**匹配滤波**（用期望日面半径）：ND6 下日面对比度很低，峰值法常失效
        val eph0 = runCatching { EphemerisProvider.sunApparentTopocentric(approxUtcMs, latDeg, lonDeg) }.getOrNull()
        val rExp = if (eph0 != null) tan(Moon.SUN_RADIUS_KM / eph0.distanceKm) * camera.fx else 3.0
        val mf = matchedFilterSpot(lum, width, height, rExp)
        if (mf != null) {
            debug("sun mf cx=%.1f cy=%.1f r=%.1f inner=%.3f outer=%.3f".format(
                mf.cx, mf.cy, mf.radiusPx, mf.peak, mf.noise,
            ))
        }
        val spot = mf ?: peakSpot(lum, width, height) ?: run {
            debug("sun spot=null (mf+peak 都没找到，期望半径 %.1f px)".format(rExp))
            return null
        }
        val (sx, sy, radiusPx, peak) = spot
        debug("sun spot cx=%.1f cy=%.1f r=%.1f peak=%.2f".format(sx, sy, radiusPx, peak))
        // 判据用**对比度**而不是绝对亮度：
        // ND6 + 短曝光下日面常常不饱和（实测 inner=0.27 / outer=0.07），
        // 用绝对阈值 0.30 会把完全合格的日面误拒。
        val contrast = spot.peak - spot.noise
        val rel = if (spot.noise > 1e-4f) spot.peak / spot.noise else 99f
        debug("sun spot cx=%.1f cy=%.1f r=%.1f inner=%.2f outer=%.2f 对比=%.2f(%.1fx)".format(
            sx, sy, radiusPx, spot.peak, spot.noise, contrast, rel,
        ))
        if (contrast < 0.03f && rel < 1.8f) {
            debug("sun 对比度不足（%.3f / %.1fx）".format(contrast, rel))
            return null
        }
        if (radiusPx > 160.0) {
            debug("sun spot too big (bloom?)")
            return null
        }

        // 日心在相机系的方向 → 视高度角 → 真高度角
        val sunCam = V.unit(camera.unproject(sx, sy))
        val up = V.unit(upCam)
        val altApp = Math.PI / 2 - acos(V.dot(sunCam, up).coerceIn(-1.0, 1.0))
        val altTrue = altApp - Moon.refractionRad(altApp)

        val site = Moon.Site(Math.toRadians(latDeg), Math.toRadians(lonDeg))
        fun eph(t: Long): Moon.Ephemeris? = runCatching {
            EphemerisProvider.sunApparentTopocentric(t, latDeg, lonDeg)
        }.getOrNull()
        fun predAlt(t: Long): Double {
            val e = eph(t) ?: return Double.NaN
            return Moon.geometricAltitudeRad(site, e, SkyContext.at(t).gast)
        }

        // 反查时刻：太阳高度角在正午两侧对称（上午/下午各有一个同高时刻）。
        // 2026-12-20 修复：旧实现只在 approx±3h 里取"残差最小"的粗网格点；当上午/下午候选都落在 ±3h 内时，
        // 1 分钟网格的微小残差差就会让它选到离设备钟 2h+ 的下午解（103913 包选了 05:17Z 而不是 02:32Z）。
        // 现在：全 ±12h 粗扫找所有局部极小 → 各自细化 → 在 ±3h 内的候选里选离设备钟最近的；
        //        ±3h 内没有候选才退到全天候残差最小；其余候选作为"上午/下午对偶"上报。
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
        var s = approxUtcMs - 12 * 3_600_000L
        val endT = approxUtcMs + 12 * 3_600_000L
        while (s <= endT) {
            val p = predAlt(s)
            if (!p.isNaN()) { coarseT.add(s); coarseR.add(abs(p - altTrue)) }
            s += 60_000L
        }
        if (coarseT.isEmpty()) return null
        val minIdxs = ArrayList<Int>()
        for (i in 1 until coarseT.size - 1) {
            val r = coarseR[i]
            if (r <= coarseR[i - 1] && r <= coarseR[i + 1] && r < 0.06) minIdxs.add(i)
        }
        var cands = minIdxs.map { refine(coarseT[it]) }.filter { it.resid < 0.03 }
        if (cands.isEmpty()) {
            // 残余都很大（高度偏差很大/数据可疑）：退回全局最小残差，仍给结果并靠 notes 告警
            val gi = coarseR.indices.minByOrNull { coarseR[it] }!!
            cands = listOf(refine(coarseT[gi]))
        }
        val near3h = cands.filter { abs(it.t - approxUtcMs) <= 3 * 3_600_000L }
        val chosen = (if (near3h.isNotEmpty()) near3h else cands).minByOrNull { abs(it.t - approxUtcMs) }!!
        val finalT = chosen.t
        val bestResid = chosen.resid
        val alternative = cands.filter { abs(it.t - finalT) > 10 * 60_000L }
            .minByOrNull { abs(it.t - approxUtcMs) }?.t ?: Long.MIN_VALUE
        val finalEphem = eph(finalT) ?: return null
        val gast = SkyContext.at(finalT).gast

        // 日心在 ENU 中的方向
        val azRad = Moon.azimuthRad(site, finalEphem, gast)
        val cosAlt = cos(altTrue)
        val sunEnu = doubleArrayOf(cosAlt * sin(azRad), cosAlt * cos(azRad), sin(altTrue))
        val upEnu = doubleArrayOf(0.0, 0.0, 1.0)

        fun frame(a1: DoubleArray, a2: DoubleArray): Array<DoubleArray> {
            val x = V.unit(a1)
            val d = V.dot(a2, x)
            val t2 = V.unit(doubleArrayOf(a2[0] - x[0] * d, a2[1] - x[1] * d, a2[2] - x[2] * d))
            val y = doubleArrayOf(
                x[1] * t2[2] - x[2] * t2[1],
                x[2] * t2[0] - x[0] * t2[2],
                x[0] * t2[1] - x[1] * t2[0],
            )
            return arrayOf(x, t2, y)
        }
        val a = frame(sunCam, up)
        val b = frame(sunEnu, upEnu)
        // R = Bᵀ·A（A/B 的行 = 各自基向量）：把 v 从相机系搬到 ENU
        val rot = Array(3) { i -> DoubleArray(3) { j -> (0..2).sumOf { k -> b[k][i] * a[k][j] } } }

        val camFromDev = DeviceFrame.cameraFromDevice(DEFAULT_ORIENTATION)
        val yCam = doubleArrayOf(
            camFromDev[0][1], camFromDev[1][1], camFromDev[2][1],
        )
        fun mv(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
            m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
            m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
            m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
        )
        val yEnu = mv(rot, yCam)
        var azDev = Math.toDegrees(atan2(yEnu[0], yEnu[1])) % 360.0
        if (azDev < 0) azDev += 360.0
        // 竖持时设备 +Y 接近天顶，机头方位（azDev）对倾角极敏感：给提示，并给出稳定的"镜头朝向"方位
        val yElevDeg = Math.toDegrees(asin(yEnu[2].coerceIn(-1.0, 1.0)))
        val yHoriz = sqrt(yEnu[0] * yEnu[0] + yEnu[1] * yEnu[1])
        val fwdEnu = mv(rot, doubleArrayOf(0.0, 0.0, 1.0))
        val viewAz = ((Math.toDegrees(atan2(fwdEnu[0], fwdEnu[1])) % 360.0) + 360.0) % 360.0
        val viewAlt = Math.toDegrees(asin(fwdEnu[2].coerceIn(-1.0, 1.0)))

        val dt = 60_000L
        val dAltDt = abs(predAlt(finalT + dt) - predAlt(finalT - dt)) / (2 * dt / 1000.0)
        val sigmaMs = if (dAltDt > 1e-9) sigmaDeg * Math.PI / 180.0 / dAltDt * 1000.0 else 3600_000.0

        val expR = tan(Moon.SUN_RADIUS_KM / finalEphem.distanceKm) * camera.fx
        val notes = ArrayList<String>()
        notes.add("太阳法：日面 r=%.1f px（期望 %.1f）· 峰值 %.2f".format(radiusPx, expR, peak))
        notes.add("高度角残差 %.3f° · 时间灵敏度 %.2f°/min".format(
            Math.toDegrees(bestResid), Math.toDegrees(dAltDt) * 60.0,
        ))
        if (sigmaMs > 600_000.0) notes.add("⚠ 太阳接近中天：高度角对时间不敏感，时间仅供参考")
        if (alternative != Long.MIN_VALUE) {
            notes.add("上午/下午对偶：另一可行时刻 " + java.time.Instant.ofEpochMilli(alternative)
                .toString().take(19).replace('T', ' ') + "（已按设备钟取近）")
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
        if (!EphemerisProvider.isDe440sActive()) notes.add("⚠ 旧星历回退：太阳为地心 TOD（不含站心视差/光行时，质量降级）")

        val lst = gast + Math.toRadians(lonDeg)
        return Result(
            northAzDeg = azDev,
            utcMillis = finalT,
            offsetMs = finalT - deviceMs,
            lstDeg = ((Math.toDegrees(lst) % 360.0) + 360.0) % 360.0,
            sigmaAzDeg = sigmaDeg,
            sigmaMs = sigmaMs,
            altResidDeg = Math.toDegrees(bestResid),
            diskRadiusPx = radiusPx,
            peak = peak,
            alternativeUtcMillis = alternative,
            notes = notes,
        )
    }

    /**
     * **匹配滤波（top-hat）日面检测**：用期望半径做"内圆均值 − 外环均值"。
     * 对低对比小目标（ND 滤镜下日面/天空只有 1.5–3 倍）比峰值法可靠得多。
     */
    fun matchedFilterSpot(
        lum: FloatArray,
        w: Int,
        h: Int,
        rPx: Double,
        minContrast: Float = 0.006f,
    ): FittedSpot? {
        val r1 = maxOf(rPx, 1.5)
        val r2 = maxOf(r1 * 3.0, r1 + 2.0)
        val sw = w + 1
        val sat = DoubleArray(sw * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0.0
            val base = y * w
            val satBase = (y + 1) * sw
            val satPrev = y * sw
            for (x in 0 until w) {
                rowSum += lum[base + x]
                sat[satBase + x + 1] = sat[satPrev + x + 1] + rowSum
            }
        }
        fun boxSum(cx: Int, cy: Int, r: Int): Double {
            val x0 = (cx - r).coerceAtLeast(0)
            val y0 = (cy - r).coerceAtLeast(0)
            val x1 = (cx + r + 1).coerceAtMost(w)
            val y1 = (cy + r + 1).coerceAtMost(h)
            if (x1 <= x0 || y1 <= y0) return 0.0
            return sat[y1 * sw + x1] - sat[y0 * sw + x1] - sat[y1 * sw + x0] + sat[y0 * sw + x0]
        }
        fun area(cx: Int, cy: Int, r: Int): Int {
            val x0 = (cx - r).coerceAtLeast(0)
            val y0 = (cy - r).coerceAtLeast(0)
            val x1 = (cx + r + 1).coerceAtMost(w)
            val y1 = (cy + r + 1).coerceAtMost(h)
            return if (x1 <= x0 || y1 <= y0) 0 else (x1 - x0) * (y1 - y0)
        }

        val ri = r1.toInt().coerceAtLeast(1)
        val ro = r2.toInt().coerceAtLeast(ri + 1)
        var bestScore = -1e9
        var bestX = -1
        var bestY = -1
        var bestOuter = 0.0
        var bestInner = 0.0
        val margin = ro + 1
        var y = margin
        while (y < h - margin) {
            var x = margin
            while (x < w - margin) {
                val nIn = area(x, y, ri)
                val nOut = area(x, y, ro) - nIn
                if (nIn > 0 && nOut > 0) {
                    val inner = boxSum(x, y, ri) / nIn
                    val outer = (boxSum(x, y, ro) - boxSum(x, y, ri)) / nOut
                    val score = inner - outer
                    if (score > bestScore) {
                        bestScore = score
                        bestX = x
                        bestY = y
                        bestOuter = outer
                        bestInner = inner
                    }
                }
                x += 2
            }
            y += 2
        }
        if (bestX < 0 || bestScore < minContrast) return null
        // 质心细化
        var sxx = 0.0
        var syy = 0.0
        var sww = 0.0
        for (dy in -ri..ri) {
            for (dx in -ri..ri) {
                val nx = bestX + dx
                val ny = bestY + dy
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                val wgt = (lum[ny * w + nx] - bestOuter).toDouble()
                if (wgt <= 0) continue
                sxx += nx * wgt
                syy += ny * wgt
                sww += wgt
            }
        }
        val cx = if (sww > 1e-9) sxx / sww else bestX.toDouble()
        val cy = if (sww > 1e-9) syy / sww else bestY.toDouble()
        return FittedSpot(
            cx = cx,
            cy = cy,
            radiusPx = r1,
            peak = bestInner.toFloat(),
            noise = bestOuter.toFloat(),
            areaPx = ri * ri * 4,
        )
    }

    /**
     * 峰值法找日面：从最亮点出发，收集 > 峰值×0.55 的连通像素（4 邻域），
     * 返回 (质心 x, 质心 y, 等效半径, 峰值)。ND 滤镜下日面只有几 px，这个最稳。
     */
    fun peakSpot(lum: FloatArray, w: Int, h: Int, ratio: Float = 0.55f): FittedSpot? {
        var peak = 0f
        var peakIdx = -1
        for (i in lum.indices) {
            if (lum[i] > peak) {
                peak = lum[i]
                peakIdx = i
            }
        }
        if (peakIdx < 0 || peak < 0.25f) return null
        val parity = peak * ratio
        val px = peakIdx % w
        val py = peakIdx / w
        // 先用局部窗口估计噪声底（避免把整幅噪声连成一块）
        val win = 90
        var sumNoise = 0.0
        var nNoise = 0
        var y = (py - win).coerceAtLeast(0)
        while (y < (py + win).coerceAtMost(h)) {
            var x = (px - win).coerceAtLeast(0)
            while (x < (px + win).coerceAtMost(w)) {
                sumNoise += lum[y * w + x]
                nNoise++
                x += 2
            }
            y += 2
        }
        val noise = if (nNoise > 0) (sumNoise / nNoise).toFloat() else 0f
        if (peak < noise * 2.0f) return null

        val visited = BooleanArray(w * h)
        val q = java.util.ArrayDeque<Int>()
        q.add(peakIdx)
        visited[peakIdx] = true
        var sumX = 0.0
        var sumY = 0.0
        var n = 0
        while (q.isNotEmpty() && n < 40000) {
            val cur = q.removeFirst()
            val cx = cur % w
            val cy = cur / w
            if (kotlin.math.abs(cx - px) > win || kotlin.math.abs(cy - py) > win) continue
            sumX += cx
            sumY += cy
            n++
            val nb = intArrayOf(cx + 1, cx - 1, cx, cx)
            val nb2 = intArrayOf(cy, cy, cy + 1, cy - 1)
            for (k in 0..3) {
                val nx = nb[k]
                val ny = nb2[k]
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                val ni = ny * w + nx
                if (visited[ni] || lum[ni] < parity) continue
                visited[ni] = true
                q.add(ni)
            }
        }
        if (n < 3) return null
        return FittedSpot(
            cx = sumX / n,
            cy = sumY / n,
            radiusPx = kotlin.math.sqrt(n / Math.PI),
            peak = peak,
            noise = noise,
            areaPx = n,
        )
    }

    /** 峰值法拟合结果。 */
    data class FittedSpot(
        val cx: Double,
        val cy: Double,
        val radiusPx: Double,
        val peak: Float,
        val noise: Float,
        val areaPx: Int,
    )
}
