// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.SessionManifest
import com.dsh.gyroharness.field.SiteBook
import com.dsh.gyroharness.field.SiteEntry
import com.dsh.gyroharness.field.SolveSnapshot
import com.dsh.gyroharness.field.StarVertical
import com.dsh.gyroharness.field.resolveSolveInputs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 跨终端解算快照（solve_snapshot）与常用站点（SiteBook）的回归测试。
 */
class SolveSnapshotTest {

    private fun cfg(): ExtrinsicConfig = ExtrinsicConfig(
        rx = -0.00174, ry = 0.02681, rz = -0.09471,
        note = "测试外参", source = "two-body-refit-20261121",
        m = doubleArrayOf(
            0.9960206420637016, 0.09406802450023957, 0.026658446736853858,
            -0.09512199617683142, 0.9959788511588159, 1.7395982749753014E-4,
            -0.026899561824433225, -0.0033098052794361503, 1.0007228372309471,
        ),
    )

    private fun sv(fp: String): StarVertical = StarVertical(
        dtRad = doubleArrayOf(Math.toRadians(2.974), Math.toRadians(-0.034), Math.toRadians(-4.835)),
        note = "星垂", source = "star-vertical-fit-20261124", extrinsicFingerprint = fp,
    )

    private fun sample(): SolveSnapshot {
        val e = cfg()
        return SolveSnapshot(
            capturedAtUtcMs = 1_797_379_000_000L,
            extrinsic = e,
            starVertical = sv(e.fingerprint()),
            accelBiasMg = doubleArrayOf(25.33192704, -19.57836125, 1.160718449),
            accelMap = null,
            siteLatDeg = 30.8, siteLonDeg = 120.7,
            ntpOffsetMs = 500L,
            catalogLabel = "HYG v41 · J2000",
            note = "test",
        )
    }

    @Test
    fun `快照序列化往返保留外参与星垂`() {
        val s = sample()
        val back = SolveSnapshot.fromMap(s.toMap())
        assertNotNull("应能解析回来", back)
        back!!
        assertEquals(s.capturedAtUtcMs, back.capturedAtUtcMs)
        assertEquals(25.33192704, back.accelBiasMg!![0], 1e-12)
        assertEquals(30.8, back.siteLatDeg!!, 1e-12)
        assertEquals(120.7, back.siteLonDeg!!, 1e-12)
        assertEquals(500L, back.ntpOffsetMs)
        assertEquals("HYG v41 · J2000", back.catalogLabel)
        assertNotNull("外参应存在", back.extrinsic)
        assertEquals(s.extrinsic!!.angleDeg, back.extrinsic!!.angleDeg, 1e-9)
        assertEquals(s.extrinsic.fingerprint(), back.extrinsic!!.fingerprint())
        assertEquals("two-body-refit-20261121", back.extrinsic!!.source)
        assertNotNull("星垂应存在", back.starVertical)
        assertEquals(5.68, back.starVertical!!.magnitudeDeg, 0.05)
        assertEquals(s.starVertical!!.extrinsicFingerprint, back.starVertical!!.extrinsicFingerprint)
        // 快照零偏换算 m/s² 后 == 25.33 mg ≈ 0.2484 m/s²
        assertEquals(0.2484, back.accelBiasMps2()!![0], 0.001)
    }

    @Test
    fun `空 map 返回 null`() {
        assertNull(SolveSnapshot.fromMap(emptyMap()))
    }

    @Test
    fun `旧包没有 solve_snapshot 时解析为 null 且新包写入后可读`() {
        val base = SessionManifest(
            sessionId = "s1", createdAtUtcMs = 1L, appVersion = "1.55.0",
            device = mapOf("model" to "test"), camera = null, intrinsics = null,
            capture = emptyMap(), clock = emptyMap(), note = "STARFIX",
            frames = emptyList(), gnssTruth = null,
        )
        val old = SessionManifest.fromJson(base.toJson())
        assertNull("旧字段缺省 → null（回退本机参数）", old.solveSnapshot)

        val withSnap = SessionManifest.fromJson(
            SessionManifest(
                sessionId = "s2", createdAtUtcMs = 2L, appVersion = "1.56.0",
                device = mapOf("model" to "test"), camera = null, intrinsics = null,
                capture = emptyMap(), clock = emptyMap(), note = "STARFIX",
                frames = emptyList(), gnssTruth = null, solveSnapshot = sample(),
            ).toJson(),
        )
        assertNotNull("新包应带 solve_snapshot", withSnap.solveSnapshot)
        assertEquals("two-body-refit-20261121", withSnap.solveSnapshot!!.extrinsic?.source)
        assertEquals(0.500, withSnap.solveSnapshot!!.ntpOffsetMs!! / 1000.0, 1e-9)
    }

    // ---------------- 常用站点 ----------------

    @Test
    fun `逐行文本导入：逗号、空白与注释`() {
        val text = """
            # 常用站点
            示例站点A,30.00,120.00
            示例站点B  31.00 121.00
            台址	32.187000	119.425000
            # 结束
            坏的,999.0,120.0
            not a site
        """.trimIndent()
        val sites = SiteBook.parseImport(text)
        assertEquals("应解析出 3 个有效站点", 3, sites.size)
        assertEquals("示例站点A", sites[0].name)
        assertEquals(30.00, sites[0].latDeg, 1e-9)
        assertEquals("示例站点B", sites[1].name)
        assertEquals(31.00, sites[1].latDeg, 1e-9)
        assertEquals("台址", sites[2].name)
        assertEquals(119.425, sites[2].lonDeg, 1e-9)
    }

    @Test
    fun `JSON 导入支持数组与 sites 包装`() {
        val arr = SiteBook.parseImport(
            """[{"name":"A","lat_deg":30.1,"lon_deg":120.2},{"name":"B","lat":31.0,"lon":121.0}]""",
        )
        assertEquals(2, arr.size)
        assertEquals("A", arr[0].name)
        assertEquals(31.0, arr[1].latDeg, 1e-9)

        val wrapped = SiteBook.parseImport(
            """{"sites":[{"name":"C","lat_deg":29.0,"lon_deg":118.0}]}""",
        )
        assertEquals(1, wrapped.size)
        assertEquals("C", wrapped[0].name)
    }

    @Test
    fun `导入文本带 UTF8 BOM 时名称不带 BOM`() {
        val sites = SiteBook.parseImport("\uFEFF示例站点A,30.00,120.00\n示例站点B,31.00,121.00")
        assertEquals(2, sites.size)
        assertEquals("示例站点A", sites[0].name)
        assertEquals("示例站点B", sites[1].name)
    }

    @Test
    fun `合并去重且不丢现有站点`() {
        val existing = listOf(SiteEntry("示例站点A", 30.00, 120.00), SiteEntry("示例站点B", 31.00, 121.00))
        val incoming = listOf(
            SiteEntry("示例站点A", 30.00, 120.00),   // 重复
            SiteEntry("台址", 32.187, 119.425),          // 新
            SiteEntry("示例站点A", 30.5, 120.1),        // 同名不同坐标 → 视为不同站点
        )
        val (merged, added) = SiteBook.merge(existing, incoming)
        assertEquals("应新增 2 个", 2, added)
        assertEquals(4, merged.size)
        // 序列化往返
        val back = SiteBook.fromJson(SiteBook.toJson(merged))
        assertEquals(4, back.size)
        assertEquals("台址", back[2].name)
        assertTrue(back.any { it.name == "示例站点A" && kotlin.math.abs(it.latDeg - 30.5) < 1e-9 })
    }

    @Test
    fun `SiteEntry 校验范围`() {
        assertNull(SiteEntry.fromMap(mapOf("name" to "x", "lat_deg" to 91.0, "lon_deg" to 0.0)))
        assertNull(SiteEntry.fromMap(mapOf("name" to "x", "lat_deg" to 30.0, "lon_deg" to 181.0)))
        val ok = SiteEntry.fromMap(mapOf("name" to " 某地 ", "lat_deg" to 30.3, "lon_deg" to 120.1))
        assertNotNull(ok)
        assertEquals("某地", ok!!.name)
    }

    // ---------------- 解算生效参数：快照优先、旧包回退 ----------------

    @Test
    fun `新包快照优先于解算端本地参数`() {
        val snap = sample()
        val localExt = ExtrinsicConfig(rx = 0.01, ry = 0.02, rz = 0.03, source = "local")
        val localSv = StarVertical(doubleArrayOf(0.01, 0.0, 0.0), source = "local")
        val localBias = doubleArrayOf(0.3, -0.2, 0.0)
        val eff = resolveSolveInputs(snap, localExt, localSv, localBias, 9999L)
        assertTrue("来自快照", eff.fromSnapshot)
        assertEquals("two-body-refit-20261121", eff.extrinsic?.source)
        assertEquals(5.68, eff.starVertical!!.magnitudeDeg, 0.05)
        assertEquals(0.2484, eff.accelBiasMps2!![0], 0.001)
        assertEquals("钟差用快照的 500 ms 而不是本机 9999", 500L, eff.ntpOffsetMs)
    }

    @Test
    fun `旧包无快照回退到本地参数`() {
        val localExt = ExtrinsicConfig(rx = 0.01, ry = 0.02, rz = 0.03, source = "local")
        val localSv = StarVertical(doubleArrayOf(0.01, 0.0, 0.0), source = "local")
        val localBias = doubleArrayOf(0.3, -0.2, 0.0)
        val eff = resolveSolveInputs(null, localExt, localSv, localBias, 9999L)
        assertFalse("不是快照", eff.fromSnapshot)
        assertEquals("local", eff.extrinsic?.source)
        assertEquals("local", eff.starVertical?.source)
        assertEquals(9999L, eff.ntpOffsetMs)
        assertEquals(0.3, eff.accelBiasMps2!![0], 1e-12)
        assertNull(eff.accelMap)
    }

    @Test
    fun `快照里缺的字段回退本地`() {
        val partial = SolveSnapshot(capturedAtUtcMs = 1L, extrinsic = null, starVertical = null, ntpOffsetMs = null)
        val localExt = ExtrinsicConfig(rx = 0.01, ry = 0.02, rz = 0.03, source = "local")
        val eff = resolveSolveInputs(partial, localExt, null, doubleArrayOf(0.1, 0.0, 0.0), 123L)
        assertEquals("local", eff.extrinsic?.source)
        assertEquals("extrinsic 缺失回退本地；钟差缺失也回退本地", 123L, eff.ntpOffsetMs)
        assertEquals(0.1, eff.accelBiasMps2!![0], 1e-12)
    }
}
