# 星对矢量天顶在结算中有帮助吗？（2026-12-24 代码复核 + 真机数据实测）

结论：**目前不参与生产结算，也帮不了盲对时/寻北；它只是星图姿态与匹配质量的一个辅助诊断量。**

## 1. 代码路径（读代码确认）

1. `FieldAnalyzer.analyze(..., includeStarPairZenith: Boolean = false)`（`app/src/main/kotlin/com/dsh/starpos/field/Analyzer.kt:133-148`）。
2. 星对矢量只在 `if (includeStarPairZenith && truth != null)` 分支计算（Analyzer.kt:310-338）：
   - 用 `plate.matches` 的匹配星，取相机系反投影+折射改正 `camList` 与星表 ICRS 向量 `skyList`；
   - `StarPairGeometry.consensus(camList, skyList, toleranceArcsec=600)` 从两两星对候选姿态中选支持度最高的，得到 `pairSol.rotation`（camera→ICRS）；
   - `pairRtod = Precession.icrsToTod(jdTt) * pairSol.rotation`；
   - **`upTruthTod = V.fromRaDec(context.gast + truth.lon, truth.lat)` 用了 GNSS 真值站点 + 帧时刻的天顶方向**；
   - `upPairCam = transpose(pairRtod) * upTruthTod`（把 GNSS 真天顶用星对姿态转回相机系）；
   - `pairZenithDiffArcsec = angle(upPairCam, transpose(rotTod) * upTruthTod)`，即星对姿态与 Wahba 星图姿态在“真天顶方向”上的夹角。
3. 调用方只有诊断：`ZenithErrorModel.kt:146` 调 `analyze(..., includeStarPairZenith = true)`；`upPairCam / pairSupport / pairTotal / pairZenithDiffArcsec` 只被 `ZenithErrorModel` 与 `ZenithDiagramRenderer` 读取。**`solveBundle`、`SolveChain.fromPlate`、`PositionSolver`、`SunFix/MoonFix` 均未使用 `upPairCam` 或星对旋转**；全项目搜索 `includeStarPairZenith` 仅 Analyzer 定义、ZenithErrorModel 调用；Activity 的 `solveBundle` 调 analyze 时没开该参数（默认 false）。
4. `StarPairGeometry.consensus` 的输入与 Wahba 的 `PlateSolver` 用的都是同一批匹配星像素/星表对应；它不是新的观测量。并且 `upPairCam` 的构造直接用了 GNSS 真值天顶：如果把它再喂给 `SolveChain`，`z = pairRtod * upPairCam = upTruthTod`，解出的 UTC 会回到构造它时用的 `context.gast + truth.lon`，是**循环自证**，不能作为独立时间/方位输入；无 GNSS 的盲对时场景更无法构造 `upTruthTod`。

## 2. 真机实测（`tools/offline/eval-starpair.ps1` 跑 7 份 12/22 星包，新 active 标定 ext1.169°+sv0.054°）

输出：`docs/diagnostics/offline-starpair-20261224/star_frames.csv`、`summary.txt`。

| 指标 | 结果 |
|---|---:|
| 有效星帧 / 包 | 7 / 7 |
| 星对支持数 / 总对数 | **46 / 46**（每帧都全支持：005013 8/8、005334 6/6、005357 9/9、005846 6/6 等） |
| 星对姿态 vs Wahba 姿态的天顶方向差 pair_diff_arcsec | 均值 **38.6″**，中位 29.6″，最小 4.9″，最大 95.0″ |
| 常规对时误差 mean \|dt_frame\| | 20.44 s（rms 87.1″，天顶赤纬误差 0.082°） |

## 3. 判断

- **对计算时间/真北：没有帮助（当前未参与，也不能独立参与）**。星对矢量没有提供独立于星像和 GNSS 真值的新信息；最大 95″ 的星对-Wahba 差对应约 6 s 时间量级（15″/s），但这不是可直接扣除的偏差，只是两个用同一批星点得到的姿态估计之差。当前 20.4 s 对时误差来自标定/重力/像素重心等，不是星对能修正的。
- **对质量诊断/稳健性：有一定价值**。7/7 帧支持数=总对数，pair-Wahba 差均值 38.6″（与 rms 87″ 同量级、大多比 rms 小），说明星对几何与 Wahba 解自洽；当 `pairSupport/pairTotal` 低或 `pair_diff` 异常大时，可作为星点匹配/姿态错误的告警（例如错配、拖尾、畸变/内参异常）。这也正是天顶误差示意里紫色菱形的用途。
- **若想让它在结算里“有帮助”**，需要改造成不依赖 GNSS 真值天顶的用法，例如：只用 `StarPairGeometry.consensus` 的旋转替代/补充 `PlateSolver` 的 Wahba 旋转（两者用同样的 matched stars，可能改善鲁棒性或作交叉校验），但仍要配合重力/标定后天顶才能求时/北；本次没有证据表明这样能降低对时误差，且现网生产未采用。因此建议保持它作为诊断/审计项，不纳入主解算。
