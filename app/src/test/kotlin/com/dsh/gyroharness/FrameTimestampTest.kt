// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.core.ClockMonitor
import com.dsh.gyroharness.core.ClockStatus
import com.dsh.gyroharness.core.MemoryStore
import com.dsh.gyroharness.core.TimeSource
import com.dsh.gyroharness.field.FrameMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 曝光中点/NTP 修正时间戳与旧包回退；对时/寻北/星垂拟合统一使用 meta.utcMs。 */
class FrameTimestampTest {
    private fun meta(wallMs: Long, startMs: Long, midMs: Long) = FrameMeta(
        index = 0, sensorTimestampNs = 123L, elapsedRealtimeNs = 456L,
        wallClockUtcMs = wallMs, exposureNs = 500_000_000L, iso = 1600,
        focalLengthMm = 6.0, focusDistanceDiopters = -1.0, zoomRatio = 1.0,
        width = 2048, height = 1536, bitDepth = 16, source = "raw16",
        oisEnabled = false, awbMode = -1, frameDurationNs = 0L,
        utcExposureStartMs = startMs, utcExposureMidMs = midMs,
        utcOffsetMs = wallMs - startMs, utcUncertaintyMs = 5.0, timeSource = "ntp",
    )

    @Test
    fun `新包使用曝光中点修正UTC_旧包回退墙钟`() {
        val old = meta(1_700_000_000_000L, 0L, 0L)
        assertEquals("旧包 utcMs 回退 wallClockUtcMs", 1_700_000_000_000L, old.utcMs)
        val new = meta(1_700_000_001_000L, 1_700_000_000_100L, 1_700_000_000_350L)
        assertEquals("新包 utcMs 用曝光中点修正 UTC", 1_700_000_000_350L, new.utcMs)
        val rt = FrameMeta.from(new.toMap())
        assertEquals(new.utcExposureStartMs, rt.utcExposureStartMs)
        assertEquals(new.utcExposureMidMs, rt.utcExposureMidMs)
        assertEquals(new.utcOffsetMs, rt.utcOffsetMs)
        assertEquals(new.utcUncertaintyMs, rt.utcUncertaintyMs, 1e-9)
        assertEquals(new.timeSource, rt.timeSource)
        assertEquals(new.utcMs, rt.utcMs)
    }

    @Test
    fun `ClockStatus外推utcOffset`() {
        val t = object : TimeSource {
            var wall = 1_700_000_000_000L
            var elapsed = 10_000_000L
            override fun wallClockMs(): Long = wall
            override fun elapsedRealtimeMs(): Long = elapsed
            override fun autoTimeEnabled(): Boolean = true
            override fun networkAvailable(): Boolean = true
        }
        val store = MemoryStore()
        val mon = ClockMonitor(t, store)
        val before: ClockStatus = mon.status()
        assertEquals(0L, before.utcOffsetMs)
        assertEquals(250.0, before.utcOffsetUncertaintyMs, 1e-6)
        mon.recordSync(5_000L) // true UTC − wall = +5 s
        t.wall += 1_000L
        t.elapsed += 2_000L // 单调钟走得更快，墙钟相对落后 1 s
        val after = mon.status()
        assertEquals("offset 应按单调时延外推：5000 + 2000 − 1000", 6_000L, after.utcOffsetMs)
        assertTrue(after.utcOffsetUncertaintyMs > 0.0)
        assertEquals("lastSyncUtcMs 是同步时刻记录的 UTC，不随时间外推", 1_700_000_000_000L + 5_000L, after.lastSyncUtcMs)
    }
}
