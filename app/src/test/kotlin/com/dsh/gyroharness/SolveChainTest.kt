// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.AstroTime
import com.dsh.gyroharness.astro.DeviceFrame
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.astro.norm2pi
import com.dsh.gyroharness.field.DeviceCalib
import java.io.File
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 完整链路：星图旋转（相机→真赤道）+ 标定后天顶 → **真北方位 + 盲对时 UTC**。
 *
 * 合成真值：给定站点、时刻、机头朝向，反推 rotation 与 camera 系天顶，再解回来。
 */
class SolveChainTest {

    private val latDeg = 31.2
    private val lonDeg = 121.5
    private val orientation = 90

    private fun utcMs(y: Int, mo: Int, d: Int, h: Int, mi: Int): Long =
        AstroTime.unixMillisFromJd(AstroTime.julianDay(y, mo, d, h, mi, 0.0))

    /** 造出 (rotation cam→TOD, upCam, 真实机头方位)。 */
    private fun synthetic(truthMs: Long, azDeg: Double): Triple<Array<DoubleArray>, DoubleArray, Double> {
        val ctx = SkyContext.at(truthMs)
        val lst = ctx.gast + Math.toRadians(lonDeg)
        val phi = Math.toRadians(latDeg)
        val up = doubleArrayOf(cos(phi) * cos(lst), cos(phi) * sin(lst), sin(phi))
        val north = V.unit(doubleArrayOf(-up[0] * up[2], -up[1] * up[2], 1.0 - up[2] * up[2]))
        val east = doubleArrayOf(
            north[1] * up[2] - north[2] * up[1],
            north[2] * up[0] - north[0] * up[2],
            north[0] * up[1] - north[1] * up[0],
        )
        val a = Math.toRadians(azDeg)
        val yDev = V.unit(V.add(V.scale(north, cos(a)), V.scale(east, sin(a))))
        val zDev = V.unit(up)
        val xDev = V.unit(
            doubleArrayOf(
                yDev[1] * zDev[2] - yDev[2] * zDev[1],
                yDev[2] * zDev[0] - yDev[0] * zDev[2],
                yDev[0] * zDev[1] - yDev[1] * zDev[0],
            ),
        )
        // 设备→TOD（列 = 设备轴在 TOD 中）
        val rdt = arrayOf(
            doubleArrayOf(xDev[0], yDev[0], zDev[0]),
            doubleArrayOf(xDev[1], yDev[1], zDev[1]),
            doubleArrayOf(xDev[2], yDev[2], zDev[2]),
        )
        val cam = DeviceFrame.cameraFromDevice(orientation)
        // 相机→TOD = 设备→TOD · 相机←设备ᵀ
        val m = mul(rdt, transpose(cam))
        // 天顶在相机系 = Mᵀ · up
        val upCam = V.unit(
            doubleArrayOf(
                m[0][0] * up[0] + m[1][0] * up[1] + m[2][0] * up[2],
                m[0][1] * up[0] + m[1][1] * up[1] + m[2][1] * up[2],
                m[0][2] * up[0] + m[1][2] * up[1] + m[2][2] * up[2],
            ),
        )
        // 真实机头方位
        val trueAz = Math.toDegrees(norm2pi(atan2(V.dot(east, yDev), V.dot(north, yDev))))
        return Triple(m, upCam, trueAz)
    }

    @Test
    fun `一帧星图同时给出真北与UTC`() {
        val truth = utcMs(2026, 6, 15, 12, 0)
        for (az0 in doubleArrayOf(0.0, 37.0, 181.5, 299.0)) {
            val (rot, upCam, trueAz) = synthetic(truth, az0)
            val device = truth + 3 * 3_600_000L
            val r = SolveChain.fromPlate(rot, upCam, lonDeg, latDeg, device, device)
            val dAz = abs(((r.northAzDeg - trueAz + 540.0) % 360.0) - 180.0)
            val dT = abs(r.utcMillis - truth) / 1000.0
            assertTrue("方位误差应 <0.05°（实际 %.4f°）".format(dAz), dAz < 0.05)
            assertTrue("时间误差应 <2 s（实际 %.2f s）".format(dT), dT < 2.0)
            assertEquals("对时量应约 −3 h", -3.0 * 3_600_000.0, r.offsetMs.toDouble(), 3_000.0)
            assertEquals("天顶赤纬应等于纬度", latDeg, r.zenithDecDeg, 0.01)
        }
    }

    @Test
    fun `不同日期与时刻都成立`() {
        val cases = listOf(
            Triple(2026, 1, 10) to 3,
            Triple(2026, 9, 20) to 6,
            Triple(2027, 2, 5) to 15,
        )
        for ((ymd, hour) in cases) {
            val truth = utcMs(ymd.first, ymd.second, ymd.third, hour, 17)
            val (rot, upCam, trueAz) = synthetic(truth, 123.4)
            val r = SolveChain.fromPlate(rot, upCam, lonDeg, latDeg, truth, truth + 5 * 3_600_000L)
            val dT = abs(r.utcMillis - truth) / 1000.0
            val dAz = abs(((r.northAzDeg - trueAz + 540.0) % 360.0) - 180.0)
            assertTrue("%s 时间误差 %.2f s 应 <3 s".format(ymd, dT), dT < 3.0)
            assertTrue("%s 方位误差 %.4f° 应 <0.05°".format(ymd, dAz), dAz < 0.05)
        }
    }

    /**
     * 天顶方向被零偏带偏 1.84° 时，链路会一起错：
     * 方位错 ~1.8°、时间错几分钟。这就是必须用标定参数的原因。
     */
    @Test
    fun `天顶偏一度半方位与时间都会错`() {
        val truth = utcMs(2026, 6, 15, 12, 0)
        val (rot, upCam, trueAz) = synthetic(truth, 90.0)
        // 把天顶沿"东西"方向偏 1.84°（等效于不扣零偏）
        val tilt = Math.toRadians(1.84)
        val upBad = V.unit(doubleArrayOf(upCam[0] + sin(tilt), upCam[1], upCam[2] + (cos(tilt) - 1.0)))
        val r = SolveChain.fromPlate(rot, upBad, lonDeg, latDeg, truth, truth)
        val dAz = abs(((r.northAzDeg - trueAz + 540.0) % 360.0) - 180.0)
        val dT = abs(r.utcMillis - truth) / 1000.0
        assertTrue("方位误差应 >1°（实际 %.2f°）".format(dAz), dAz > 1.0)
        assertTrue("时间误差应 >60 s（实际 %.0f s）".format(dT), dT > 60.0)
    }

    /** 用真实标定文件走一遍：扣零偏后的天顶应几乎不引入误差。 */
    @Test
    fun `真实标定文件能接入链路`() {
        val calib = DeviceCalib.load(File("src/test/resources/device-params"))
        assertNotNull("标定文件应可读", calib)
        calib!!
        assertTrue("零偏倾角应 >1°", calib.biasTiltDeg() > 1.0)
        // 平放：真实 up = +Z_dev，实测 accel = g·up + bias
        val g = 9.81
        val b = calib.accelBias!!
        val accel = doubleArrayOf(b[0], b[1], g + b[2])
        // 真值：相机系天顶 = 外参 · 设备→相机 · (+Z_dev)
        val mdev = DeviceFrame.cameraFromDevice(orientation)
        val upCamTruth = calib.extrinsic!!.applyTo(
            V.unit(
                doubleArrayOf(
                    mdev[0][2], mdev[1][2], mdev[2][2],
                ),
            ),
        )
        val upCamFixed = calib.upCamera(accel, applyStarVertical = false)
        val upCamRaw = calib.upCameraRaw(accel)
        val errFixed = Math.toDegrees(Math.acos(V.dot(upCamFixed, upCamTruth).coerceIn(-1.0, 1.0)))
        val errRaw = Math.toDegrees(Math.acos(V.dot(upCamRaw, upCamTruth).coerceIn(-1.0, 1.0)))
        assertTrue("不扣零偏应偏 >1.5°（实际 %.2f°）".format(errRaw), errRaw > 1.5)
        assertTrue("扣零偏后应 <0.1°（实际 %.4f°）".format(errFixed), errFixed < 0.1)
    }

    // -------------------------------------------------------------- 小工具

    private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val out = Array(3) { DoubleArray(3) }
        for (i in 0..2) for (j in 0..2) {
            var s = 0.0
            for (k in 0..2) s += a[i][k] * b[k][j]
            out[i][j] = s
        }
        return out
    }

    private fun transpose(m: Array<DoubleArray>): Array<DoubleArray> =
        Array(3) { i -> DoubleArray(3) { j -> m[j][i] } }
}

