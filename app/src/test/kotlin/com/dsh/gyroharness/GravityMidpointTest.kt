// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.DeviceFrame
import com.dsh.gyroharness.astro.GravityEstimator
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.astro.apply
import com.dsh.gyroharness.astro.rotX
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.field.FrameMeta
import com.dsh.gyroharness.field.ImuRow
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertTrue
import org.junit.Test

/** 曝光中点锚定 + 陀螺姿态补偿的回归（对时/寻北都依赖 upCam）。 */
class GravityMidpointTest {
    private fun angleDeg(a: DoubleArray, b: DoubleArray): Double =
        Math.toDegrees(V.angle(V.unit(a), V.unit(b)))

    private fun accelBody(thetaRad: Double): DoubleArray =
        doubleArrayOf(0.0, sin(thetaRad), cos(thetaRad))

    @Test
    fun `曝光中点锚定_匀速转动时旧窗偏到曝光开始`() {
        val omega = 0.01 // rad/s，0.573°/s（低于旧静止门限 0.015）
        val anchorS = 0.25 // 500 ms 曝光的中点
        fun gyroMags(n: Int) = List(n) { omega }
        // 旧窗口：以曝光开始 t=0 为中心的 ±0.75 s（旧 gravityAt 行为）
        val oldT = (-150..150).map { it * 0.005 }
        val oldAcc = oldT.map { accelBody(omega * it) }
        val naive = GravityEstimator.estimate(oldAcc, gyroMags(oldAcc.size))
        // 新窗口：以曝光中点 t=0.25 为中心的 ±0.75 s
        val newT = (-100..200).map { it * 0.005 }
        val newAcc = newT.map { accelBody(omega * it) }
        val newGyro = newT.map { doubleArrayOf(omega, 0.0, 0.0) }
        val t0 = 1_000_000_000_000L
        val newTimes = newT.map { t0 + Math.round(it * 1e9) }
        val fixed = GravityEstimator.estimateAt(newAcc, newGyro, newTimes, t0 + 250_000_000L)

        val trueAtMid = accelBody(omega * anchorS)
        val errOld = angleDeg(naive.upCam, trueAtMid)
        val errNew = angleDeg(fixed.upCam, trueAtMid)
        println("MIDPOINT errOld=%.4f° errNew=%.4f° rotComp=%.3f°".format(errOld, errNew, fixed.rotCompDeg))
        assertTrue("旧窗（锚在曝光开始）应对曝光中点偏约 ω·0.25s≈0.143°，实际 %.3f°".format(errOld), errOld > 0.10)
        assertTrue("新估计应以曝光中点为锚，残余应 <0.005°，实际 %.4f°".format(errNew), errNew < 0.005)
    }

    @Test
    fun `变速转动_陀螺补偿消除平均方向偏差`() {
        // 机体系绕 x 转动：θ(t)=a t + b t²，ω(t)=a+2b t（变速）
        val a = 0.01
        val b = 0.15
        val t = (-200..200).map { it * 0.0025 } // ±0.5 s，约 2.4° 总转角
        val theta = t.map { a * it + b * it * it }
        val accel = theta.map { accelBody(it) }
        val gyro = t.map { doubleArrayOf(a + 2 * b * it, 0.0, 0.0) }
        val times = t.map { Math.round(it * 1e9) }
        val trueUp = doubleArrayOf(0.0, 0.0, 1.0)
        val naive = GravityEstimator.estimate(accel, gyro.map { Math.hypot(it[0], Math.hypot(it[1], it[2])) })
        val fixed = GravityEstimator.estimateAt(accel, gyro, times, 0L)
        val errOld = angleDeg(naive.upCam, trueUp)
        val errNew = angleDeg(fixed.upCam, trueUp)
        println("VARRATE errOld=%.3f° errNew=%.3f° rotComp=%.3f°".format(errOld, errNew, fixed.rotCompDeg))
        assertTrue("未补偿的对称窗对变速转动仍有偏差（实际 %.3f°）".format(errOld), errOld > 0.20)
        assertTrue("陀螺补偿后应恢复中点重力 <0.02°（实际 %.4f°）".format(errNew), errNew < 0.02)
        assertTrue("应报告窗口内约 2.4° 的补偿转角（实际 %.3f°）".format(fixed.rotCompDeg), fixed.rotCompDeg > 1.5)
    }

    @Test
    fun `gravityAt使用曝光中点和陀螺补偿`() {
        val omega = 0.01
        val t0 = 2_000_000_000_000L
        val expNs = 500_000_000L
        val tRefS = 0.25
        val imu = ArrayList<ImuRow>()
        for (ms in -760..1000 step 5) {
            val s = ms / 1000.0
            val acc = accelBody(omega * s)
            imu.add(ImuRow(t0 + ms * 1_000_000L, acc[0] * 9.8, acc[1] * 9.8, acc[2] * 9.8, omega, 0.0, 0.0))
        }
        val meta = FrameMeta(
            index = 0, sensorTimestampNs = t0, elapsedRealtimeNs = t0,
            wallClockUtcMs = 1_700_000_000_000L, exposureNs = expNs, iso = 1600,
            focalLengthMm = 6.0, focusDistanceDiopters = 0.0, zoomRatio = 1.0,
            width = 2048, height = 1536, bitDepth = 16, source = "raw16",
            oisEnabled = false, awbMode = -1, frameDurationNs = 0L,
        )
        val zero = doubleArrayOf(0.0, 0.0, 0.0)
        val ident = doubleArrayOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0)
        val g = FieldAnalyzer.gravityAt(imu, meta, 90, extrinsic = null, accelBias = zero, accelMap = ident)
        val expected = apply(DeviceFrame.cameraFromDevice(90), accelBody(omega * tRefS))
        val errNew = angleDeg(g.upCam, expected)
        // 旧行为：显式 anchorNs=t0 时把窗锚在曝光开始（与旧代码一致）
        val gOld = FieldAnalyzer.gravityAt(imu, meta, 90, anchorNs = t0, extrinsic = null, accelBias = zero, accelMap = ident)
        val errOld = angleDeg(gOld.upCam, expected)
        println("GRAVITYAT errOld=%.4f° errNew=%.4f° rotComp=%.3f° static=%s".format(
            errOld, errNew, g.rotCompDeg, g.isStatic,
        ))
        assertTrue("旧锚点相对曝光中点应差约 0.143°（实际 %.3f°）".format(errOld), errOld > 0.10)
        assertTrue("gravityAt 新实现应锚定曝光中点并补偿（实际 %.4f°）".format(errNew), errNew < 0.005)
        assertTrue("旋转仅 0.573°/s 应仍被接受为静态附近可用", g.isStatic)
    }
}
