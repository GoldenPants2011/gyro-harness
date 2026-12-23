// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 设置页（台架版，自成一体，不依赖原版 App 的设置页）。
 */
@Composable
fun SettingsHubScreen(
    night: Boolean,
    onNightChange: (Boolean) -> Unit,
    colorAssist: Boolean,
    onColorAssistChange: (Boolean) -> Unit,
    gyroScale: Double,
    onGyroScaleReset: () -> Unit,
    calibSummary: String,
    version: String,
    onOpenCapturePage: () -> Unit,
    onOpenHold: () -> Unit,
    onOpenCalib: () -> Unit,
    onOpenNorth: () -> Unit,
    ntpServer: String,
    ntpStatus: String,
    onNtpServerChange: (String) -> Unit,
    onSyncNtp: () -> Unit,
    autoGnssEnabled: Boolean,
    onAutoGnssChange: (Boolean) -> Unit,
    gnssStatus: String,
    onSyncGnss: () -> Unit,
    logText: String,
    onExportLog: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(6.dp))
        Text("设置", color = AppText, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(14.dp))

        SectionCard(title = "外观", subtitle = if (night) "夜视（琥珀）" else "暗色", defaultExpanded = true) {
            ToggleRow("夜间模式（琥珀）", "保留暗适应；红/蓝指针改为形状区分", night, onNightChange)
            Divider()
            ToggleRow("色觉辅助", "状态语义用蓝/橙替代红/绿", colorAssist, onColorAssistChange)
        }

        Spacer(Modifier.height(10.dp))

        SectionCard(title = "NTP 对时", subtitle = ntpStatus) {
            Text("当前状态：$ntpStatus", color = if (ntpStatus.contains("钟差")) AppOk else AppDim, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            listOf("ntp.aliyun.com", "time.apple.com", "pool.ntp.org", "cn.pool.ntp.org").forEach { srv ->
                Row(
                    Modifier.fillMaxWidth().clickable { onNtpServerChange(srv) }.padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (srv == ntpServer) "●" else "○",
                        color = if (srv == ntpServer) AppAccent else AppDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(srv, color = if (srv == ntpServer) AppText else AppDim, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            var custom by remember { mutableStateOf("") }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.TextField(
                    value = custom,
                    onValueChange = { custom = it },
                    label = { Text("自定义 NTP 地址", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = androidx.compose.material3.TextFieldDefaults.colors(
                        focusedContainerColor = AppCard2,
                        unfocusedContainerColor = AppCard2,
                        focusedTextColor = AppText,
                        unfocusedTextColor = AppText,
                        cursorColor = AppAccent,
                        focusedLabelColor = AppDim,
                        unfocusedLabelColor = AppDim,
                        focusedIndicatorColor = AppAccent,
                        unfocusedIndicatorColor = AppDim.copy(alpha = 0.4f),
                    ),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "使用",
                    color = AppAccent,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { if (custom.isNotBlank()) onNtpServerChange(custom.trim()) },
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().height(42.dp).background(AppCard2, RoundedCornerShape(12.dp))
                    .clickable { onSyncNtp() },
                contentAlignment = Alignment.Center,
            ) { Text("立即对时（NTP）", color = AppText, fontSize = 12.sp) }

            Spacer(Modifier.height(8.dp))
            Divider()
            ToggleRow(
                "GNSS 可信自动对时",
                "打开状态聚合时，若时钟陈旧且 GPS 通过安全闸（授权/GPS 开启/实时 gps 定位 ≤15s/精度 ≤50m/卫星 ≥4/完整性 OK）则自动用 GNSS UTC 对时；不可信一律拒绝",
                autoGnssEnabled,
                onAutoGnssChange,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "GNSS 可信对时（脱网可用，需天空视野）：$gnssStatus",
                color = if (gnssStatus.contains("钟差")) AppOk else AppDim,
                fontSize = 10.sp,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.fillMaxWidth().height(42.dp).background(AppCard2, RoundedCornerShape(12.dp))
                    .clickable { onSyncGnss() },
                contentAlignment = Alignment.Center,
            ) { Text("GNSS 可信对时（手动检测一次）", color = AppText, fontSize = 12.sp) }
            Spacer(Modifier.height(4.dp))
            Text(
                "安全闸：须已授权、系统 GPS 开启、gps 来源实时定位且龄期 ≤15 s、精度 ≤50 m、参与定位卫星 ≥4、GNSS 完整性 level=OK、UTC 合理；网络定位/旧位置/弱信号/跳变一律拒绝。手动检测最多等待约 5 s 的 GPS 实时定位。",
                color = AppDim, fontSize = 9.sp,
            )
        }

        Spacer(Modifier.height(10.dp))

        SectionCard(title = "诊断日志", subtitle = "最近 120 条") {
            Text(
                "记录对时、解算、标定等关键事件，导出为 txt 便于排查。",
                color = AppDim, fontSize = 10.sp,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().height(160.dp).background(AppCard2, RoundedCornerShape(10.dp))
                    .padding(8.dp),
            ) {
                androidx.compose.foundation.text.BasicText(
                    text = logText.ifBlank { "（暂无日志）" },
                    style = androidx.compose.ui.text.TextStyle(color = AppDim, fontSize = 9.sp),
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().height(42.dp).background(AppCard2, RoundedCornerShape(12.dp))
                    .clickable { onExportLog() },
                contentAlignment = Alignment.Center,
            ) { Text("导出日志", color = AppText, fontSize = 12.sp) }
        }

        Spacer(Modifier.height(10.dp))

        SectionCard(title = "标定", subtitle = "IMU 零偏 / 外参 / 星垂") {
            ToggleRow(
                "陀螺尺度",
                "当前 %.4f（由台架搬运自标定回填）".format(gyroScale),
                on = false,
                onToggle = { onGyroScaleReset() },
                actionLabel = "重置 1.0000",
            )
            Divider()
            Text("标定：" + calibSummary, color = AppOk, fontSize = 10.5.sp)
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(AppAccent, RoundedCornerShape(12.dp))
                    .clickable { onOpenCalib() },
                contentAlignment = Alignment.Center,
            ) { Text("打开标定页", color = androidx.compose.ui.graphics.Color(0xFF070B12), fontSize = 12.sp) }
        }

        Spacer(Modifier.height(10.dp))

        SectionCard(title = "陀螺仪测试", subtitle = "守北 / 寻北") {
            Text(
                "两项都是手机陀螺仪的测试功能：守北看短时跟踪漂移，寻北做长时掉头测量。",
                color = AppDim,
                fontSize = 10.5.sp,
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(AppCard2, RoundedCornerShape(12.dp))
                        .clickable { onOpenHold() },
                    contentAlignment = Alignment.Center,
                ) { Text("守北", color = AppText, fontSize = 12.sp) }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .background(AppCard2, RoundedCornerShape(12.dp))
                        .clickable { onOpenNorth() },
                    contentAlignment = Alignment.Center,
                ) { Text("寻北", color = AppText, fontSize = 12.sp) }
            }
        }

        Spacer(Modifier.height(10.dp))

        SectionCard(title = "采集页", subtitle = "完整功能") {
            Text(
                "完整采集页包含预设、HDR、水镜、外参自标定、导出 ZIP 等全部功能；" +
                    "从「星图」页或这里都能进入。",
                color = AppDim,
                fontSize = 10.5.sp,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(AppAccent, RoundedCornerShape(12.dp))
                    .clickable { onOpenCapturePage() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("打开完整采集页", color = androidx.compose.ui.graphics.Color(0xFF070B12), fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(10.dp))

        SectionCard(title = "关于", subtitle = "v$version") {
            Text(
                "星图定北 · 盲对时\nv$version · powered by dsh\n" +
                    "所有采集数据保存在本机；解算不依赖网络。",
                color = AppDim,
                fontSize = 10.5.sp,
            )
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ToggleRow(
    title: String,
    desc: String,
    on: Boolean,
    onToggle: (Boolean) -> Unit,
    actionLabel: String? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onToggle(!on) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = AppText, fontSize = 12.5.sp)
            Spacer(Modifier.height(3.dp))
            Text(desc, color = AppDim, fontSize = 10.sp)
        }
        Spacer(Modifier.width(10.dp))
        if (actionLabel != null) {
            Text(
                actionLabel,
                color = AppAccent,
                fontSize = 11.sp,
                modifier = Modifier
                    .background(AppCard2, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        } else {
            Box(
                Modifier
                    .size(width = 42.dp, height = 24.dp)
                    .background(if (on) AppAccent else AppCard2, RoundedCornerShape(12.dp)),
                contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
            ) {
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(18.dp)
                        .background(if (on) androidx.compose.ui.graphics.Color(0xFF070B12) else AppDim, RoundedCornerShape(9.dp)),
                )
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(AppCard2))
}








