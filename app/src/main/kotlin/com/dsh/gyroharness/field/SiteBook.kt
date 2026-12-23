// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.field

/** 常用站点：名称 + 纬度 + 经度（度，北纬/东经为正）。 */
data class SiteEntry(
    val name: String,
    val latDeg: Double,
    val lonDeg: Double,
) {
    fun toMap(): Map<String, Any?> = linkedMapOf(
        "name" to name,
        "lat_deg" to latDeg,
        "lon_deg" to lonDeg,
    )

    companion object {
        fun fromMap(m: Map<String, Any?>): SiteEntry? {
            val lat = m.numOrNull("lat_deg") ?: m.numOrNull("lat") ?: return null
            val lon = m.numOrNull("lon_deg") ?: m.numOrNull("lon") ?: return null
            if (!lat.isFinite() || !lon.isFinite()) return null
            if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0) return null
            val name = m.str("name", "").trim()
            return SiteEntry(name.ifBlank { "站点" }, lat, lon)
        }
    }
}

/**
 * 常用站点的解析 / 合并 / 序列化（纯 Kotlin，无 Android 依赖，可单测）。
 *
 * 持久化由 [com.dsh.gyroharness.android.SiteStore] 负责（filesDir/sites.json）。
 *
 * 导入文本支持两种写法：
 *  1) **逐行文本**（每行一个站点，`#` 开头的行忽略）：
 *     ```
 *     示例站点A,30.00,120.00
 *     示例站点B  31.00 121.00
 *     台址\t32.187000\t119.425000
 *     ```
 *     名称可以含空格；纬度/经度必须是行内最后两个数（逗号、中文逗号、制表符或空白分隔均可）。
 *  2) **JSON**：`[{"name":"…","lat_deg":30.8,"lon_deg":120.7}, …]`
 *     或 `{"sites":[ … ]}`（键名也接受 `lat`/`lon`/`latitude`/`longitude`）。
 */
object SiteBook {
    const val FILE = "sites.json"

    fun toJson(sites: List<SiteEntry>): String = JsonText.write(sites.map { it.toMap() })

    fun fromJson(text: String): List<SiteEntry> {
        val root = runCatching { JsonText.parse(text.trimStart('\uFEFF')) }.getOrNull() ?: return emptyList()
        val list: List<*> = when (root) {
            is List<*> -> root
            is Map<*, *> -> (root["sites"] ?: root["stations"] ?: root["site_list"]) as? List<*> ?: emptyList<Any>()
            else -> emptyList<Any>()
        }
        return list.mapNotNull { it?.asMapOrNull()?.let { m -> SiteEntry.fromMap(m) } }
    }

    /** 解析导入文本（逐行 CSV/空白 或 JSON，见类注释）。无效行忽略。 */
    fun parseImport(text: String): List<SiteEntry> {
        // Windows 记事本等保存的 UTF-8 可能带 BOM（\uFEFF），先去掉再判断格式
        val trimmed = text.trimStart('\uFEFF').trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val json = fromJson(trimmed)
            if (json.isNotEmpty()) return json
        }
        val out = ArrayList<SiteEntry>()
        var auto = 0
        for (raw in text.lineSequence()) {
            val line = raw.trimStart('\uFEFF').trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            auto++
            val entry = parseLine(line, auto) ?: continue
            out.add(entry)
        }
        return out
    }

    private fun parseLine(line: String, ordinal: Int): SiteEntry? {
        // 先按逗号/中文逗号/制表符切：名称, 纬度, 经度（多余列忽略）
        var parts: List<String> = line.split(',', '，', '\t').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 3) {
            // 再按空白切：名称可含空格 → 最后两个 token 是纬经度
            val ws = line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (ws.size < 3) return null
            parts = listOf(ws.dropLast(2).joinToString(" "), ws[ws.size - 2], ws[ws.size - 1])
        }
        val lat = parts[parts.size - 2].toDoubleOrNull() ?: return null
        val lon = parts[parts.size - 1].toDoubleOrNull() ?: return null
        if (!lat.isFinite() || !lon.isFinite()) return null
        if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0) return null
        val name = parts.dropLast(2).joinToString(" ").trim().ifBlank { "站点 %d".format(ordinal) }
        return SiteEntry(name, lat, lon)
    }

    /** 合并：按「名称 + 坐标（6 位小数）」去重；同名不同坐标保留两者，完全相同的视为重复。 */
    fun merge(existing: List<SiteEntry>, incoming: List<SiteEntry>): Pair<List<SiteEntry>, Int> {
        val out = ArrayList<SiteEntry>(existing)
        var added = 0
        for (s in incoming) {
            val dup = out.any {
                it.name.trim() == s.name.trim() &&
                    "%.6f".format(it.latDeg) == "%.6f".format(s.latDeg) &&
                    "%.6f".format(it.lonDeg) == "%.6f".format(s.lonDeg)
            }
            if (!dup) { out.add(s); added++ }
        }
        return out to added
    }
}
