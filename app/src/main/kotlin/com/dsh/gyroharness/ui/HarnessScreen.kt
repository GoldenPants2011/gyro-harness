// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import com.dsh.gyroharness.harness.HMat
import com.dsh.gyroharness.harness.HarnessParams
import com.dsh.gyroharness.harness.HarnessPhase
import com.dsh.gyroharness.harness.HarnessSnapshot
import com.dsh.gyroharness.harness.GyroHarnessSession
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * 陀螺台架的单窗口界面：方向盘 + 水准泡 + 单按钮。
 *
 * 界面只显示两件事：
 * 1. **北在屏幕上指向几点钟**（红针；蓝色对照针已按用户要求去掉）；
 * 2. **放平了没有**（水准泡 + 重力倾角，绝对量，不漂）。
 */
@Composable
fun HarnessScreen(
    session: GyroHarnessSession,
    exportPath: String?,
    exportError: String?,
    notice: String?,
    onOpenNorth: () -> Unit = {},
    onOpenHold: () -> Unit = {},
    onOpenStarFix: () -> Unit = {},
    onPress: () -> Unit,
    onSettle: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
) {
    var snap by remember { mutableStateOf(session.snapshot()) }
    var showParams by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            snap = session.snapshot()
            delay(40)
        }
    }

    val phase = snap.phase
    val primary: () -> Unit = when (phase) {
        HarnessPhase.TRANSIT -> onSettle
        HarnessPhase.SETTLED -> { { onRetry(); onPress() } }
        else -> onPress
    }
    val label = when (phase) {
        HarnessPhase.IDLE -> "开始测量"
        HarnessPhase.TRANSIT -> "结算并保存"
        HarnessPhase.SETTLED -> "再测一次"
        HarnessPhase.ERROR -> "重试"
    }
    val btnColor = when (phase) {
        HarnessPhase.TRANSIT -> AppOk
        HarnessPhase.SETTLED -> AppAccent
        HarnessPhase.ERROR -> AppBad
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
            Text(
                "← 退出",
                color = AppDim,
                fontSize = 12.sp,
                modifier = Modifier.clickable { onExit() }.padding(4.dp),
            )
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("陀螺台架", color = AppText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("长按按钮=参数", color = AppDim, fontSize = 9.sp)
            }
            Spacer(Modifier.weight(1f))
            Text(
                "星图 →",
                color = AppAmber,
                fontSize = 12.sp,
                modifier = Modifier.clickable { onOpenStarFix() }.padding(4.dp),
            )
            Text(
                "守北 →",
                color = AppOk,
                fontSize = 12.sp,
                modifier = Modifier.clickable { onOpenHold() }.padding(4.dp),
            )
            Text(
                "寻北 →",
                color = AppAccent,
                fontSize = 12.sp,
                modifier = Modifier.clickable { onOpenNorth() }.padding(4.dp),
            )
        }

        notice?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = AppWarn, fontSize = 11.sp)
        }

        Spacer(Modifier.height(4.dp))
        Dial(snap, Modifier.fillMaxWidth(0.88f).align(Alignment.CenterHorizontally).aspectRatio(1f))

        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LevelBubble(
                upX = snap.upAccelX,
                upY = snap.upAccelY,
                tolDeg = session.params.levelTolDeg,
                ok = snap.levelOk,
                size = 74.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Metrics(snap)
            }
        }

        Spacer(Modifier.weight(1f))
        HintCard(snap)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(btnColor)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { primaryState.value() },
                        onLongPress = { showParams = true },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = Color(0xFF070B12), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        exportPath?.let {
            Text(
                "已保存：$it",
                color = AppDim,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        exportError?.let {
            Text(it, color = AppBad, fontSize = 10.sp, modifier = Modifier.padding(bottom = 4.dp))
        }
    }

    if (showParams) {
        ParamsDialog(
            params = session.params,
            onDismiss = { showParams = false },
            onChange = { session.params = it; showParams = false },
        )
    }
}

// ---------------------------------------------------------------------- 方向盘

@Composable
private fun Dial(snap: HarnessSnapshot, modifier: Modifier = Modifier) {
    val north = snap.northScreenDeg
    val magNorth = snap.magNorthScreenDeg
    val sigma = snap.result?.sigmaDeg ?: 1.0
    BoxWithConstraints(modifier) {
        val side = min(maxWidth, maxHeight)
        val labelR = side * 0.40f
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 12.dp.toPx()

            fun point(psiDeg: Double, radius: Float): Offset {
                val a = Math.toRadians(psiDeg)
                return Offset(cx + (radius * sin(a)).toFloat(), cy - (radius * cos(a)).toFloat())
            }

            // 外圈
            drawCircle(AppDim.copy(alpha = 0.45f), radius = r, center = Offset(cx, cy), style = Stroke(1.5.dp.toPx()))
            // 90° 刻度
            for (k in 0..3) {
                val a = point(k * 90.0, r)
                val b = point(k * 90.0, r - 8.dp.toPx())
                drawLine(AppDim.copy(alpha = 0.5f), a, b, strokeWidth = 1.2.dp.toPx())
            }

            // 锁定扇区（结算后才画）
            if (snap.phase == HarnessPhase.SETTLED && !north.isNaN()) {
                val s = sigma.coerceAtLeast(0.05)
                drawArc(
                    color = AppBad.copy(alpha = 0.16f),
                    startAngle = (north - 90.0 - s).toFloat(),
                    sweepAngle = (2.0 * s).toFloat(),
                    useCenter = true,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(2 * r, 2 * r),
                )
                drawArc(
                    color = AppBad.copy(alpha = 0.35f),
                    startAngle = (north - 90.0 - s).toFloat(),
                    sweepAngle = (2.0 * s).toFloat(),
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(2 * r, 2 * r),
                    style = Stroke(1.dp.toPx()),
                )
            }


            // 陀螺搬运出来的北（主针）
            if (!north.isNaN()) {
                val tip = point(north, r * 0.86f)
                drawLine(AppBad, Offset(cx, cy), tip, strokeWidth = 3.dp.toPx())
                // 箭头
                val a = Math.toRadians(north)
                val ux = sin(a)
                val uy = -cos(a)
                val head = 13.dp.toPx()
                val wing = 7.dp.toPx()
                drawLine(
                    AppBad,
                    tip,
                    Offset((tip.x - head * ux + wing * uy).toFloat(), (tip.y - head * uy - wing * ux).toFloat()),
                    strokeWidth = 3.dp.toPx(),
                )
                drawLine(
                    AppBad,
                    tip,
                    Offset((tip.x - head * ux - wing * uy).toFloat(), (tip.y - head * uy + wing * ux).toFloat()),
                    strokeWidth = 3.dp.toPx(),
                )
            }

            // 中心
            drawCircle(AppText.copy(alpha = 0.8f), radius = 3.dp.toPx(), center = Offset(cx, cy))
        }

        // 机头标记（屏幕上方）
        Text(
            "机头",
            color = AppAccent,
            fontSize = 10.sp,
            modifier = Modifier.offset(x = side / 2 - 12.dp, y = 4.dp),
        )
        // 北标签
        if (!north.isNaN()) {
            val a = Math.toRadians(north)
            Text(
                "北",
                color = AppBad,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.offset(
                    x = side / 2 + (labelR.value * sin(a)).toFloat().dp - 6.dp,
                    y = side / 2 - (labelR.value * cos(a)).toFloat().dp - 8.dp,
                ),
            )
        }
    }
}

// ---------------------------------------------------------------------- 水准泡

@Composable
private fun LevelBubble(upX: Double, upY: Double, tolDeg: Double, ok: Boolean, size: Dp) {
    val color = if (ok) AppOk else AppWarn
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(AppDim.copy(alpha = 0.45f), radius = r, center = c, style = Stroke(1.2.dp.toPx()))
            // 满量程 3°
            val full = Math.toRadians(3.0)
            val tolPx = (r * (Math.toRadians(tolDeg) / full)).toFloat()
            drawCircle(color.copy(alpha = 0.55f), radius = tolPx.coerceAtLeast(2.dp.toPx()), center = c, style = Stroke(1.dp.toPx()))
            // 气泡（朝高的方向偏）
            val k = (r * 0.92 / sin(full)).toFloat()
            var bx = (upX * k).toFloat()
            var by = (-upY * k).toFloat()
            val d = kotlin.math.sqrt(bx * bx + by * by)
            if (d > r * 0.92f) {
                bx = bx / d * r * 0.92f
                by = by / d * r * 0.92f
            }
            drawCircle(color, radius = 5.dp.toPx(), center = Offset(c.x + bx, c.y + by))
            drawLine(AppDim.copy(alpha = 0.35f), Offset(c.x - 4.dp.toPx(), c.y), Offset(c.x + 4.dp.toPx(), c.y), 1.dp.toPx())
            drawLine(AppDim.copy(alpha = 0.35f), Offset(c.x, c.y - 4.dp.toPx()), Offset(c.x, c.y + 4.dp.toPx()), 1.dp.toPx())
        }
        Text("水平", color = AppDim, fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

// ---------------------------------------------------------------------- 数值

@Composable
private fun Metrics(snap: HarnessSnapshot) {
    val delta = if (!snap.azGyroDeg.isNaN() && !snap.azMagDeg.isNaN()) {
        HMat.wrap180(snap.azGyroDeg - snap.azMagDeg)
    } else Double.NaN
    Text(
        "倾角（重力）%.2f°  %s".format(snap.tiltAccelDeg, if (snap.levelOk) "已放平" else "未放平"),
        color = if (snap.levelOk) AppOk else AppText,
        fontSize = 12.sp,
    )
    Text(
        "陀螺倾斜 %.2f°  积分 %.1f s".format(snap.tiltGyroDeg, snap.elapsedMs / 1000.0),
        color = AppDim,
        fontSize = 11.sp,
    )
    Text(
        "ΔA（陀螺−罗盘）%s".format(if (delta.isNaN()) "—" else "%+.2f°".format(delta)),
        color = if (delta.isNaN() || kotlin.math.abs(delta) <= 0.5) AppOk else AppWarn,
        fontSize = 12.sp,
        fontFamily = FontFamily.Monospace,
    )
    Text(
        "g %.0fHz · a %.0fHz · m %.0fHz · 样本 %d".format(snap.gyroHz, snap.accelHz, snap.magHz, snap.samples),
        color = AppDim,
        fontSize = 10.sp,
    )
    Text(
        "偏置 %+.4f °/s（%s）· 注入 %+.1f°".format(
            snap.biasDegS, if (snap.biasApplied) "已扣" else "未扣", snap.offsetDeg,
        ),
        color = AppDim,
        fontSize = 10.sp,
    )
    val b = snap.magB
    Text(
        "磁总场 %s µT%s".format(
            if (b.isNaN()) "—" else "%.1f".format(b),
            if (!b.isNaN() && (b < 20.0 || b > 70.0)) "（异常）" else "（同地应恒定）",
        ),
        color = if (!b.isNaN() && (b < 20.0 || b > 70.0)) AppWarn else AppDim,
        fontSize = 10.sp,
    )
}

// ---------------------------------------------------------------------- 提示

@Composable
private fun HintCard(snap: HarnessSnapshot) {
    val text = when (snap.phase) {
        HarnessPhase.IDLE -> "把手机拿在手上或架好，按「开始测量」；之后转多少都行，最后屏幕朝上放平。"
        HarnessPhase.TRANSIT ->
            "积分中：转完后把手机屏幕朝上平放，倾角 ≤ 门限并保持住（进度 %.0f%%）。".format(snap.holdProgress * 100)
        HarnessPhase.SETTLED -> snap.result?.let {
            "搬运偏差 %+.3f° · 倾角 %.2f° · %s".format(it.deltaDeg, it.tiltAccelDeg, it.verdict())
        } ?: "已结算"
        HarnessPhase.ERROR -> snap.error ?: "出错"
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = AppCard),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(text, color = AppText, fontSize = 12.sp)
            if (snap.phase == HarnessPhase.TRANSIT) {
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(AppCard2),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(snap.holdProgress.toFloat())
                            .height(4.dp)
                            .background(AppOk),
                    )
                }
            }
            if (snap.magAgeMs in 0L..120L) {
                Text("磁场样本年龄 ${snap.magAgeMs} ms", color = AppDim, fontSize = 9.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------- 参数

@Composable
private fun ParamsDialog(params: HarnessParams, onDismiss: () -> Unit, onChange: (HarnessParams) -> Unit) {
    var p by remember { mutableStateOf(params) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onChange(p) }) { Text("确定", color = AppAccent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消", color = AppDim) } },
        title = { Text("台架参数", color = AppText, fontSize = 15.sp) },
        containerColor = AppCard,
        text = {
            Column {
                Text("放平门限（重力倾角）", color = AppDim, fontSize = 11.sp)
                ChipRow(
                    listOf(0.2, 0.5, 1.0, 2.0),
                    p.levelTolDeg,
                    { "%.1f°".format(it) },
                ) { p = p.copy(levelTolDeg = it) }
                Spacer(Modifier.height(8.dp))
                Text("最短积分（只按不转时用它测纯偏置）", color = AppDim, fontSize = 11.sp)
                ChipRow(
                    listOf(3.0, 10.0, 30.0, 60.0),
                    p.minIntegrateMs / 1000.0,
                    { "%.0f s".format(it) },
                ) { p = p.copy(minIntegrateMs = (it * 1000).toLong()) }
                Spacer(Modifier.height(8.dp))
                Text("偏置处理", color = AppDim, fontSize = 11.sp)
                ChipRow(
                    listOf(0.0, 1.0),
                    if (p.subtractPreBias) 1.0 else 0.0,
                    { if (it == 0.0) "不扣" else "扣按下前 1 s" },
                ) { p = p.copy(subtractPreBias = it > 0.5) }
                Spacer(Modifier.height(8.dp))
                Text("注入偏角（模拟磁偏角；与实体罗盘对比请设 0）", color = AppDim, fontSize = 11.sp)
                ChipRow(
                    listOf(0.0, -5.5, 5.0),
                    p.injectedOffsetDeg,
                    { "%+.1f°".format(it) },
                ) { p = p.copy(injectedOffsetDeg = it) }
                Spacer(Modifier.height(8.dp))
                Row {
                    FilterChip(
                        selected = p.autoSettle,
                        onClick = { p = p.copy(autoSettle = !p.autoSettle) },
                        label = { Text(if (p.autoSettle) "自动结算：开" else "自动结算：关", fontSize = 11.sp) },
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = p.compassFree,
                        onClick = { p = p.copy(compassFree = !p.compassFree) },
                        label = { Text(if (p.compassFree) "无磁闭环：开" else "无磁闭环：关", fontSize = 11.sp) },
                    )
                }
                if (p.compassFree) {
                    Text(
                        "基准只用重力构造（方位零点任意）。把手机放回原位或沿地砖缝转 90°/180°，" +
                            "结算读到的 ΔA 就是纯陀螺闭环误差，不依赖磁力计。",
                        color = AppWarn,
                        fontSize = 10.sp,
                    )
                }
            }
        },
    )
}

@Composable
private fun ChipRow(options: List<Double>, selected: Double, label: (Double) -> String, onSelect: (Double) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 4.dp),
    ) {
        options.forEach { v ->
            FilterChip(
                selected = kotlin.math.abs(v - selected) < 1e-6,
                onClick = { onSelect(v) },
                label = { Text(label(v), fontSize = 11.sp) },
                modifier = Modifier.padding(end = 6.dp),
            )
        }
    }
}





