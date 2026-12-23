// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * 内参点阵图（A4 9×13、20 mm 间距，9 列 13 行共 117 点）的导出/打开打印。
 * 资产与 star-positioning/calibration-pattern 源文件一致（PDF 2 页：第 1 页纯点阵可打印，第 2 页说明；PNG 300 dpi）。
 */
object CalibrationPatternExport {
    const val PDF = "dot-grid-9x13-20mm-A4.pdf"
    const val PNG = "dot-grid-9x13-20mm-A4.png"
    private const val ASSET_DIR = "calibration-pattern"

    private fun mime(name: String) = if (name.endsWith(".pdf")) "application/pdf" else "image/png"

    /** 导出到「下载/StarPosition」（API29+）；旧系统写入应用外部目录并交给分享/打开选择器。 */
    fun export(context: Context, name: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime(name))
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/StarPosition")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        context.assets.open("$ASSET_DIR/$name").use { it.copyTo(out) }
                    }
                    Toast.makeText(
                        context,
                        "已导出到 下载/StarPosition/$name\n打印请选 A4、100% 比例、不要缩放（标定页必须只有纯点阵）",
                        Toast.LENGTH_LONG,
                    ).show()
                    return true
                }
            }
            copyToShareDir(context, name)
            openOrShare(context, name)
            true
        }.onFailure { Toast.makeText(context, "导出失败：${it.message}", Toast.LENGTH_LONG).show() }.getOrDefault(false)
    }

    /** 直接把点阵 PDF 交给系统打开/打印应用（PDF）或图片查看器；失败则分享。 */
    fun openForPrint(context: Context, name: String = PDF): Boolean {
        return runCatching {
            openOrShare(context, name)
            true
        }.onFailure { Toast.makeText(context, "打开失败：${it.message}", Toast.LENGTH_LONG).show() }.getOrDefault(false)
    }

    private fun copyToShareDir(context: Context, name: String): File {
        val dir = File(context.getExternalFilesDir(null), "calibration-pattern").apply { mkdirs() }
        val f = File(dir, name)
        context.assets.open("$ASSET_DIR/$name").use { input -> f.outputStream().use { input.copyTo(it) } }
        return f
    }

    private fun openOrShare(context: Context, name: String) {
        val f = File(File(context.getExternalFilesDir(null), "calibration-pattern"), name).takeIf { it.isFile }
            ?: copyToShareDir(context, name)
        val uri: Uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", f)
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime(name))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (name.endsWith(".pdf")) {
            // 优先交给 PDF 查看器（其菜单里可打印）；没有可用查看器时退回系统分享面板。
            if (runCatching { context.startActivity(view) }.isSuccess) return
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime(name)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "打开/打印/分享点阵图（A4 100%）").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
