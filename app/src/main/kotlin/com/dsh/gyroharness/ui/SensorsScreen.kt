// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.gyroharness.harness.HoldSession

/**
 * 电子罗盘页：只显示罗盘与传感器数据（真北不在此页显示）。
 */
@Composable
fun SensorsScreen(
    snap: HoldSession.Snapshot,
    gyroScale: Double,
    calibSummary: String,
    locked: Boolean = false,
    lockedAzDeg: Double = Double.NaN,
    lockedFrom: String = "",
    hasResult: Boolean = false,
    onLockNeedle: () -> Unit = {},
    onUnlockNeedle: () -> Unit = {},
    /** 解算所用采集距现在的分钟数；>5 表示方位已退化，禁止锁定。 */
    resultAgeMin: Double = -1.0,
    /** 人类可读的采集时距。 */
    resultAgeText: String = "—",
) {
    val magHigh = !snap.magB.isNaN() && snap.magB > 65.0
    val magLow = !snap.magB.isNaN() && snap.magB < 25.0
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp),
    ) {
        Spacer(Modifier.height(34.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("电子罗盘", color = AppText, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text(
                when {
                    locked -> "已锁定 · 真北"
                    magHigh -> "磁北（实时）· 磁场偏强"
                    magLow -> "磁北（实时）· 磁场偏弱"
                    else -> "磁北（实时）"
                },
                color = if (locked) AppAccent else if (magHigh || magLow) AppWarn else AppDim,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "真北不在此页显示；请在「星图」解算后查看蓝针。",
            color = AppDim, fontSize = 10.sp,
        )
        Spacer(Modifier.height(14.dp))

        Box(
            Modifier.fillMaxWidth().aspectRatio(1f),
            contentAlignment = Alignment.Center,
        ) {
            CompassDial(
                northScreenDeg = when {
                    locked && !snap.northNeedleDeg.isNaN() -> snap.northNeedleDeg
                    locked && !lockedAzDeg.isNaN() -> lockedAzDeg - snap.turnedDeg
                    else -> snap.magNorthScreenDeg
                },
                accent = if (locked) androidx.compose.ui.graphics.Color(0xFF4C9AFF) else androidx.compose.ui.graphics.Color(0xFFE5484D),
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        }

        val headingDeg = ((-snap.magNorthScreenDeg % 360.0) + 360.0) % 360.0
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Reading(
                if (snap.magNorthScreenDeg.isNaN()) "—" else "%.0f°".format(headingDeg),
                "机头方位",
            )
            Reading(if (snap.magNorthScreenDeg.isNaN()) "—" else quadrant(headingDeg), "象限")
            Reading(
                if (snap.tiltAccelDeg.isNaN()) "—" else "%.1f°".format(snap.tiltAccelDeg),
                "倾角",
            )
            Reading(
                if (snap.tiltAccelDeg.isNaN()) "—" else if (snap.tiltAccelDeg < 3.0) "水平" else "倾斜",
                "水平",
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            Box(
                Modifier.weight(1f).height(42.dp)
                    .background(if ((hasResult && resultAgeMin <= 5.0) || locked) AppCard2 else AppCard, RoundedCornerShape(12.dp))
                    .clickable { if (locked) onUnlockNeedle() else if (hasResult && resultAgeMin <= 5.0) onLockNeedle() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    when {
                        locked -> "解锁（回到磁北）"
                        hasResult && resultAgeMin > 5.0 -> "方位已退化，不可锁定"
                        else -> "锁定解算方位"
                    },
                    color = if ((hasResult && resultAgeMin <= 5.0) || locked) AppAccent else AppDim,
                    fontSize = 11.sp,
                )
            }
        }
        if (locked) {
            Spacer(Modifier.height(6.dp))
            Text(
                "指针已锁定到解算真北 %.2f°（来源：%s）。锁定后指针按陀螺积分跟踪，未锁定前请用磁针定向。".format(lockedAzDeg, lockedFrom.ifBlank { "解算结果" }),
                color = AppAccent, fontSize = 10.sp,
            )
        } else if (hasResult && resultAgeMin > 5.0) {
            Spacer(Modifier.height(6.dp))
            Text(
                "⚠ 方位已退化：解算的是 $resultAgeText 的采集，方位不可用（仅时间可参考），因此不允许锁定指针。",
                color = AppWarn, fontSize = 10.sp,
            )
        } else if (!hasResult) {
            Spacer(Modifier.height(6.dp))
            Text("尚无解算结果：先在「星图」解算一帧，再回来锁定指针。", color = AppDim, fontSize = 10.sp)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (locked) "蓝针指向锁定时刻的真北（陀螺跟踪）；解锁后回到红针磁北。"
                else "红针指向磁北：优先由加速度计+磁力计直接解算（仅其不可用时回退系统融合方位）；未做硬/软磁校准与磁偏角修正，室内金属/磁铁附近不可靠。",
            color = AppDim, fontSize = 10.sp,
        )

        Spacer(Modifier.height(14.dp))
        SectionCard("传感器", defaultExpanded = true) {
            for (row in listOf(
                listOf(
                    "陀螺" to "%.0f Hz".format(snap.gyroHz),
                    "加速度计" to "%.0f Hz".format(snap.accelHz),
                ),
                listOf(
                    "磁场强度" to if (snap.magB.isNaN()) "—" else "%.1f µT".format(snap.magB),
                    "状态" to statusText(snap.phase),
                ),
                listOf(
                    "陀螺尺度" to "%.4f".format(gyroScale),
                    "标定" to calibSummary,
                ),
            )) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    row.forEach { (label, value) ->
                        Column(Modifier.weight(1f)) {
                            Text(label, color = AppDim, fontSize = 9.sp)
                            Text(value, color = AppOk, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        SectionCard("磁场解读", defaultExpanded = true) {
            Text(magVerdict(snap.magB), color = AppText, fontSize = 11.sp)
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Reading(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = AppOk, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Text(label, color = AppDim, fontSize = 9.sp)
    }
}

private fun quadrant(deg: Double): String {
    if (deg.isNaN()) return "—"
    val d = (deg % 360 + 360) % 360
    return when {
        d < 45 || d >= 315 -> "北"
        d < 135 -> "东"
        d < 225 -> "南"
        else -> "西"
    }
}

private fun magVerdict(b: Double): String = when {
    b.isNaN() -> "磁力计不可用"
    b < 25 -> "偏弱（<25 µT）：磁干扰或遮挡，指向可能不可靠"
    b in 25.0..65.0 -> "正常（25–65 µT）"
    else -> "偏强（>65 µT）：附近有磁铁/扬声器/金属，指向不可靠"
}




private fun statusText(phase: com.dsh.gyroharness.harness.HoldSession.Phase): String =
    when (phase) {
        com.dsh.gyroharness.harness.HoldSession.Phase.HOLDING -> "保持中"
        com.dsh.gyroharness.harness.HoldSession.Phase.DONE -> "已结束"
        com.dsh.gyroharness.harness.HoldSession.Phase.ERROR -> "异常"
        else -> "空闲"
    }

