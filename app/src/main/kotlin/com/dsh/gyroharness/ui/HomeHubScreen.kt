// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dsh.gyroharness.R

/**
 * 首页：标志 + 名称 + 版本 + dsh 徽章，大面积留白，
 * 底部横排四个入口（原理 / 使用 / 状态 / 关于）。
 */
@Composable
fun HomeHubScreen(
    appName: String,
    subtitle: String,
    version: String,
    status: HubStatusSnapshot,
    onOpenStar: () -> Unit,
    onOpenSensors: () -> Unit,
    onOpenSettings: () -> Unit,
    onStatusActive: (Boolean) -> Unit = {},
    onRefreshStatus: () -> Unit = {},
    onSyncNtpStatus: () -> Unit = {},
    onGnssSync: () -> Unit = {},
    onManualSync: (Long) -> Unit = {},
    onOpenCapture: () -> Unit = {},
    onOpenSessions: () -> Unit = {},
) {
    var sheet by remember { mutableStateOf<String?>(null) }
    val statusActive = sheet == "状态"
    LaunchedEffect(statusActive) { onStatusActive(statusActive) }
    DisposableEffect(Unit) { onDispose { onStatusActive(false) } }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        // ---------------- 上方大幅留白 ----------------
        Spacer(Modifier.weight(1f))

        // ---------------- 身份区 ----------------
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(104.dp)
            Text(
                appName,
                color = AppText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 8.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "BEICHEN STAR CHART",
                color = AppDim,
                fontSize = 11.sp,
                letterSpacing = 5.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = AppDim.copy(alpha = 0.75f), fontSize = 10.5.sp)
            Spacer(Modifier.height(14.dp))
            Text(
                "v$version · 开源版 · GPL-3.0",
                color = AppDim,
                fontSize = 11.sp,
            )
            Spacer(Modifier.height(16.dp))
            Image(
                painter = painterResource(R.drawable.dsh_badge),
                contentDescription = "powered by dsh",
                modifier = Modifier.height(24.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text("由 DeepSeek Harness 构建", color = AppDim.copy(alpha = 0.7f), fontSize = 9.5.sp)
        }

        // ---------------- 下方留白（比上方更大）----------------
        Spacer(Modifier.weight(1.35f))

        // ---------------- 底部横排四入口 ----------------
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HubButton("▤", "原理说明", Modifier.weight(1f)) { sheet = "原理" }
            HubButton("☰", "使用说明", Modifier.weight(1f)) { sheet = "使用" }
            HubButton("◉", "状态聚合", Modifier.weight(1f)) { sheet = "状态" }
            HubButton("ⓘ", "关于", Modifier.weight(1f)) { sheet = "关于" }
        }
        Spacer(Modifier.height(18.dp))
    }

    when (sheet) {
        "原理" -> HubDialog("原理", onClose = { sheet = null }) {
            HubLine("三条解算链路", "① 星图：星点匹配得相机姿态，姿态+站点纬度→真北，按恒星时反解 UTC；② 日月：天体方向+重力两矢量定姿→真北，按高度随时间变化反解 UTC；③ 两体：多个日月包的高度残差拟合天顶偏差。")
            HubLine("天顶方向", "三件事都依赖同一个「天顶」（重力方向）。作用顺序固定：加速度零偏 → 设备系转相机系 → 相机↔IMU 外参 → 星垂。任一项错了，天顶就歪，真北与时间一起偏。")
            HubLine("误差换算是多少", "天顶 0.25° ↔ 时间约 60 秒；天顶 1.8° ↔ 盲对时约 8 分钟。加速度零偏 0.3 m/s² ≈ 天顶 1.8°。")
            HubLine("盲对时", "时间只来自天文几何，不依赖网络或被改过的系统时钟；手机钟仅用于选分支与显示偏差，NTP 只用来把「参考时刻」修正到真 UTC。")
            HubLine("星垂为什么只管星图", "星垂是设备系小倾角修正，标的正是星图分支解的残余天顶误差（含岁差/章动残差），日月高度路径不体现该误差，所以日月/两体/水镜分支都不用它。")
            HubLine("手眼外参与两体拟合", "手眼标定只用「星点姿态+陀螺帧间转动」求相机↔IMU 旋转（纯几何，不用重力/星垂/天文模型）；两体拟合用「日月视高度残差」求天顶偏差。两者物理量不同，不可互相替代，也不能拿一个去覆盖另一个。")
            HubLine("陀螺守北", "解出一次真北后，陀螺积分跟踪转动，60 秒内保持指向；陀螺只测转动，零点必须由天光或系统方位提供。")
            HubLine("星历（DE440s）", "APK 内置 NASA/JPL DE440s（32.7 MB，未压缩，启动自动校验 SHA-256 并复制到应用目录），提供太阳、月亮与五大行星的精确位置；缺失/损坏时自动回退旧 Meeus/根数模型。所有太阳系天体统一走 TOD 地心/站心口径（站心视差用 WGS84 椭球）。")
            HubLine("恒星表与自行", "默认使用 hybrid 星表（HYG v41 按自行传播到 J2026.5 参考历元），并可在 J2000 / J2016 之间切换；解算时按拍摄时刻继续传播恒星自行，三套星表在当前数据上差异亚米/百分之一角秒级。")
            HubLine("IMU 陀螺零偏（任意姿态拟合）", "不再要求六面正对/平放 60 秒：任意稳定朝向静置采集，至少 6 个、建议 8–12 个。模型 a_i = b + g·u_i（|u_i|=1），用 Levenberg–Marquardt 最小化径向残差 Σ(||a_i−b||−g)²，同时拟合零偏 b 与重力模长 g；不需要姿态角度。只拟合 b+g，加速度计 3×3 刻度/轴间仍归 AccelMap/星空自标定；抖动大、方向覆盖不足或残差大时会警告。")
            HubLine("内参（现成 calibration 优先）", "相机内部几何 fx/fy/cx/cy 与畸变决定星点像素→方向的映射。本机 cam0 已有相机硬件提供的现成内参（Android Camera2 LENS_INTRINSIC_CALIBRATION，CameraProbe.resolveIntrinsics 按实际分辨率缩放，来源标为 calibration），不是未标定；之前已核实它的畸变对当前 cam0 星光匹配影响很小，通常无需重标。其它 cam 暂时没有做验证，不能直接套用 cam0 的畸变参数。只有模组维修/更换、对焦异常或内参来源不是 calibration 时才需要点阵重标（或评测需要）。App 内置 A4 点阵资产（9 列×13 行=117 点、间距 20 mm、点径 3.6 mm；PDF 第 1 页只有纯点阵可打印，说明在第 2 页），可导出 PDF/PNG 到 下载/StarPosition 或直接打开 PDF；重标时标定页「内参标定（点阵）」采集 12 帧后生成 cal-*.zip，桌面运行 tools/calibrate_intrinsics.py 得 calibration.json（或 calibration-cam<id>.json），放到手机外部/内部 files 目录后重开生效，且会优先于硬件内参；当前桌面工具只拟合 fx/fy/cx/cy（畸变按 0）。")
            HubLine("参考系修正", "ICRS→TOD 岁差必须用正向岁差矩阵并叠加章动；真天顶赤纬本身就是天文/大地纬度，不能再做地心→大地转换。星垂 dt 与相机↔IMU 外参都只修正模型天顶，不能代替星历/参考系正确性。")
            HubLine("天顶误差示意", "用真实星光包原始亮度图叠加当帧 RA/Dec 网格、模型估计天顶（橙十字）、GNSS 真天顶（青十字）、星对矢量天顶（紫菱形）、最亮 5 颗匹配星与右下放大误差矢量；显示 E/N、Δθ、像面偏移与逐星残差。它是诊断/审计工具，不参与解算、不改标定；无 GNSS 真值时只显示相对离散并明确标注“非真误差”。")
        }

        "使用" -> HubDialog("使用说明", onClose = { sheet = null }) {
            HubLine("① 站点", "「星图」页填经纬度（六位小数，或用当前位置）。纬度决定姿态，经度决定时间。")
            HubLine("①·对时（可选）", "启动会自动 NTP 对时。打开状态聚合时实时检测 GNSS 时间可信度：若时钟陈旧且 GPS 通过安全闸（已授权、系统 GPS 开启、来源为实时 gps 定位且龄期 ≤15 s、精度 ≤50 m、参与定位卫星 ≥4、GNSS 完整性 OK、UTC 合理），并且设置里「GNSS 可信自动对时」开启，则自动用 GNSS UTC 对时一次（单调时钟外推，基础不确定度 ±100–400 ms）。也可在状态聚合点「GNSS对时」（仅可信时可用）或「手动对时」输入准确 UTC；设置 → NTP 对时 可开关自动 GNSS 对时并查看/触发可信对时。网络定位/旧位置/过期/弱信号/跳变一律拒绝。")
            HubLine("② 标定顺序", "设置 → 标定：IMU 陀螺零偏（任意姿态拟合，点开全屏页，至少 6 个/建议 8–12 个稳定姿态，保存后才覆盖旧零偏）→ 相机↔IMU 外参（星图手眼）→ 两体天顶拟合/星垂评估 →「非星空外参」内：垂线外参采集（拍 8 帧）/垂线外参评估（选线）→「成对 Profile 管理/切换」独立卡（切换/冻结/新星垂拟合）→「内参标定（点阵）」。旧 60 s 平放与六面法入口已隐藏，仅保留旧数据兼容；当前值显示在 IMU 陀螺零偏（任意姿态拟合）卡片下。")
            HubLine("②b 内参标定（点阵）怎么拍/导出/打印", "先看「设置 → 标定 → 内参标定（点阵）」顶部当前内参：本机 cam0 来源已是 calibration（相机硬件）且已验证畸变对星光匹配影响很小，一般无需操作；其它 cam 未验证。只有确实需要重标时才用下方流程：点「导出点阵 PDF（打印）」或「导出点阵 PNG」（写入 下载/StarPosition），或点「打开/打印点阵 PDF」交给系统 PDF/分享面板；打印选 A4、100% 比例、不要缩放。点「开始内参标定（采集 12 帧）」会自动进入完整采集页开始手动逐帧内参采集（AE/AF 自动，1 s/ISO 3200），每帧换俯仰/左右/距离、点阵占画面 1/2 以上，停稳后按「拍一帧」，共 12 帧打包成 cal-*.zip。把 zip 交给桌面：`python gyro-harness/tools/calibrate_intrinsics.py <zip> --cols 9 --rows 13 --spacing-mm 20` 生成 calibration.json；放手机 `/sdcard/Android/data/com.dsh.gyroharness/files/calibration.json`（外部优先，也支持内部 files/ 或 calibration-cam0.json），重开采集/标定页后当前内参应显示 calibration（文件优先于硬件内参）。")
            HubLine("③ 对准与模式", "先看「陀螺罗盘」页找方向，再到「星图」页选模式：自动 / 找星 / 月亮 / 太阳（须装 ND 滤镜）。状态提示稳定后按「拍一帧并解算」。")
            HubLine("④ 看结果", "解出后显示真北方位、UTC、与本机时间的偏差；「送入守北」可把真北交给陀螺跟踪 60 秒。")
            HubLine("⑤ 拍星技巧", "三脚架固定、曝光 1–2 s、ISO 3200 起；画面里至少有 8 颗可辨星点；曝光期间别碰手机（晃动帧会被剔除）。太阳/月亮用自适应曝光，太阳必须加 ND 滤镜。")
            HubLine("⑥ 解算失败怎么看", "提示会区分原因：没找到可用帧 / 重力方向解不出（IMU 数据不足）/ 匹配 0 颗（对地或拖线）/ 匹配不足 5 颗（星太少）。按提示调整后重拍。")
            HubLine("⑦ 采集包", "「完整采集页」拍的多帧包会存为 zip；前缀 sun-/moon-/star-/ext- 区分类型；「采集包与解算」可多选联解并导出报告。解算默认使用当前 active profile（外参+星垂成对配置），旧包内的历史标定快照不会覆盖新配置。")
            HubLine("⑧ 常用站点", "「站点与对准」下面是常用站点列表：点「＋ 添加」手动输入名称/纬度/经度（坐标以当前站点预填、可改），点「导入文件」从系统文件选择器选文本或 JSON（文本每行「名称,纬度,经度」，# 开头为注释；JSON 为 [{\"name\":…,\"lat_deg\":…,\"lon_deg\":…}] 或 {\"sites\":[…]}）。点列表里的站点即切换为当前站点，点「删除」移除；列表保存在本机 files/sites.json，重启不丢。")
            HubLine("⑨ 参考 GNSS 与当前站点对照", "解算结果同时给出两套值：主结果用「当前站点」解；若包内带有可信 GNSS 真值（只认 GPS/GNSS 卫星定位，network 与 last-known 不算），会用同一帧、同一标定、把参考 GNSS 坐标当作站点再解一遍，列在「解算站点对照」里，并给出 Δ真北、ΔUTC。没有可信 GNSS 真值时只显示当前站点结果并注明原因。")
            HubLine("⑩ 当前标定 vs 包内历史快照", "包内 solve_snapshot 记录采集当时的外参/星垂/零偏/map/站点/NTP 钟差，仅作历史追溯与跨终端复核；本机解算默认使用当前 active profile（成对切换的外参+星垂），避免参考系/岁差修复前的旧包快照把新标定覆盖回旧值。新包的帧时间使用曝光中点修正 UTC（含采集时 NTP 偏移）；旧包回退墙钟+当前钟差。")
            HubLine("⑪ 复算前检查", "确认当前 active profile 是预期配置（成对 Profile 页可看/切换/冻结）；新包的时间戳/星历自洽；跨终端复算时目标 App 版本与星表一致，包内快照仅作参考。")
            HubLine("⑫ 太阳/月亮的竖持提醒", "太阳/月亮要举机仰拍：手机接近竖持时，机头（设备 +Y）几乎指向天顶，机头方位对倾角极敏感。结果会标注「⚠ 拍摄时手机接近竖持…」并自动禁用北向指示/守北/罗盘锁定；此时可参考结果里的「相机镜头朝向」或把手机水平持稳（屏幕朝上、镜头对天）再拍，北向指示才可靠。太阳/月亮的对时 σ 已计入重力散布（实测太阳举拍常差数分钟，低空时更明显）。")
            HubLine("⑬ 天顶误差示意怎么看", "入口在「星图」页顶部状态条 →「天顶误差示意」。选择数据包、翻帧/翻包；点图或「全屏」进入大星野沉浸查看，系统锁定方向时点「旋转画面 90°」可连续 0→90→180→270→0 旋转；支持导出当前帧 PNG 与当前包 CSV。没有可信 GNSS 真值时不会伪造真天顶/误差，只显示相对均值离散并警告。")
            HubLine("⑭ 星历与状态聚合", "首页「状态聚合」会显示当前星历：DE440s 自动启用（来源/校验/32.7 MB）或旧星历回退原因。一般无需手动操作；首次安装/升级启动时会自动从 APK 内置资源复制并校验，之后直接复用。")
        }

        "状态" -> HubDialog("状态聚合", onClose = { sheet = null }) {
            StatusPanelContent(
                snap = status,
                onRefresh = onRefreshStatus,
                onSyncNtp = onSyncNtpStatus,
                onGnssSync = onGnssSync,
                onManualSync = onManualSync,
                onOpenCapture = onOpenCapture,
                onOpenSessions = onOpenSessions,
            )
        }

        "关于" -> HubDialog("关于", onClose = { sheet = null }) {
            HubLine("版本", "v$version")
            HubLine("工程", "由 DeepSeek Harness（dsh）驱动开发；采集与解算数据全部留在本机。")
            HubLine("精度", "真北：星图法 0.1° 量级；太阳法受重力参考限制约 0.5°。时间：太阳法实测 40 秒级。")
            HubLine("注意", "太阳模式必须使用 ND 滤镜，禁止裸镜头直视太阳；解算前后请保持静止以便锁定指针零点。")
            HubLine("快捷", "「陀螺罗盘」页做传感器自检；「设置」页含夜间模式与守北/寻北测试。")
        }
    }
}

@Composable
private fun HubButton(
    glyph: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .height(62.dp)
            .background(AppCard, RoundedCornerShape(13.dp))
            .clickable { onClick() }
            .padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(glyph, color = AppAccent, fontSize = 13.sp)
        Spacer(Modifier.height(5.dp))
        Text(label, color = AppText, fontSize = 10.5.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun HubDialog(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        androidx.compose.material3.Card(
            Modifier.fillMaxWidth().padding(20.dp),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = AppCard),
        ) {
            Column(
                Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = AppText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "关闭",
                        color = AppAccent,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { onClose() },
                    )
                }
                Spacer(Modifier.height(12.dp))
                content()
                Spacer(Modifier.height(6.dp))
                Text("powered by dsh", color = AppDim, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun HubLine(head: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(head, color = AppText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(body, color = AppDim, fontSize = 10.5.sp)
    }
}
