// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.gyroharness.android.FieldSessionController
import com.dsh.gyroharness.field.SessionJointAnalyzer
import java.io.File

/**
 * StarFixScreen 的辅助组件（状态芯片、指针盘、各类弹窗）。
 *
 * 注：2026-12-11 一次误操作截断了 StarFixScreen.kt 的尾部，
 * 这里按会话记录里找回的原始实现重建（NorthDial / StatusChip / 各弹窗），
 * 并保留之后新增的能力（采集包弹层的校时/刷新/导出、深色输入框、参数绿色显示）。
 */

@Composable
internal fun StatusChip(label: String, ok: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .height(38.dp)
            .background(AppCard, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(8.dp)
                    .background(if (ok) AppOk else AppWarn, RoundedCornerShape(4.dp)),
            )
            Spacer(Modifier.width(6.dp))
            Text(label, color = AppText, fontSize = 12.sp)
            Text(" ▾", color = AppDim, fontSize = 11.sp)
        }
    }
}

/** 北向指示盘：蓝针 = 真北，红针 = 磁北（仅参考），中心为机头方向。 */
@Composable
internal fun NorthDial(needleDeg: Double, tiltDeg: Double, magNorthDeg: Double) {
    Canvas(Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy) * 0.92f
        drawCircle(AppCard, radius = r, center = androidx.compose.ui.geometry.Offset(cx, cy))
        drawCircle(
            AppDim.copy(alpha = 0.35f),
            radius = r,
            center = androidx.compose.ui.geometry.Offset(cx, cy),
            style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f),
        )
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            val inner = r * (if (i % 3 == 0) 0.84f else 0.90f)
            drawLine(
                AppDim.copy(alpha = 0.5f),
                androidx.compose.ui.geometry.Offset(
                    cx + (r * kotlin.math.sin(a)).toFloat(),
                    cy - (r * kotlin.math.cos(a)).toFloat(),
                ),
                androidx.compose.ui.geometry.Offset(
                    cx + (inner * kotlin.math.sin(a)).toFloat(),
                    cy - (inner * kotlin.math.cos(a)).toFloat(),
                ),
                strokeWidth = if (i % 3 == 0) 2.5f else 1.2f,
            )
        }
        if (!needleDeg.isNaN()) {
            val a = Math.toRadians(needleDeg)
            val dx = kotlin.math.sin(a).toFloat()
            val dy = -kotlin.math.cos(a).toFloat()
            drawLine(
                Color(0xFF7FB2FF),
                androidx.compose.ui.geometry.Offset(cx - (r * 0.26f * dx), cy - (r * 0.26f * dy)),
                androidx.compose.ui.geometry.Offset(cx + (r * 0.80f * dx), cy + (r * 0.80f * dy)),
                strokeWidth = 7f,
            )
            drawCircle(
                Color(0xFF7FB2FF),
                radius = 9f,
                center = androidx.compose.ui.geometry.Offset(cx + (r * 0.80f * dx), cy + (r * 0.80f * dy)),
            )
        }
        if (!magNorthDeg.isNaN()) {
            val a = Math.toRadians(magNorthDeg)
            val dx = kotlin.math.sin(a).toFloat()
            val dy = -kotlin.math.cos(a).toFloat()
            drawLine(
                AppBad,
                androidx.compose.ui.geometry.Offset(cx - (r * 0.10f * dx), cy - (r * 0.10f * dy)),
                androidx.compose.ui.geometry.Offset(cx + (r * 0.92f * dx), cy + (r * 0.92f * dy)),
                strokeWidth = 4f,
            )
            drawCircle(
                AppBad,
                radius = 6f,
                center = androidx.compose.ui.geometry.Offset(cx + (r * 0.92f * dx), cy + (r * 0.92f * dy)),
            )
        }
        drawCircle(AppText, radius = 6f, center = androidx.compose.ui.geometry.Offset(cx, cy))
        if (!tiltDeg.isNaN() && tiltDeg > 5.0) {
            drawCircle(
                AppWarn.copy(alpha = 0.15f),
                radius = r,
                center = androidx.compose.ui.geometry.Offset(cx, cy),
            )
        }
    }
}

@Composable
private fun InfoDialog(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        androidx.compose.material3.Surface(
            color = AppCard,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(10.dp),
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(title, color = AppAccent, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                content()
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(AppCard2, RoundedCornerShape(12.dp))
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center,
                ) { Text("关闭", color = AppText, fontSize = 14.sp) }
            }
        }
    }
}

@Composable
internal fun PreflightDialog(state: FieldSessionController.State, onClose: () -> Unit) {
    InfoDialog("预检", onClose) {
        val intr = state.intrinsics
        Text("相机", color = AppDim, fontSize = 10.sp)
        Text(state.cameraLine.ifBlank { "未就绪" }, color = AppOk, fontSize = 11.sp)
        Text("状态：${state.cameraStatus}", color = if (state.cameraStatus.contains("预览中")) AppOk else AppWarn, fontSize = 11.sp)
        Text(
            "RAW16：${if (state.rawSupported) "支持" else "不支持"} · 曝光 ${state.exposureRange} · ISO ${state.isoRange}",
            color = AppOk,
            fontSize = 11.sp,
        )
        Text(
            "设备上限：%.1f s / ISO %d".format(state.maxExposureMs / 1000.0, state.maxIso),
            color = AppOk,
            fontSize = 11.sp,
        )
        if (intr != null) {
            Text(
                "内参 fx=%.1f fy=%.1f cx=%.1f cy=%.1f · %dx%d".format(
                    intr.fx, intr.fy, intr.cx, intr.cy, intr.width, intr.height,
                ),
                color = AppOk,
                fontSize = 10.sp,
            )
        }
        Text("外参：${state.extrinsicText}", color = AppOk, fontSize = 11.sp)
        state.clock?.let {
            Text(
                "时钟：不确定度 %.0f ms · 离线 %.1f h · %s".format(
                    it.clockUncertaintyMs, it.offlineHours,
                    if (it.stale) "已过期" else "可用",
                ),
                color = if (it.stale) AppWarn else AppOk,
                fontSize = 10.sp,
            )
        }
        Text("IMU：%.0f Hz".format(state.imuHz), color = AppOk, fontSize = 10.sp)
        if (state.qualities.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("逐帧质量", color = AppDim, fontSize = 10.sp)
            state.qualities.forEach { q ->
                Text(
                    "帧 ${q.index} · 检测 ${q.detections} · 匹配 ${q.matched} · ${q.hint}",
                    color = if (q.solved) AppOk else AppWarn,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

@Composable
internal fun GnssDialog(state: FieldSessionController.State, onUseLocation: () -> Unit, onClose: () -> Unit) {
    InfoDialog("GNSS 真值", onClose) {
        Text("权限", color = AppDim, fontSize = 10.sp)
        Text(state.gnssPermission, color = AppOk, fontSize = 11.sp)
        Text("定位开关：${if (state.gnssProviderEnabled) "已开" else "已关"}", color = AppOk, fontSize = 11.sp)
        Text("卫星数", color = AppDim, fontSize = 10.sp)
        Text("${state.gnssSatellites}", color = AppOk, fontSize = 11.sp)
        Text("最近定位", color = AppDim, fontSize = 10.sp)
        Text(state.gnssLastFixText, color = AppOk, fontSize = 11.sp)
        Text(
            if (state.gnssReady) "✓ 可用于真值比对" else "✗ 未就绪（室内/无信号时可忽略）",
            color = if (state.gnssReady) AppOk else AppWarn,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(AppCard2, RoundedCornerShape(12.dp))
                .clickable { onUseLocation() },
            contentAlignment = Alignment.Center,
        ) { Text("用当前位置填经纬", color = AppAccent, fontSize = 13.sp) }
    }
}

@Composable
internal fun CalibDialog(
    state: FieldSessionController.State,
    calibSummary: String,
    onCalibShot: () -> Unit,
    onCalibCancel: () -> Unit,
    onClose: () -> Unit,
) {
    InfoDialog("标定", onClose) {
        Text("外参", color = AppDim, fontSize = 10.sp)
        Text(state.extrinsicText, color = AppOk, fontSize = 11.sp)
        Text("场内标定", color = AppDim, fontSize = 10.sp)
        Text(calibSummary, color = AppOk, fontSize = 11.sp)
        if (state.manualCalib) {
            Text("手动标定：${state.calibShot}/${state.calibTotal} 帧", color = AppWarn, fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "零偏/外参/星垂来自场内标定文件（外部目录优先）；重新标定请到「设置 → 标定」。",
            color = AppDim,
            fontSize = 9.sp,
        )
    }
}

@Composable
internal fun SunConfirmDialog(onConfirm: () -> Unit, onClose: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        androidx.compose.material3.Surface(
            color = AppCard,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(10.dp),
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("拍太阳：先确认装了 ND 滤镜", color = AppWarn, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    "对准太阳瞬间强光会烧 CMOS。请确认：\n" +
                        "· 镜头前已装月亮/太阳滤镜（ND≥16 或巴德膜）\n" +
                        "· 曝光限制 ≤8 ms、ISO ≤200（已在后台硬限制）\n" +
                        "· 不要用肉眼通过取景器直看太阳",
                    color = AppText,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .background(AppCard2, RoundedCornerShape(12.dp))
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center,
                    ) { Text("取消", color = AppText, fontSize = 14.sp) }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .background(AppAccent, RoundedCornerShape(12.dp))
                            .clickable { onConfirm() },
                        contentAlignment = Alignment.Center,
                    ) { Text("已装滤镜，继续", color = Color(0xFF070B12), fontSize = 14.sp) }
                }
            }
        }
    }
}

/** 采集包与解算全屏弹窗：按类型多选筛选（并列图标、可多重勾选），勾选后单包解算或联解。 */
@Composable
internal fun BundleSheet(
    bundles: List<File>,
    selected: Set<String>,
    jointText: String?,
    onToggle: (String) -> Unit,
    onSolve: () -> Unit,
    onRefresh: () -> Unit,
    rows: List<Triple<String, Double, Double>>,
    ntpText: String?,
    onSyncNtp: () -> Unit,
    onExport: () -> Unit,
    onClose: () -> Unit,
) {
    var selectedKinds by remember { mutableStateOf(PACKAGE_TYPE_KEYS) }
    val filtered = bundles.filter { SessionJointAnalyzer.kindOf(it) in selectedKinds }
    val hiddenSelected = bundles.count { it.name in selected && SessionJointAnalyzer.kindOf(it) !in selectedKinds }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onClose,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(AppBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("采集包与解算", color = AppText, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(8.dp))
                Text(
                    "${filtered.size}/${bundles.size} 个 · 已选 ${selected.size}" +
                        if (hiddenSelected > 0) "（筛选外 $hiddenSelected）" else "",
                    color = if (hiddenSelected > 0) AppWarn else AppDim,
                    fontSize = 10.sp,
                )
                Spacer(Modifier.weight(1f))
                Text("校时", color = AppAccent, fontSize = 12.sp, modifier = Modifier.clickable { onSyncNtp() }.padding(6.dp))
                Text("刷新", color = AppAccent, fontSize = 12.sp, modifier = Modifier.clickable { onRefresh() }.padding(6.dp))
                Text("关闭", color = AppDim, fontSize = 12.sp, modifier = Modifier.clickable { onClose() }.padding(6.dp))
            }
            ntpText?.let {
                Spacer(Modifier.height(2.dp))
                Text(it, color = if (it.contains("钟差")) AppOk else AppDim, fontSize = 10.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text("数据包类型（可多选）", color = AppDim, fontSize = 10.sp)
            Spacer(Modifier.height(4.dp))
            PackageTypeFilterRow(
                selected = selectedKinds,
                onToggle = { k -> selectedKinds = if (k in selectedKinds) selectedKinds - k else selectedKinds + k },
                onSelectAll = { selectedKinds = PACKAGE_TYPE_KEYS },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("点击采集包勾选/取消；多个星光或日月包可联解", color = AppDim, fontSize = 9.sp, modifier = Modifier.weight(1f))
                if (selected.isNotEmpty()) {
                    Text("清空已选", color = AppWarn, fontSize = 10.sp, modifier = Modifier.clickable {
                        selected.forEach { onToggle(it) }
                    }.padding(horizontal = 4.dp, vertical = 4.dp))
                }
            }
            Spacer(Modifier.height(2.dp))
            when {
                bundles.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("还没有采集包；先到采集页拍照，或点上方「刷新」", color = AppDim, fontSize = 12.sp)
                }
                selectedKinds.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("请至少勾选一种数据包类型（点上方「全选」可恢复全部）", color = AppWarn, fontSize = 12.sp)
                }
                filtered.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("当前类型筛选下没有采集包；可勾选其它类型或点「全选」", color = AppDim, fontSize = 12.sp)
                }
                else -> Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    filtered.forEach { f ->
                        val name = f.name
                        val kind = SessionJointAnalyzer.kindOf(f)
                        val opt = PACKAGE_TYPE_OPTIONS.firstOrNull { it.key == kind }
                        val kindLabel = opt?.label ?: "其它"
                        val kindColor = opt?.color ?: AppDim
                        val picked = selected.contains(name)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(name) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(19.dp)
                                    .background(
                                        if (picked) AppAccent else Color.Transparent,
                                        RoundedCornerShape(4.dp),
                                    )
                                    .border(1.dp, if (picked) AppAccent else AppDim, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (picked) Text("✓", color = Color(0xFF070B12), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(9.dp))
                            Text(
                                kindLabel,
                                color = kindColor,
                                fontSize = 10.sp,
                                modifier = Modifier
                                    .background(AppCard2, RoundedCornerShape(5.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                name.removePrefix("sun-").removePrefix("moon-").removePrefix("star-")
                                    .removePrefix("ext-cam0-session-")
                                    .removeSuffix(".zip").takeLast(30),
                                color = if (picked) AppText else AppDim,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            if (jointText != null) {
                Spacer(Modifier.height(6.dp))
                Text(jointText, color = AppAccent, fontSize = 10.sp)
            }
            if (rows.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Column(Modifier.fillMaxWidth().heightIn(max = 100.dp).verticalScroll(rememberScrollState())) {
                    rows.forEach { (nm, north, dt) ->
                        Text(
                            "• ${nm.takeLast(28)}  真北 %.2f°  δt %+.1f s".format(north, dt),
                            color = AppDim, fontSize = 9.sp,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(if (selected.isNotEmpty()) AppAccent else AppCard2, RoundedCornerShape(12.dp))
                        .clickable { if (selected.isNotEmpty()) onSolve() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (selected.size > 1) "联解选中（${selected.size}）" else "解算选中",
                        color = if (selected.isNotEmpty()) Color(0xFF070B12) else AppDim,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (rows.isNotEmpty()) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .height(48.dp)
                            .background(AppCard2, RoundedCornerShape(12.dp))
                            .clickable { onExport() }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("导出报告", color = AppAccent, fontSize = 12.sp) }
                }
            }
        }
    }
}

/** 站点手动输入：六位小数。 */
@Composable
internal fun StationDialog(
    lat: Double,
    lon: Double,
    onConfirm: (Double, Double) -> Unit,
    onClose: () -> Unit,
) {
    var latText by remember { mutableStateOf("%.6f".format(lat)) }
    var lonText by remember { mutableStateOf("%.6f".format(lon)) }
    val la = latText.trim().toDoubleOrNull()
    val lo = lonText.trim().toDoubleOrNull()
    val laOk = la != null && la >= -90.0 && la <= 90.0
    val loOk = lo != null && lo >= -180.0 && lo <= 180.0
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Card(
            Modifier.fillMaxWidth().padding(18.dp),
            colors = CardDefaults.cardColors(containerColor = AppCard),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("手动输入站点", color = AppText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text("纬度 -90…90，经度 -180…180，六位小数", color = AppDim, fontSize = 10.sp)
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("纬度", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkField(),
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = lonText,
                    onValueChange = { lonText = it },
                    label = { Text("经度", fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = darkField(),
                )
                if (!laOk || !loOk) {
                    Spacer(Modifier.height(6.dp))
                    Text("坐标超出范围", color = AppWarn, fontSize = 10.sp)
                } else {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "纬度 %.6f · 经度 %.6f".format(la, lo),
                        color = AppOk, fontSize = 10.sp,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(42.dp)
                            .background(AppCard2, RoundedCornerShape(12.dp))
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center,
                    ) { Text("取消", color = AppDim, fontSize = 12.sp) }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(42.dp)
                            .background(if (laOk && loOk) AppAccent else AppCard2, RoundedCornerShape(12.dp))
                            .clickable { if (laOk && loOk) onConfirm(la as Double, lo as Double) },
                        contentAlignment = Alignment.Center,
                    ) { Text("确定", color = if (laOk && loOk) Color(0xFF070B12) else AppDim, fontSize = 12.sp) }
                }
            }
        }
    }
}

@Composable
private fun darkField() = androidx.compose.material3.TextFieldDefaults.colors(
    focusedContainerColor = AppCard2,
    unfocusedContainerColor = AppCard2,
    focusedTextColor = AppText,
    unfocusedTextColor = AppText,
    cursorColor = AppAccent,
    focusedLabelColor = AppDim,
    unfocusedLabelColor = AppDim,
)

@Composable
internal fun StarPreviewTuningDialog(
    state: FieldSessionController.State,
    controller: FieldSessionController,
    onClose: () -> Unit,
) {
    InfoDialog("预览调整", onClose) {
        Text("当前模式", color = AppDim, fontSize = 10.sp)
        Text(
            when (state.previewMode) {
                3 -> "月亮"
                4 -> "太阳"
                5 -> "白天月亮"
                1 -> "找星"
                else -> "自动"
            },
            color = AppOk, fontSize = 11.sp,
        )
        Text("实际下发", color = AppDim, fontSize = 10.sp)
        Text("曝光 ${state.docExpMs} ms · ISO ${state.docIso}", color = AppOk, fontSize = 11.sp)
        Text("自动曝光：${if (state.autoExposure) "开" else "关"}", color = AppOk, fontSize = 11.sp)
        Text("相机状态", color = AppDim, fontSize = 10.sp)
        Text(state.cameraStatus, color = if (state.cameraStatus.contains("预览中")) AppOk else AppWarn, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            "更多预设（找星/跟随/月亮/太阳/白天月亮、放大 1–4×）在「相机参数」卡片里直接点。",
            color = AppDim,
            fontSize = 9.sp,
        )
    }
}

/** 手动添加常用站点：名称 + 纬度 + 经度（度）。坐标以当前站点预填，可改。 */
@Composable
internal fun SiteAddDialog(
    lat: Double,
    lon: Double,
    onConfirm: (String, Double, Double) -> Unit,
    onClose: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf(if (lat.isFinite()) "%.6f".format(lat) else "") }
    var lonText by remember { mutableStateOf(if (lon.isFinite()) "%.6f".format(lon) else "") }
    val la = latText.trim().toDoubleOrNull()
    val lo = lonText.trim().toDoubleOrNull()
    val laOk = la != null && la >= -90.0 && la <= 90.0
    val loOk = lo != null && lo >= -180.0 && lo <= 180.0
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Card(
            Modifier.fillMaxWidth().padding(18.dp),
            colors = CardDefaults.cardColors(containerColor = AppCard),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("添加常用站点", color = AppText, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "名称自定义；纬度 -90…90，经度 -180…180。也可导入文本：每行「名称,纬度,经度」。",
                    color = AppDim, fontSize = 10.sp,
                )
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("名称（如 示例站点）", fontSize = 11.sp) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), colors = darkField(),
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = latText, onValueChange = { latText = it },
                    label = { Text("纬度", fontSize = 11.sp) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(), colors = darkField(),
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = lonText, onValueChange = { lonText = it },
                    label = { Text("经度", fontSize = 11.sp) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(), colors = darkField(),
                )
                if (!laOk || !loOk) {
                    Spacer(Modifier.height(6.dp))
                    Text("坐标超出范围", color = AppWarn, fontSize = 10.sp)
                } else {
                    Spacer(Modifier.height(6.dp))
                    Text("站点：%s（%.6f, %.6f）".format(name.trim().ifBlank { "未命名站点" }, la!!, lo!!), color = AppOk, fontSize = 10.sp)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.weight(1f).height(42.dp).background(AppCard2, RoundedCornerShape(12.dp)).clickable { onClose() },
                        contentAlignment = Alignment.Center,
                    ) { Text("取消", color = AppDim, fontSize = 12.sp) }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.weight(1f).height(42.dp)
                            .background(if (laOk && loOk) AppAccent else AppCard2, RoundedCornerShape(12.dp))
                            .clickable { if (laOk && loOk) onConfirm(name.trim(), la!!, lo!!) },
                        contentAlignment = Alignment.Center,
                    ) { Text("保存", color = if (laOk && loOk) Color(0xFF070B12) else AppDim, fontSize = 12.sp) }
                }
            }
        }
    }
}
