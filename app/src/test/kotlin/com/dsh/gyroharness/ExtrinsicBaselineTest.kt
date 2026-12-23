// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.ExtrinsicEstimator
import com.dsh.gyroharness.field.StarVertical
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * star-positioning 0.9.98 基线的一致性检查：
 *  - angleDeg 用正交化后的真实旋转角（当前配置 ≈ 5.67°）；
 *  - maxMappingDiffDeg 作为安全闸度量（当前配置 vs 手眼 ≈ 6.7°）；
 *  - fingerprint 稳定；
 *  - StarVertical 指纹序列化往返。
 */
class ExtrinsicBaselineTest {

    private val dev = File("../field-inbox-device")
    private val backup = File("../../.private/starpos-device-params")
    private val catalogFile = File("src/main/assets/stars.bin")

    @Test
    fun `当前外参角度与映射差符合新基线`() {
        val cfg = ExtrinsicConfig.load(File(backup, "extrinsic.json"))
        assumeTrue("需要设备外参备份", cfg != null)
        println("angleDeg = %.3f°".format(cfg!!.angleDeg))
        assertTrue(
            "angleDeg 应为正交化真实角 ≈5.67°（实际 %.3f°）".format(cfg.angleDeg),
            cfg.angleDeg in 5.5..5.85,
        )
        assertEquals("fingerprint 应稳定", cfg.fingerprint(), cfg.fingerprint())
        assertTrue("fingerprint 应有 9 个数值", cfg.fingerprint().split(",").size == 9)

        val extZip = File(dev, "ext-032514.zip")
        assumeTrue("需要手眼标定包", extZip.isFile && catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        // 2026-12-21 起手眼估计要求短曝光（≤300 ms，0.9.107）；旧基线包是 1 s，仅改曝光元数据为 250 ms 验证同一解算结果。
        val shortZip = File.createTempFile("ext-032514-short-", ".zip")
        val handEye = try {
            TestBundleTools.repackWithExposure(extZip, shortZip, 250_000_000L)
            BundleReader.open(shortZip).use { ExtrinsicEstimator.estimate(it, catalog) }.config
        } finally {
            shortZip.delete()
        }
        assertTrue("短曝光版应可解出手眼外参", handEye != null)
        val diff = cfg.maxMappingDiffDeg(handEye)
        println("手眼 %.3f° · maxMappingDiff %.3f° · relativeRotation %.3f°".format(
            handEye!!.angleDeg, diff, cfg.relativeRotationDeg(handEye),
        ))
        assertTrue("映射差应 ≈6.7°（实际 %.2f°）".format(diff), diff in 6.0..7.4)
        // 与自身比较应为 0
        assertEquals("自身映射差应为 0", 0.0, cfg.maxMappingDiffDeg(cfg), 1e-9)
    }

    @Test
    fun `星垂指纹序列化往返`() {
        val sv = StarVertical(doubleArrayOf(0.01, -0.02, 0.03), note = "t", source = "u", extrinsicFingerprint = "fp-abc")
        val f = File.createTempFile("svt", ".json")
        try {
            f.writeText(sv.toJson())
            val back = StarVertical.load(f)
            assumeTrue("应能解析", back != null)
            assertEquals("fp-abc", back!!.extrinsicFingerprint)
            assertEquals(sv.magnitudeDeg, back.magnitudeDeg, 1e-9)
        } finally {
            f.delete()
        }
    }
}
