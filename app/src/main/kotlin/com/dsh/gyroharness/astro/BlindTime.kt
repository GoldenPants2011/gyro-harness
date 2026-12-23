// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.astro

import kotlin.math.*

/**
 * 盲对时（blind time）：不依赖网络、不依赖原子钟，用一次天体观测反解 UTC。
 *
 * 三条路径，精度与前提各不相同：
 *
 * | 路径 | 需要什么 | 不需要什么 | 典型不确定度 |
 * | --- | --- | --- | --- |
 * | 星图法 | 天顶方向（ICRS）+ 经度 + 粗钟 | **不需要真北**、不需要经纬 | 姿态 0.03° → ~7 s |
 * | 日月方位高度法 | 方位+高度 + 站点 + 粗钟 | — | 0.1° → ~25 s |
 * | 日月高度法 | **只有高度 + 站点 + 粗钟** | **不需要真北** | 0.1° → ~40 s（两个解） |
 *
 * 核心原理：地球自转把"天球坐标系"和"本地地平坐标系"绑定在一起。已知其中一者的
 * 参考方向（天顶 / 天体方位高度），另一者的转动角（恒星时 / 时角）就被唯一确定，
 * 而恒星时本身就是时间。
 *
 * 全部纯 Kotlin，可离线单测。
 */
object BlindTime {

    enum class Body { SUN, MOON }

    enum class Source { STAR, SUN, MOON }

    /** 一次解算的结果。 */
    data class Solved(
        val source: Source,
        val utcMillis: Long,
        /** utc − 设备钟（对时量，正 = 设备钟慢）。 */
        val offsetMs: Long,
        /** 地方恒星时（度）；只有星图法给出，其余为 NaN。 */
        val lstDeg: Double,
        /** 时间不确定度（ms，1σ）。 */
        val sigmaMs: Double,
        /** 拟合残差（度）；星图法为 0。 */
        val residualDeg: Double,
        /** 高度法还存在另一个解（只有高度有晨昏二义）；有则为该解的 UTC。 */
        val alternativeUtcMillis: Long,
        val notes: List<String>,
    )

    // ------------------------------------------------------------------ 公共工具

    /** 方位高度 → ENU 单位向量。az 自北向东，el 为高度角。 */
    fun unitFromAzEl(azDeg: Double, elDeg: Double): DoubleArray {
        val az = Math.toRadians(azDeg)
        val el = Math.toRadians(elDeg)
        return doubleArrayOf(cos(el) * sin(az), cos(el) * cos(az), sin(el))
    }

    /** 由天顶方向求地方恒星时（弧度）：LST = 天顶方向在"当日真赤道"里的赤经。 */
    fun lstFromZenith(zIcrsc: DoubleArray, ctx: SkyContext): Double {
        val u = V.unit(zIcrsc)
        val m = ctx.icrsToTod
        val zTod = V.unit(
            doubleArrayOf(
                m[0][0] * u[0] + m[0][1] * u[1] + m[0][2] * u[2],
                m[1][0] * u[0] + m[1][1] * u[1] + m[1][2] * u[2],
                m[2][0] * u[0] + m[2][1] * u[1] + m[2][2] * u[2],
            ),
        )
        // 天极在 TOD 中就是 +Z；去掉极轴分量后剩下 (x,y)，其赤经即 LST
        return norm2pi(atan2(zTod[1], zTod[0]))
    }

    /** ERA 反解儒略日（在粗时刻附近选最接近的一天）。 */
    private fun jdFromEra(eraRad: Double, jdApprox: Double): Double {
        val dApprox = jdApprox - AstroTime.J2000
        val turnsApprox = TURN0 + TURNRATE * dApprox
        val k = floor(turnsApprox)
        var best = dApprox
        var bestErr = Double.MAX_VALUE
        for (dk in intArrayOf(-1, 0, 1)) {
            val turns = k + dk + eraRad / (2.0 * PI)
            val d = (turns - TURN0) / TURNRATE
            val err = kotlin.math.abs(d - dApprox)
            if (err < bestErr) {
                bestErr = err
                best = d
            }
        }
        return AstroTime.J2000 + best
    }

    /** 由地方恒星时与经度反解 UTC（UT1≈UTC，dUT1 未建模，注明在 notes）。 */
    fun utcFromLst(lstRad: Double, lonDeg: Double, approxUtcMs: Long): Long {
        val jdApprox = AstroTime.jdFromUnixMillis(approxUtcMs)
        val jdTt = AstroTime.ttFromUtc(jdApprox)
        val gastTarget = norm2pi(lstRad - Math.toRadians(lonDeg))
        var jdUt1 = jdApprox
        repeat(4) {
            val era = AstroTime.earthRotationAngle(jdUt1)
            val gast = AstroTime.gast(jdUt1, jdTt)
            val corr = norm2pi(gast - era) // 岁差+章动的赤经修正项
            val eraTarget = norm2pi(gastTarget - corr)
            jdUt1 = jdFromEra(eraTarget, jdApprox)
        }
        return AstroTime.unixMillisFromJd(jdUt1)
    }

    // ------------------------------------------------------------------ ① 星图法

    /**
     * 由"天顶方向在 ICRS 中的单位向量"求 UTC。
     *
     * @param sigmaArcsec 天顶方向的姿态不确定度（角秒，1σ）。0.03° = 108″ → 约 7 s。
     */
    fun fromZenith(
        zIcrsc: DoubleArray,
        lonDeg: Double,
        deviceMs: Long,
        approxUtcMs: Long,
        sigmaArcsec: Double = 108.0,
    ): Solved {
        val ctx = SkyContext.at(approxUtcMs)
        val lst = lstFromZenith(zIcrsc, ctx)
        val utc = utcFromLst(lst, lonDeg, approxUtcMs)
        val sigmaMs = sigmaArcsec / 15.0 * 1000.0
        return Solved(
            source = Source.STAR,
            utcMillis = utc,
            offsetMs = utc - deviceMs,
            lstDeg = Math.toDegrees(lst),
            sigmaMs = sigmaMs,
            residualDeg = 0.0,
            alternativeUtcMillis = Long.MIN_VALUE,
            notes = listOf(
                "UT1−UTC 未建模（|dUT1|<0.9 s）",
                "姿态不确定度 %.0f″ → 时间 σ≈%.1f s".format(sigmaArcsec, sigmaMs / 1000.0),
            ),
        )
    }

    /**
     * 桥接星图解算：直接吃 `PlateSolution.rotation`（相机 → 真赤道旋转）+ 相机系天顶方向。
     *
     * @param rotationCamToTod 相机 → 真赤道（当次）旋转，单位阵行/列与 PlateSolution 一致。
     * @param zenithCam 天顶方向在**相机系**中的单位向量（由加速度计 + 相机-IMU 外参得到）。
     */
    fun fromStarRotation(
        rotationCamToTod: Array<DoubleArray>,
        zenithCam: DoubleArray,
        lonDeg: Double,
        deviceMs: Long,
        approxUtcMs: Long,
        sigmaArcsec: Double = 108.0,
    ): Solved {
        val ctx = SkyContext.at(approxUtcMs)
        val u = V.unit(zenithCam)
        val m = rotationCamToTod
        val zTod = doubleArrayOf(
            m[0][0] * u[0] + m[0][1] * u[1] + m[0][2] * u[2],
            m[1][0] * u[0] + m[1][1] * u[1] + m[1][2] * u[2],
            m[2][0] * u[0] + m[2][1] * u[1] + m[2][2] * u[2],
        )
        // TOD → ICRS
        val it3 = transpose(ctx.icrsToTod)
        val zIcrs = doubleArrayOf(
            it3[0][0] * zTod[0] + it3[0][1] * zTod[1] + it3[0][2] * zTod[2],
            it3[1][0] * zTod[0] + it3[1][1] * zTod[1] + it3[1][2] * zTod[2],
            it3[2][0] * zTod[0] + it3[2][1] * zTod[1] + it3[2][2] * zTod[2],
        )
        return fromZenith(zIcrs, lonDeg, deviceMs, approxUtcMs, sigmaArcsec)
    }
    // ------------------------------------------------------------------ ② 日月方位高度法

    private fun ephemerisAt(body: Body, utcMs: Long): Moon.Ephemeris = when (body) {
        Body.SUN -> Moon.sunEphemerisAt(utcMs)
        Body.MOON -> Moon.ephemerisAt(utcMs)
    }

    private fun bodyAzEl(body: Body, site: Moon.Site, utcMs: Long): Pair<Double, Double> {
        val ctx = SkyContext.at(utcMs)
        val ep = ephemerisAt(body, utcMs)
        val alt = Moon.altitudeRad(site, ep, utcMs, ctx.gast)
        val az = Moon.azimuthRad(site, ep, ctx.gast)
        return Math.toDegrees(az) to Math.toDegrees(alt)
    }

    /** 观测方向与模型方向的夹角（弧度）。 */
    private fun residual(obs: DoubleArray, body: Body, site: Moon.Site, utcMs: Long): Double {
        val (az, el) = bodyAzEl(body, site, utcMs)
        return V.angle(obs, unitFromAzEl(az, el))
    }

    /** 在 [utcMs±halfWindowMs] 上以 stepMs 粗扫，再用黄金分割细化。返回所有极小点（按残差升序）。 */
    private fun findMinima(
        obs: DoubleArray,
        body: Body,
        site: Moon.Site,
        centerMs: Long,
        halfWindowMs: Long,
        stepMs: Long,
        maxSolutions: Int,
    ): List<Pair<Long, Double>> {
        val n = (2 * halfWindowMs / stepMs).toInt()
        val times = LongArray(n + 1) { centerMs - halfWindowMs + it * stepMs }
        val res = DoubleArray(n + 1) { residual(obs, body, site, times[it]) }
        val found = ArrayList<Pair<Long, Double>>()
        for (i in 1 until n) {
            if (res[i] <= res[i - 1] && res[i] <= res[i + 1] && res[i] < Math.toRadians(30.0)) {
                var lo = times[i - 1].toDouble()
                var hi = times[i + 1].toDouble()
                var a = hi - GOLDEN * (hi - lo)
                var b = lo + GOLDEN * (hi - lo)
                var fa = residual(obs, body, site, a.toLong())
                var fb = residual(obs, body, site, b.toLong())
                repeat(60) {
                    if (fa < fb) {
                        hi = b
                        b = a
                        fb = fa
                        a = hi - GOLDEN * (hi - lo)
                        fa = residual(obs, body, site, a.toLong())
                    } else {
                        lo = a
                        a = b
                        fa = fb
                        b = lo + GOLDEN * (hi - lo)
                        fb = residual(obs, body, site, b.toLong())
                    }
                }
                val tBest = ((lo + hi) / 2).toLong()
                found.add(tBest to residual(obs, body, site, tBest))
            }
        }
        return found.sortedBy { it.second }.take(maxSolutions)
    }

    /**
     * 由观测的方位/高度反解 UTC。
     *
     * @param approxUtcMs 设备钟给出的粗时间（误差几小时以内即可）。
     * @param halfWindowMs 搜索半窗（默认 ±12 h）。
     */
    fun fromAzEl(
        azDeg: Double,
        elDeg: Double,
        latDeg: Double,
        lonDeg: Double,
        deviceMs: Long,
        approxUtcMs: Long,
        body: Body,
        halfWindowMs: Long = 12 * 3_600_000L,
        sigmaDeg: Double = 0.1,
    ): Solved? {
        val site = Moon.Site(Math.toRadians(latDeg), Math.toRadians(lonDeg))
        val obs = unitFromAzEl(azDeg, elDeg)
        // 天体周日运动约 15°/h：0.1° 的观测误差 ≈ 24 s
        val minima = findMinima(obs, body, site, approxUtcMs, halfWindowMs, 300_000L, 2)
        val best = minima.firstOrNull() ?: return null
        val sigmaMs = sigmaDeg / 15.0 * 3_600_000.0
        return Solved(
            source = if (body == Body.SUN) Source.SUN else Source.MOON,
            utcMillis = best.first,
            offsetMs = best.first - deviceMs,
            lstDeg = Double.NaN,
            sigmaMs = sigmaMs,
            residualDeg = Math.toDegrees(best.second),
            alternativeUtcMillis = if (minima.size > 1) minima[1].first else Long.MIN_VALUE,
            notes = listOf(
                "观测不确定度 %.2f° → 时间 σ≈%.0f s".format(sigmaDeg, sigmaMs / 1000.0),
                if (minima.size > 1) "存在第二个几何解（方位角可区分，取残差较小者）" else "解唯一",
            ),
        )
    }

    // ------------------------------------------------------------------ ③ 日月高度法

    /**
     * 只用高度角反解 UTC：**不需要真北**（高度角与方位无关）。
     *
     * 代价是晨昏二义：同一高度角在上午和下午各出现一次，所以返回两个解；
     * [preferUtcMs] 用来挑出与粗钟一致的那个（放主结果）。
     */
    fun fromAltitude(
        elDeg: Double,
        latDeg: Double,
        lonDeg: Double,
        deviceMs: Long,
        approxUtcMs: Long,
        body: Body = Body.SUN,
        halfWindowMs: Long = 12 * 3_600_000L,
        sigmaDeg: Double = 0.1,
    ): Solved? {
        val site = Moon.Site(Math.toRadians(latDeg), Math.toRadians(lonDeg))
        // 高度法：残差只比高度角
        fun resAlt(t: Long): Double {
            val (_, el) = bodyAzEl(body, site, t)
            return abs(Math.toRadians(el) - Math.toRadians(elDeg))
        }
        val step = 300_000L
        val n = (2 * halfWindowMs / step).toInt()
        val times = LongArray(n + 1) { approxUtcMs - halfWindowMs + it * step }
        val res = DoubleArray(n + 1) { resAlt(times[it]) }
        val found = ArrayList<Pair<Long, Double>>()
        for (i in 1 until n) {
            if (res[i] <= res[i - 1] && res[i] <= res[i + 1] && res[i] < Math.toRadians(20.0)) {
                var lo = times[i - 1].toDouble()
                var hi = times[i + 1].toDouble()
                var a = hi - GOLDEN * (hi - lo)
                var b = lo + GOLDEN * (hi - lo)
                var fa = resAlt(a.toLong())
                var fb = resAlt(b.toLong())
                repeat(60) {
                    if (fa < fb) {
                        hi = b; b = a; fb = fa
                        a = hi - GOLDEN * (hi - lo); fa = resAlt(a.toLong())
                    } else {
                        lo = a; a = b; fa = fb
                        b = lo + GOLDEN * (hi - lo); fb = resAlt(b.toLong())
                    }
                }
                val tBest = ((lo + hi) / 2).toLong()
                found.add(tBest to resAlt(tBest))
            }
        }
        if (found.isEmpty()) return null
        val sorted = found.sortedBy { it.second }
        val pick = sorted.minByOrNull { abs(it.first - approxUtcMs) } ?: sorted.first()
        val other = sorted.firstOrNull { abs(it.first - pick.first) > 600_000L }
        val sigmaMs = sigmaDeg / 15.0 * 3_600_000.0 * 1.7 // 高度法的几何放大系数更大
        return Solved(
            source = if (body == Body.SUN) Source.SUN else Source.MOON,
            utcMillis = pick.first,
            offsetMs = pick.first - deviceMs,
            lstDeg = Double.NaN,
            sigmaMs = sigmaMs,
            residualDeg = Math.toDegrees(pick.second),
            alternativeUtcMillis = other?.first ?: Long.MIN_VALUE,
            notes = listOf(
                "只用高度角：不需要真北",
                "晨昏二义：另一个解 %s".format(
                    other?.let { java.time.Instant.ofEpochMilli(it.first).toString() } ?: "无",
                ),
                "观测不确定度 %.2f° → 时间 σ≈%.0f s".format(sigmaDeg, sigmaMs / 1000.0),
            ),
        )
    }

    // ------------------------------------------------------------------ 常量

    private const val TURN0 = 0.7790572732640
    private const val TURNRATE = 1.00273781191135448
    private const val GOLDEN = 0.6180339887498949
}



