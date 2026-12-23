// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.android

import android.content.Context
import com.dsh.gyroharness.field.SiteBook
import com.dsh.gyroharness.field.SiteEntry
import java.io.File

/**
 * 常用站点的持久化（内部私有目录 `filesDir/sites.json`，纯文本 JSON，可随时导出/导入）。
 *
 * 与标定文件不同，站点列表属于「用户偏好」而不是每台手机不同的标定值，所以不随包快照走。
 */
object SiteStore {
    fun load(context: Context): List<SiteEntry> = runCatching {
        val f = File(context.filesDir, SiteBook.FILE)
        if (!f.isFile) emptyList() else SiteBook.fromJson(f.readText())
    }.getOrDefault(emptyList())

    fun save(context: Context, sites: List<SiteEntry>): Boolean = runCatching {
        File(context.filesDir, SiteBook.FILE).writeText(SiteBook.toJson(sites))
        true
    }.getOrDefault(false)
}
