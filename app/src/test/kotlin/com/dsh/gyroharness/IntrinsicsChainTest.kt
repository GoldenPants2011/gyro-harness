// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.android.CameraProbe
import com.dsh.gyroharness.field.CameraCaps
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 复核 cam0 内参调用链（2026-12-24 真机 manifest 对照）：
 * HAL LENS_INTRINSIC_CALIBRATION 以 active array 4096×3072 为基准；采集包 intrinsics 也以该尺寸保存；
 * 实际 RAW 帧 2048×1536（2×2 合并），toCameraIntrinsics 必须把 fx/fy/cx/cy 都按 0.5 缩放；
 * 畸变 k1/k2/k3/p1/p2 是归一化坐标系数，不随分辨率缩放；cam0 的 HAL LENS_DISTORTION 为全 0。
 */
class IntrinsicsChainTest {

    private fun cam0Caps(distortion: List<Double> = listOf(0.0, 0.0, 0.0, 0.0, 0.0)) = CameraCaps(
        usedCameraId = "0",
        cameraIds = listOf("0", "3"),
        physicalCameraIds = emptyList(),
        lensFacing = "back",
        hardwareLevel = "LEVEL_3",
        activeArrayW = 4096,
        activeArrayH = 3072,
        pixelArrayW = 4096,
        pixelArrayH = 3072,
        sensorPhysicalWmm = 8.257535934,
        sensorPhysicalHmm = 6.193151951,
        focalLengthsMm = listOf(5.849999905),
        rawSupported = true,
        yuvSupported = true,
        timestampSource = "REALTIME",
        exposureRangeNs = listOf(34_664L, 1_000_000_000L),
        isoRange = listOf(50, 101_984),
        intrinsicCalibration = listOf(2937.814453, 2941.708252, 2036.362305, 1564.547607),
        distortion = distortion,
        oisUsed = false,
    )

    @Test
    fun `cam0 硬件 calibration 在 4096x3072 与 RAW 2048x1536 之间的缩放`() {
        val full = CameraProbe.resolveIntrinsics(cam0Caps(), 4096, 3072, calibration = null)
        assertEquals("source", "calibration", full.source)
        assertEquals(2937.814453, full.fx, 1e-6)
        assertEquals(2941.708252, full.fy, 1e-6)
        assertEquals(2036.362305, full.cx, 1e-6)
        assertEquals(1564.547607, full.cy, 1e-6)
        assertEquals(0.0, full.k1, 0.0)
        assertEquals(0.0, full.k2, 0.0)
        assertEquals(0.0, full.k3, 0.0)
        assertEquals(0.0, full.p1, 0.0)
        assertEquals(0.0, full.p2, 0.0)

        val raw = full.toCameraIntrinsics(2048, 1536)
        assertEquals(2048, raw.width)
        assertEquals(1536, raw.height)
        assertEquals(2937.814453 / 2.0, raw.fx, 1e-6)
        assertEquals(2941.708252 / 2.0, raw.fy, 1e-6)
        assertEquals(2036.362305 / 2.0, raw.cx, 1e-6)
        assertEquals(1564.547607 / 2.0, raw.cy, 1e-6)
        // 普通针孔 cam0：反投影→投影可回到原像素（容许浮点误差）
        val u = raw.unproject(1500.0, 700.0)
        val px = raw.project(u)!!
        assertTrue(abs(px[0] - 1500.0) < 1e-6 && abs(px[1] - 700.0) < 1e-6)
    }

    @Test
    fun `畸变系数不随帧尺寸缩放而点位按分辨率缩放`() {
        val d = listOf(-0.02, 0.01, -0.005, 0.001, -0.001)
        val full = CameraProbe.resolveIntrinsics(cam0Caps(d), 4096, 3072, calibration = null)
        val half = full.toCameraIntrinsics(2048, 1536)
        assertEquals(-0.02, half.k1, 0.0)
        assertEquals(0.01, half.k2, 0.0)
        assertEquals(-0.005, half.k3, 0.0)
        assertEquals(0.001, half.p1, 0.0)
        assertEquals(-0.001, half.p2, 0.0)
        // 有畸变时同一归一化方向在两种分辨率下应落到按比例缩放的像素位置
        val u = doubleArrayOf(0.22, -0.17, 0.96)
        val pFull = full.toCameraIntrinsics(4096, 3072).project(u)!!
        val pHalf = half.project(u)!!
        assertEquals(pFull[0] / 2.0, pHalf[0], 1e-9)
        assertEquals(pFull[1] / 2.0, pHalf[1], 1e-9)
    }
}
