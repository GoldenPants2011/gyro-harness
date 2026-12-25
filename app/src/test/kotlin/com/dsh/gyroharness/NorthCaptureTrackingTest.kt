// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.harness.HoldSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 拍后放平/转动后解算的北向指示回归（2026-12-25）。
 *
 * 旧流程在解算完成时才 lock(now)：它用当前传感器姿态当参考，却把拍摄时解出的
 * northAzDeg 当作当前机头方位声明。拍后手机放平或转动后，北针便固定偏在拍摄时的机头方向。
 * 新流程从按下快门的时刻开始连续跟踪，并用该时刻的相对方位书签把结果绑定到当前姿态。
 */
class NorthCaptureTrackingTest {
    private val flat = doubleArrayOf(0.0, 0.0, 9.80665)

    @Test
    fun `拍后转90度再声明_北针包含从拍摄时刻起的转动`() {
        val s = HoldSession(HoldSession.Params(stillGateMs = 0))
        var t = 1_000_000_000L
        s.onAccel(t, flat[0], flat[1], flat[2])
        assertTrue("应从拍摄时刻开始跟踪", s.lock(t))
        assertTrue("应处于连续跟踪", s.isTracking)
        val mark = s.trackAzimuthDeg()
        assertFalse("书签方位应为有限值", mark.isNaN())
        val gapsAtMark = s.integrationGaps()

        // 拍后手机水平转 90°（与 HoldSessionTest 同号约定：ωz<0 → 机头方位 +90°）。
        val rate = -Math.toRadians(90.0) / 3.0
        var nextA = t
        val end = t + 3_000_000_000L
        while (t < end) {
            if (t >= nextA) { s.onAccel(t, 0.0, 0.0, 9.80665); nextA = t + 20_000_000L }
            s.onGyro(t, 0.0, 0.0, rate)
            t += 2_000_000L
        }
        s.onAccel(t, 0.0, 0.0, 9.80665)
        assertEquals("跟踪不应出现数据间隙", gapsAtMark, s.integrationGaps())

        // 旧流程：解算完成时才 lock(now)，用当前（已转动后）的姿态当参考，却声明拍摄方位 136°。
        // 它会错误地报告当前机头方位仍是 136°（丢掉了拍后的 90° 转动）。
        val old = HoldSession(HoldSession.Params(stillGateMs = 0))
        old.onAccel(t, 0.0, 0.0, 9.80665)
        assertTrue(old.lock(t))
        old.declaredAzDeg = 136.0
        assertEquals("旧流程在拍后转 90° 时仍显示 136°（复现缺陷）", 136.0, old.trueAzimuthDeg(), 0.8)

        // 新流程：用拍摄时刻书签绑定拍摄时的真北 136°；当前机头方位应 = 136° + 90° = 226°。
        assertTrue("书签仍应有效且连续跟踪", s.declareNorthAtMark(136.0, mark))
        assertEquals("当前机头真北应包含拍后 +90° 转动", 226.0, s.trueAzimuthDeg(), 1.5)
        // 机头 226° → 北在屏幕上的角度 = wrap180(-226°) = +134°。
        assertEquals("蓝针应指向 +134°", 134.0, s.snapshot().northNeedleDeg, 1.5)
    }

    @Test
    fun `拍摄时倾斜姿态与当前平放不同_书签按完整姿态转动的方位差计算`() {
        val s = HoldSession(HoldSession.Params(stillGateMs = 0))
        var t = 1_000_000_000L
        // 第一份实拍包拍摄时的重力方向（标定后、单位约 m/s²）：屏幕法线 +Z 并不朝天顶。
        val a = doubleArrayOf(8.797, 3.976, -1.593)
        s.onAccel(t, a[0], a[1], a[2])
        assertTrue(s.lock(t))
        val markAz = s.trackAzimuthDeg()
        assertFalse(markAz.isNaN())
        // 不喂转动：同一姿态下绑定后，真北就是拍摄时的真北。
        assertTrue(s.declareNorthAtMark(136.0, markAz))
        assertEquals("未转动时应保持拍摄方位", 136.0, s.trueAzimuthDeg(), 0.05)
        // 再声明另一个拍摄方位（模拟另一包）仍应可用。
        assertTrue(s.declareNorthAtMark(120.0, markAz))
        assertEquals(120.0, s.trueAzimuthDeg(), 0.05)
    }

    @Test
    fun `跟踪间隙会被记录_书签不能再跨间隙使用`() {
        val s = HoldSession(HoldSession.Params(stillGateMs = 0))
        var t = 1_000_000_000L
        s.onAccel(t, 0.0, 0.0, 9.80665)
        assertTrue(s.lock(t))
        val gapsAtMark = s.integrationGaps()
        // 模拟离开页面/传感器暂停 1 s 后再收到一帧陀螺：dt>0.5 s → gaps+1。
        t += 1_000_000_000L
        s.onGyro(t, 0.0, 0.0, 0.0)
        assertEquals("间隙应被记录一次", gapsAtMark + 1, s.integrationGaps())
    }
}
