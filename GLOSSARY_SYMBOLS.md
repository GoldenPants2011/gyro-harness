# 全量函数 / 类型符号词汇表（自动生成）

> 由 `tools/build_function_index.py` 从主工程与测试源码的 KDoc/紧邻 `//` 注释自动摘要；未写注释的声明摘要为空（按文件/行/签名查阅 [FUNCTION_INDEX.md](FUNCTION_INDEX.md)）。
> 人工整理的专业术语、缩写与核心函数说明见 [GLOSSARY.md](GLOSSARY.md)。

## 主工程

### `android/AndroidServices.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | object | `Assets` | 从 assets 读取内置星表（需求 NFR-02：离线可用）。 |
| 13 | fun | `loadCatalog` | — |
| 20 | class | `SharedPreferencesStore` | — |
| 22 | fun | `getLong` | — |
| 23 | fun | `putLong` | — |
| 25 | fun | `getDouble` | SharedPreferences 没有 double：用字符串存储，避免精度陷阱 |
| 26 | fun | `putDouble` | — |
| 29 | class | `AndroidTimeSource` | — |
| 30 | fun | `wallClockMs` | — |
| 31 | fun | `elapsedRealtimeMs` | — |
| 33 | fun | `autoTimeEnabled` | — |
| 39 | fun | `networkAvailable` | — |

### `android/CalibrationProfiles.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | object | `CalibrationProfiles` | 成对外参/星垂 profile： - 每个 profile 独立保存 extrinsic.json + star-vertical.json（星垂带该外参指纹）； - 切换时原子地把两者同时写入 active 文件，避免只换外参导致旧星垂被拒绝； - frozen=true 时禁止改写该 profile（星垂自动/手动写入、切换回写都拒绝）； - 新星垂可在未激活的新 profile 上拟合，验证通过后再切换。 |
| 21 | class | `Info` | — |
| 31 | class | `FitResult` | — |
| 38 | fun | `root` | — |
| 39 | fun | `dirOf` | — |
| 40 | fun | `safeId` | — |
| 42 | fun | `ensureInitialized` | — |
| 45 | fun | `ensureInitialized` | — |
| 75 | fun | `activeId` | — |
| 80 | fun | `activeId` | — |
| 86 | fun | `list` | — |
| 109 | fun | `list` | — |
| 115 | fun | `createProfile` | — |
| 136 | fun | `createProfile` | — |
| 145 | fun | `switchTo` | — |
| 161 | fun | `switchTo` | — |
| 177 | fun | `setFrozen` | — |
| 182 | fun | `setFrozen` | — |
| 190 | fun | `isFrozen` | — |
| 193 | fun | `isActiveFrozen` | — |
| 200 | fun | `syncActiveFromFiles` | — |
| 215 | fun | `syncActiveFromFiles` | — |
| 228 | fun | `saveStarVertical` | — |
| 247 | fun | `captureActive` | — |
| 261 | fun | `saveStarVertical` | — |
| 278 | fun | `fitStarVertical` | 在指定 profile 的新外参下拟合并评估星垂：基线是该 profile 当前星垂（对新 profile 即0星垂）， 通过星图RMS安全闸 + 位置误差安全闸（或 force）后写入该 profile；不自动切换 active。 |

### `android/CameraInventory.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 10 | object | `CameraInventory` | 罗列本机所有相机/物理子相机的关键参数（自检页展示用）。 |
| 12 | fun | `describe` | — |

### `android/CameraProbe.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | object | `CameraProbe` | 相机能力探测与内参解析（需求 FR-03 的"出厂数据仅作初值"部分）。 优先级： 1) Camera2 `LENS_INTRINSIC_CALIBRATION`（厂商标定，通常只在部分机型/后置主摄可用）； 2) 由 `SENSOR_INFO_PHYSICAL_SIZE` + `SENSOR_INFO_PIXEL_ARRAY_SIZE` + 焦距推算（主点假设为图像中心）； 3) 兜底假设。 无论走哪条，`IntrinsicsReco |
| 26 | fun | `cameraManager` | — |
| 30 | fun | `pickBackCamera` | 优先选后置主摄（LENS_FACING_BACK 且支持的输出最大）。 |
| 47 | fun | `describe` | — |
| 105 | fun | `loadCalibrationFile` | 读取 tools/calibrate_intrinsics.py 产出的 calibration.json（adb push 到 app 私有目录）。 |
| 131 | fun | `resolveIntrinsics` | — |

### `android/CatalogHolder.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | object | `CatalogHolder` | 星表与索引的进程内缓存（J2000 原始 + hybrid 2026.5 优先；索引构建较慢，必须复用）。 |
| 15 | class | `Flavor` | — |
| 24 | fun | `flavor` | — |
| 34 | fun | `catalog` | — |
| 41 | fun | `index` | — |

### `android/CompassAim.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `CompassAim` | 电子罗盘 + 俯仰：给现场"对准天体"用。 - 方位：磁北起算（0=磁北，顺时针）； - 俯仰：**相机光轴**在水平面以上的角度（不是屏幕倾斜角）； - 精度：来自 Rotation Vector 传感器（SENSOR_STATUS_*）。 注：城市里钢筋/电子设备会让磁罗盘偏差 5–15°，仅作"大致对准"用； 真方位 ≈ 磁方位 + 磁差（本地附近约 −5.5°，见 FieldSessionController.DECLINATI |
| 44 | fun | `start` | — |
| 55 | fun | `stop` | — |
| 61 | fun | `onAccuracyChanged` | — |
| 65 | fun | `onSensorChanged` | — |
| 83 | fun | `updateFromAccelMag` | — |
| 91 | fun | `updateFromMatrix` | 由 device→world 旋转矩阵 R 求：相机光轴（设备系 −Z）的方位/仰角。 |
| 104 | fun | `aimFromMatrix` | 纯函数（可单测）：R 为 device→world（X 东、Y 北、Z 上），行主序 3×3。 相机光轴是设备系 −Z；返回 [方位角 0..360（0=北，顺时针）, 俯仰角 −90..90]； 矩阵退化时返回 null。 |

### `android/DeviceParams.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | object | `DeviceParams` | 本机设备参数（星垂修正 / 相机-IMU 外参 / 加速度零偏）的落盘与首次初始化。 设计原则： - **不把上一台/调试机的标定值打进 APK**；首次安装只写"零值"文件； - 参数保存在 App 私有目录（卸载才会清）；升级安装时**只补缺失文件**，绝不覆盖已有标定； - 离线分析/结果页从这些文件读取，而不是从 assets 内置默认值读取。 |
| 24 | fun | `ensureInitialized` | 首次启动/升级时调用：只创建缺失文件，不覆盖任何已有参数。 |
| 27 | fun | `ensureInitialized` | 纯文件版本，便于单元测试；只写缺失文件。 |
| 28 | fun | `existsAny` | — |
| 53 | fun | `starVertical` | 读取本机星垂修正；没有文件时返回 null（不做修正）。 |
| 55 | fun | `compatible` | — |
| 69 | fun | `invalidateStarVerticalAfterExtrinsic` | 外参变化后，旧星垂不再适用（StarVertical.correctUp 内部使用外参）。 保留备份并删除当前 star-vertical.json，强制重新标定星垂。 |

### `android/DiagLog.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | object | `DiagLog` | 轻量诊断日志（现场排查"卡帧/闪退/采集中断"用）。 设计目标： - **不依赖 adb**：写进 App 私有目录 `files/logs/diag.log`，现场可通过"分享日志"导出； - 同时镜像到 logcat（tag=dsh-diag），有 USB 时直接 `adb logcat -s dsh-diag`； - 内存保留最近 [MAX_MEMORY_LINES] 行，界面可查看；落盘按体积滚动（超过 1.5 MB 转 `di |
| 37 | fun | `init` | App 启动时调用一次（MainActivity.onCreate）。 |
| 51 | fun | `i` | — |
| 52 | fun | `w` | — |
| 53 | fun | `e` | — |
| 55 | fun | `write` | — |
| 82 | fun | `tail` | 最近 n 行（仅当前进程内存）。 |
| 84 | fun | `tailText` | — |
| 93 | fun | `recent` | 最近 n 行（合并磁盘历史 + 当前进程内存），供日志浏览/分享/诊断弹窗使用。 旧实现直接比较"磁盘行数 >= 内存行数"后二选一：只要 diag.log 有更多历史行，当前进程里 尚未刷盘的新日志就被整个丢掉，表现为"日志没生效/不更新"。0.9.133 起每条已立即 flush， 这里仍做一次基于重叠后缀的合并，兼容写入失败或旧文件。 |
| 100 | fun | `recentText` | — |
| 103 | fun | `file` | 日志文件（App 私有目录）；分享时用 FileProvider 授权。 |
| 105 | fun | `flush` | — |
| 110 | fun | `writeIntoBundle` | 把日志追加进采集包（zip 内 diag.log），便于离线排查。 |
| 122 | fun | `mergeLogLines` | 合并磁盘日志与当前进程内存日志（纯函数，便于单测）： - 磁盘历史在前，内存在当前进程后；二者可能有一整段相同后缀/前缀（内存日志已 flush 到磁盘）， 找到最大重叠并只追加未落盘部分，避免重复； - 只保留最后 [n] 行。 |

### `android/EphemerisAvailability.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | object | `EphemerisAvailability` | DE440s 随 APK 内置：启动时自动就绪，不再有 legacy/de440s 用户开关。 流程：优先复用已校验的外部/内部 kernel → 否则从 assets 原子复制并校验 SHA-256 → `JplEphemeris.install`。全部失败时卸载 reader，计算层自动回退到旧模型，并在首页显示原因。 |
| 26 | fun | `internalFile` | — |
| 27 | fun | `externalFile` | — |
| 35 | fun | `ensureInstalled` | — |
| 69 | fun | `statusText` | — |
| 77 | fun | `validKernelFile` | 仅用于诊断/测试：有效 kernel 文件位置（不安装）。 |

### `android/FieldSessionController.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 43 | class | `FieldSessionController` | 现场采集控制器：一次会话 = 相机手动曝光采若干帧 + IMU + GNSS + 时钟状态， 打包成 zip 供带回离线分析（"异步调试"链路的手机端）。 |
| 59 | class | `CanceledCapture` | 用户取消采集（不是错误，按"已取消"处理）。 |
| 62 | class | `PreviewMark` | 预览标记：亮星或月/日圆面。 |
| 70 | class | `Spec` | — |
| 95 | class | `Quality` | — |
| 105 | class | `State` | — |
| 235 | fun | `setCameraId` | 切换相机（如主摄 0 → 超广角 3 → 长焦 4）。 物理子相机能否直接 openCamera 取决于厂商；失败会走 openPreview 的错误提示。 |
| 248 | fun | `setMirrorAssist` | 水镜辅助开关（相机高度 = 镜头到水面的竖直距离，米）。 |
| 261 | fun | `startAimMonitor` | — |
| 276 | fun | `cameraDiagonalFovDeg` | 当前预览的视场对角线（度）；拿不到内参/尺寸时返回 null。 |
| 296 | fun | `updateAim` | 更新罗盘朝向 + 多天体候选。 2026-12-21 对齐 star-positioning 0.9.93/0.9.108：解耦 GNSS（无定位也给角距与视场关系）、 同框判断按当前相机视场对角线（不再固定 3–38°）；有定位时只把地平线以上的天体算作同框候选， 并用含月亮视差/折射的地平坐标算角距。 |
| 309 | class | `Body` | — |
| 311 | fun | `addBody` | — |
| 326 | fun | `sepDeg` | 角距：有 GNSS 时用地平坐标（含月亮视差/折射，更准；月亮视差可达 ~1°）；无 GNSS 时退回赤经赤纬 |
| 328 | fun | `vec` | — |
| 430 | fun | `computeMirrorMarks` | 水镜预测：假设水面水平，直射像与反射像（高度取反）在当前相机姿态下的像素位置， 以及"镜头高 H 时，托盘应放在多远的水平距离 d = H / tan(h)"。 只用于粗对准（罗盘方位有 5–15° 误差、假设无滚转）。 |
| 441 | class | `B` | — |
| 457 | fun | `addMark` | — |
| 481 | fun | `triggerCalibrationFrame` | UI 按钮"拍一帧"：手动标定时调用，拍第 k+1 帧。 |
| 490 | fun | `updateCalibrationExposure` | 标定过程中用户改快门/ISO：写这里，采集循环下一帧起采用；0 = 沿用 Spec 预设。 |
| 506 | fun | `enterCalibPreview` | 外参标定开始前调用：临时切到「找星」预览（对准星空用）。恢复用 [restoreCalibPreview]。 |
| 530 | fun | `restoreCalibPreview` | 标定结束/取消后还原进入前的预览模式、自动曝光与跟随参数（不写 prefs，用户设置保持原样）。 |
| 560 | fun | `updateNote` | — |
| 568 | fun | `startGnssMonitor` | 预检阶段就开始监听 GNSS，UI 才能显示权限 / 卫星数 / 最近定位。 采集时复用同一个 recorder（`clearLive()` 保证真值只来自本次会话）。 |
| 617 | fun | `openPreview` | 进入采集页就打开相机预览（不等用户点"开始采集"）。 之前只有点采集才 open()，且会话只建一次：TextureView 晚到就永远黑屏。 |
| 703 | fun | `onScreenResumed` | 从后台/其他应用（如原生相机）回来时调用： - 相机被抢占过（device/session 失效）→ 关掉重开，并按退避重试（对方可能还占着相机）； - 相机仍可用 → 重装预览请求 + 重启找星探测。 |
| 735 | fun | `setTunables` | 预览调参：把现场可调参数推到相机并回写到状态。 |
| 781 | fun | `saveTunePrefs` | 调参持久化（重启后仍生效）。 |
| 795 | fun | `applySavedTune` | 相机打开后应用已保存的调参。 |
| 815 | fun | `setPreviewZoom` | 预览 ROI 放大：1/2/3/4 倍（只显示中心区域，星点更大更醒目）。 |
| 824 | fun | `setPreviewMode` | 预览模式：0=自动，1=找星，2=跟随拍摄参数。 |
| 854 | fun | `setManualModeExposure` | 固定模式（月亮/太阳/白天月亮）**手动指定**曝光/ISO：立即生效，并关掉自适应。 |
| 889 | fun | `setAutoExposure` | 恢复自动曝光（自适应）。 |
| 897 | fun | `previewParamsFor` | 该预览模式保存的（预览曝光 ns, ISO）：切换模式/重建相机/重启 App 都恢复上次选择。 |
| 907 | fun | `savePreviewPrefs` | 预览参数持久化（2026-12-20）：模式/各模式曝光 ISO/自动曝光/放大，切页与重启后保持。 |
| 923 | fun | `loadPreviewPrefs` | — |
| 946 | fun | `moonGuidance` | 月亮模式提示：月亮高度/方位（需 GNSS 位置）+ 多历元采集提醒。 |
| 967 | fun | `startStarProbe` | 找星模式：周期检测，更新识别框与增强预览。 |
| 1224 | class | `Track` | — |
| 1250 | fun | `waitUntilStable` | 等到"稳住"再返回：陀螺等级 0 连续保持 [needMs]。 标定采集用它替代固定间隔——手持晃动时不再盲拍。 |
| 1269 | fun | `startShakeMonitor` | 实时稳定度：每 0.5 s 刷新一次，告诉用户"现在能不能拍"。 |
| 1285 | fun | `updatePreviewParams` | 用户改曝光/ISO 时同步给预览（仅手动模式下生效）。 |
| 1294 | fun | `onPreviewSurface` | TextureView 可用/销毁时由 UI 通知，用于补建预览会话。 |
| 1299 | fun | `refreshPreflight` | — |
| 1348 | fun | `imuShake` | — |
| 1354 | fun | `startCapture` | 开始采集。会阻塞在 IO 协程里，逐帧更新 state。 |
| 1950 | fun | `cancelCapture` | 采集过程中用户取消。 |
| 1960 | fun | `luminanceStats` | 粗估亮度：返回 (平均, 99 分位)，抽样避免大图开销；空图返回 null。 |
| 1980 | fun | `buildSyntheticBundle` | 生成一个合成采集包（无真机时验证"导出 → 分析"链路）。 |
| 2011 | fun | `deviceInfo` | — |
| 2021 | fun | `clearCalibrationResult` | 用户点掉"标定结果"弹窗后调用。 |
| 2030 | fun | `writeExtrinsicBothDirs` | 写外参：外部私有目录 + 内部私有目录都写（统一优先级是外部优先， 只写内部会被旧的外部副本盖住——2026-12-14 修复）。 |
| 2039 | fun | `confirmPendingExtrinsic` | 二次确认：强制写入待定的外参（跳过 3° 映射差门限）。 |
| 2063 | fun | `cancelPendingExtrinsic` | 取消待写入的外参（保留现有外参）。 |
| 2073 | fun | `debugCalibrationFailure` | 调试用：模拟一次"外参标定未通过"结果（只走 UI 流程，不拍照）。 |
| 2089 | fun | `closePreview` | **只关预览/相机**，不取消协程作用域。 离开「星图」页时用这个：`close()` 会把 scope 取消掉，再回来就再也开不出预览 （表现为预览只有底色、没有画面）。 |
| 2104 | fun | `close` | — |

### `android/GnssRecorder.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 31 | class | `GnssRecorder` | GNSS 记录（需求：GNSS 仅作真值校验，不参与融合）。 2026-11-15 重写要点： - 权限同时接受 FINE / COARSE（Android 12+ 只申请 FINE 会被系统忽略）； - **实时定位与"最后已知位置"严格分开**：只有本次会话的实时定位才能当真值， 最后已知位置单独保存、只作参考，绝不写进 gnss.csv / gnss_truth； - 用 `elapsedRealtime` 计算定位新鲜度（墙钟可 |
| 34 | class | `TimeSample` | GNSS 时间样本：UTC 与对应单调时钟，用于跨时延外推当前真实 UTC。 |
| 42 | class | `TimeTrust` | — |
| 48 | class | `Permission` | — |
| 51 | class | `Integrity` | GNSS 完整性判断；只做提示与可信安全闸，不直接改变定位解算算法。 |
| 66 | class | `Fix` | — |
| 90 | fun | `onLocationChanged` | — |
| 115 | fun | `onStatusChanged` | — |
| 116 | fun | `onProviderEnabled` | — |
| 117 | fun | `onProviderDisabled` | — |
| 121 | fun | `onSatelliteStatusChanged` | — |
| 177 | fun | `secondsSinceLastFix` | 距离最近一次实时定位的秒数；没有定位返回 -1。 |
| 182 | fun | `start` | — |
| 202 | fun | `stop` | — |
| 212 | fun | `clearLive` | 清空本次会话的实时定位（每次采集开始时调用，保证真值只来自本次）。 |
| 221 | fun | `probeLastKnown` | 只读最后已知位置（不写入实时列表）。 |
| 235 | fun | `integrity` | 基于卫星数、C/N0、定位新鲜度、位置跳变的 GNSS 完整性判断（上游 0.9.139 口径）。 |
| 253 | fun | `result` | — |
| 295 | fun | `bestLive` | 本次会话的实时定位（按新鲜度/来源/精度挑最好的一条），没有则 null。 |
| 306 | fun | `rows` | 实时定位（只含本次会话），用于写 gnss.csv。 |
| 312 | fun | `bestTrustedLive` | 本次会话的实时 **GNSS 真值** 候选：只认 GPS/GNSS 卫星定位（`GnssRow.trusted`）。 纯网络定位时返回 null —— 绝不拿 network / last-known 冒充真值。 |
| 319 | fun | `trustedTimeSample` | GNSS 时间可信安全闸 + 采样（移植上游 0.9.139）： 只使用实时 GPS provider 的定位（网络/最后已知/过期定位一律拒绝）； 同时检查系统 GPS 开关、权限、新鲜度 ≤15s、精度 ≤50m、卫星数 ≥4、完整性 level=="OK"、UTC 合理。 |
| 349 | fun | `haversineM` | — |
| 359 | fun | `toRow` | — |
| 368 | fun | `granted` | — |

### `android/ImuBiasCalibrator.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | class | `ImuBiasCalibrator` | 采集单个姿态的静止加速度均值（用于六位置零偏标定）。 |
| 24 | fun | `startPose` | — |
| 33 | fun | `cancel` | 取消/关闭时调用：停止采样并注销监听（保存前关闭不会遗留传感器监听）。 |
| 39 | fun | `endPose` | 结束当前姿态，返回平均加速度向量（设备系）与"抖动"标准差；无数据返回 null。 |
| 58 | fun | `onAccuracyChanged` | — |
| 60 | fun | `onSensorChanged` | — |
| 74 | object | `AccelBiasStore` | 加速度计零偏的持久化。 2026-12-14 统一优先级（与 DeviceCalib.load(context)、ExtrinsicConfig.load(context)、 DeviceParams.starVertical 一致）：**外部私有目录优先 → 内部私有目录回退**； 写入时两个目录都写（外部不可写时至少内部成功）。 |
| 78 | class | `Entry` | — |
| 83 | fun | `dirs` | — |
| 86 | fun | `parseEntry` | — |
| 89 | fun | `num` | — |
| 91 | fun | `str` | — |
| 99 | fun | `load` | — |
| 104 | fun | `save` | — |
| 116 | fun | `clear` | — |
| 122 | fun | `apply` | 把零偏应用到离线/在线重力估计（FieldAnalyzer.gravityAt）。 |
| 127 | fun | `loadMap` | 加速度计映射矩阵（星空自标定结果），存 accel-map.json（外部优先 → 内部）。 |
| 140 | fun | `applyMap` | — |
| 145 | fun | `loadAndApply` | App 启动时调用：读取并生效。 |

### `android/ImuRecorder.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `ImuRecorder` | IMU 记录：加速度计 + 陀螺，`SENSOR_DELAY_FASTEST`。 CSV 每行同时带 accel 与 gyro：陀螺采用"最近值保持"（两条流时间戳不同）， 只有陀螺样本比 accel 样本新 100 ms 以内才填入，否则记 0，避免把旧数据处理成新数据。 |
| 38 | fun | `onSensorChanged` | — |
| 64 | fun | `onAccuracyChanged` | — |
| 82 | fun | `start` | 启动 IMU。降级链：FASTEST(0) → GAME(20000) → UI(60000)。 Android 12+ 用 0 µs 采样需要 `HIGH_SAMPLING_RATE_SENSORS`（normal 权限，manifest 已声明）； 万一机型仍拒绝，自动降级而不是让整次采集失败。 |
| 120 | fun | `stop` | — |
| 125 | fun | `rows` | — |
| 127 | fun | `count` | — |
| 130 | fun | `sampleRateHz` | 实测采样率（Hz）；样本太少返回 0。 |

### `android/PlumbCalibrationStore.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | object | `PlumbCalibrationStore` | 室内铅垂线结果只保存为“候选外参 + 独立备注”，不覆盖当前 active extrinsic。 切换外参时必须连同星垂一起切换/重拟（星垂文件带旧外参指纹）。 |
| 16 | fun | `saveCandidate` | — |
| 25 | fun | `loadCandidate` | — |

### `android/ShakeMonitor.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | class | `ShakeMonitor` | 拍摄期稳定度监视：给用户"现在能不能拍"的实时反馈。 依据 2026-11-19 实测：三脚架 gyro≈0.002–0.003 rad/s，手持≈0.03 rad/s。 单历元定位要求静止（重力方向要准），所以这个指示直接决定数据能不能用。 |
| 31 | fun | `start` | — |
| 38 | fun | `stop` | — |
| 44 | fun | `level` | 稳定等级：0=稳，1=轻晃，2=在动。 |
| 50 | fun | `text` | — |
| 60 | fun | `onSensorChanged` | — |
| 77 | fun | `onAccuracyChanged` | — |

### `android/SiteStore.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | object | `SiteStore` | 常用站点的持久化（内部私有目录 `filesDir/sites.json`，纯文本 JSON，可随时导出/导入）。 与标定文件不同，站点列表属于「用户偏好」而不是每台手机不同的标定值，所以不随包快照走。 |
| 16 | fun | `load` | — |
| 21 | fun | `save` | — |

### `android/StarCamera.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 40 | class | `StarCamera` | Camera2 的单帧采集/预览封装（M1 自检与 M2 现场采集共用）。 关键点（都是踩坑换来的）： - 会话只在**预览表面可用**时建立，TextureView 晚到时靠 [attachPreview] 补建； - 找星模式下预览流同时输出到小尺寸 YUV（[probeReader]），检测无需另拍静帧； - 所有曝光/ISO 都**夹到设备范围**，否则 HAL 会丢弃请求，表现为"预览卡死"； - 增强预览：短曝光帧 → 多帧 |
| 43 | class | `CapturedFrame` | 一帧原始图像（RAW16 已按 2×2 合并到 2048×1536，或 YUV8）。 |
| 62 | class | `PreviewBlob` | 预览识别框（归一化坐标）。 |
| 71 | class | `PreviewProbe` | 找星预览的检测结果。 |
| 122 | fun | `gammaLut` | γ 查找表（按 gammaValue 惰性重建）。 |
| 227 | fun | `previewExpNsFor` | 该预览模式实际下发的曝光时长（ns）；0 = 自动曝光。 |
| 237 | fun | `previewIsoFor` | 该预览模式实际下发的 ISO；0 = 自动。 |
| 255 | fun | `applyIso` | 把请求 ISO 拆成 (SENSOR_SENSITIVITY, POST_RAW_SENSITIVITY_BOOST) 写进请求。 `SENSOR_INFO_SENSITIVITY_RANGE` 只到 3188，更高 ISO 必须靠 `CONTROL_POST_RAW_SENSITIVITY_BOOST`（倍率，100 = 1×）。倍率只用区间两端， 避免 HAL 因非步进值丢弃请求（表现为预览卡死）。 |
| 277 | fun | `open` | — |
| 388 | fun | `onOpened` | — |
| 394 | fun | `onDisconnected` | — |
| 404 | fun | `onError` | — |
| 426 | fun | `attachPreview` | 预览表面晚到时补建会话。 |
| 439 | fun | `setPreviewMode` | — |
| 445 | fun | `setPreviewParams` | — |
| 452 | fun | `refreshPreviewRequest` | 让外部（自适应曝光）重发预览请求。 |
| 455 | fun | `applyPreviewRequest` | 预览请求：所有曝光/ISO 都夹到设备范围（超范围会让 HAL 丢弃请求→画面卡死）。 |
| 541 | fun | `boxBlur` | 可分离盒式模糊（局部均值），用于星点高通增强。 |
| 571 | fun | `accumulateAndEmit` | σ 裁剪堆叠（去掉最亮/最暗各一帧）+ **局部背景归一化**（同时压掉渐晕/光污染梯度） + 星点高通增强 + γ 查找表。全部在线程池里跑，不阻塞相机回调。 |
| 674 | fun | `resetProbe` | 丢掉旧的探测帧状态（切换预览模式/采集前后调用，避免"帧过期"）。 |
| 685 | fun | `probeStars` | 预览探测：返回亮星位置（归一化）与可能的月/日圆面，供预览上画框。 |
| 728 | fun | `peakSpot` | 峰值法找亮斑：从最亮点出发，收集 > 峰值×[ratio] 的连通像素，给出质心与等效半径。 高 ISO/长曝光的噪声帧上，Otsu 连通域会把整幅噪声当一个大圆，这里改用峰值局部区域。 |
| 782 | fun | `analyzeProbe` | — |
| 797 | fun | `ringStats` | 锁星候选必须是"暗背景上的孤立小亮点"（star-positioning 0.9.113）。 旧逻辑只按 peak 取前 6 个：真实夜空里有建筑/灯牌/亮纹理时，这些大块或高纹理 目标的峰值经常压过星星，锁星圈就会画到建筑上。 收紧为小面积、近圆、未饱和，并要求周围暗环背景低且与亮点有足够对比；按"峰值−环形背景"排序。 |
| 917 | fun | `ensureSession` | ===================== 会话 ===================== |
| 951 | fun | `tryCreateSession` | — |
| 958 | fun | `onConfigured` | — |
| 968 | fun | `onConfigureFailed` | — |
| 983 | fun | `capture` | 拍一帧（RAW16 或 YUV，按设备能力）。 |
| 1008 | fun | `captureInternal` | — |
| 1070 | fun | `onCaptureCompleted` | — |
| 1142 | fun | `rawToLuminance16` | RAW16 → 2×2 合并的 16 位亮度（2048×1536），按白电平归一化。 |
| 1171 | fun | `yuvYPlane` | YUV_420_888 的 Y 平面。 |
| 1196 | fun | `close` | — |

### `android/StarVerticalTool.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 32 | object | `StarVerticalTool` | 本机离线星垂工具： - 评估：对比"当前星垂 / 不修正"在同一批星光包上的真值误差； - 拟合：用星图天顶 vs IMU 天顶，拟合设备系 dt； - 写入：写私有 `star-vertical.json`（带 .bak 备份）。 不联网；只使用本机已有采集包 + 已有外参/零偏。 |
| 34 | class | `Eval` | — |
| 48 | class | `Fit` | — |
| 59 | class | `AutoResult` | — |
| 67 | class | `FramePoint` | — |
| 78 | fun | `starPackages` | 设备会话目录中的星光候选包，最新优先。 新包有 star- 前缀；旧包没有前缀，按 note/曝光/ISO 轻量判断，排除日/月/标定包。 |
| 105 | fun | `evaluate` | — |
| 137 | fun | `med` | — |
| 138 | fun | `mean` | — |
| 153 | fun | `fit` | 用星光包的"星图天顶 vs IMU 天顶"拟合 dt。 不依赖位置误差；GNSS 只用于把星图天顶转到当地天顶。 |
| 159 | fun | `fitWith` | 在指定外参下拟合星垂（可针对未激活的候选 profile，不改 active 文件）。 |
| 228 | fun | `cost` | — |
| 290 | fun | `dtMagnitudeDeg` | best 已是度数组：直接取欧氏范数，返回度。 |
| 294 | fun | `safetyReasons` | 自动写入安全闸的纯函数版本：返回空列表才允许自动写入。 |
| 313 | fun | `positionReasons` | 位置误差安全闸：星图天顶 RMS 变好并不保证定位变好（自由 dt 实验出现过 RMS 0.834°→0.649° 但 Nov 定位反而 80–149 km）。自动写入还必须满足： - 候选的整体中位/均值不差于当前星垂； - 任何一个数据包的候选中位都不比当前明显变差（防止牺牲单个纪元/天区）。 |
| 323 | fun | `finite` | — |
| 360 | fun | `autoEvaluateAndWrite` | 自动评估 + 自动写入： - 先评估当前星垂与不修正的误差； - 拟合候选 dt； - 仅当 Fit.safe 时自动写入； - force=true 时绕过统计安全闸（仍拒绝 >15° 的病态解）。 |
| 425 | fun | `write` | 写私有 star-vertical.json；同时保留旧文件 .bak。 |

### `astro/AccelMapCalibration.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | object | `AccelMapCalibration` | 加速度计"刻度/轴间串扰"矩阵的自标定（六位置法只能标零偏）： 用星空姿态给出的真实天顶方向 b_i 与实测加速度方向 a_i 拟合 S · a_i ≈ b_i （S 接近单位阵） 每颗 IMU 的灵敏度容差（±0.3%）与轴安装误差会表现为"指向相关"的倾斜误差。 |
| 15 | class | `Result` | — |
| 18 | fun | `solve` | — |
| 45 | fun | `applyMap` | — |
| 51 | fun | `invert3` | — |

### `astro/BlindTime.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | object | `BlindTime` | 盲对时（blind time）：不依赖网络、不依赖原子钟，用一次天体观测反解 UTC。 三条路径，精度与前提各不相同： \| 路径 \| 需要什么 \| 不需要什么 \| 典型不确定度 \| \| --- \| --- \| --- \| --- \| \| 星图法 \| 天顶方向（ICRS）+ 经度 + 粗钟 \| **不需要真北**、不需要经纬 \| 姿态 0.03° → ~7 s \| \| 日月方位高度法 \| 方位+高度 + 站点 + 粗钟 \| — \| 0.1 |
| 26 | class | `Body` | — |
| 28 | class | `Source` | — |
| 31 | class | `Solved` | 一次解算的结果。 |
| 50 | fun | `unitFromAzEl` | 方位高度 → ENU 单位向量。az 自北向东，el 为高度角。 |
| 57 | fun | `lstFromZenith` | 由天顶方向求地方恒星时（弧度）：LST = 天顶方向在"当日真赤道"里的赤经。 |
| 72 | fun | `jdFromEra` | ERA 反解儒略日（在粗时刻附近选最接近的一天）。 |
| 91 | fun | `utcFromLst` | 由地方恒星时与经度反解 UTC（UT1≈UTC，dUT1 未建模，注明在 notes）。 |
| 113 | fun | `fromZenith` | 由"天顶方向在 ICRS 中的单位向量"求 UTC。 |
| 145 | fun | `fromStarRotation` | 桥接星图解算：直接吃 `PlateSolution.rotation`（相机 → 真赤道旋转）+ 相机系天顶方向。 |
| 172 | fun | `ephemerisAt` | ------------------------------------------------------------------ ② 日月方位高度法 |
| 177 | fun | `bodyAzEl` | — |
| 186 | fun | `residual` | 观测方向与模型方向的夹角（弧度）。 |
| 192 | fun | `findMinima` | 在 [utcMs±halfWindowMs] 上以 stepMs 粗扫，再用黄金分割细化。返回所有极小点（按残差升序）。 |
| 241 | fun | `fromAzEl` | 由观测的方位/高度反解 UTC。 |
| 281 | fun | `fromAltitude` | 只用高度角反解 UTC：**不需要真北**（高度角与方位无关）。 代价是晨昏二义：同一高度角在上午和下午各出现一次，所以返回两个解； [preferUtcMs] 用来挑出与粗钟一致的那个（放主结果）。 |
| 293 | fun | `resAlt` | 高度法：残差只比高度角 |

### `astro/Camera.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 7 | class | `Projection` | — |
| 13 | class | `CameraIntrinsics` | 相机内参模型（需求 FR-03）。逐台标定；畸变参数为 Brown-Conrady。 图像坐标系：x 向右、y 向下、光轴 +z 指向天空（与 Camera2 的 SENSOR 坐标系一致）。 |
| 32 | fun | `project` | 相机坐标系单位向量 → 像素坐标；不可投影（在背后）返回 null。 |
| 51 | fun | `unproject` | 像素坐标 → 相机坐标系单位向量（畸变用牛顿迭代反解）。 |
| 90 | fun | `distort` | 归一化坐标 + 畸变模型。 |
| 100 | fun | `opticalAxis` | 图像主点方向（光轴）。 |
| 109 | fun | `fromFov` | 按水平视场角构造一个理想针孔相机（合成数据/演示用）。 |

### `astro/Detect.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 8 | class | `Detection` | 检测到的一颗星点。 |
| 20 | class | `ImageQuality` | 整帧质量指标（需求 FR-02）。 |
| 30 | class | `DetectionResult` | — |
| 38 | object | `FrameAnalyzer` | 星点检测与质量门控。 算法：背景/噪声鲁棒估计 → 阈值分割 → 连通域 → 亚像素质心 + 二阶矩 → 质量统计。 云量是启发式估计（星点缺失 + 天空结构 + 熵），需外场数据校准（FR-09/FR-11）。 |
| 44 | fun | `analyze` | 否则噪声长尾会让 5σ 检测出大量假星（2026-11-19 实测：294 个检测大多不在星上）。 |
| 159 | fun | `cloudCover` | 云量启发式：亮天空占比 + 局部分块结构 + 星点缺失。 注意：这是工程近似，输出必须带不确定性说明；厚云/全阴时返回接近 1 并触发 NO_FIX。 |
| 197 | fun | `entropy` | — |
| 233 | class | `MeshBackground` | 分块背景模型：把图像切成 tiles×tiles 网格，每块取中位数为背景、 取 (p75−p25)/1.349 为鲁棒噪声，再对网格做 3×3 中值平滑，最后双线性插值到全图。 为什么必须分块：真实照片（星云、渐变天空、光污染）用全局中位数+全局 MAD 会把 大尺度结构误当成噪声，阈值被抬到超过图像动态范围，结果一颗星都检测不到 （2026-11-15 用真实广域照片复现过）。 |
| 243 | fun | `interp` | — |
| 257 | fun | `bgAt` | — |
| 258 | fun | `sigmaAt` | — |
| 261 | fun | `computeMesh` | — |
| 304 | fun | `medianFilter` | 3×3 中值平滑，压掉被亮星/星云污染的网格点 |
| 337 | fun | `median3` | 3×3 中值（边界复制），压掉单像素热点；星点通常 ≥2 px，能保留。 |

### `astro/DeviceFrame.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | object | `DeviceFrame` | 设备坐标系与相机坐标系的关系。 Android 设备轴：X 右、Y 上、Z 指向屏幕外（朝用户）。 Camera2 相机轴：X 右、Y 下、Z 指向被摄景物（从镜头射出）。 后置相机二者相差绕 X 轴 180°：R = diag(1, −1, −1)。 前置相机还需要叠加镜像，本期不支持前置。 |
| 25 | fun | `cameraFromDevice` | 设备 → **传感器原始图像** 坐标系（我们的采集包存的就是传感器原始帧，不做旋转）。 `sensorOrientation` 是 CameraCharacteristics.SENSOR_ORIENTATION： 把传感器图像顺时针转多少度才是"正立"画面。 旧实现一律用 diag(1,−1,−1)（等价于"已经把图转正"的情况）， 用在未旋转的原始帧上会差一个滚转 → 天顶方向算错 → 位置偏出几千公里 （2026-11-19 真 |
| 51 | fun | `deviceToCameraRear` | 兼容旧调用：默认按常见手机（90°）处理。 |

### `astro/ephemeris/JplEphemeris.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | object | `JplEphemeris` | DE440s 生产接入（NASA/JPL SPK Type2；TDB 时间）。 APK 启动时由 `EphemerisAvailability` 自动校验并安装内置 kernel，不再需要用户选择。 - [geocentric]：ICRF/J2000 地心几何位置（与旧 Planets.geocentric 返回值约定一致）； - `*GeocentricTod`：ICRF 几何 → 岁差章动后的 TOD 地心方向，供星图/预览/解算统 |
| 32 | fun | `install` | — |
| 35 | fun | `uninstall` | — |
| 36 | fun | `isInstalled` | — |
| 37 | fun | `hasSun` | — |
| 39 | fun | `r` | — |
| 40 | fun | `add` | — |
| 42 | fun | `vec` | — |
| 44 | fun | `earth` | 地球（不是地月质心）：SSB→EMB + EMB→Earth。 |
| 45 | fun | `moonGeo` | — |
| 46 | fun | `tdbSec` | — |
| 52 | fun | `eph` | — |
| 58 | fun | `toTod` | — |
| 67 | fun | `observerIcr` | 精确 WGS84 椭球观测者地心向量（TOD 轴；ENU 投影到 up/north），单位 km（与 SPK 一致）。 返回在 ICRS 轴下的向量（与 SPK 地心位置同一参考系）。 |
| 92 | fun | `planetSsb` | 行星质心在 SSB 中的 ICRF 位置（km）。 |
| 100 | fun | `geocentricVec` | — |
| 105 | fun | `geocentric` | — |
| 108 | fun | `geocentricTod` | 行星星历：地球中心几何位置 → TOD 地心方向（仅岁差章动，不含光行时/视差）。 |
| 110 | fun | `sunGeocentricTod` | — |
| 121 | fun | `moonPhaseAngleRad` | 月相角（rad，0=满月，π=新月）：从月球看“地球方向”与“太阳方向”的夹角。 旧实现所有天体一律返回 0，导致 DE440s 下月亮 illuminatedFraction 恒为 1； MoonFix/MoonQuality 会把不满月误判成亮部偏差过大而拒绝。 |
| 133 | fun | `moonGeocentricTod` | — |
| 144 | fun | `topoApparent` | 站心视方向：输入为“目标在减速时刻相对观测时刻地球中心的 ICRF 向量（km）”。 减去观测时刻 WGS84 椭球站心向量 → 一阶周年光行差 → ICRS→TOD（岁差+章动）。 不含大气折射；太阳角半径请用 696340 km / distanceKm，不能用 Moon.Ephemeris.angularRadiusRad。 |
| 162 | fun | `lightTimeGeocentric` | 对给定“相对地球中心”的目标函数做光行时迭代，期间地球固定在观测时刻。 |
| 175 | fun | `apparentTopocentric` | — |
| 186 | fun | `sunApparentTopocentric` | 太阳站心视位置（TOD）：SSB 太阳在减速时刻 − 观测时刻地球 − WGS84 站心 → 光行差 → TOD。 距离为站心距离（km），可为上层计算太阳视半径 696340 / distanceKm。 |
| 197 | fun | `moonApparentTopocentric` | 月球站心视位置（TOD）：SSB 月球（0→3 + 3→301）在减速时刻 − 观测时刻地球 − WGS84 站心 → 光行差 → TOD。 距离为站心距离（km）。 |

### `astro/ephemeris/KernelInstaller.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | object | `KernelInstaller` | DE440s 内置 kernel 的校验与原子落盘（不依赖 Android，可在 JVM 单测中直接验证）。 原始文件来自 NASA/JPL：32,726,016 bytes，SHA-256 固定在 [KERNEL_SHA256]。 只有长度和 SHA-256 同时匹配的字节才允许替换本地可读副本。 |
| 23 | fun | `sha256` | — |
| 37 | fun | `isValid` | 本地文件是否是完整且未被篡改的 DE440s kernel。 |
| 45 | fun | `installFrom` | — |
| 95 | fun | `hex` | — |

### `astro/ephemeris/SpkReader.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | class | `SpkReader` | 最小 NAIF DAF/SPK Type2 Chebyshev 读取器（独立实现；仅支持 DE440s 用到的 Type2）。 |
| 12 | class | `Seg` | — |
| 48 | fun | `has` | — |
| 50 | fun | `compute` | — |

### `astro/EphemerisProvider.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | object | `EphemerisProvider` | 太阳系天体统一星历门面（生产分析/解算/预览均从这里取太阳、月亮、行星）。 APK 启动时会自动安装内置 DE440s；只要 [JplEphemeris.isInstalled] 为真，下面各函数 都返回 DE440s 结果并统一为 TOD 地心方向。仅当 kernel 缺失/损坏导致未安装时， 才回退旧模型（太阳/月亮 Meeus 本身是 TOD；行星旧根数模型从 ICRF 正向岁差到 TOD）。 站心视位置（光行时/椭球视差/周年光 |
| 17 | fun | `planetGeocentricTod` | — |
| 27 | fun | `planetApparentTopocentric` | — |
| 32 | fun | `sunGeocentricTod` | — |
| 35 | fun | `moonGeocentricTod` | — |
| 39 | fun | `sunApparentTopocentric` | — |
| 43 | fun | `moonApparentTopocentric` | — |
| 48 | fun | `isDe440sActive` | 当前进程是否在使用 DE440s（否 = 旧模型回退）。 |

### `astro/HandEye.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | object | `HandEye` | 相机 ↔ IMU 外参自标定（手眼标定，AX = XB）。 只用两样东西：星图给出的姿态、陀螺给出的相对旋转。**不需要 GNSS，也不需要"静止"**—— 手持晃动只影响质心质量，不影响相对旋转（2026-11-19 实测：手持 1 s 曝光的绝对重力 σ 达 1.19°， 比外参本身还大，所以绝对重力不能用来标定）。 |
| 26 | fun | `integrateGyroDebiased` | 带零偏扣除的积分：曝光期间手机是静止的，所以每个曝光窗口内的陀螺均值就是零偏估计。 2026-11-20 实测：跨 47° 大转角的帧对，星图与陀螺差 3.73°，而短间隔只差 0.3°—— 说明零偏在长间隔里累积成系统误差，必须先扣掉。 |
| 28 | fun | `biasAt` | — |
| 56 | fun | `integrateGyro` | 由陀螺样本积分出 t0→t1 的**机体**旋转 D（满足 R(t1)=R(t0)·D）。 |
| 74 | fun | `rotationVector` | 旋转矩阵 → 旋转向量（轴×角）。 |
| 98 | fun | `solve` | 解 AX = XB：给定若干对 (A_i = R_iᵀ R_{i+1}，B_i = D_iᵀ)， 求 X（设备→相机）。用 Park–Martin：把 A、B 的旋转轴配对，再用 Wahba 求 X。 |
| 118 | object | `Rodrigues` | 罗德里格斯公式。 |
| 119 | fun | `exp` | — |

### `astro/Linear.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | object | `V` | 三维向量与小矩阵工具。所有角度单位为弧度，内部矩阵一律 3x3 行主序 DoubleArray。 |
| 12 | fun | `of` | — |
| 14 | fun | `dot` | — |
| 16 | fun | `cross` | — |
| 22 | fun | `norm` | — |
| 24 | fun | `unit` | — |
| 30 | fun | `scale` | — |
| 32 | fun | `add` | — |
| 34 | fun | `sub` | — |
| 37 | fun | `fromRaDec` | 由赤经赤纬（弧度）得到 ICRS 单位向量。 |
| 42 | fun | `raOf` | — |
| 44 | fun | `decOf` | — |
| 47 | fun | `angle` | 两单位向量夹角（弧度）。 |
| 51 | fun | `identity3` | — |
| 57 | fun | `rotX` | — |
| 66 | fun | `rotY` | — |
| 75 | fun | `rotZ` | — |
| 84 | fun | `mul` | — |
| 92 | fun | `mul3` | — |
| 94 | fun | `apply` | — |
| 100 | fun | `transpose` | — |
| 102 | fun | `toRealMatrix` | — |
| 105 | fun | `fromRealMatrix` | — |
| 108 | fun | `rotAngleDeg` | — |
| 117 | fun | `Double` | — |
| 118 | fun | `radToArcsec` | — |
| 119 | fun | `norm2pi` | — |
| 124 | fun | `normPi` | — |

### `astro/MirrorGeometry.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 6 | object | `MirrorGeometry` | 水镜（水平液面）几何：托盘距离与"直射像/反射像"在画面里的预测位置。 |
| 9 | fun | `trayDistanceM` | 镜头高度 H（距水面）与天体高度 h → 托盘水平距离 d = H / tan(h)（米）。 |
| 19 | fun | `mark` | 把天球方向（altDeg/azDeg，真方位）投影到相机画面（归一化 0..1）。 相机姿态用"真方位 headingDeg + 俯仰 pitchDeg、假设无滚转"近似（只用于粗对准）。 |
| 41 | fun | `dot` | — |

### `astro/Moon.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | object | `Moon` | 月亮模式（FR-10 moon）：星历 + 月面圆拟合 + **轨道解算**。 为什么需要"轨道解算"：单帧月亮只能给出一个高度角（一条位置线 LOP）。 月亮在几小时内沿轨道移动约 15°/h 的时角，多次长时延观测的 LOP 才能交会出位置。 数据要求：同一地点、间隔 1–6 h 的 3–6 次观测；每次都能测到月亮高度角 （重力给天顶，月面圆拟合给光轴方向，二者夹角即高度角）与精确时间。 |
| 28 | class | `Ephemeris` | ---------------- 星历（Meeus 47 章截断，精度约 0.02–0.05°） ---------------- |
| 45 | fun | `ephemerisAtLegacy` | 旧版（截断 Meeus）——仅用于精度对比。 |
| 55 | fun | `rad` | — |
| 110 | fun | `sunEphemerisAt` | 太阳星历（Meeus 25 章；含 TT 改正、章动与年周光行差的**视位置**）。 2026-11-24 升级：旧版直接用 UTC 的平黄经（几何位置），少掉 - TT−UTC（ΔT，~69 s → 黄经 ~0.0008°） - 光行差（−20.5″ ≈ 0.0057°） - 章动（黄经 ±17″、黄赤交角 ±9″，合计 ~0.006°）； 新版给出视黄经/视黄赤交角（Meeus 例 25.b：1992-10-13.0 TD 视黄经  |
| 276 | fun | `deltaTSeconds` | TT − UTC（秒）。2015–2035 用观测/预测值 69.2 s（±1 s ≈ 0.0006°）； 其他年份用 Espenak–Meeus 简化式（2005–2050 段）。 |
| 283 | fun | `norm360` | — |
| 290 | fun | `ephemerisAt` | 月亮地心位置：完整 Meeus 第 47 章（60 项经度/距离 + 60 项黄纬）， 含 E 偏心率因子、A1/A2/A3 附加项、章动与真黄赤交角；TT = UTC + ΔT。 精度约 10″（0.003°）量级，旧截断版约 0.02-0.05°。 |
| 356 | class | `Site` | 测站坐标。 |
| 362 | fun | `altitudeRad` | 月亮的地平高度角（rad，含视差与大气折射）。 观测者位置未知时就是待求量；解算时反复调用。 |
| 380 | fun | `geometricAltitudeRad` | 站心视位置（已含光行时/站心视差/周年光行差并转到 TOD 的方向）的**几何高度角**（rad）， **不含大气折射**。适合与“观测高度先扣折射得到的真高度”直接比较；不要再调用会叠视差/折射的 [altitudeRad]（[altitudeRad] 是给地心星历 + 简化视差 + 视高度的旧调用约定保留的）。 |
| 389 | fun | `azimuthRad` | 月亮方位角（rad，自北向东），供诊断与两体定位用。 |
| 399 | fun | `refractionRad` | Bennett 大气折射（rad）。 |
| 413 | class | `Sight` | 一次高度角观测。天体用自身赤经/赤纬/距离描述——同一个解算器既能做 "月亮多历元"（轨道解算），也能做"月亮+太阳/行星同帧双体定位"。 |
| 423 | class | `Fix` | — |
| 429 | fun | `solveOrbit` | 用多次长时延观测求位置（轨道解算）：粗网格 + 局部细化，最小化高度角残差。 需要 3 次以上、间隔 1–6 h；间隔太短时 LOP 近乎平行，解会病态。 |
| 453 | fun | `cost` | — |
| 507 | class | `DiskFit` | ---------------- 月面圆拟合（非满月也能定中心） ---------------- |
| 526 | fun | `fitDisk` | 从亮度图拟合月面圆：阈值 → 最大连通域 → 凸包（=月缘弧，排除明暗界线）→ RANSAC 圆。 2026-11-19 验证：半月/娥眉月下圆心误差 ≤0.003R；凸月必须 RANSAC，否则弦会把拟合拉偏。 |
| 581 | fun | `cross` | — |
| 687 | fun | `otsu` | — |
| 713 | fun | `normPi` | — |
| 719 | fun | `det3x3` | — |
| 724 | fun | `replaceCol` | — |
| 729 | class | `MoonObservation` | 一次月亮观测（帧级）：时间、测站无关的高度角、月面拟合结果。 |
| 751 | object | `MoonQuality` | 帧间质量门控：检测云、雾、遮挡。 判据（2026-11-19 设计）： 1. 拟合半径与星历视半径偏差 >12% → 月面被切开（云/建筑遮挡）或拟合失败； 2. 亮部占比与星历相位差 >0.20 → 有云遮住了部分亮面； 3. 月缘对比度低于同组中位数的 35% → 薄云/雾/剧烈抖动（边缘变软）； 4. 凸包内点占比 <0.55 → 部分遮挡； 5. 视场裁切（月亮贴边）→ 半径不可靠。 |
| 753 | class | `Verdict` | — |
| 755 | fun | `check` | — |
| 790 | fun | `solve` | 过滤 + 解算：返回 (解, 被剔除的帧与原因)。 |

### `astro/Planets.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | object | `Planets` | 行星地心位置（Meeus 33 章 J2000 平均轨道根数 + 开普勒方程）。 用途： 1. 黄昏/黎明"月亮 + 亮行星同框"两体定位（见 Moon.Sight 的多天体支持）； 2. 预览里给识别到的亮天体注明名字（金星/木星/火星/土星）。 精度：无摄动项，内行星约 1–3′、外行星约 5–20′。**标注够用**， 做定位时会把这份误差计入观测 σ；要更准需上 VSOP87 截断。 |
| 23 | class | `Body` | — |
| 32 | class | `Elements` | J2000 平均根数（a[AU], e, i[deg], L[deg], peri[deg], node[deg]）与每儒略世纪变率。 |
| 55 | fun | `earthHelio` | 地球日心位置（AU，J2000 黄道坐标），由太阳地心星历反推。 |
| 69 | fun | `geocentric` | 行星地心位置（赤道坐标，J2000）。 |
| 116 | fun | `all` | 所有亮行星在当前时刻的地心位置。 |

### `astro/Position.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | class | `GravityEstimate` | 重力估计（需求 FR-07）。 约定：Android 加速度计报告的是**比力** f = a − g_vec，静止时 f ≈ +9.81·up； 因此 up = +mean(f)/\|mean(f)\|（注意与"重力向量"反向，别把纬度算反）。 陀螺用于静止判决，运动时不允许出解。 |
| 26 | object | `GravityEstimator` | — |
| 32 | fun | `estimate` | — |
| 73 | fun | `rotateBy` | — |
| 97 | fun | `estimateAt` | 曝光中点重力估计（2026-12-22）：把每个加速度样本按陀螺积分旋转到 anchor 时刻的机体系， 再平均。陀螺给出的是机体系角速度 ω，惯性固定矢量在机体系的分量满足 a_anchor = Exp(∫_anchor^t_i ω dt) · a_i（右手 Rodrigues，已用合成旋转数据验证符号）。 当前 `estimate(accel, gyroMag, ...)` 作为旧行为保留（直接平均 & 只用 \|ω\| 做静止判据）。 |
| 119 | fun | `cumAt` | — |
| 180 | object | `Geo` | 地心纬度 → WGS84 大地纬度。 |
| 183 | fun | `geodeticFromGeocentric` | — |
| 186 | fun | `geocentricFromGeodetic` | — |
| 191 | class | `ErrorEllipse` | 95% 误差椭圆（米/度）。 |
| 197 | class | `GeoFix` | — |
| 199 | class | `PositionResult` | — |
| 214 | object | `PositionSolver` | 位置解算（需求 FR-08）： z_ICRS = R · up_cam δ = asin(z_z)，α = atan2(z_y, z_x) = LST lon = α − GAST，lat = geodetic(δ) 误差：重力倾角 + 姿态 + 时间，按 1/cos φ 放大经度方向。 |
| 219 | fun | `solve` | — |

### `astro/QuaternionAverage.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | object | `QuaternionAverage` | 旋转的四元数加权平均（Markley 方法）：用于把同一会话里多帧独立解算的姿态融合成一个， 随机误差按 1/√N 下降。要求各帧是同一姿态（采集时手机静止/同一朝向）。 |
| 15 | fun | `toQuat` | 旋转矩阵 → 四元数 (w, x, y, z)。 |
| 33 | fun | `toMatrix` | 四元数 → 旋转矩阵。 |
| 46 | fun | `average` | 加权平均。返回 null 表示失败（空输入/退化）。 注意四元数双覆盖：先把所有四元数与第一个对齐符号（点积为负则取反）。 |

### `astro/Sky.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | object | `AstroTime` | 天球与时间模型。 精度声明（M1）： - 岁差：IAU 2006 (P03) 完全多项式，误差 < 0.001″/世纪量级； - 章动：Meeus 表 22.A（IAU 1980 20 个主项；相对 IAU 2000A 量级约 1″，完整系列属于依赖项）； - 光行差：一阶年周光行差，使用低精度太阳位置与年平均 β（相对 ERFA 误差约 0.3″）； - 折射：Bennett 1982 / Saemundsson 公式 + 气压温度修 |
| 25 | fun | `jdFromUnixMillis` | — |
| 27 | fun | `unixMillisFromJd` | — |
| 30 | fun | `julianDay` | 儒略日（Meeus 7.1），月/日为整数日历日期。 |
| 40 | fun | `ttFromUtc` | — |
| 41 | fun | `centuriesSinceJ2000` | — |
| 44 | fun | `earthRotationAngle` | 地球自转角 ERA（IAU 2000），弧度。 |
| 51 | fun | `gmst06` | 格林尼治平恒星时 GMST（IAU 2006），弧度。 |
| 59 | fun | `gast` | 格林尼治视恒星时 GAST，弧度。 |
| 63 | object | `Nutation` | — |
| 65 | class | `Term` | 单位：0.0001 角秒；系数 (l, l', F, D, Ω) 为主项。 |
| 94 | fun | `arguments` | 五个基本幅角（弧度）：D, M, M', F, Ω。 |
| 104 | fun | `deltaPsi` | — |
| 116 | fun | `deltaEps` | — |
| 129 | fun | `meanObliquity` | 平黄赤交角（IAU 2006），弧度。 |
| 136 | fun | `trueObliquity` | — |
| 139 | fun | `equationOfEquinoxes` | 分点方程 EE = Δψ·cos ε_A + 0.00264″·sin Ω + 0.000063″·sin 2Ω。 |
| 146 | object | `Precession` | — |
| 148 | fun | `r1` | 标准右手旋转（Meeus 记号），与 Linear.kt 的 rotX 互为反向。 |
| 149 | fun | `r2` | — |
| 150 | fun | `r3` | — |
| 153 | fun | `matrix` | IAU 2006 岁差（含框架偏差）矩阵：ICRS/J2000 → 当日平赤道平春分点。 |
| 169 | fun | `nutationMatrix` | 章动矩阵：当日平赤道 → 真赤道。 |
| 180 | fun | `icrsToTod` | ICRS → 真赤道真春分点（TOD），不含光行差。 |
| 184 | object | `Aberration` | — |
| 186 | fun | `earthVelocity` | 地球速度矢量方向（ICRS 单位向量）与 \|v\|/c。低精度太阳位置 + 年平均 β；一阶光行差误差约 0.3″ 量级。 |
| 205 | fun | `apply` | 一阶年周光行差：u' = normalize(u + β − (u·β)u)。 |
| 213 | object | `Refraction` | — |
| 215 | fun | `correctionArcsec` | Saemundsson/Bennett 真高度修正量（角秒，正数表示星应上抬）。hTrue 单位为度。 |
| 226 | fun | `apparent` | 把真方向抬升到视方向（本地地平坐标系内按高度角修正）。 |
| 241 | fun | `trueDirection` | 视方向 → 真方向：观测到的星被大气抬高，反解时要朝远离天顶的方向转回。 星图识别阶段用它把观测向量变回真方向，才能和星表直接比较。 |
| 252 | fun | `rotateTowardZenith` | — |
| 264 | class | `SkyContext` | 某时刻的完整天球上下文；解算器只需它即可把星表位置变到观测框架。 |
| 278 | fun | `at` | — |

### `astro/Solve.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 9 | object | `Attitude` | Wahba 问题的 SVD 解（Davenport / Kabsch）。 |
| 11 | fun | `det3` | — |
| 20 | fun | `wahba` | 求旋转 R 使 sky ≈ R·cam（最小二乘）。 A = Σ w·v·uᵀ，SVD A = U S Vᵀ，R = U·diag(1,1,det(U·Vᵀ))·Vᵀ。 |
| 46 | fun | `residualsRad` | — |
| 49 | fun | `rmsDeg` | — |
| 56 | fun | `sigmaDeg` | 姿态 1σ 不确定度（度）：sqrt(Σr²/(n−3))。 |
| 65 | class | `StarMatch` | — |
| 67 | class | `PlateSolution` | — |
| 86 | class | `PlateSolver` | 星图识别：三角哈希 + RANSAC 式假设检验（需求 FR-04）。 要点： - 三角形用弦长比例（r1,r2）索引，对尺度/投影/旋转/平移不变； - 图像侧与星表侧使用同一规范化规则，可直接对应，另测 a/b 交换以容忍镜像； - 每个假设用全部检测星验证内点数（星表星不重复计数），取最优并做 3 轮最小二乘精化。 |
| 115 | fun | `buildSkyIndex` | 星表侧三角形只在“亮星子集”上构造（mag ≤ 5.0）： 图像里能稳定取到的最亮若干颗，对应的正是这些亮星；若在全部星上做近邻， 构造出的三角形会大量由暗星构成，和图像侧根本对不上（这是宽视场匹配失败的主因）。 |
| 144 | fun | `solve` | — |
| 257 | fun | `correspondences` | 精化：先按当前 R 把检测星配到星表星，再用这些配对做最小二乘（配对必须成对存在） |
| 317 | fun | `matchInliersWithRms` | 找内点并返回残差 RMS（弧度）：用于剔除"内点够多但残差很大"的假星群。 |

### `astro/SolveChain.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | object | `SolveChain` | 一次星图观测 → **真北 + 盲对时**（两者同时出来）。 这是把 §170 的 BlindTime 与寻北接在一起的那一层： ``` PlateSolution.rotation (相机→真赤道) ┐ 标定后的天顶 upCam（零偏+外参+星垂） ├→ 天顶在 TOD → 恒星时 LST → UTC 相机朝向 / 外参 ┘→ 真北在设备系方向 → 机头真北方位 ``` 关键点：**同一帧星图同时定住了"时间"和"方向"**，不需要  |
| 26 | class | `Result` | — |
| 53 | fun | `fromPlate` | — |
| 119 | fun | `matVec` | — |

### `astro/Stacker.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | object | `Stacker` | 多帧叠加：用亮星质心做"平移投票"估计帧间位移，对齐后平均。 目的：手机 1 s 曝光上限下，城市/平原场景的光子信噪比不足； N 帧对齐平均可把 SNR 提高约 √N，让暗星从噪声里浮出来（2026-11-19 实测：单帧 5–10 颗匹配， 叠加 5 帧后 9–12 颗）。 只做平移（不做旋转/缩放）：采集时已要求静止，帧间旋转通常在 0.05° 以内， 在 140″/px 的手机像元下约 0.2 px，可忽略。 |
| 20 | class | `Result` | — |
| 34 | fun | `stack` | — |
| 98 | fun | `voteShift` | 直方图投票：以 2 px 为桶统计 (dx,dy)，取峰值桶后再求平均。 |

### `astro/StarPairGeometry.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | object | `StarPairGeometry` | 最原始的“向量夹角”几何检查/求解： - 不直接在像素上量距离，而是把星点经内参反投影（以及折射改正）变成长度为 1 的相机向量 c_i； - 星表单位向量为 s_i； - 对每一对匹配星计算实测夹角 θ_ij=acos(c_i·c_j) 与理论夹角 φ_ij=acos(s_i·s_j)； - 任意两星还可以单独构造一个候选姿态 R_ij（相机正交基 → 星表正交基）； 在所有 R_ij 中找支持星数最多的候选，再用其内点做 Wahba |
| 21 | class | `StarPairResidual` | — |
| 29 | class | `StarPairSolution` | — |
| 38 | class | `StarPairAudit` | — |
| 57 | fun | `dot` | — |
| 59 | fun | `cross` | — |
| 65 | fun | `unit` | — |
| 71 | fun | `subScaled` | — |
| 75 | fun | `basis` | 由两个非共线向量构造右手正交基，列为基向量。 |
| 86 | fun | `transpose` | — |
| 89 | fun | `matMul` | — |
| 95 | fun | `angleRad` | — |
| 103 | fun | `rotationFromStarPair` | 任意两星对应 (c1→s1, c2→s2) 解一个候选旋转。 两向量夹角不一致时，这是把相机正交基转到星表正交基的最小二乘候选之一； 返回 det=+1 的正常旋转。 |
| 114 | fun | `starPairResiduals` | — |
| 134 | fun | `consensus` | 在所有两星候选中找支持星数最多者，并在内点上做 Wahba 精化。 性能优化：候选循环里只做点乘阈值判支持和残差评分，不在每个候选上调用 SVD/Wahba； 整轮结束只对最佳候选做一次（必要时再一次）Wahba 精化。两星夹角残差超过 [toleranceArcsec]*2 的坏对直接跳过，避免坏匹配浪费时间。 |
| 178 | fun | `refine` | — |
| 202 | fun | `rmsOf` | — |
| 208 | fun | `audit` | 给 PlateSolver 的最终姿态增加一个星对夹角的独立审计。 |

### `astro/Stars.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | class | `Star` | 单颗恒星（ICRS/J2000，自行单位 mas/yr）。 |
| 24 | class | `StarCatalog` | 内置亮星星表（资产 stars.bin，由 catalog/build_catalog.py 从 HYG v41 生成）。 星等范围 -1.5 ~ 7.0；暗星（Gaia 子集）属于依赖项，未包含。 |
| 36 | fun | `star` | — |
| 39 | fun | `icrs` | J2000 单位向量（含自行改正到 jdTt 时刻）。 |
| 47 | fun | `vmag` | — |
| 50 | fun | `brighterThan` | 以给定星等上限筛出的下标（按亮度升序）。 |
| 58 | fun | `parse` | — |
| 85 | fun | `fromFile` | — |
| 87 | fun | `readIntLE` | — |
| 95 | fun | `leFloat` | — |
| 109 | class | `SkyIndex` | 天区分桶索引：最近的星、k 近邻、以及三角匹配用的三角形哈希表。 说明：桶大小 2°，对 30° 视场足够；更极端的宽视场需要 HEALPix（列为后续优化）。 |
| 134 | fun | `keyOf` | — |
| 142 | fun | `vectorOf` | — |
| 146 | fun | `indicesBrighterThan` | 索引内星等不超过 limit 的下标（按亮度升序）。 |
| 153 | fun | `nearest` | 在 maxAngle（弧度）内找最近的索引内恒星；找不到返回 -1。 |
| 181 | class | `Triangle` | 三角匹配用的三角形（边长用弦长比，具有尺度/投影不变性）。 |
| 192 | fun | `key` | 桶键 = 尺度分档 × 比例网格。尺度分档很关键：星表的三角形索引是按近邻构造的， 尺寸本来就集中；把尺寸并进键里能显著缓解比例空间中的聚簇（否则正确解会被挤掉）。 |
| 201 | fun | `sizeBucket` | maxSide ∈ [0.3°, 60°] 按对数分 8 档。 |
| 210 | object | `Triangles` | — |
| 218 | fun | `make` | 规范化三角形：a-b 为最长边，c 为对角顶点，且 dist(a,c) <= dist(b,c)。 规范化规则对图像侧与星表侧完全一致，因此匹配时可直接按 a→a, b→b, c→c 对应； 另外还会尝试 a/b 交换以容忍镜像投影（如鱼眼/镜像前置相机）。 r1 = 短边/长边，r2 = 中边/长边，均为纯比例量，具备尺度与投影不变性。 |

### `astro/StarSolveParams.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | object | `StarSolveParams` | 星点检测/解算参数按相机自适应。 超广角镜头焦距短（fx≈720 px@1640 宽）：星点只有 1–2 px， 用主摄的 area>=3 / triangleMag=5.0 会把绝大部分星点过滤掉 → 现场"0 匹配"。 |
| 16 | fun | `isWide` | — |
| 19 | fun | `accept` | 星点候选过滤：广角放宽到 1–2 px、略宽的长宽比。 |
| 24 | fun | `thresholds` | 检测阈值阶梯（广角星暗，需要更低的 5.0σ 档）。 |
| 28 | fun | `triangleMag` | 星表三角形索引的星等上限（广角里检出星少，索引也要用更暗的星）。 |
| 30 | fun | `maxImageStars` | — |
| 32 | fun | `matchToleranceDeg` | — |

### `astro/Synthetic.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `SyntheticScene` | 合成星空场景（需求 NFR-04：支持注入已知 R / 位置 / 时间 + 噪声）。 这是 M1 的验收手段：真值完全已知，可做 χ² 与偏差检验。 |
| 29 | class | `SyntheticFrame` | — |
| 45 | object | `SyntheticSky` | — |
| 49 | fun | `render` | — |
| 116 | fun | `addPsf` | — |

### `astro/TwoBody.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | object | `TwoBody` | 两体（或更多天体）**姿态约束**定位： 观测给的是"天体在相机系的方向"，预测给的是"天体在当地 ENU 的方向"。 对候选位置，用 Wahba 求出把 ENU 转到相机系的姿态 R，再看两个天体是否同时对上 （2 个天体有 4 个约束、R 只有 3 个自由度 → 还剩 1 个自由度可用于定位）。 相比"只用高度角"的解算器，这个不需要重力/水平基准，手持也能用； 而且两个天体高度接近时也不病态（这正是月亮+土星的情况）。 |
| 22 | class | `Obs` | 一次天体观测：天体星历 + 相机系方向（单位向量）。 |
| 32 | class | `Fix` | — |
| 41 | fun | `enuUnit` | — |
| 48 | fun | `residualSq` | 给定位置，算所有观测的姿态残差（度²，未加权）。 |
| 72 | fun | `solve` | — |

### `core/BoundedLruCache.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 9 | class | `BoundedLruCache` | 极简线程安全的 LRU 缓存（按访问顺序淘汰），用于限制天顶示意图/分析结果的内存占用。 不主动 recycle 被淘汰的 Bitmap：可能仍被当前 UI 短暂引用，交由 GC 安全回收。 |
| 15 | fun | `removeEldestEntry` | — |
| 19 | fun | `get` | — |
| 23 | fun | `put` | — |
| 30 | fun | `remove` | — |
| 33 | fun | `clear` | — |
| 36 | fun | `size` | — |
| 39 | fun | `keys` | — |

### `core/Clock.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | interface | `KeyValueStore` | 时钟新鲜度校验（需求 FR-06）。 系统不提供"上次对时偏差"API，所以必须自己记录并持久化： - 每次成功网络/NTP 对时，记录 (墙钟, elapsedRealtime, 偏差)； - 之后用 elapsedRealtime 与墙钟差值监测脱网漂移与时钟跳变； - 结合 Settings.Global.AUTO_TIME 与网络状态给出不确定度。 |
| 14 | fun | `getLong` | — |
| 15 | fun | `putLong` | — |
| 16 | fun | `getDouble` | — |
| 17 | fun | `putDouble` | — |
| 20 | class | `MemoryStore` | — |
| 23 | fun | `getLong` | — |
| 24 | fun | `putLong` | — |
| 25 | fun | `getDouble` | — |
| 26 | fun | `putDouble` | — |
| 30 | interface | `TimeSource` | 平台抽象：便于在 JVM 单测中注入假时钟。 |
| 32 | fun | `wallClockMs` | 当前墙钟（UTC 毫秒，可能不准）。 |
| 34 | fun | `elapsedRealtimeMs` | CLOCK_BOOTTIME / elapsedRealtime（不受用户改表影响）。 |
| 36 | fun | `autoTimeEnabled` | Settings.Global.AUTO_TIME == 1。 |
| 38 | fun | `networkAvailable` | 当前是否有网络。 |
| 41 | class | `ClockStatus` | — |
| 57 | class | `ClockMonitor` | — |
| 79 | fun | `recordSync` | 记录一次成功的对时：offsetMs = 真实 UTC − 系统墙钟。 source: ntp（默认，基础不确定度 5 ms）/ gnss（可信 GPS UTC，基础不确定度按龄期估算） manual（用户明确确认 UTC，基础不确定度较大）。 |
| 95 | fun | `status` | — |
| 168 | fun | `abs` | — |

### `core/DemoScenes.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `DemoRun` | — |
| 34 | class | `DemoRunner` | 合成数据自检（NFR-04）：真值已知，可验证偏差与门控。 每次运行都重新渲染图像，走完整流水线（检测 → 识别 → 姿态 → 位置）。 |
| 41 | fun | `run` | — |
| 61 | fun | `defaultScenes` | 默认四个用例：两个正常、一个厚云、一个时间陈旧（对应 §9.5 新增用例）。 |
| 81 | fun | `simulateGravity` | 按需求 §3 的高斯噪声模型注入重力倾角误差。 |
| 101 | fun | `gauss` | — |

### `core/ErrorBudget.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 8 | class | `BudgetRow` | 误差预算一行（需求 §8：分解必须能在报告中复现）。 |
| 15 | object | `ErrorBudget` | — |
| 21 | fun | `compute` | 把各误差源折算到地面（米）。这一实现只覆盖本期真正会进入解算的项； 未实现项（畸变残差、地平线）标注为"未进入本期解算"。 |
| 64 | fun | `totalSigmaMeters` | 合成总误差（1σ，米，东西/南北分别给出）。 |

### `core/GnssTimeTrustGate.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | object | `GnssTimeTrustGate` | GNSS 时间可信安全闸（0.9.139）。纯逻辑，便于单测。 只有同时满足以下条件才允许用 GNSS UTC 自动/键控对时： - 已授予定位权限； - 系统 GPS 开关开启； - 有实时 GPS 定位（provider 以 gps 开头，网络定位/最后已知位置不算）； - 定位新鲜（0 ≤ ageMs ≤ maxAgeMs）； - 精度可接受（0 ≤ accuracyM ≤ maxAccuracyM）； - 参与定位卫星数 ≥ m |
| 25 | class | `Result` | — |
| 27 | fun | `evaluate` | — |

### `core/NtpClient.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | object | `NtpClient` | 极简 SNTP 客户端（需求 FR-06：系统不提供"上次对时偏差"，必须自行对时并持久化）。 只做一次一问一答，失败即返回 null，不抛异常。 |
| 16 | class | `SyncResult` | — |
| 21 | class | `Endpoint` | 一个对时端点：部分网络封 UDP 123，但放行 53（部分公共 NTP 同时监听 53）。 |
| 39 | fun | `queryHttp` | HTTP 时间兜底：部分运营商封 UDP 123，但 HTTPS 一定通。 取苏宁授时接口的服务器时间（返回 {"sysTime2":"yyyy-MM-dd HH:mm:ss"}）。 |
| 70 | fun | `queryAny` | 依次尝试 [FALLBACK]，返回第一个成功的结果。 |
| 77 | fun | `query` | — |
| 106 | fun | `writeTimestamp` | — |
| 114 | fun | `readTimestamp` | — |
| 121 | fun | `writeUInt32` | — |
| 128 | fun | `readUInt32` | — |
| 137 | class | `FakeTimeSource` | 演示/测试用的假时钟（不依赖 Android）。 |
| 143 | fun | `wallClockMs` | — |
| 144 | fun | `elapsedRealtimeMs` | — |
| 145 | fun | `autoTimeEnabled` | — |
| 146 | fun | `networkAvailable` | — |
| 148 | fun | `advance` | — |
| 153 | fun | `jumpWallClock` | — |
| 157 | fun | `syncedClockStatus` | 演示用：生成一份"刚刚对过时"的时钟状态。 |

### `core/Pipeline.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `Pipeline` | 解算流程编排：质量门控 → 星图识别 → 姿态 → 位置 → 分级/置信度（需求 FR-02/04/05/08/09/10）。 设计原则（§12 反模式）：任何一步不达标都返回 NO_FIX 并给出原因，绝不"猜"。 |
| 23 | class | `Input` | — |
| 35 | class | `Output` | — |
| 42 | fun | `solve` | — |
| 51 | fun | `noFix` | — |

### `core/Result.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 10 | class | `SolveMode` | 降级链模式（需求 FR-10）。顺序即优先级：星图 → 月/日 → 偏振 → PDR → GNSS/地标。 |
| 20 | class | `ModeAvailability` | — |
| 22 | class | `ModeSwitch` | — |
| 28 | class | `ModeManager` | 模式管理：切换不得静默发生（FR-10）。 M1 只实现 STAR；其余模式显式标记为未实现，并给出原因与所需条件。 |
| 37 | fun | `availability` | — |
| 46 | fun | `request` | — |
| 59 | class | `SolveResult` | 解算结果（需求 §5 输出格式）。 |
| 79 | fun | `isFix` | — |
| 81 | fun | `toJson` | — |
| 137 | fun | `num` | — |
| 142 | fun | `isoUtc` | — |

### `field/AccelBiasCalibration.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | object | `AccelBiasCalibration` | 加速度计零偏标定（六位置法）：只需要 6 个"某个轴朝上/朝下"的静止姿态， 结果对每个姿态的角度误差不敏感（零偏来自 ± 两姿态的平均，倾斜误差是二阶的）。 用法：现场把手机按提示摆放（屏幕朝上/下、左右侧/顶底朝下），每个姿态静置 ~15 s， 取平均加速度向量，最后调用 [solve]。 |
| 17 | class | `Result` | — |
| 29 | class | `Pose` | — |
| 31 | fun | `solve` | — |

### `field/Analyzer.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 30 | class | `MatchedStarPoint` | 星图匹配成功的一颗恒星：像面位置、星表位置、残差；用于天顶图底图叠加/右侧数据。 |
| 42 | class | `FrameAnalysis` | — |
| 92 | class | `SessionAnalysis` | — |
| 109 | object | `FieldAnalyzer` | 离线分析：输入一个采集包 + 星表，输出逐帧结果与结论。 纯 JVM，可在单测/命令行里跑，不需要 Android 设备。 |
| 133 | fun | `analyze` | — |
| 164 | fun | `solverFor` | — |
| 218 | fun | `starCandidates` | — |
| 855 | class | `MoonRef` | — |
| 986 | class | `SunPeak` | 太阳亮斑检测结果。 |
| 992 | fun | `detectSunPeak` | 检测太阳（小、可能很暗）：盒式平滑找峰值 → 阈值面积 → 加权质心。 比圆面拟合更适合"日落时只剩几个像素"的太阳；也用于亮太阳。 |
| 1003 | fun | `boxSum` | — |
| 1039 | fun | `estimateIntrinsics` | 内参兜底：用焦距和像元尺寸推算 fx=fy，主点取中心。 |
| 1060 | fun | `pickTruth` | 真值选取：**绝不使用系统"最后已知位置"**（provider 以 `:last-known` 结尾）。 优先 manifest 里的实时定位，其次本次会话里最好的实时定位（GPS 优先、精度更优）。 |
| 1061 | fun | `isSeed` | — |
| 1073 | fun | `gravityAt` | 取帧时刻附近的 IMU 样本（±0.75 s），静止判决 + 平均得到天顶。 |
| 1119 | fun | `haversineKm` | — |
| 1128 | fun | `describeCamera` | — |
| 1137 | fun | `writeMarkdown` | ---- 报告输出 ---- |
| 1179 | fun | `writeJson` | — |

### `field/ArbitraryPoseBiasCalibration.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | object | `ArbitraryPoseBiasCalibration` | 任意姿态加速度计零偏拟合（0.9.132 实验/主流程）。 旧六面法要求每个轴大致正对重力并取主轴平均；本方法只要求每次静止、姿态方向尽量分散： a_i = b + g u_i, \|u_i\| = 1, i = 1..N 其中 a_i 是第 i 个静止姿态的加速度均值（设备系 m/s²），b 为零偏，g 为拟合的重力模长。 通过最小化径向残差 Σ(\|\|a_i - b\|\| - g)^2 同时求 b、g；不需要知道/记录每个姿态的欧拉角， 也 |
| 31 | class | `Result` | — |
| 54 | fun | `solve` | — |
| 97 | fun | `residualsFor` | — |
| 106 | fun | `costOf` | — |
| 222 | fun | `max` | — |
| 225 | fun | `solve4` | 4×4 高斯消元（部分选主元）；奇异返回 null。solve 修改的是副本，不动输入。 |
| 251 | fun | `eigen3` | 3×3 实对称矩阵特征值，升序返回（commons-math3 已随项目打包）。 |

### `field/BundleIO.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `BundleWriter` | 把一次现场采集写成目录，最后压成 zip 交给用户带回来。 |
| 21 | fun | `writeManifest` | — |
| 25 | fun | `writeFrame` | — |
| 37 | fun | `writeImu` | — |
| 41 | fun | `writeGnss` | — |
| 49 | fun | `writeLastKnown` | 系统"最后已知位置"单独落盘，**不写进 gnss.csv**。 它可能来自几小时前、甚至另一个城市，只能作参考，绝不能当成本次采集的真值。 |
| 58 | fun | `writeNotes` | — |
| 63 | fun | `zipTo` | 打包为 zip（覆盖）。 |
| 76 | class | `LoadedFrame` | — |
| 89 | class | `BundleReader` | 采集包读取器：既接受 zip，也接受已解开的目录。 打开 zip 时会解到临时目录，close() 清理，便于在 JVM 分析端使用。 |
| 96 | fun | `frameMetas` | — |
| 105 | fun | `readImu` | — |
| 110 | fun | `readGnss` | — |
| 116 | fun | `readLastKnown` | 系统最后已知位置（参考用，不是真值）。 |
| 122 | fun | `readNotes` | — |
| 127 | fun | `loadFrame` | — |
| 139 | fun | `close` | — |
| 145 | fun | `open` | 打开 zip 或目录。 |

### `field/DeviceCalib.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `DeviceCalib` | 本机标定参数聚合：**加速度零偏 + 相机-IMU 外参 + 星垂修正**。 盲对时/定位链里，"天顶方向"必须经过这三步修正，否则时间会错到分钟级： - 加速度零偏 0.31 m/s² ≈ **1.8° 的倾角误差** → 恒星时错约 2.1° → **≈8 分钟**； - 外参 4.89° 同量级； - 星垂修正是残余 0.75° 级的小倾角。 这三份文件由 `DeviceParams` 在设备上初始化/标定，放在 App 私有目录 |
| 39 | fun | `biasTiltDeg` | 零偏带来的倾角误差（度）。 |
| 49 | fun | `upCamera` | 原始加速度（设备系，m/s²）→ 修正后的**相机系天顶**。 顺序与 `FieldAnalyzer.gravityAt` 一致： 扣零偏 → 归一化 → 设备系到相机系 → 外参 → （可选）星垂修正。 |
| 63 | fun | `upCameraRaw` | 不做任何修正的天顶（对照用）。 |
| 77 | fun | `load` | 从目录读三份参数；一个都没有时返回 null（调用方按"零修正"处理）。 缺哪个就当哪个是零修正。 |
| 102 | fun | `load` | **统一加载入口（2026-12-14 起全 App 只有这一套优先级）**： 每个文件都独立按「外部私有目录优先 → 内部私有目录回退」解析。 为什么外部优先：外部目录 `/sdcard/Android/data/<pkg>/files/` 是 adb push / 用户可替换的 目录（上一版界面与 DeviceCalib.load(external) 的既有约定）；内部目录是 App 自标定写入的副本。 只要所有写入方同时写两个目录 |
| 116 | fun | `readAccelBias` | 解析 accel-bias.json（字段 bx/by/bz/g）。 |
| 119 | fun | `field` | — |
| 134 | fun | `matVec` | — |

### `field/ExtrinsicConfig.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 29 | class | `ExtrinsicConfig` | 相机 ↔ IMU 外参修正（需求 FR-03）。 传感器朝向（0/90/180/270）只解决整数部分；剩下的安装/模块小倾斜必须逐台标定。 本机（某测试机）实测：不修正时定位误差约 293 km，用本文件给出的 小角度旋转向量 (rx, ry, rz) 修正后，三组真值数据误差 1.8–20.2 km。 配置文件：`filesDir/extrinsic.json`，`{"rx":…, "ry":…, "rz":…, "note":…} |
| 52 | fun | `matrix` | 行优先 3×3 修正矩阵；小旋转时即为 I + [r]×。 |
| 73 | fun | `maxMappingDiffDeg` | 两个外参作用到相机系方向上的最大夹角（度）。 安全闸应使用这个量，而不是 rx/ry/rz 的差。 |
| 88 | fun | `relativeRotationDeg` | 相对旋转角（度）：M_new · M_oldᵀ 的正交化旋转角。 |
| 102 | fun | `fingerprint` | 当前修正矩阵的稳定指纹；星垂文件用它判断"是否仍配套当前外参"。 只取矩阵数值，不含 note/source，避免日志变化导致误失效。 |
| 113 | fun | `applyTo` | 对"相机坐标系里的方向向量"施加修正（单位化）。 |
| 131 | fun | `toJson` | — |
| 136 | fun | `orthonormalized` | — |
| 149 | fun | `sampleDirections` | — |
| 179 | fun | `load` | 查找顺序（2026-12-14 统一，不再从 APK assets 读取任何调试机参数）： 1. **外部私有目录优先**（adb push / 用户可替换，`/sdcard/Android/data/<pkg>/files/extrinsic.json`） 2. 内部私有目录回退（App 自标定写入的副本，`/data/data/<pkg>/files/extrinsic.json`） 与 `DeviceCalib.load(cont |
| 189 | fun | `load` | — |

### `field/ExtrinsicEstimator.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | class | `ExtrinsicEstimate` | 标定结果。 |
| 30 | object | `ExtrinsicEstimator` | 从一份采集包里估计相机↔IMU 外参（星+陀螺手眼标定）。 前提：拍摄时**缓慢转动**手机（每帧之间转 3–15°），曝光要短（0.1–0.25 s）以免星点拖糊。 不需要 GNSS，也不需要静止。 |
| 32 | fun | `estimate` | — |
| 214 | fun | `mul` | — |
| 220 | fun | `mulMat` | — |

### `field/GravityWindow.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | object | `GravityWindow` | 曝光中点窗口重力估计 + 陀螺姿态补偿（P1，候选默认路径）： - 窗口中心 = SensorTimestamp(曝光开始) + exposureNs/2； - 每帧加速度计样本按其时间到窗口中心的陀螺积分旋转向量转到中心姿态，再平均； - 若中点附近样本不足，返回 null，由调用方回退旧的“曝光开始窗口/不补偿”。 不修改 bias/map 约定：先扣 bias，再乘 accelMap。 |
| 21 | fun | `dot` | — |
| 22 | fun | `cross` | — |
| 25 | fun | `rotate` | — |
| 39 | fun | `estimate` | 返回补偿后的 GravityEstimate（尚未乘 extrinsic）；数据不足时 null。 |

### `field/ImuShake.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | object | `ImuShake` | 手持晃动量化（帧曝光附近的 IMU 窗口）： 高频抖动会被窗口平均掉，真正污染重力估计的是**窗口内的低频倾斜漂移**， 所以判据用"前半窗 vs 后半窗 平均重力方向的夹角"（drift），而非总 σ。 |
| 14 | class | `Info` | — |
| 24 | fun | `analyze` | — |
| 46 | fun | `meanUp` | — |

### `field/IntrinsicCalibrator.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | object | `IntrinsicCalibrator` | 机内点阵内参标定（零畸变针孔模型 fx/fy/cx/cy）： 检测 9×13 暗点阵 → 估计每帧单应 → Zhang 闭式内参 → 重投影 RMS 评估。 与桌面 tools/calibrate_intrinsics.py 的流程对应（桌面版用 OpenCV 完整畸变标定；App 侧只写 fx/fy/cx/cy， 与 CameraProbe.loadCalibrationFile 的既有 JSON 口径一致）。RAW 2×2 合并包按 |
| 22 | class | `GrayFrame` | — |
| 23 | class | `Result` | — |
| 29 | class | `Outcome` | — |
| 31 | class | `Pt` | — |
| 32 | class | `Blob` | — |
| 34 | fun | `solve` | — |
| 63 | fun | `solveFrames` | 对已解码的灰度帧检测点阵并求内参；返回的宽高/内参是输入帧像素（未做 raw16 缩放）。 |
| 119 | fun | `detectGrid` | 返回 row-major（行=纵、列=横）的 cols×rows 点阵坐标；失败返回 null。 |
| 185 | fun | `orderGrid` | 按最近邻方向直方图估计点阵两轴，旋转后按行聚类；对应桌面脚本 _order_grid/_cluster_rows。 |
| 202 | fun | `hist` | — |
| 222 | fun | `clusterRows` | 输入旋转后的点与原始下标，返回 row-major 的原始下标顺序；失败 null。 |
| 247 | fun | `normalize` | ---------------- 单应（Hartley 归一化 DLT + SVD） ---------------- |
| 259 | fun | `mul3` | — |
| 263 | fun | `invNorm` | — |
| 273 | fun | `estimateHomography` | — |
| 294 | fun | `zhangIntrinsics` | ---------------- Zhang 闭式内参（零倾斜：求解 B11,B22,B13,B23,B33 的零空间） ---------------- |
| 336 | class | `Pose` | — |
| 338 | fun | `poseFromHomography` | — |

### `field/JointSolver.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 26 | object | `JointSolver` | 多包/多历元联合定位（无地图，纯数值解）。 观测： - 太阳/月亮/行星的**视高度**观测（图像+重力得到，模型按测站位置/时间算高度，含视差与折射）； - 星光/两体的**2D 位置观测**（已知协方差，按高斯约束并入）。 未知量：纬度、经度；可选 **钟差 δt（秒）** 与 **垂直偏差 δv（弧度）**。 无 GNSS 时也照常解；是否给"误差/T 级"由调用方用真值单独校验，本类不伪造真值。 |
| 28 | class | `Body` | — |
| 30 | class | `AltObs` | — |
| 39 | class | `FixObs` | — |
| 48 | class | `Options` | — |
| 58 | class | `BiasEstimate` | — |
| 71 | fun | `estimateVerticalBias` | 用"有真值可信"的参考观测估计系统垂直偏差（弧度）： 在真值位置上比较观测高度与模型高度，取鲁棒中位数；scatter=1.4826·MAD。 注意：这是"参考包所在时段/方位/温度"的偏差，迁移到目标包需要用户确认同地点/同设备。 |
| 114 | fun | `applyVerticalBias` | 把垂直偏差从观测高度里扣掉（迁移到目标包）。 |
| 118 | fun | `solveWithBiasTransfer` | 用参考包估 δv（可选 δt），再对目标包做联合解算。 |
| 137 | class | `Contribution` | — |
| 144 | class | `Result` | — |
| 174 | fun | `modelAltRad` | 单条高度观测的模型值（视高度）。 |
| 189 | fun | `latLonToEnu` | — |
| 198 | fun | `solve` | 联合解算。观测不足（<2 条高度且无 2D 定位）时返回 null。 |
| 344 | class | `LocalSolve` | — |
| 351 | fun | `runSolve` | — |
| 434 | fun | `normPi` | — |
| 441 | fun | `trace` | — |
| 443 | fun | `invert` | — |
| 465 | fun | `solveLinear` | — |
| 484 | fun | `eigen2` | 2×2 对称矩阵特征值/主方向：返回 (major, minor, azimuthRad)。 |
| 499 | fun | `haversineKm` | — |

### `field/Json.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 9 | object | `JsonText` | 极简 JSON 读写（纯 Kotlin，无 Android 依赖），用于会话清单与帧元数据。 只支持对象/数组/字符串/数字/布尔/null —— 足够表达采集包，避免引入第三方依赖。 |
| 11 | fun | `write` | — |
| 13 | fun | `writeTo` | — |
| 50 | fun | `fmt` | — |
| 56 | fun | `appendQuoted` | — |
| 73 | fun | `parse` | ---- 解析 ---- |
| 78 | class | `Parser` | — |
| 81 | fun | `parseValue` | — |
| 95 | fun | `parseObject` | — |
| 115 | fun | `parseArray` | — |
| 131 | fun | `parseString` | — |
| 158 | fun | `parseNumber` | — |
| 165 | fun | `literal` | — |
| 167 | fun | `skipWs` | — |
| 169 | fun | `peek` | — |
| 171 | fun | `expect` | — |
| 181 | fun | `Any` | ---- 读取辅助 ---- |
| 184 | fun | `Any` | — |
| 186 | fun | `Any` | — |
| 188 | fun | `Map` | — |
| 189 | fun | `Map` | — |
| 195 | fun | `Map` | — |
| 196 | fun | `Map` | — |
| 197 | fun | `Map` | — |
| 198 | fun | `Map` | — |
| 199 | fun | `Map` | — |
| 200 | fun | `Map` | — |
| 202 | fun | `Map` | — |

### `field/MirrorPair.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | object | `MirrorPair` | 水镜像配对：画面里同框的"直射像"（地平线以上）与"反射像"（地平线以下） 关于**水平面对称**，因此 u_direct − u_reflected 归一化后就是相机坐标系里的 "天顶方向"（不依赖 IMU！），天体高度 alt = asin(u_direct · n)。 注意符号：反射像是"反射后的视线方向"（在水平面下方）， 反射关系 r = u − 2(u·n)n 所以天顶 n ∥ (u − r)，不是 u + r（2026-1 |
| 24 | class | `Result` | — |
| 35 | fun | `dot` | — |
| 37 | fun | `angleDeg` | — |
| 45 | fun | `solve` | 由直射像方向与反射像方向求天顶与视高度。 [upHint]（可选，通常用 IMU 天顶）用于排除"关于水平轴镜像"的歧义解： 只有与 hint 夹角 <20° 的解才接受。 |
| 66 | fun | `findPair` | 用一张画面找"直射+反射"圆盘对（离线分析用）。返回（结果、直射像素、反射像素）。 |
| 115 | fun | `altitudeFromReflectionOnly` | 反射像单独使用：给定 IMU 天顶，视高度 alt = -asin(u_reflect · n)。 |

### `field/PlumbCalibrationSolver.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | object | `PlumbCalibrationSolver` | 室内双铅垂线外参：半自动（方案 B）。 用户只负责在每帧图上粗点两根亮线/暗线的两个端点；算法沿点击线段在垂直方向搜索线脊、 拟合无线条方程；两线交会得相机系铅垂方向，再与同帧 IMU 原始重力做 Wahba，得到外参修正 E。 不修改任何现有配置：只产出候选 ExtrinsicConfig，由上层保存为候选/独立备注。 |
| 26 | class | `Tap` | — |
| 27 | class | `TapPair` | — |
| 28 | class | `FittedLine` | — |
| 37 | class | `FrameResult` | — |
| 48 | class | `Solution` | — |
| 59 | fun | `bilinear` | — |
| 71 | fun | `median` | — |
| 81 | fun | `fitLine` | 沿用户点的线段搜索亮点/暗线脊并做总体最小二乘拟合。 线方程 a*x+b*y+c=0，已归一化 a²+b²=1。 |
| 131 | fun | `fit` | — |
| 163 | fun | `cross` | — |
| 173 | fun | `fitFrame` | 一帧：线1/线2 → 相机系铅垂方向 lineUpCam（与 rawUpCam 同号）。 K 必须与图像像素尺寸匹配；rawUpCam 为未加外参的相机系重力向上方向（可为 null）。 |
| 189 | fun | `plane` | — |
| 221 | fun | `solve` | 多帧：E * rawUpCam ≈ lineUpCam，Wahba 求外参修正 E。 E 作用在相机系（与 ExtrinsicConfig/gravityAt 的约定一致）。 |

### `field/SessionFormat.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `IntrinsicsRecord` | 采集包格式（schema = 1）。目录结构： session.json 会话清单（设备/相机能力/内参来源/采集参数/时钟/GNSS 真值） frames/frame_000.bin 亮度图（SPF1 头 + 8 或 16 位像素，小端） frames/frame_000.json 该帧的逐帧元数据 imu/imu.csv t_elapsed_ns,ax,ay,az,gx,gy,gz gnss/gnss.csv utc_ms,lat, |
| 42 | fun | `toMap` | — |
| 59 | fun | `toCameraIntrinsics` | 按实际帧尺寸缩放（相机可能按像素阵列裁切）。 |
| 80 | fun | `from` | — |
| 98 | class | `CameraCaps` | — |
| 122 | fun | `toMap` | — |
| 144 | fun | `from` | — |
| 171 | class | `FrameMeta` | — |
| 202 | fun | `toMap` | — |
| 228 | fun | `from` | — |
| 255 | class | `ImuRow` | — |
| 265 | class | `GnssRow` | — |
| 283 | fun | `toMap` | — |
| 293 | fun | `from` | — |
| 304 | class | `SessionManifest` | — |
| 328 | fun | `toMap` | — |
| 346 | fun | `toJson` | — |
| 351 | fun | `fromJson` | — |
| 377 | object | `FrameBinary` | 亮度图二进制：SPF1 + u16 version + u16 bitDepth + u32 width + u32 height + 像素（小端）。 |
| 380 | fun | `write` | — |
| 392 | fun | `write8` | — |
| 404 | class | `Decoded` | — |
| 406 | fun | `read` | — |
| 429 | fun | `writeShortLE` | — |
| 433 | fun | `writeIntLE` | — |
| 437 | fun | `readShortLE` | — |
| 442 | fun | `readIntLE` | — |
| 449 | object | `Csv` | — |
| 450 | fun | `writeImu` | — |
| 459 | fun | `readImu` | — |
| 477 | fun | `writeGnss` | — |
| 486 | fun | `readGnss` | — |
| 503 | fun | `fmt` | — |

### `field/SessionJointAnalyzer.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | object | `SessionJointAnalyzer` | 从采集包提取联合解算观测（结果页用）： - sun-/ session-* 备注含 SUN → 太阳视高度（盒均值定心 + 重力天顶）； - moon-* → 月亮视高度（圆面拟合 + 重力天顶）； - 其它（star/ext/cal）暂不参与高度联合解（星光 FixObs 待接）。 只做读包/取观测，不写文件、不联网。 |
| 24 | class | `MirrorFrame` | — |
| 33 | class | `MirrorReport` | — |
| 43 | class | `SessionData` | — |
| 61 | fun | `kindOf` | — |
| 70 | fun | `extract` | — |
| 107 | fun | `median` | — |
| 210 | fun | `med` | — |
| 237 | fun | `detectMirrorPair` | 反射检测：优先用 MirrorPair.findPair（星点检测配对）；失败时退化为 "最亮盒均值=直射、屏蔽直射附近后次亮=反射"（水镜太阳常用）。 |
| 249 | fun | `peak` | — |
| 283 | fun | `sunCenter` | 5×5 盒均值最大点（太阳圆面中心；城市/滤镜太阳成像很小）。 |

### `field/SiteBook.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 6 | class | `SiteEntry` | 常用站点：名称 + 纬度 + 经度（度，北纬/东经为正）。 |
| 11 | fun | `toMap` | — |
| 18 | fun | `fromMap` | — |
| 45 | object | `SiteBook` | 常用站点的解析 / 合并 / 序列化（纯 Kotlin，无 Android 依赖，可单测）。 持久化由 [com.dsh.gyroharness.android.SiteStore] 负责（filesDir/sites.json）。 导入文本支持两种写法： 1) **逐行文本**（每行一个站点，`#` 开头的行忽略）： ``` 示例站点A,30.00,120.00 示例站点B 31.00 121.00 台址\t32.187000\t11 |
| 48 | fun | `toJson` | — |
| 50 | fun | `fromJson` | — |
| 61 | fun | `parseImport` | 解析导入文本（逐行 CSV/空白 或 JSON，见类注释）。无效行忽略。 |
| 81 | fun | `parseLine` | — |
| 99 | fun | `merge` | 合并：按「名称 + 坐标（6 位小数）」去重；同名不同坐标保留两者，完全相同的视为重复。 |

### `field/SolveSnapshot.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | class | `SolveSnapshot` | 采集时随包保存的「解算快照」（跨终端可复现）。 目的：数据包换到另一台终端（或 PC 离线）解算时，不依赖目标终端 private 目录里的 `extrinsic.json` / `star-vertical.json` / `accel-bias.json` / `accel-map.json`， 也不依赖目标终端的站点与 NTP 状态。 与 star-positioning 0.9.102 的 `calibration` 快照对应； |
| 34 | fun | `accelBiasMps2` | 加速度零偏 → m/s²（与 DeviceCalib.accelBias 同单位），喂给 FieldAnalyzer.analyze 的 accelBiasOverride。 |
| 38 | fun | `toMap` | — |
| 78 | fun | `fromMap` | — |
| 131 | class | `SolveInputs` | 一次解算实际生效的参数（由 [resolveSolveInputs] 解析）。 - 新包（带 solve_snapshot）：外参/星垂/零偏/map/钟差全部用包内快照（跨终端可复现）； - 旧包（无快照）：回退到解算端的 deviceCalib / 当前 NTP 钟差（与旧行为一致）。 |
| 140 | fun | `resolveSolveInputs` | — |

### `field/StarVertical.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `StarVertical` | **仅星光定位分支**的垂直修正（FR-03 的补充项）。 2026-11-24 用旧星光会话 + GNSS 真值拟合：扣除加速度计零偏后，星光分支仍有约 0.75° 的 固定天顶偏差（日月高度路径不体现），用设备系小倾角 dt 修正后，星光单历元定位中位误差 63.8 km → 19 km（留一会话交叉验证 24.8 km）。 **只作用于星图解算后的 PositionSolver**：不修改重力估计、不影响太阳/月亮/两体/水镜路径 |
| 30 | fun | `correctUp` | 把相机系天顶 upCam 按设备系小倾角 dt 修正后返回（单位向量）。 |
| 46 | fun | `toJson` | — |
| 60 | fun | `load` | — |
| 74 | fun | `extrinsicMatrix` | — |
| 91 | fun | `matVec` | — |
| 97 | fun | `matMul` | — |
| 107 | fun | `inv3` | — |

### `field/SyntheticSession.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | object | `SyntheticSession` | 生成“合成采集包”：磁盘格式与真机采集完全一致，只是像素/IMU/GNSS 由真值模型产生。 用途有两个： 1) 在**没有真机**的情况下验证「采集 → 打包 → 带走 → 离线分析」整条异步链路； 2) 现场采集失败时，用它做对照，判断是不是环境问题而不是代码问题。 |
| 31 | fun | `build` | — |
| 175 | fun | `gauss` | — |

### `field/Utm.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | object | `Utm` | WGS84 经纬度 ↔ UTM（高斯-克吕格）投影。 结果页用来显示"平面坐标"，纯本地计算，不需要地图/网络。 |
| 24 | class | `Point` | — |
| 34 | fun | `fromLatLon` | — |
| 67 | fun | `latitudeBand` | UTM 纬度带字母（MGRS 标准，I/O 不用）。 |
| 73 | fun | `format` | — |

### `field/ZenithErrorModel.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 32 | object | `ZenithErrorModel` | 天顶误差示意图的数据模型（0.9.135）： - 估计天顶：星光姿态 R_tod ×（IMU 重力 + 外参 + 星垂修正后的 upCam），即 `FrameAnalysis.zenithTod`； 与 PositionSolver 用来求经纬度的 z 完全同一个方向； - GNSS 真天顶（仅当本会话有实时可信 GNSS 真值时）：TOD 下 RA=GAST+λ、Dec=φ，东/北切平面偏移即天顶误差； - GNSS 不可用：不伪造真 |
| 35 | class | `FramePoint` | — |
| 72 | class | `PackageDiagram` | — |
| 89 | fun | `pageCount` | 示意图页数：每页一张真实星空帧（没有可用帧时仍给出1页空图）。 |
| 92 | fun | `frameAt` | 第 page 页对应的真实帧（自动钳制到有效范围）。 |
| 98 | fun | `maxMagnitudeArcsec` | 放大区误差/相对离散的绝对值上限（角秒）。 |
| 104 | fun | `meanMagnitudeArcsec` | — |
| 110 | fun | `rmsOfErrorsArcsec` | — |
| 117 | class | `Raw` | — |
| 137 | fun | `analyze` | 计算某星包的天顶示意图数据。读取与分析沿用生产 `FieldAnalyzer.analyze`（当前 active catalog/ext/sv）。 只有 index≥0 的真实帧且解出估计天顶才进入 frames；内部叠加帧 index=-1 不重复统计。 |
| 261 | fun | `zenithTod` | 由 GNSS 纬度/经度与该帧 GAST 得到 TOD 真天顶单位向量（与 PositionSolver/星图同一约定）。 |
| 265 | fun | `rotateRaTod` | 绕天球赤轴把 TOD 方向旋转 dGast（弧度）：等价于把不同拍摄时刻的赤经归算到同一参考时刻。 |
| 272 | fun | `raDecDeg` | — |
| 280 | fun | `tangentArcsec` | 以 refTod 为原点（东/北切平面），targetTod 的偏移 [east,north]（角秒）；小误差近似为切平面向量。 |
| 294 | fun | `angleArcsec` | 两个单位方向夹角（角秒），不经小球近似。 |
| 300 | fun | `meanUnit` | — |
| 309 | fun | `niceArcsecRange` | 给放大区选一个合适的对称量程（角秒）：至少 1″，向上取 1/2/5×10^n。 |
| 324 | fun | `abs` | 简化展示用：误差/离散水平、帧数等。 |
| 330 | fun | `csv` | 导出当前包全部真实帧的 CSV（不只是一页）。GNSS 不可用时 error_* 留空， mode 列标注 relative_dispersion_only，relative_* 明确是相对估计均值的离散而非真误差。 |
| 336 | fun | `n` | — |

### `harness/GyroHarnessActivity.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 81 | class | `GyroHarnessActivity` | 北辰星图主界面。 页面：-1 首页 / 0 台架 / 1 寻北 / 2 守北 / 3 星图 / 4 陀螺罗盘 / 5 设置 / 6 标定 传感器全部在独立 HandlerThread 上接收，积分直接用 SensorEvent.timestamp。 |
| 96 | fun | `resultAgeMin` | 解算结果的采集时刻距今多少分钟（<0 表示无结果）。 |
| 102 | fun | `resultStale` | 方位是否已退化（采集超过 5 分钟；历史包解算只应参考时间）。 |
| 108 | fun | `resultAgeText` | 人类可读的采集时距：「12 分钟前 / 3.2 小时前 / 4.1 天前」。 |
| 119 | fun | `lockNeedleToResult` | — |
| 137 | fun | `unlockNeedle` | — |
| 147 | class | `NorthCaptureMark` | 拍摄时刻的姿态书签（相对方位 + 当时积分间隙数）；解算结果只能与对应包绑定。 |
| 156 | fun | `beginNorthTrackingForCapture` | 按下快门时开始/继续连续跟踪姿态，并在拍摄时刻记书签。 不能等到解算完成才 lock：那时用户可能已把手机放平/转动，lock 会把当前姿态当成拍摄姿态。 |
| 177 | fun | `activateNorthForResult` | 把解算出的“拍摄姿态真北”换算到当前手机姿态并开启 60 s 北向指示。 必须存在同一包的拍摄书签且陀螺从拍摄到当前无间隙；否则返回 false，绝不拿拍摄方位冒充当前方位。 |
| 198 | fun | `trackedCurrentAzimuth` | 当前姿态真北（用于“去守北”带过去），无法连续换算时返回 NaN。 |
| 250 | class | `SolveOutcome` | 一次 solveBundle 的产出（当前站点结果 / 错误 / 参考 GNSS 结果）。 |
| 307 | fun | `evalStarVertical` | — |
| 376 | fun | `writeStarVertical` | — |
| 447 | fun | `onCreate` | — |
| 1028 | fun | `onSurfaceTextureAvailable` | — |
| 1035 | fun | `onSurfaceTextureSizeChanged` | — |
| 1036 | fun | `onSurfaceTextureDestroyed` | — |
| 1037 | fun | `onSurfaceTextureUpdated` | — |
| 1041 | fun | `onResume` | ------------------------------------------------------------------ 生命周期 |
| 1049 | fun | `onPause` | — |
| 1057 | fun | `onStop` | — |
| 1062 | fun | `onDestroy` | — |
| 1072 | fun | `registerSensors` | ------------------------------------------------------------------ 传感器 |
| 1086 | fun | `onSensorChanged` | — |
| 1156 | fun | `onAccuracyChanged` | — |
| 1160 | fun | `onPress` | ------------------------------------------------------------------ 交互 |
| 1164 | fun | `openCapturePage` | — |
| 1175 | fun | `bundleDir` | — |
| 1177 | fun | `refreshBundles` | — |
| 1184 | fun | `solveLatestBundle` | — |
| 1195 | fun | `solveBundle` | 解算一个采集包；onDone 在成功/失败时都会回调。 |
| 1221 | fun | `frameUtc` | 新包的 utcMs 已含曝光中点与 NTP 修正（utcCorrected）；旧包回退到墙钟+钟差。 |
| 1238 | fun | `upFor` | — |
| 1486 | fun | `solveSelectedBundles` | — |
| 1546 | fun | `exportJointReport` | — |
| 1569 | fun | `calibSummaryText` | ------------------------------------------------------------------ 标定 |
| 1576 | fun | `gyroBiasText` | 陀螺零偏（rad/s 存储，显示成 °/s）。 |
| 1585 | fun | `accelBiasText` | — |
| 1594 | fun | `startSixFace` | 六面法加速度零偏：每面 **6 s 倒数**（留出翻手机的时间）+ **15 s 采集**，共 6 面。 单面平放无法分离零偏与重力，必须多面。 |
| 1671 | fun | `continueSixFace` | 用户确认后进入下一面。 |
| 1699 | fun | `syncGnssTime` | GNSS 对时：直接读卫星时刻（location.time 为 UTC 毫秒），**不需要网络**。 干扰/欺骗防护： - 龄期 >5 s → 视为无星或过旧，不采用； - 精度 >100 m → 视为信号差/受干扰，不采用； - 与系统钟差 >1 天 → 时刻异常，不采用； - 若已有 NTP 结果且两者相差 >5 s → 疑似干扰，不采用。 |
| 1734 | fun | `applyGnssTimeTrust` | 通过安全闸的 GNSS 时间样本写入：按单调时钟外推到当前真实 UTC，基础不确定度 ±(100+龄期×20) ms。 |
| 1754 | fun | `applyManualClockSync` | 手动对时：用户明确输入的 UTC（YYYY-MM-DD HH:mm:ss），只保存本 App 偏移，不改系统时间；基础不确定度按 ±750 ms 计。 |
| 1772 | fun | `recordClockSync` | 把本次钟差写入 ClockMonitor 持久化，供完整采集页 (FieldScreen) 的曝光中点 UTC 使用。 |
| 1783 | fun | `syncNtp` | 对时一次；成功后顺便标记两体拟合的参考时间可信。 |
| 1813 | fun | `runTwoBodyFit` | — |
| 1859 | fun | `writeTwoBodyExtrinsic` | 只在用户确认参考时间已校准后调用。 |
| 1895 | fun | `startImuCalib` | — |
| 1925 | fun | `manifestNote` | 读 zip 里的 session.json note（不解压整包；带 mtime 缓存），用于自动筛选 cal- 点阵内参包。 |
| 1940 | fun | `isIntrinsicCalibZip` | cal- 前缀包含点阵内参、垂线/点阵板外参；内参列表只收真正的点阵内参包。 |
| 1946 | fun | `runExtrinsicOn` | — |
| 1989 | fun | `runIntrinsicOn` | — |
| 2039 | fun | `applyExtrinsicConfig` | 写入外参配置（外部+私有），并使旧星垂失效；forced=二次确认后写入。 |
| 2053 | fun | `confirmPendingExtrinsic` | — |
| 2061 | fun | `cancelPendingExtrinsic` | — |
| 2070 | fun | `logText` | 最近日志（供设置页弹窗查看）。 |
| 2073 | fun | `exportDiagLog` | 导出日志到外部目录，返回路径。 |
| 2087 | fun | `hubStatuses` | 上游 0.9.139 StatusContent 模板的数据快照。 |
| 2130 | fun | `openStarPreview` | — |
| 2134 | fun | `fillLocationFromSystem` | — |
| 2150 | fun | `saveCaptureParams` | 保存当前选择的采集曝光/ISO（跨页面、重启保持）。 |
| 2164 | fun | `headingElevationDeg` | 拍摄姿态：设备 +Y（机头）与水平面的夹角（度）。 水平持机 ≈ 0°；竖直举机对着太阳/月亮时 +Y 接近天顶 → 60°–90°。 机头方位 = 设备 +Y 在地面上的投影的方位；投影越短，对倾角越敏感、越不可靠。 |
| 2172 | fun | `syncSnapshotContext` | 把当前站点与 NTP 钟差同步给采集控制器（写入采集包的 solve_snapshot）。 |
| 2181 | fun | `applySite` | 切换当前站点（手动输入 / 常用站点列表）；同步解算快照上下文。 |
| 2191 | fun | `addSite` | 手动添加一个常用站点（也用于"保存当前为站点"）。 |
| 2203 | fun | `deleteSite` | — |
| 2209 | fun | `importSites` | 从文件文本导入常用站点（逐行 "名称,纬度,经度" 或 JSON；重复项跳过）。 |

### `harness/GyroHarnessSession.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `HarnessParams` | 台架参数（可在界面上改）。 |
| 40 | class | `HarnessPhase` | — |
| 43 | class | `SettleResult` | 一次结算的结果（也就是本次"测量"的输出）。 |
| 77 | fun | `verdict` | — |
| 93 | class | `HarnessSnapshot` | 供 UI 每帧读取的一致快照。 |
| 123 | class | `RawRow` | 一条原始传感器样本（kind: 'g' 陀螺 / 'a' 加速度 / 'm' 磁场）。 |
| 126 | class | `StateRow` | 20 Hz 派生状态，便于直接画曲线。 |
| 135 | class | `HarnessRunData` | 一次运行的完整数据（写盘用）。 |
| 163 | class | `GyroHarnessSession` | 陀螺台架会话：**纯 Kotlin、无 Android 依赖**，可直接单测。 数据流： 1. 传感器线程把三个传感器的样本喂进来（时间戳用 `SensorEvent.timestamp`，纳秒、BOOTTIME）； 2. 按下按钮时，用当时的**加速度计 + 磁力计**求一次绝对姿态 `R0`（等于"由我指定的真北基准"）， 并在 `R0` 上施加"模拟磁偏角"注入； 3. 之后只用陀螺积分：`R(t) = R0 · Δ(t)`，`Δ |
| 171 | class | `VecSample` | ---- 传感器最新值 ---- |
| 172 | class | `GyroSample` | — |
| 220 | fun | `onGyro` | ------------------------------------------------------------------ 输入 |
| 233 | fun | `onAccel` | — |
| 246 | fun | `onMag` | — |
| 268 | fun | `press` | 按下快门：冻结基准并开始积分。 返回 false 表示条件不足（缺传感器 / 磁场退化 / 已经在积分中）。 |
| 335 | fun | `settleNow` | 手动结算（不满足放平条件也结算，结果标记 interrupted）。 |
| 342 | fun | `reset` | — |
| 356 | fun | `takeRun` | 取走本次运行数据（写盘用）；取走后清空，避免重复写。 |
| 364 | fun | `buildRunDataLocked` | — |
| 382 | fun | `snapshot` | ------------------------------------------------------------------ 快照 |
| 442 | fun | `lastGyroNsLocked` | ------------------------------------------------------------------ 内部 |
| 444 | fun | `displayRLocked` | — |
| 452 | fun | `integrateLocked` | — |
| 481 | fun | `tiltCorrectLocked` | 用加速度计把姿态的"上"拉回来（互补滤波，一阶小量）。 |
| 502 | fun | `sampleStateLocked` | — |
| 527 | fun | `checkGatesLocked` | — |
| 545 | fun | `settleLocked` | — |
| 622 | fun | `meanBiasLocked` | — |
| 634 | fun | `sdOf` | — |
| 647 | fun | `norm` | — |
| 649 | fun | `normalizeOrZero` | — |
| 654 | class | `RateMeter` | — |
| 656 | fun | `record` | — |
| 660 | fun | `hz` | — |

### `harness/GyroNorth.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 35 | object | `GyroNorth` | 双位置陀螺寻北（GYRO_NORTH）的纯算法层。 **原理**：静止时 `ω = b + Ω_body`，三个方程四个未知数（三个偏置 + 方位），单历元欠定。 换一个朝向再测一次，把两次数值直接相减——偏置 b 在设备系里是同一组数，直接消掉： ``` ω₁ − ω₂ = (I − G)·Ω₁ G = 两朝向之间的机体旋转 g = M₁ᵀ(ω₁ − ω₂) （换到位置 1 的 level 系） h = (I − R₂ₓ₂(β))⁻¹ |
| 41 | class | `Window` | 一个静止窗口的观测量。omega 单位 rad/s（设备系），up 为归一化的"上"。 |
| 51 | class | `Result` | — |
| 78 | fun | `dot` | ------------------------------------------------------------------ 向量工具 |
| 80 | fun | `cross` | — |
| 86 | fun | `norm` | — |
| 88 | fun | `unit` | — |
| 93 | fun | `scale` | — |
| 95 | fun | `sub` | — |
| 101 | fun | `levelMatrix` | 由"上"构造 level→device 旋转矩阵：列向量 = level 轴在设备系中的坐标。 `Xl` = 机头(+Y) 在水平面上的投影；`Yl` = up × Xl；`U` = up。 |
| 116 | fun | `transposeTimes` | Mᵀ v。 |
| 129 | fun | `solve` | 只用到它的符号；量值只用于一致性检查。 |
| 218 | fun | `meanSigma` | 每轴窗口均值噪声（rad/s）。 |
| 228 | fun | `wrap180` | — |

### `harness/GyroNorthSession.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `GyroNorthSession` | GYRO_NORTH 会话：两次静置测量 + 一次翻转，解出真北方位。 流程（两个动作）： ``` 点「开始」 → 位置1：静置 20 s（丢弃）→ 平均 30 s 提示「转到垂直的另一条边」→ 用户转动 → 点「放好了」 → 位置2：静置 20 s（丢弃）→ 平均 30 s → 解算 ``` 静置段必须丢弃：数据实测"刚碰过手机"的头 15 s 会有 30–100 °/h 的假读数。 |
| 23 | class | `Params` | — |
| 35 | class | `Phase` | — |
| 37 | class | `Snapshot` | — |
| 59 | class | `Acc` | 累计 |
| 67 | fun | `addGyro` | — |
| 77 | fun | `addAccel` | — |
| 85 | fun | `addMag` | — |
| 92 | fun | `reset` | — |
| 97 | fun | `window` | — |
| 115 | fun | `tiltDeg` | — |
| 123 | fun | `maxSigma` | — |
| 134 | fun | `moving` | — |
| 156 | class | `Debug` | 解算的完整输入，写盘用。 |
| 163 | fun | `debug` | — |
| 176 | fun | `onGyro` | ------------------------------------------------------------------ 输入 |
| 197 | fun | `onMag` | — |
| 205 | fun | `onAccel` | — |
| 215 | fun | `start` | ------------------------------------------------------------------ 控制 |
| 238 | fun | `confirmPosition2` | 用户说"已经转到第二个位置并放好"。 |
| 250 | fun | `reset` | — |
| 267 | fun | `snapshot` | ------------------------------------------------------------------ 快照 |
| 303 | fun | `tick` | ------------------------------------------------------------------ 内部 |
| 331 | fun | `finish` | — |
| 383 | fun | `fail` | — |
| 388 | fun | `integrate` | — |
| 403 | fun | `rateHz` | — |
| 411 | fun | `identity` | ------------------------------------------------------------------ 小线代 |
| 417 | fun | `mul` | — |
| 425 | fun | `mulT` | — |
| 433 | fun | `apply` | — |
| 439 | fun | `transposeTimes` | — |
| 445 | fun | `expSO3` | — |

### `harness/HarnessLog.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | object | `HarnessLog` | 台架数据落盘：每次运行一个目录 ``` harness/<runId>/raw.csv 原始陀螺/加速度/磁场（t_ns 升序，纳秒 BOOTTIME） harness/<runId>/state.csv 20 Hz 派生状态（陀螺方位 vs 罗盘方位 vs 两个倾角） harness/<runId>/meta.json 基准、参数、结算指标、设备信息 harness/<runId>/summary.txt 人读摘要 ``` 用 `ad |
| 25 | fun | `write` | — |
| 126 | fun | `fmt` | — |
| 129 | fun | `q` | — |

### `harness/HarnessMath.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | object | `HMat` | 陀螺台架用的最小线代：3×3 行主序旋转矩阵 + SO(3) 指数映射。 **约定（与 Android `SensorManager.getRotationMatrix` 一致） - `R` 是 device→world，world = ENU（X 东、Y 北、Z 上）； - `R` 的三行分别是：第 0 行 = 东轴在设备系中的坐标，第 1 行 = 北轴，第 2 行 = 天顶； - 所以 **北在设备系 = R[1]**，**上在设备 |
| 24 | fun | `identity` | — |
| 31 | fun | `skew` | 反对称矩阵 [w]×（标准右手约定）。 |
| 41 | fun | `expSO3` | Rodrigues 公式：exp([w]×·dt)。 `w` 是角速度（rad/s），`dt` 是秒。小角度时退回一阶近似，避免除零。 |
| 67 | fun | `mul` | — |
| 80 | fun | `attitudeFromAccelMag` | 由重力（比力）与磁场求 device→world（ENU）。 算法等价于 `SensorManager.getRotationMatrix`：东 = normalize(m × a)，北 = a × 东，上 = a。 退化（无加速度 / 磁场与重力平行）返回 null。 |
| 114 | fun | `attitudeFromUp` | 只用重力构造 device->world（ENU），方位零点是任意的。 用途：无磁参考的闭环测试——把基准方位定义成 0，手持走一圈再放回原位， 结算读到的方位角就是陀螺的累积误差，全程不碰磁力计。 |
| 148 | fun | `yawWorld` | — |
| 164 | fun | `azimuthDeg` | 设备某轴在世界系中的方位角（0=北，顺时针增，[0,360)）。 默认轴 = 机身 +Y（机头 / 屏幕上方向）。 |
| 176 | fun | `northScreenDeg` | 北相对"屏幕上方"（设备 +Y）的屏幕角，顺时针为正，范围 (−180,180]。 手机屏幕朝上摊平时，这个角就是"北在屏幕上指向几点钟"。 |
| 184 | fun | `tiltDeg` | 设备 +Z（屏幕法线）与天顶的夹角（度）；屏幕朝上平放时 ≈ 0。 |
| 190 | fun | `tiltFromAccelDeg` | 由加速度计单独求倾角（绝对、无漂移）：up = +a（Android 比力约定）。 |
| 197 | fun | `wrap180` | 折到 (−180,180]。 |

### `harness/HoldSession.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `HoldSession` | 守北（HOLD）会话：锁定一个方位，之后**连续**保持它。 用途：星图解算给出真北后，用户从三脚架上取下手机、手持走动， 屏幕上要一直有一个指向锁定方位的指针。这里不碰磁力计—— 姿态只用「重力钉住倾角 + 陀螺积分方位」，与 §166/§167 的实测一致。 误差预算（本机实测）：每圈 0.4–0.5°，静置 70 s 约 0.07°（偏置 ~3.6 °/h）。 纯 Kotlin，无 Android 依赖，可直接单测。 |
| 21 | class | `Phase` | — |
| 23 | class | `Params` | — |
| 39 | class | `Snapshot` | — |
| 74 | class | `Result` | — |
| 88 | class | `VecSample` | — |
| 120 | class | `Rate` | — |
| 126 | fun | `add` | — |
| 135 | fun | `hz` | — |
| 137 | fun | `reset` | — |
| 147 | fun | `onGyro` | ------------------------------------------------------------------ 输入 |
| 157 | fun | `onAccel` | — |
| 171 | fun | `onMag` | — |
| 185 | fun | `onSystemAzimuth` | 系统融合后的机头方位（TYPE_ROTATION_VECTOR，已校准）。 原始磁力计未做硬/软磁校准，航向可能偏几十甚至上百十度（实测与系统罗盘差 178°）； 红针"磁北"用系统融合值才和手机自带罗盘一致。 |
| 196 | fun | `lock` | 锁定当前方位。要求：已静止 [Params.stillGateMs]，且有重力数据。 |
| 237 | fun | `reanchor` | 重锚：把"现在指的方向"重新认定为锁定方位（用户需自己对准）。 |
| 252 | fun | `finish` | 结束本次守北，产出结果。 |
| 278 | fun | `reset` | — |
| 302 | fun | `trackAzimuthDeg` | 当前跟踪帧内设备 +Y 轴的相对方位（度，零点任意）；未跟踪返回 NaN。拍摄时刻记书签用。 |
| 310 | fun | `integrationGaps` | 已发生的陀螺积分间隙数；书签前后数量不同说明跟踪中断过，不能用于姿态换算。 |
| 319 | fun | `declareNorthAtMark` | 把“某次拍摄时刻的真北方位 + 当时相对方位书签”绑定到当前连续跟踪帧。 之后 [snapshot] 的北针/机头真北自动包含从拍摄时刻到现在的转动（放平、转身等）。 旧做法是在解算完成时重新 lock()：它把当前姿态当成拍摄姿态，若用户拍后放平/转动， 北针会固定偏向拍摄时的机头方位，可能错几十度。 |
| 332 | fun | `takeRaw` | — |
| 336 | fun | `currentR` | ------------------------------------------------------------------ 解算 |
| 341 | fun | `integrateLocked` | — |
| 361 | fun | `tiltCorrectLocked` | 用重力把姿态的"上"拉回来；只修倾角，不动方位。 |
| 382 | fun | `snapshot` | ------------------------------------------------------------------ 快照 |
| 454 | fun | `needleDeg` | 守北时"北针该指向屏幕的哪个角度"。逻辑封装在这里，UI 只画。 |
| 460 | fun | `trueAzimuthDeg` | 若已声明真北方位，当前机头的真北方位 = 声明值 + 偏差。 |
| 470 | fun | `unusedMaxGuard` | — |

### `harness/MoonFix.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 50 | object | `MoonFix` | **月亮定北 + 盲对时**：一帧月面 → 真北 + UTC。 与星图法同构，但用的是"月心方向 + 天顶"两矢量定姿： ``` 月面圆拟合（fitDisk） → 月心在相机系的方向 天顶（标定后的加速度） → 相机系的"上" 月面质量门控（MoonQuality） → 拒绝薄云/遮挡/贴边/过曝 高度角 → 反查时刻（扫描+细化） → UTC 月心+天顶 两矢量 → 相机姿态 → 真北 ``` 为什么必须有专用路径：月亮是**延展天体 |
| 52 | class | `Result` | — |
| 80 | fun | `solve` | 只含 active 外参 + 加速度零偏 + AccelMap，**不叠星垂**（星垂只属星光分支）；测试也可传标定后的天顶。 |
| 136 | fun | `predAlt` | 反查时刻：粗扫 ±10 h（2 min 步长），再细化（1 s + 0.05 s） |
| 146 | class | `Cand` | 升/落分支选择（2026-12-20 修复，与 SunFix 同款问题）： 旧实现在 ±10h 里直接取全局最小残差的粗网格点；月升/月落两个候选都在窗口内时， 粗网格残差的微小差别就可能选到离设备钟 10h 的另一个分支。 现在：±12h 粗扫找全部局部极小 → 各自细化 → 在 ±3h 内的候选里选离设备钟最近的。 |
| 147 | fun | `refine` | — |
| 208 | fun | `frame` | 两矢量定姿：相机系 → ENU |
| 234 | fun | `mv` | — |
| 295 | fun | `diskRatio` | 月亮是否在画面里（给 UI 提示用）：返回半径/期望半径比，None 表示没检测到。 |
| 303 | fun | `unused` | — |

### `harness/StarCaptureActivity.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 36 | class | `StarCaptureActivity` | **完整采集页**：只挂采集页本身（[FieldScreen]），不再打开原版 App 的整套界面。 之前这里 `setContent { StarPosApp() }`，等于把原版 App 的五个 Tab（首页/采集/会话/结果/设置） 全搬进来——"移植性验证"就成了"整包搬家"。现在只复用采集页，并在左上角加返回。 |
| 37 | fun | `onCreate` | — |
| 69 | fun | `BackChip` | — |

### `harness/StarFix.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 28 | object | `StarFix` | 单帧星图解算 → **真北 + 盲对时**。 这是把"星图 → 真北+时间"接进 App 的那一层，只做纯计算（不碰相机/UI）： ``` 一帧亮度图 + 相机内参 + 星表索引 + 标定后的相机系天顶 → 星点检测 → 星图识别（相机→ICRS）→ 岁差转 TOD → SolveChain → 真北方位 + UTC ``` 精度（实测）：姿态 0.02–0.03° → 方位 ±0.03°、时间几十秒（受加速度计天顶残差限制）。 |
| 30 | class | `Result` | — |
| 58 | fun | `solve` | — |

### `harness/StarVerticalFit.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 37 | object | `StarVerticalFit` | **固定外参、重拟星垂**。 星垂在 `StarVertical.correctUp` 里的作用是设备系小旋转 `dt`： ``` E = M_ext · M_dev up_dev = E⁻¹·up_cam ; up_dev' = up_dev + dt×up_dev ; up_cam' = E·up_dev' ``` 等价于把**相机系天顶**绕 `e = E·dt` 转了一下：`up' ≈ up + e×up`。 天体高度对天顶旋转 |
| 39 | class | `Obs` | — |
| 51 | class | `Result` | — |
| 66 | fun | `toJson` | 序列化；带 `extrinsicFingerprint` 时写入 `extrinsic_fingerprint`， 供载入端校验"这份星垂是否仍配套当前外参"。 |
| 73 | fun | `scan` | 从采集包里提取观测（每个包取最能解出姿态的一帧）。 |
| 86 | fun | `scanFiles` | 按指定文件列表提取观测。 |
| 145 | fun | `fit` | 联合最小二乘：e（3）+ δt（1）。 |
| 186 | fun | `modelAlt` | — |
| 193 | fun | `solveLeastSquares` | ---- 线性代数 ---- |
| 219 | fun | `extrinsicMatrix` | — |
| 236 | fun | `matMul` | — |
| 239 | fun | `transpose` | — |
| 242 | fun | `matVec` | — |
| 248 | fun | `cross` | — |

### `harness/StarZenithFit.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 40 | object | `StarZenithFit` | 星图天顶法星垂拟合（移植自 star-positioning `StarVerticalTool.fit`，含 2026-12-21 ICRS→TOD 修复）。 观测：每帧「重力天顶 upGravity（相机系，未加星垂）」与「星图天顶 upStar（相机系）」配对； 未知量：设备系小旋转 dt（星垂）；目标是 dt 修正后的重力天顶与星图天顶夹角平方均值最小。 **2026-12-21 修复的坐标系 bug（star-position |
| 42 | class | `Point` | — |
| 51 | class | `Result` | — |
| 64 | fun | `toStarVertical` | — |
| 71 | fun | `summary` | — |
| 84 | fun | `starZenithInCam` | 星图天顶 → 相机系（正确版）：rotTod = P_icrsToTod(jdTt) · rotationIcrs；upStar = unit(rotTodᵀ · upTod)。 |
| 90 | fun | `safetyReasons` | 自动写入安全闸（与 star-positioning 保持一致）：空列表才通过。 |
| 105 | fun | `scanFiles` | 从星光采集包提取「重力天顶 vs 星图天顶」配对点。 每包取可信 GNSS 真值（仅用于把星图天顶转到当地天顶），逐帧星图识别，匹配 ≥4 颗星的帧入样。 |
| 176 | fun | `fit` | 以当前星垂与零为初值做坐标下降，最小化星图天顶夹角 RMS。 |
| 183 | fun | `cost` | — |

### `harness/SunFix.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 32 | object | `SunFix` | **太阳定北 + 盲对时**：一帧日面 → 真北 + UTC。 与 [MoonFix] 同构（单天体高度 + 天顶两矢量定姿），区别在： - 星历用 `EphemerisProvider.sunApparentTopocentric`（DE440s 时含光行时、WGS84 站心视差、 周年光行差并统一到 TOD；无 DE 时回退 Meeus 地心 TOD），视半径用 `SUN_RADIUS_KM / distance`； - 高度两边都 |
| 34 | class | `Result` | — |
| 62 | fun | `solve` | 只含 active 外参 + 加速度零偏 + AccelMap，**不叠星垂**（星垂只属星光分支）；测试也可传标定后的天顶。 |
| 115 | fun | `eph` | — |
| 118 | fun | `predAlt` | — |
| 128 | class | `Cand` | 反查时刻：太阳高度角在正午两侧对称（上午/下午各有一个同高时刻）。 2026-12-20 修复：旧实现只在 approx±3h 里取"残差最小"的粗网格点；当上午/下午候选都落在 ±3h 内时， 1 分钟网格的微小残差差就会让它选到离设备钟 2h+ 的下午解（103913 包选了 05:17Z 而不是 02:32Z）。 现在：全 ±12h 粗扫找所有局部极小 → 各自细化 → 在 ±3h 内的候选里选离设备钟最近的； ±3h 内没有候选 |
| 129 | fun | `refine` | — |
| 188 | fun | `frame` | — |
| 208 | fun | `mv` | — |
| 269 | fun | `matchedFilterSpot` | **匹配滤波（top-hat）日面检测**：用期望半径做"内圆均值 − 外环均值"。 对低对比小目标（ND 滤镜下日面/天空只有 1.5–3 倍）比峰值法可靠得多。 |
| 290 | fun | `boxSum` | — |
| 298 | fun | `area` | — |
| 369 | fun | `peakSpot` | 峰值法找日面：从最亮点出发，收集 > 峰值×0.55 的连通像素（4 邻域）， 返回 (质心 x, 质心 y, 等效半径, 峰值)。ND 滤镜下日面只有几 px，这个最稳。 |
| 438 | class | `FittedSpot` | 峰值法拟合结果。 |

### `harness/TwoBodyCalib.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 27 | object | `TwoBodyCalib` | **两体天顶拟合**：用日月的高度角残差反推"天顶方向偏差"。 观测：每个日月包解出一条 (方位 az, 高度残差 δalt = 实测 − 模型)。 若天顶在设备系里偏了一个小角度 (a, b)（东/北分量），则高度残差随方位呈： δalt ≈ a·cos(az) + b·sin(az) 用多个方位不同的观测做线性最小二乘，解出 (a, b)，再转成 `ExtrinsicConfig` 的小旋转（作用在"相机系天顶方向"上）。 与手眼标 |
| 30 | class | `Obs` | 一条观测。 |
| 41 | class | `Result` | — |
| 55 | fun | `toExtrinsic` | 转成 ExtrinsicConfig（作用在相机系天顶上的小旋转，弧度）。 |
| 75 | fun | `composeOnto` | 把拟合出的**残余**倾角增量和到现有外参上：`M_new = M_delta · M_old`。 两体拟合吃的是「套用现有外参之后」的日月高度残差（残余小 = 现有外参已接近最优）， 所以不能把残余当成完整外参去覆盖原文件（那是旧写盘逻辑的错误）。 `old == null`（此前未标定）时残余即全部修正。 |
| 98 | fun | `fit` | 线性最小二乘解 (a, b)。 方程：a·cos(az_i) + b·sin(az_i) = δalt_i |
| 159 | fun | `directionDeg` | 天顶偏差方向（度，自北向东）。 |

### `harness/TwoBodyFit.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 26 | object | `TwoBodyFit` | **两体天顶拟合的观测提取**：只测「天体视高度」，**不反解时间**。 之前的坑：`SunFix/MoonFix.altResidDeg` 是"反解时间之后"的残差，恒等于 0， 不能用于天顶拟合。这里用**参考时刻**（GNSS/设备钟）算模型高度， 残差 = 实测 − 模型，才包含天顶偏差。 |
| 28 | class | `Sample` | — |
| 45 | fun | `scan` | 从一批日月采集包里提取观测。 设备钟有偏差时会同时污染模型高度（≈0.25°/min）， 有 GNSS/NTP 真值时请传真值。 |
| 57 | fun | `scanFiles` | — |
| 115 | fun | `toObs` | 把观测转成拟合输入。 |

### `ui/AimStars.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | object | `AimStars` | 对准辅助：按相机视场 + 光污染等级粗估"肉眼可见星数"。 模型：全天星等累积 N(<m) ≈ 10^(0.45m+1.0)，半球取 1/2；视场立体角 ≈ hFov×vFov（rad²）； 只统计地平线以上部分（按俯仰与竖直视场比例）。 这是给现场找星的量级参考，不是测光结果。 |
| 15 | fun | `limitingMag` | — |
| 28 | fun | `visibleStars` | 返回可见星数；俯仰完全在地平线下时返回 0。 |

### `ui/App.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 39 | class | `AppTab` | — |
| 48 | fun | `StarPosApp` | — |
| 130 | fun | `SelfCheckScreen` | — |
| 313 | fun | `CardTitle` | — |
| 318 | fun | `ClockCard` | — |
| 349 | fun | `ResultCard` | — |
| 406 | fun | `GuidanceCard` | — |
| 422 | fun | `DiagnosticsCard` | — |
| 443 | fun | `BudgetCard` | — |
| 460 | fun | `reasonCn` | — |
| 473 | fun | `guidanceCn` | — |

### `ui/BiasCalibrationScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 71 | fun | `BiasCalibrationDialog` | — |
| 84 | fun | `BiasCalibrationScreen` | — |

### `ui/CalibrationPatternExport.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | object | `CalibrationPatternExport` | 内参点阵图（A4 9×13、20 mm 间距，9 列 13 行共 117 点）的导出/打开打印。 资产与 star-positioning/calibration-pattern 源文件一致（PDF 2 页：第 1 页纯点阵可打印，第 2 页说明；PNG 300 dpi）。 |
| 25 | fun | `mime` | — |
| 28 | fun | `export` | 导出到「下载/StarPosition」（API29+）；旧系统写入应用外部目录并交给分享/打开选择器。 |
| 56 | fun | `openForPrint` | 直接把点阵 PDF 交给系统打开/打印应用（PDF）或图片查看器；失败则分享。 |
| 63 | fun | `copyToShareDir` | — |
| 70 | fun | `openOrShare` | — |

### `ui/CalibScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 37 | fun | `CalibScreen` | — |
| 350 | fun | `SingleBundleList` | — |
| 384 | fun | `MultiBundleList` | — |
| 418 | fun | `Btn` | — |

### `ui/CleanupScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 28 | fun | `CleanupScreen` | — |
| 43 | fun | `reload` | — |

### `ui/ExposurePresets.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 10 | class | `ExposurePreset` | 曝光/ISO 预设：现场按任务一键套用；支持导入/导出 JSON。 |
| 41 | object | `ExposurePresets` | — |
| 52 | fun | `load` | — |
| 58 | fun | `save` | — |
| 63 | fun | `toJson` | — |
| 79 | fun | `fromJson` | — |

### `ui/FieldScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 72 | fun | `FieldScreen` | — |
| 118 | fun | `isoUpperFromState` | 采集链路实际把 ISO 夹在 SENSOR_INFO_SENSITIVITY_RANGE 上限（本机 3188；state.maxIso 101984 是预览 boost 后的上限） |
| 119 | fun | `extrCalibIso` | — |
| 120 | fun | `enterExtrinsicCalibUi` | — |
| 128 | fun | `enterIntrinsicCalibUi` | — |
| 134 | fun | `enterNonStarCalibUi` | — |
| 635 | fun | `onSurfaceTextureAvailable` | — |
| 640 | fun | `onSurfaceTextureSizeChanged` | — |
| 641 | fun | `onSurfaceTextureUpdated` | — |
| 647 | fun | `onSurfaceTextureDestroyed` | — |
| 671 | fun | `rotNorm` | 标记坐标：位图已按传感器朝向旋转，标记要跟着转 |
| 1650 | fun | `fieldPermissionsGranted` | — |
| 1651 | fun | `ok` | — |
| 1657 | fun | `openAppSettings` | — |
| 1665 | fun | `copyTo` | — |
| 1673 | fun | `PreviewTuningDialog` | — |
| 1769 | fun | `CalibEntry` | — |
| 1785 | fun | `exportCalibrationPattern` | 把内置点阵图案导出到「下载/StarPosition」（API29+）或应用外部目录并分享。 |

### `ui/HarnessScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 52 | fun | `HarnessScreen` | — |
| 207 | fun | `Dial` | ---------------------------------------------------------------------- 方向盘 |
| 219 | fun | `point` | — |
| 311 | fun | `LevelBubble` | ---------------------------------------------------------------------- 水准泡 |
| 342 | fun | `Metrics` | ---------------------------------------------------------------------- 数值 |
| 388 | fun | `HintCard` | ---------------------------------------------------------------------- 提示 |
| 431 | fun | `ParamsDialog` | ---------------------------------------------------------------------- 参数 |
| 496 | fun | `ChipRow` | — |

### `ui/HoldScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 41 | fun | `HoldScreen` | — |
| 294 | fun | `fmt` | — |
| 296 | fun | `fmtStable` | — |
| 299 | fun | `Stat` | — |
| 307 | fun | `ActionButton` | — |
| 326 | fun | `HoldDial` | — |
| 392 | fun | `Divider` | — |
| 409 | fun | `HoldHint` | — |

### `ui/HomeHubScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 44 | fun | `HomeHubScreen` | — |
| 183 | fun | `HubButton` | — |
| 205 | fun | `HubDialog` | — |
| 236 | fun | `HubLine` | — |

### `ui/HomeScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 54 | class | `HomePanel` | 首页底部的 4 个可展开标签。 |
| 66 | fun | `HomeScreen` | — |
| 258 | fun | `HomeTagRow` | — |
| 307 | class | `ImuCounter` | — |
| 312 | fun | `reset` | — |
| 315 | class | `ImuLive` | — |
| 319 | fun | `rememberImuLive` | — |
| 330 | fun | `onSensorChanged` | — |
| 343 | fun | `onAccuracyChanged` | — |
| 368 | fun | `PoweredByDshBadge` | — |
| 387 | fun | `PrincipleContent` | ==================== 原理说明 ==================== |
| 532 | class | `Term` | — |
| 584 | fun | `TermRow` | — |
| 595 | fun | `UsageContent` | ==================== 使用说明 ==================== |
| 691 | fun | `UsageStep` | — |
| 708 | fun | `StatusContent` | ==================== 状态聚合 ==================== |
| 801 | fun | `StatusRow` | — |
| 814 | fun | `SmallAction` | — |
| 828 | fun | `AboutContent` | ==================== 关于 ==================== |
| 861 | fun | `ContentSection` | ==================== 通用小组件 ==================== |
| 872 | fun | `FormulaLine` | — |
| 883 | fun | `batteryPercent` | — |
| 888 | fun | `formatBytes` | — |

### `ui/Kit.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 42 | fun | `SectionCard` | — |
| 115 | fun | `BottomNavBar` | — |
| 155 | fun | `CompassDial` | — |
| 205 | fun | `AppLogo` | — |

### `ui/LogBrowserScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 29 | fun | `LogBrowserScreen` | — |
| 32 | fun | `loadLines` | — |

### `ui/ModeNav.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 28 | fun | `ModeNav` | — |

### `ui/NorthScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 47 | fun | `NorthScreen` | — |
| 205 | fun | `DurationPicker` | — |
| 259 | fun | `PhaseCard` | ---------------------------------------------------------------------- 阶段 |
| 315 | fun | `ResultCard` | ---------------------------------------------------------------------- 结果 |
| 374 | fun | `MiniDial` | — |
| 419 | fun | `InstructionCard` | ---------------------------------------------------------------------- 说明 / 自检 |
| 441 | fun | `ChecksCard` | — |
| 519 | fun | `NorthHint` | — |

### `ui/PackageTypeFilter.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 32 | class | `PackageTypeOption` | 会话/解算页的数据包类型筛选：并列图标、可多重勾选。 |
| 45 | fun | `packageTypeLabel` | — |
| 48 | fun | `PackageTypeFilterRow` | — |

### `ui/PlumbCalibrationScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 68 | class | `PlumbFrameUi` | — |
| 78 | fun | `plumbPackages` | — |
| 94 | fun | `loadPlumbFrame` | — |
| 120 | fun | `PlumbCalibrationScreen` | — |
| 252 | fun | `toOffset` | — |

### `ui/PresetScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 32 | fun | `PresetScreen` | — |
| 51 | fun | `export` | — |

### `ui/ProfilesScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 47 | fun | `ProfilesScreen` | — |
| 60 | fun | `refresh` | — |

### `ui/ResultsScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 68 | fun | `ResultsScreen` | — |
| 126 | fun | `selectedFiles` | — |
| 128 | fun | `runSolve` | — |
| 595 | class | `Pkg` | — |
| 598 | fun | `CheckRow` | — |
| 606 | fun | `ErrorPlot` | — |
| 616 | fun | `eastOf` | — |
| 617 | fun | `northOf` | — |
| 649 | fun | `ellipsePath` | 椭圆（95% 实线，1σ 虚线风格用两段颜色近似） |
| 701 | fun | `niceScale` | — |
| 715 | fun | `formatCoord` | 坐标格式：十进制度 或 度分秒。 |
| 718 | fun | `one` | — |
| 731 | fun | `buildResultText` | 结果文本（复制/分享用）。 |
| 757 | fun | `buildResultJson` | — |

### `ui/SensorsScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 33 | fun | `SensorsScreen` | — |
| 185 | fun | `Reading` | — |
| 192 | fun | `quadrant` | — |
| 203 | fun | `magVerdict` | — |
| 213 | fun | `statusText` | — |

### `ui/SessionsScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 39 | fun | `SessionsScreen` | — |
| 200 | fun | `listSessions` | — |
| 206 | fun | `SessionRow` | — |
| 264 | fun | `SessionDetailDialog` | — |
| 304 | fun | `formatUtc` | — |
| 307 | fun | `shareZip` | — |
| 324 | fun | `exportZipToDownloads` | 导出 ZIP 到「下载/StarPosition」（不依赖分享面板）。 |

### `ui/SettingsHubScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 37 | fun | `SettingsHubScreen` | — |
| 276 | fun | `ToggleRow` | — |
| 324 | fun | `Divider` | — |

### `ui/SettingsScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 46 | fun | `SettingsScreen` | — |
| 282 | fun | `GroupTitle` | — |
| 293 | fun | `ToggleRow` | — |
| 313 | fun | `ActionRow` | — |
| 337 | fun | `InfoRow` | — |
| 347 | fun | `shareDiagLog` | — |
| 363 | fun | `ChoiceRow` | — |

### `ui/StarFixDialogs.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 56 | fun | `StatusChip` | — |
| 80 | fun | `NorthDial` | — |
| 152 | fun | `InfoDialog` | — |
| 178 | fun | `PreflightDialog` | — |
| 230 | fun | `GnssDialog` | — |
| 257 | fun | `CalibDialog` | — |
| 282 | fun | `SunConfirmDialog` | — |
| 327 | fun | `BundleSheet` | — |
| 505 | fun | `StationDialog` | — |
| 582 | fun | `darkField` | — |
| 593 | fun | `StarPreviewTuningDialog` | — |
| 626 | fun | `SiteAddDialog` | — |

### `ui/StarFixScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 51 | fun | `StarFixScreen` | — |
| 451 | fun | `rotNorm` | — |
| 973 | fun | `maxIsoOf` | 设备上限：控制器字段为 0 时，从 "34.7 μs – 1.00 s" 这类范围字符串里回退解析。 |
| 979 | fun | `maxExpMsOf` | — |
| 991 | fun | `exposureLabel` | — |
| 1004 | fun | `ChipRow` | — |
| 1039 | fun | `ActionBtn` | — |
| 1057 | fun | `ActionBtnSm` | — |
| 1070 | fun | `SiteMiniBtn` | — |
| 1082 | fun | `fmtUtcMinute` | UTC 时间显示：yyyy-MM-dd HH:mm:ss（UTC）。 |

### `ui/StatusPanel.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 51 | class | `HubStatusSnapshot` | 状态聚合所需数据快照（上游 0.9.139 StatusContent 模板的 harness 版）。 |
| 74 | class | `StatusImuCounter` | — |
| 79 | fun | `reset` | — |
| 82 | class | `StatusImuLive` | — |
| 86 | fun | `rememberStatusImuLive` | — |
| 97 | fun | `onSensorChanged` | — |
| 110 | fun | `onAccuracyChanged` | — |
| 134 | fun | `hubUtcFormat` | — |
| 139 | fun | `formatUtcMillis` | — |
| 142 | fun | `hubParseUtcMillis` | 手动对时输入：UTC YYYY-MM-DD HH:mm:ss；仅接受 2020..2100 范围内有效时间。 |
| 150 | fun | `StatusPanelContent` | — |
| 292 | fun | `HubStatusRow` | — |
| 305 | fun | `HubSmallAction` | — |
| 316 | fun | `hubBatteryPercent` | — |
| 321 | fun | `hubFormatBytes` | — |

### `ui/Storage.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | object | `Storage` | 会话存储统计 / 回收站 / 导出标记。只做本地文件操作，不联网。 |
| 14 | class | `Stats` | — |
| 25 | class | `Item` | — |
| 33 | fun | `root` | — |
| 36 | fun | `trashDir` | — |
| 38 | fun | `listZips` | — |
| 44 | fun | `listDirs` | — |
| 50 | fun | `trashItems` | — |
| 56 | fun | `stats` | — |
| 73 | fun | `kindOf` | — |
| 82 | fun | `kindText` | — |
| 91 | fun | `lensOf` | — |
| 93 | fun | `exportMarker` | — |
| 95 | fun | `isExported` | — |
| 97 | fun | `markExported` | — |
| 102 | fun | `deleteDir` | 删除原始帧目录（可重建/保留 ZIP 时用）。 |
| 105 | fun | `moveToTrash` | 移入回收站（ZIP，或整个原始目录）。 |
| 110 | fun | `nameFromTrash` | — |
| 112 | fun | `restore` | — |
| 118 | fun | `purgeOldTrash` | 清空超过 [days] 天的回收站条目（默认 7 天）。 |
| 130 | fun | `emptyTrash` | — |
| 139 | fun | `dirSize` | — |
| 142 | fun | `formatBytes` | — |
| 149 | fun | `formatDate` | — |

### `ui/Theme.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 31 | fun | `applyTheme` | 切换主题（全 App 统一）；colorAssist=用蓝/橙替代红绿语义色。 |
| 70 | fun | `HarnessMaterialTheme` | — |

### `ui/ZenithDiagramRenderer.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 35 | class | `ZenithLayout` | 天顶图渲染版式：标准页、全屏竖屏、全屏横屏（0.9.136）。 |
| 41 | class | `ZenithLayoutSpec` | — |
| 67 | object | `ZenithDiagramRenderer` | 天顶误差示意画布（0.9.135 星空底图版 → 0.9.136 全屏/横竖屏 + 网格平滑）。 星空图逻辑坐标固定 704×528（4:3），所有叠加（RA/Dec 网格/天顶/匹配星/右下放大窗） 在该逻辑坐标系中绘制，再矢量缩放到 STANDARD/FULL_PORTRAIT/FULL_LANDSCAPE 的星野矩形； 文字/网格随缩放重采样，全屏时星野占屏幕绝大部分。 网格投影采用自适应细分（按像面弦长/中点偏差递归）并在低空平 |
| 100 | fun | `spec` | — |
| 124 | fun | `p` | — |
| 141 | fun | `render` | — |
| 154 | fun | `drawHeader` | — |
| 173 | fun | `drawStarPanel` | ==================== 星空底图 + 投影叠加（逻辑坐标 704×528，由画布缩放） ==================== |
| 221 | fun | `apparentSmooth` | 平滑折射：地平线下将高度角钳在 0°（常数修正），避免 Bennett 公式在低空分支处跳变造成网格折线。 |
| 233 | fun | `projectSky` | — |
| 251 | fun | `drawProjectedCurve` | 自适应细分绘制一条投影曲线：按逻辑像面弦长/中点偏离不断二分， 边缘高曲率区域自动加密，中低曲率区域保持少量点，避免固定粗采样产生的波浪/折线。 |
| 262 | fun | `segment` | — |
| 318 | fun | `drawSkyGrid` | — |
| 322 | fun | `projSky` | — |
| 331 | fun | `projectDec` | — |
| 347 | fun | `projectRa` | — |
| 375 | fun | `drawGridLabel` | — |
| 389 | fun | `drawMatchedStars` | — |
| 407 | fun | `drawZenithOnImage` | — |
| 408 | fun | `projCam` | — |
| 424 | fun | `inside` | — |
| 425 | fun | `crossMarker` | — |
| 430 | fun | `diamondMarker` | — |
| 442 | fun | `drawTag` | — |
| 474 | fun | `drawOutside` | — |
| 504 | fun | `drawInset` | ==================== 图像右下：误差矢量放大（逻辑坐标） ==================== |
| 515 | fun | `projPx` | — |
| 568 | fun | `fmtComp` | — |
| 596 | fun | `drawArrowHead` | — |
| 614 | fun | `drawDataPanel` | ==================== 右侧简化数据面板（逻辑坐标 332×528，由画布缩放） ==================== |
| 623 | fun | `drawDataPanelLogical` | — |
| 670 | fun | `raHm` | — |
| 676 | fun | `decDm` | — |
| 684 | fun | `noteLines` | ==================== 页脚说明 ==================== |
| 692 | fun | `drawFooter` | — |
| 713 | fun | `wrapText` | — |
| 731 | fun | `loadStarBitmap` | ==================== 星空亮度底图 ==================== |

### `ui/ZenithDiagramScreen.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 96 | fun | `ZenithDiagramScreen` | — |
| 136 | fun | `onChange` | — |
| 491 | fun | `ZenithFullscreenViewer` | — |
| 585 | fun | `ViewerPill` | — |
| 598 | fun | `Context` | — |
| 604 | fun | `readSystemAutoRotate` | — |
| 608 | fun | `listZipFiles` | — |
| 612 | fun | `shortZenithName` | — |

## 测试 / 离线工具

### `AccelBiasCalibrationTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | class | `AccelBiasCalibrationTest` | 六位置零偏标定的合成数据测试。 |

### `AccelBiasValidateTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | class | `AccelBiasValidateTest` | 把手机六位置标定得到的零偏 (26.3, -20.0, 1.4) mg 应用到历史数据： 1) 11 组 HDR：两体天顶 vs IMU 天顶的夹角（标定前后）； 2) 留出集太阳包：高度残差（标定前后）。 |
| 28 | fun | `biasMps2` | — |
| 33 | fun | `projectRoot` | — |
| 42 | fun | `enu` | — |
| 48 | fun | `zenithMismatch` | 11 组 HDR：两体天顶 vs IMU 天顶（度）。 |
| 60 | class | `F` | — |
| 116 | fun | `zenithPairs` | 返回每组的 (upTrue, upImu) 便于拟合 Δ。 |
| 128 | class | `F` | — |
| 201 | fun | `residMean` | — |

### `AccelCoverageTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `AccelCoverageTest` | 定向覆盖度诊断：今晚粗糙调整角度的 21 组数据能覆盖多少姿态、垂直误差随姿态怎么变。 |
| 103 | fun | `eigenvalues3` | — |

### `AccelMapCalibTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `AccelMapCalibTest` | 用星空姿态做真值，自标定**加速度计的刻度/轴间串扰矩阵 S**（六位置法只能标零偏）： up_cam_true ≈ E · S · a_meas。若残差随指向变化主要来自 S，拟合后应显著下降。 |
| 27 | fun | `projectRoot` | — |
| 36 | fun | `zenithIcrs` | — |
| 42 | fun | `inv3` | — |
| 64 | fun | `matMul3` | — |

### `AccelMapValidateTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `AccelMapValidateTest` | 检验星空自标定的加速度计映射 S 对太阳/月亮高度残差的影响（留出数据）。 |
| 22 | fun | `projectRoot` | — |
| 42 | fun | `meanResidual` | — |

### `AimStarsTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 8 | class | `AimStarsTest` | — |

### `AimVerifyTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | class | `AimVerifyTest` | 核实「站点与对准 → 对准辅助」的行星指示（2026-12-20 21:19 UTC ≈ 本地 12-21 05:19，站点 30.8/120.7）。 设备截图（aim1221_now.png）：火星 +69°/207°、木星 +64°/233°、金星 +24°/123°、月落/土星不可见； ★ 火星 + 木星 角距 11.1° ← 可同框。这里用星历独立复算上述数值并检查同框判据（视场对角线 82.1°）。 |
| 23 | class | `B` | — |
| 25 | fun | `bodies` | — |
| 28 | fun | `add` | — |
| 37 | fun | `sepTopo` | — |
| 38 | fun | `vec` | — |

### `AllSessionsBlindTimeSweepTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | class | `AllSessionsBlindTimeSweepTest` | **全量扫场**：把 field-inbox 里所有 session zip 都跑一遍， 每帧用 [SolveChain] 从星图旋转 + 标定后天顶解出 UTC，与帧的墙钟比。 输出 `app/build/all-sessions-blindtime.tsv`（逐帧）+ `...-summary.tsv`（逐会话）， 并带上 manifest 里的钟状态，用来分离"钟偏差"与"星垂残差"。 耗时长（每个会话数秒），单独一个类，不放在常 |
| 139 | class | `ClockInfo` | — |
| 141 | fun | `clockInfoOf` | — |
| 142 | fun | `num` | — |

### `ArbitraryPoseBiasCalibrationTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `ArbitraryPoseBiasCalibrationTest` | — |
| 16 | fun | `u` | — |

### `AstroTimeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | class | `AstroTimeTest` | — |

### `BaselineFixesTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `BaselineFixesTest` | 2026-12-14 修复项的回归测试： - 两体拟合残余 -> 增量合成 `M_new = M_delta · M_old`（不再覆盖现有外参）； - `SolveChain` 的时间 σ 含几何因子（1/cosφ）与恒星日速率。 |
| 27 | fun | `res` | — |

### `BatchSummaryTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `BatchSummaryTest` | 汇总本轮 5 个地平线 + 2 个暗场 + 3 个标定包。 |

### `BlindTimeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 26 | class | `BlindTimeTest` | 盲对时框架：三条解算路径的离线验证（合成观测）。 都是"已知 UTC → 造观测 → 反解 UTC"，检验的是**反解与搜索逻辑**， 天体位置的绝对精度由星表/历表测试负责。 |
| 32 | fun | `utcMs` | — |
| 36 | fun | `syntheticZenithIcrs` | 用真值时刻造"天顶方向在 ICRS 中的单位向量"。 |
| 50 | fun | `bodyAzEl` | — |
| 229 | fun | `normalize` | — |

### `CalibrationProfilesTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `CalibrationProfilesTest` | — |

### `CameraAndClockTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | class | `CameraTest` | — |
| 62 | class | `ClockTest` | — |

### `CompassMathTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `CompassMathTest` | 罗盘/俯仰数学（相机光轴 = 设备系 −Z）的纯函数测试。 |
| 14 | fun | `r` | — |

### `DarkSessionDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `DarkSessionDebugTest` | 排查暗场静态组 205 km 偏差：是重力方向错、还是时间/姿态问题。 |

### `DawnCalibTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `DawnCalibTest` | 黎明（天亮）拍的标定数据能否用：自标定结果 vs 现有 2.81° 参考值，并用其它会话验证。 |

### `DayMoonTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `DayMoonTest` | 白天月亮单帧分析（2026-11-22 16:25，2 ms/ISO400，GPS ±3.8 m）。 |

### `DebugSkyTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `DebugSkyTest` | 临时诊断：真实夜空帧在"整幅 vs 中心裁剪"下的解算结果对比。 假设：70° 视场 + 镜头畸变，纯针孔模型的三角形匹配会失效；裁掉边缘应能解出。 |

### `DebugStar003438Test.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `DebugStar003438Test` | 排查：003438 星包在手机上单包解算出现上万 km 误差。 |
| 16 | fun | `root` | — |

### `DeviceBundleDiagTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | class | `DeviceBundleDiagTest` | 真机包的离线诊断：打印每帧的检测数/匹配数/rms/失败原因， 用来定位"有月亮时解算失败"、"拍完预览无图"这类现场问题。 |

### `DeviceCalibBlindTimeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 30 | class | `DeviceCalibBlindTimeTest` | 本机标定参数进入盲对时链路的**必要性**验证。 用工作区里的真实标定值（`.private/starpos-device-params` 的副本）： - 加速度零偏 0.31 m/s² ≈ 1.8° 倾角误差 → 恒星时错 ≈2.1° → **≈8 分钟**； - 外参 4.89° 同量级。 所以盲对时**必须**走 [DeviceCalib.upCamera] 而不是直接用原始加速度。 |
| 36 | fun | `loadParams` | — |
| 158 | fun | `acosSafe` | ---------------------------------------------------------------- 小工具 |
| 160 | fun | `matVec` | — |
| 167 | fun | `matVecT` | 乘转置：mᵀ·v（正交矩阵的逆）。 |
| 174 | fun | `rotationTakingTo` | 求一个把 a 转到 b 的旋转（最小旋转），用于造合成姿态。 |
| 215 | fun | `mul3` | — |

### `DeviceParamsTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `DeviceParamsTest` | 首次安装只写零值；升级时不得覆盖已有设备参数。 |

### `DiagLogMergeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 9 | class | `DiagLogMergeTest` | 0.9.133 日志浏览修复：当前进程新日志必须出现在历史磁盘日志之后，且重复读取不重复。 |

### `EphemerisProviderTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | class | `EphemerisProviderTest` | — |
| 20 | fun | `deg` | — |

### `ExtrinsicAbsoluteFitTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 29 | class | `ExtrinsicAbsoluteFitTest` | 用 2026-11-20 00:42 标定包（8 帧、8 种姿态、带 GNSS 真值）**直接拟合外参**： 每帧都有"设备系重力 g_dev"和"真实天顶在相机系的方向 z_cam"（由星图姿态 R + 真值位置算）， 用 Wahba 求 X（设备→相机），再转成相对离散朝向的修正量。 相比手眼（AX=XB）：不依赖转轴的多样性，只要姿态变化够多就能定 3 个自由度。 |
| 130 | fun | `err` | — |

### `ExtrinsicBaselineTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `ExtrinsicBaselineTest` | star-positioning 0.9.98 基线的一致性检查： - angleDeg 用正交化后的真实旋转角（当前配置 ≈ 5.67°）； - maxMappingDiffDeg 作为安全闸度量（当前配置 vs 手眼 ≈ 6.7°）； - fingerprint 稳定； - StarVertical 指纹序列化往返。 |

### `ExtrinsicCalibValidationTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `ExtrinsicCalibValidationTest` | 用两份手持标定包验证"外参自标定"：估计值 vs 三脚架真值，并用 GNSS 真值验证定位。 |
| 99 | fun | `err` | — |

### `ExtrinsicCompareTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | class | `ExtrinsicCompareTest` | 新旧外参对比：用同一批星图包，看哪个外参让"天顶赤纬差"（自检量）更小。 |
| 45 | fun | `fmt` | — |
| 58 | fun | `solve` | — |

### `ExtrinsicDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `ExtrinsicDebugTest` | 估计相机↔IMU 的外参误差（需求 FR-03）： 用真值天顶反推"相机坐标系里真正的天顶方向"，与实际重力估计比较。 |

### `ExtrinsicFitTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `ExtrinsicFitTest` | 用三组带 GNSS 真值的数据，拟合"相机↔IMU 外参修正"（小角度旋转向量）， 目标是让三组位置误差同时降到最小。若能拟合出共同解 → 可以固化进配置。 |
| 27 | class | `Case` | — |
| 37 | fun | `rotVec` | — |
| 97 | fun | `totalError` | — |

### `ExtrinsicFromTwoBodyTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `ExtrinsicFromTwoBodyTest` | 用"月亮+土星"两体姿态得到**独立的天顶方向**（不需要重力）， 与 IMU 重力估计的天顶比较 → 拟合相机↔IMU 外参修正量。 |
| 25 | fun | `projectRoot` | — |
| 34 | fun | `enu` | — |
| 57 | class | `F` | — |

### `ExtrinsicLoadTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 9 | class | `ExtrinsicLoadTest` | — |

### `ExtrinsicMatrixFitTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `ExtrinsicMatrixFitTest` | 拟合外参的完整 3×3 映射，并做**留一交叉验证**（按会话分组），判断是否真的可泛化。 |
| 25 | class | `S` | — |
| 70 | fun | `rmsResidual` | — |
| 121 | fun | `fit` | 岭回归：min \|\|v−Mu\|\|² + λ·\|\|M−I\|\|²（向单位阵收缩，降低过拟合风险）。 |
| 138 | fun | `inv3` | — |

### `ExtrinsicModelCompareTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `ExtrinsicModelCompareTest` | 外参模型对比：只做小旋转（现有 2.81°） vs 完整 3×3 线性映射 vs 仿射（映射+偏置）。 动机：2026-11-20 多帧融合没有改善 → 误差是系统性的；加速度计的**偏置/轴间串扰**不是纯旋转， 用小旋转模型吸收不掉。用带 GNSS 真值的多组静止数据拟合更大自由度的模型，看残差能降到多少。 |
| 27 | class | `Sample` | — |
| 86 | fun | `resid` | — |
| 119 | fun | `fitLinear` | 最小二乘 M（9 参数）：v ≈ M u。 |
| 132 | fun | `fitAffine` | 仿射：v ≈ M u + b，12 参数，按分量解 4×4 正规方程。 |
| 155 | fun | `inv3` | — |
| 173 | fun | `inv4` | — |

### `ExtrinsicRecomputeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `ExtrinsicRecomputeTest` | 用 2026-11-20 00:42 的标定包重新算外参，并与现有 2.81° 在 5 组静止真值数据上对比。 |
| 76 | fun | `err` | — |
| 120 | fun | `err` | — |

### `ExtrinsicRefitValidateTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `ExtrinsicRefitValidateTest` | 用 HDR 两体数据拟合外参修正 Δ，再用**留出数据**（15:xx/16:xx 太阳、19:00 月亮） 检验"太阳/月亮高度残差"是否真的下降。 |
| 24 | fun | `projectRoot` | — |
| 33 | fun | `enu` | — |
| 38 | fun | `mat3` | — |
| 45 | fun | `fitDelta` | 从 11 组 HDR 数据拟合 Δ（upTrue ≈ Δ·upImu）。 |
| 58 | class | `F` | — |
| 158 | fun | `resid` | — |

### `ExtrinsicRejectTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `ExtrinsicRejectTest` | 2026-12-21 04:19 外参标定包回归（8 帧 · 1 s）： 1) 原包（1 s）命中 0.9.107 短曝光门闸：曝光过长 → 拒绝（config=null）； 2) 仅把曝光元数据改成 250 ms 后，包内 f3 星图误匹配与陀螺差 115°、f5–f7 未解出、仅 4 个好帧； 旧实现会删一对后带着 115.9° 矛盾残差返回 6.48°；修复后必须拒绝并报"帧对残差不一致"。 |

### `ExtrinsicReprCompareTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 31 | class | `ExtrinsicReprCompareTest` | 外参「表示方式」对比： A. m 矩阵（现行文件；显示 3.99°，真实转角 4.89°） B. 小旋转 rx/ry/rz（同一份文件的向量，模长 5.64°；m=null 时才走这条） C. 手眼标定（1.37°，来自 ext-cam0-20261207-032514） 评价： 1) 星图包：\|天顶赤纬 − 站点纬度\|（越小越好）+ 匹配星数 2) 日月包：视高度残差 rms（越小越好） |
| 130 | fun | `med` | — |
| 131 | fun | `medInt` | — |

### `ExtrinsicSourceTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `ExtrinsicSourceTest` | 用桌面 filename.txt 列出的 11 个包跑外参估计，验证外参链路是否可用。 |

### `ExtrinsicSweepTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `ExtrinsicSweepTest` | 外参扫描：在 3.99°（两体拟合）与 1.37°（手眼标定）之间线性插值， 分别对 **11 月历史星包** 与 **12 月星包** 评价，看各自的最优 t。 评价量：\|天顶赤纬 − 站点纬度\|（越小越好）与 真北方位。 |
| 71 | fun | `eval` | — |
| 84 | fun | `med` | — |

### `FieldInboxReportTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | class | `FieldInboxReportTest` | 现场数据入口：把手机导出的 zip 放进 `star-positioning/field-inbox/`， 跑这个测试就会逐包分析，并把报告写到 `field-inbox/reports/`。 没有数据时静默通过（现场采集前也能正常跑全量单测）。 |
| 18 | fun | `projectRoot` | — |

### `FieldRoundTripTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | class | `FieldRoundTripTest` | 验证「采集 → 打包 → 离线分析」整条链路（用合成采集包，无需真机）。 |
| 19 | fun | `tempDir` | — |

### `FrameTimestampTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `FrameTimestampTest` | 曝光中点/NTP 修正时间戳与旧包回退；对时/寻北/星垂拟合统一使用 meta.utcMs。 |
| 16 | fun | `meta` | — |
| 46 | fun | `wallClockMs` | — |
| 47 | fun | `elapsedRealtimeMs` | — |
| 48 | fun | `autoTimeEnabled` | — |
| 49 | fun | `networkAvailable` | — |

### `FullFieldCsvTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 28 | class | `FullFieldCsvTest` | 全量跑 field-inbox 里的 session，用当前在用的方法（FieldAnalyzer + 星解 + 水镜配对）， 输出长表 CSV：每行带 type（session/frame/sun/moon/twobody/mirror），供离线转 Excel 多 sheet。 |
| 33 | fun | `csv` | — |
| 39 | fun | `num` | — |

### `GastDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | class | `GastDebugTest` | 对照：App 内部 GAST 与外部标准 GMST 是否一致（差值会被误当成经度误差）。 |

### `GnssTimeTrustTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `GnssTimeTrustTest` | — |
| 15 | fun | `eval` | — |
| 61 | class | `ClockSyncSourceTest` | — |

### `GnssTruthTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | class | `GnssTruthTest` | GNSS 真值选取规则（2026-11-15 修复）： 系统"最后已知位置"可能来自几小时前甚至另一个城市，绝不能当成本次采集的真值。 |
| 21 | fun | `row` | — |

### `GravityConsistencyTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `GravityConsistencyTest` | 诊断：解出的姿态是否与 IMU 重力一致。 相机光轴仰角：从解 R 得 asin(axis·zenith)，从 IMU 得 asin(upCam.z)；两者差大了就是假解。 |

### `GravityMidpointTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | class | `GravityMidpointTest` | 曝光中点锚定 + 陀螺姿态补偿的回归（对时/寻北都依赖 upCam）。 |
| 20 | fun | `angleDeg` | — |
| 23 | fun | `accelBody` | — |
| 30 | fun | `gyroMags` | — |

### `GyroHarnessTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 26 | class | `GyroHarnessTest` | 陀螺台架：纯逻辑层测试（不碰 Android）。 覆盖：基准姿态构造、90°/350° 旋转积分、放平门控、偏置扣除、注入偏角、无传感器拒绝、落盘。 |
| 29 | class | `Rig` | 喂数据的夹具：500 Hz 陀螺、20 ms 加速度/磁场，时间戳用纳秒单调递增。 |
| 34 | fun | `feed` | — |
| 50 | fun | `press` | — |
| 53 | fun | `flatAccel` | — |
| 272 | fun | `accelOf` | — |
| 277 | fun | `step` | — |
| 326 | fun | `step` | — |

### `GyroNorthTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `GyroNorthTest` | 双位置陀螺寻北的纯算法测试。 用解析构造的两组"静止窗口"（含任意偏置）验证： 偏置被抵消、方位角正确、转角由物理约束反解、镜像解由陀螺符号定。 |
| 24 | fun | `rad` | — |
| 27 | fun | `frame` | 平放手机，机头(+Y)方位 = psi；返回 (R_dw, up_device)。 |
| 42 | fun | `window` | — |

### `HalDistortionOrderTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `HalDistortionOrderTest` | Android LENS_DISTORTION 的元素顺序：官方定义是 [k1, k2, k3, p1, p2] （三个径向 + 两个切向）。旧代码按 [k1,k2,p1,p2,k3] 读，本测试锁死正确映射。 |
| 16 | fun | `caps` | — |

### `HandEyeDiagnoseTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `HandEyeDiagnoseTest` | 诊断标定包：逐帧姿态 + 每对"星图相对旋转 vs 陀螺积分"，判断数据能否做手眼标定。 |
| 36 | class | `S` | — |
| 67 | fun | `mul` | — |
| 175 | class | `S` | — |
| 185 | fun | `solveWith` | — |
| 225 | fun | `applyCorr` | — |
| 231 | fun | `solveHandEyeKron` | AX=XB 完整最小二乘解：min \|\|AX−XB\|\|²，kron 形式求最小特征向量再投影到 SO(3)。 |
| 296 | class | `S` | — |

### `HandEyeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | class | `HandEyeTest` | 手眼标定的合成自检：已知 X，能否只用相对旋转复现出来。 |
| 57 | fun | `mul` | — |

### `HandheldImuImpactTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `HandheldImuImpactTest` | 手持对重力估计的影响量化：对每帧的 ±0.75 s 窗口计算 - 陀螺均值（rad/s，手持通常 >0.02）； - 倾角散布 σ（瞬时 up 与窗口均值夹角 RMS）； - 半窗漂移（前半窗均值 up 与后半窗均值 up 的夹角，衡量窗口内低频倾斜）； 并与太阳/月亮高度残差对照。 |
| 23 | fun | `projectRoot` | — |
| 32 | fun | `angDeg` | — |

### `HoldNeedleRawPriorityTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `HoldNeedleRawPriorityTest` | 红针（磁北）数据源优先级（2026-12-24）： 室内实测系统 TYPE_ROTATION_VECTOR 的航向可偏 ~180°，而同一时刻原始加速度计+磁力计 直接求出的磁北接近实体罗盘；因此原始 accel+mag 优先，仅其退化/无磁力计时回退系统融合方位。 |
| 17 | fun | `flatAccel` | — |
| 19 | fun | `magNorthRight` | 磁场水平分量指向设备 +X：磁北在屏幕右侧，纯磁力计解的红针屏幕角 ≈ +90°。 |

### `HoldNeedleTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | class | `HoldNeedleTest` | 北向指示的两根指针（蓝=真北 / 红=磁北）能不能算出来。 之前 `Snapshot` 里声明了 `northNeedleDeg` / `magNorthScreenDeg`， 但 `snapshot()` 从没赋值 → 永远 NaN → 界面上只有表盘、没有指针（真机截图实证）。 |
| 21 | fun | `flatAccel` | 平放：屏幕朝上，重力沿 +Z。 |
| 23 | fun | `magEast` | 磁场指向设备 +X（即"北在手机右侧"）。 |
| 25 | fun | `freshSession` | — |

### `HoldSessionTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `HoldSessionTest` | 守北会话：锁定门槛、方位保持、重锚。 |
| 17 | class | `Rig` | — |
| 21 | fun | `feed` | — |

### `HorizonSessionTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | class | `HorizonSessionTest` | 液面人造地平线：用盒式平滑找画面里的"团状亮斑"（太阳/水面反射）， 再用 IMU 重力算高度角，检验"太阳 +h、反射 −h"镜像关系。 |
| 21 | fun | `projectRoot` | — |
| 30 | fun | `boxMean` | — |
| 89 | class | `P` | 找局部极大（与周围 30px 内比） |

### `ImuShakeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `ImuShakeTest` | 手持晃动指标的单元测试：静止 vs 窗口内低频倾斜漂移。 |
| 17 | fun | `row` | — |

### `IntrinsicCalibratorTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | class | `IntrinsicCalibratorTest` | 机内点阵内参解算（Zhang）合成自检：合成 9×13 点阵投影 → 解 fx/fy/cx/cy。 |
| 14 | fun | `rot` | — |
| 19 | fun | `mul` | — |
| 23 | fun | `makeFrames` | — |

### `IntrinsicsChainTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | class | `IntrinsicsChainTest` | 复核 cam0 内参调用链（2026-12-24 真机 manifest 对照）： HAL LENS_INTRINSIC_CALIBRATION 以 active array 4096×3072 为基准；采集包 intrinsics 也以该尺寸保存； 实际 RAW 帧 2048×1536（2×2 合并），toCameraIntrinsics 必须把 fx/fy/cx/cy 都按 0.5 缩放； 畸变 k1/k2/k3/p1/p2 是归一 |
| 20 | fun | `cam0Caps` | — |

### `J2016EpochTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 26 | class | `J2016EpochTest` | J2016.0 历元星表实验： - J2016.0 = Gaia 的参考历元（JD 2457389.0，TT），ICRS 坐标，不是春分点； - 用 HYG v41（J2000）按自行传播到 J2016.0，构造参考历元=2016 的 StarCatalog； - 验证「J2000+自行推到观测时刻」与「J2016+自行推到观测时刻」等价； - 对比三种星表/历元用法在同一批星光帧上的匹配结果。 注：没有官方“J2016 亮星表”，Ga |
| 28 | fun | `root` | — |
| 37 | class | `Raw` | — |
| 40 | fun | `loadHyg` | 从 HYG v41 CSV 取 mag≤limit 的星（RA 单位小时）。 |
| 73 | fun | `propagate` | 从 refEpoch 传播到 targetEpoch 的 RA/Dec（线性自行模型；pm 单位 mas/yr）。 |
| 85 | fun | `catalog` | — |
| 118 | fun | `maxDev` | — |
| 156 | fun | `trySolve` | — |

### `JointCalibTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 31 | class | `JointCalibTest` | 离线联合标定工具：用星空姿态真值，联合估计 1) 加速度计 3×3 刻度/串扰映射 S； 2) 残余外参小旋转 C（设备系）。 同时打印各会话的指向（高度/方位），便于找出"同位置纯俯仰"的数据。 |
| 33 | fun | `projectRoot` | — |
| 42 | fun | `inv3` | — |
| 55 | fun | `matMul3` | — |
| 65 | fun | `arr` | — |
| 67 | fun | `mat3` | — |
| 69 | fun | `angleDeg` | — |
| 72 | class | `Sample` | — |
| 167 | fun | `resid` | 1) 基线：S=I，C=I |
| 218 | fun | `meanResid` | — |

### `JointSolverFixObsTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `JointSolverFixObsTest` | FixObs（星光/两体 2D 位置观测）并入联合解的合成验证： - 用高度观测把解算约束在真值附近； - 加入带协方差/方位的 2D 位置观测，验证加权与各向异性（长轴方向）； - 无真值时结果不输出 T 级。 |
| 20 | fun | `altObs` | — |

### `JointSolverSunTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `JointSolverSunTest` | 联合解面试跑：把今天 15:00–15:40 的多包太阳视高度放在一起解位置。 - 高度观测来自"图像太阳质心 + 重力天顶"（含折射/视差修正的模型对比）； - 先用 GNSS 真值当初值验证几何/算法，再跑"无初值、无真值"版本； - 报告 1σ/95% 椭圆、逐包贡献、钟差/垂直偏差估计与真值对比。 |
| 25 | fun | `root` | — |
| 35 | fun | `sunCenter` | 5×5 盒均值最大值（太阳圆面中心）。 |
| 151 | fun | `show` | — |

### `JplEphemerisTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 10 | class | `JplEphemerisTest` | — |

### `KernelInstallerTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | class | `KernelInstallerTest` | — |
| 17 | fun | `sha` | — |

### `LensSelfCalibTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `LensSelfCalibTest` | 用已拍的星空数据做**镜头畸变自标定**（无穷远对焦，正是实际使用条件）： 由星点"预测位置 vs 实测位置"的一阶径向畸变关系，最小二乘估 k1。 |
| 24 | fun | `projectRoot` | — |

### `MedianDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `MedianDebugTest` | 诊断：中值滤波去掉单像素热点后，真实夜空帧能否正常检测 + 解算。 |
| 16 | fun | `median3` | — |

### `MirrorGeometryTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `MirrorGeometryTest` | 水镜几何：托盘距离与预测像素位置。 |

### `MirrorPairTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 13 | class | `MirrorPairTest` | 水镜像配对求解：直射+反射 → 天顶、视高度。 |
| 15 | fun | `dot` | — |

### `MoonBridgeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | class | `MoonBridgeTest` | 月亮模式桥接验证：帧内月心 → 相机方向向量 → 与 IMU 垂直方向的夹角 → 视高度角 → 折射改正 → 与星历顶心高度对比（用 GNSS 真值算期望值）。 若单帧高度残差足够小（<0.2°），说明"帧 → 高度角"的桥接可用； 位置解算（多历元 LOP）需要 1.5 h 以上的时间跨度，本组数据只有 ~1 分钟，只做残差验证。 |
| 114 | fun | `moonCenter` | 月面中心：以全局最亮点为中心取窗口，扣局部背景后按亮度²加权求质心。 对"小而亮的月面 + 不对称光晕"比全局阈值质心稳得多。 |
| 158 | fun | `haversineKm` | — |

### `MoonCenterDiagTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `MoonCenterDiagTest` | 诊断：不同月心估计方法对"测得高度角"的影响（用 GNSS 真值算期望高度做对比）。 目的：选一个对"小月面 + 不对称光晕"稳健的估计器。 |
| 45 | fun | `altOf` | — |
| 71 | fun | `localCentroid` | 以最亮点为心，窗口半径 r，扣背景（窗口 20% 分位）后按权重求质心。 |

### `MoonEphemerisAccuracyTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `MoonEphemerisAccuracyTest` | 月亮星历精度验证： 1) Meeus《Astronomical Algorithms》第 47 章官方算例（1992-04-12 0h TD）； 2) 旧截断版 vs 新完整版在本次观测时刻的差异。 |
| 18 | fun | `millis` | JD(UTC) → 毫秒时间戳（Unix epoch 起点 JD=2440587.5）。 |
| 61 | fun | `angDiff` | — |

### `MoonJointFixTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `MoonJointFixTest` | 联合定位（含"每会话一个垂直偏置"的 profile-likelihood 拟合）。 动机：三次观测的垂直方向系统误差不同（-0.07° / +0.38° / +0.60°）， 直接拿 Moon.solveOrbit 会被这些偏置拉偏。这里把"每会话一个常数偏置"一起拟合掉， 看位置本身能不能定出来。 |
| 25 | class | `Sighting` | — |
| 143 | fun | `commonOffsetSse` | 全夜共用 1 个垂直偏置（解析消去）。 |
| 159 | fun | `profileSse` | 给定位置，消除每会话偏置后的残差平方和。 |
| 181 | fun | `sessionOffsets` | — |
| 191 | fun | `peakCentroid` | — |
| 217 | fun | `haversineKm` | — |

### `MoonJointFixWithMatrixTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 29 | class | `MoonJointFixWithMatrixTest` | 用全部有真值的数据拟合"垂直方向的 3×3 线性映射"，再看今晚三组月光定位能改善多少。 M: up_corrected ∝ M · up_raw（raw = 设备方向，不含外参小旋转）。 拟合样本：星图可解帧的 (up_raw, 真值天顶在相机系中的方向)。 应用：月亮帧的 up 用 M 修正后再算高度角。 |
| 31 | class | `S` | — |
| 32 | class | `Sighting` | — |
| 143 | fun | `fitMatrix` | — |
| 156 | fun | `inv3` | — |
| 174 | fun | `sse` | — |
| 189 | fun | `peakCentroid` | — |
| 213 | fun | `haversineKm` | — |

### `MoonPlanetSepTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | class | `MoonPlanetSepTest` | 诊断：今晚三次月亮观测时，行星与月亮的角距（判断是否有"第二体"可同帧利用）。 |

### `MoonRefineTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `MoonRefineTest` | 月亮多历元定位（**限定在近似位置附近搜索**）。 现实架构：先用星图解算给出 T1 粗位置（≤50 km），再拿月亮多历元高度把位置精化。 天文定位本来就是"从推算位置附近定位"，全地球盲搜会落到镜像解/伪解上（已实测：2993/6296 km）。 |
| 24 | class | `Sight` | — |
| 134 | fun | `sse` | — |
| 136 | fun | `pred` | — |
| 155 | fun | `peakCentroid` | — |
| 179 | fun | `haversineKm` | — |

### `MoonSaturnPairTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `MoonSaturnPairTest` | 新数据（19:00 两组）是否同时拍到月亮和土星： 1) 圆面拟合找月亮；2) 点源检测找候选星点；3) 用图像内角距（不依赖姿态）找与月亮相距 ≈ 月-土角距的点； 4) 两体（月亮+土星）联合定位。 |
| 25 | fun | `projectRoot` | — |
| 34 | fun | `angSep` | — |
| 104 | fun | `altOf0` | — |

### `MoonSaturnTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `MoonSaturnTest` | 月亮 + 土星 双体定位（今晚土星距月亮只有 6.2–6.5°，同帧可见）。 双体的价值：两者的"高度角随位置变化"不同（月亮有 ~0.95° 的地平视差，土星没有）， 因此即使有共同的垂直偏置，也能把位置和偏置分开。 |
| 27 | class | `Sight` | — |
| 135 | fun | `altOf` | — |
| 142 | fun | `sse` | 每会话一个公共垂直偏置（解析消去）后的残差平方和。 |
| 158 | fun | `peakCentroid` | — |
| 182 | fun | `haversineKm` | — |

### `MoonTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `MoonTest` | 月亮模式核心算法自检：星历、月面圆拟合、轨道解算。 |
| 64 | fun | `render` | — |
| 95 | fun | `obs` | — |
| 203 | fun | `costAt` | 真值处残差 |

### `MoonTripleSightTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `MoonTripleSightTest` | 今晚三组月光数据的联合解算： 202658（1 s）、214304（250 ms）、223707（100 ms/ISO400）。 同地点、跨 2.2 h → 首次具备"单天体多历元定位"的时间跨度。 |
| 112 | fun | `peakCentroid` | 峰值窗口加权质心（小月面兜底）。 |
| 138 | fun | `haversineKm` | — |

### `MoonWindowTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `MoonWindowTest` | 今夜月亮高度表：找"直射+反射同框"（月亮高度 < 27°）的水镜窗口。 |

### `NightDiagnosticTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | class | `NightDiagnosticTest` | 诊断凌晨真机采集包：逐帧检测数、像星数、解算结果，验证"认出星星但匹配失败"。 |

### `NorthCaptureTrackingTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | class | `NorthCaptureTrackingTest` | 拍后放平/转动后解算的北向指示回归（2026-12-25）。 旧流程在解算完成时才 lock(now)：它用当前传感器姿态当参考，却把拍摄时解出的 northAzDeg 当作当前机头方位声明。拍后手机放平或转动后，北针便固定偏在拍摄时的机头方向。 新流程从按下快门的时刻开始连续跟踪，并用该时刻的相对方位书签把结果绑定到当前姿态。 |

### `offline/OfflineEvalMain.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 34 | object | `OfflineEvalMain` | 纯 JVM 离线批量评测 CLI（不需要手机；由 tools/offline 下各 PowerShell 脚本调用 :app:offlineEval）。 模式： stars 星光包：FieldAnalyzer(当前标定/星表/DE440s) + SolveChain → 对时误差/天顶赤纬误差/rms starpair 同 stars，并 includeStarPairZenith=true → 输出星对支持数/星对与Wahba矢量差（ |
| 38 | fun | `main` | — |
| 112 | class | `Config` | — |
| 131 | fun | `load` | — |
| 142 | fun | `one` | — |
| 144 | fun | `bool` | — |
| 181 | fun | `collectInputs` | — |
| 206 | fun | `esc` | ------------------------------------------------------------------ output |
| 209 | fun | `csvRow` | — |
| 211 | class | `Table` | — |
| 213 | fun | `add` | — |
| 214 | fun | `header` | — |
| 217 | fun | `writeTable` | — |
| 227 | fun | `parseCsv` | — |
| 251 | fun | `readMaps` | — |
| 262 | fun | `median` | — |
| 263 | fun | `mean` | — |
| 264 | fun | `f3` | — |
| 265 | fun | `f2` | — |
| 266 | fun | `f1` | — |
| 270 | fun | `createWorkers` | ------------------------------------------------------------------ workers |
| 325 | fun | `tableName` | — |
| 333 | fun | `runTask` | — |
| 345 | fun | `loadCalib` | — |
| 351 | fun | `loadCatalog` | — |
| 357 | fun | `setEphemeris` | — |
| 369 | fun | `evalStars` | ------------------------------------------------------------------ stars |
| 419 | fun | `f0` | — |
| 423 | fun | `evalSunMoon` | ------------------------------------------------------------------ sun/moon |
| 518 | fun | `runInspect` | ------------------------------------------------------------------ inspect |
| 560 | fun | `writeSummary` | ------------------------------------------------------------------ summary |

### `OrientationDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `OrientationDebugTest` | 诊断：哪个 SENSOR_ORIENTATION 能让真实数据的解算落到真值附近。 |

### `OverlayDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `OverlayDebugTest` | 诊断：把检测到的点画到真实夜空帧上，判断它们是不是真的星。 |

### `PlumbCalibrationSolverTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | class | `PlumbCalibrationSolverTest` | — |
| 17 | fun | `rot` | — |
| 28 | fun | `clip` | — |

### `PrecessionDirectionTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | class | `PrecessionDirectionTest` | ICRS→TOD 必须是正向岁差；旧矩阵是它的转置（反岁差），造成 ~0.7° 指向相关误差。 |

### `RealImageTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 29 | class | `RealImageTest` | 真实照片验证：用天文社区公开作品（图页带赤经/赤纬、视场半径、像素尺度、旋转角）跑 「星点检测 → 星图识别 → 姿态」，与公布的**指向**比对。 范围与约定（重要）： - 真实照片没有 IMU/重力 → 只验证姿态/指向，不产出经纬度。 - 只把**中心指向**当验收依据：它与旋转角的约定无关，可信。 - 图页的"旋转角"约定至今没对上（见 PROGRESS §15.1），因此不用于断言，只打印供参考。 |
| 31 | class | `Spec` | — |
| 83 | fun | `solvePublishedAstroPhotos` | — |
| 196 | fun | `positionAngleDeg` | — |
| 206 | fun | `normRa` | — |

### `RealImageThresholdTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `RealImageThresholdTest` | 对照：同一张真实天文照片（SH2-91）在不同阈值下的检测与解算。 |

### `RealSessionBlindTimeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 28 | class | `RealSessionBlindTimeTest` | **真机数据验收**：用 `star-positioning/field-inbox` 里的现场采集包跑完整链路。 链路：session zip → 检测星点 → 星图识别（相机→真赤道）→ 标定后天顶 → [SolveChain] → **真北方位 + 盲对时 UTC 真值： - 时间：帧的 `wall_clock_utc_ms`（手机钟，本次会话 auto_time + 网络，不确定度 ~70 ms）； - 位置：会话里的 GNSS |

### `SceneSweepTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 10 | class | `SceneSweepTest` | 临时诊断：逐场景打印检测/匹配/门控结果。 |
| 13 | fun | `sweep` | — |

### `SessionSummaryTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 26 | class | `SessionSummaryTest` | 汇总：每个采集包的姿态、重力偏差、用/不用外参时的定位误差。 用于判断"外参是否稳定"以及手持采集对重力估计的影响。 |
| 107 | fun | `errKm` | — |

### `SkyReferenceTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 32 | class | `SkyReferenceTest` | 独立基准回归（2026-12-25）：防止岁差/章动/光行差“方向正确但符号整体取反”。 参考值来自 ERFA 2.0.1.5（SOFA）与 Skyfield 1.55 + 同一份内置 DE440s： TT = UTC + 69.184 s、UT1 = UTC、WGS84 lat=30.8°/lon=120.7°/h=0、无折射、几何 alt/az。 当前 20 项章动截断相对 IAU 2000A 仍有约 1–1.3″ 模型差，所以端到 |
| 73 | class | `Ref` | — |
| 108 | fun | `sepArcsec` | — |

### `SkyTonightTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `SkyTonightTest` | 今晚（2026-11-21）天空概况：月亮高度变化 + 月亮与行星的角距，用于选"低空月亮水面反射/双天体"时段。 |
| 14 | fun | `localMs` | — |

### `SolarUpFallbackTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `SolarUpFallbackTest` | 回归（2026-12-24）：上游 FieldAnalyzer 只在星图有解时填 FrameAnalysis.upModelCam， 太阳/月亮帧没有星解 → upModelCam=null。Activity.solveBundle 必须为这类帧回退 FieldAnalyzer.gravityAt 求天顶，否则 SunFix/MoonFix 会被跳过（历史太阳包会“无可用帧”）。 |

### `SolveChainTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 27 | class | `SolveChainTest` | 完整链路：星图旋转（相机→真赤道）+ 标定后天顶 → **真北方位 + 盲对时 UTC**。 合成真值：给定站点、时刻、机头朝向，反推 rotation 与 camera 系天顶，再解回来。 |
| 33 | fun | `utcMs` | — |
| 37 | fun | `synthetic` | 造出 (rotation cam→TOD, upCam, 真实机头方位)。 |
| 162 | fun | `mul` | -------------------------------------------------------------- 小工具 |
| 172 | fun | `transpose` | — |

### `SolveSnapshotTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `SolveSnapshotTest` | 跨终端解算快照（solve_snapshot）与常用站点（SiteBook）的回归测试。 |
| 24 | fun | `cfg` | — |
| 34 | fun | `sv` | — |
| 39 | fun | `sample` | — |

### `SouthSceneDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `SouthSceneDebugTest` | 临时诊断：南半球场景为什么解不出来。 |
| 18 | fun | `debugSouth` | — |

### `StackDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `StackDebugTest` | 诊断：把同一组的 5 帧叠加（简单平均），看能不能把星点从噪声里拉出来并解出。 |

### `StarFrameBiasTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 39 | class | `StarFrameBiasTest` | 星光分支"固定姿态偏差"来源诊断： 星图解出的 R 是 camera→ICRS(J2000)，但 PositionSolver 把它当 TOD 用（lon = RA − GAST）。 本测试对比四种处理下的定位误差： A 现状（R 当 TOD） B z_icrs 经 IAU2006 岁差+章动 → z_tod C B + 年周光行差 D 只看"z_tod 与真值天顶"的夹角（不含位置解算） |
| 41 | fun | `projectRoot` | — |
| 50 | fun | `dot` | — |
| 52 | fun | `normPi` | — |
| 59 | fun | `posFromZ` | — |
| 68 | fun | `haversineKm` | — |
| 78 | class | `Rec` | — |
| 195 | fun | `med` | — |
| 204 | fun | `avg` | — |

### `StarPairGeometryTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `StarPairGeometryTest` | — |
| 15 | fun | `rot` | — |
| 26 | fun | `det` | — |

### `StarSolveParamsTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `StarSolveParamsTest` | 星点/解算参数按相机自适应（广角 vs 主摄）。 |
| 16 | fun | `cam` | — |
| 18 | fun | `det` | — |

### `StarVerticalApplyTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `StarVerticalApplyTest` | 仅星光分支垂直修正的落地验证： - 星光会话：Analyzer 加/不加 StarVertical，比较逐帧真值误差（应明显改善）； - 太阳会话：加/不加 StarVertical，findings 应完全一致（证明只作用于星光分支）。 |
| 23 | fun | `projectRoot` | — |
| 32 | fun | `median` | — |

### `StarVerticalGateTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 10 | class | `StarVerticalGateTest` | — |
| 20 | fun | `eval` | — |

### `StarVerticalGridTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | class | `StarVerticalGridTest` | 用 Analyzer 自身管线挑选"仅星光垂直修正"候选值： 对每个候选 dt 跑同一批星光会话，比较逐帧真值误差（中位/平均）。 输出表供选择默认值，不改配置。 |
| 20 | fun | `root` | — |

### `StarVerticalRefitTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 18 | class | `StarVerticalRefitTest` | 固定新外参（1.37° 手眼）后重拟星垂。 |

### `StarZenithFitTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 25 | class | `StarZenithFitTest` | 回归 star-positioning 2026-12-21 修复的星垂拟合坐标系 bug： - 星解 rotation 是 camera→ICRS，真值天顶 upTod 是 TOD；必须 rotTod = P_icrsToTod(jdTt)·rotation 再转回相机系。 - 旧写法直接用 ICRS 的 rotationᵀ 作用 TOD 天顶，漏掉 ~0.35° 岁差/章动（随天区/日期变化）。 |

### `StarZenithTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | class | `StarZenithTest` | 星空姿态能否当"天顶真值"：用星图求解的相机姿态反算天顶（不依赖重力）， 与 IMU 天顶比较。可验证新外参，也为"新数据用星空即可"提供依据。 |
| 28 | fun | `projectRoot` | — |
| 38 | fun | `zenithIcrs` | 天顶在 ICRS 的方向（忽略视差/极移，角秒级精度足够）。 |

### `Sun1220FixTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `Sun1220FixTest` | 2026-12-20 太阳包回归（真机数据）： - 103913 旧实现选错上午/下午分支（05:17Z），修复后应选离设备钟近的 02:32Z 分支； - 两包的机头方位应在同一量级（旧实现一包 332°、一包 5.2°）； - 竖持姿态必须在 notes 里给出警告（+Y 仰角 > 60°）。 数据：field-inbox-new-20261220/（从手机拉的原始包）。 |
| 27 | class | `Pick` | — |
| 29 | fun | `run` | — |

### `SunAnalyzerTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `SunAnalyzerTest` | 太阳采集包的离线分析验证：圆面拟合 → 高度角 → 残差 / 联合定位。 |

### `SunEphemerisUpgradeTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `SunEphemerisUpgradeTest` | 太阳星历升级验证： 1) 复现 Meeus 例 25.b（1992-10-13.0 TD）：视黄经 199.90895°、R=0.99760775 AU； 2) 与旧版（UTC 平黄经、无章动/光行差）在生产时间点对比，确认改动量级合理（<0.02°）。 |
| 17 | fun | `apparentSun` | — |
| 35 | fun | `oldSunRaDec` | 旧实现（升级前）：UTC + 平黄经几何位置。 |

### `SunFitDiskDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 10 | class | `SunFitDiskDebugTest` | — |

### `SunFixRealDataTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `SunFixRealDataTest` | 用真机太阳帧验证 SunFix 的**检测 + 几何**链路。 背景：采集时误把 ISO 夹到 400（预览是 3200），帧整体暗 8 倍、峰值只有 0.107， 检测器正确地找不到日面。这里把亮度 ×8 模拟"正确的 ISO"， 检查 SunFix 能否解出与真值一致的时间（真值来自包里的 wall_clock_utc_ms）。 |

### `SunFixTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 24 | class | `SunFixTest` | SunFix 端到端合成验证：造一帧"相机正对太阳"的图（已知姿态、已知时刻）， 看解出来的真北方位与 UTC 是否回到真值。 |
| 31 | fun | `mv` | — |
| 37 | fun | `cross` | — |
| 43 | fun | `unit` | — |

### `SunSessionDiagTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `SunSessionDiagTest` | 太阳采集包诊断：太阳当时在哪（高度/方位）、相机朝哪（IMU）、太阳是否在视场内。 |

### `SyntheticDemoTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `SyntheticDemoTest` | 合成样例必须稳定可解算。 2026-11-19 的现场包 `synthetic-20261119-004933.zip` 解不出来： 样例用 `System.currentTimeMillis()` 生成，随一天中的时间变化，有时指向星稀天区。 现在固定到 [SyntheticSession.DEMO_UTC_MS]（天鹅座/银河在天顶附近），并用本测试守住。 |

### `SyntheticSolveTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 19 | object | `Fixtures` | 共享夹具：星表只加载一次，索引只构建一次。 |
| 34 | class | `SyntheticSolveTest` | — |
| 36 | fun | `runScene` | — |
| 132 | fun | `rotationErrorDeg` | — |

### `TestBundleTools.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | object | `TestBundleTools` | 测试辅助：复制一份采集包，把帧曝光元数据改成指定值（图像/IMU 原样保留）。 |
| 12 | fun | `repackWithExposure` | — |

### `ThresholdExperimentTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 15 | class | `ThresholdExperimentTest` | 对照实验：阈值 × 中值预滤波，对三组三脚架真机数据的最优组合。 |

### `TimeOffsetTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 17 | class | `TimeOffsetTest` | 诊断：扫时间偏移，找能让定位落回真值的 Δt（检验是否时钟偏差）。 |

### `TwoBodyCalibTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 23 | class | `TwoBodyCalibTest` | 两体天顶拟合：用已有的日月采集包跑一遍，看能不能解出天顶偏差。 |

### `TwoBodyHdrTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 26 | class | `TwoBodyHdrTest` | HDR 批次的两体解算： - 短曝光帧（2 ms）取**月亮**中心（饱和膨胀小、中心准）； - 长曝光帧（1 s）取**土星**（2 ms 拍不到，1 s 能看到；月亮的饱和光斑在长曝光里偏心，不用它定心）； - 同一三脚架 → 相机姿态不变，可以把"短帧月亮"和"长帧土星"配对成一次两体观测； - 多组（1 小时内隔 5 分钟）合并 → 两体姿态定位。 |
| 28 | fun | `projectRoot` | — |
| 57 | class | `FrameInfo` | — |

### `TwoBodyMultiSessionTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `TwoBodyMultiSessionTest` | 跨会话的两体姿态定位：把同一晚（同一三脚架）多组采集包的"月亮+行星"观测合并， 做 Wahba 姿态 + 定位（两体单次观测退化，需要 ≥5 分钟时间跨度）。 |
| 22 | fun | `projectRoot` | — |

### `TwoBodySessionTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | class | `TwoBodySessionTest` | 19:00 两组月亮+土星数据的两体分析输出。 |

### `TwoBodyTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `TwoBodyTest` | 两体姿态约束定位的合成数据验证。 |
| 22 | fun | `enu` | — |
| 28 | fun | `rotation` | 欧拉角 Z-Y-X 构造旋转矩阵 R（ENU→相机）。 |
| 49 | fun | `enuOf` | — |
| 66 | fun | `perturb` | — |
| 94 | fun | `enuOf` | — |
| 99 | fun | `perturb` | — |

### `VerticalCeilingTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 33 | class | `VerticalCeilingTest` | 垂直基准标定的"上限"评估（不需要拍摄）： 用旧星光会话 + GNSS 真值，拟合一个**设备系**天顶倾角修正 dt， 看单历元定位误差最好能压到多少，并用"留一组会话交叉验证"检验可迁移性。 这不是要写进 App 的标定，只是回答：值不值得专门去拍多朝向数据做垂直基准标定。 |
| 35 | fun | `projectRoot` | — |
| 44 | fun | `dot` | — |
| 45 | fun | `matVec` | — |
| 50 | fun | `matMul` | — |
| 59 | fun | `inv3` | — |
| 76 | fun | `extrinsicMatrix` | — |
| 90 | fun | `deviceToCamera` | — |
| 95 | fun | `haversineKm` | — |
| 105 | class | `EvalFrame` | — |
| 117 | fun | `solve3` | — |
| 134 | fun | `enuError` | ENU 误差（km）：(east, north) |
| 146 | fun | `correctedUp` | 用设备系倾角 dt 修正，返回修正后的相机系 up |
| 157 | fun | `correctedUpCam` | 注意：correctedUp 返回的是设备系修正后的 up；还需要乘回 E⁻¹（即 M_ext·M_dev） |
| 172 | fun | `fitDt` | 拟合全局 dt（设备系小倾角），最小化位置误差平方和。 |
| 174 | fun | `residuals` | — |
| 215 | fun | `medians` | — |

### `VerticalDatumEvalTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 33 | class | `VerticalDatumEvalTest` | 用今天的水镜数据拟合"垂直基准修正"，再跑之前夜间星光会话，看定位误差变化。 做法： 1) 水镜帧：检测太阳直射像 + 反射像 → n_mirror = unit(u_direct − u_reflected)（图像自定天顶）； 2) 同一帧 IMU 给 upBase（当前外参下）→ 拟合一个小旋转 w（相机系），使 R(w)·upBase ≈ n_mirror； 3) 对旧星光会话逐帧解姿态，位置解算分别用 upBase 与修正后的  |
| 35 | fun | `projectRoot` | — |
| 44 | fun | `dot` | — |
| 45 | fun | `cross` | — |
| 50 | fun | `rotate` | — |
| 53 | fun | `crossMatrix` | — |
| 60 | fun | `boxMean` | 盒均值 + 局部极大。 |
| 90 | fun | `median` | — |
| 97 | class | `MirrorHit` | 检测水镜对：返回 (n_mirror, upBase, 残差度, 直射像素, 反射像素, 反射亮度σ)。 |
| 99 | fun | `detectMirrorPair` | — |
| 148 | class | `MirrorSession` | ---------- 1) 水镜帧 → (upBase, n_mirror) ---------- |
| 239 | class | `EvalFrame` | 收集帧（姿态只需解一次），然后扫不同修正强度 λ |
| 327 | fun | `solve3` | — |
| 343 | fun | `haversineKm` | — |

### `VerticalRevalidateTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 35 | class | `VerticalRevalidateTest` | 把"设备系垂直修正 dt"合成进外参矩阵（不改 App 配置），离线复验： M' = M_ext · M_dev · R(dt) · M_dev⁻¹ 对比 旧外参 / 新外参 在旧星光会话上的定位误差，并做留一会话交叉验证。 只输出数据，不写配置文件、不生成 APK。 |
| 37 | fun | `projectRoot` | — |
| 46 | fun | `dot` | — |
| 47 | fun | `matVec` | — |
| 52 | fun | `matMul` | — |
| 61 | fun | `matT` | — |
| 63 | fun | `inv3` | — |
| 80 | fun | `extMatrix` | — |
| 94 | fun | `rotSmall` | — |
| 101 | fun | `composeFlat` | M' = M_ext · M_dev · R(dt) · M_dev⁻¹，转成 9 元行优先。 |
| 112 | fun | `haversineKm` | — |
| 122 | fun | `solve3` | — |
| 138 | class | `FrameRec` | — |
| 152 | fun | `err` | — |
| 163 | fun | `km` | — |
| 166 | fun | `fitDt` | 拟合 dt：用旧外参的 upBase，最小化位置误差平方和。 |
| 172 | fun | `upCorr` | — |
| 185 | fun | `res` | — |
| 225 | fun | `evalAll` | — |
| 238 | fun | `summary` | — |

### `VerticalSunMoonHoldoutTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 22 | class | `VerticalSunMoonHoldoutTest` | 垂直修正（dt）对"太阳/月亮高度"路径的留出集复验： 同一组日/月会话，分别用旧外参与"dt 合成后的新外参"跑 FieldAnalyzer， 对比 findings 里的"高度残差 均值"。 dt 来自 VerticalRevalidateTest（星位拟合肥合，2026-11-24）： dt = (3.964, 1.129, -4.635)° M' = M_ext · M_dev · R(dt) · M_dev⁻¹ 只输出数据，不 |
| 24 | fun | `projectRoot` | — |
| 33 | fun | `matMul` | — |
| 42 | fun | `matT` | — |
| 45 | fun | `extMatrix` | — |
| 59 | fun | `composedConfig` | — |
| 78 | fun | `resid` | — |

### `WaterMirrorDiagTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 21 | class | `WaterMirrorDiagTest` | 水镜（太阳）数据诊断： - 直接像 = 最亮点（已装滤镜的太阳）； - 反射像 = 屏蔽太阳后次亮点（水面反光，暗很多）； - 用镜像关系求天顶/太阳视高度，与星历比较。 |
| 23 | fun | `projectRoot` | — |
| 33 | fun | `peak` | 盒均值峰值（半径 r），返回 (cx, cy, peakMean)。 |

### `WideAngleDebugTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 14 | class | `WideAngleDebugTest` | 广角（camera 3）会话 0 匹配诊断：星检测质量 + 参数组合尝试。 |
| 16 | fun | `projectRoot` | — |

### `WideAngleProdTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 12 | class | `WideAngleProdTest` | 广角会话在生产路径（Analyzer 自适应参数）下的星解情况。 |

### `WideExtrinsicFitTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 11 | class | `WideExtrinsicFitTest` | 用广角标定会话（camera 3）跑一次手眼外参估计。 |

### `ZenithErrorModelTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 20 | class | `ZenithErrorModelTest` | — |
| 21 | fun | `frame` | — |
| 37 | fun | `pkg` | — |

### `ZenithFrameTest.kt`

| 行 | 类型 | 符号 | 摘要 |
|---:|---|---|---|
| 16 | class | `ZenithFrameTest` | TOD 天顶赤纬就是天文/大地纬度；PositionSolver 不能再做一次地心→大地转换。 |
