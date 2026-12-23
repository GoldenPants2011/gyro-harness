// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

/** 测试辅助：复制一份采集包，把帧曝光元数据改成指定值（图像/IMU 原样保留）。 */
object TestBundleTools {
    fun repackWithExposure(srcZip: File, outZip: File, exposureNs: Long) {
        ZipFile(srcZip).use { zf ->
            ZipOutputStream(outZip.outputStream().buffered()).use { zos ->
                for (e in zf.entries()) {
                    if (e.isDirectory) continue
                    val data = zf.getInputStream(e).readBytes()
                    val isJson = e.name == "session.json" || (e.name.startsWith("frames/") && e.name.endsWith(".json"))
                    val out = if (isJson) {
                        String(data, Charsets.UTF_8)
                            .replace(Regex("\"exposure_ns\":\\s*\\d+"), "\"exposure_ns\":$exposureNs")
                            .replace(Regex("\"requested_exposure_ns\":\\s*\\d+"), "\"requested_exposure_ns\":$exposureNs")
                            .replace(Regex("\"applied_exposure_ns\":\\s*\\d+"), "\"applied_exposure_ns\":$exposureNs")
                            .toByteArray(Charsets.UTF_8)
                    } else data
                    zos.putNextEntry(ZipEntry(e.name))
                    zos.write(out)
                    zos.closeEntry()
                }
            }
        }
    }
}
