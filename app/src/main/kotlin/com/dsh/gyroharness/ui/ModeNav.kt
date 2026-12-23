// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 模式导航条：台架 / 寻北 / 守北 / 星图 四个入口。
 *
 * 之前每个页面只有「← 台架」，从寻北/守北/星图之间无法直达，
 * 必须绕回台架——现场用起来很别扭（尤其"星图解出真北 → 去守北"这条主链）。
 *
 * @param current 当前模式：0=台架 1=寻北 2=守北 3=星图
 */
@Composable
fun ModeNav(
    current: Int,
    onBench: () -> Unit,
    onNorth: () -> Unit,
    onHold: () -> Unit,
    onStar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        0 to "台架",
        1 to "寻北",
        2 to "守北",
        3 to "星图",
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        items.forEach { (mode, label) ->
            val here = mode == current
            Text(
                text = if (here) "· $label ·" else label,
                color = if (here) AppAccent else AppDim,
                fontSize = 12.sp,
                modifier = Modifier
                    .background(
                        if (here) AppCard2 else androidx.compose.ui.graphics.Color.Transparent,
                        RoundedCornerShape(8.dp),
                    )
                    .clickable(enabled = !here) {
                        when (mode) {
                            0 -> onBench()
                            1 -> onNorth()
                            2 -> onHold()
                            3 -> onStar()
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            )
            Spacer(Modifier.width(2.dp))
        }
    }
}
