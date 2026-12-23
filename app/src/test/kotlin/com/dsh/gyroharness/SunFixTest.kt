// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.CameraIntrinsics
import com.dsh.gyroharness.astro.DeviceFrame
import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.harness.SunFix
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SunFix 端到端合成验证：造一帧"相机正对太阳"的图（已知姿态、已知时刻），
 * 看解出来的真北方位与 UTC 是否回到真值。
 */
class SunFixTest {

    private val lat = 30.8
    private val lon = 120.7
    private val w = 1024
    private val h = 768

    private fun mv(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
        m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
        m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
        m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
    )

    private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    )

    private fun unit(a: DoubleArray): DoubleArray {
        val n = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2])
        return doubleArrayOf(a[0] / n, a[1] / n, a[2] / n)
    }

    @Test
    fun `合成日面能解出真北与时间`() {
        val t0 = 1796371828352L // 2026-12-04 08:10:28 UTC
        val site = Moon.Site(Math.toRadians(lat), Math.toRadians(lon))
        val ephem = Moon.sunEphemerisAt(t0)
        val gast = SkyContext.at(t0).gast
        val alt = Moon.altitudeRad(site, ephem, t0, gast)
        val az = Moon.azimuthRad(site, ephem, gast)
        println("真值：alt=%.2f az=%.2f".format(Math.toDegrees(alt), Math.toDegrees(az)))

        // 太阳在 ENU（东-北-天）中的方向
        val sunEnu = doubleArrayOf(cos(alt) * sin(az), cos(alt) * cos(az), sin(alt))

        // 相机 +Z 指向太阳；+X = 天顶 × 太阳方向；+Y = Z × X
        val zAxis = unit(sunEnu)
        val xAxis = unit(cross(doubleArrayOf(0.0, 0.0, 1.0), zAxis))
        val yAxis = unit(cross(zAxis, xAxis))
        // camToEnu：列 = 相机三轴在 ENU 中的分量
        val camToEnu = arrayOf(
            doubleArrayOf(xAxis[0], yAxis[0], zAxis[0]),
            doubleArrayOf(xAxis[1], yAxis[1], zAxis[1]),
            doubleArrayOf(xAxis[2], yAxis[2], zAxis[2]),
        )
        val enuToCam = Array(3) { r -> DoubleArray(3) { c -> camToEnu[c][r] } }

        val sunCam = mv(enuToCam, sunEnu)          // 应为 (0,0,1)
        val upCam = mv(enuToCam, doubleArrayOf(0.0, 0.0, 1.0))

        val cam = CameraIntrinsics(w, h, fx = 720.0, fy = 720.0, cx = w / 2.0, cy = h / 2.0)
        val sunPx = cam.project(sunCam) ?: run {
            println("太阳不在视场内，跳过")
            return
        }
        println("太阳像素：%.1f, %.1f".format(sunPx[0], sunPx[1]))

        // 渲染：暗背景 + 亮日面
        val lum = FloatArray(w * h) { 0.06f }
        val rPx = maxOf(tan(ephem.angularRadiusRad) * cam.fx, 3.0)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val dx = (x - sunPx[0]) / rPx
                val dy = (y - sunPx[1]) / rPx
                if (dx * dx + dy * dy <= 1.0) lum[y * w + x] = 1.0f
            }
        }

        val r = SunFix.solve(
            lum = lum,
            width = w,
            height = h,
            camera = cam,
            upCam = upCam,
            latDeg = lat,
            lonDeg = lon,
            approxUtcMs = t0,
            deviceMs = t0,
            debug = { println("  dbg: $it") },
        )
        assertNotNull("合成日面应该能解算", r)
        println(
            "解算：north=%.2f utc=%s dT=%+.1fs altResid=%.3f r=%.1fpx".format(
                r!!.northAzDeg,
                java.time.Instant.ofEpochMilli(r.utcMillis).toString().take(19),
                r.offsetMs / 1000.0, r.altResidDeg, r.diskRadiusPx,
            ),
        )

        // 真值：设备 +Y（机头）在 ENU 中的方位
        val camFromDev = DeviceFrame.cameraFromDevice(90)
        val yDevCam = doubleArrayOf(camFromDev[0][1], camFromDev[1][1], camFromDev[2][1])
        val yDevEnu = mv(camToEnu, yDevCam)
        var azTruth = Math.toDegrees(atan2(yDevEnu[0], yDevEnu[1]))
        if (azTruth < 0) azTruth += 360.0
        val dAz = ((r.northAzDeg - azTruth + 540) % 360) - 180
        println("机头方位 真值 %.2f / 解出 %.2f / Δ=%.2f".format(azTruth, r.northAzDeg, dAz))
        assertTrue("方位差应 <1°（Δ=%.2f）".format(dAz), abs(dAz) < 1.0)

        val dT = abs(r.utcMillis - t0) / 1000.0
        println("时间偏差 %.1f s".format(dT))
        assertTrue("时间偏差应 <120 s（实际 %.1f s）".format(dT), dT < 120.0)
    }
}
