# 北辰星图（Gyro Harness）1.64.0 — 发布说明（草稿，供 GitHub Releases 使用）

- 包名：`com.dsh.gyroharness`
- 版本：`1.64.0`（versionCode `148`）
- 最低/目标 SDK：30 / 37
- 应用名：北辰星图
- 发布 APK：`gyroharness-1.64.0-release.apk`（60,303,267 bytes）
- SHA-256（APK）：`7ACEFECA45F02AF8A291CDCB33498E58224568A70F1FB2CB730035CA31059763`
- 签名：APK Signature Scheme v2（`apksigner verify` 通过）；证书 DN `CN=Gyro Harness Release, OU=Android, O=GoldenPants2011, C=CN`；证书 SHA-256 `D2:F7:52:90:41:68:38:D4:F0:2F:CF:AF:5B:95:FF:1F:E8:D4:24:F2:F5:DB:EF:4E:96:41:62:F7:FE:29:AA:E7`
- 注意：正式发布签名与此前 debug/field 签名不同，无法覆盖安装旧 debug 版；升级前请先备份需要保留的本地采集包/设置，再卸载旧 debug 包安装本 release 包。keystore 与密码位于项目外并需离线备份。

## 本版要点

- 星图定北 / 盲对时链路修复：TOD 参考系与岁差方向、重力窗口锚定曝光中点+陀螺补偿；历史 7 份 12/22 星包对时平均 |误差| 134.4 s → 20.4 s（−85%），天顶赤纬误差 0.261°→0.081°。
- 日月对时：`SunFix/MoonFix` 无星解帧自动回退 `gravityAt` 天顶（修复新 Analyzer 下日月帧被跳过）；NASA/JPL **DE440s** 内置自动安装校验（失败回退 Meeus/根数），太阳历史 4 包平均 |误差| 244.8 s → 98.5 s（−60%）。
- 默认 **hybrid 星表**（HYG v4.1 自行传播至 J2026.5，运行时继续传播；J2000/J2016 保留）；星历状态进入首页状态聚合。
- 电子罗盘修复：磁北优先 raw accel+mag，仅退化时回退系统 rotation vector；可锁定解算真北，磁场异常提示。
- 标定：任意姿态 IMU 零偏拟合；当前 active profile 默认解算（外参 1.169°+星垂 0.054°）；成对 Profile 管理/切换；垂线外参采集/评估、星垂评估、内参点阵导出/打印/12 帧采集；内参来源与 HAL/RAW 缩放说明。
- 诊断与界面：天顶误差示意（全屏/翻帧/导出）；全屏 overlay 隐藏底部主标签；统一深色 Material 主题修复弹窗白字问题；原理/使用说明更新。
- PC 离线批量评测脚本 `tools/offline/`（stars/sun/moon/starpair/inspect，多进程 JOB 分片）；星对矢量复核确认其为诊断量、不参与生产结算（详见 [star-pair-vector-review.md](star-pair-vector-review.md)）。
- 公开仓库准备：README 重写、THIRD-PARTY 许可与数据归属补齐、GLOSSARY/GLOSSARY_SYMBOLS 词汇表、FUNCTION_INDEX 全量函数索引、隐私脱敏（真实采集坐标只保留小数点后 1 位：30.8/120.7）与 `.gitignore` 排除 `docs/`、`field-inbox*/`、密钥/本地配置/构建产物；`tools/privacy_audit.py` 公共范围 0 发现。
- 测试：默认全量 89 suites / 235 tests / 1 skipped / 0 failures。

## 尚未验证 / 已知限制

- 当前 cam0 内参为 Camera2 HAL `calibration` 来源，畸变数组全 0；其它 cam 未验证。
- 未在设备上覆盖安装本 release（签名与现有 debug 版不同）；仅验证 v2 签名、证书指纹、包名/版本/内置资产与 APK 字符串隐私扫描。
- 竖持拍摄日月时对重力极敏感，单帧残余对时误差仍可能偏大；详见 README「已知限制」。
- 完整历史离线评测报告与原始数据只保留在本机 `docs/`、`field-inbox*/`，不随仓库/Release 分发。
