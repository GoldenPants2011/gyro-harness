// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.field

/**
 * 采集时随包保存的「解算快照」（跨终端可复现）。
 *
 * 目的：数据包换到另一台终端（或 PC 离线）解算时，不依赖目标终端 private 目录里的
 * `extrinsic.json` / `star-vertical.json` / `accel-bias.json` / `accel-map.json`，
 * 也不依赖目标终端的站点与 NTP 状态。
 *
 * 与 star-positioning 0.9.102 的 `calibration` 快照对应；本工程额外带上**采集时的站点**与
 * **NTP 钟差**（星图/日月解算都要用站点，UTC = 帧墙钟 + 钟差），所以命名为 `solve_snapshot`。
 *
 * 原始帧 / IMU / GNSS 不被修改；这里只记录「分析该包时应当使用的设备与上下文参数」。
 * 读取优先级：**包内快照 > 旧包回退到本机 deviceCalib / 当前 NTP offset**。
 * 注意：主解算的站点用的是「站点与对准」里**当前选择的站点**（快照里的 site_* 仅作采集时记录/对照）。
 */
class SolveSnapshot(
    val capturedAtUtcMs: Long,
    val extrinsic: ExtrinsicConfig?,
    val starVertical: StarVertical?,
    val accelBiasMg: DoubleArray? = null,
    val accelMap: DoubleArray? = null,
    /** 采集时「站点与对准」里的站点（仅记录/追溯）。 */
    val siteLatDeg: Double? = null,
    val siteLonDeg: Double? = null,
    /** 采集时生效的 NTP 钟差（ms）：UTC ≈ 帧 wall_clock_utc_ms + 该值。null=旧包，回退到解算端当前值。 */
    val ntpOffsetMs: Long? = null,
    val catalogLabel: String? = null,
    val note: String = "",
) {
    /** 加速度零偏 → m/s²（与 DeviceCalib.accelBias 同单位），喂给 FieldAnalyzer.analyze 的 accelBiasOverride。 */
    fun accelBiasMps2(): DoubleArray? = accelBiasMg?.let { mg ->
        doubleArrayOf(mg[0] * 9.80665e-3, mg[1] * 9.80665e-3, mg[2] * 9.80665e-3)
    }

    fun toMap(): Map<String, Any?> = linkedMapOf(
        "schema" to 1,
        "captured_at_utc_ms" to capturedAtUtcMs,
        "extrinsic" to extrinsic?.let { e ->
            linkedMapOf(
                "rx" to e.rx,
                "ry" to e.ry,
                "rz" to e.rz,
                "note" to e.note,
                "source" to e.source,
                "m" to e.m?.toList(),
                "fingerprint" to e.fingerprint(),
            )
        },
        "star_vertical" to starVertical?.let { s ->
            linkedMapOf(
                "dt_deg" to listOf(
                    Math.toDegrees(s.dtRad[0]),
                    Math.toDegrees(s.dtRad[1]),
                    Math.toDegrees(s.dtRad[2]),
                ),
                "note" to s.note,
                "source" to s.source,
                "extrinsic_fingerprint" to s.extrinsicFingerprint,
                "magnitude_deg" to s.magnitudeDeg,
            )
        },
        "accel_bias_mg" to accelBiasMg?.toList(),
        "accel_map" to accelMap?.toList(),
        "site_lat_deg" to siteLatDeg,
        "site_lon_deg" to siteLonDeg,
        "ntp_offset_ms" to ntpOffsetMs,
        "catalog_label" to catalogLabel,
        "note" to note,
    )

    companion object {
        const val KEY = "solve_snapshot"
        const val SCHEMA = 1

        fun fromMap(m: Map<String, Any?>): SolveSnapshot? {
            if (m.isEmpty()) return null
            val eMap = m["extrinsic"]?.asMapOrNull()
            val extrinsic = eMap?.let { e ->
                val mm = (e["m"] as? List<*>)?.mapNotNull { (it as? Number)?.toDouble() }
                    ?.takeIf { it.size == 9 }?.toDoubleArray()
                ExtrinsicConfig(
                    rx = e.num("rx", 0.0),
                    ry = e.num("ry", 0.0),
                    rz = e.num("rz", 0.0),
                    note = e.str("note", ""),
                    source = e.str("source", "snapshot"),
                    m = mm,
                )
            }
            val sMap = m["star_vertical"]?.asMapOrNull()
            val sv = sMap?.let { s ->
                val deg = (s["dt_deg"] as? List<*>)?.mapNotNull { (it as? Number)?.toDouble() }
                    ?.takeIf { it.size == 3 } ?: return@let null
                StarVertical(
                    dtRad = doubleArrayOf(
                        Math.toRadians(deg[0]), Math.toRadians(deg[1]), Math.toRadians(deg[2]),
                    ),
                    note = s.str("note", ""),
                    source = s.str("source", "snapshot"),
                    extrinsicFingerprint = s.str("extrinsic_fingerprint", ""),
                )
            }
            val bias = (m["accel_bias_mg"] as? List<*>)?.mapNotNull { (it as? Number)?.toDouble() }
                ?.takeIf { it.size == 3 }?.toDoubleArray()
            val map = (m["accel_map"] as? List<*>)?.mapNotNull { (it as? Number)?.toDouble() }
                ?.takeIf { it.size == 9 }?.toDoubleArray()
            return SolveSnapshot(
                capturedAtUtcMs = m.long("captured_at_utc_ms", 0L),
                extrinsic = extrinsic,
                starVertical = sv,
                accelBiasMg = bias,
                accelMap = map,
                siteLatDeg = m.numOrNull("site_lat_deg"),
                siteLonDeg = m.numOrNull("site_lon_deg"),
                ntpOffsetMs = m.numOrNull("ntp_offset_ms")?.toLong(),
                catalogLabel = m.str("catalog_label", "").ifBlank { null },
                note = m.str("note", ""),
            )
        }
    }
}

/**
 * 一次解算实际生效的参数（由 [resolveSolveInputs] 解析）。
 *  - 新包（带 solve_snapshot）：外参/星垂/零偏/map/钟差全部用包内快照（跨终端可复现）；
 *  - 旧包（无快照）：回退到解算端的 deviceCalib / 当前 NTP 钟差（与旧行为一致）。
 */
class SolveInputs(
    val extrinsic: ExtrinsicConfig?,
    val starVertical: StarVertical?,
    val accelBiasMps2: DoubleArray?,
    val accelMap: DoubleArray?,
    val ntpOffsetMs: Long,
    val fromSnapshot: Boolean,
)

fun resolveSolveInputs(
    snapshot: SolveSnapshot?,
    localExtrinsic: ExtrinsicConfig?,
    localStarVertical: StarVertical?,
    localAccelBiasMps2: DoubleArray?,
    localNtpOffsetMs: Long,
): SolveInputs = SolveInputs(
    extrinsic = snapshot?.extrinsic ?: localExtrinsic,
    starVertical = snapshot?.starVertical ?: localStarVertical,
    accelBiasMps2 = snapshot?.accelBiasMps2() ?: localAccelBiasMps2,
    accelMap = snapshot?.accelMap,
    ntpOffsetMs = snapshot?.ntpOffsetMs ?: localNtpOffsetMs,
    fromSnapshot = snapshot != null,
)
