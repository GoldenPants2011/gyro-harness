// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 陀螺台架用的最小线代：3×3 行主序旋转矩阵 + SO(3) 指数映射。
 *
 * **约定（与 Android `SensorManager.getRotationMatrix` 一致）**
 * - `R` 是 device→world，world = ENU（X 东、Y 北、Z 上）；
 * - `R` 的三行分别是：第 0 行 = 东轴在设备系中的坐标，第 1 行 = 北轴，第 2 行 = 天顶；
 * - 所以 **北在设备系 = R[1]**，**上在设备系 = R[2]**；
 * - 设备系沿用 Android：+X 右、+Y 机头（屏幕上方）、+Z 出屏。
 *
 * 陀螺积分：角速度 ω 在**设备系**，姿态按 `R ← R · exp([ω]×·dt)` 递推（右乘、有源旋转）。
 */
object HMat {

    fun identity(): Array<DoubleArray> = arrayOf(
        doubleArrayOf(1.0, 0.0, 0.0),
        doubleArrayOf(0.0, 1.0, 0.0),
        doubleArrayOf(0.0, 0.0, 1.0),
    )

    /** 反对称矩阵 [w]×（标准右手约定）。 */
    fun skew(w: DoubleArray): Array<DoubleArray> = arrayOf(
        doubleArrayOf(0.0, -w[2], w[1]),
        doubleArrayOf(w[2], 0.0, -w[0]),
        doubleArrayOf(-w[1], w[0], 0.0),
    )

    /**
     * Rodrigues 公式：exp([w]×·dt)。
     * `w` 是角速度（rad/s），`dt` 是秒。小角度时退回一阶近似，避免除零。
     */
    fun expSO3(w: DoubleArray, dt: Double): Array<DoubleArray> {
        val wx = w[0] * dt
        val wy = w[1] * dt
        val wz = w[2] * dt
        val theta = sqrt(wx * wx + wy * wy + wz * wz)
        if (theta < 1e-9) {
            // I + [w]×·dt（小角度一阶）
            return arrayOf(
                doubleArrayOf(1.0, -wz, wy),
                doubleArrayOf(wz, 1.0, -wx),
                doubleArrayOf(-wy, wx, 1.0),
            )
        }
        val kx = wx / theta
        val ky = wy / theta
        val kz = wz / theta
        val c = cos(theta)
        val s = sin(theta)
        val v = 1.0 - c
        return arrayOf(
            doubleArrayOf(c + kx * kx * v, kx * ky * v - kz * s, kx * kz * v + ky * s),
            doubleArrayOf(ky * kx * v + kz * s, c + ky * ky * v, ky * kz * v - kx * s),
            doubleArrayOf(kz * kx * v - ky * s, kz * ky * v + kx * s, c + kz * kz * v),
        )
    }

    fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val out = Array(3) { DoubleArray(3) }
        for (i in 0..2) for (j in 0..2) {
            out[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j]
        }
        return out
    }

    /**
     * 由重力（比力）与磁场求 device→world（ENU）。
     * 算法等价于 `SensorManager.getRotationMatrix`：东 = normalize(m × a)，北 = a × 东，上 = a。
     * 退化（无加速度 / 磁场与重力平行）返回 null。
     */
    fun attitudeFromAccelMag(accel: DoubleArray, mag: DoubleArray): Array<DoubleArray>? {
        if (accel.size < 3 || mag.size < 3) return null
        val an = sqrt(accel[0] * accel[0] + accel[1] * accel[1] + accel[2] * accel[2])
        if (an < 0.1) return null
        val ax = accel[0] / an
        val ay = accel[1] / an
        val az = accel[2] / an
        // H = m × a
        var hx = mag[1] * az - mag[2] * ay
        var hy = mag[2] * ax - mag[0] * az
        var hz = mag[0] * ay - mag[1] * ax
        val hn = sqrt(hx * hx + hy * hy + hz * hz)
        if (hn < 1e-6) return null
        hx /= hn
        hy /= hn
        hz /= hn
        // M = a × H
        val mx = ay * hz - az * hy
        val my = az * hx - ax * hz
        val mz = ax * hy - ay * hx
        return arrayOf(
            doubleArrayOf(hx, hy, hz),
            doubleArrayOf(mx, my, mz),
            doubleArrayOf(ax, ay, az),
        )
    }

    /** 世界系（ENU）绕竖直轴转 `deltaRad`：用于注入"模拟磁偏角"。 */
    /**
     * 只用重力构造 device->world（ENU），方位零点是任意的。
     *
     * 用途：无磁参考的闭环测试——把基准方位定义成 0，手持走一圈再放回原位，
     * 结算读到的方位角就是陀螺的累积误差，全程不碰磁力计。
     */
    fun attitudeFromUp(accel: DoubleArray): Array<DoubleArray>? {
        if (accel.size < 3) return null
        val an = sqrt(accel[0] * accel[0] + accel[1] * accel[1] + accel[2] * accel[2])
        if (an < 0.1) return null
        val ux = accel[0] / an
        val uy = accel[1] / an
        val uz = accel[2] / an
        var rx = 1.0
        var ry = 0.0
        var rz = 0.0
        if (kotlin.math.abs(ux) > 0.9) {
            rx = 0.0
            ry = 1.0
            rz = 0.0
        }
        val dot = rx * ux + ry * uy + rz * uz
        var ex = rx - dot * ux
        var ey = ry - dot * uy
        var ez = rz - dot * uz
        val en = sqrt(ex * ex + ey * ey + ez * ez)
        if (en < 1e-6) return null
        ex /= en
        ey /= en
        ez /= en
        val nx = uy * ez - uz * ey
        val ny = uz * ex - ux * ez
        val nz = ux * ey - uy * ex
        return arrayOf(
            doubleArrayOf(ex, ey, ez),
            doubleArrayOf(nx, ny, nz),
            doubleArrayOf(ux, uy, uz),
        )
    }

    fun yawWorld(r: Array<DoubleArray>, deltaRad: Double): Array<DoubleArray> {
        if (deltaRad == 0.0) return r
        val c = cos(deltaRad)
        val s = sin(deltaRad)
        val m = arrayOf(
            doubleArrayOf(c, s, 0.0),
            doubleArrayOf(-s, c, 0.0),
            doubleArrayOf(0.0, 0.0, 1.0),
        )
        return mul(m, r)
    }

    /**
     * 设备某轴在世界系中的方位角（0=北，顺时针增，[0,360)）。
     * 默认轴 = 机身 +Y（机头 / 屏幕上方向）。
     */
    fun azimuthDeg(r: Array<DoubleArray>, axis: DoubleArray = doubleArrayOf(0.0, 1.0, 0.0)): Double {
        val e = r[0][0] * axis[0] + r[0][1] * axis[1] + r[0][2] * axis[2]
        val n = r[1][0] * axis[0] + r[1][1] * axis[1] + r[1][2] * axis[2]
        var d = Math.toDegrees(atan2(e, n))
        if (d < 0) d += 360.0
        return d
    }

    /**
     * 北相对"屏幕上方"（设备 +Y）的屏幕角，顺时针为正，范围 (−180,180]。
     * 手机屏幕朝上摊平时，这个角就是"北在屏幕上指向几点钟"。
     */
    fun northScreenDeg(r: Array<DoubleArray>): Double {
        var d = Math.toDegrees(atan2(r[1][0], r[1][1]))
        if (d <= -180.0) d += 360.0
        if (d > 180.0) d -= 360.0
        return d
    }

    /** 设备 +Z（屏幕法线）与天顶的夹角（度）；屏幕朝上平放时 ≈ 0。 */
    fun tiltDeg(r: Array<DoubleArray>): Double {
        val uz = r[2][2].coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(uz))
    }

    /** 由加速度计单独求倾角（绝对、无漂移）：up = +a（Android 比力约定）。 */
    fun tiltFromAccelDeg(accel: DoubleArray): Double {
        val n = sqrt(accel[0] * accel[0] + accel[1] * accel[1] + accel[2] * accel[2])
        if (n < 0.1) return 0.0
        return Math.toDegrees(acos((accel[2] / n).coerceIn(-1.0, 1.0)))
    }

    /** 折到 (−180,180]。 */
    fun wrap180(deg: Double): Double {
        var d = deg % 360.0
        if (d <= -180.0) d += 360.0
        if (d > 180.0) d -= 360.0
        return d
    }
}


