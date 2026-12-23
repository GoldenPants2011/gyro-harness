// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.dsh.gyroharness.harness.GyroNorthSession
import com.dsh.gyroharness.harness.GyroNorthSession.Phase
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * 陀螺寻北（GYRO_NORTH）的单窗口界面。
 *
 * 只有两个动作：开始 → 放好了。中间 20 s 静置 + 30 s 采样全自动。
 */
@Composable
fun NorthScreen(
    session: GyroNorthSession,
    exportPath: String?,
    onStart: () -> Unit,
    onConfirm2: () -> Unit,
    onReset: () -> Unit,
    onOpenHold: () -> Unit,
    onOpenStarFix: () -> Unit,
    onBackBench: () -> Unit,
) {
    var snap by remember { mutableStateOf(session.snapshot()) }
    var showLat by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            snap = session.snapshot()
            delay(50)
        }
    }

    val busy = snap.phase in setOf(Phase.SETTLE1, Phase.AVG1, Phase.SETTLE2, Phase.AVG2)
    val primary: () -> Unit = when (snap.phase) {
        Phase.BETWEEN -> onConfirm2
        Phase.DONE, Phase.ERROR -> { { onReset(); onStart() } }
        Phase.SETTLE1, Phase.AVG1, Phase.SETTLE2, Phase.AVG2 -> onReset // 取消
        else -> onStart
    }
    val label = when (snap.phase) {
        Phase.IDLE -> "开始（位置 1）"
        Phase.SETTLE1, Phase.AVG1, Phase.SETTLE2, Phase.AVG2 -> "取消（放弃这次）"
        Phase.BETWEEN -> "放好了（位置 2）"
        Phase.DONE -> "再测一次"
        Phase.ERROR -> "重试"
    }
    val btnColor = when (snap.phase) {
        Phase.BETWEEN -> AppOk
        Phase.DONE -> AppAccent
        Phase.ERROR -> AppBad
        Phase.SETTLE1, Phase.AVG1, Phase.SETTLE2, Phase.AVG2 -> AppCard
        else -> AppAccent
    }
    val primaryState = rememberUpdatedState(primary)

    Column(
        Modifier
            .fillMaxSize()
            .background(AppBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(1.dp))
            Spacer(Modifier.weight(1f))
            Text("陀螺寻北", color = AppText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(
                "纬度 %.1f°".format(session.params.latDeg),
                color = AppDim,
                fontSize = 11.sp,
                modifier = Modifier.clickable { showLat = true }.padding(4.dp),
            )
        }

        Spacer(Modifier.height(6.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PhaseCard(snap)
            Spacer(Modifier.height(10.dp))
            if (snap.phase == Phase.IDLE) {
                DurationPicker(session)
                Spacer(Modifier.height(10.dp))
            }
            val res = snap.result
            if (snap.phase == Phase.DONE && res != null) {
                ResultCard(res)
            } else {
                InstructionCard(snap, session.params)
            }
            Spacer(Modifier.height(10.dp))
            ChecksCard(snap)
            exportPath?.let {
                Spacer(Modifier.height(8.dp))
                Text(
                    "已保存：$it",
                    color = AppDim,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (busy) AppCard else btnColor)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { primaryState.value() })
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                color = if (busy) AppDim else Color(0xFF070B12),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(6.dp))
    }

    if (showLat) {
        AlertDialog(
            onDismissRequest = { showLat = false },
            confirmButton = { TextButton(onClick = { showLat = false }) { Text("关闭", color = AppAccent) } },
            title = { Text("所在纬度（城市级即可）", color = AppText, fontSize = 14.sp) },
            containerColor = AppCard,
            text = {
                Column {
                    Text(
                        "纬度只进 Ωh=|Ω|cosφ，用于反解转角；\n每差 1° 约带来 0.6° 方位误差，城市级足够。",
                        color = AppDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        listOf("上海 31.2" to 31.2, "北京 39.9" to 39.9, "广州 23.1" to 23.1, "哈尔滨 45.8" to 45.8)
                            .forEach { (name, v) ->
                                Text(
                                    name.substringBefore(' '),
                                    color = if (kotlin.math.abs(v - session.params.latDeg) < 0.05) AppAccent else AppDim,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clickable { session.params = session.params.copy(latDeg = v); showLat = false }
                                        .padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
                                )
                            }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("当前 %.2f°".format(session.params.latDeg), color = AppText, fontSize = 12.sp)
                }
            },
        )
    }
}

// ---------------------------------------------------------------------- 时长

/**
 * 每段采样时长。噪声按 1/√N 下降：
 * 30 s → σ_az ~±10°；10 min → ~±1.5°（但同时要求 20+ 分钟不碰手机）。
 */
@Composable
private fun DurationPicker(session: GyroNorthSession) {
    val options = listOf(
        "30 秒" to 30_000L,
        "2 分钟" to 120_000L,
        "5 分钟" to 300_000L,
        "10 分钟" to 600_000L,
    )
    val cur = session.params.avgMs
    val totalMin = 2.0 * (session.params.settleMs + cur) / 60_000.0
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
        Column(Modifier.padding(12.dp)) {
            Text("每段采样时长", color = AppDim, fontSize = 11.sp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp),
            ) {
                options.forEach { (label, ms) ->
                    val sel = ms == cur
                    Text(
                        label,
                        color = if (sel) AppAccent else AppDim,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable {
                                session.params = session.params.copy(
                                    avgMs = ms,
                                    settleMs = if (ms >= 120_000) 60_000 else 30_000,
                                )
                            }
                            .padding(end = 16.dp, top = 4.dp, bottom = 4.dp),
                    )
                }
            }
            Text(
                "全程约 %.0f 分钟（两段 + 两次静置 1 分钟）".format(totalMin),
                color = AppText,
                fontSize = 11.sp,
            )
            if (cur >= 300_000) {
                Text(
                    "长测有效的前提：手机在这段时间里完全不动、也别被手捂热。",
                    color = AppWarn,
                    fontSize = 10.sp,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------- 阶段

@Composable
private fun PhaseCard(snap: GyroNorthSession.Snapshot) {
    val (title, sub) = when (snap.phase) {
        Phase.IDLE -> "准备" to "把手机平放在桌上，机头（充电口反方向）贴住一条桌边。"
        Phase.SETTLE1 -> "位置 1 · 静置中" to "别碰手机（刚放下的前 20 秒陀螺还在晃）。"
        Phase.AVG1 -> "位置 1 · 采样中" to "保持不动，正在累计陀螺读数。"
        Phase.BETWEEN -> "转到位置 2（掉头 180°）" to "保持平放，把手机原地掉头 180°，机头朝原来的反方向，然后按下面的按钮。"
        Phase.SETTLE2 -> "位置 2 · 静置中" to "别碰手机。"
        Phase.AVG2 -> "位置 2 · 采样中" to "保持不动。"
        Phase.DONE -> "完成" to "方位角已解出。"
        Phase.ERROR -> "失败" to (snap.error ?: "未知原因")
    }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = AppText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(sub, color = AppDim, fontSize = 12.sp)

            if (snap.phase in setOf(Phase.SETTLE1, Phase.AVG1, Phase.SETTLE2, Phase.AVG2, Phase.BETWEEN)) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "位置 %d".format(snap.pos.coerceAtLeast(1)),
                        color = AppAccent,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (snap.phase == Phase.BETWEEN) "等待确认" else "剩 %d s".format((snap.remainingMs + 999) / 1000),
                        color = AppText,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(AppCard2),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(snap.progress.toFloat().coerceIn(0f, 1f))
                            .height(5.dp)
                            .background(if (snap.phase == Phase.AVG1 || snap.phase == Phase.AVG2) AppOk else AppAccent),
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------- 结果

@Composable
private fun ResultCard(r: com.dsh.gyroharness.harness.GyroNorth.Result) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
        Column(Modifier.padding(14.dp)) {
            Text("真北方位（机头方向）", color = AppDim, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "%.2f°".format(r.azDeg),
                    color = AppOk,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
                Spacer(Modifier.width(8.dp))
                Text("± %.2f°".format(r.sigmaDeg), color = AppDim, fontSize = 14.sp)
            }
            Spacer(Modifier.height(8.dp))
            MiniDial(azDeg = r.azDeg, sigmaDeg = r.sigmaDeg, size = 120.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                "转角 %.1f°（陀螺 %.1f°，差 %.1f°）".format(r.betaDeg, r.betaFromGyroDeg, r.betaMismatchDeg),
                color = AppText,
                fontSize = 12.sp,
            )
            // 镜像解：数据本身分不出，只有陀螺的转向能区分——必须摆出来
            if (!r.azMirrorDeg.isNaN()) {
                val gap = ((r.azDeg - r.azMirrorDeg + 540) % 360) - 180
                if (kotlin.math.abs(gap) > 2.0) {
                    Text(
                        "镜像解 %.1f°（与上面差 %.0f°；靠陀螺转向区分，若取错就会差这么多）".format(r.azMirrorDeg, gap),
                        color = AppWarn,
                        fontSize = 11.sp,
                    )
                } else {
                    Text("（转角接近 180°，镜像二义性已消除）", color = AppOk, fontSize = 11.sp)
                }
            }
            // 磁力计交叉参考
            if (!r.magAzDeg.isNaN()) {
                val dMag = ((r.azDeg - r.magAzDeg + 540) % 360) - 180
                Text(
                    "磁参考 %.1f°（|B|=%.0f µT）%s".format(
                        r.magAzDeg, r.magFieldUT,
                        if (kotlin.math.abs(dMag) > 20) " ⚠ 与陀螺差 %.0f°，磁场可疑或数据有问题".format(dMag) else "（与陀螺一致）",
                    ),
                    color = if (kotlin.math.abs(dMag) > 20) AppBad else AppDim,
                    fontSize = 11.sp,
                )
            }
            Text(
                "垂直残差 %+.2f °/h · 两位置倾角差 %.2f°".format(r.verticalResidualDegH, r.levelDiffDeg),
                color = AppDim,
                fontSize = 11.sp,
            )
        }
    }
}

/** 小表盘：北相对屏幕上方指向几点钟（红针）。 */
@Composable
private fun MiniDial(azDeg: Double, sigmaDeg: Double, size: Dp) {
    Canvas(Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val rad = this.size.minDimension / 2f - 4.dp.toPx()
        drawCircle(AppDim.copy(alpha = 0.5f), radius = rad, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
        for (k in 0..3) {
            val a = Math.toRadians(k * 90.0)
            drawLine(
                AppDim.copy(alpha = 0.5f),
                Offset(cx + (rad * sin(a)).toFloat(), cy - (rad * cos(a)).toFloat()),
                Offset(cx + ((rad - 6.dp.toPx()) * sin(a)).toFloat(), cy - ((rad - 6.dp.toPx()) * cos(a)).toFloat()),
                1.dp.toPx(),
            )
        }
        val north = -azDeg // 北相对机头的屏幕角
        val a = Math.toRadians(north)
        val tip = Offset(cx + (rad * 0.86f * sin(a)).toFloat(), cy - (rad * 0.86f * cos(a)).toFloat())
        drawArc(
            color = AppBad.copy(alpha = 0.18f),
            startAngle = (north - 90.0 - sigmaDeg).toFloat(),
            sweepAngle = (2 * sigmaDeg).toFloat().coerceAtLeast(1f),
            useCenter = true,
            topLeft = Offset(cx - rad, cy - rad),
            size = Size(2 * rad, 2 * rad),
        )
        drawLine(AppBad, Offset(cx, cy), tip, strokeWidth = 3.dp.toPx())
        val ux = sin(a)
        val uy = -cos(a)
        val head = 10.dp.toPx()
        val wing = 6.dp.toPx()
        val path = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo((tip.x - head * ux + wing * uy).toFloat(), (tip.y - head * uy - wing * ux).toFloat())
            lineTo((tip.x - head * ux - wing * uy).toFloat(), (tip.y - head * uy + wing * ux).toFloat())
            close()
        }
        drawPath(path, AppBad)
        drawCircle(AppText.copy(alpha = 0.8f), radius = 2.5.dp.toPx(), center = Offset(cx, cy))
    }
}

// ---------------------------------------------------------------------- 说明 / 自检

@Composable
private fun InstructionCard(snap: GyroNorthSession.Snapshot, p: GyroNorthSession.Params) {
    val settleS = p.settleMs / 1000
    val avgMin = p.avgMs / 60_000.0
    val avgLabel = if (p.avgMs >= 60_000) "%.0f 分钟".format(avgMin) else "%d 秒".format(p.avgMs / 1000)
    val text = when (snap.phase) {
        Phase.IDLE ->
            "① 手机平放，按「开始」；② 等 %.0f 分钟（%d 秒静置 + %s 采样）；".format(
                (p.settleMs + p.avgMs) / 60_000.0, settleS, avgLabel,
            ) +
                "③ 把手机原地掉头 180°（机头朝原来的反方向），按「放好了」；④ 再等同样的时间。全程别碰手机。\n" +
                "如果 σ 一直偏高（>0.001），说明桌面在震（电脑/风扇/有人靠桌），可换到地面或石台。"
        Phase.BETWEEN -> "现在把手机原地掉头 180°（机头朝反方向）。180° 时镜像二义性消失，结果最可靠。"
        Phase.DONE -> "结果已经写入文件；换一条边再测一次可以对比重复性。"
        Phase.ERROR -> "按「重试」重新开始。"
        else -> "保持静止。任何触碰都会污染这一段采样。"
    }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard2)) {
        Text(text, color = AppText, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
    }
}

@Composable
private fun ChecksCard(snap: GyroNorthSession.Snapshot) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
        Column(Modifier.padding(12.dp)) {
            Row {
                Text("倾角 ", color = AppDim, fontSize = 11.sp)
                Text(
                    if (snap.tiltDeg.isNaN()) "—" else "%.2f°".format(snap.tiltDeg),
                    color = if (!snap.tiltDeg.isNaN() && snap.tiltDeg > 3.0) AppWarn else AppOk,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
                Spacer(Modifier.weight(1f))
                Text("陀螺 %.0f Hz".format(snap.gyroHz), color = AppDim, fontSize = 11.sp)
                Spacer(Modifier.width(10.dp))
                Text("样本 %d".format(snap.samples), color = AppDim, fontSize = 11.sp)
            }
            if (snap.moving) {
                Text(
                    "⚠ 手机在动（σ=%.3f rad/s）。这次会被判作废。".format(snap.maxSigma),
                    color = AppBad,
                    fontSize = 11.sp,
                )
            } else if (!snap.maxSigma.isNaN()) {
                val quiet = snap.maxSigma <= 0.0006
                Text(
                    "窗口噪声 σ=%.4f rad/s%s".format(
                        snap.maxSigma,
                        if (quiet) "（安静）" else "（偏高：桌面在震？结果 ± 会按实际放大）",
                    ),
                    color = if (quiet) AppDim else AppWarn,
                    fontSize = 10.sp,
                )
            }
            if (snap.phase == Phase.DONE && snap.result != null) {
                val r = snap.result
                if (r.betaMismatchDeg > 5.0) {
                    Text(
                        "⚠ 转角一致性差（%.1f°）：可能转轴不够竖直，或两次不是同一水平面".format(r.betaMismatchDeg),
                        color = AppWarn,
                        fontSize = 11.sp,
                    )
                }
                if (r.levelDiffDeg > 1.0) {
                    Text(
                        "⚠ 两位置倾角差 %.1f°，垂直分量没完全抵消".format(r.levelDiffDeg),
                        color = AppWarn,
                        fontSize = 11.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
            Column(Modifier.padding(12.dp)) {
                Text("操作说明", color = AppText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                NorthHint("用途", "不依赖任何外部参考、只用手机陀螺仪测出真北（长测法）。适合没有星空的白天/室内做一次基准标定，或用来交叉验证星图法的方位结果。")
                NorthHint("结果解读", "输出真北方位与不确定度：σ 越小越可信；通常可用结果在 ±1° 内。若「转角一致性差」或「倾角差」报警，说明两次不是同一水平面或转轴不竖直，结果不可用。")
                NorthHint("原理", "手机原地掉头 180°，两次朝向相差半个圆周。陀螺积分出的转角与真实 180° 之差，就是陀螺零偏造成的误差，反推即可得到真北。")
                NorthHint("1 放置", "手机平放贴住一条桌边，机头（充电口反方向）朝外；桌面要稳，别让电脑/风扇/人靠桌。")
                NorthHint("2 第一段", "按「开始（位置 1）」，先静置 1 分钟，再连续采样 10 分钟。全程别碰手机，也别用手捂热。")
                NorthHint("3 掉头", "时间到后，把手机**原地**掉头 180°（机头朝反方向），按「放好了」。")
                NorthHint("4 第二段", "同样静置 1 分钟 + 采样 10 分钟，然后出结果。两段合计约 22 分钟。")
                NorthHint("5 读 σ", "窗口噪声 σ 低于 0.0006 rad/s 视为安静；明显偏高通常是桌面震动，可换到地面或石台重测。")
                NorthHint("6 自检", "若提示「转角一致性差」或「两位置倾角差」，说明转轴不竖直或两次不在同一水平面，需重测。")
            }
        }
    }
}








@Composable
private fun NorthHint(head: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(head, color = AppText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(body, color = AppDim, fontSize = 10.sp)
    }
}



