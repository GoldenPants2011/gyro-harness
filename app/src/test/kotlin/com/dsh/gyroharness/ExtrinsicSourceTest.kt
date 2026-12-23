// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.ExtrinsicEstimator
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 用桌面 filename.txt 列出的 11 个包跑外参估计，验证外参链路是否可用。
 */
class ExtrinsicSourceTest {

    private val inbox = File("../field-inbox-device")
    private val catalogFile = File("src/main/assets/stars.bin")

    @Test
    fun `外参估计源包全部跑一遍`() {
        assumeTrue("需要源包与星表", inbox.isDirectory && catalogFile.isFile)
        val names = listOf(
            "ext-032514.zip",
            "ext-004738.zip",

        )
        val catalog = StarCatalog.fromFile(catalogFile)
        names.forEach { name ->
            val f = File(inbox, name)
            if (!f.isFile) {
                println("$name : 缺失")
                return@forEach
            }
            val est = runCatching {
                BundleReader.open(f).use { ExtrinsicEstimator.estimate(it, catalog) }
            }.getOrNull()
            if (est == null) {
                println("$name : 解算异常")
                return@forEach
            }
            println(
                "%s → ok=%s pairs=%d medRot=%.1f° ang=%s | %s".format(
                    name, est.config != null, est.pairsUsed, est.medianRotationDeg,
                    est.config?.angleDeg?.let { "%.3f°".format(it) } ?: "—",
                    est.message,
                ),
            )
        }
    }
}


