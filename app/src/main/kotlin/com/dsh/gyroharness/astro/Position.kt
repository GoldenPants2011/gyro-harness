// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.astro

import kotlin.math.*

/**
 * 重力估计（需求 FR-07）。
 * 约定：Android 加速度计报告的是**比力** f = a − g_vec，静止时 f ≈ +9.81·up；
 * 因此 up = +mean(f)/|mean(f)|（注意与"重力向量"反向，别把纬度算反）。
 * 陀螺用于静止判决，运动时不允许出解。
 */
class GravityEstimate(
    /** 天顶方向在相机坐标系中的单位向量。 */
    val upCam: DoubleArray,
    /** 倾角 1σ（度）。 */
    val sigmaDeg: Double,
    val isStatic: Boolean,
    val samples: Int,
    /** 估计时用陀螺补偿掉的窗口内姿态转角（度）；0=未补偿。 */
    val rotCompDeg: Double = 0.0,
) {
    val valid: Boolean get() = isStatic && samples >= 5
}

object GravityEstimator {
    /**
     * @param accel 加速度计样本（设备坐标系，m/s²）
     * @param gyroMag 同步的陀螺角速度模值（rad/s）
     * @param deviceToCamera 设备→相机 旋转（出厂外参初值，需求 FR-03）
     */
    fun estimate(
        accel: List<DoubleArray>,
        gyroMag: List<Double>,
        deviceToCamera: Array<DoubleArray> = identity3(),
    ): GravityEstimate {
        if (accel.isEmpty()) {
            return GravityEstimate(doubleArrayOf(0.0, 0.0, 1.0), 90.0, false, 0)
        }
        val n = accel.size
        var mx = 0.0; var my = 0.0; var mz = 0.0
        for (a in accel) { mx += a[0]; my += a[1]; mz += a[2] }
        mx /= n; my /= n; mz /= n
        val mean = doubleArrayOf(mx, my, mz)
        val meanMag = V.norm(mean)
        if (meanMag < 1e-6) return GravityEstimate(doubleArrayOf(0.0, 0.0, 1.0), 90.0, false, n)

        // 静止判决：加速度模值波动 + 陀螺
        var magVar = 0.0
        for (a in accel) {
            val d = V.norm(a) - meanMag
            magVar += d * d
        }
        val magStd = sqrt(magVar / n)
        val gyroMean = if (gyroMag.isEmpty()) 0.0 else gyroMag.average()
        // 门限依据 2026-11-19 实测：三脚架 gyro≈0.002–0.003 rad/s，手持≈0.03 rad/s。
        // 旧值 0.08 会把明显晃动的手持采集判成"静止"，导致重力方向错 1° 以上。
        val isStatic = magStd / meanMag < 0.015 && gyroMean < 0.015

        // 倾角散布（与均值的夹角 RMS）
        val upDevice = V.unit(doubleArrayOf(mx, my, mz))
        var angSq = 0.0
        for (a in accel) {
            val u = V.unit(doubleArrayOf(a[0], a[1], a[2]))
            val ang = V.angle(u, upDevice)
            angSq += ang * ang
        }
        val sigma = Math.toDegrees(sqrt(angSq / n)).coerceAtLeast(0.01)
        val upCam = V.unit(apply(deviceToCamera, upDevice))
        return GravityEstimate(upCam, sigma, isStatic, n)
    }

    private fun rotateBy(rotvec: DoubleArray, v: DoubleArray): DoubleArray {
        val th = sqrt(rotvec[0] * rotvec[0] + rotvec[1] * rotvec[1] + rotvec[2] * rotvec[2])
        if (th < 1e-12) return v.copyOf()
        val kx = rotvec[0] / th; val ky = rotvec[1] / th; val kz = rotvec[2] / th
        val c = cos(th); val s = sin(th)
        val cx = ky * v[2] - kz * v[1]
        val cy = kz * v[0] - kx * v[2]
        val cz = kx * v[1] - ky * v[0]
        val dot = kx * v[0] + ky * v[1] + kz * v[2]
        val f = dot * (1.0 - c)
        return doubleArrayOf(
            v[0] * c + cx * s + kx * f,
            v[1] * c + cy * s + ky * f,
            v[2] * c + cz * s + kz * f,
        )
    }

    /**
     * 曝光中点重力估计（2026-12-22）：把每个加速度样本按陀螺积分旋转到 anchor 时刻的机体系，
     * 再平均。陀螺给出的是机体系角速度 ω，惯性固定矢量在机体系的分量满足
     * a_anchor = Exp(∫_anchor^t_i ω dt) · a_i（右手 Rodrigues，已用合成旋转数据验证符号）。
     *
     * 当前 `estimate(accel, gyroMag, ...)` 作为旧行为保留（直接平均 & 只用 |ω| 做静止判据）。
     */
    fun estimateAt(
        accel: List<DoubleArray>,
        gyro: List<DoubleArray>,
        timesNs: List<Long>,
        anchorNs: Long,
        deviceToCamera: Array<DoubleArray> = identity3(),
    ): GravityEstimate {
        val n = accel.size
        if (n == 0 || gyro.size != n || timesNs.size != n) {
            return GravityEstimate(doubleArrayOf(0.0, 0.0, 1.0), 90.0, false, n)
        }
        val order = (0 until n).sortedBy { timesNs[it] }
        val cum = Array(n) { DoubleArray(3) }
        for (k in 1 until n) {
            val a = order[k - 1]; val b = order[k]
            val dt = (timesNs[b] - timesNs[a]) * 1e-9
            if (dt <= 0.0 || dt > 0.2) {
                for (j in 0..2) cum[k][j] = cum[k - 1][j]
                continue
            }
            for (j in 0..2) cum[k][j] = cum[k - 1][j] + 0.5 * (gyro[a][j] + gyro[b][j]) * dt
        }
        fun cumAt(t: Long): DoubleArray {
            val firstT = timesNs[order[0]]; val lastT = timesNs[order[n - 1]]
            if (n == 1 || t <= firstT) return cum[0]
            if (t >= lastT) return cum[n - 1]
            var lo = 0; var hi = n - 1
            while (hi - lo > 1) {
                val mid = (lo + hi) / 2
                if (timesNs[order[mid]] <= t) lo = mid else hi = mid
            }
            val a = order[lo]; val b = order[hi]
            val dt = (timesNs[b] - timesNs[a]) * 1e-9
            if (dt <= 0.0) return cum[lo]
            val f = ((t - timesNs[a]).toDouble() / (timesNs[b] - timesNs[a]).toDouble()).coerceIn(0.0, 1.0)
            val out = DoubleArray(3)
            for (j in 0..2) {
                val wT = gyro[a][j] + (gyro[b][j] - gyro[a][j]) * f
                out[j] = cum[lo][j] + 0.5 * (gyro[a][j] + wT) * ((t - timesNs[a]) * 1e-9)
            }
            return out
        }
        val fAnchor = cumAt(anchorNs)
        var maxRot = 0.0
        val corrected = arrayOfNulls<DoubleArray>(n)
        for (i in 0 until n) {
            val fi = cumAt(timesNs[i])
            val rv = doubleArrayOf(fi[0] - fAnchor[0], fi[1] - fAnchor[1], fi[2] - fAnchor[2])
            val th = V.norm(rv)
            if (th > maxRot) maxRot = th
            corrected[i] = rotateBy(rv, accel[i])
        }
        var mx = 0.0; var my = 0.0; var mz = 0.0
        for (a in corrected) { mx += a!![0]; my += a[1]; mz += a[2] }
        mx /= n; my /= n; mz /= n
        val mean = doubleArrayOf(mx, my, mz)
        val meanMag = V.norm(mean)
        if (meanMag < 1e-6) return GravityEstimate(doubleArrayOf(0.0, 0.0, 1.0), 90.0, false, n)
        // 静止判决沿用旧口径（原始/校准后加速度模长波动 + 陀螺平均角速度）。
        var magVar = 0.0
        var gyroSum = 0.0
        for (i in 0 until n) {
            val d = V.norm(accel[i]) - meanMag
            magVar += d * d
            gyroSum += sqrt(gyro[i][0] * gyro[i][0] + gyro[i][1] * gyro[i][1] + gyro[i][2] * gyro[i][2])
        }
        val magStd = sqrt(magVar / n)
        val gyroMean = gyroSum / n
        val isStatic = magStd / meanMag < 0.015 && gyroMean < 0.015
        val upDevice = V.unit(mean)
        var angSq = 0.0
        for (a in corrected) {
            val u = V.unit(a!!)
            val ang = V.angle(u, upDevice)
            angSq += ang * ang
        }
        val sigma = Math.toDegrees(sqrt(angSq / n)).coerceAtLeast(0.01)
        val upCam = V.unit(apply(deviceToCamera, upDevice))
        return GravityEstimate(upCam, sigma, isStatic, n, Math.toDegrees(maxRot))
    }
}

/** 地心纬度 → WGS84 大地纬度。 */
object Geo {
    const val WGS84_E2 = 6.69437999014e-3

    fun geodeticFromGeocentric(latGeocentricRad: Double): Double =
        atan(tan(latGeocentricRad) / (1 - WGS84_E2))

    fun geocentricFromGeodetic(latGeodeticRad: Double): Double =
        atan((1 - WGS84_E2) * tan(latGeodeticRad))
}

/** 95% 误差椭圆（米/度）。 */
class ErrorEllipse(
    val semiMajorM: Double,
    val semiMinorM: Double,
    val azimuthDeg: Double,
)

class GeoFix(val latDeg: Double, val lonDeg: Double, val heightM: Double? = null)

class PositionResult(
    val fix: GeoFix?,
    val ellipse: ErrorEllipse?,
    /** 天顶方向强度（1−cos 误差）用于诊断。 */
    val warnings: List<String>,
    val zenithIcr: DoubleArray?,
)

/**
 * 位置解算（需求 FR-08）：
 *   z_ICRS = R · up_cam
 *   δ = asin(z_z)，α = atan2(z_y, z_x) = LST
 *   lon = α − GAST，lat = geodetic(δ)
 * 误差：重力倾角 + 姿态 + 时间，按 1/cos φ 放大经度方向。
 */
object PositionSolver {

    /** 95% 分位（二维圆正态，Rayleigh 分布）。 */
    const val CEP95_FACTOR = 2.4477

    fun solve(
        rotation: Array<DoubleArray>,
        upCam: DoubleArray,
        context: SkyContext,
        gravitySigmaDeg: Double,
        attitudeSigmaDeg: Double,
        timeUncertaintySec: Double,
    ): PositionResult {
        val warnings = ArrayList<String>()
        val z = V.unit(apply(rotation, upCam))
        // z 是铅垂线方向在真赤道系（TOD）的赤纬 → 天文纬度 ≈ WGS84 大地纬度（差为垂线偏差，角秒级）。
        // 它不是地心纬度，不能再做 geodeticFromGeocentric（否则在 lat 30.8° 固定北偏 +0.1696°≈+18.9 km）。
        val decRad = asin(z[2].coerceIn(-1.0, 1.0))
        val ra = norm2pi(atan2(z[1], z[0]))
        val lonRad = normPi(ra - context.gast)
        val latRad = decRad

        val latDeg = Math.toDegrees(latRad)
        val lonDeg = Math.toDegrees(lonRad)

        if (abs(latDeg) > 70.0) warnings.add("high_latitude_longitude_amplification")

        val sigmaAng = sqrt(gravitySigmaDeg * gravitySigmaDeg + attitudeSigmaDeg * attitudeSigmaDeg)
        val meterPerDeg = 111_320.0
        val cosLat = cos(latRad).coerceAtLeast(0.05)
        val sigmaNs = sigmaAng * meterPerDeg
        val sigmaEw = sqrt((sigmaAng * meterPerDeg) * (sigmaAng * meterPerDeg) +
            (timeUncertaintySec * 465.1) * (timeUncertaintySec * 465.1)) / cosLat

        val semiMajor = CEP95_FACTOR * max(sigmaNs, sigmaEw)
        val semiMinor = CEP95_FACTOR * min(sigmaNs, sigmaEw)
        val azimuth = if (sigmaEw >= sigmaNs) 90.0 else 0.0

        return PositionResult(
            fix = GeoFix(latDeg, lonDeg, null),
            ellipse = ErrorEllipse(semiMajor, semiMinor, azimuth),
            warnings = warnings,
            zenithIcr = z,
        )
    }
}
