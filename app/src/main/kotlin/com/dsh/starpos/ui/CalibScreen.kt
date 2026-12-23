// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.starpos.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 标定页：IMU 零偏 / 相机-IMU 外参 / 星垂。
 *
 * 三项都只影响「天顶方向」，从而影响盲对时（天顶偏 1.8° ≈ 时间差 8 分钟）。
 */
@Composable
fun CalibScreen(
    accelBiasText: String,
    gyroBiasText: String,
    extrinsicText: String,
    starVerticalText: String,
    imuCollecting: Boolean,
    imuProgress: Double,
    imuResult: String?,
    onStartImu: () -> Unit,
    onCancelImu: () -> Unit,
    onOpenCapture: () -> Unit,
    onRunExtrinsic: () -> Unit,
    pendingExtrinsic: Boolean = false,
    onConfirmExtrinsic: () -> Unit = {},
    onCancelExtrinsic: () -> Unit = {},
    twoBodyText: String?,
    onRunTwoBody: () -> Unit,
    onWriteTwoBody: () -> Unit,
    svEvalText: String?,
    svSelected: Set<String>,
    svBundles: List<String>,
    onToggleSvBundle: (String) -> Unit,
    onEvalSv: () -> Unit,
    onWriteSv: () -> Unit,
    twoBodySelected: Set<String>,
    onToggleTwoBodyBundle: (String) -> Unit,
    sixFaceActive: Boolean,
    sixFaceFace: Int,
    sixFaceText: String?,
    sixFaceProgress: Double,
    onStartSixFace: () -> Unit,
    sixFaceAwaiting: Boolean,
    onContinueSixFace: () -> Unit,
    onCancelSixFace: () -> Unit,
    onBack: () -> Unit,
    onOpenPlumbTool: () -> Unit = {},
    onOpenProfiles: () -> Unit = {},
    onOpenBiasCalib: () -> Unit = {},
    intrinsicsText: String = "未加载",
    onStartIntrinsicCapture: () -> Unit = {},
    onStartPlumbCapture: () -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("← 设置", color = AppAccent, fontSize = 12.sp, modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.weight(1f))
            Text("标定", color = AppText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(40.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "三项标定共同决定「天顶方向」，天顶偏 1.8° 会让盲对时差约 8 分钟。",
            color = AppDim,
            fontSize = 10.sp,
        )

        Spacer(Modifier.height(12.dp))

        // ---------------- IMU 陀螺零偏（任意姿态拟合，替代旧 60 s / 六面法 UI） ----------------
        SectionCard(
            title = "IMU 陀螺零偏（任意姿态拟合）",
            subtitle = "至少 6 个、建议 8–12 个稳定姿态",
            defaultExpanded = true,
            subtitleColor = AppAccent,
        ) {
            Text("当前 IMU 陀螺零偏：$accelBiasText", color = AppOk, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "不再要求六个正交面：任意稳定朝向各静置采集一次即可；同时拟合零偏 b 与重力模长 g（LM 径向残差）。" +
                    "只拟合 b+g，不含加速度计刻度/轴间（仍由 AccelMap/星空自标定）。保存前不会覆盖当前零偏。",
                color = AppDim, fontSize = 10.sp, lineHeight = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            Btn("打开 IMU 陀螺零偏标定（全屏）", AppCard2) { onOpenBiasCalib() }
        }

        Spacer(Modifier.height(10.dp))

        // ---------------- 外参 ----------------
        SectionCard(title = "相机 ↔ IMU 外参", subtitle = extrinsicText, subtitleColor = AppOk) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("当前：", color = AppDim, fontSize = 11.sp)
                Text(extrinsicText, color = AppOk, fontSize = 11.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "需要 8 帧：三脚架固定，每帧换角度（左右 3 次、俯仰 3 次、绕光轴滚转 2 次），" +
                    "每帧转 3–15° 并停稳再拍。全部在「完整采集页 → 标定」里完成，拍满自动打包。",
                color = AppDim,
                fontSize = 10.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) { Btn("去拍 8 帧（自动开始）", AppCard2) { onOpenCapture() } }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) { Btn("解算最新标定包", AppCard2) { onRunExtrinsic() } }
            }
            if (pendingExtrinsic) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "解算结果与现有外参的天顶映射差超过 3° 门限，默认不写入。确认可靠后再强制写入。",
                    color = AppWarn, fontSize = 10.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f)) { Btn("取消（保留现有）", AppCard2) { onCancelExtrinsic() } }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) { Btn("强制写入（二次确认）", AppWarn, dark = true) { onConfirmExtrinsic() } }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ---------------- 内参标定（点阵） ----------------
        SectionCard(title = "内参标定（点阵）", subtitle = "现成 calibration 优先 · 点阵重标可选", subtitleColor = AppOk) {
            Text("当前内参：$intrinsicsText", color = AppOk, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "本机 cam0 已有相机硬件提供的现成内参（Camera2 LENS_INTRINSIC_CALIBRATION，来源标为 calibration，按实际分辨率缩放）；之前已核实其畸变对当前 cam0 的星光匹配影响很小，通常无需重标。其它 cam 暂未验证（勿直接把 cam0 的参数套过去）。" +
                    "仅当模组维修/更换、对焦异常或内参来源不是 calibration 时，才需要按下方 12 帧点阵流程重标（桌面生成的 calibration.json 会优先于硬件内参）。",
                color = AppDim, fontSize = 10.sp, lineHeight = 14.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "点阵图规格：A4、9 列×13 行共 117 点、间距 20 mm、点径 3.6 mm；PDF 第 1 页只有纯点阵（可打印），说明在第 2 页。打印必须 A4、100% 比例、不要缩放。",
                color = AppDim, fontSize = 10.sp, lineHeight = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) {
                    Btn("导出点阵 PDF（打印）", AppCard2) {
                        CalibrationPatternExport.export(context, CalibrationPatternExport.PDF)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    Btn("导出点阵 PNG", AppCard2) {
                        CalibrationPatternExport.export(context, CalibrationPatternExport.PNG)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) {
                    Btn("打开/打印点阵 PDF", AppCard2) { CalibrationPatternExport.openForPrint(context) }
                }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    Btn("开始内参标定（采集 12 帧）", AppCard2) { onStartIntrinsicCapture() }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "流程（按 PROGRESS §22 / §47 / §123）：导出并打印点阵 → 点「开始内参标定」进入完整采集页自动开始：手动逐帧 12 帧、AE/AF 自动（1 s/ISO 3200）；" +
                    "点阵放 0.5–1.5 m、占画面 1/2 以上，每帧换俯仰/左右/距离并停稳按「拍一帧」。拍完生成 cal-*.zip。" +
                    "把 zip 交给桌面 Python：`python gyro-harness/tools/calibrate_intrinsics.py <cal-*.zip> --cols 9 --rows 13 --spacing-mm 20` → 得 calibration.json；" +
                    "放到 `/sdcard/Android/data/com.dsh.gyroharness/files/calibration.json`（或内部 files/；主摄也可用 calibration-cam0.json），重开采集/标定页后预检来源应变为 calibration。" +
                    "当前只拟合 fx/fy/cx/cy，畸变参数按 0 处理；适用场景：相机模组维修/更换、对焦异常、内参来源不是 calibration。",
                color = AppDim, fontSize = 10.sp, lineHeight = 14.sp,
            )
        }

        Spacer(Modifier.height(10.dp))

        // ---------------- 星垂 ----------------
        SectionCard(title = "两体天顶拟合", subtitle = twoBodyText?.let { "见下方结果" } ?: "日/月包 → 残余天顶") {
            Text(
                "用多个日/月采集包的视高度残差反推天顶偏差。需要 ≥3 个方位不同的包（理想覆盖 ≥120°）。" +
                    "参考时间未校准（GNSS/NTP）时钟差会混进结果，只能粗估、不要写盘。",
                color = AppDim, fontSize = 10.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text("选择参与拟合的包（不选=全部）：", color = AppDim, fontSize = 10.sp)
            svBundles.filter { it.startsWith("sun-") || it.startsWith("moon-") }.take(12).forEach { name ->
                Row(
                    Modifier.fillMaxWidth().clickable { onToggleTwoBodyBundle(name) }.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (twoBodySelected.contains(name)) "☑" else "☐",
                        color = if (twoBodySelected.contains(name)) AppAccent else AppDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(name, color = if (twoBodySelected.contains(name)) AppText else AppDim, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) { Btn("开始拟合", AppCard2) { onRunTwoBody() } }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) { Btn("写入（已校时）", AppCard2) { onWriteTwoBody() } }
            }
            twoBodyText?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = AppText, fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(10.dp))

        SectionCard(title = "星垂评估", subtitle = starVerticalText, subtitleColor = AppOk) {
            Text(
                "当前星垂：$starVerticalText。可勾选日/月包（高度残差法）或星包（星图天顶法，已含 ICRS→TOD 岁差/章动修正）做自评估；" +
                    "两者都有时写入优先用星图天顶法。",
                color = AppDim, fontSize = 10.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text("选择数据来源（不选=全部）：", color = AppDim, fontSize = 10.sp)
            svBundles.filter { it.startsWith("sun-") || it.startsWith("moon-") || it.startsWith("star-") }.take(16).forEach { name ->
                Row(
                    Modifier.fillMaxWidth().clickable { onToggleSvBundle(name) }.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (svSelected.contains(name)) "☑" else "☐",
                        color = if (svSelected.contains(name)) AppAccent else AppDim,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(name, color = if (svSelected.contains(name)) AppText else AppDim, fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) { Btn("评估星垂", AppCard2) { onEvalSv() } }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) { Btn("写入评估值", AppCard2) { onWriteSv() } }
            }
            svEvalText?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = AppText, fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(10.dp))
        SectionCard(title = "非星空外参", subtitleColor = AppAccent) {
            Text(
                "双铅垂线法：用室内/夜间可拍的两根垂线（非星空）求外参候选。先「垂线外参采集」拍 8 帧（室内挂两根细线/重物，间距 20–50 cm，三脚架固定，每帧换俯仰/滚转、两线同框、停稳按「拍一帧」；80 ms/ISO1600，只打包不改外参）；" +
                    "再到「垂线外参评估」逐帧点两根线的端点，解算候选外参（只保存候选/可创建 profile，不自动覆盖 active）。",
                color = AppDim, fontSize = 10.sp, lineHeight = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) { Btn("垂线外参采集", AppCard2) { onStartPlumbCapture() } }
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) { Btn("垂线外参评估", AppCard2) { onOpenPlumbTool() } }
            }
        }

        Spacer(Modifier.height(10.dp))
        SectionCard(title = "成对 Profile 管理/切换", subtitleColor = AppAccent) {
            Text(
                "每个 profile 绑定自己的外参和星垂指纹；切换时同时写 active 外参+星垂；冻结禁止改写该 profile；" +
                    "新星垂可在未激活 profile 上先拟合，通过安全闸后再切换。默认解算使用当前 active profile。",
                color = AppDim, fontSize = 10.sp, lineHeight = 14.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) { Btn("打开成对 Profile 管理/切换", AppCard2) { onOpenProfiles() } }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Btn(label: String, color: Color, dark: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(color, RoundedCornerShape(12.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (dark) Color(0xFF070B12) else AppText, fontSize = 12.sp)
    }
}


