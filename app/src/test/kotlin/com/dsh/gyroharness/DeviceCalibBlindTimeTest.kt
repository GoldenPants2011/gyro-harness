// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.AstroTime
import com.dsh.gyroharness.astro.BlindTime
import com.dsh.gyroharness.astro.DeviceFrame
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.field.DeviceCalib
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 本机标定参数进入盲对时链路的**必要性**验证。
 *
 * 用工作区里的真实标定值（`.private/starpos-device-params` 的副本）：
 *  - 加速度零偏 0.31 m/s² ≈ 1.8° 倾角误差 → 恒星时错 ≈2.1° → **≈8 分钟**；
 *  - 外参 4.89° 同量级。
 *
 * 所以盲对时**必须**走 [DeviceCalib.upCamera] 而不是直接用原始加速度。
 */
class DeviceCalibBlindTimeTest {

    private val latDeg = 31.2
    private val lonDeg = 121.5
    private val orientation = 90

    private fun loadParams(): DeviceCalib {
        val dir = File("src/test/resources/device-params")
        assertTrue("测试资源目录应存在：${dir.absolutePath}", dir.isDirectory)
        val calib = DeviceCalib.load(dir)
        assertNotNull("三份标定文件应能解析", calib)
        return calib!!
    }

    @Test
    fun `真实标定文件能读出来且量级合理`() {
        val c = loadParams()
        assertNotNull("加速度零偏应读到", c.accelBias)
        val tilt = c.biasTiltDeg()
        // 0.31 m/s² / 9.81 ≈ 0.032 → 1.8°
        assertTrue("零偏倾角应在 1.5–2.2°（实际 %.2f°）".format(tilt), tilt in 1.5..2.2)
        assertNotNull("外参应读到", c.extrinsic)
        assertTrue("外参角度应在 3–7°（实际 %.2f°）".format(c.extrinsic!!.angleDeg), c.extrinsic!!.angleDeg in 3.0..7.0)
        assertNotNull("星垂修正应读到", c.starVertical)
        assertTrue("星垂修正应在 3–10°（实际 %.2f°）".format(c.starVertical!!.magnitudeDeg), c.starVertical!!.magnitudeDeg in 3.0..10.0)
    }

    /**
     * 天顶方向误差 → 盲对时误差的传播。
     *
     * 用真实零偏构造一个"平放、屏幕朝上"的加速度读数：
     * 真实 up = +Z_dev，实测 a = g·up + b。方向修正前后各算一次天顶误差，
     * 再按 15°/h 折算成时间误差。
     */
    @Test
    fun `不扣零偏会让盲对时差几分钟`() {
        val c = loadParams()
        val g = 9.81
        val upTrue = doubleArrayOf(0.0, 0.0, 1.0)
        val b = c.accelBias!!
        val accelRaw = doubleArrayOf(g * upTrue[0] + b[0], g * upTrue[1] + b[1], g * upTrue[2] + b[2])

        val upRawDev = V.unit(accelRaw)
        val errRawDeg = Math.toDegrees(acosSafe(V.dot(upTrue, upRawDev)))

        val upFixedDev = V.unit(
            doubleArrayOf(accelRaw[0] - b[0], accelRaw[1] - b[1], accelRaw[2] - b[2]),
        )
        val errFixedDeg = Math.toDegrees(acosSafe(V.dot(upTrue, upFixedDev)))

        // 时间误差 ≈ 天顶误差 / 15°/h（赤经方向的几何放大 1/cosφ ≈ 1.17，这里按保守 1.0 算）
        val minutesRaw = errRawDeg / 15.0 * 60.0
        val minutesFixed = errFixedDeg / 15.0 * 60.0

        assertTrue("未扣零偏的天顶误差应 >1.5°（实际 %.2f°）".format(errRawDeg), errRawDeg > 1.5)
        assertTrue("未扣零偏的时间误差应 >5 分钟（实际 %.1f 分）".format(minutesRaw), minutesRaw > 5.0)
        assertTrue("扣零偏后应 <0.01°（实际 %.4f°）".format(errFixedDeg), errFixedDeg < 0.01)
        assertTrue("扣零偏后时间误差应 <0.1 分（实际 %.3f 分）".format(minutesFixed), minutesFixed < 0.1)
    }

    /**
     * 端到端：真实标定 + 合成星图旋转 → 盲对时。
     * 与"不做修正"的路径对比，修正后误差应该小一个数量级以上。
     */
    @Test
    fun `走完整修正链的盲对时误差远小于不做修正`() {
        val c = loadParams()
        val truth = AstroTime.unixMillisFromJd(AstroTime.julianDay(2026, 6, 15, 12, 0, 0.0))
        val ctx = SkyContext.at(truth)
        val lst = ctx.gast + Math.toRadians(lonDeg)
        val phi = Math.toRadians(latDeg)
        val zTod = doubleArrayOf(cos(phi) * cos(lst), cos(phi) * sin(lst), sin(phi))

        // 设一个真实的相机姿态：相机系天顶 = cameraFromDevice(90)·(+Z_dev) 再叠外参的反向
        // 简化：直接令"真天顶在相机系"为 e3，然后据此反推加速度真值。
        val zCamTrue = doubleArrayOf(0.0, 0.0, 1.0)
        // 由 zCamTrue 反推设备系天顶：upDev = mdevᵀ · (外参ᵀ·zCam)
        val mdev = DeviceFrame.cameraFromDevice(orientation)
        val ext = c.extrinsic!!
        // 先撤掉外参（applyTo 是正交旋转，逆 = 转置）
        val mExt = arrayOf(
            doubleArrayOf(ext.m!![0], ext.m!![1], ext.m!![2]),
            doubleArrayOf(ext.m!![3], ext.m!![4], ext.m!![5]),
            doubleArrayOf(ext.m!![6], ext.m!![7], ext.m!![8]),
        )
        val zNoExt = matVecT(mExt, zCamTrue)
        val upDevTrue = matVecT(mdev, zNoExt)
        // 相机 → 真赤道旋转：让"相机系天顶"正好映射到 zTod
        val rot = rotationTakingTo(zCamTrue, zTod)

        val g = 9.81
        val b = c.accelBias!!
        val accelRaw = doubleArrayOf(
            g * upDevTrue[0] + b[0], g * upDevTrue[1] + b[1], g * upDevTrue[2] + b[2],
        )
        val device = truth + 4 * 3_600_000L

        // ① 不做任何修正：直接归一化原始加速度，走同一条相机链
        val upCamRaw = V.unit(matVec(mdev, V.unit(accelRaw)))
        val solvedRaw = BlindTime.fromStarRotation(rot, upCamRaw, lonDeg, device, device)
        val errRawS = abs(solvedRaw.utcMillis - truth) / 1000.0

        // ② 走修正链（扣零偏 + 外参）。星垂修正是用真实星会话拟合出的残差项，
        //    合成真值里不含这个残差，所以这里关掉（真机链路上要开）。
        val upCamFixed = c.upCamera(accelRaw, applyStarVertical = false)
        val upCamFixedWithSv = c.upCamera(accelRaw, applyStarVertical = true)
        val solvedFixed = BlindTime.fromStarRotation(rot, upCamFixed, lonDeg, device, device)
        val errFixedS = abs(solvedFixed.utcMillis - truth) / 1000.0

        assertTrue("不做修正时误差应 >100 s（实际 %.0f s）".format(errRawS), errRawS > 100.0)
        assertTrue("走修正链后误差应 <60 s（实际 %.1f s）".format(errFixedS), errFixedS < 60.0)
        assertTrue(
            "修正链应至少好 3 倍（%.0f s → %.1f s）".format(errRawS, errFixedS),
            errFixedS * 3.0 < errRawS,
        )
        // 星垂修正是真机残差项：合成真值里没有它，套上去反而会引入 ~5.7° 的偏差 —— 
        // 这条断言把"它不能乱用"钉死，避免以后有人在合成数据上验证时误判。
        val errSvS = abs(
            BlindTime.fromStarRotation(rot, upCamFixedWithSv, lonDeg, device, device).utcMillis - truth,
        ) / 1000.0
        assertTrue(
            "星垂修正不应加到不含该残差的合成真值上（实际 %.0f s）".format(errSvS),
            errSvS > 100.0,
        )
    }

    // ---------------------------------------------------------------- 小工具

    private fun acosSafe(x: Double) = Math.acos(x.coerceIn(-1.0, 1.0))

    private fun matVec(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(
        m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
        m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
        m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
    )

    /** 乘转置：mᵀ·v（正交矩阵的逆）。 */
    private fun matVecT(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(
        m[0][0] * v[0] + m[1][0] * v[1] + m[2][0] * v[2],
        m[0][1] * v[0] + m[1][1] * v[1] + m[2][1] * v[2],
        m[0][2] * v[0] + m[1][2] * v[1] + m[2][2] * v[2],
    )

    /** 求一个把 a 转到 b 的旋转（最小旋转），用于造合成姿态。 */
    private fun rotationTakingTo(a: DoubleArray, b: DoubleArray): Array<DoubleArray> {
        val ua = V.unit(a)
        val ub = V.unit(b)
        val v = doubleArrayOf(
            ua[1] * ub[2] - ua[2] * ub[1],
            ua[2] * ub[0] - ua[0] * ub[2],
            ua[0] * ub[1] - ua[1] * ub[0],
        )
        val c = V.dot(ua, ub)
        val s = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        if (s < 1e-12) {
            return if (c > 0) arrayOf(
                doubleArrayOf(1.0, 0.0, 0.0),
                doubleArrayOf(0.0, 1.0, 0.0),
                doubleArrayOf(0.0, 0.0, 1.0),
            ) else arrayOf(
                doubleArrayOf(-1.0, 0.0, 0.0),
                doubleArrayOf(0.0, -1.0, 0.0),
                doubleArrayOf(0.0, 0.0, 1.0),
            )
        }
        val k = doubleArrayOf(v[0] / s, v[1] / s, v[2] / s)
        val kx = arrayOf(
            doubleArrayOf(0.0, -k[2], k[1]),
            doubleArrayOf(k[2], 0.0, -k[0]),
            doubleArrayOf(-k[1], k[0], 0.0),
        )
        val th = Math.atan2(s, c)
        val i = arrayOf(
            doubleArrayOf(1.0, 0.0, 0.0),
            doubleArrayOf(0.0, 1.0, 0.0),
            doubleArrayOf(0.0, 0.0, 1.0),
        )
        val k2 = mul3(kx, kx)
        return Array(3) { r ->
            DoubleArray(3) { col ->
                i[r][col] + sin(th) * kx[r][col] + (1 - cos(th)) * k2[r][col]
            }
        }
    }

    private fun mul3(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val out = Array(3) { DoubleArray(3) }
        for (i in 0..2) for (j in 0..2) {
            var s = 0.0
            for (k in 0..2) s += a[i][k] * b[k][j]
            out[i][j] = s
        }
        return out
    }
}

