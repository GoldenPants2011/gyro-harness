// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 可折叠分组卡：标题行常显，内容可收起。
 *
 * 现场用手机时，屏幕上同时铺满"参数 / 站点 / 对准 / 结果"会分不清主次；
 * 把不常改的东西收进抽屉，主流程（拍 → 解 → 指针）就一直在视野里。
 */
@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    defaultExpanded: Boolean = false,
    badge: String? = null,
    subtitleColor: Color = AppDim,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by remember { mutableStateOf(defaultExpanded) }
    Card(
        Modifier.fillMaxWidth().animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = AppCard),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    color = AppText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.width(8.dp))
                if (badge != null) {
                    Text(
                        badge,
                        color = AppAccent,
                        fontSize = 10.sp,
                        modifier = Modifier
                            .background(AppCard2, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (subtitle != null && !expanded) {
                    Text(subtitle, color = subtitleColor, fontSize = 10.sp)
                    Spacer(Modifier.width(8.dp))
                }
                // 标签折叠图标稍微加大（11→14sp / 20dp 触控区域），便于现场一眼看到展开/收起。
                Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "▾",
                        color = AppDim,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    )
                }
            }
            if (expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    content()
                }
            }
        }
    }
}


// ------------------------------------------------------------------ 底部导航

/**
 * 底部四按钮导航：首页 / 陀螺罗盘 / 星图 / 设置。
 *
 * 之前用顶部文字链（台架/寻北/守北/星图）跳转，现场单手操作很别扭；
 * 底部大按钮才是手机上最顺的位置。
 */
@Composable
fun BottomNavBar(current: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        0 to ("首页" to "◆"),
        1 to ("陀螺罗盘" to "◎"),
        2 to ("星图" to "✳"),
        3 to ("设置" to "≡"),
    )
    Column(Modifier.fillMaxWidth().background(AppCard2)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp)) {
            items.forEach { (index, pair) ->
                val (label, glyph) = pair
                val here = index == current
                Column(
                    Modifier
                        .weight(1f)
                        .background(
                            if (here) AppCard else Color.Transparent,
                            RoundedCornerShape(12.dp),
                        )
                        .clickable(enabled = !here) { onSelect(index) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(glyph, color = if (here) AppAccent else AppDim, fontSize = 15.sp)
                    Text(
                        label,
                        color = if (here) AppAccent else AppDim,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

/**
 * 简洁罗盘盘面：只画"北在屏幕上的角度"一根针（传感器页用）。
 * 星图页解出真北后才有蓝针，这里不叠加，避免两根针互相干扰。
 */
@Composable
fun CompassDial(northScreenDeg: Double, accent: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(cx, cy) * 0.9f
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
        if (!northScreenDeg.isNaN()) {
            val a = Math.toRadians(northScreenDeg)
            val dx = kotlin.math.sin(a).toFloat()
            val dy = -kotlin.math.cos(a).toFloat()
            drawLine(
                accent,
                androidx.compose.ui.geometry.Offset(cx - (r * 0.14f * dx), cy - (r * 0.14f * dy)),
                androidx.compose.ui.geometry.Offset(cx + (r * 0.86f * dx), cy + (r * 0.86f * dy)),
                strokeWidth = 6f,
            )
            drawCircle(
                accent,
                radius = 7f,
                center = androidx.compose.ui.geometry.Offset(cx + (r * 0.86f * dx), cy + (r * 0.86f * dy)),
            )
        }
        drawCircle(AppText.copy(alpha = 0.25f), radius = 3f, center = androidx.compose.ui.geometry.Offset(cx, cy))
    }
}

/** 应用标志：罗盘环 + 北极星。 */
@Composable
fun AppLogo(size: androidx.compose.ui.unit.Dp = 64.dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = minOf(cx, cy) * 0.92f
        drawCircle(AppAccent.copy(alpha = 0.10f), radius = r, center = androidx.compose.ui.geometry.Offset(cx, cy))
        drawCircle(
            AppAccent.copy(alpha = 0.85f),
            radius = r,
            center = androidx.compose.ui.geometry.Offset(cx, cy),
            style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.075f),
        )
        // 内环刻度
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val r1 = r * 0.70f
            val r2 = r * 0.80f
            drawLine(
                AppOk.copy(alpha = 0.55f),
                androidx.compose.ui.geometry.Offset(
                    cx + (r1 * kotlin.math.sin(a)).toFloat(),
                    cy - (r1 * kotlin.math.cos(a)).toFloat(),
                ),
                androidx.compose.ui.geometry.Offset(
                    cx + (r2 * kotlin.math.sin(a)).toFloat(),
                    cy - (r2 * kotlin.math.cos(a)).toFloat(),
                ),
                strokeWidth = r * 0.03f,
            )
        }
        // 地平弧（参考版式：底部一段弧 + 中心刻度）
        drawArc(
            AppAccent.copy(alpha = 0.55f),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = androidx.compose.ui.geometry.Offset(cx - r * 0.86f, cy - r * 0.60f),
            size = androidx.compose.ui.geometry.Size(r * 1.72f, r * 1.5f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(r * 0.045f),
        )
        drawLine(
            AppAccent.copy(alpha = 0.55f),
            androidx.compose.ui.geometry.Offset(cx, cy + r * 0.90f),
            androidx.compose.ui.geometry.Offset(cx, cy + r * 0.72f),
            strokeWidth = r * 0.045f,
        )
        // 四角星（北极星）
        val starOuter = r * 0.56f
        val starInner = r * 0.16f
        val path = androidx.compose.ui.graphics.Path()
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0 - 90.0)
            val rad = if (i % 2 == 0) starOuter else starInner
            val x = cx + (rad * kotlin.math.cos(a)).toFloat()
            val y = cy + (rad * kotlin.math.sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, AppAmber)
        drawCircle(AppOk, radius = r * 0.07f, center = androidx.compose.ui.geometry.Offset(cx, cy))
    }
}


