// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.util.Locale

/**
 * 台架数据落盘：每次运行一个目录
 *
 * ```
 * harness/<runId>/raw.csv     原始陀螺/加速度/磁场（t_ns 升序，纳秒 BOOTTIME）
 * harness/<runId>/state.csv   20 Hz 派生状态（陀螺方位 vs 罗盘方位 vs 两个倾角）
 * harness/<runId>/meta.json   基准、参数、结算指标、设备信息
 * harness/<runId>/summary.txt 人读摘要
 * ```
 *
 * 用 `adb pull /sdcard/Android/data/com.dsh.gyroharness/files/harness/` 取回。
 */
object HarnessLog {

    fun write(baseDir: File, data: HarnessRunData, meta: Map<String, String>): File {
        val dir = File(baseDir, data.runId).apply { mkdirs() }
        val r = data.result

        // raw.csv：按时间排序后写出（预填的历史是三段拼接的，必须排序）
        val raw = data.raw.sortedBy { it.tNs }
        BufferedWriter(OutputStreamWriter(FileOutputStream(File(dir, "raw.csv")), Charsets.UTF_8)).use { w ->
            w.write("# kind: g=gyro(rad/s) a=accel(m/s^2) m=mag(uT), t_ns=BOOTTIME\n")
            w.write("t_ns,kind,x,y,z\n")
            for (row in raw) {
                w.write("${row.tNs},${row.kind},")
                w.write(fmt(row.x) + "," + fmt(row.y) + "," + fmt(row.z))
                w.newLine()
            }
        }

        // state.csv
        BufferedWriter(OutputStreamWriter(FileOutputStream(File(dir, "state.csv")), Charsets.UTF_8)).use { w ->
            w.write("# 20 Hz 派生状态；az_* 为机头(+Y)方位角（度，0=北，顺时针）\n")
            w.write("t_ns,az_gyro,az_mag,tilt_gyro,tilt_accel\n")
            for (s in data.states) {
                w.write("${s.tNs},${fmt(s.azGyro)},${fmt(s.azMag)},${fmt(s.tiltGyro)},${fmt(s.tiltAccel)}")
                w.newLine()
            }
        }

        // meta.json（手写，无第三方依赖）
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"run_id\": ${q(data.runId)},\n")
        sb.append("  \"press_ns\": ${data.pressNs},\n")
        for ((k, v) in meta) sb.append("  ${q(k)}: ${q(v)},\n")
        sb.append("  \"params\": {")
        sb.append("\"level_tol_deg\": ${data.params.levelTolDeg}, ")
        sb.append("\"hold_ms\": ${data.params.holdMs}, ")
        sb.append("\"min_integrate_ms\": ${data.params.minIntegrateMs}, ")
        sb.append("\"auto_settle\": ${data.params.autoSettle}, ")
        sb.append("\"subtract_pre_bias\": ${data.params.subtractPreBias}, ")
        sb.append("\"injected_offset_deg\": ${data.params.injectedOffsetDeg}")
        sb.append("},\n")
        sb.append("  \"reference\": {\"az_deg\": ${fmt(data.refAzDeg)}, \"mag_deg\": ${fmt(data.refMagDeg)}, ")
        sb.append("\"accel\": [${fmt(data.refAccel[0])}, ${fmt(data.refAccel[1])}, ${fmt(data.refAccel[2])}], ")
        sb.append("\"mag\": [${fmt(data.refMagVec[0])}, ${fmt(data.refMagVec[1])}, ${fmt(data.refMagVec[2])}], ")
        sb.append("\"accel_age_ns\": ${data.pressNs - data.refAccelNs}, ")
        sb.append("\"mag_age_ns\": ${data.pressNs - data.refMagNs}},\n")
        sb.append("  \"bias_rad_s\": [${fmt(data.biasRadS[0])}, ${fmt(data.biasRadS[1])}, ${fmt(data.biasRadS[2])}],\n")
        sb.append("  \"result\": {\n")
        sb.append("    \"elapsed_ms\": ${r.elapsedMs},\n")
        sb.append("    \"az_gyro_deg\": ${fmt(r.azGyroDeg)},\n")
        sb.append("    \"az_mag_deg\": ${fmt(r.azMagDeg)},\n")
        sb.append("    \"delta_deg\": ${fmt(r.deltaDeg)},\n")
        sb.append("    \"tilt_accel_deg\": ${fmt(r.tiltAccelDeg)},\n")
        sb.append("    \"tilt_gyro_deg\": ${fmt(r.tiltGyroDeg)},\n")
        sb.append("    \"sigma_deg\": ${fmt(r.sigmaDeg)},\n")
        sb.append("    \"gyro_hz\": ${fmt(r.gyroHz)},\n")
        sb.append("    \"accel_hz\": ${fmt(r.accelHz)},\n")
        sb.append("    \"mag_hz\": ${fmt(r.magHz)},\n")
        sb.append("    \"bias_deg_s\": ${fmt(r.biasDegS)},\n")
        sb.append("    \"bias_applied\": ${r.biasApplied},\n")
        sb.append("    \"offset_deg\": ${fmt(r.offsetDeg)},\n")
        sb.append("    \"samples\": ${r.samples},\n")
        sb.append("    \"gaps\": ${r.gaps},\n")
        sb.append("    \"interrupted\": ${r.interrupted},\n")
        sb.append("    \"posture_change_deg\": ${fmt(r.postureChangeDeg)},\n")
        sb.append("    \"mag_b_press\": ${fmt(r.magBAtPress)},\n")
        sb.append("    \"mag_b_settle\": ${fmt(r.magBAtSettle)},\n")
        sb.append("    \"quality\": ${q(r.quality)}\n")
        sb.append("  }\n")
        sb.append("}\n")
        File(dir, "meta.json").writeText(sb.toString(), Charsets.UTF_8)

        // summary.txt
        val txt = buildString {
            appendLine("陀螺台架 · 单次结果")
            appendLine("------------------------------")
            appendLine("时间长度      ${r.elapsedMs / 1000.0} s（陀螺 ${"%.0f".format(r.gyroHz)} Hz）")
            appendLine("基准方位      ${"%.2f".format(r.azGyroDeg - r.deltaDeg)}°（磁+重力 + 注入 ${"%.1f".format(r.offsetDeg)}°）")
            appendLine("按下时基准    ${"%.2f".format(data.refAzDeg)}°（罗盘 ${"%.2f".format(data.refMagDeg)}°）")
            appendLine("陀螺搬运方位  ${"%.2f".format(r.azGyroDeg)}°")
            appendLine("罗盘独立方位  ${"%.2f".format(r.azMagDeg)}°")
            if (r.compassFree) {
            appendLine("无磁闭环误差  ${"%.3f".format(r.deltaDeg)}°（基准只用重力）")
        } else {
            appendLine("搬运偏差 ΔA   ${"%.3f".format(r.deltaDeg)}°")
        }
        if (!r.scaleEst.isNaN()) {
            appendLine("尺度自标定    ${"%.4f".format(r.scaleEst)}（纯陀螺倾角 / 重力倾角）")
        }
            appendLine("倾角（重力）  ${"%.3f".format(r.tiltAccelDeg)}°   陀螺倾斜 ${"%.3f".format(r.tiltGyroDeg)}°")
            appendLine("陀螺偏置      ${"%.4f".format(r.biasDegS)} °/s（${if (r.biasApplied) "已扣除" else "未扣除"}）")
            appendLine("采样          g=${"%.0f".format(r.gyroHz)}Hz a=${"%.0f".format(r.accelHz)}Hz m=${"%.0f".format(r.magHz)}Hz  gaps=${r.gaps}")
            appendLine("姿态跨越      ${"%.0f".format(r.postureChangeDeg)}°   磁场 ${"%.1f".format(r.magBAtPress)} → ${"%.1f".format(r.magBAtSettle)} µT（应恒定）")
            appendLine("判定          ${r.quality}")
            appendLine("结论          ${r.verdict()}")
            if (r.interrupted) appendLine("注意：手动结算，未满足“放平保持”条件。")
        }
        File(dir, "summary.txt").writeText(txt, Charsets.UTF_8)

        return dir
    }

    private fun fmt(v: Double): String =
        if (v.isNaN()) "nan" else String.format(Locale.US, "%.6f", v)

    private fun q(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}


