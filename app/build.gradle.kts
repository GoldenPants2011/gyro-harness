// SPDX-License-Identifier: GPL-3.0-or-later

import java.io.File
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

// 版本号集中在这里：既进 APK 元数据，也进产物文件名
// 独立副本：陀螺台架自己的版本线，与 star-positioning 无关
val appVersionCode = 152
val appVersionName = "1.64.4"

// Release 签名：密钥与密码只放在项目外（默认 ../../release-keys/keystore.properties，可用环境变量
// GYROHARNESS_KEYSTORE_PROPERTIES 指向其他路径）；也兼容旧的 STARPOS_RELEASE_* 环境变量。
// 仓库内不包含 keystore/password。未找到签名配置时 release 退回 field(debug) 签名，仅供测试。
val releasePropsFile = File(
    System.getenv("GYROHARNESS_KEYSTORE_PROPERTIES")?.takeIf { it.isNotBlank() }
        ?: rootProject.file("../../release-keys/keystore.properties").absolutePath,
)
val releaseProps = Properties().apply {
    if (releasePropsFile.isFile) releasePropsFile.inputStream().use { load(it) }
}
fun releaseValue(envNames: List<String>, key: String): String? =
    envNames.firstNotNullOfOrNull { System.getenv(it)?.takeIf { v -> v.isNotBlank() } }
        ?: releaseProps.getProperty(key)?.takeIf { it.isNotBlank() }
val releaseStore = releaseValue(listOf("GYROHARNESS_RELEASE_STORE_FILE", "STARPOS_RELEASE_STORE_FILE"), "storeFile")
val releaseStorePassword = releaseValue(listOf("GYROHARNESS_RELEASE_STORE_PASSWORD", "STARPOS_RELEASE_STORE_PASSWORD"), "storePassword")
val releaseKeyAlias = releaseValue(listOf("GYROHARNESS_RELEASE_KEY_ALIAS", "STARPOS_RELEASE_KEY_ALIAS"), "keyAlias")
val releaseKeyPassword = releaseValue(listOf("GYROHARNESS_RELEASE_KEY_PASSWORD", "STARPOS_RELEASE_KEY_PASSWORD"), "keyPassword")
val hasReleaseSigning = !releaseStore.isNullOrBlank() && File(releaseStore!!).isFile &&
    !releaseStorePassword.isNullOrBlank() && !releaseKeyAlias.isNullOrBlank() && !releaseKeyPassword.isNullOrBlank()

android {
  namespace = "com.dsh.gyroharness"
  compileSdk = 37

  defaultConfig {
    // ⚠ 与 star-positioning 的 com.dsh.starpos **必须不同**：
    // 相同 applicationId 会让安装覆盖原 App、卸载时连原 App 一起删掉。
    applicationId = "com.dsh.gyroharness"
    minSdk = 30          // 需求 NFR-05：Camera2 / 建议 API 30+
    targetSdk = 37
    versionCode = appVersionCode
    versionName = appVersionName
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    // 现场测试用：没有发布密钥时，release 仍用 debug 签名，方便直接安装（不是正式发布包）
    create("field") {
      storeFile = File(System.getenv("ANDROID_USER_HOME") ?: (System.getProperty("user.home") + "/.android"), "debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
    create("release") {
      if (hasReleaseSigning) {
        storeFile = file(releaseStore!!)
        storePassword = releaseStorePassword
        keyAlias = releaseKeyAlias
        keyPassword = releaseKeyPassword
      }
    }
  }

  buildTypes {
    release {
      signingConfig = if (hasReleaseSigning) signingConfigs.getByName("release") else signingConfigs.getByName("field")
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    buildConfig = true
  }

  packaging {
    resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
  }

  // DE440s SPK 是随机读取的二进制资源：不压缩打包，避免安装包内重复压缩 32 MB。
  androidResources {
    noCompress += "bsp"
  }

  testOptions {
    unitTests.isReturnDefaultValues = true
  }
}

// 默认只跑"快测试"（算法/回归）；field-inbox 全量分析等重测试用 -PfullAnalysis=true 才跑。
// 2026-12-20 提速（此前默认一轮 78 suites / 192 tests ≈ 21 分钟）：
//  1) 之前漏在排除表外的 8 个纯诊断/数值扫描类（0 断言，只 println/写 TSV）占了 90%+ 时间：
//     AllSessionsBlindTimeSweepTest 780 s、ExtrinsicSweepTest 189 s、ExtrinsicCompareTest 113 s、
//     ExtrinsicReprCompareTest 86 s、DeviceBundleDiagTest 71 s、StarVerticalRefitTest 30 s、
//     TwoBodyCalibTest 23 s、ExtrinsicSourceTest 18 s。现在默认不跑；
//     单独跑：-PfullAnalysis=true --tests "com.dsh.gyroharness.XxxTest"
//  2) 并行 fork 数：默认 min(4, CPU/2)（本机 8 核 → 4；以前默认集固定 2、fullAnalysis 反而只有 1）；
//     可用 -PtestForks=N 覆盖（例如 -PtestForks=8）。
//  3) 每个测试 JVM 给 1.5g 堆，避免大数据集 GC 抖动。
tasks.withType<Test>().configureEach {
  val fullAnalysis = (providers.gradleProperty("fullAnalysis").orNull ?: "false").toBoolean()
  val cpus = Runtime.getRuntime().availableProcessors()
  maxParallelForks = (providers.gradleProperty("testForks").orNull?.toIntOrNull()
      ?: minOf(4, maxOf(1, cpus / 2))).coerceAtLeast(1)
  maxHeapSize = "1536m"
  if (!fullAnalysis) {
    exclude(
      "**/FieldInboxReportTest.class",
      "**/MoonJointFixWithMatrixTest.class",
      "**/SessionSummaryTest.class",
      "**/BatchSummaryTest.class",
      "**/DawnCalibTest.class",
      // 诊断/自标定/深度分析类（跑全量真机数据，几分钟到几十分钟）：
      // 单独跑必须带 -PfullAnalysis=true（只给 --tests 不会绕过这里的 exclude）：
      //   .\gradlew.bat :app:testDebugUnitTest -PfullAnalysis=true --tests "com.dsh.gyroharness.XxxTest"
      "**/HandheldImuImpactTest.class",
      "**/JointCalibTest.class",
      "**/LensSelfCalibTest.class",
      "**/StarZenithTest.class",
      "**/AccelMapCalibTest.class",
      "**/AccelMapValidateTest.class",
      "**/ExtrinsicFromTwoBodyTest.class",
      "**/AccelBiasValidateTest.class",
      "**/ExtrinsicRefitValidateTest.class",
      "**/TwoBodyMultiSessionTest.class",
      "**/TwoBodyHdrTest.class",
      "**/TwoBodySessionTest.class",
      "**/MoonSaturnPairTest.class",
      "**/SunSessionDiagTest.class",
      "**/SunAnalyzerTest.class",
      "**/HorizonSessionTest.class",
      "**/FullFieldCsvTest.class",
      "**/WideAngleDebugTest.class",
      "**/WaterMirrorDiagTest.class",
      "**/VerticalDatumEvalTest.class",
      "**/VerticalCeilingTest.class",
      "**/VerticalRevalidateTest.class",
      "**/VerticalSunMoonHoldoutTest.class",
      "**/StarVerticalApplyTest.class",
      "**/StarVerticalGridTest.class",
      "**/J2016EpochTest.class",
      "**/JointSolverSunTest.class",
      "**/DebugStar003438Test.class",
      "**/WideAngleProdTest.class",
      "**/WideExtrinsicFitTest.class",
      // 本副本（陀螺台架）不带 field-inbox 真机数据，这些依赖数据包的用例跳过：
      "**/ExtrinsicRecomputeTest.class",
      "**/HandEyeDiagnoseTest.class",
      "**/StarFrameBiasTest.class",
      "**/SunFitDiskDebugTest.class",
      // 2026-12-20：纯诊断/数值扫描（0 断言，只打印/写 TSV），单是第一个就 13 分钟。
      // 需要时：-PfullAnalysis=true --tests "com.dsh.gyroharness.AllSessionsBlindTimeSweepTest"
      "**/AllSessionsBlindTimeSweepTest.class",
      "**/ExtrinsicSweepTest.class",
      "**/ExtrinsicCompareTest.class",
      "**/ExtrinsicReprCompareTest.class",
      "**/DeviceBundleDiagTest.class",
      "**/StarVerticalRefitTest.class",
      "**/TwoBodyCalibTest.class",
      "**/ExtrinsicSourceTest.class",
    )
  }
}

// 输出文件名带版本号：gyroharness-<versionName>-<buildType>.apk
androidComponents {
  onVariants { variant ->
    variant.outputs.forEach { output ->
      output.outputFileName.set("gyroharness-$appVersionName-${variant.buildType}.apk")
    }
  }
}

dependencies {
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  val composeBom = platform(libs.compose.bom)
  implementation(composeBom)
  implementation(libs.compose.ui)
  implementation(libs.compose.ui.tooling.preview)
  implementation(libs.compose.material3)
  debugImplementation(libs.compose.ui.tooling)

  // 线性代数（Wahba/SVD、协方差特征分解）：算法层保持平台无关
  implementation(libs.commons.math3)

  testImplementation(libs.junit)
  testImplementation(libs.commons.math3)
}



































































































































































































































































// 离线批量评测 CLI（2026-12-24）：纯 JVM，不依赖手机/ADB；tools/offline/*.ps1 调用。
// 用法：.\gradlew.bat :app:offlineEval -PofflineConfig="D:\...\config.txt"
// 任务使用 unit test runtime classpath（含 app debug 类/kotlin stdlib）；CLI 类在 app/src/test/.../offline/。
tasks.register<JavaExec>("offlineEval") {
    group = "verification"
    description = "Offline JVM batch evaluation (stars/sun/moon/starpair/inspect). Use -PofflineConfig=<config.txt>"
    dependsOn("compileDebugUnitTestKotlin")
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    classpath = unitTest.classpath
    mainClass.set("com.dsh.gyroharness.offline.OfflineEvalMain")
    workingDir = rootProject.projectDir
    maxHeapSize = "2g"
    jvmArgs("-Dfile.encoding=UTF-8")
    jvmArgs("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
    systemProperty("file.encoding", "UTF-8")
    systemProperty("offline.classpath", unitTest.classpath.asPath)
    val cfgPath = (project.findProperty("offlineConfig") as? String).orEmpty()
    if (cfgPath.isNotBlank()) args = listOf("--config", cfgPath)
}
