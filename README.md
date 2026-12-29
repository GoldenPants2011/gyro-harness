# 北辰星图（Gyro Harness）· 星图定北 / 盲对时 / 天文与 IMU 标定

> 包名：**`com.dsh.gyroharness`**（源码根包名/namespace/applicationId 均为 `com.dsh.gyroharness`） · 版本：**1.64.8（versionCode 156；GitHub 最新发布 1.64.8/156）** · minSdk 30 / targetSdk 37
> 入口：`com.dsh.gyroharness.harness.GyroHarnessActivity` · 开源许可：**GPL-3.0-or-later**（见 [LICENSE](LICENSE)）
> 关键词：星图定北、盲对时、经纬度解算、电子罗盘、IMU 标定、DE440s、HYG 星表、离线评测

本项目是从 `star-positioning` 天文定位工程演化出来的独立 Android 应用：在 GNSS 被拒止或没有网络时，用手机相机 + 星图/日月 + IMU 解出**真北方向、UTC 对时与位置**；同时提供 IMU/相机标定、诊断可视化与 PC 离线批量评测工具。它是测量/实验工具，不是消费级导航；结果会显式标注误差、置信度与退化提示。

> 公开仓库不包含现场采集数据、截图与诊断材料：`field-inbox*/`、`docs/` 等已被 git 忽略，只保留在本机。仓库内的说明、测试样例坐标均已模糊/替换为占位值。

---

## 1. 功能总览

### 1.1 首页与「状态聚合」
- 启动页：北辰星图 Logo、版本、原理说明、使用说明、状态聚合、关于。
- **状态聚合**按上游 0.9.139 模板：标题「系统状态」+ NTP校时/刷新；圆点状态行依次为相机、内参、IMU（面板打开时 1 Hz 实时采样）、外参、星历（DE440s 自动启用/校验）、加速度零偏（mg+等效倾斜）、GNSS、时钟（脱网小时+不确定度）、GNSS 对时可信度（安全闸原因/可信样本）、对时结果消息；下方提供 GNSS对时/手动对时（UTC 输入，±750 ms）、安全闸规则说明、电量、可用存储、版本及「去采集 / 看会话」按钮。
- **GNSS 可信自动对时（移植上游 0.9.139）**：打开状态聚合时实时检测 GNSS 时间可信度；若时钟陈旧、设置开启「GNSS 可信自动对时」且 GPS 通过安全闸，则用 GNSS UTC 经单调时钟外推自动对时一次（基础不确定度 ±(100+龄期×20) ms，约 100–400 ms）。安全闸要求：已授定位权限、系统 GPS 开启、来源为实时 gps 定位（网络/最后已知不算）、龄期 ≤15 s、精度 ≤50 m、参与定位卫星 ≥4、GNSS 完整性 level=OK（含 C/N0/跳变检测）、UTC ≥2020-01-01；任一不满足只显示原因并拒绝。时钟记录最新来源 ntp/gnss/manual 与基础不确定度；设置 → NTP 对时可开关自动 GNSS 对时并手动触发可信 GNSS 检测一次。
- 底部主标签：**首页 / 陀螺罗盘 / 星图 / 设置**。

### 1.2 陀螺罗盘（电子罗盘）
- 红针 = **磁北在屏幕上的方向**（不是箭头指北固定不动）；说明「机头方位 / 象限 / 倾角 / 水平」。
- 磁北优先由 **加速度计 + 磁力计直接解算**（`Hmat.attitudeFromAccelMag`），仅传感器退化/无磁力计时回退系统 `TYPE_ROTATION_VECTOR`；避免系统融合方位在室内被干扰到反向。
- 可**锁定解算真北**：锁定后蓝针=解算真北，按陀螺跟踪转动；方位过期/竖持姿态会拒绝锁定。
- 磁场强度 `>65 µT` 或 `<25 µT` 显示偏强/偏弱警告（室内磁干扰下指向不可靠）。

### 1.3 星图定北（核心）
- **拍照/选取历史采集包 → 星点检测 → 星图识别（Wahba 姿态）→ ICRS→TOD 岁差/章动 → 由重力+相机↔IMU 外参+星垂得到天顶 → `SolveChain` 同时解出真北与 UTC**。
- 支持**星图盲对时 + 真北**、**太阳法 / 月亮法**（盘心/亮部拟合与日月高度模型）；星图走 `SolveChain`（姿态+天顶→LST），太阳/月亮走独立的 `SunFix/MoonFix` 高度拟合（共享 active 标定、重力窗口与帧时间）；`SunFix/MoonFix` 在没有星解的日月帧上会回退 `FieldAnalyzer.gravityAt` 求天顶，**不叠星垂**。1.64.5 起 `SunFix/MoonFix` 统一用 `EphemerisProvider.sunApparentTopocentric/moonApparentTopocentric`（DE440s 光行时、WGS84 站心视差、周年光行差、TOD）与不含折射的 `Moon.geometricAltitudeRad`；观测侧先扣折射，避免旧路径“观测去折射、模型又加视差+折射”的重复；回退旧 Meeus 时在 notes 标记质量降级。
- 固定内置 **NASA/JPL DE440s**（太阳/月亮/行星统一星历；32.7 MB，首次启动自动复制校验；缺失回退旧 Meeus/根数模型）；默认 **hybrid 星表**（HYG v4.1 自行传播到 J2026.5，按拍摄时刻继续传播），J2000/J2016；三套星表均内置。**1.64.6**：`JplEphemeris` 的月亮 `phaseAngleRad` 不再恒为 0（此前 DE440s 下 `illuminatedFraction` 恒 1.0/满月，`MoonQuality` 会误拒非满月），改由日月地心向量真实计算月相角；旧 5 份月亮包仍因过曝/半径/亮部质量门控无解，需新数据验证月亮对时。**1.64.7**：修正岁差 `ζ/z` 顺序（原差约 0.014″）、章动矩阵方向（旧矩阵相对 ERFA 最大错约 19″）与周年光行差地球速度方向（旧 `+90°` 应为 `−90°`，一阶光行差反向约 41″）；修后日月站心视位置相对 Skyfield+DE440s 参考最大残差约 1.9″。**1.64.8**：修复星图页“拍后放平/转动再解算”时北向指示错误——旧流程在解算完成时才 `northHold.lock(now)`，把当前姿态当拍摄姿态却声明拍摄时的真北；现从按下快门起连续跟踪陀螺并在拍摄时刻记姿态书签，解算结果按同一包书签换算到当前姿态；解算前离开星图页/跟踪中断时不再错误显示北针。
- 站点与对准：当前站点/常用站点（导入文本/JSON）、GNSS 参考对照（同一帧只换站点坐标）；NTP 对时；`utcExposureMidMs` 曝光中点修正 UTC；重力窗口锚定曝光中点+陀螺补偿。
- **对准辅助实时跟随系统 GPS**：系统 GPS 关闭/无权限（不可用）时即时提示，只暂停方位/高度参考，**仍给出不依赖 GPS 的天体相互角距**；开启等待定位时同样给互角距，获得可信卫星实时定位后给互角距 + 高度/方位参考。各对天体的「相机视场对角固定 82°」是同一相机视场参数，对与对之间不同的是各自角距。`站点与对准` 默认展开。
- 「星图」页顶部状态条：**预检 / GNSS 真值 / 标定 / 天顶误差示意**。天顶误差示意是独立全屏 overlay，打开后底部主标签隐藏。

### 1.4 标定（设置 → 标定）
- **加速度计零偏（任意姿态拟合；界面标题目前仍误写为「IMU 陀螺零偏」，待改文案）**：6–12 个任意稳定姿态，LM 同时拟合加速度计零偏 `b` 与重力模长 `g`；只拟合 `b+g`，不含刻度/轴间（由 AccelMap/星空自标定）；写入 `AccelBiasStore`，保存前不覆盖旧零偏，保存后锁定防重复。旧六面法/60 秒陀螺零偏入口隐藏兼容（两条流程不同）。
- **相机 ↔ IMU 外参**：星空手眼 8 帧自动解算 + 安全闸；**非星空外参**：垂线外参采集（8 帧手动）与垂线外参评估（选线解算，只保存候选/可建 profile）。
- **两体天顶拟合 / 星垂评估**：日月高度残差法 + 星图天顶法（ICRS→TOD、光行/折射/重力中点补偿）；按外参指纹联动。
- **成对 Profile 管理/切换**：外参 + 星垂绑定为 profile，可冻结/新星垂拟合/切换；默认解算使用当前 active profile（旧包内历史标定快照不覆盖当前配置；跨终端复核另议）。
- **内参标定（点阵）**：内置可导出打印的 A4 点阵图（9×13 点、20 mm 间距、117 点；PDF 第 1 页纯点阵可打印、PNG 300 dpi），一键导出 PDF/PNG 到 `下载/StarPosition` 或打开/打印；「开始内参标定（采集 12 帧）」进入采集页手动逐帧采集（AE/AF 自动）；桌面 `tools/calibrate_intrinsics.py` 求解 `calibration.json`，外部私有目录优先读取。
- **外参/内参独立列表 + 解算**：标定页外参卡只列出 `ext-` 星光手眼包，内参卡只列出 `cal-` 点阵内参包（按 session.json note 排除 PLUMB/DOTGRID 非星空外参包）；选中后分别点「解算所选外参包」「解算所选内参包」。内参解算为机内实现（点阵检测 + 单应 + Zhang 闭式，零畸变针孔 fx/fy/cx/cy；≥4 帧、重投影 rms≤8 px 才写入 `calibration-cam<镜头>.json`；raw16 自动 ×2）；需要完整畸变系数仍可用桌面 Python/OpenCV。
- 两体天顶与星垂评估的候选包列表固定最大高度、**列表独立滚动**；星垂底部「评估星垂 / 写入评估值」按钮固定在列表下方，不随采集包列表滑动。
- 当前 cam0 有 Android Camera2 硬件 `calibration` 内参（4096×3072：fx/fy/cx/cy，`LENS_DISTORTION` 为 0），历史验证其畸变对星光匹配影响很小；其它 cam 未验证。仅模组维修/更换、对焦异常或来源非 calibration 才需点阵重标。

### 1.5 诊断与数据
- **采集包与解算** 按钮打开**全屏弹窗**：顶部提供星光/太阳/月亮/外参/标定/旧版并列图标类型筛选（可多重勾选、可全选），列表按类型过滤，多选后单包解算/联解；会话页同样带类型筛选。
- **天顶误差示意**：真实星光包亮度图叠加 RA/Dec 网格、模型天顶、GNSS 真天顶、星对矢量天顶、最亮匹配星与放大误差矢量；支持翻帧/翻包、竖/横版、全屏连续旋转、PNG/CSV 导出；无 GNSS 真值时仅显示相对离散并明确标注非真误差。
- **DiagLog**：每条日志即时 flush；`recent/recentText` 合并历史去重；可导出/分享诊断日志；采集包/会话管理、清理（保留 ZIP/回收站）与历史包解算。
- **跨终端解算快照**：采集包记录当时外参/星垂/零偏/site/NTP/星表标签用于追溯；本机默认使用当前 active profile 解算。

---

## 2. 构建与测试

工具链（本机开发环境，可按自己的 JDK/Android SDK 调整）：

```powershell
. <你的工具链>/env.ps1               # 激活 JDK21 / Android SDK / Gradle（按本机安装位置调整）
cd gyro-harness
.\gradlew.bat :app:assembleDebug    # -> app/build/outputs/apk/debug/gyroharness-1.64.8-debug.apk
.\gradlew.bat :app:testDebugUnitTest
```

- 默认快测试约 **94 suites / 254 tests**（约 1 分半–2 分；包含算法/回归/核心真机样例、内参合成自检、GNSS 时间安全闸与时钟来源测试、站心几何高度/折射一致性、DE440s 月相/亮部占比测试、ERFA/Skyfield 日月视位置基准、拍后姿态书签/北向指示回归；full analysis 诊断类默认排除，用 `-PfullAnalysis=true --tests "com.dsh.gyroharness.XxxTest"` 单独跑）。
- 其它 Gradle 任务：`:app:offlineEval -PofflineConfig=<config.txt>`（PC 离线批量评测 CLI，见 §4）；`:app:assembleRelease`（release 签名，见 §5）；`lint` 可按需运行。

### 发布签名（release）

密钥与密码**绝不放入仓库**，默认从项目外的 `../../release-keys/keystore.properties` 读取（相对 `gyro-harness`；可用 `GYROHARNESS_KEYSTORE_PROPERTIES` 指向别的路径），也兼容环境变量 `GYROHARNESS_RELEASE_STORE_FILE / _STORE_PASSWORD / _KEY_ALIAS / _KEY_PASSWORD`（旧的 `STARPOS_RELEASE_*`）。

```properties
# 项目外 keystore.properties（权限仅自己可读；离线备份）
storeFile=D:/path/outside/repo/gyroharness-release.jks
storePassword=<random strong password>
keyAlias=gyroharness-release
keyPassword=<same or another strong password>
storeType=PKCS12
```

```powershell
.\gradlew.bat :app:assembleRelease
# -> app/build/outputs/apk/release/gyroharness-1.64.8-release.apk
```

- 当前开发密钥：**RSA 4096**，`SHA384withRSA`，别名 `gyroharness-release`，有效期 **10000 天**（2026-12-24 → 2054-05-11），证书 SHA-256：`D2:F7:52:90:41:68:38:D4:F0:2F:CF:AF:5B:95:FF:1F:E8:D4:24:F2:F5:DB:EF:4E:96:41:62:F7:FE:29:AA:E7`。**keystore 与密码同样要在项目外备份；丢失将无法更新已发布应用。**
- 未提供签名配置时，`release` 会退回 `field`（debug）签名，仅用于现场测试、不可作为正式发布；正式发布前请确认 `apksigner verify --print-certs` 的证书指纹与上表一致。
- 从 debug 签名版切换到正式 release 签名版需先卸载旧版（签名不同 Android 拒绝覆盖安装）；版本号 `appVersionCode/appVersionName` 在 `app/build.gradle.kts` 顶部集中维护。

### 安装到手机（强制只装主空间，不写入隐藏空间）

小米等设备的“隐藏空间 / 隐私空间 / 手机分身”是独立的 Android 用户（本机为 `user 10: security space`）。**普通第三方 APK 不能在 Manifest 或代码里限制自己被装到哪个 Android 用户**，目标用户由安装器决定；项目自身也没有自更新/APK 安装代码。裸 `adb install` 可能把包登记到非主用户，导致隐藏空间里也出现本 App；普通应用商店/文件管理器安装只装当前空间。

请使用安全安装脚本（先确认手机当前在主空间）：

```powershell
. <你的工具链>/env.ps1
.\tools\install_device.ps1 -CheckOnly    # 只检查各用户安装状态
.\tools\install_device.ps1               # 默认安装最新 release APK，只装 user 0
.\tools\install_device.ps1 -Apk app\build\outputs\apk\release\gyroharness-1.64.8-release.apk -Serial <设备序列号>
```

脚本会：① 要求 `am get-current-user == 0`（在隐藏空间时拒绝安装）；② 只执行 `adb install -r --user 0 <APK>`；③ 安装后核对 `pm list packages --user 0 com.dsh.gyroharness` 存在，且 `pm list users` 中所有非 0 用户（如 `user 10: security space`）均未安装；④ 若隐藏空间已有旧副本只警告，请在对应空间手动卸载，不自动改动其他用户数据。

对应的手工命令（不要把裸 `adb install` 用在多用户设备上）：

```powershell
adb shell am get-current-user                         # 必须是 0（主空间/机主）
adb shell pm list users                                # 查看所有用户，隐藏空间常见为 user 10
adb install -r --user 0 app\build\outputs\apk\release\gyroharness-1.64.8-release.apk
adb shell pm list packages --user 0 com.dsh.gyroharness
adb shell pm list packages --user 10 com.dsh.gyroharness   # 应无输出
```

---

## 3. 代码结构

```text
gyro-harness/
├─ app/src/main/kotlin/com/dsh/gyroharness/
│  ├─ astro/     星表/星历/岁差章动/折射/相机模型/Wahba 星解/位置解/太阳月亮/星对几何/EphemerisProvider/SpkReader/JplEphemeris
│  ├─ field/     采集包 SessionFormat/BundleReader、离线 Analyzer（重力窗口/匹配/星垂/星对/日月）、SolveChain、SolveSnapshot、ArbitraryPoseBiasCalibration、PlumbCalibrationSolver、DeviceCalib、SiteBook 等
│  ├─ core/      Clock/NTP、AstroTime 基础、BoundedLruCache、DemoScenes 等
│  ├─ android/   CameraProbe/CameraInventory、StarCamera、FieldSessionController、ImuBiasCalibrator、AccelBiasStore、DeviceParams、CalibrationProfiles、StarVerticalTool、KernelInstaller、DiagLog、EphemerisAvailability、SiteStore 等
│  ├─ ui/        Compose 界面：HomeHub/HomeScreen、StarFixScreen/Dialogs、CalibScreen、BiasCalibrationScreen、ProfilesScreen、PlumbCalibrationScreen、ZenithDiagramScreen/Renderer、SensorsScreen、North/Hold/HarnessScreen、SettingsHub/Screen、Results/Sessions/...、Theme/Kit
│  └─ harness/   GyroHarnessActivity（主入口/模式路由）、StarFix、SunFix/MoonFix、GyroNorthSession、HoldSession、GyroHarnessSession、HarnessMath、StarZenithFit 等台架/解算编排
├─ app/src/test/kotlin/com/dsh/gyroharness/   单元/回归/诊断测试；offline/OfflineEvalMain.kt 纯 JVM 离线评测 CLI
├─ app/src/main/assets/   de440s.bsp + de440s-NOTICE.md、stars*.bin（HYG 派生）、点阵 PDF/PNG
├─ app/src/test/resources/device-params/   旧版测试标定样例（不含真实位置；用于历史测试）
├─ catalog/      HYG v4.1 源数据与 build_catalog.py（34 MB CSV；随仓库，CC BY-SA 4.0）
├─ calibration-pattern/  点阵源文件（与 assets 一致；程序生成）
├─ tools/        calibrate_intrinsics.py、offline/ 离线评测脚本、build_function_index.py、privacy_audit.py 等
├─ reference/    星对复核、历史对时复评的公开脱敏报告（完整本地诊断/截图在 docs/，不入库）
├─ config/, gradle/, gradlew* , build.gradle.kts, settings.gradle.kts
├─ GLOSSARY.md   专业术语/缩写/核心函数词汇表
├─ GLOSSARY_SYMBOLS.md  全量函数/类型符号词汇表（自动生成）
├─ FUNCTION_INDEX.md  全量函数/类型索引（自动生成）
├─ PROGRESS.md   开发记录（已脱敏；历史诊断/截图等敏感材料不入库）
├─ README.md, THIRD-PARTY.md, LICENSE
└─ .gitignore    field-inbox*/、docs/、构建产物、本地配置、日志、keystore/密码等
```

`docs/`（本地诊断报告、真机截图、手工审计表）与所有 `field-inbox*`（现场采集 ZIP、原始帧、GNSS/位置数据）**只保留本地、不入 Git**；见 §6。

---

## 4. PC 离线批量评测（`tools/offline/`）

不依赖手机/ADB；纯 JVM CLI（`:app:offlineEval`，JavaExec）读取采集包 ZIP。适合一次跑几十到上千个历史包，**多进程分片**（每个 worker 独立 JVM、只加载一次星表/kernel；默认 CPU/2、最多 8）：

```powershell
# 内参/相机调用链静态审计（读 manifest；秒级）
.\tools\offline\inspect-intrinsics.ps1 -Paths 'D:\data\sessions','D:\data\one.zip'

# 星光包批量对时/寻北：逐帧 dt_frame_s / dt_gnss_s / dec_err_deg / north / rms / valid / pair_*
.\tools\offline\eval-stars.ps1 -Paths 'D:\data\sessions' -Jobs 6

# 旧标定/旧星表/无 DE440s 的 A/B
.\tools\offline\eval-stars.ps1 -Paths 'D:\data\sessions' -Jobs 6 -Calib old -Catalog j2000 -NoDE440s

# 太阳 / 月亮包
.\tools\offline\eval-sunmoon.ps1 -Kind sun  -Paths 'D:\data\sun-pkgs' -Jobs 4
.\tools\offline\eval-sunmoon.ps1 -Kind moon -Paths 'D:\data\moon-pkgs' -Jobs 4

# 星对矢量诊断（额外输出星对支持数、星对姿态 vs Wahba 天顶差）
.\tools\offline\eval-starpair.ps1 -Paths 'D:\data\sessions' -Jobs 6
```

输出目录默认 `docs/diagnostics/offline-<mode>-<时间戳>/`（`-OutDir` 可改）：`summary.txt` + `star_frames.csv` / `sun_frames.csv` / `moon_frames.csv` / `intrinsics.csv`，以及 `config.txt`、`parts/` worker 日志。常用选项与列说明见 **[tools/offline/README.md](tools/offline/README.md)**。

- `eval-stars`：`dt_frame_s = 解出 UTC − 帧 utcMs`（新包=曝光中点修正 UTC；旧包=墙钟 + `NtpOffsetMs`）；`dt_gnss_s = 解出 UTC − manifest GNSS 真值 utc_ms`。只有 `reason==null && matched>=MinMatched && |天顶赤纬误差|<=MaxDecErr` 的帧计入 summary（CSV 输出全部帧）。
- `eval-sunmoon`：`upModelCam` 有值用其值；太阳/月亮帧没有星解时回退 `FieldAnalyzer.gravityAt`（与 `solveBundle` 相同，不叠星垂）。**1.64.5 起默认 `-UseTruthSite`（`$true`）：对每个包优先使用包内可信 GNSS 真值站点来解太阳/月亮**，避免脱敏取整站点（30.8/120.7）带来的约 7–11 s 等效偏差；无真值时回退 `-Lat/-Lon`，CSV 追加 `site_lat,site_lon,site_source` 列记录实际站点。显式用固定站点时传 `-UseTruthSite:$false -Lat ... -Lon ...`。
- **星对矢量天顶帮助有限（当前仅诊断）**：见 [reference/star-pair-vector-review.md](reference/star-pair-vector-review.md) 或 `PROGRESS.md` §291。其 `upPairCam` 用 GNSS 真值天顶构造，不能作独立盲对时输入；7 份 12/22 星包实测支持 46/46、pair-Wahba 差均值 38.6″，主要用于错配/姿态异常告警。
- **历史对时复评摘要（2026-12-24 基线）**：7 份 12/22 星包旧配置（ext 5.669°+sv 5.677°+stars.bin+无 DE440s）→ 新 active（1.169°+0.054°）+hybrid+DE440s：平均 |dT| **134.4 s → 20.4 s（−85%）**，天顶赤纬误差 0.261°→0.081°，rms 98.8″→87.1″；4 份太阳包旧链路平均 **244.8 s → 98.5 s（−60%）**。改善主要来自新 active 标定与参考系修复；hybrid 对时影响 <0.1 s（rms 91.2→87.1″），DE440s 对太阳对时仅 0–3 s。完整表见 [reference/timing-eval-report-20261224.md](reference/timing-eval-report-20261224.md)。
- **1.64.5 太阳路径修正（2026-12-25）**：`SunFix/MoonFix` 统一到站心视位置+一致几何高度、`Analyzer` 日月残差同步、预览太阳半径修正、离线日月评测默认真值站点。按真值站点重跑 4 份太阳包：12/20 竖持两份 **−161/−149 s**（旧基线 −183/−171，各改善约 22 s），12/06 两份 **−60/−27 s**（旧基线 −37/+3，旧模型误差抵消被打破）；4 包平均 |误差| 98.5→**99.25 s**，残差仍约为总 σ 的 0.40–0.94 倍，反推高度偏差为重力 σ 的 0.47–1.09 倍、重力项占模型方差 71–91%。结论：修正了参照系/折射的物理一致性，但未消除分钟级残差；竖持重力仍是最大单项，详见本地 `docs/diagnostics/solar-gravity-decomposition-20261225.md`。
- **1.64.6 月亮框架修正（2026-12-25）**：DE440s 的 `JplEphemeris.eph()` 旧把 `phaseAngleRad` 固定为 0，导致月亮亮部占比恒 1.0，`MoonFix` 的 `MoonQuality` 会误拒一切非满月。现按日月地心向量计算真实月相角（2026-12-02 实测 DE440s lit=0.4354，Meeus=0.4443）；`EphemerisProviderTest` 5 项通过。旧 5 份 12-02 月亮包仍 0/5 解出，但 debug 显示为过曝（半径偏 +23%…+71%）、亮部偏差或 `fitDisk=null` 的质量门控，不是新框架错误；需合格新月亮包再验证月亮对时。太阳/月亮的真实点阵包实验（旧 DOTGRID 包为 13×9 横向点阵板、非当前 9×13 内参模板；翘曲/离群帧导致内参不稳定）见本地 `docs/diagnostics/dotgrid-real-20261225/README.md`。
- **1.64.7 日月视位置修正（2026-12-25）**：独立核对 DE440s 日月链时发现 `Precession.nutationMatrix` 的旋转符号整体写反（与 ERFA `iauNumat` 最大元素差约 19″）以及 `Aberration.earthVelocity` 把地球公转速度方向取反（应为太阳地心真黄经 `−90°`，旧用 `+90°`，使一阶周年光行差反向约 41″）；同时把 `Precession.matrix` 的 `ζ/z` 左右顺序按 Meeus 21.4 修正（原差约 0.014″）。修后 5 个日期（含春分、夏至、12 月观测日）太阳/月亮站心视位置相对 Skyfield 1.55 + 同一 DE440s 最大角差约 **1.9″**（修前约 28″/60″）；GMST 与 ERFA 差 <0.0001″，GAST 差约 0.5–1.1″（20 项章动截断所致）；残差主要来自 20 项章动截断、年平均 β 光行差近似、未含 UT1−UTC/EOP。真实太阳包 dT 变化约 1–3 s（4 份旧基准平均 |dT| 99.25→100.00 s），星图样本 mean |dT| 10.40→8.66 s；不改变“剩余约 100 s 误差主要来自手持重力”的结论。详见本地 `docs/diagnostics/astro-corrections-20261225.md`。
- **1.64.8 拍后放平再解算的北向指示修复（2026-12-25）**：三份 1.64.7 `STARFIX-SUN` 单帧包（12/25 14:57:30/14:59:17/15:00:23）离线复算太阳法解分别为 136.00°/120.39°/128.39°、dT −88/+23/−19 s，均 solved；第一份设备日志 14:57:33.315 拍摄、14:57:52.434 才解算（约 19 s），其间用户把手机放平。旧 `northHold` 只在解算完成时 `reset()+lock(now)` 并用当前姿态作参考，却仍声明拍摄时真北；拍后放平/转动的角度全部丢失（第一份按最短倾转放平估算 +Y 方位 136°→约164.6°，误差约28.6°；带水平转动更大）。根因不在星历/重力：三份包 IMU 在曝光前后约 3 s 均静止（窗口 ±0.75 s 干净），Zip 只保留拍摄窗口、拍后姿态无法从包内重建。修复：`HoldSession` 新增连续跟踪状态/方位书签/间隙计数与 `declareNorthAtMark`；`GyroHarnessActivity` 在按下快门即开始（或延续）陀螺跟踪并将书签绑定到新包，解算后按该包书签把拍摄真北换算到当前姿态，绝不再重新 lock 当前姿态；同页多次拍摄可分别绑定，离开星图页/跟踪有间隙/历史包不显示错误北针并提示重拍；“去守北”带入当前姿态换算值。`NorthCaptureTrackingTest` 3 项（旧流程 136° 仍报 136° 的复现、新流程转 90° 应报 226°/+134°、书签倾斜与间隙）；默认 **94 suites / 254 tests / 1 skipped / 0 failures**；debug `gyroharness-1.64.8-debug.apk` 70,868,604 B，SHA-256 `2562E782A76195123221784FCDE95F9676DD443F3F1132C58235F170FB0789FF`，versionCode 156/1.64.8。详见本地 `docs/diagnostics/north-after-capture-20261225/README.md`。

---

## 5. 数据与隐私（重要）

- **采集包含精确位置**：现场 ZIP 内的帧、IMU、GNSS 真值、站点/NTP 快照、原始日志与截图属于敏感数据；只保存在本机 `Android/data/com.dsh.gyroharness/files/sessions` 或本地 `field-inbox*/`、`docs/`，**不随仓库/Release 分发**（`.gitignore` 已排除；提交前仍请用 `git status --ignored` / `git ls-files` 复核）。
- **App 不收集遥测、不上传采集数据**；网络只用于用户主动的 NTP 对时、地图/站点外链或系统分享/导出。导出/分享由用户显式操作；ZIP 分享前请确认接收者与接收范围。
- **仓库内占位/模糊处理**：`README.md`、`PROGRESS.md`、测试样例与 `tools/offline` 默认站点不使用真实采集坐标（真实采集站点的经纬度只保留小数点后 1 位（约 0.1°/10 km 量级模糊，或更粗的示例值））；真实站点/地名/设备序列号等不进入公开文档。请在 Issue/PR/Release 说明中也不要粘贴原始采集包、GNSS 轨迹、截图或日志。
- **签名密钥**：release keystore 与 `keystore.properties` 位于项目外 `../../release-keys/`（不在 Git 仓库/工作区项目内）；`.gitignore` 也排除了 `*.jks`、`*.keystore`、`keystore.properties`、`release-keys/`。不要提交或上传密码、`~/.ssh`、API token。
- **发布前检查清单**：`git status --short`、`git ls-files`、`git status --ignored` 确认 `field-inbox*`/`docs/` 未入索引；运行 `python tools/privacy_audit.py`（检查精确坐标/站点名/个人路径/设备序列号/token/私钥/keystore 密码等模式）；本地 `docs/`、`field-inbox*/`、Build 目录、`.gradle/`、`local.properties`、`__pycache__` 不推送。
- `THIRD-PARTY.md` 记录第三方数据/依赖许可（HYG CC BY-SA 4.0、NASA/JPL DE440s public domain、AndroidX/Compose/Kotlin/Apache Commons Math Apache-2.0、JUnit 仅测试等）。

---

## 6. 文档索引

- [PROGRESS.md](PROGRESS.md)：开发进度/决策/踩坑（已地理脱敏；完整原始记录与诊断截图只保留本地 `docs/`，不入库）。
- [GLOSSARY.md](GLOSSARY.md)：专业术语、缩写、核心函数词汇表；全量逐符号词汇表见 [GLOSSARY_SYMBOLS.md](GLOSSARY_SYMBOLS.md)（自动生成）。
- [FUNCTION_INDEX.md](FUNCTION_INDEX.md)：全部 Kotlin `fun/class/object/interface` 声明（按模块/文件/行号/类型/名称/声明自动生成；含主工程与测试/离线工具附录）。
- [reference/release-notes-1.64.0.md](reference/release-notes-1.64.0.md)：1.64.0 发布说明草稿（APK SHA-256/版本/变更摘要，供 GitHub Releases 使用）。
- [reference/release-notes-1.64.8.md](reference/release-notes-1.64.8.md)：1.64.8 发布说明（APK SHA-256/签名/相对 1.64.0 的变更与已知限制，供 GitHub Releases 使用）。
- [tools/offline/README.md](tools/offline/README.md)：PC 离线批量评测脚本用法、输出字段、限制。
- [reference/star-pair-vector-review.md](reference/star-pair-vector-review.md)：星对矢量天顶复核（公开脱敏副本；完整本地诊断仍在 `docs/diagnostics/`，不入 Git）。
- [reference/timing-eval-report-20261224.md](reference/timing-eval-report-20261224.md)：历史数据对时复评报告（公开脱敏副本）。
- [THIRD-PARTY.md](THIRD-PARTY.md)、[LICENSE](LICENSE)：许可与第三方声明。

---

## 7. 已知限制 / 诚实边界

1. **单帧/单历元精度受几何、标定残余与重力误差限制**；太阳/月亮竖持拍摄时天顶对重力极敏感（残余对时误差可能仍有数分钟），界面会给出竖持警告，北向指示请水平持机。
2. 误差椭圆/σ 只含部分随机项与模型给出的重力/姿态散布；标定残余、星表/历表系统误差未必完全反映，结果是**估计**而非保证精度。
3. 当前 cam0 硬件 `calibration` 内参可用且畸变很小；其它 cam 未验证，勿套用 cam0 参数。
4. **星对矢量天顶是诊断量**，不参与生产 `solveBundle`，且依赖 GNSS 真值天顶，不能替代盲对时链路；详见星对复核报告。
5. 室内磁干扰下电子罗盘红针仅作磁北参考（优先 raw accel+mag，系统融合兜底），请远离磁铁/磁吸支架/音箱/金属桌面；磁场强度异常时 App 会提示。
6. 旧格式历史包没有 `utcExposureMidMs` 时回退墙钟（可能加本地 NTP 偏移）；其误差通常大于新包；新包曝光中点/UTC 修正依赖采集时 NTP 同步质量。
7. `DE440s` 为约 32.7 MB 未压缩 kernel，APK 体积因此约 60–70 MB；首次启动需复制校验（约 1 秒级）。行星/日月高精度以 kernel 可用为前提；缺失自动回退旧模型并在状态中说明。
8. 本项目不是消费级导航，不用于安全关键、法律或商业测量用途；野外使用请遵守当地法律法规与 GNSS/相机使用要求。

---

## 8. 许可证与归属

本项目代码以 **GNU General Public License v3.0 or later（GPL-3.0-or-later）** 发布；完整条款见 [LICENSE](LICENSE)。源码文件头部 SPDX 标识为 `GPL-3.0-or-later`。

```text
北辰星图（Gyro Harness）
Copyright (C) 2026 GoldenPants2011

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.
```

- 本项目从 `star-positioning`（同一作者，GPL-3.0-or-later）演化并独立维护；部分算法/界面源自该上游。
- **HYG Database v4.1** 星表及派生 `stars.bin` / `stars-hybrid.bin` / `stars-j2016.bin`：CC BY-SA 4.0（David Nash / astronexus），修改说明见 [THIRD-PARTY.md](THIRD-PARTY.md)。
- **NASA/JPL DE440s** 历表数据：美国联邦政府公共领域（public domain），来源、SHA-256、引用与 npm 包装许可证边界见 [THIRD-PARTY.md](THIRD-PARTY.md) 与 `app/src/main/assets/de440s-NOTICE.md`。
- AndroidX / Compose / Material3 / Kotlin / Apache Commons Math3 / Gradle Wrapper：Apache-2.0；JUnit 仅测试（EPL-1.0）。
- 自制点阵图（`calibration-pattern/`、assets 内 PDF/PNG）与应用图标随项目 GPL-3.0-or-later；DeepSeek Harness 徽标按其来源条款使用，不在本 GPL 授权范围内。

完整第三方声明、署名示例与再分发要求见 **[THIRD-PARTY.md](THIRD-PARTY.md)**。

---

## 9. 反馈与安全披露

- 一般 Issue/PR 请勿附带原始采集包、精确 GPS 轨迹、个人站点名、设备序列号、日志中的坐标或签名密钥/密码；如需复现请提供脱敏后的合成数据或统计摘要。
- 安全/隐私问题（如意外泄露位置、密钥、凭据）请通过仓库维护者的私密安全渠道报告，不要公开附件。
