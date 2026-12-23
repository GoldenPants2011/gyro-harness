// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.GnssRow
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * GNSS 真值选取规则（2026-11-15 修复）：
 * 系统"最后已知位置"可能来自几小时前甚至另一个城市，绝不能当成本次采集的真值。
 */
class GnssTruthTest {

    private fun row(provider: String, accuracy: Double, lat: Double = 31.23) =
        GnssRow(utcMillis = 1_763_000_000_000L, lat = lat, lon = 121.47, altM = 5.0, accuracyM = accuracy, provider = provider)

    @Test
    fun `最后已知位置不得作为真值`() {
        val seed = row("gps:last-known", 5.0)
        assertNull("只有 last-known 时必须返回 null", FieldAnalyzer.pickTruth(null, listOf(seed)))
        assertNull("manifest 里塞了 last-known 也必须拒绝", FieldAnalyzer.pickTruth(seed, emptyList()))
    }

    @Test
    fun `本次会话的实时定位优先于最后已知位置`() {
        val seed = row("gps:last-known", 5.0)
        val live = row("gps", 20.0)
        val picked = FieldAnalyzer.pickTruth(seed, listOf(seed, live))
        assertEquals("gps", picked?.provider)
    }

    @Test
    fun `GPS 优先于网络定位`() {
        val net = row("network", 30.0)
        val gps = row("gps", 50.0)
        assertEquals("gps", FieldAnalyzer.pickTruth(null, listOf(net, gps))?.provider)
    }

    @Test
    fun `同来源时选精度更好的`() {
        val coarse = row("gps", 30.0, lat = 30.0)
        val fine = row("gps", 6.0, lat = 31.5)
        val picked = FieldAnalyzer.pickTruth(null, listOf(coarse, fine))
        assertEquals(6.0, picked!!.accuracyM, 1e-9)
        assertEquals(31.5, picked.lat, 1e-9)
    }

    @Test
    fun `没有任何定位时返回 null`() {
        assertNull(FieldAnalyzer.pickTruth(null, emptyList()))
    }

    // ---------------- 2026-12-16 收紧：网络定位 / last-known 都不是 GNSS 真值 ----------------

    @Test
    fun `只有网络定位时不得当真值`() {
        val net = row("network", 25.0)
        assertNull("只有 network 行时必须返回 null", FieldAnalyzer.pickTruth(null, listOf(net)))
        assertNull("manifest 里是 network 也必须拒绝", FieldAnalyzer.pickTruth(net, emptyList()))
        assertNull("manifest/rows 全是 network → null", FieldAnalyzer.pickTruth(net, listOf(row("network", 12.0), row("fused", 10.0))))
    }

    @Test
    fun `manifest 为网络定位时回退到本次的 GPS 实时定位`() {
        val net = row("network", 25.0, lat = 30.0)
        val gps = row("gps", 8.0, lat = 31.5)
        val picked = FieldAnalyzer.pickTruth(net, listOf(net, gps))
        assertEquals("gps", picked?.provider)
        assertEquals(31.5, picked!!.lat, 1e-9)
    }

    @Test
    fun `各种非卫星 provider 都不可信`() {
        for (p in listOf("network", "fused", "passive", "unknown", "gps:last-known", "network:last-known", "")) {
            assertNull("provider=$p 不应被选为真值", FieldAnalyzer.pickTruth(null, listOf(row(p, 5.0))))
            assertNull("manifest provider=$p 不应被选为真值", FieldAnalyzer.pickTruth(row(p, 5.0), emptyList()))
        }
        for (p in listOf("gps", "synthetic")) {
            assertEquals("provider=$p 应可信", p, FieldAnalyzer.pickTruth(row(p, 5.0), emptyList())?.provider)
        }
    }

    @Test
    fun `GnssRow trusted 属性`() {
        assertEquals(true, row("gps", 5.0).trusted)
        assertEquals(true, row("synthetic", 5.0).trusted)
        assertEquals(false, row("network", 5.0).trusted)
        assertEquals(false, row("gps:last-known", 5.0).trusted)
        assertEquals(false, row("network:last-known", 5.0).trusted)
        assertEquals(false, row("fused", 5.0).trusted)
    }

    /**
     * 真机历史包 `ext-cam0-session-20261207-004738`：
     * 采集时只有 network 实时定位，旧代码把 network 写成了 manifest.gnss_truth。
     * 修复后读包必须拒绝它（真值 = null），不能拿网络定位当 GNSS 真值。
     */
    @Test
    fun `历史网络真值包必须被拒绝`() {
        val zip = File("../field-inbox-device/ext-004738.zip")
        assumeTrue("需要历史网络真值包样本", zip.isFile)
        BundleReader.open(zip).use { reader ->
            val rows = reader.readGnss()
            assertTrue("样本包应有实时定位行", rows.isNotEmpty())
            assertTrue("样本包应只有 network 实时定位", rows.all { it.provider == "network" && !it.trusted })
            assertEquals("network", reader.manifest.gnssTruth?.provider)
            assertNull(
                "manifest 里的 network 真值必须被拒绝",
                FieldAnalyzer.pickTruth(reader.manifest.gnssTruth, rows),
            )
        }
    }
}
