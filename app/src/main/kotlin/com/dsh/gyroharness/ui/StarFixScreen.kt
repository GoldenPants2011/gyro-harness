// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.dsh.gyroharness.android.FieldSessionController
import com.dsh.gyroharness.field.SiteEntry
import com.dsh.gyroharness.harness.StarFix
import kotlin.math.abs

/**
 * 星图定北：**复用采集页的控制器**（相机生命周期、预览增强、稳定度、逐帧质量、GNSS/时钟），
 * 但界面保持精简——一次拍摄直接出"真北 + 盲对时"。
 *
 * 这样采集页已经踩过的坑（预览时序、采集后卡帧、曝光夹取、晃动判定、参数预设…）
 * 都不用再踩一遍；同时又能验证这套逻辑能不能独立移植。
 */
@Composable
fun StarFixScreen(
    state: FieldSessionController.State,
    controller: FieldSessionController,
    exposureNs: Long,
    iso: Int,
    latDeg: Double,
    lonDeg: Double,
    onLatLonChange: (Double, Double) -> Unit,
    hasCamera: Boolean,
    hasLocation: Boolean,
    onRequestPerms: () -> Unit,
    onUseLocation: () -> Unit,
    solving: Boolean,
    result: StarFix.Result?,
    error: String?,
    onPreview: (TextureView) -> Unit,
    onExposureIso: (Long, Int) -> Unit,
    autoExposure: Boolean,
    onAutoExposure: () -> Unit,
    onMode: (Int) -> Unit,
    onZoom: (Int) -> Unit,
    onShoot: () -> Unit,
    onCancel: () -> Unit,
    onStartNorth: () -> Unit,
    onOpenCapturePage: () -> Unit,
    onSolveLatestBundle: () -> Unit,
    bortle: Int,
    northHold: com.dsh.gyroharness.harness.HoldSession,
    northUntilMs: Long,
    calibSummary: String,
    onCalibShot: () -> Unit,
    onCalibCancel: () -> Unit,
    onSendToHold: () -> Unit,
    onLeave: () -> Unit,
    jointText: String?,
    bundles: List<java.io.File>,
    selectedBundles: Set<String>,
    onRefreshBundles: () -> Unit,
    onToggleBundle: (String) -> Unit,
    onSolveSelected: () -> Unit,
    onClearResult: () -> Unit,
    /** 解算所用采集距现在的分钟数；<0 表示无结果。>5 视为方位已退化。 */
    resultAgeMin: Double = -1.0,
    /** 人类可读的采集时距，如「4.1 天前」。 */
    resultAgeText: String = "—",
    jointRows: List<Triple<String, Double, Double>>,
    onExportReport: () -> Unit,
    ntpText: String?,
    onSyncNtp: () -> Unit,
    onSolveJoint: () -> Unit,
    onOpenHold: () -> Unit,
    onOpenNorth: () -> Unit,
    onBackBench: () -> Unit,
    /** 参考 GNSS 站点解算值（包内可信 GPS 真值时有效）；null=没有可信真值。 */
    refResult: StarFix.Result? = null,
    refLatDeg: Double = Double.NaN,
    refLonDeg: Double = Double.NaN,
    /** 常用站点列表（持久化在 Activity/SiteStore）。 */
    sites: List<SiteEntry> = emptyList(),
    onSelectSite: (SiteEntry) -> Unit = {},
    onAddSite: (String, Double, Double) -> Unit = { _, _, _ -> },
    onDeleteSite: (SiteEntry) -> Unit = {},
    onImportSites: (String) -> Unit = {},
    onOpenZenith: () -> Unit = {},
    /** 从状态聚合「看会话」进入时自动打开「采集包与解算」全屏弹窗。 */
    openBundleSheetOnEnter: Boolean = false,
    onBundleSheetRequestHandled: () -> Unit = {},
) {
    var showTuning by remember { mutableStateOf(false) }
    var showSiteAdd by remember { mutableStateOf(false) }
    val siteContext = LocalContext.current
    // 从文件导入常用站点：系统文件选择器（文本/JSON 均可），读取后交给 Activity 解析合并
    val siteImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                siteContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) onImportSites(text)
        }
    }
    // 北向指示：50 ms 刷新，60 s 有效
    var nowTick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(northUntilMs) {
        while (northUntilMs > 0L && System.currentTimeMillis() < northUntilMs + 5_000L) {
            nowTick = System.currentTimeMillis()
            kotlinx.coroutines.delay(50)
        }
    }
    // 太阳模式：没检测到日面就不让拍（强光风险 + 解不了）
    // 用状态字段，不用字符串匹配：状态行文案会变，匹配会让按钮反复跳
    val sunNoDisk = state.previewMode == 4 && !state.diskDetected
    val fixedMode = state.previewMode >= 3
    val northRemainMs = (northUntilMs - nowTick).coerceAtLeast(0L)
    val northActive = northUntilMs > 0L && northRemainMs > 0L
    var sheet by remember { mutableStateOf<String?>(null) }
    var showSunConfirm by remember { mutableStateOf(false) }
    var showStation by remember { mutableStateOf(false) }
    var showBundles by remember { mutableStateOf(false) }
    LaunchedEffect(openBundleSheetOnEnter) {
        if (openBundleSheetOnEnter) {
            showBundles = true
            onBundleSheetRequestHandled()
        }
    }
    LaunchedEffect(showBundles) {
        while (showBundles) {
            onRefreshBundles()
            kotlinx.coroutines.delay(1000)
        }
    }
    // 离开「星图」页时丢弃预览引用并关闭控制器：
    // 否则带着已销毁的 TextureView 回来，会在死 surface 上建会话 → 预览黑屏。
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onLeave() }
    }
    val capturing = state.phase == "CAPTURING" || state.phase == "OPENING" || state.phase == "WAITING_GNSS"

    Column(
        Modifier
            .fillMaxSize()
            .background(AppBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(1.dp))
            Spacer(Modifier.weight(1f))
            Text("星图定北", color = AppText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    solving -> "解算中…"
                    capturing -> state.phase
                    else -> "就绪"
                },
                color = if (solving || capturing) AppWarn else AppDim,
                fontSize = 12.sp,
            )
        }

        Spacer(Modifier.height(10.dp))
        // 预检 / GNSS 真值 / 标定：与采集页同样的三个入口
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            StatusChip("预检", ok = state.preflightDone && state.cameraLine.isNotBlank()) {
                sheet = "预检"
            }
            Spacer(Modifier.width(8.dp))
            StatusChip("GNSS 真值", ok = state.gnssReady) { sheet = "GNSS 真值" }
            Spacer(Modifier.width(8.dp))
            StatusChip("标定", ok = !state.extrinsicText.contains("未标定")) { sheet = "标定" }
            Spacer(Modifier.width(8.dp))
            StatusChip("天顶误差示意", ok = true) { onOpenZenith() }
        }


        if (!hasCamera || !hasLocation) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        if (!hasCamera) "需要相机权限" else "定位权限未授予",
                        color = AppWarn,
                        fontSize = 13.sp,
                    )
                    Text(
                        "相机：拍摄星图；定位：自动填经纬（只影响时间，不影响方向）。",
                        color = AppDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(AppCard2, RoundedCornerShape(12.dp))
                            .clickable { onRequestPerms() },
                        contentAlignment = Alignment.Center,
                    ) { Text("授予权限", color = AppAccent, fontSize = 14.sp) }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(10.dp))
        if (calibSummary.contains("外参未加载")) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppWarn.copy(alpha = 0.12f))) {
                Column(Modifier.padding(10.dp)) {
                    Text("未加载相机 ↔ IMU 外参", color = AppWarn, fontSize = 11.sp)
                    Text(
                        "外参缺失会让天顶方向偏约 4°，真北和盲对时都会被拉偏。请到「设置 → 标定」完成 8 帧外参标定。",
                        color = AppDim, fontSize = 10.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        SectionCard(
            title = "站点与对准",
            subtitle = "%.3f° / %.3f°".format(latDeg, lonDeg),
            defaultExpanded = true,
        ) {
        // ---------------- 站点 ----------------
        val siteOk = latDeg.isFinite() && lonDeg.isFinite() && !(latDeg == 0.0 && lonDeg == 0.0)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
            Column(Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("站点（经度决定时间；纬度用于自检）", color = AppDim, fontSize = 10.sp)
                        Text(
                            "纬度 %+.6f°   经度 %+.6f°".format(latDeg, lonDeg),
                            color = if (siteOk) AppText else AppWarn,
                            fontSize = 12.sp,
                        )
                    }
                    Box(
                        Modifier
                            .height(30.dp)
                            .background(AppCard2, RoundedCornerShape(8.dp))
                            .clickable { showStation = true }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("手动输入", color = AppAccent, fontSize = 11.sp) }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .height(30.dp)
                            .background(AppCard2, RoundedCornerShape(8.dp))
                            .clickable { onUseLocation() }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("用当前位置", color = if (hasLocation) AppAccent else AppDim, fontSize = 11.sp) }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // ---------------- 常用站点列表（手动添加 / 文件导入） ----------------
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
            Column(Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("常用站点（${sites.size}）", color = AppDim, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    SiteMiniBtn("＋ 添加") { showSiteAdd = true }
                    Spacer(Modifier.width(6.dp))
                    SiteMiniBtn("导入文件") {
                        runCatching { siteImportLauncher.launch(arrayOf("*/*")) }
                    }
                }
                if (sites.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "还没有常用站点：点「＋ 添加」手动输入，或点「导入文件」选择文本文件（每行「名称,纬度,经度」）或 JSON。",
                        color = AppDim, fontSize = 9.sp, lineHeight = 13.sp,
                    )
                } else {
                    sites.forEach { s ->
                        val current = abs(s.latDeg - latDeg) < 1e-6 && abs(s.lonDeg - lonDeg) < 1e-6
                        Row(
                            Modifier.fillMaxWidth().clickable { onSelectSite(s) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (current) "● " else "○ ", color = if (current) AppOk else AppDim, fontSize = 10.sp)
                            Text(s.name, color = if (current) AppOk else AppText, fontSize = 11.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "%.4f°, %.4f°".format(s.latDeg, s.lonDeg),
                                color = AppDim, fontSize = 9.sp, fontFamily = FontFamily.Monospace,
                            )
                            Spacer(Modifier.weight(1f))
                            Text("删除", color = AppWarn, fontSize = 9.sp,
                                modifier = Modifier.clickable { onDeleteSite(s) })
                        }
                    }
                    Text("点站点即切换为当前站点；列表保存在本机 files/sites.json，也可导出为文本备份。", color = AppDim, fontSize = 9.sp)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // ---------------- 对准辅助：实时响应系统 GPS 状态（关闭/不可用/等待/实时定位） ----------------
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
            Column(Modifier.padding(10.dp)) {
                Text("对准辅助", color = AppDim, fontSize = 10.sp)
                val gpsFallback = when {
                    !state.aimGpsOn -> "系统 GPS：已关闭（或不可用）"
                    !state.aimGpsUsable -> "系统 GPS：已开启 · 定位权限未授予（不可用）"
                    state.aimGpsReady -> "系统 GPS：已开启 · 实时定位"
                    else -> "系统 GPS：已开启 · 等待卫星定位…"
                }
                val gpsText = state.aimGpsStatus.ifBlank { gpsFallback }
                val gpsColor = when {
                    state.aimGpsReady -> AppOk
                    state.aimGpsOn && state.aimGpsUsable -> AppWarn
                    else -> AppBad
                }
                Text(gpsText, color = gpsColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                val hdg = state.headingDeg
                val hdgText = if (hdg.isNaN()) "机头方位 —" else "机头方位 %.0f°".format(hdg)
                val pitch = state.cameraPitchDeg
                val pitchText = if (pitch.isNaN()) "俯仰 —" else "俯仰 %+.0f°".format(pitch)
                Text("$hdgText · $pitchText", color = AppText, fontSize = 11.sp)
                if (state.aimNote.isNotBlank()) {
                    Text(
                        state.aimNote,
                        color = if (state.aimGpsOn && state.aimGpsUsable) AppDim else AppWarn,
                        fontSize = 9.sp,
                        lineHeight = 12.sp,
                    )
                }
                // 关闭/不可用时仍然显示不依赖 GPS 的天体相互角距；方位/高度参考仅在 GPS 开启可用时显示。
                state.aimPairs.forEach { Text("★ $it", color = AppOk, fontSize = 11.sp) }
                if (state.aimGpsOn && state.aimGpsUsable) {
                    state.aimBodies.forEach { Text("· $it", color = AppDim, fontSize = 10.sp) }
                }
                val intr = state.intrinsics
                val res = Regex("active=([0-9]+)[^0-9]+([0-9]+)").find(state.cameraLine)
                val w = res?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                val h = res?.groupValues?.getOrNull(2)?.toDoubleOrNull()
                if (!pitch.isNaN() && intr != null && w != null && h != null) {
                    val hFov = 2 * Math.toDegrees(kotlin.math.atan(w / (2 * intr.fx)))
                    val vFov = 2 * Math.toDegrees(kotlin.math.atan(h / (2 * intr.fy)))
                    if (pitch < -2.0) {
                        Text("俯仰在地平面之下：看不到星", color = AppDim, fontSize = 10.sp)
                    } else {
                        Text(
                            "视场 %.0f°×%.0f° · 可见星预期（当前朝向）".format(hFov, vFov),
                            color = AppDim, fontSize = 10.sp,
                        )
                        Column(Modifier.fillMaxWidth()) {
                            listOf(3, 5, 7, 8).forEach { b ->
                                val n = AimStars.visibleStars(hFov, vFov, pitch, b)
                                Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                                    Text(
                                        "Bortle %d（%.1f 等）".format(b, AimStars.limitingMag(b)),
                                        color = AppDim, fontSize = 10.sp,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        if (n <= 0) "—" else "约 %d 颗".format(n),
                                        color = if (n > 150) AppOk else AppText, fontSize = 10.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))


        }
        // ---------------- 预览（增强图 + 状态叠加）----------------
        Box(
            Modifier
                .fillMaxWidth()
                .height(230.dp)
                .background(AppCard2, RoundedCornerShape(12.dp)),
        ) {
            // key(previewEpoch)：采集后控制器会关相机并递增 epoch，必须重建 TextureView 才能修"卡帧"
            key(state.previewEpoch) {
                AndroidView(
                    factory = { ctx -> TextureView(ctx).also { onPreview(it) } },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            val bmp = state.previewBitmap
            if (bmp != null) {
                val img = remember(bmp) { bmp.asImageBitmap() }
                Canvas(Modifier.matchParentSize()) {
                    val s = maxOf(size.width / img.width, size.height / img.height)
                    val dw = img.width * s
                    val dh = img.height * s
                    clipRect(0f, 0f, size.width, size.height) {
                        drawImage(
                            image = img,
                            dstOffset = IntOffset(
                                ((size.width - dw) / 2f).toInt(),
                                ((size.height - dh) / 2f).toInt(),
                            ),
                            dstSize = IntSize(dw.toInt(), dh.toInt()),
                            filterQuality = FilterQuality.Low,
                        )
                    }
                }
            }
            // 寻星标记（采集页同款）：绿圈=星、黄圈=日/月圆面；随旋转与放大
            val marks = state.previewMarks + state.mirrorMarks
            if (marks.isNotEmpty()) {
                Canvas(Modifier.matchParentSize()) {
                    val zoom = state.previewZoom.coerceAtLeast(1).toFloat()
                    val labelPaint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textSize = 26f
                        color = android.graphics.Color.rgb(120, 230, 145)
                    }
                    fun rotNorm(nx: Float, ny: Float): Pair<Float, Float> =
                        when (state.previewRotationDeg) {
                            90 -> (1f - ny) to nx
                            180 -> (1f - nx) to (1f - ny)
                            270 -> ny to (1f - nx)
                            else -> nx to ny
                        }
                    for (m in marks) {
                        val zx = if (zoom > 1f) (m.nx - 0.5f) * zoom + 0.5f else m.nx
                        val zy = if (zoom > 1f) (m.ny - 0.5f) * zoom + 0.5f else m.ny
                        if (zoom > 1f && (zx < 0f || zx > 1f || zy < 0f || zy > 1f)) continue
                        val (rx, ry) = rotNorm(zx, zy)
                        val x = rx * size.width
                        val y = ry * size.height
                        if (m.isDisk) {
                            drawCircle(
                                Color(0xFFFFC24B),
                                radius = (m.radiusN * size.width * zoom).coerceAtLeast(6f),
                                center = androidx.compose.ui.geometry.Offset(x, y),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f),
                            )
                            labelPaint.color = android.graphics.Color.rgb(255, 194, 75)
                        } else {
                            drawCircle(
                                Color(0xFF57D39B),
                                radius = 14f,
                                center = androidx.compose.ui.geometry.Offset(x, y),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5f),
                            )
                            drawCircle(
                                Color(0xFF57D39B),
                                radius = 2.5f,
                                center = androidx.compose.ui.geometry.Offset(x, y),
                            )
                            labelPaint.color = android.graphics.Color.rgb(87, 211, 155)
                        }
                        drawIntoCanvas { c ->
                            c.nativeCanvas.drawText(m.label, x + 16f, y - 16f, labelPaint)
                        }
                    }
                }
            }
            Column(Modifier.padding(8.dp)) {
                Text(state.cameraStatus, color = AppOk, fontSize = 10.sp)
                // 固定模式显示"拍摄将用"的实际参数（=预览自适应值），避免和顶部模式行冲突
                val capExpNs = if (fixedMode && state.docExpMs > 0) {
                    (state.docExpMs * 1_000_000).toLong()
                } else {
                    exposureNs
                }
                val capIso = if (fixedMode && state.docIso > 0) state.docIso else iso
                Text(
                    "拍摄 %s · ISO %d".format(exposureLabel(capExpNs), capIso),
                    color = AppText,
                    fontSize = 10.sp,
                )
                Text(
                    state.shakeText,
                    color = when (state.shakeLevel) {
                        0 -> AppOk
                        1 -> AppWarn
                        else -> AppBad
                    },
                    fontSize = 10.sp,
                )
                if (state.previewMarks.isNotEmpty()) {
                    Text("识别框 ${state.previewMarks.size}", color = AppOk, fontSize = 10.sp)
                }
                if (!state.message.isBlank()) {
                    Text(state.message, color = AppWarn, fontSize = 9.sp)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // ---------------- 结果 ----------------
        val utc = result?.utcMillis
        if (result != null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("机头真北方位 · 使用当前站点", color = AppDim, fontSize = 10.sp)
                        Spacer(Modifier.weight(1f))
                        Text("清除结果", color = AppWarn, fontSize = 10.sp, modifier = Modifier.clickable { onClearResult() })
                    }
                    if (resultAgeMin > 5.0) {
                        Text(
                            "⚠ 方位已退化：这是 $resultAgeText 的采集，方位不可用，仅时间可参考",
                            color = AppWarn, fontSize = 10.sp,
                        )
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "%.2f°".format(result.northAzDeg),
                            color = AppAccent,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(" ±%.2f°".format(result.sigmaAzDeg), color = AppDim, fontSize = 12.sp)
                    }
                    if (utc != null) {
                        val zLocal = java.time.ZoneId.systemDefault()
                        val local = java.time.Instant.ofEpochMilli(utc).atZone(zLocal).toLocalDateTime()
                        val utcLdt = java.time.Instant.ofEpochMilli(utc)
                            .atZone(java.time.ZoneOffset.UTC).toLocalDateTime()
                        Text(
                            "盲对时 " + local.toString().replace('T', ' ') + "（本地）",
                            color = AppOk,
                            fontSize = 15.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            "= " + utcLdt.toString().replace('T', ' ') + " UTC",
                            color = AppDim,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        val off = (result.offsetMs ?: 0L) / 1000.0
                        // 本机时间对照：与解算时间同字号，方便直接对比
                        val phoneMs = utc - (result.offsetMs ?: 0L)
                        val phoneLocal = java.time.Instant.ofEpochMilli(phoneMs).atZone(zLocal).toLocalDateTime()
                        val phoneUtc = java.time.Instant.ofEpochMilli(phoneMs)
                            .atZone(java.time.ZoneOffset.UTC).toLocalDateTime()
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "本机时间 " + phoneLocal.toString().replace('T', ' ') + "（本地）",
                            color = AppWarn,
                            fontSize = 15.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            "= " + phoneUtc.toString().replace('T', ' ') + " UTC",
                            color = AppWarn.copy(alpha = 0.75f),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            when {
                                abs(off) < 1.0 -> "手机钟与 UTC 一致（%.2f s）".format(off)
                                off > 0 -> "手机钟比 UTC 慢 %.1f s".format(off)
                                else -> "手机钟比 UTC 快 %.1f s".format(-off)
                            },
                            color = if (abs(off) < 5) AppOk else AppWarn,
                            fontSize = 11.sp,
                        )
                    } else {
                        Text("未解析时间（需要经度）", color = AppWarn, fontSize = 11.sp)
                    }
                    Text(
                        "匹配 %d 颗 · rms %.0f″ · 天顶赤纬差 %s".format(
                            result.matched, result.rmsArcsec,
                            if (result.zenithDecErrDeg.isNaN()) "—" else "%+.2f°".format(result.zenithDecErrDeg),
                        ),
                        color = AppDim,
                        fontSize = 10.sp,
                    )
                    if (!result.zenithDecErrDeg.isNaN() && abs(result.zenithDecErrDeg) > 0.5) {
                        Text("⚠ 天顶赤纬与纬度差太大：标定或外参可疑", color = AppBad, fontSize = 10.sp)
                    }
                    result.notes.forEach { Text(it, color = AppDim, fontSize = 9.sp) }
                    // ---- 解算站点对照：使用当前站点 vs 参考 GNSS（包内可信 GPS 真值）----
                    if (refResult != null && refLatDeg.isFinite() && refLonDeg.isFinite()) {
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(AppDim.copy(alpha = 0.25f)))
                        Spacer(Modifier.height(6.dp))
                        Text("解算站点对照（同一帧、同一标定，只换站点坐标）", color = AppDim, fontSize = 10.sp)
                        Text("● 使用当前站点  %.6f, %.6f".format(latDeg, lonDeg), color = AppText, fontSize = 10.sp)
                        Text(
                            "   真北 %.2f° ± %.2f° · UTC %s".format(result.northAzDeg, result.sigmaAzDeg, fmtUtcMinute(result.utcMillis)),
                            color = AppOk, fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                        )
                        Text("◆ 参考 GNSS 站点  %.6f, %.6f".format(refLatDeg, refLonDeg), color = AppText, fontSize = 10.sp)
                        Text(
                            "   真北 %.2f° ± %.2f° · UTC %s".format(refResult.northAzDeg, refResult.sigmaAzDeg, fmtUtcMinute(refResult.utcMillis)),
                            color = AppOk, fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                        )
                        val dUtc = if (result.utcMillis != null && refResult.utcMillis != null) {
                            (result.utcMillis - refResult.utcMillis) / 1000.0
                        } else null
                        val dAz = result.northAzDeg - refResult.northAzDeg
                        Text(
                            "   当前站点 − 参考 GNSS：Δ真北 %+.2f°".format(dAz) +
                                if (dUtc != null) "，ΔUTC %+.2f s".format(dUtc) else "",
                            color = AppDim, fontSize = 9.sp,
                        )
                        Text("   参考 GNSS = 包内 GNSS 真值（只认 GPS）；用它当站点重解作对照。", color = AppDim, fontSize = 9.sp)
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Text("参考 GNSS：包内没有可信真值（network / last-known 不算），只给当前站点解算值", color = AppDim, fontSize = 9.sp)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Spacer(Modifier.height(8.dp))
            if (northActive) {
                val s = northHold.snapshot()
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard2)) {
                    Column(
                        Modifier.fillMaxWidth().padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            "北向指示 · 剩余 %.0f s".format(northRemainMs / 1000.0),
                            color = if (northRemainMs > 15_000) AppOk else AppWarn,
                            fontSize = 12.sp,
                        )
                        Box(Modifier.fillMaxWidth().height(200.dp)) {
                            NorthDial(
                                needleDeg = s.northNeedleDeg,
                                tiltDeg = s.tiltDeg,
                                magNorthDeg = s.magNorthScreenDeg,
                            )
                        }
                        Text(
                            "蓝针 = 真北方向 · 红针 = 磁北（仅参考）",
                            color = AppText,
                            fontSize = 10.sp,
                        )
                        Text(
                            "把蓝针转到正上方，手机就正对真北；陀螺跟手，60 秒内有效",
                            color = AppDim,
                            fontSize = 10.sp,
                        )
                        if (!s.magVsTrueDeg.isNaN()) {
                            Text(
                                "磁北 − 真北 Δ %+.1f°".format(s.magVsTrueDeg),
                                color = if (abs(s.magVsTrueDeg) > 10) AppWarn else AppOk,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    ActionBtnSm("重新开始 60 s", AppOk, Modifier.weight(1f)) { onStartNorth() }

                    Spacer(Modifier.width(8.dp))
                    ActionBtnSm("再拍一帧", AppCard, Modifier.weight(1f)) { onShoot() }
                    Spacer(Modifier.width(8.dp))
                    ActionBtnSm("去守北", AppCard, Modifier.weight(1f)) { onSendToHold() }
                }
            } else {
                Row(Modifier.fillMaxWidth()) {
                    ActionBtnSm("北向指示 60 s", AppOk, Modifier.weight(1f)) { onStartNorth() }

                    Spacer(Modifier.width(8.dp))
                    ActionBtnSm("再拍一帧", AppCard, Modifier.weight(1f)) { onShoot() }
                    Spacer(Modifier.width(8.dp))
                    ActionBtnSm("去守北", AppCard, Modifier.weight(1f)) { onSendToHold() }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "指示期间陀螺持续跟踪；超过 60 秒误差会超出可用范围，请重新拍一帧。",
                    color = AppDim,
                    fontSize = 9.sp,
                )
            }
        } else {
            error?.let {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
                    Text(it, color = AppWarn, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
                Spacer(Modifier.height(8.dp))
            }
            if (capturing) {
                ActionBtn("取消采集", AppWarn, Modifier.fillMaxWidth(), onCancel)
            } else {
                val blocked = solving || sunNoDisk
                ActionBtn(
                    when {
                        solving -> "解算中…"
                        sunNoDisk -> "未检测到日面：先对准太阳/调曝光"
                        else -> "拍一帧并解算"
                    },
                    if (blocked) AppCard else AppAccent,
                    Modifier.fillMaxWidth(),
                ) { if (!blocked) onShoot() }
                if (sunNoDisk) {
                    Text(
                        "太阳模式：预览里没有亮圆面。检查①是否对着太阳 ②ND 滤镜是否装上 ③用「太阳」模式默认 2ms/ISO200 起调",
                        color = AppWarn,
                        fontSize = 9.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            ActionBtnSm("完整采集页", AppCard, Modifier.weight(1f), onOpenCapturePage)
            Spacer(Modifier.width(10.dp))
            ActionBtnSm("解算最新采集包", AppCard, Modifier.weight(1f), onSolveLatestBundle)
            Spacer(Modifier.width(10.dp))
            ActionBtnSm("采集包与解算", AppCard, Modifier.weight(1f)) { showBundles = true }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "相机/预览/稳定度/逐帧质量都走采集页那套控制器；拍一帧会走完整采集流程（等稳定、写包、再解算）。",
            color = AppDim,
            fontSize = 9.sp,
        )
        Spacer(Modifier.height(10.dp))
        SectionCard(
            title = "相机参数",
            subtitle = if (fixedMode && autoExposure) "自适应" else "手动档位",
            // 切页回来时 Composable 会重建：手动模式下保持展开，让所选参数直接可见（2026-12-20）
            defaultExpanded = !fixedMode || !autoExposure,
) {
        // ---------------- 参数（沿用采集页的夹取）----------------
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
            Column(Modifier.padding(10.dp)) {
                if (fixedMode && state.docExpMs > 0) {
                    Text(
                        "当前模式：%s · 预览曝光 %s / ISO %d（相机下发；拍摄再按安全上限夹取）".format(
                            when (state.previewMode) {
                                3 -> "月亮"
                                4 -> "太阳（必须装 ND 滤镜）"
                                5 -> "白天月亮"
                                else -> "固定"
                            },
                            exposureLabel((state.docExpMs * 1_000_000).toLong()),
                            state.docIso,
                        ),
                        color = AppWarn,
                        fontSize = 10.sp,
                    )
                }
                Text(
                    "曝光（设备上限 %.1f s）".format(maxExpMsOf(state) / 1000.0),
                    color = AppDim,
                    fontSize = 10.sp,
                )
                // 固定模式（月亮/太阳）下芯片显示**实际生效值**，不是旧的手动档位：
                // 否则"500ms"会一直高亮，而实际拍的是自适应的 500µs（踩过）。
                val effExpNs = if (fixedMode && state.docExpMs > 0) {
                    (state.docExpMs * 1_000_000).toLong()
                } else {
                    exposureNs
                }
                val effIso = if (fixedMode && state.docIso > 0) state.docIso else iso
                ChipRow(
                    listOf(
                        100_000L, 500_000L, 1_000_000L, 10_000_000L, 100_000_000L,
                        500_000_000L, 1_000_000_000L, 2_000_000_000L, 4_000_000_000L, 8_000_000_000L,
                    ),
                    effExpNs,
                    isIso = false,
                    maxNs = maxExpMsOf(state).takeIf { it > 0.0 },
                    enabledAll = !fixedMode || !autoExposure,
                ) { ns -> onExposureIso(ns, iso) }
                Spacer(Modifier.height(6.dp))
                Text("ISO（设备上限 ${maxIsoOf(state)}）", color = AppDim, fontSize = 10.sp)
                ChipRow(
                    listOf(100L, 200L, 400L, 800L, 1600L, 3200L, 6400L, 12800L),
                    effIso.toLong(),
                    isIso = true,
                    maxIso = maxIsoOf(state).toLong().takeIf { it > 0 },
                    enabledAll = !fixedMode || !autoExposure,
                ) { v -> onExposureIso(exposureNs, v.toInt()) }
                if (fixedMode) {
                    // 大按钮做触摸目标（文本点击区域太小，实测点不中）
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("曝光控制", color = AppDim, fontSize = 10.sp)
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .height(34.dp)
                                .background(
                                    if (autoExposure) AppAccent else AppCard2,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onAutoExposure() }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "自动",
                                color = if (autoExposure) Color(0xFF070B12) else AppText,
                                fontSize = 12.sp,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .height(34.dp)
                                .background(
                                    if (!autoExposure) AppAccent else AppCard2,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    // 切到手动：以当前生效值为起点
                                    if (autoExposure) onExposureIso(effExpNs, effIso)
                                }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "手动",
                                color = if (!autoExposure) Color(0xFF070B12) else AppText,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    Text(
                        if (autoExposure) "相机自动把日/月面调到不过曝；点下方档位会切为手动"
                        else "手动曝光中：点「自动」恢复自适应",
                        color = AppDim,
                        fontSize = 9.sp,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("预览模式", color = AppDim, fontSize = 10.sp)
                Text(
                    "预览调参…",
                    color = AppAccent,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clickable { showTuning = true }
                        .padding(top = 6.dp, bottom = 2.dp),
                )
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(
                        0 to "自动", 1 to "找星", 2 to "跟随", 3 to "月亮",
                        4 to "太阳", 5 to "白天月亮",
                    ).forEach { (m, label) ->
                        val sel = state.previewMode == m
                        Text(
                            label,
                            color = when {
                                (m == 4 || m == 5) && sel -> AppWarn
                                m == 4 || m == 5 -> AppWarn.copy(alpha = 0.7f)
                                sel -> AppAccent
                                else -> AppDim
                            },
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clickable { if (m == 4) showSunConfirm = true else onMode(m) }
                                .padding(end = 14.dp, top = 4.dp, bottom = 4.dp),
                        )
                    }
                    Text("放大", color = AppDim, fontSize = 10.sp, modifier = Modifier.padding(end = 6.dp))
                    listOf(1, 2, 3, 4).forEach { z ->
                        Text(
                            "${z}×",
                            color = if (state.previewZoom == z) AppAccent else AppDim,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clickable { onZoom(z) }
                                .padding(end = 12.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        }
    }

    when (sheet) {
        "预检" -> PreflightDialog(state) { sheet = null }
        "GNSS 真值" -> GnssDialog(state, onUseLocation) { sheet = null }
        "标定" -> CalibDialog(state, calibSummary, onCalibShot, onCalibCancel) { sheet = null }
    }
    if (showSunConfirm) {
        SunConfirmDialog(
            onConfirm = {
                showSunConfirm = false
                onMode(4)
            },
            onClose = { showSunConfirm = false },
        )
    }
    if (showBundles) {
        BundleSheet(
            bundles = bundles,
            selected = selectedBundles,
            jointText = jointText,
            onToggle = onToggleBundle,
            onSolve = onSolveSelected,
            onRefresh = onRefreshBundles,
            rows = jointRows,
            ntpText = ntpText,
            onSyncNtp = onSyncNtp,
            onExport = onExportReport,
            onClose = { showBundles = false },
        )
    }
    if (showStation) {
        StationDialog(
            lat = latDeg,
            lon = lonDeg,
            onConfirm = { la, lo ->
                onLatLonChange(la, lo)
                showStation = false
            },
            onClose = { showStation = false },
        )
    }
    if (showSiteAdd) {
        SiteAddDialog(
            lat = latDeg,
            lon = lonDeg,
            onConfirm = { name, la, lo ->
                onAddSite(name, la, lo)
                showSiteAdd = false
            },
            onClose = { showSiteAdd = false },
        )
    }

    if (showTuning) {
        StarPreviewTuningDialog(state = state, controller = controller, onClose = { showTuning = false })
    }
}

// ------------------------------------------------------------------ 小工具

/** 设备上限：控制器字段为 0 时，从 "34.7 μs – 1.00 s" 这类范围字符串里回退解析。 */
private fun maxIsoOf(s: FieldSessionController.State): Int {
    if (s.maxIso > 0) return s.maxIso
    val m = Regex("""(\d+)\s*[–\-~]\s*(\d+)""").find(s.isoRange) ?: return 0
    return m.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
}

private fun maxExpMsOf(s: FieldSessionController.State): Double {
    if (s.maxExposureMs > 0.0) return s.maxExposureMs
    val m = Regex("""[–\-~]\s*([\d.]+)\s*(μs|ms|s)""").find(s.exposureRange) ?: return 0.0
    val v = m.groupValues.getOrNull(1)?.toDoubleOrNull() ?: return 0.0
    return when (m.groupValues.getOrNull(2)) {
        "s" -> v * 1000.0
        "ms" -> v
        "μs" -> v / 1000.0
        else -> 0.0
    }
}

private fun exposureLabel(ns: Long): String {
    val us = ns / 1000.0
    return when {
        us < 1000.0 -> "%.0fµs".format(us)
        ns < 1_000_000_000L -> "%.0fms".format(ns / 1_000_000.0)
        else -> "%.0fs".format(ns / 1_000_000_000.0)
    }
}
/**
 * 芯片行：`maxNs` 用于曝光档位（超过设备上限的禁用并标灰）；
 * `maxIso` 用于 ISO 档位。
 */
@Composable
private fun ChipRow(
    options: List<Long>,
    selected: Long,
    isIso: Boolean,
    maxNs: Double? = null,
    maxIso: Long? = null,
    /** 固定曝光模式（月亮/太阳/白天月亮）下手动档位不生效，整体置灰。 */
    enabledAll: Boolean = true,
    onSelect: (Long) -> Unit,
) {
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        options.forEach { v ->
            val enabled = enabledAll && when {
                maxNs != null -> v <= (maxNs * 1_000_000.0).toLong()
                maxIso != null -> maxIso <= 0 || v <= maxIso
                else -> true
            }
            val label = if (isIso) "$v" else exposureLabel(v)
            Text(
                label,
                color = when {
                    !enabled -> AppDim.copy(alpha = 0.4f)
                    v == selected -> AppAccent
                    else -> AppDim
                },
                fontSize = 12.sp,
                modifier = Modifier
                    .clickable(enabled = enabled) { onSelect(v) }
                    .padding(end = 14.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun ActionBtn(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(52.dp)
            .background(color, RoundedCornerShape(14.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (color == AppCard) AppText else Color(0xFF070B12),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ActionBtnSm(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(42.dp)
            .background(color, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = AppText, fontSize = 12.sp)
    }
}

@Composable
private fun SiteMiniBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .height(28.dp)
            .background(AppCard2, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = AppAccent, fontSize = 10.sp) }
}

/** UTC 时间显示：yyyy-MM-dd HH:mm:ss（UTC）。 */
private fun fmtUtcMinute(ms: Long?): String =
    if (ms == null) "—"
    else java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC)
        .toLocalDateTime().toString().replace('T', ' ').take(19)
