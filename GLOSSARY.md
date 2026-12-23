# 词汇表：专业术语、缩写与函数

本文件是北辰星图（Gyro Harness）的公开词汇表：

1. **通用工程/许可缩写**（§1）
2. **天文、时间、坐标术语**（§2）
3. **IMU / 相机 / 标定 / 解算术语**（§3）
4. **业务、界面、数据与发布术语**（§4）
5. **核心函数/类词汇表（人工整理）**（§5）
6. **全量函数/类型符号词汇表**：[GLOSSARY_SYMBOLS.md](GLOSSARY_SYMBOLS.md) 由 `tools/build_function_index.py` 对**所有** `fun/class/object/interface` 声明提取 KDoc 摘要生成（主工程 1413 个 + 测试/离线工具 466 个）；逐条按文件/行号/签名/声明查看 [FUNCTION_INDEX.md](FUNCTION_INDEX.md)。

> 说明：`GLOSSARY_SYMBOLS.md` 中未写 KDoc 的条目摘要为「—」，以 [FUNCTION_INDEX.md](FUNCTION_INDEX.md) 的声明与源码行号为准；本文件 §5 是人工维护的核心 API 速查。

---

## 1. 通用工程 / 许可 / 发布缩写

| 术语/缩写 | 含义 / 在本项目中的用法 |
|---|---|
| APK | Android Package Kit，Android 应用安装包。本项目 debug 输出 `gyroharness-<ver>-debug.apk`，正式签名输出 `gyroharness-<ver>-release.apk`（位于 `app/build/outputs/apk/`，不入 Git）。 |
| AAB | Android App Bundle，上架用发布格式；本项目当前只产出 APK。 |
| SDK / minSdk / targetSdk / compileSdk | Android 开发工具包及最低/目标/编译 API 级别；本项目 minSdk=30、target/compileSdk=37。 |
| JDK / JVM | Java 开发工具包/Java 虚拟机；离线 CLI `:app:offlineEval` 是纯 JVM 程序，不依赖 Android/设备。 |
| Gradle / Gradle Wrapper | Android 构建系统；`gradlew.bat`/`gradlew` 固定版本。常用任务：`:app:assembleDebug`、`:app:assembleRelease`、`:app:testDebugUnitTest`、`:app:offlineEval`。 |
| ADB | Android Debug Bridge；用于连真机装 APK、拉日志/采集包等（非离线脚本必需）。 |
| CLI / GUI | 命令行界面 / 图形界面；本项目 CLI=`tools/offline/*.ps1` 与 `OfflineEvalMain`，GUI=Jetpack Compose。 |
| Compose / Material3 | Jetpack Compose UI 与 Material Design 3 组件库（AndroidX，Apache-2.0）。 |
| 包名 / applicationId | 应用唯一标识；本项目 `com.dsh.gyroharness`（源码根包名 `com.dsh.starpos`；与上游 `com.dsh.starpos` 不同，可共存）。 |
| SPDX | Software Package Data Exchange，源码许可证标识标准；本项目 Kotlin/Python 文件头 `SPDX-License-Identifier: GPL-3.0-or-later`。 |
| GPL-3.0-or-later | GNU 通用公共许可证 v3.0 或更新版本；本项目代码许可（见 [LICENSE](LICENSE)）。 |
| CC BY-SA 4.0 | Creative Commons 署名-相同方式共享 4.0；HYG 星表及派生二进制数据许可。 |
| Apache-2.0 / EPL-1.0 / BSD-3-Clause | 第三方组件/开源许可：AndroidX/Compose/Kotlin/Commons Math3/Gradle Wrapper 为 Apache-2.0；JUnit 仅测试为 EPL-1.0；NumPy 为 BSD-3-Clause。详见 [THIRD-PARTY.md](THIRD-PARTY.md)。 |
| keystore / alias / 指纹 | Android 签名密钥库/密钥别名/证书摘要；release keystore 在**项目外**，不入库；`apksigner verify --print-certs` 校验指纹。 |
| RSA 4096 / SHA384withRSA | 当前 release 密钥的算法与签名算法；有效期 10000 天。 |
| debug / release / field 签名 | debug=调试签名；release=正式签名配置（外部 keystore）；field=未提供 release 密钥时的现场测试签名回退（不可作为正式发布）。 |
| CSV / TSV / JSON / ZIP | 离线评测结果 CSV；诊断表 TSV；配置/快照/清单 JSON；采集包/日志 ZIP。 |
| UTF-8 / BOM | Unicode 文本编码；部分导入文本带 BOM，`SiteBook` 会去 BOM。 |
| Windows PowerShell | 离线脚本语言；脚本位于 `tools/offline/*.ps1`。 |
| SPDX 头 / NOTICE / 许可文件 | 源码版权与许可声明；本项目根 `LICENSE`、`THIRD-PARTY.md`、`app/src/main/assets/de440s-NOTICE.md`。 |

---

## 2. 天文、时间、坐标与星历术语

| 术语/缩写 | 含义 / 在本项目中的用法 |
|---|---|
| ICRS | International Celestial Reference System，国际天球参考架；星表原始方向（近似 J2000 赤道系）。 |
| J2000.0 | 标准历元 JD 2451545.0（2000-01-01 12:00 TT）；`stars.bin` 星表位置参考历元。 |
| J2016.0 / J2026.5 | 星表位置经过恒星自行传播到的参考历元（JD 2457389.0 / 2461224.625）；`stars-j2016.bin` / `stars-hybrid.bin`。 |
| TOD | True of Date，当日真赤道真春分点参考系；岁差+章动后的赤道系，`SolveChain`/星图解算使用。 |
| 岁差（Precession）/ 章动（Nutation） | 地球自转轴长期/周期摆动；`Precession.icrsToTod(jdTt)` 实现正向岁差+章动（旧反向矩阵已修复，见 PROGRESS §282）。 |
| RA / Dec | Right Ascension 赤经（通常时/度）、Declination 赤纬（度）；星表与天顶方向使用。 |
| Alt / Az | 地平高度角/方位角（度；Az 自北向东/顺时针）；日月高度解算、预览对准使用。 |
| LST / GAST / GMST | 本地/格林尼治视恒星时/平恒星时；`SkyContext.at(utcMs).gast`，经度+GAST=本地天顶赤经。 |
| UTC | 协调世界时；App 曝光中点 `utcExposureMidMs`、NTP 对时、解算输出的时间口径。 |
| UT1 | 通用时（地球自转相位）；与 UTC 相差 |dUT1|<0.9 s，本项目未建模（结果 notes 注明）。 |
| TT / TDB | 地球时/质心力学时；岁差章动用 TT，SPK 数据用 TDB；`SkyContext`/`JplEphemeris` 内部换算。 |
| TAI / 闰秒 | 国际原子时/UTC 跳秒；由 `AstroTime` 处理 TT−UTC 基础关系（精度边界见测试）。 |
| GNSS | Global Navigation Satellite System（GPS/北斗等统称）；用于包内真值（仅 trusted GPS/synthetic，不认 network/last-known）与站点参考。 |
| GPS | Global Positioning System；GNSS 的一种；真值优先级/精度显示。 |
| NTP | Network Time Protocol；App NTP 对时得 `ntpOffsetMs`（utc − 设备钟），采集时随包记入快照；旧包回退当前 offset。 |
| 钟差 / 对时误差 | 解出 UTC 与帧参考 UTC 的差；`dt_frame_s=解出−帧utcMs`，`dt_gnss_s=解出−被信任的GNSS utc_ms`；负/正号定义随输出列。 |
| 曝光中点 | `utcExposureMidMs = wallClock + exposureNs/2` 修正后的 UTC（新包）；旧包无该字段时回退墙钟（+可加钟差）。 |
| GNSS 真值（truth） | 包内被信任的实时定位/UTC（`trusted`）；`analysis.truth`；无真值不伪造误差。 |
| WGS84 | 世界大地坐标系 1984；经纬度/高度椭球基准；大地纬度用于站点。 |
| 地心纬度 / 大地纬度（geocentric / geodetic） | 地心位置向量纬度 vs 椭球法线纬度；大地纬度≈天文纬度；天顶赤纬不能再做一次地心→大地转换（P0 修复，见 PROGRESS §282）。 |
| 站心 / 地心（topocentric / geocentric） | 相对地面站点/地心；日月站心视差、方位高度使用站点坐标。 |
| ENU / NED | 东-北-上 / 北-东-下局部地平坐标系；`V`/姿态旋转中常用 ENU。 |
| 恒星时 / 天体时角 | LST 与天体赤经差决定时角；子午线高度模型用于 SunFix/MoonFix/两体天顶。 |
| 视位置 / 光行时 / 周年光行差 / 折射 | 站心视位置修正链（`EphemerisProvider.*ApparentTopocentric`、`Refraction`）；星图反投影用 `Refraction.trueDirection`。 |
| DE440s | NASA/JPL 行星与月球历表（32,726,016 B SPK kernel，覆盖约 1849–2150 年）；`JplEphemeris`/`SpkReader`/`EphemerisProvider` 内置自动安装并统一 Sun/Moon/Planets TOD。 |
| SPK / DAF / Type 2 | NAIF 历表文件格式（Double Precision Array File）/ Chebyshev 位置多项式段；`SpkReader` 读取。 |
| Chebyshev（切比雪夫）多项式 | SPK Type 2 用分段切比雪夫多项式逼近位置；`SpkReader` 求值。 |
| Meeus 算法 | 经典太阳/月亮近似历表公式；DE440s 不可用时的回退模型（精度较低）。 |
| JplEphemeris / KernelInstaller / EphemerisAvailability | DE440s 读取/安装（assets→files，SHA-256 校验，原子写）/状态查询类。 |
| HYG Database / HYG v4.1 | astronexus 开源星表（CC BY-SA 4.0）；`catalog/hygdata_v41.csv` 与派生 `stars*.bin`。 |
| 星表（catalog）/ 星等（mag）/ 自行（proper motion） | 恒星方向/亮度/自行参数；`StarCatalog`/`SkyIndex`，`J2000/J2016/J2026.5` 历元与运行时自行传播。 |
| hybrid 星表 | 默认 `stars-hybrid.bin`：HYG v4.1 位置传播到 J2026.5，保留自行，运行时继续传播到拍摄时刻；与 J2000/J2016 在历史数据上差异很小。 |
| 星等 / flux / HR | 恒星亮度等级/流量/光学波段；匹配与叠加显示用。 |
| 恒星检测 / 星点（detection） / 星等阈值 σ | `FrameAnalyzer` 检测亮斑（连通域/PSF）；阈值如 5σ/7σ 自适应阶梯。 |
| 星图识别 / 三角匹配 / Wahba | `PlateSolver` 由星对三角形/候选与星表匹配求姿态（Wahba 问题），得到 camera→ICRS 旋转 `plate.rotation`。 |
| 星对几何（Star Pair Geometry） | `StarPairGeometry`：两两匹配星夹角/正交基构造候选姿态 + 共识 + Wahba 精化；`pairSupport/pairTotal`。 |
| 星对矢量天顶（pair vector zenith） | `upPairCam = R_pair^T · upTruthTod`（需 GNSS 真值天顶）；`pairZenithDiffArcsec` 衡量星对 vs Wahba 姿态天顶差；当前仅天顶图诊断，不参与生产结算（见 PROGRESS §291/§292）。 |
| 天顶（zenith）/ 天顶赤纬 | 站点铅垂线向上方向；TOD 赤纬≈大地纬度；由重力+外参+星垂得到相机系 `upModelCam`，再投到 TOD。 |
| 重力窗口 / GravityWindow | 以曝光中点/传感器时间为锚取 IMU 陀螺补偿的重力方向 `upCam`；含静态/σ 评估。 |
| 真北 / 磁北 / 磁偏角 | 地理/椭球北 vs 地磁北；`SolveChain`/星图得真北；电子罗盘红针=磁北（raw accel+mag 优先）；磁偏角未补偿（需用户参考/仅粗对准）。 |
| 机头 / +Y / 镜头朝向 | 手机设备 +Y（屏幕上方）；真北方位/俯仰；竖持时 +Y 对倾角极敏感，App 给警告并限制北向锁定。 |
| 盲对时（BlindTime） | 由星图天顶 LST 反求 UTC（无需 GNSS，仅需站点经度粗值/时间窗口）；`BlindTime.utcFromLst`。 |
| 视差 / 光行时 / 晨昏折射 | 日月/行星视位置修正项；`EphemerisProvider`/`JplEphemeris` 站心 API。 |
| 日月高度残差 / 两体天顶 | 实测日月高度 vs 模型高度的残差；两体/多历元拟合天顶偏差或外参候选（`TwoBodyFit`/`JointSolver`）。 |
| 两体 / 水镜（mirror） | 同框两体（双星/月面等）与水面镜像（反射像）辅助约束/诊断；水镜预测 `MirrorGeometry`。 |

---

## 3. IMU / 相机 / 标定 / 解算术语

| 术语/缩写 | 含义 / 在本项目中的用法 |
|---|---|
| IMU | Inertial Measurement Unit，惯性测量单元；Android 加速度计/陀螺仪/磁力计（+旋转矢量虚拟传感器）。 |
| 加速度计 / 陀螺仪 / 磁力计 | 测比力/角速度/磁场；`HMat.attitudeFromAccelMag` 由加速度+磁场求绝对姿态；`GyroHarnessSession`/`HoldSession`/`GyroNorthSession` 积分。 |
| 零偏（bias） | 传感器输出常值偏差；加速度计零偏（m/s² 或 mg）影响倾角/天顶；任意姿态 LM 拟合 b+g，六面法保留作对照。 |
| 任意姿态零偏拟合 | `ArbitraryPoseBiasCalibration`：任意稳定姿态 a_i=b+g·u_i，LM 最小化径向残差；6–12 姿态，只拟合 b+g，不含刻度/轴间。 |
| 等效倾斜 | 由零偏模长 arctan(|b|/g) 折算的倾角误差（度/mg）。 |
| AccelMap / S 矩阵 | 加速度计 3×3 刻度/轴间/非正交串扰修正矩阵（星图天顶自标定）；`accelMap`。 |
| 外参（extrinsic）/ 手眼标定 | 相机 ↔ IMU 旋转修正（小角 rx/ry/rz 或 3×3 矩阵）；`ExtrinsicConfig`、`ExtrinsicEstimator`、手眼 `HandEye`/`JointSolver`。 |
| 垂线外参 / 双铅垂线 | 非星空法：拍两根铅垂线，`PlumbCalibrationSolver` 选线/交点/垂线方向求外参候选；`垂线外参采集/评估`。 |
| 点阵板外参 | 另一非星空实验方法（当前入口隐藏）；用点阵 PnP 候选。 |
| 星垂（StarVertical / dt） | 相机系小倾角垂直修正（仅星光定位分支）；`StarVertical.correctUp`；由星图天顶法（`StarZenithFit`）或日月高度法（`StarVerticalFit`）拟合，带外参指纹绑定。 |
| StarVerticalFit / StarZenithFit | 两种星垂评估实现：旧日月高度残差法 / 星图天顶法（ICRS→TOD、光行/折射/重力中点修正）；有星包时优先星图天顶法。 |
| 成对 Profile | 外参 + 星垂指纹绑定的一组配置（`CalibrationProfiles`）；可冻结/新建/切换；active profile 决定生产解算标定。 |
| 外参/标定指纹 | 矩阵/向量哈希/拼接字符串，用于 star-vertical 与外参匹配校验；不匹配则星垂不使用。 |
| 内参（intrinsics） | 相机内部几何：fx/fy（像素焦距）、cx/cy（主点）、k1/k2/k3/p1/p2（Brown-Conrady 畸变）、projection（pinhole/fisheye_equidistant）。 |
| `LENS_INTRINSIC_CALIBRATION` / `LENS_DISTORTION` | Android Camera2 HAL 提供的厂商内参与畸变数组；本项目按 [fx,fy,cx,cy,skew] 与 [k1,k2,k3,p1,p2] 读取（skew 未用）。 |
| calibration / estimated / assumed | `IntrinsicsRecord.source`：硬件或文件标定 / 焦距像元推算 / 兜底假设。 |
| cam0 / cam3 | 相机 ID；本机 cam0（主摄后置）有 HAL calibration、畸变全 0；其它 cam（如超广角 cam3）未验证，勿套用。 |
| 点阵图（dot-grid） | A4 9×13=117 点、20 mm 间距、点径 3.6 mm；PDF 第 1 页纯点阵可打印、第 2 页说明；PNG 300 dpi；`CalibrationPatternExport`。 |
| 桌面内参工具 | `tools/calibrate_intrinsics.py`：读 12 帧点阵包 → 检测点阵/标定 → `calibration.json`（RAW 2×2 合并缩放回全分辨率）；本机 cam0 非必需，其它 cam/维修时才用。 |
| Brown-Conrady / 针孔 / 鱼眼等距 | 相机投影模型；`CameraIntrinsics.project/unproject` 实现畸变正/反解（牛顿迭代）；`Projection` 枚举。 |
| 主点 / 焦距 / FOV | cx/cy / fx,fy / 视场角；`CameraIntrinsics.fovXDeg`。 |
| 内参缩放 | `IntrinsicsRecord.toCameraIntrinsics(frameW,frameH)`：fx/fy/cx/cy 按帧/存储宽高各缩放；畸变系数为归一化量不缩放；本项目包内 intrinsics 按 4096×3072 存、RAW 帧 2048×1536 时各减半。 |
| RAW16 / 2×2 binned | Camera2 RAW_SENSOR 16-bit；`StarCamera` 把 4096×3072 按 2×2 合并成 2048×1536 保存；`source=raw16`。 |
| YUV_420_888 / 预览 | 普通 YUV 预览/采集帧；`StarCamera`/`FieldSessionController`。 |
| cameraFromDevice / 传感器朝向 | 相机坐标系与设备坐标系旋转（默认 sensorOrientation=90）；`DeviceFrame.cameraFromDevice`。 |
| 欧拉角 / 旋转向量 / 旋转矩阵 / 四元数 | 旋转表示；本项目的 rotVec 外参（rx,ry,rz）、3×3 `m`、四元数（Android rotary vector [x,y,z,w]）。 |
| Rodrigues / expSO3 / 姿态积分 | 轴角→旋转矩阵；`HMat.expSO3`、`HoldSession`/`GyroHarnessSession` 陀螺积分。 |
| LM（Levenberg–Marquardt） | 非线性最小二乘算法；任意姿态零偏拟合、星历光行时/参数迭代等。 |
| SVD / 特征值分解 / Procrustes / Wahba | 姿态求解数学工具；`StarPairGeometry`/`PlateSolver`/Commons Math3 对称特征值。 |
| 静态判决 / stable / stillGate | 由加速度模/角速度/抖动门限判断手机静止；不满足则给 NOT_STATIC/拒绝锁定。 |
| 陀螺尺度（gyroScale） | 台架搬运自标定的陀螺比例修正（`gyroScale`/设置页可重置）。 |
| 航向 / 倾角 / 水平 | 机头方位（度，北起顺时针）、倾角、水平状态；电子罗盘/北向指示/守北用。 |
| 红针 / 蓝针 | 电子罗盘/北向指示：红=磁北在屏幕上的方向（优先 accel+mag；无磁力计回退系统 RV）；蓝=锁定/解算真北（陀螺跟踪）。 |
| 守北 / 北向指示（60 s） | 锁定一次真北后陀螺短时跟踪方位（`HoldSession`/`northHold`）；过期/退化会禁用。 |
| 双位置陀螺寻北（GyroNorth） | 两位置地球自转角速度差求北（`GyroNorth`/`GyroNorthSession`/`NorthScreen`）；需纬度（城市级）。 |
| 初始对准（Aim） | 预览罗盘+俯仰辅助对准、水镜/日月候选提示。 |
| 重力/加速度符号约定 | Android 比力：平放屏幕朝上时 a≈+9.81 沿 +Z；`HMat`/`AttitudeFromAccelMag` 约定一致。 |
| 磁偏角 / 磁场强度（µT） | 磁北与真北差；红针不做磁偏角修正；磁场强度 <25 或 >65 µT 提示干扰。 |
| σ（sigma）/ 1σ / RMS | 不确定度标准差/均方根；`gravitySigmaDeg`、`sigmaAzDeg`、`sigmaMs`、`rmsArcsec`；结果卡/评测 summary 使用。 |
| 置信椭圆（ErrorEllipse） | 位置随机误差椭圆（1σ/95% 半长轴）；仅随机项，系统误差可能使其偏乐观。 |
| FixObs / 联合解算（Joint） | 星光/日月等观测与固定站点/位置的联合最小二乘（`JointSolver`/`SessionJointAnalyzer`）。 |
| 候选姿态 / consensus / support / tolerance | 星对候选的匹配星数/总星数/容差（600″）；用于星对诊断。 |
| 解算快照（solve_snapshot / calibration） | 采集包内记录采集时生效的标定/站点/NTP/星表标签；生产默认用当前 active profile，快照只作追溯/跨终端复核。 |
| 数据包 / 会话 / session | `BundleReader` 读取的 zip：`session.json` + frames/imu/gnss；前缀 sun-/moon-/star-/ext-/cal- 区分类型。 |
| 前向/后向兼容字段 | `wallClockUtcMs`/`utcCorrected`（新包 utc 已修正）、`utcExposureMidMs`、`solveSnapshot` 等；旧包缺失时回退规则见代码。 |
| 星历回退 | DE440s 未安装/损坏时 `EphemerisProvider` 回退旧 Meeus/根数；状态聚合/DiagLog 可见。 |
| 状态聚合 / 诊断日志（DiagLog） | 首页状态汇总（星历/站点/标定/NTP/上次解算等）；DiagLog 即时 flush、合并磁盘历史、可导出。 |
| 天顶误差示意（Zenith Diagram） | 星空亮度底图+RA/Dec 网格+模型/真/星对天顶+匹配星+误差放大窗；全屏旋转/PNG/CSV；诊断不改标定；需 `includeStarPairZenith=true` 才有星对层。 |
| `pair_diff` / `pairZenithDiffArcsec` | 星对姿态与 Wahba 星图姿态在 GNSS 真天顶方向上的夹角（角秒）；诊断量，不用于解算。 |
| `upModelCam` / `upPairCam` / `upTruthCam` | 模型（重力+外参+星垂）天顶 / 星对矢量构造天顶（需 GNSS 真值）/ 真值天顶在相机系的方向。 |
| uptime/墙钟/单调钟 | Android `elapsedRealtimeNanos` vs `System.currentTimeMillis`；帧用 sensorTimestamp（REALTIME）与墙钟快照；UTC 修正见 `FrameTimestampTest`。 |

---

## 4. 业务 / 界面 / 数据 / 发布术语

| 术语/缩写 | 含义 / 在本项目中的用法 |
|---|---|
| 星图定北 | 星图页：拍一帧或选采集包，星解/日月解算得到真北+盲对时；支持参考 GNSS/当前站点对照。 |
| 陀螺罗盘 / 电子罗盘 | mode 4 的 SensorsScreen：实时磁北红针、机头方位、象限、倾角、水平、磁场强度/解读；可锁定解算真北。 |
| 陀螺台架 | HarnessScreen（mode 0）：方向盘+水准泡+参数；内部台架/诊断入口。 |
| 寻北（NorthScreen） | 双位置陀螺寻北实验页面；红针真北表盘；输出（非严格消费级）。 |
| 守北（HoldScreen） | 锁定真北后的短时指向跟踪；蓝针锁定方位、红针磁北参考。 |
| 首页（HomeHub） | 状态聚合 + 原理/使用/关于弹窗入口。 |
| 设置（SettingsHub） | 外观（夜间琥珀/色觉辅助）、NTP 对时、诊断日志、标定（含陀螺尺度/入口）、陀螺仪测试、采集页、关于。 |
| 采集页（FieldScreen）/ 完整采集页 | 相机预览、参数、预检、标定采集（外参/内参/垂线/点阵/日月计数）、打包导出。 |
| 采集包与解算（全屏弹窗） | 星图页「采集包与解算」打开的全屏 Dialog（`BundleSheet`）：顶部数据包类型并列图标多选筛选，列表多选采集包后单包解算/联解，可校时/刷新/导出报告；`会话` 页同样带类型筛选。 |
| 数据包类型筛选（PackageTypeFilter） | `PackageTypeFilterRow`：星光 ★ / 太阳 ☀ / 月亮 ☾ / 外参 ⚙ / 标定 ▦ / 旧版 ○ 并列图标，小方框为多选标记；可多选、可「全选」恢复；类型由 `SessionJointAnalyzer.kindOf(file)` 按文件名前缀分类。 |
| 系统 GPS 实时状态（aimGps*） | 对准辅助每 500 ms 刷新：GPS 关闭/不可用→提示并暂停高度/方位参考，**仍给出不依赖 GPS 的天体相互角距**；开启等待卫星定位→同样给互角距；获得可信实时定位→相互角距 + 高度/方位参考（方位）。 |
| 相机视场对角固定值 | 各对天体说明里的「相机视场对角固定 82°」是当前相机的**视场对角线**（同一相机/同一内参下固定，不随天体对变化）；每对天体自己的角距是前面的「角距 XX°」。判断可同框：角距 ≤0.75×视场对角=可同框；0.75–1.0=仅对角线边缘可同框；>1.0=接近/超出视场。 |
| 对准辅助 | 磁罗盘粗对准：机头方位/俯仰、系统 GPS 状态、天体相互角距（同框/视场判断）、实时高度/方位参考、可见星数估计（Bortle）。 |
| 标定页外参/内参列表 | 外参卡自动筛选 `ext-` 星光手眼外参包；内参卡自动筛选 `cal-` 点阵内参包（按 session.json note 排除 `PLUMB_CALIBRATION`/`DOTGRID_CALIBRATION` 非星空外参包）；单选后各自独立「解算所选外参包 / 解算所选内参包」。 |
| 机内内参解算（IntrinsicCalibrator） | 纯 Kotlin 点阵内参：41×41 自适应阈值暗点连通域 → 最近邻方向直方图行聚类成 9×13 点阵 → Hartley 归一化 DLT 单应 → Zhang 闭式（零倾斜/零畸变针孔 fx/fy/cx/cy）→ 单应姿态分解重投影 RMS；RAW16 自动 ×2 写入 `calibration-cam<镜头>.json`。与桌面 OpenCV 完整畸变标定的差别。 |
| 星垂/两体列表固定按钮 | 包列表限制最大高度（星垂 170dp、两体 150dp、外参 150dp、内参 140dp）并在卡片内独立 verticalScroll；「评估星垂/写入评估值」等按钮在列表滚动区之外，不随列表滑动。 |
| GNSS 可信自动对时 | 上游 0.9.139：打开状态聚合时实时检测 GPS 时间可信度；时钟陈旧 && 设置 `auto_gnss_time` 开 && 安全闸通过时，自动用可信 GNSS UTC 经单调时钟外推到当前真实 UTC 对时一次；基础不确定度 `100 + min(ageSec,30)×20 ms`（约 100–400 ms）；记录 `lastSyncSource=gnss`。 |
| GNSS 时间安全闸（GnssTimeTrustGate） | 纯函数：权限已授、系统 GPS 开关开、provider 为实时 gps（非 network / gps:last-known）、龄期 0..15 s、精度 0..50 m、卫星 ≥4、完整性 level=OK、UTC≥2020-01-01；任一不满足 trusted=false + 原因。拒绝网络/旧位置/过期/弱信号/跳变/拒止。 |
| GNSS 完整性 Integrity | GnssRecorder 基于卫星数/C-N0 均值与下跌/定位龄期/位置跳变的级别：OK / DENIED / NO_FIX / NETWORK_ONLY / WEAK / JAMMING_SUSPECT / SPOOFING_SUSPECT；OK 才允许 GNSS 自动或一键对时。 |
| 手动对时（UTC） | 用户在状态聚合输入准确 UTC（YYYY-MM-DD HH:mm:ss，2020–2100，UTC 非本地）；只保存本 App UTC 偏移（不改系统时间），基础不确定度 ±750 ms，来源 manual；不依赖 GNSS/网络。 |
| 对时来源 / 基础不确定度 | `ClockStatus.lastSyncSource`：ntp / gnss / manual；`ClockMonitor.recordSync(offset, source, baseUncertaintyMs)` 持久化来源码与基础不确定度；总不确定度 = 基础 + 墙钟跳变 + 30 ppm 漂移 + 无网附加。 |
| 状态聚合模板（上游 0.9.139 StatusContent） | 标题「系统状态」+ NTP校时/刷新；圆点 StatusRow（绿/橙/灰三态）标签固定 74dp；行含相机、内参、实时 IMU、外参、星历+DE440s 说明、加速度零偏、GNSS、时钟、syncMsg、GNSS对时可信度、自动开关状态、安全闸规则、电量、可用存储、版本；按钮 GNSS对时（仅可信可用）/手动对时、去采集/看会话。 |
| 会话 / 采集包与解算 | 本地 sessions zip 管理、重命名/导出/分享/清理；多选联解/报告导出（Results/Sessions 组件）。 |
| 参考 GNSS 对照 | 同一帧同一标定只换站点（当前站点 vs 包内可信 GNSS 站点），显示 Δ真北/ΔUTC；只认 trusted GPS/synthetic。 |
| 竖持警告 / 退化 | 拍摄仰角大（机头 +Y 靠近天顶），机头方位敏感；自动禁用北向指示并提示。结果过期（>5min/旧包）标“方位已退化，不可锁定”。 |
| 预览参数持久化 | 曝光/ISO/预览模式/变焦按模式保存，切页回来保持；SharedPreferences `preview_params` 等。 |
| 夜间模式（琥珀）/ 色觉辅助 | 夜间暗适应配色；红/蓝针与状态语义用形状/蓝橙替代红绿。 |
| 磁场解读 | 电子罗盘底部卡片：正常（25–65 µT）/偏弱/偏强，说明附近磁干扰。 |
| 离线批量评测 / 离线脚本 | `tools/offline/*.ps1` + `:app:offlineEval`（stars/sun/moon/starpair/inspect）；PC 多进程分片；不依赖手机。 |
| `dt_frame_s` / `dt_gnss_s` | 离线评测列：解出 UTC−帧 utcMs / 解出 UTC−GNSS truth utc_ms（秒）。 |
| `valid` / `MinMatched` / `MaxDecErr` | 星包有效帧门槛；`valid=1` 才入 summary（CSV 输出全部帧）；默认 matched≥5、天顶赤纬误差≤1°、reason=null。 |
| 旧基线（old） | `docs/diagnostics/backup-before-plumb-pair-20261222` 的外参 5.669°+星垂 5.677°（历史错误参考系补偿）；仅 A/B 复现，不应作为新数据配置。 |
| 当前 active profile | `plumb-1169-dt0054`：外参 1.169° + 星垂 dt≈0.054°；`docs/diagnostics/active-pair-20261222` 副本。默认生产解算用它。 |
| 审计/复核（Audit / Review） | 对历史数据/代码路径的独立验证（星对、内参、对时复评等）；结果可能存本地 `docs/diagnostics/`（不入库）。 |
| 脱敏 / 占位坐标 | README/PROGRESS/测试/工具默认使用约 0.1° 粗化（真实采集坐标只保留小数点后 1 位）、示例站点名/值；真实采集包、日志、截图、精确坐标不入库/不发 Release。 |
| 发布（Release） | GitHub Releases 发布已签名 `gyroharness-<ver>-release.apk`；keystore/password 在项目外备份；`field` 签名回退仅供测试。 |
| 隐私 / 敏感信息 | 精确位置/GNSS 轨迹、个人站点名、设备序列号、原始采集包、日志、截图、签名密钥/密码、token/SSH 私钥等；按 README §5 清单处理。 |

---

## 5. 核心函数/类词汇表（人工整理；全量逐符号见 [GLOSSARY_SYMBOLS.md](GLOSSARY_SYMBOLS.md)）

### 5.1 `astro/`：时间、坐标、星表与姿态

| 符号 | 用途 |
|---|---|
| `Precession.icrsToTod(jdTt)` / `Precession.matrix(...)` | ICRS(J2000)→TOD 正向岁差+章动矩阵；修复反向矩阵 bug（PROGRESS §282）。 |
| `SkyContext.at(utcMs)` | 给定 UTC 的时刻上下文：JD/GAST 等（`gast` 用于 LST/站心）。 |
| `AstroTime.*` | 儒略日/UTC/TT/TDB 相互换算。 |
| `StarCatalog.fromFile(file)` / `SkyIndex` / `vectorOf` | 读取二进制星表、按拍摄时刻传播自行、取单位方向向量。 |
| `CameraIntrinsics` / `project` / `unproject` | 针孔/鱼眼投影与 Brown-Conrady 畸变正反解。 |
| `PlateSolver.solve` / `SolveChain.fromPlate` / `PositionSolver.solve` / `BlindTime.utcFromLst` | Wahba 星图姿态、由天顶/时间同时求真北与 UTC、位置解算与星时反求 UTC。 |
| `StarPairGeometry.consensus` / `starPairAudit` / `rotationFromStarPair` | 星对候选姿态共识与几何审计（诊断/质量）。 |
| `Solve.kt` 星图匹配工具 / `Triangles` | 星对夹角、星表候选匹配等。 |
| `DeviceFrame` / `Synthetic` / `FrameAnalyzer` | 相机与设备系旋转；合成场景生成；星点检测 `FrameAnalyzer.analyze`。 |
| `SunFix.solve` / `MoonFix.solve` / `Moon.*` / `Planets.*` / `StarFix.solve` | 太阳/月亮/行星历表与日月高度解算；星图单帧解算（`StarFix`）。 |
| `EphemerisProvider.*` / `JplEphemeris` / `SpkReader` / `KernelInstaller` | DE440s 读取/安装/统一星历门面；`Sun/Moon/Planets` 的 TOD/站心 API。 |
| `Refraction.apparent/trueDirection` / `GravityWindow` / `GravityEstimator` | 折射改正；曝光中点重力窗口/陀螺补偿。 |

### 5.2 `field/`：采集包、分析器与标定求解

| 符号 | 用途 |
|---|---|
| `BundleReader.open(zip)` / `SessionManifest` / `SessionFormat` / `IntrinsicsRecord.toCameraIntrinsics` | 读取 zip（session.json/frames/imu/gnss）、解析 manifest、内参按帧缩放。 |
| `FieldAnalyzer.analyze(...)` / `gravityAt` / `FrameAnalysis` / `SessionAnalysis` | 离线分析核心：星点检测→匹配→姿态/天顶/位置；日月/两体/水镜分支；输出帧结果/真值/星对（`includeStarPairZenith`）。 |
| `SolveSnapshot.fromMap` / `resolveSolveInputs` | 包内历史标定/站点/NTP 快照解析与输入优先级（生产默认当前 active）。 |
| `ExtrinsicConfig.load/applyTo/angleDeg/fingerprint` / `ExtrinsicEstimator` | 外参模型/应用/角度/指纹；外参估计。 |
| `StarVertical.load/correctUp/magnitudeDeg` / `StarVerticalFit` / `StarZenithFit` | 星垂模型/应用到天顶；日月高度法/星图天顶法评估。 |
| `PlumbCalibrationSolver` / `MirrorPair` / `JointSolver` / `SessionJointAnalyzer` / `TwoBodyFit` | 铅垂线外参评估；水镜联合；多观测联合解算；多包联合分析；两体拟合。 |
| `ArbitraryPoseBiasCalibration` / `ImuBiasCalibrator` / `AccelBiasStore` / `DeviceCalib` | 任意姿态零偏 LM 拟合；采样/存储/应用；标定参数聚合（外部优先内部回退）。 |
| `CalibrationProfiles` / `PlumbCalibrationStore` / `DeviceParams` / `StarVerticalTool` | 成对 profile 存储/切换/冻结/拟合；垂线候选存储；设备参数初始化；星垂工具。 |
| `SiteBook.parseImport/merge` / `GnssRow` / `GeoFix` / `ErrorEllipse` | 站点导入/去重；GNSS 真值与位置误差模型。 |
| `SolveChain.fromPlate`（field/astro 协作） / `StarFix.solve` | 天顶→LST/UTC/真北；星图单帧结果封装。 |
| `FieldAnalyzer.estimateIntrinsics` / `FieldAnalyzer.pickTruth` | 内参兜底/真值选择（排除 last-known/network）。 |

### 5.3 `core/`、`android/`、`ui/`、`harness/` 关键入口

| 符号 | 用途 |
|---|---|
| `ClockMonitor` / `NtpClient` / `AndroidTimeSource` / `SharedPreferencesStore` / `BoundedLruCache` | 时钟状态/NTP 对时/持久化/有界缓存。 |
| `StarCamera` / `CameraProbe` / `CameraInventory` / `ImuBiasCalibrator` / `GnssRecorder` / `DiagLog` | 相机打开/RAW/YUV/预览/能力枚举；IMU 采集；GNSS 记录；诊断日志。 |
| `FieldSessionController` | 采集状态机：预览、曝光/ISO、手动标定逐帧、内参/外参/垂线/点阵/日月；打包；标定预览切换。 |
| `GyroHarnessActivity` | 主 Activity：模式路由（首页 -1/台架 0/寻北 1/守北 2/星图 3/罗盘 4/设置 5/标定 6）、传感器路由、解算 `solveBundle`、overlay、状态聚合、解算结果/参考 GNSS。 |
| `StarFixScreen` / `NorthScreen` / `HoldScreen` / `SensorsScreen` / `HarnessScreen` / `CalibScreen` / `SettingsHubScreen` / `HomeHubScreen` | 主要 Compose 页面/模式；其中 `StarFixScreen`=星图定北、`SensorsScreen`=电子罗盘、`CalibScreen`=标定入口、`SettingsHubScreen`=设置。 |
| `BiasCalibrationScreen` / `ProfilesScreen` / `PlumbCalibrationScreen` / `ZenithDiagramScreen` / `ZenithDiagramRenderer` / `ZenithErrorModel` | 任意姿态标定全屏页；成对 Profile；垂线评估；天顶误差示意（模型/渲染/缓存/导出）。 |
| `SunFix.solve` / `MoonFix.solve` / `GyroNorthSession` / `GyroNorth` / `HoldSession` / `GyroHarnessSession` / `HarnessMath` (`HMat`) / `StarZenithFit` | 日月高度解算；陀螺寻北/守北/台架积分；姿态数学库（Rodrigues/attitudeFromAccelMag/northScreenDeg 等）；星图天顶星垂拟合。 |
| `Theme.kt` (`HarnessMaterialTheme`, `applyTheme`, `App*` 颜色) / `Kit.kt` (`CompassDial`, `SectionCard`, `Btn`, `StatusChip`) | 深色/夜间琥珀主题与通用 Compose 控件。 |
| `tools/offline/OfflineEvalMain` / `eval-stars.ps1` / `eval-sunmoon.ps1` / `eval-starpair.ps1` / `inspect-intrinsics.ps1` / `run-offline-eval.ps1` | 离线批量评测 CLI/脚本；`inspect`=内参审计；`stars`=星包对时/寻北；`sun/moon`=日月对时；`starpair`=星对诊断。 |
| `tools/build_function_index.py` | 生成本文档索引 `FUNCTION_INDEX.md` 与全量符号词汇表 `GLOSSARY_SYMBOLS.md`。 |
| `PackageTypeFilter.kt`（`PackageTypeOption` / `PACKAGE_TYPE_OPTIONS` / `PACKAGE_TYPE_KEYS` / `packageTypeLabel` / `PackageTypeFilterRow`） | 采集包/解算界面数据包类型筛选组件（并列图标、可多重勾选）。 |
| `StarFixDialogs.BundleSheet` / `SessionJointAnalyzer.kindOf` / `Storage.kindOf` | 全屏采集包与解算弹窗；按文件名前缀（sun-/moon-/star-/ext-/cal-/其它）分类采集包。 |
| `FieldSessionController.State.aimGpsOn / aimGpsUsable / aimGpsReady / aimGpsStatus`；`FieldSessionController.updateAim` | 对准辅助实时 GPS 状态与文本（系统 provider 开/关 + 定位权限 + 可信 GPS/GNSS 实时定位），500 ms 更新；仅 `bestTrustedLive(120s)` 用于高度/方位，关闭 GPS 时不用旧定位。 |
| `IntrinsicCalibrator`（`solve` / `solveFrames` / `GrayFrame` / `Result` / `Outcome` / `detectGrid` / `orderGrid` / `estimateHomography` / `zhangIntrinsics` / `poseFromHomography`） | 机内点阵内参解算；`solve(zip)` 读 `capture.mode=raw16` 自动 ×2；`solveFrames` 可直接用灰度帧测试；SVD 使用 Commons Math3。 |
| `CalibScreen` 的 `extBundles/extSelected/onSolveExtrinsic/extrinsicSolveText`、`intrinsicBundles/intrinsicSelected/onSolveIntrinsic/intrinsicSolveText`；`SingleBundleList` / `MultiBundleList` | 标定页外参/内参自动筛选列表与独立解算按钮；`MultiBundleList` 用于两体/星垂的固定高度独立滚动列表（按钮在外面）。 |
| `GyroHarnessActivity.isIntrinsicCalibZip` / `manifestNote` / `runExtrinsicOn` / `runIntrinsicOn` | 读 zip 中 session.json note 分类点阵内参包（带缓存）；按所选包解算外参（沿用 3° 门闸/二次确认/冻结保护）或内参（写 calibration-camX.json 并 refreshPreflight）。 |
| `IntrinsicCalibratorTest` | 合成 9×13 点阵 12 视角自检：fx/fy/cx/cy、重投影 RMS（默认测试集新增 1 个测试）。 |
| `core/GnssTimeTrustGate`（`evaluate` / `Result` / DEFAULT_MAX_AGE_MS=15000 / DEFAULT_MIN_SATELLITES=4 / DEFAULT_MAX_ACCURACY_M=50 / MIN_VALID_UTC_MS`） | 移植上游 GNSS 时间可信安全闸纯函数；`GnssTimeTrustTest` 覆盖健康实时 GPS、网络/last-known 拒绝、GPS 开关/权限、过期/低精度/少卫星、完整性级别/UTC 合理性与安全闸原因。 |
| `GnssRecorder.TimeSample` / `TimeTrust` / `Integrity` / `integrity()` / `trustedTimeSample()` / `trustedLiveCount` / `bestTrustedLive` / C/N0 历史与位置跳变 | 实时 GPS 采样、完整性评估与可信时间样本（含 utcMs/elapsedRealtimeMs/ageSec/satellitesUsed/accuracyM）；`trustedTimeSample` 仅当安全闸通过才返回 sample；保留既有真值/对准快照接口。 |
| `ClockMonitor.recordSync(offsetMs, source, baseUncertaintyMs)` / `ClockStatus.lastSyncSource` / `ClockStatus.utcOffsetUncertaintyMs` | 记录对时来源与基础不确定度（ntp=5ms / gnss 按龄期 / manual=750ms），旧记录回退 5ms 且 source=null；`ClockSyncSourceTest` 覆盖三种来源与从未对时。 |
| `GyroHarnessActivity.applyGnssTimeTrust(automatic)` / `applyManualClockSync(targetMs)` / `syncGnssTime()` / `syncNtp()` / `recordClockSync(...)`；`prefs: auto_gnss_time` / `auto_ntp` | 状态聚合安全闸通过后写时钟并经单调时钟外推当前 UTC，同时同步 Activity 的 ntpOffsetMs/ntpOk/ntpStatus/gnssStatus/syncMsg 供解算与采集使用；手动 GNSS 检测最多等约 5 s 实时 GPS；手动 UTC 写 manual ±750 ms。 |
| `ui/StatusPanel.kt`（`HubStatusSnapshot` / `StatusPanelContent` / `HubStatusRow` / `HubSmallAction` / `rememberStatusImuLive` / `hubParseUtcMillis` / `hubBatteryPercent` / `hubFormatBytes`） | 状态聚合模板 UI：圆点行、实时 IMU 1 Hz 采样、GNSS/手动对时、手动 UTC 弹窗、电量/存储/版本、底部动作；`HomeHubScreen` 打开「状态」时回调 `onStatusActive(true)` 启动 GNSS 时间监听并在关闭/离开时停止。 |
| `SettingsHubScreen` 的 `autoGnssEnabled/onAutoGnssChange`、`HomeHubScreen`「去采集/看会话」→ `openBundleSheetOnEnter` | 设置→NTP 对时的「GNSS 可信自动对时」开关（`starpos` prefs `auto_gnss_time`，默认开）与可信 GNSS 手动按钮；状态聚合「看会话」跳转星图页并自动打开全屏「采集包与解算」。 |

---

## 6. 维护约定

- 新增/重命名函数或术语时：运行 `python tools/build_function_index.py` 更新 `FUNCTION_INDEX.md` 与 `GLOSSARY_SYMBOLS.md`，并在本文件 §2–§5 增补人工释义。
- 不在 `README.md`、`GLOSSARY.md`、`FUNCTION_INDEX.md`、`GLOSSARY_SYMBOLS.md`、`PROGRESS.md` 中写入真实采集坐标、个人站点名、设备序列号/路径或其他隐私数据。`docs/`、`field-inbox*/` 不随仓库发布。
- 许可/第三方数据变更时同步更新 [THIRD-PARTY.md](THIRD-PARTY.md) 与 `app/src/main/assets/de440s-NOTICE.md`。
