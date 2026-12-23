# 第三方组件与数据（Third-Party Notices）

本文件记录北辰星图（Gyro Harness）仓库与发布 APK 中包含或依赖的第三方作品及其许可。分发源码或二进制时，请一并保留 [LICENSE](LICENSE)、本文件与数据来源/归属说明。

本项目**代码**的许可是 **GNU General Public License v3.0 or later（GPL-3.0-or-later）**，见 [LICENSE](LICENSE)。仓库中第三方数据/素材的许可相互独立，见下。

---

## 1. 随仓库与 APK 分发的数据/素材

### 1.1 HYG Database v4.1 星表

| 项 | 内容 |
|---|---|
| 文件 | `catalog/hygdata_v41.csv`（34 MB 源数据） |
| 作者 | David Nash / astronexus |
| 来源 | <https://github.com/astronexus/HYG-Database> |
| 许可 | **CC BY-SA 4.0** — <https://creativecommons.org/licenses/by-sa/4.0/> |

派生的星表二进制（均由 `catalog/build_catalog.py` 从 HYG v4.1 生成，随 APK 内嵌于 `assets/`）：

| 文件 | 来源与修改说明 | 许可 |
|---|---|---|
| `app/src/main/assets/stars.bin` | HYG v4.1 的 J2000 原始位置（保留自行 `pmra/pmdec`），二进制打包 | **CC BY-SA 4.0** |
| `app/src/main/assets/stars-hybrid.bin` | HYG v4.1 衍生：将位置按自行传播到 **J2026.5**（参考历元 JD 2461224.625），保留 `pmra/pmdec` 供运行时继续传播；生产默认 | **CC BY-SA 4.0** |
| `app/src/main/assets/stars-j2016.bin` | HYG v4.1 衍生：将位置按自行传播到 **J2016.0**（参考历元 JD 2457389.0），保留作对照/兼容 | **CC BY-SA 4.0** |

> **ShareAlike**：APK 内嵌了 HYG 衍生数据，再分发 APK 时数据部分仍需保留署名、许可链接与修改说明，并以 CC BY-SA 4.0 授权。CC 已声明 CC BY-SA 4.0 与 GPLv3 单向兼容（CC BY-SA 4.0 作品可并入 GPLv3 作品），因此与 GPL-3.0 代码一起分发合规。

### 1.2 NASA/JPL DE440s 行星/月球历表

| 项 | 内容 |
|---|---|
| 文件 | `app/src/main/assets/de440s.bsp`（32,726,016 bytes；APK 以未压缩 store 方式打包） |
| 说明文件 | `app/src/main/assets/de440s-NOTICE.md`（随 APK 分发） |
| SHA-256 | `c1c7feeab882263fc493a9d5a5b2ddd71b54826cdf65d8d17a76126b260a49f2` |
| MD5（NAIF 发布校验） | `3917ee56769db332790c751e2168843d` |
| 覆盖 | 约 1849-12-26 至 2150-01-22；NAIF SPK Type 2 Chebyshev 段 |
| 来源 | NASA/JPL Solar System Dynamics：<https://ssd.jpl.nasa.gov/ftp/eph/planets/bsp/de440s.bsp>（经 npm `@node-jhora/ephe@440.3.0` 镜像仅提取未经修改的原始 NASA 数据文件；未复制/使用该 npm 包装的 JavaScript 代码，其自身许可证不适用于 NASA 数据） |
| 许可 | **U.S. Government public domain**（NASA/JPL 数据文件；可离线使用、复制、随 APK 再分发并保留来源/引用） |

建议引用：R. S. Park, W. M. Folkner, J. G. Williams, D. H. Boggs, “The JPL Planetary and Lunar Ephemerides DE440 and DE441”, *The Astronomical Journal* 161:105 (2021), <https://doi.org/10.3847/1538-3881/abd414>.

DE440s 数据独立于本项目 GPL 代码与 HYG 星表数据；`EphemerisProvider` 在 kernel 不可用时回退旧 Meeus/根数模型。

### 1.3 内参点阵图与素材

| 文件 | 来源/说明 | 许可 |
|---|---|---|
| `calibration-pattern/dot-grid-9x13-20mm-A4.pdf` / `.png`；`app/src/main/assets/calibration-pattern/` 同名文件 | 项目自制/上游 star-positioning 的 `tools/make_dot_grid_a4.py` 程序生成：A4、9×13 点、20 mm 间距、点径 3.6 mm（源文件与 APK 资产一致） | GPL-3.0-or-later |
| `app/src/main/res/mipmap-*/*.webp`、`ic_launcher_*`、`ic_logo_bolt.xml`、`ic_starpos_logo.xml` | 项目应用图标/矢量素材 | GPL-3.0-or-later |
| `app/src/main/res/drawable/dsh_badge.png` | DeepSeek Harness 徽标；按其来源项目条款使用，**不在本项目 GPL-3.0 授权范围内** | 来源项目条款 |

> 本仓库**不包含**上游/本机 `docs/ui/*.png` 真机截图、`docs/` 诊断图片或任何 `field-inbox*/` 现场采集数据（均已由 `.gitignore` 排除，只保留本地）。

---

## 2. 代码依赖（Gradle；不随源码仓库分发依赖源码）

| 依赖 | 许可/用途 |
|---|---|
| AndroidX：core-ktx、activity-compose、lifecycle-runtime-compose、Compose UI、Compose Material3 | Apache-2.0（随 APK 运行时） |
| Kotlin 标准库 | Apache-2.0 |
| Apache Commons Math3 3.6.1 | Apache-2.0；对称矩阵特征值分解等（`ArbitraryPoseBiasCalibration` / `Linear`） |
| JUnit 4.13.2（**仅测试**） | EPL-1.0（不进入发布产物） |
| Gradle Wrapper（`gradle/wrapper/gradle-wrapper.jar`） | Apache-2.0 |

> Apache-2.0 与 GPLv3 兼容，因此上述运行时依赖可与本项目一起分发；JUnit 仅测试。

项目内 Python 工具（`tools/calibrate_intrinsics.py` 等）为 GPL-3.0-or-later（SPDX 头），运行时依赖用户环境中的 Python 标准库与 `cv2`/`numpy`（OpenCV 为 Apache-2.0、NumPy 为 BSD-3-Clause）；这些第三方 Python 包未随仓库打包。

---

## 3. 本项目自制代码与素材

- 全部 Kotlin 源码（`app/src/main/kotlin/**`、`app/src/test/kotlin/**`）与 Python/ PowerShell 工具：GPL-3.0-or-later，源码带 SPDX 头（新工具按项目约定）；原创算法包括星图/星对姿态、全天/地平/站心星历封装、重力窗口与陀螺补偿、岁差方向修正、SolveChain、任意姿态零偏 LM 拟合、星垂/Profile、天顶误差示意、离线评测 CLI 等。
- `app/src/main/assets/de440s-NOTICE.md`、`THIRD-PARTY.md`、`README.md`、`GLOSSARY.md`、`FUNCTION_INDEX.md`、`PROGRESS.md` 等文档为本项目原创（GPL-3.0-or-later；引用第三方名称/URL/论文题录仅作归属与许可说明，不改变各自许可）。
- Release APK 为本项目源码的构建产物（内含 GPL 代码、HYG 衍生星表与 NASA DE440s 数据）；再分发时请同时保留本文件、LICENSE、README 与数据来源/归属说明。

本项目由 `star-positioning`（同一作者，GPL-3.0-or-later）演化而来；上游的许可与第三方声明与本文件原则一致。

---

## 4. 署名示例

```text
北辰星图（Gyro Harness）
Copyright (C) 2026 GoldenPants2011 — licensed under GNU GPL v3.0 or later.
Based on Star Position (https://github.com/GoldenPants2011/star-positioning).

This product includes data from the HYG Database v4.1 by David Nash,
licensed under CC BY-SA 4.0 (https://creativecommons.org/licenses/by-sa/4.0/).
The derived star catalogs (stars.bin, stars-hybrid.bin, stars-j2016.bin)
are modified HYG data: proper motions propagated to J2000/J2026.5/J2016.0
and converted to a binary format; runtime propagation continues to each frame epoch.

This product includes NASA/JPL DE440s planetary and lunar ephemeris data,
a U.S. Government public-domain work. Source: NASA/JPL Solar System Dynamics,
https://ssd.jpl.nasa.gov/ftp/eph/planets/bsp/de440s.bsp
Citation: R. S. Park, W. M. Folkner, J. G. Williams, D. H. Boggs,
"The JPL Planetary and Lunar Ephemerides DE440 and DE441",
The Astronomical Journal 161:105 (2021), https://doi.org/10.3847/1538-3881/abd414
```
