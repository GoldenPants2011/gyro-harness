// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.ExtrinsicEstimator
import java.io.File
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 2026-12-21 04:19 外参标定包回归（8 帧 · 1 s）：
 *  1) 原包（1 s）命中 0.9.107 短曝光门闸：曝光过长 → 拒绝（config=null）；
 *  2) 仅把曝光元数据改成 250 ms 后，包内 f3 星图误匹配与陀螺差 115°、f5–f7 未解出、仅 4 个好帧；
 *     旧实现会删一对后带着 115.9° 矛盾残差返回 6.48°；修复后必须拒绝并报"帧对残差不一致"。
 */
class ExtrinsicRejectTest {
    private val zip = File("../field-inbox-ext-20261221/ext-cam0-session-20261221-041915.zip")
    private val catalogFile = File("src/main/assets/stars.bin")

    @Test
    fun `1s长曝光包直接拒绝`() {
        assumeTrue("需要 2026-12-21 外参标定包", zip.isFile && catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        BundleReader.open(zip).use { r ->
            val est = ExtrinsicEstimator.estimate(r, catalog)
            println("1s EST: ${est.message}")
            assertNull(est.config)
            assertTrue("应提示曝光过长: ${est.message}", est.message.contains("曝光过长"))
        }
    }

    @Test
    fun `短曝光改造后仍因115度矛盾帧对被拒绝`() {
        assumeTrue("需要 2026-12-21 外参标定包", zip.isFile && catalogFile.isFile)
        val catalog = StarCatalog.fromFile(catalogFile)
        val shortZip = File.createTempFile("ext-041915-short-", ".zip")
        try {
            TestBundleTools.repackWithExposure(zip, shortZip, 250_000_000L)
            BundleReader.open(shortZip).use { r ->
                val est = ExtrinsicEstimator.estimate(r, catalog)
                println("250ms EST: ${est.message} | pairs=${est.pairsUsed} angle=${est.config?.angleDeg}")
                assertNull("矛盾帧对不能输出配置", est.config)
                assertTrue("应提示帧对残差不一致: ${est.message}", est.message.contains("帧对残差不一致"))
                assertTrue("应给出残差量级: ${est.message}", est.message.contains("115.9") || est.message.contains("115."))
            }
        } finally {
            shortZip.delete()
        }
    }
}
