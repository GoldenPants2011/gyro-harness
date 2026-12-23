// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.harness.HoldSession
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 红针（磁北）数据源优先级（2026-12-24）：
 * 室内实测系统 TYPE_ROTATION_VECTOR 的航向可偏 ~180°，而同一时刻原始加速度计+磁力计
 * 直接求出的磁北接近实体罗盘；因此原始 accel+mag 优先，仅其退化/无磁力计时回退系统融合方位。
 */
class HoldNeedleRawPriorityTest {

    private fun flatAccel() = doubleArrayOf(0.0, 0.0, 9.80665)
    /** 磁场水平分量指向设备 +X：磁北在屏幕右侧，纯磁力计解的红针屏幕角 ≈ +90°。 */
    private fun magNorthRight() = doubleArrayOf(24.0, 0.0, -40.0)

    @Test
    fun `红针优先原始加速度计加磁力计而不是冲突的系统融合值`() {
        val s = HoldSession(HoldSession.Params(stillGateMs = 200))
        var t = 1_000_000_000L
        repeat(20) {
            s.onAccel(t, flatAccel()[0], flatAccel()[1], flatAccel()[2])
            s.onMag(t, 24.0, 0.0, -40.0)
            // 系统融合方位给 0°（与磁力计解 90° 相差 90°）；红针应仍取磁力计解。
            s.onSystemAzimuth(t, 0.0)
            t += 20_000_000L
        }
        val snap = s.snapshot()
        println("raw-priority magNorth=%.2f".format(snap.magNorthScreenDeg))
        assertTrue("原始磁力计解应主导红针（应约 +90°，得到 %.2f）".format(snap.magNorthScreenDeg),
            abs(snap.magNorthScreenDeg - 90.0) < 3.0)
    }

    @Test
    fun `没有磁力计时红针回退系统融合方位`() {
        val s = HoldSession(HoldSession.Params(stillGateMs = 200))
        var t = 1_000_000_000L
        repeat(20) {
            s.onAccel(t, flatAccel()[0], flatAccel()[1], flatAccel()[2])
            s.onSystemAzimuth(t, 90.0) // 机头朝东 → 北在屏幕左侧 −90°
            t += 20_000_000L
        }
        val snap = s.snapshot()
        println("sys-fallback magNorth=%.2f".format(snap.magNorthScreenDeg))
        assertTrue("无磁力计应回退系统融合（应约 −90°，得到 %.2f）".format(snap.magNorthScreenDeg),
            abs(snap.magNorthScreenDeg + 90.0) < 3.0)
    }
}
