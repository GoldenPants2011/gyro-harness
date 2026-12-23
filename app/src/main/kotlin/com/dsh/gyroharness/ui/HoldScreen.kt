// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.gyroharness.harness.HoldSession
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * 守北界面：一个北针 + 偏差 + 三个按钮（锁定 / 重锚 / 结束）。
 *
 * 指针指的方向 = 锁定方位相对手机的屏幕方向；屏幕正上方为 0°，顺时针为正。
 * 不需要磁力计：姿态来自「重力钉倾角 + 陀螺积分方位」。
 */
@Composable
fun HoldScreen(
    session: HoldSession,
    exportPath: String?,
    onLock: () -> Unit,
    onReanchor: () -> Unit,
    onFinish: () -> Unit,
    onReset: () -> Unit,
    onOpenStarFix: () -> Unit,
    onOpenNorth: () -> Unit,
    onBackBench: () -> Unit,
) {
    var snap by remember { mutableStateOf(session.snapshot()) }
    LaunchedEffect(Unit) {
        while (true) {
            snap = session.snapshot()
            delay(40)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppBg)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(1.dp))
            Spacer(Modifier.weight(1f))
            Text("守北", color = AppText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text(
                when (snap.phase) {
                    HoldSession.Phase.IDLE -> "待锁定"
                    HoldSession.Phase.HOLDING -> "守北中"
                    HoldSession.Phase.DONE -> "已结束"
                    HoldSession.Phase.ERROR -> "错误"
                },
                color = when (snap.phase) {
                    HoldSession.Phase.HOLDING -> AppOk
                    HoldSession.Phase.ERROR -> AppBad
                    else -> AppDim
                },
                fontSize = 13.sp,
            )
        }

        Spacer(Modifier.height(12.dp))

        // ---- 北针 ----
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (snap.phase == HoldSession.Phase.HOLDING) {
                    Text("锁定方位", color = AppDim, fontSize = 11.sp)
                    val declared = session.declaredAzDeg
                    if (!declared.isNaN()) {
                        Text(
                            "%.1f°（真北）".format(declared),
                            color = AppText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    Text(
                        if (snap.deviationDeg.isNaN()) "—"
                        else "偏差 %+.1f°".format(snap.deviationDeg),
                        color = when {
                            snap.deviationDeg.isNaN() -> AppDim
                            kotlin.math.abs(snap.deviationDeg) <= 1.0 -> AppOk
                            kotlin.math.abs(snap.deviationDeg) <= 3.0 -> AppWarn
                            else -> AppBad
                        },
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                    // 可操作提示：还需要往哪边转多少
                    val dv = snap.deviationDeg
                    Text(
                        when {
                            dv.isNaN() -> "等待姿态…"
                            kotlin.math.abs(dv) <= 1.0 -> "✓ 已对准（±1°）"
                            dv > 0 -> "→ 向右转 %.1f°".format(dv)
                            else -> "← 向左转 %.1f°".format(-dv)
                        },
                        color = when {
                            dv.isNaN() -> AppDim
                            kotlin.math.abs(dv) <= 1.0 -> AppOk
                            else -> AppWarn
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(240.dp)) {
                        HoldDial(
                            bearingScreenDeg = snap.northNeedleDeg,
                            tiltDeg = snap.tiltDeg,
                            magNorthScreenDeg = snap.magNorthScreenDeg,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "蓝针 = 锁定方位（真北）· 红针 = 磁北（磁环境指示）",
                        color = AppText,
                        fontSize = 10.sp,
                    )
                    Text(
                        "把蓝针转到正上方，机头就正对锁定方位",
                        color = AppDim,
                        fontSize = 10.sp,
                    )
                    if (!snap.magVsTrueDeg.isNaN()) {
                        Text(
                            "磁北 − 真北 Δ %+.1f°".format(snap.magVsTrueDeg) +
                                if (snap.magB.isNaN()) "" else (" · |B| %.1f µT".format(snap.magB)),
                            color = if (kotlin.math.abs(snap.magVsTrueDeg) > 10) AppWarn else AppOk,
                            fontSize = 11.sp,
                        )
                    } else {
                        Text(
                            "磁力计不可用或未声明真北：红针不显示",
                            color = AppDim,
                            fontSize = 9.sp,
                        )
                    }
                } else if (snap.phase == HoldSession.Phase.DONE) {
                    val r = snap.result
                    Text("本次守北", color = AppDim, fontSize = 11.sp)
                    Text(
                        "%.1f s".format((r?.elapsedMs ?: 0L) / 1000.0),
                        color = AppText,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "结束偏差 %+.2f° · 转过 %.0f° · 重锚 %d 次".format(
                            r?.deviationDeg ?: Double.NaN,
                            r?.turnedDeg ?: Double.NaN,
                            r?.anchors ?: 0,
                        ),
                        color = AppText,
                        fontSize = 12.sp,
                    )
                    Text(
                        "倾角 %s（重力 %s）· 估计漂移 %.2f°".format(
                            fmt(r?.tiltGyroDeg), fmt(r?.tiltAccelDeg), r?.driftEstDeg ?: Double.NaN,
                        ),
                        color = AppDim,
                        fontSize = 11.sp,
                    )
                } else {
                    Text(
                        "把手机指向要守住的方向，静止后点「锁定」",
                        color = AppText,
                        fontSize = 14.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (snap.error != null) snap.error!!
                        else "锁定后可以随便走动、转身，指针会一直指着那个方向。",
                        color = if (snap.error != null) AppWarn else AppDim,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---- 状态 ----
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard2)) {
            Column(Modifier.padding(12.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    Stat("已守", "%.1f s".format(snap.elapsedMs / 1000.0), Modifier.weight(1f))
                    Stat("估计漂移", "%.2f°".format(snap.driftEstDeg), Modifier.weight(1f))
                    Stat("转过", "%.0f°".format(snap.turnedDeg), Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Stat("倾角", if (snap.tiltDeg.isNaN()) "—" else "%.2f°".format(snap.tiltDeg), Modifier.weight(1f))
                    Stat("陀螺", "%.0f Hz".format(snap.gyroHz), Modifier.weight(1f))
                    Stat("重锚", "%d 次".format(snap.anchors), Modifier.weight(1f))
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (snap.phase == HoldSession.Phase.HOLDING) {
            Row(Modifier.fillMaxWidth()) {
                ActionButton(
                    "重锚（对准后点）",
                    AppCard,
                    Modifier.weight(1f),
                    onClick = onReanchor,
                )
                Spacer(Modifier.width(10.dp))
                ActionButton("结束", AppWarn, Modifier.weight(1f), onClick = onFinish)
            }
        } else if (snap.phase == HoldSession.Phase.DONE) {
            exportPath?.let {
                Text("已保存：$it", color = AppDim, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.height(6.dp))
            }
            Row(Modifier.fillMaxWidth()) {
                ActionButton("再来一次", AppCard, Modifier.weight(1f), onClick = onReset)
                Spacer(Modifier.width(10.dp))
                ActionButton("回台架", AppCard, Modifier.weight(1f), onClick = onBackBench)
            }
        }
        Spacer(Modifier.height(14.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = AppCard)) {
            Column(Modifier.padding(12.dp)) {
                Text("操作说明", color = AppText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(8.dp))
                HoldHint("用途", "守住一个已知方向：星图/太阳解出真北后，用蓝针把手机对准真北并按此锁定，之后走动、转身都能靠指针找回同一方向。适合放样、拉线、对天线等需要“保持指向”的场合。")
                HoldHint("结果解读", "「已守」越长漂移越大：估计漂移 0.06°/min 对应 1 分钟约 0.06°。偏差读数 <0.5° 属于可用，>2° 建议重新锚定。红针与蓝针的夹角就是当前磁干扰 + 磁偏角。")
                HoldHint("1 锁定", "把手机指向要守住的方向，端稳 ≥0.5 秒，等提示变绿后按「锁定」。锁定瞬间的指向就是零点。")
                HoldHint("2 指针", "蓝针一直指回锁定方向：让蓝针转到表盘正上方，手机就对准了。底部「→ 向右转 X°」是还差的角度。")
                HoldHint("3 读数", "「已守」是锁定后经过的时间；「估计漂移」按陀螺零偏估算，越久越大。")
                HoldHint("4 何时重锚定", "走动/被碰到/超过 60 秒，或指针明显跑偏时：按「重新锚定」在静止状态重新取零点。")
                HoldHint("5 注意", "持握方式尽量和锁定时一致；手机发烫、靠近磁铁会加速漂移。红针是磁北，只作参考。")
            }
        }

        Spacer(Modifier.height(16.dp))

        if (snap.phase != HoldSession.Phase.HOLDING && snap.phase != HoldSession.Phase.DONE) {
            // 说明行与按钮分开；按钮回调传函数引用（同一实例），避免每 40 ms 重建导致点击丢失
            Text(
                if (snap.canLock) "已静止 %s，可以锁定".format(fmtStable(snap.stableMs))
                else "先握住别动… %s".format(fmtStable(snap.stableMs)),
                color = if (snap.canLock) AppOk else AppWarn,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            ActionButton(
                "锁定",
                if (snap.canLock) AppAccent else AppCard,
                Modifier.fillMaxWidth(),
                onClick = onLock,
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

private fun fmt(v: Double?): String = if (v == null || v.isNaN()) "—" else "%.2f°".format(v)

private fun fmtStable(ms: Long): String = "%.1f s".format(ms / 1000.0)

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, color = AppDim, fontSize = 10.sp)
        Text(value, color = AppText, fontSize = 13.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
private fun ActionButton(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(56.dp)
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

/** 北针盘：外圈刻度 + 一根指针 + 倾角提示。 */
@Composable
private fun HoldDial(bearingScreenDeg: Double, tiltDeg: Double, magNorthScreenDeg: Double = Double.NaN) {
    Canvas(Modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy) * 0.92f
        drawCircle(AppCard2, radius = r, center = Offset(cx, cy))
        drawCircle(AppDim.copy(alpha = 0.35f), radius = r, center = Offset(cx, cy), style = Stroke(1.5f))
        drawCircle(AppDim.copy(alpha = 0.25f), radius = r * 0.72f, center = Offset(cx, cy), style = Stroke(1f))
        // 刻度
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            val inner = r * (if (i % 3 == 0) 0.84f else 0.90f)
            drawLine(
                AppDim.copy(alpha = 0.5f),
                Offset(cx + (r * sin(a)).toFloat(), cy - (r * cos(a)).toFloat()),
                Offset(cx + (inner * sin(a)).toFloat(), cy - (inner * cos(a)).toFloat()),
                strokeWidth = if (i % 3 == 0) 2.5f else 1.2f,
            )
        }
        // 指针
        if (!bearingScreenDeg.isNaN()) {
            val a = Math.toRadians(bearingScreenDeg)
            val dirX = sin(a)
            val dirY = -cos(a)
            val tipX = cx + (r * 0.80f * dirX).toFloat()
            val tipY = cy + (r * 0.80f * dirY).toFloat()
            val tailX = cx - (r * 0.26f * dirX).toFloat()
            val tailY = cy - (r * 0.26f * dirY).toFloat()
            drawLine(AppAccent, Offset(tailX, tailY), Offset(tipX, tipY), strokeWidth = 7f)
            drawCircle(AppAccent, radius = 9f, center = Offset(tipX, tipY))
            val wing = r * 0.16f
            val path = Path().apply {
                moveTo(tipX, tipY)
                lineTo(
                    tipX - (wing * cos(a) + wing * 0.6f * dirX).toFloat(),
                    tipY - (-wing * sin(a) + wing * 0.6f * dirY).toFloat(),
                )
                lineTo(
                    tipX - (wing * cos(a) - wing * 0.6f * dirX).toFloat(),
                    tipY - (-wing * sin(a) - wing * 0.6f * dirY).toFloat(),
                )
                close()
            }
            drawPath(path, AppAccent)
        }
        // 磁北针（红）：磁力计+重力独立算出，显示当前磁场环境；与锁定真北的夹角=磁干扰
        if (!magNorthScreenDeg.isNaN()) {
            val am = Math.toRadians(magNorthScreenDeg)
            val mx = sin(am)
            val my = -cos(am)
            val mTip = Offset(cx + (r * 0.92f * mx).toFloat(), cy + (r * 0.92f * my).toFloat())
            val mTail = Offset(cx - (r * 0.10f * mx).toFloat(), cy - (r * 0.10f * my).toFloat())
            drawLine(AppBad, mTail, mTip, strokeWidth = 4f)
            drawCircle(AppBad, radius = 6f, center = mTip)
            // 尾巴小三角，区分于主针
            drawCircle(AppBad.copy(alpha = 0.25f), radius = r * 0.92f, center = Offset(cx, cy), style = Stroke(1f))
        }
        drawCircle(AppText, radius = 6f, center = Offset(cx, cy))
        // 倾角提示（>5° 时）
        if (!tiltDeg.isNaN() && tiltDeg > 5.0) {
            drawCircle(AppWarn.copy(alpha = 0.15f), radius = r, center = Offset(cx, cy))
        }
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(color = AppDim.copy(alpha = 0.15f))
}

@Suppress("unused")
private val unusedPi = PI










@Composable
private fun HoldHint(head: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(head, color = AppText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(body, color = AppDim, fontSize = 10.sp)
    }
}




