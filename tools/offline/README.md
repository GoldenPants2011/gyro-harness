# 离线批量评测脚本（不必连手机 / 不必装 APK）

纯 JVM（Gradle `:app:offlineEval` + `OfflineEvalMain`），直接读取 zip 采集包。适用于：历史数据批量对时/寻北复评、太阳/月亮对时、星对矢量诊断、内参调用链审计。

## 快速开始

在 `gyro-harness` 目录（或任意目录，路径可绝对/相对）：

```powershell
# 1) 内参/相机调用链静态审计（不跑解算，秒级）
.\tools\offline\inspect-intrinsics.ps1 -Paths 'D:\...\sessions','D:\...\some.zip'

# 2) 星光包批量对时/寻北（对时误差 = 解出UTC - 帧utcMs；输出 star_frames.csv + summary.txt）
.\tools\offline\eval-stars.ps1 -Paths '..\star-positioning\field-inbox\new-20261222','..\star-positioning\field-inbox\new-20261222-0244' -Jobs 6

# 3) 太阳 / 月亮历史包对时（SunFix/MoonFix，天顶 upModelCam 为空自动 gravityAt 回退，同生产 solveBundle）
.\tools\offline\eval-sunmoon.ps1 -Kind sun  -Paths '.\field-inbox-new-20261220' -Jobs 4
.\tools\offline\eval-sunmoon.ps1 -Kind moon -Paths '..\star-positioning\field-inbox\new-20261222' -Jobs 4

# 4) 星对矢量诊断（额外输出 pair_support / pair_total / pair_diff_arcsec）
.\tools\offline\eval-starpair.ps1 -Paths '..\star-positioning\field-inbox\new-20261222' -Jobs 6
```

每个脚本输出目录默认 `docs/diagnostics/offline-<mode>-<时间戳>/`（可用 `-OutDir` 指定）：
- `summary.txt`：有效帧数、平均/中位/最大 |对时误差|、|GNSS UTC 差|、天顶赤纬误差、rms；starpair 还有星对支持数与星对-Wahba 矢量差
- `star_frames.csv` / `sun_frames.csv` / `moon_frames.csv` / `intrinsics.csv`
- `config.txt`：本次实际参数（可复用为下一次 `-PofflineConfig=` 的 config）
- `parts/`：多进程分片原始输出与 worker 日志（排查失败时看这里）

## 常用选项（所有脚本）

| 选项 | 默认 | 说明 |
|---|---|---|
| `-Paths <文件或目录>...` | 必填 | 目录递归收集 zip。stars/starpair 自动排除 sun-/moon-/cal-/ext-/synthetic-；sun 只取 sun-；moon 只取 moon-；显式文件始终接受 |
| `-Jobs N` | 自动 CPU/2，最多 8 | **进程级并行**：启动 N 个独立 JVM，每个分片只加载一次星表/kernel，结果合并。数据量大用 4~8 更快（FieldAnalyzer 非线程安全，所以用进程而不是线程） |
| `-OutDir <dir>` | 自动 docs/diagnostics/offline-... | 输出目录 |
| `-Calib current\|old\|<目录>` | current（docs/diagnostics/active-pair-20261222） | Calibration 目录需含 extrinsic.json / star-vertical.json（可选 accel-bias.json）。`old` = 旧 5.669°+5.677° 基线，用于 A/B |
| `-Catalog hybrid\|j2000\|j2016` | hybrid | 星表（stars-hybrid.bin / stars.bin / stars-j2016.bin）；也可直接写路径 |
| `-NoDE440s` | 关（即默认用 DE440s） | 加此开关回退旧 Meeus/根数，用于 A/B；kernel 默认 app/src/main/assets/de440s.bsp |
| `-StarPair`（stars）/ `eval-starpair.ps1` | 关 | 打开星对矢量（includeStarPairZenith=true） |
| `-MinMatched` `-MaxDecErr` | 5 / 1.0 | stars 有效帧门槛；CSV 里所有帧仍会输出，`valid`=0 的不进 summary |
| `-Lat -Lon` | 30.8 / 120.7 | 星图/通用解算站点；也是太阳/月亮的回退站点。注意默认值是脱敏取整坐标，不是真实采集站点 |
| `-UseTruthSite`（sun/moon） | `eval-sunmoon` 默认 `true`；`run-offline-eval` 默认 `false` | `true`：逐包优先使用包内**可信 GNSS 真值**站点（`provider` 为 gps*/synthetic 且非 last-known）解算太阳/月亮；无真值回退 `-Lat/-Lon`。CSV 末尾增加 `site_lat,site_lon,site_source`（`gnss_truth` / `config` / `config_fallback_no_truth`）。需要固定站点 A/B 时用 `-UseTruthSite:$false -Lat ... -Lon ...` |
| `-NtpOffsetMs` | 0 | 只对没有 `utcExposureMidMs` 的旧包（旧太阳包等）在帧墙钟上加钟差；新包 utc 已含曝光中点修正不加 |

## 说明 / 限制

- 第一次运行会由 Gradle 编译 test 类（约 5~15s）；同一次开发会话内后续每个脚本约 3~10s 启动 Gradle + JVM；真正的数据解算在 worker JVM。批量数据请务必用目录 + `-Jobs`，不要每次处理一个 zip 调一次脚本。
- 星图 `dt_frame_s` = 解出 UTC − 帧 `utcMs`（新包=曝光中点修正 UTC；旧包=墙钟+`NtpOffsetMs`）；`dt_gnss_s` = 解出 UTC − manifest GNSS 真值 `utc_ms`（GNSS 时间戳只到整秒，作为交叉校验参考）。
- 星表/DE440s 由 CLI 进程显式加载；包 manifest 已有内参/零偏优先使用 manifest 内记录（与生产 FieldAnalyzer 一致）。
- Sun/Moon 的 CLI 天顶与生产 `solveBundle` 相同：`upModelCam` 有值用其值；太阳/月亮帧（新 Analyzer 无星解时 upModelCam=null）回退 `FieldAnalyzer.gravityAt(...)`（扣零偏+外参，**不**叠星垂）。
- 1.64.5（2026-12-25）起 `SunFix/MoonFix` 的星历与高度模型统一：用 `EphemerisProvider.sunApparentTopocentric/moonApparentTopocentric`（DE440s：光行时、WGS84 站心视差、周年光行差、TOD）+ `Moon.geometricAltitudeRad`（不含折射）；观测高度先扣折射。旧版“地心 TOD + `Moon.altitudeRad`（又加简化视差+折射）”的重复项已修。回退 Meeus 时 notes 会标注质量降级。**默认 `UseTruthSite=true` 是 1.64.5 的行为**：历史 2026-12-24 的 −183/−171 s 基线用的是取整站点 30.8/120.7；按真值站点+新模型重跑是 −161/−149 s（12/20）、−60/−27 s（12/06），4 包平均 |dT| 99.25 s。误差分解见本地 `docs/diagnostics/solar-gravity-decomposition-20261225.md`。
- 输出 CSV 为 UTF-8；`notes` 内可能有逗号/引号，按标准 CSV 解析。`summary.txt` 是最常用结论；逐包细节读 CSV。
- 旧标定（`-Calib old`）只用于 A/B 复现；旧星垂 5.677° 物理上已被新参考系否定。当前默认 `current` 1.169°+0.054°。
- **Sun/Moon 脚本按现行生产语义不把星垂叠到日月高度上**（星垂只属星光分支）。因此 `eval-sunmoon -Calib old` 的太阳结果 ≠ 旧 1.57 基线：旧版日月路径实际带了旧星垂（−414/−438s）；要精确复现旧基线需要旧版代码/旧星垂叠加，不能用本脚本简单替换。新标定下星垂仅 0.054°，是否叠加对太阳结果影响 ~几秒级。
- 自检（2026-12-24）：`inspect-intrinsics` 2 包通过；`eval-stars` 2 包 `-Jobs 2` 通过（与新标定逐包结果一致）；`eval-sunmoon -Kind sun` 2 包 `-Jobs 2` 得 −183/−171s（旧模型、取整站点）；`eval-sunmoon -Kind moon` 4 包中 1 包解出（受月相/质量闸限制，脚本链路正常）；`eval-starpair` 7 包 `-Jobs 4` 全程约 8s（含 Gradle 启动），星对支持 46/46、pair_diff 均值 38.6″。
- 自检（2026-12-25，1.64.5）：`eval-sunmoon -Kind sun` 4 包默认真值站点 → −161/−149/−60/−27 s，`site_source=gnss_truth`，平均 |dT| 99.25 s；加 `-UseTruthSite:$false` 固定 30.8/120.7 → −172/−160/−53/−21 s，site_source=config；两个路径均 4/4 解出。旧版 `MoonFix` 与新版在 5 份旧月亮包上都是 0/5 解出（质量闸/月相限制，非本次回归）。
- 内参 inspect 模式只读 manifest，不验证实际当前相机/对焦状态，也不能证明畸变影响；畸变影响评估需要用真实帧做星解/reprojection（可把包路径交给 `eval-stars.ps1` 看 rms）。
