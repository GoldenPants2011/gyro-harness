// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.Planets
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.V
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 核实「站点与对准 → 对准辅助」的行星指示（2026-12-20 21:19 UTC ≈ 本地 12-21 05:19，站点 30.8/120.7）。
 * 设备截图（aim1221_now.png）：火星 +69°/207°、木星 +64°/233°、金星 +24°/123°、月落/土星不可见；
 * ★ 火星 + 木星 角距 11.1° ← 可同框。这里用星历独立复算上述数值并检查同框判据（视场对角线 82.1°）。
 */
class AimVerifyTest {
    private val now = java.time.Instant.parse("2026-12-20T21:19:00Z").toEpochMilli()
    private val site = Moon.Site(Math.toRadians(30.8), Math.toRadians(120.7))

    private data class B(val name: String, val alt: Double, val az: Double, val ra: Double, val dec: Double)

    private fun bodies(): List<B> {
        val gast = SkyContext.at(now).gast
        val list = ArrayList<B>()
        fun add(n: String, e: Moon.Ephemeris) {
            list.add(B(n, Math.toDegrees(Moon.altitudeRad(site, e, now, gast)), Math.toDegrees(Moon.azimuthRad(site, e, gast)), e.raRad, e.decRad))
        }
        add("月亮", Moon.ephemerisAt(now))
        for (b in listOf(Planets.Body.VENUS, Planets.Body.JUPITER, Planets.Body.MARS, Planets.Body.SATURN)) add(b.chinese, Planets.geocentric(b, now))
        add("太阳", Moon.sunEphemerisAt(now))
        return list
    }

    private fun sepTopo(a: B, b: B): Double {
        fun vec(x: B): DoubleArray {
            val ar = Math.toRadians(x.alt); val zr = Math.toRadians(x.az)
            return doubleArrayOf(Math.cos(ar) * Math.sin(zr), Math.cos(ar) * Math.cos(zr), Math.sin(ar))
        }
        return Math.toDegrees(V.angle(vec(a), vec(b)))
    }

    @Test
    fun `行星高度方位与截图一致_木星火星11_1度可同框`() {
        val m = bodies().associateBy { it.name }
        val mars = m.getValue("火星"); val jup = m.getValue("木星"); val ven = m.getValue("金星")
        assertEquals(68.7, mars.alt, 0.6); assertEquals(207.0, mars.az, 0.6)
        assertEquals(64.1, jup.alt, 0.6); assertEquals(232.6, jup.az, 0.6)
        assertEquals(24.1, ven.alt, 0.6); assertEquals(123.2, ven.az, 0.6)
        val sep = sepTopo(mars, jup)
        println("火星-木星 topocentric sep=%.2f°；火星 %.1f°/%.1f°，木星 %.1f°/%.1f°，金星 %.1f°/%.1f°".format(sep, mars.alt, mars.az, jup.alt, jup.az, ven.alt, ven.az))
        assertEquals(11.11, sep, 0.3)
        // 月落、土星/太阳在地平线下 → 不应出现在“可同框”候选
        assertTrue("月亮应在地平线下", m.getValue("月亮").alt < 0.0)
        assertTrue("土星应在地平线下", m.getValue("土星").alt < 0.0)
        assertTrue("太阳应在地平线下", m.getValue("太阳").alt < 0.0)
    }

    @Test
    fun `视场对角线判据_替代固定3到38度`() {
        val m = bodies().associateBy { it.name }
        val fx = 2937.814453; val fy = 2941.708252; val w = 4096.0; val h = 3072.0
        val fov = 2 * Math.toDegrees(kotlin.math.atan(Math.hypot(w / 2, h / 2) / kotlin.math.sqrt(fx * fy)))
        println("FOV diag=%.2f°".format(fov))
        assertEquals(82.1, fov, 0.6)
        val above = m.values.filter { it.alt > 0.0 }.map { it.name }.toSet()
        assertEquals(setOf("金星", "木星", "火星"), above)
        // 木星-火星 11.1°：可同框 ✓
        assertTrue(sepTopo(m.getValue("火星"), m.getValue("木星")) <= fov * 0.75)
        // 旧固定 3–38° 会漏掉的两对：金星-火星 65.4°、金星-木星 76.4°（都在画幅对角线内，需贴对角线构图）
        val vm = sepTopo(m.getValue("金星"), m.getValue("火星"))
        val vj = sepTopo(m.getValue("金星"), m.getValue("木星"))
        println("金星-火星 %.2f°，金星-木星 %.2f°".format(vm, vj))
        assertTrue("金星-火星应在对角视场内", vm in 64.0..67.0 && vm <= fov)
        assertTrue("金星-木星应在对角视场内", vj in 75.0..78.0 && vj <= fov)
        // 三档标签：只有木星-火星是正常“可同框”；金星两对都超过 0.75×对角视场（61.6°）→ 仅对角线边缘可同框
        assertTrue("金星两对应为边缘档", vm > fov * 0.75 && vj > fov * 0.75)
        // 地平线以下的天体（月/土/日）即便角距小（月-土 36.8°）也不能算可同框
        assertFalse(above.contains("月亮") || above.contains("土星") || above.contains("太阳"))
    }
}
