// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.harness.HoldSession
import kotlin.math.PI
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 守北会话：锁定门槛、方位保持、重锚。 */
class HoldSessionTest {

    private class Rig(val s: HoldSession) {
        var t = 1_000_000_000L
        var accel = doubleArrayOf(0.0, 0.0, 9.80665)

        fun feed(ms: Long, wz: Double) {
            val end = t + ms * 1_000_000
            var nextA = t
            while (t < end) {
                if (t >= nextA) {
                    s.onAccel(t, accel[0], accel[1], accel[2])
                    nextA = t + 20_000_000
                }
                s.onGyro(t, 0.0, 0.0, wz)
                t += 2_000_000
            }
        }
    }

    @Test
    fun `静止不足时拒绝锁定`() {
        val s = HoldSession()
        val rig = Rig(s)
        rig.feed(100, 0.0) // 只有 0.1 s
        assertFalse("静止不足应拒绝", s.lock(rig.t))
        val snap = s.snapshot()
        assertEquals(HoldSession.Phase.IDLE, snap.phase)
        assertNotNull(snap.error)
    }

    @Test
    fun `静止够久就能锁定`() {
        val s = HoldSession()
        val rig = Rig(s)
        rig.feed(1_000, 0.0)
        assertTrue("静止 1 s 应允许锁定", s.lock(rig.t))
        assertEquals(HoldSession.Phase.HOLDING, s.snapshot().phase)
    }

    /**
     * 锁定后顺时针转 90°（ωz<0）：偏差应为 +90°，北针应指向 −90°（屏幕左侧）。
     * 这正是"守北"要保证的方向关系，符号错了界面就会反向。
     */
    @Test
    fun `转90度后偏差与北针方向正确`() {
        val s = HoldSession()
        val rig = Rig(s)
        rig.feed(1_000, 0.0)
        assertTrue(s.lock(rig.t))
        val rate = Math.toRadians(90.0) / 3.0 // 3 s 转 90°，顺时针 → ωz < 0
        rig.feed(3_000, -rate)
        rig.feed(500, 0.0)
        val snap = s.snapshot()
        assertEquals("偏差应为 +90°", 90.0, snap.deviationDeg, 1.5)
        assertEquals("北针应指屏幕左侧（−90°）", -90.0, snap.bearingScreenDeg, 1.5)
        assertEquals("累计转过应约 90°", 90.0, snap.turnedDeg, 3.0)
    }

    @Test
    fun `重锚后偏差归零`() {
        val s = HoldSession()
        val rig = Rig(s)
        rig.feed(1_000, 0.0)
        assertTrue(s.lock(rig.t))
        rig.feed(3_000, -Math.toRadians(90.0) / 3.0)
        assertTrue("偏差应先变大", abs(s.snapshot().deviationDeg) > 45.0)
        s.reanchor(rig.t)
        rig.feed(200, 0.0)
        assertEquals("重锚后偏差应归零", 0.0, s.snapshot().deviationDeg, 0.5)
        assertEquals("重锚次数应为 1", 1, s.snapshot().anchors)
    }

    @Test
    fun `结束守北产出结果`() {
        val s = HoldSession()
        val rig = Rig(s)
        rig.feed(1_000, 0.0)
        assertTrue(s.lock(rig.t))
        rig.feed(5_000, 0.0)
        s.finish(rig.t)
        val snap = s.snapshot()
        assertEquals(HoldSession.Phase.DONE, snap.phase)
        val r = snap.result
        assertNotNull("应有结果", r)
        r!!
        assertTrue("时长应 ≥5 s", r.elapsedMs >= 5_000)
        assertTrue("静置偏差应很小", abs(r.deviationDeg) < 1.0)
        assertTrue("估计漂移应为正", r.driftEstDeg > 0.0)
    }
}
