// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.astro.apply
import com.dsh.gyroharness.astro.transpose
import java.time.Instant
import kotlin.math.atan2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ICRS→TOD 必须是正向岁差；旧矩阵是它的转置（反岁差），造成 ~0.7° 指向相关误差。 */
class PrecessionDirectionTest {
    @Test
    fun `春分点0度赤道星_2026年岁差RA和Dec应增加`() {
        val ctx = SkyContext.at(Instant.parse("2026-12-22T00:00:00Z").toEpochMilli())
        val p = ctx.icrsToTod
        val out = apply(p, doubleArrayOf(1.0, 0.0, 0.0))
        val raDeg = Math.toDegrees(atan2(out[1], out[0]))
        val decDeg = Math.toDegrees(kotlin.math.asin(out[2]))
        println("PRECESSION ra=%.4f° dec=%.4f° (J2000 ra=0 dec=0)".format(raDeg, decDeg))
        // 26.97 年地球岁差：该星 RA 约 +0.3456°、Dec 约 +0.1501°（章动只加角秒级扰动）。
        assertEquals("RA 应正向增加约 0.346°", 0.3456, raDeg, 0.01)
        assertEquals("Dec 应正向增加约 0.150°", 0.1501, decDeg, 0.01)
        // 旧实现（转置）会给出负的 RA/Dec 变化
        val old = apply(transpose(p), doubleArrayOf(1.0, 0.0, 0.0))
        val oldRa = Math.toDegrees(atan2(old[1], old[0]))
        assertTrue("旧转置矩阵的 RA 为负（回归锚点）", oldRa < -0.3)
        // 正交且 det=+1
        val id = com.dsh.gyroharness.astro.mul(transpose(p), p)
        for (r in 0..2) for (c in 0..2) assertEquals(if (r == c) 1.0 else 0.0, id[r][c], 1e-9)
    }
}
