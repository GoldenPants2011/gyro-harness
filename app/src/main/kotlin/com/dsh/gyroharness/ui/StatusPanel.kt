// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.gyroharness.android.GnssRecorder
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.sqrt

/** 状态聚合所需数据快照（上游 0.9.139 StatusContent 模板的 harness 版）。 */
data class HubStatusSnapshot(
    val cameraText: String,
    val cameraOk: Boolean,
    val intrinsicsText: String,
    val intrinsicsOk: Boolean,
    val imuFallbackHz: Double,
    val extrinsicText: String,
    val extrinsicOk: Boolean,
    val ephemerisText: String,
    val ephemerisOk: Boolean,
    val accelBiasText: String,
    val accelBiasOk: Boolean,
    val gnssText: String,
    val gnssOk: Boolean,
    val clockText: String,
    val clockOk: Boolean,
    val syncMsg: String?,
    val gnssTimeTrust: GnssRecorder.TimeTrust,
    val gnssAutoEnabled: Boolean,
    val syncingNtp: Boolean,
    val versionLabel: String,
)

private class StatusImuCounter {
    @Volatile var samples = 0
    @Volatile var accelMag = 0.0
    @Volatile var gyroMag = 0.0
    @Volatile var lastNs = 0L
    fun reset() { samples = 0 }
}

private class StatusImuLive(val hz: Double, val accel: Double, val gyro: Double, val static: Boolean)

/** 状态聚合打开时实时采样 IMU（1 Hz 刷新），不写文件、不影响采集。 */
@Composable
private fun rememberStatusImuLive(active: Boolean): StatusImuLive? {
    val context = LocalContext.current
    var info by remember { mutableStateOf<StatusImuLive?>(null) }
    val counter = remember { StatusImuCounter() }
    LaunchedEffect(active) {
        if (!active) { info = null; return@LaunchedEffect }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyr = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        if (acc == null) { info = null; return@LaunchedEffect }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    counter.samples++
                    counter.accelMag = sqrt(
                        (e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]).toDouble(),
                    )
                } else {
                    counter.gyroMag = sqrt(
                        (e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]).toDouble(),
                    )
                }
                counter.lastNs = e.timestamp
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_GAME)
        if (gyr != null) sm.registerListener(listener, gyr, SensorManager.SENSOR_DELAY_GAME)
        try {
            while (isActive) {
                delay(1000)
                val n = counter.samples
                val g = counter.gyroMag
                info = StatusImuLive(
                    hz = n.toDouble(),
                    accel = counter.accelMag,
                    gyro = g,
                    static = g < 0.015 && counter.accelMag > 9.4 && counter.accelMag < 10.2,
                )
                counter.reset()
            }
        } finally {
            sm.unregisterListener(listener)
        }
    }
    return info
}

private fun hubUtcFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
    isLenient = false
    timeZone = TimeZone.getTimeZone("UTC")
}

private fun formatUtcMillis(ms: Long): String = hubUtcFormat().format(Date(ms))

/** 手动对时输入：UTC YYYY-MM-DD HH:mm:ss；仅接受 2020..2100 范围内有效时间。 */
private fun hubParseUtcMillis(text: String): Long? {
    val ms = runCatching { hubUtcFormat().parse(text.trim())?.time }.getOrNull() ?: return null
    if (ms < 1_577_836_800_000L || ms > 4_102_444_800_000L) return null
    return ms
}

/** 上游 StatusContent 模板：系统状态标题 + 圆点状态行 + NTP/GNSS/手动对时 + 电量/存储/版本 + 底部动作。 */
@Composable
internal fun StatusPanelContent(
    snap: HubStatusSnapshot,
    onRefresh: () -> Unit,
    onSyncNtp: () -> Unit,
    onGnssSync: () -> Unit,
    onManualSync: (Long) -> Unit,
    onOpenCapture: () -> Unit,
    onOpenSessions: () -> Unit,
) {
    val context = LocalContext.current
    val imuLive = rememberStatusImuLive(active = true)
    var showManualSync by remember { mutableStateOf(false) }
    var manualUtc by remember { mutableStateOf("") }
    var manualErr by remember { mutableStateOf<String?>(null) }
    val batteryPct = hubBatteryPercent(context)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("系统状态", color = AppText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Row {
                Text(
                    if (snap.syncingNtp) "NTP对时中…" else "NTP校时",
                    color = AppAccent,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable(enabled = !snap.syncingNtp) { onSyncNtp() }.padding(8.dp),
                )
                Text(
                    "刷新",
                    color = AppAccent,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onRefresh() }.padding(8.dp),
                )
            }
        }
        HubStatusRow("相机", snap.cameraText, snap.cameraOk)
        HubStatusRow("内参", snap.intrinsicsText, snap.intrinsicsOk)
        val imuText = when {
            imuLive != null -> "实时 %.0f Hz · |a|=%.2f m/s² · 陀螺 %.3f rad/s（%s）".format(
                imuLive.hz, imuLive.accel, imuLive.gyro, if (imuLive.static) "静止" else "晃动",
            )
            snap.imuFallbackHz > 0 -> "采集时 %.0f Hz".format(snap.imuFallbackHz)
            else -> "面板打开后实时采样（1 s 刷新）"
        }
        HubStatusRow("IMU", imuText, imuLive?.static ?: (snap.imuFallbackHz > 0))
        HubStatusRow("外参", snap.extrinsicText, snap.extrinsicOk)
        HubStatusRow("星历", snap.ephemerisText, snap.ephemerisOk)
        Text(
            if (snap.ephemerisOk) "DE440s 已随 APK 内置并自动启用；恒星表选择不影响星历。"
            else "DE440s 不可用，当前使用旧星历回退；原因见上。",
            color = AppDim, fontSize = 11.sp, lineHeight = 17.sp, modifier = Modifier.padding(4.dp),
        )
        HubStatusRow("加速度零偏", snap.accelBiasText, snap.accelBiasOk)
        HubStatusRow("GNSS", snap.gnssText, snap.gnssOk)
        HubStatusRow("时钟", snap.clockText, snap.clockOk)
        if (snap.syncMsg != null) {
            Text(snap.syncMsg, color = if (snap.syncMsg.contains("成功")) AppOk else AppWarn, fontSize = 10.sp)
        }
        val gt = snap.gnssTimeTrust
        val gnssTimeText = if (gt.trusted && gt.sample != null) {
            "可信：GPS %d颗 · 龄期%.1fs · ±%.0fm；可自动/一键GNSS对时".format(
                gt.sample.satellitesUsed, gt.sample.ageSec, gt.sample.accuracyM,
            )
        } else {
            "不可信安全闸：${gt.reason}"
        }
        HubStatusRow("GNSS对时", gnssTimeText, gt.trusted)
        Text(
            if (snap.gnssAutoEnabled) "GNSS可信自动对时：开（状态聚合打开时，若时钟陈旧且GPS通过安全闸则自动用GNSS UTC对时；不满足安全闸一律拒绝）"
            else "GNSS可信自动对时：关（可在 设置 → NTP 对时 开启；安全闸仍生效）",
            color = if (snap.gnssAutoEnabled) AppDim else AppWarn, fontSize = 9.sp, lineHeight = 13.sp,
            modifier = Modifier.padding(vertical = 2.dp),
        )
        Row(
            Modifier.fillMaxWidth().padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HubSmallAction("GNSS对时", { onGnssSync() }, enabled = gt.trusted)
            HubSmallAction("手动对时", {
                manualUtc = formatUtcMillis(System.currentTimeMillis())
                manualErr = null
                showManualSync = true
            })
        }
        Text(
            "不可信安全闸：须已授权、系统GPS开启、gps来源实时定位且≤15s、精度≤50m、卫星≥4、GNSS完整性OK；网络/旧位置/弱信号/跳变不用于GNSS对时。手动对时由用户明确确认UTC，不依赖GNSS。",
            color = AppDim, fontSize = 9.sp, lineHeight = 13.sp, modifier = Modifier.padding(bottom = 4.dp),
        )
        HubStatusRow("电量", "$batteryPct%", batteryPct > 20)
        HubStatusRow("可用存储", hubFormatBytes(context.getExternalFilesDir(null)?.usableSpace ?: 0), true)
        HubStatusRow("版本", snap.versionLabel, true)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HubSmallAction("去采集", onOpenCapture)
            HubSmallAction("看会话", onOpenSessions)
        }
        Spacer(Modifier.height(8.dp))
    }
    if (showManualSync) {
        AlertDialog(
            onDismissRequest = { showManualSync = false },
            title = { Text("手动对时（UTC）") },
            text = {
                Column {
                    Text(
                        "只保存本 App 的 UTC 偏移（用于采集时间戳/解算/对时状态），不修改系统时间。请填写准确的 UTC 时间（YYYY-MM-DD HH:mm:ss）；手动确认没有外部可信源，基础不确定度按 ±750 ms 计。",
                        color = AppDim, fontSize = 11.sp, lineHeight = 16.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualUtc,
                        onValueChange = { manualUtc = it; manualErr = null },
                        singleLine = true,
                        label = { Text("UTC 时间（例 2026-12-24 05:30:00）", fontSize = 11.sp) },
                    )
                    manualErr?.let { Text(it, color = AppWarn, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp)) }
                    Text(
                        "当前：${snap.clockText}；手动输入时请核对日期/时区（必须是 UTC，不是本地时间）。",
                        color = AppDim, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = hubParseUtcMillis(manualUtc)
                    if (target == null) {
                        manualErr = "格式错误：应为 UTC YYYY-MM-DD HH:mm:ss（2020–2100）"
                    } else {
                        onManualSync(target)
                        showManualSync = false
                    }
                }) { Text("确认手动对时", color = AppAccent) }
            },
            dismissButton = { TextButton(onClick = { showManualSync = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun HubStatusRow(label: String, value: String, ok: Boolean?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 4.dp).size(8.dp).clip(RoundedCornerShape(4.dp))
                .background(if (ok == true) AppOk else if (ok == false) AppWarn else AppDim.copy(alpha = 0.5f)),
        )
        Spacer(Modifier.width(8.dp))
        Text(label, color = AppDim, fontSize = 11.sp, modifier = Modifier.width(74.dp))
        Text(value, color = AppText.copy(alpha = 0.9f), fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun HubSmallAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(AppAccent.copy(alpha = if (enabled) 0.14f else 0.05f))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, color = if (enabled) AppAccent else AppDim, fontSize = 12.sp)
    }
}

private fun hubBatteryPercent(context: Context): Int = runCatching {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
}.getOrDefault(-1)

private fun hubFormatBytes(bytes: Long): String = when {
    bytes <= 0 -> "未知"
    bytes >= 1L shl 30 -> "%.1f GB".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.1f MB".format(bytes / (1L shl 20).toDouble())
    else -> "%.0f KB".format(bytes / 1024.0)
}
