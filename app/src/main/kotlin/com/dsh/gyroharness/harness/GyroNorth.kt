// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 双位置陀螺寻北（GYRO_NORTH）的纯算法层。
 *
 * **原理**：静止时 `ω = b + Ω_body`，三个方程四个未知数（三个偏置 + 方位），单历元欠定。
 * 换一个朝向再测一次，把两次数值直接相减——偏置 b 在设备系里是同一组数，直接消掉：
 *
 * ```
 * ω₁ − ω₂ = (I − G)·Ω₁                    G = 两朝向之间的机体旋转
 * g = M₁ᵀ(ω₁ − ω₂)                        （换到位置 1 的 level 系）
 * h = (I − R₂ₓ₂(β))⁻¹ · g_h               h 的方向就是北
 * ```
 *
 * 转角 β 不依赖陀螺积分精度：`|g_h| = 2·sin(|β|/2)·Ωh`，由**物理约束**反解；
 * 陀螺只负责给转向的**符号**（镜像二解靠它区分）。
 *
 * 几个好性质：
 * - 比例因子误差只缩放 |Ω|、不转方向，所以那个约 3% 的短积在这里不构成障碍；
 * - 转轴偏离竖直 1° 只漏进 `Ωv·sin1° ≈ 0.13 °/h`；
 * - 两位置水平姿态相近时，重力相关（g 灵敏）的偏置也一并抵消。
 */
object GyroNorth {

    /** 地球自转角速度，deg/h。 */
    const val RATE_EARTH_DEG_H = 15.041067

    /** 一个静止窗口的观测量。omega 单位 rad/s（设备系），up 为归一化的"上"。 */
    data class Window(
        val omega: DoubleArray,
        val up: DoubleArray,
        /** 窗口内每轴的标准差（rad/s），用于估 σ。 */
        val omegaSigma: DoubleArray = DoubleArray(3),
        val samples: Int = 0,
        /** 同一窗口的磁场均值（µT，设备系）；仅用于交叉参考，不参与解算。 */
        val mag: DoubleArray? = null,
    )

    data class Result(
        /** 机头(+Y)的真北方位角，度，[0,360)。 */
        val azDeg: Double,
        /** 镜像解的方位角：数据本身分不出这两个，只有陀螺的转向符号能区分。 */
        val azMirrorDeg: Double,
        /** 由物理约束反解出的转角（度，带符号）。 */
        val betaDeg: Double,
        /** 陀螺积分给出的转角（度，带符号），仅作一致性检查。 */
        val betaFromGyroDeg: Double,
        /** 两者之差（度）；正常应 < 5°。 */
        val betaMismatchDeg: Double,
        /** 相减后残留的垂直分量（deg/h），应 ≈ 0。 */
        val verticalResidualDegH: Double,
        /** 两位置的水平倾角差（度），越小越好。 */
        val levelDiffDeg: Double,
        /** 方位角标准不确定度（度，1σ）。 */
        val sigmaDeg: Double,
        /** 转角 β 的不确定度（度，1σ）；桌面噪声大时会到 10° 以上。 */
        val sigmaBetaDeg: Double = 0.0,
        /** 同一窗口磁+重力给出的机头方位（度）；磁干扰时不可信，仅作交叉参考。 */
        val magAzDeg: Double = Double.NaN,
        /** 磁场总强度（µT），用于判断磁参考是否可信。 */
        val magFieldUT: Double = Double.NaN,
    )

    // ------------------------------------------------------------------ 向量工具

    private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]

    private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    )

    private fun norm(a: DoubleArray) = sqrt(dot(a, a))

    private fun unit(a: DoubleArray): DoubleArray {
        val n = norm(a)
        return if (n < 1e-12) doubleArrayOf(0.0, 0.0, 1.0) else doubleArrayOf(a[0] / n, a[1] / n, a[2] / n)
    }

    private fun scale(a: DoubleArray, s: Double) = doubleArrayOf(a[0] * s, a[1] * s, a[2] * s)

    private fun sub(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[0] - b[0], a[1] - b[1], a[2] - b[2])

    /**
     * 由"上"构造 level→device 旋转矩阵：列向量 = level 轴在设备系中的坐标。
     * `Xl` = 机头(+Y) 在水平面上的投影；`Yl` = up × Xl；`U` = up。
     */
    fun levelMatrix(upIn: DoubleArray): Array<DoubleArray> {
        val u = unit(upIn)
        val yAxis = doubleArrayOf(0.0, 1.0, 0.0)
        var x = sub(yAxis, scale(u, dot(yAxis, u)))
        if (norm(x) < 1e-6) x = doubleArrayOf(1.0, 0.0, 0.0)
        x = unit(sub(x, scale(u, dot(x, u))))
        val y = cross(u, x)
        return arrayOf(
            doubleArrayOf(x[0], y[0], u[0]),
            doubleArrayOf(x[1], y[1], u[1]),
            doubleArrayOf(x[2], y[2], u[2]),
        )
    }

    /** Mᵀ v。 */
    private fun transposeTimes(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
        m[0][0] * v[0] + m[1][0] * v[1] + m[2][0] * v[2],
        m[0][1] * v[0] + m[1][1] * v[1] + m[2][1] * v[2],
        m[0][2] * v[0] + m[1][2] * v[1] + m[2][2] * v[2],
    )

    // ------------------------------------------------------------------ 求解

    /**
     * @param betaGyroDeg 陀螺积分给出的**带符号**转角（机头方位的变化量，度）。
     *   只用到它的符号；量值只用于一致性检查。
     * @param latDeg 纬度。城市级精度即可——纬度误差主要进垂直分量，对水平方位影响极小。
     */
    fun solve(w1: Window, w2: Window, latDeg: Double, betaGyroDeg: Double): Result? {
        val m1 = levelMatrix(w1.up)

        val levelDiff = Math.toDegrees(
            acos(dot(unit(w1.up), unit(w2.up)).coerceIn(-1.0, 1.0)),
        )

        val g = transposeTimes(m1, sub(w1.omega, w2.omega)).let {
            val k = 180.0 / PI * 3600.0
            doubleArrayOf(it[0] * k, it[1] * k, it[2] * k)
        }

        val omegaH = RATE_EARTH_DEG_H * cos(Math.toRadians(latDeg))
        val gH = hypot(g[0], g[1])
        if (gH < 1e-3) return null

        // |g_h| = 2 sin(|β|/2) Ωh。β=180° 时比值正好是 1，浮点误差会略超，这里夹紧而不是拒绝。
        val ratio = (gH / (2.0 * omegaH)).coerceIn(0.0, 1.0)
        if (ratio < 0.05) return null
        val betaMag = 2.0 * asin(ratio)
        val sign = if (betaGyroDeg < 0) -1.0 else 1.0
        // β 接近 180° 时 |g| 到了平台（d|g|/dβ = Ωh·cos(β/2) → 0），反解没有约束力。
        // 这时必须直接用陀螺积分出的转角；对称性保证 R(+180)=R(-180)，符号也不重要。
        val cosHalf = abs(cos(betaMag / 2.0))
        val illConditioned = cosHalf < 0.30
        val beta = if (illConditioned) Math.toRadians(betaGyroDeg) else sign * betaMag

        // h = (I − R(β))⁻¹ g_h
        val c = cos(beta)
        val s = sin(beta)
        val a11 = 1.0 - c
        val a12 = s
        val a21 = -s
        val a22 = 1.0 - c
        val det = a11 * a22 - a12 * a21
        if (abs(det) < 1e-9) return null
        val hx = (a22 * g[0] - a12 * g[1]) / det
        val hy = (-a21 * g[0] + a11 * g[1]) / det

        var az = Math.toDegrees(atan2(hy, hx)) % 360.0
        if (az < 0) az += 360.0

        // 镜像解（β 反号）：两者对数据的拟合完全相同，只有陀螺的转向能区分
        val betaM = -beta
        val cM = cos(betaM)
        val sM = sin(betaM)
        val b11 = 1.0 - cM
        val b12 = sM
        val b21 = -sM
        val b22 = 1.0 - cM
        val detM = b11 * b22 - b12 * b21
        var azMirror = Double.NaN
        if (abs(detM) > 1e-9) {
            val mx = (b22 * g[0] - b12 * g[1]) / detM
            val my = (-b21 * g[0] + b11 * g[1]) / detM
            azMirror = Math.toDegrees(atan2(my, mx)) % 360.0
            if (azMirror < 0) azMirror += 360.0
        }

        // σ：两窗口均值噪声 → g 的噪声 → h 的方向噪声 + β 反解的半角误差
        val sigmaG = sqrt(meanSigma(w1) * meanSigma(w1) + meanSigma(w2) * meanSigma(w2)) *
            (180.0 / PI * 3600.0)
        val sinHalf = sin(betaMag / 2.0).coerceAtLeast(1e-3)
        val sigmaAzH = if (sigmaG > 0) Math.toDegrees(sigmaG / (2.0 * sinHalf * omegaH)) else 0.0
        val sigmaBeta = when {
            illConditioned -> 1.5 // 180° 附近由陀螺积分精度决定（~1°）
            sigmaG > 0 -> Math.toDegrees(sigmaG / (omegaH * cosHalf.coerceAtLeast(0.30)))
            else -> 0.0
        }
        val sigma = sqrt(sigmaAzH * sigmaAzH + 0.25 * sigmaBeta * sigmaBeta).coerceAtLeast(0.2)

        val mismatch = abs(
            wrap180(Math.toDegrees(beta) - betaGyroDeg),
        )

        return Result(
            azDeg = az,
            azMirrorDeg = azMirror,
            betaDeg = Math.toDegrees(beta),
            betaFromGyroDeg = betaGyroDeg,
            betaMismatchDeg = mismatch,
            verticalResidualDegH = g[2],
            levelDiffDeg = levelDiff,
            sigmaDeg = sigma,
            sigmaBetaDeg = sigmaBeta,
        )
    }

    /** 每轴窗口均值噪声（rad/s）。 */
    private fun meanSigma(w: Window): Double {
        if (w.samples <= 0) return 0.0
        val s = sqrt(
            (w.omegaSigma[0] * w.omegaSigma[0] +
                w.omegaSigma[1] * w.omegaSigma[1] +
                w.omegaSigma[2] * w.omegaSigma[2]) / 3.0,
        )
        return s / sqrt(w.samples.toDouble())
    }

    fun wrap180(d: Double): Double {
        var x = d % 360.0
        if (x <= -180.0) x += 360.0
        if (x > 180.0) x -= 360.0
        return x
    }
}



