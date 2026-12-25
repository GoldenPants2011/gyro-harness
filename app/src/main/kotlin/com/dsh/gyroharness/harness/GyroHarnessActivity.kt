// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.graphics.SurfaceTexture
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.dsh.gyroharness.BuildConfig
import com.dsh.gyroharness.R
import com.dsh.gyroharness.android.AccelBiasStore
import com.dsh.gyroharness.android.CatalogHolder
import com.dsh.gyroharness.android.DiagLog
import com.dsh.gyroharness.android.FieldSessionController
import com.dsh.gyroharness.android.GnssRecorder
import com.dsh.gyroharness.android.StarCamera
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.ui.AppBg
import com.dsh.gyroharness.ui.AppAccent
import com.dsh.gyroharness.ui.AppBad
import com.dsh.gyroharness.ui.AppCard
import com.dsh.gyroharness.ui.AppCard2
import com.dsh.gyroharness.ui.AppDim
import com.dsh.gyroharness.ui.AppText
import com.dsh.gyroharness.ui.BottomNavBar
import com.dsh.gyroharness.ui.CalibScreen
import com.dsh.gyroharness.ui.HarnessScreen
import com.dsh.gyroharness.ui.HarnessMaterialTheme
import com.dsh.gyroharness.ui.HomeHubScreen
import com.dsh.gyroharness.ui.HoldScreen
import com.dsh.gyroharness.ui.HubStatusSnapshot
import com.dsh.gyroharness.ui.NorthScreen
import com.dsh.gyroharness.ui.SensorsScreen
import com.dsh.gyroharness.ui.SettingsHubScreen
import com.dsh.gyroharness.ui.StarFixScreen
import com.dsh.gyroharness.ui.applyTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/**
 * 北辰星图主界面。
 *
 * 页面：-1 首页 / 0 台架 / 1 寻北 / 2 守北 / 3 星图 / 4 陀螺罗盘 / 5 设置 / 6 标定
 * 传感器全部在独立 HandlerThread 上接收，积分直接用 SensorEvent.timestamp。
 */
class GyroHarnessActivity : ComponentActivity(), SensorEventListener, TextureView.SurfaceTextureListener {

    // ---------------- 会话 ----------------
    private val bench = GyroHarnessSession()
    private val north = GyroNorthSession()
    private val hold = HoldSession()
    /** 罗盘页专用会话：不做锁定/声明，保证指针始终来自传感器。 */
    private val compass = HoldSession()
    /** 罗盘页是否把指针锁定到解算方位（true=蓝针/真北，false=红针/磁北）。 */
    private val needleLocked = mutableStateOf(false)
    /** 锁定时记录的解算方位与来源。 */
    private var lockedAzDeg = Double.NaN
    private var lockedFrom = ""

    /** 解算结果的采集时刻距今多少分钟（<0 表示无结果）。 */
    private fun resultAgeMin(): Double {
        val t = solvedUtcMs.value ?: return -1.0
        return (System.currentTimeMillis() - t) / 60_000.0
    }

    /** 方位是否已退化（采集超过 5 分钟；历史包解算只应参考时间）。 */
    private fun resultStale(): Boolean {
        val a = resultAgeMin()
        return a >= 0.0 && a > 5.0
    }

    /** 人类可读的采集时距：「12 分钟前 / 3.2 小时前 / 4.1 天前」。 */
    private fun resultAgeText(): String {
        val a = resultAgeMin()
        if (a < 0) return "—"
        return when {
            a < 1 -> "不到 1 分钟前"
            a < 60 -> "%.0f 分钟前".format(a)
            a < 60 * 24 -> "%.1f 小时前".format(a / 60.0)
            else -> "%.1f 天前".format(a / (60.0 * 24))
        }
    }

    private fun lockNeedleToResult() {
        val r = starResult.value ?: return
        if (resultSteep.value) {
            android.widget.Toast.makeText(
                this@GyroHarnessActivity,
                "这次拍摄时手机近乎竖持（机头接近天顶）：机头方位对倾角极敏感，不能作为真北基准；请水平持机重测",
                android.widget.Toast.LENGTH_LONG,
            ).show()
            return
        }
        lockedAzDeg = r.northAzDeg
        lockedFrom = lastSolvedZip?.substringAfterLast("/") ?: "解算结果"
        compass.reset()
        compass.declaredAzDeg = r.northAzDeg
        compass.lock(SystemClock.elapsedRealtimeNanos())
        needleLocked.value = true
    }

    private fun unlockNeedle() {
        compass.reset()
        needleLocked.value = false
        lockedAzDeg = Double.NaN
        lockedFrom = ""
    }
    private val northHold by lazy { HoldSession(HoldSession.Params(stillGateMs = 0)) }
    private val northUntilMs = mutableStateOf(0L)

    /** 拍摄时刻的姿态书签（相对方位 + 当时积分间隙数）；解算结果只能与对应包绑定。 */
    private data class NorthCaptureMark(val azimuthDeg: Double, val gaps: Int)
    private val northMarks = LinkedHashMap<String, NorthCaptureMark>()
    private var pendingNorthMark: NorthCaptureMark? = null
    private var northBaseZipName: String? = null

    /**
     * 按下快门时开始/继续连续跟踪姿态，并在拍摄时刻记书签。
     * 不能等到解算完成才 lock：那时用户可能已把手机放平/转动，lock 会把当前姿态当成拍摄姿态。
     */
    private fun beginNorthTrackingForCapture() {
        northUntilMs.value = 0L
        northBaseZipName = fieldState.value.bundleZip?.name
        pendingNorthMark = null
        val continuous = northHold.isTracking && northHold.integrationGaps() == 0
        if (!continuous) {
            northHold.reset()
            northMarks.clear()
            northHold.declaredAzDeg = Double.NaN
            northHold.lock(SystemClock.elapsedRealtimeNanos())
        }
        val az = northHold.trackAzimuthDeg()
        if (!az.isNaN()) {
            pendingNorthMark = NorthCaptureMark(az, northHold.integrationGaps())
        }
    }

    /**
     * 把解算出的“拍摄姿态真北”换算到当前手机姿态并开启 60 s 北向指示。
     * 必须存在同一包的拍摄书签且陀螺从拍摄到当前无间隙；否则返回 false，绝不拿拍摄方位冒充当前方位。
     */
    private fun activateNorthForResult(northAzDeg: Double, zipName: String?): Boolean {
        val name = zipName ?: return false
        var mark = northMarks[name]
        if (mark == null) {
            // 极端竞态兜底：打包状态尚未回流到 UI 时用户已点了“解算最新包”。
            // 新包名带时间戳且按字典序晚于拍摄前的旧包，只把待绑定书签交给这样的新包。
            val pm = pendingNorthMark
            if (pm != null && name != northBaseZipName && name > (northBaseZipName ?: "")) {
                northMarks[name] = pm
                pendingNorthMark = null
                mark = pm
            }
        }
        mark ?: return false
        if (!northHold.isTracking || northHold.integrationGaps() != mark.gaps) return false
        if (!northHold.declareNorthAtMark(northAzDeg, mark.azimuthDeg)) return false
        northUntilMs.value = System.currentTimeMillis() + 60_000L
        return true
    }

    /** 当前姿态真北（用于“去守北”带过去），无法连续换算时返回 NaN。 */
    private fun trackedCurrentAzimuth(northAzDeg: Double, zipName: String?): Double {
        val mark = zipName?.let { northMarks[it] } ?: return Double.NaN
        if (!northHold.isTracking || northHold.integrationGaps() != mark.gaps) return Double.NaN
        if (!northHold.declareNorthAtMark(northAzDeg, mark.azimuthDeg)) return Double.NaN
        return northHold.trueAzimuthDeg()
    }

    private var gyroScale = 1.0
    private var deviceCalib: DeviceCalib? = null
    private val notice = mutableStateOf<String?>(null)
    private val benchPath = mutableStateOf<String?>(null)
    private val benchExportError = mutableStateOf<String?>(null)
    private val northPath = mutableStateOf<String?>(null)
    private val holdPath = mutableStateOf<String?>(null)
    private var holdExported = false
    private var northExported = false

    private val nightMode = mutableStateOf(false)
    private val colorAssist = mutableStateOf(false)
    private val themeKey = mutableStateOf(0)

    /** -1 首页, 0 台架, 1 寻北, 2 守北, 3 星图, 4 陀螺罗盘, 5 设置, 6 标定 */
    private val mode = mutableStateOf(-1)

    // ---------------- 星图 ----------------
    private val fieldCtrlLazy = lazy { FieldSessionController(this) }
    private val fieldCtrl by fieldCtrlLazy
    private val starCameraLazy = lazy { StarCamera(this) }
    private val starCamera by starCameraLazy
    private val fieldState = mutableStateOf(fieldCtrl.state.value)
    private val exposureNs = mutableStateOf(1_000_000_000L)
    private val isoState = mutableStateOf(3200)
    private var previewView: TextureView? = null
    private val starBusy = mutableStateOf(false)
    private val starResult = mutableStateOf<StarFix.Result?>(null)
    /** 最近一次解算所用采集的时刻（UTC ms），用于"方位新鲜度"判断。 */
    private val solvedUtcMs = mutableStateOf<Long?>(null)
    private val starError = mutableStateOf<String?>(null)
    private val starLat = mutableStateOf(31.2)
    private val starLon = mutableStateOf(121.5)
    /** 常用站点列表（持久化在 filesDir/sites.json）。 */
    private val sites = mutableStateOf<List<com.dsh.gyroharness.field.SiteEntry>>(emptyList())
    /** 参考 GNSS 站点解算值（包内有可信 GNSS 真值时，用真值坐标当站点再解一遍；与主结果对照）。 */
    private val refResult = mutableStateOf<StarFix.Result?>(null)
    private val refLat = mutableStateOf(Double.NaN)
    private val refLon = mutableStateOf(Double.NaN)
    /** 最近一次解算的拍摄姿态是否"竖持"（机头接近天顶 → 机头方位不可靠）。 */
    private val resultSteep = mutableStateOf(false)
    private var lastSolvedZip: String? = null
    private var lastAccelCal: DoubleArray? = null

    /** 一次 solveBundle 的产出（当前站点结果 / 错误 / 参考 GNSS 结果）。 */
    private class SolveOutcome(
        val result: StarFix.Result?,
        val error: String?,
        val refResult: StarFix.Result? = null,
        val refLat: Double? = null,
        val refLon: Double? = null,
        /** 拍摄时设备 +Y（机头）仰角 > 60°：机头方位对倾角极敏感，不宜用于北向指示/守北。 */
        val steep: Boolean = false,
    )

    // ---------------- 采集包 / 联解 ----------------
    private val jointText = mutableStateOf<String?>(null)
    private val bundles = mutableStateOf<List<File>>(emptyList())
    private val selectedBundles = mutableStateOf<Set<String>>(emptySet())
    private val jointRows = mutableStateOf<List<Triple<String, Double, Double>>>(emptyList())
    /** 从状态聚合「看会话」跳到星图页时自动打开「采集包与解算」全屏弹窗。 */
    private val openBundleSheetOnEnter = mutableStateOf(false)

    // ---------------- 时钟 / GNSS 可信自动对时（移植上游 0.9.139） ----------------
    private val prefsStarpos by lazy { getSharedPreferences("starpos", MODE_PRIVATE) }
    private val clockMonitorPhone by lazy {
        com.dsh.gyroharness.core.ClockMonitor(
            com.dsh.gyroharness.android.AndroidTimeSource(this),
            com.dsh.gyroharness.android.SharedPreferencesStore(this),
        )
    }
    private val clockStatus = mutableStateOf<com.dsh.gyroharness.core.ClockStatus?>(null)
    private val gnssTimeRecorder by lazy { GnssRecorder(this) }
    private val gnssTimeTrust = mutableStateOf(GnssRecorder.TimeTrust(false, "尚未检测（打开状态聚合后实时检测）"))
    private val syncMsg = mutableStateOf<String?>(null)
    private val ntpSyncing = mutableStateOf(false)
    private val gnssSyncing = mutableStateOf(false)
    private val autoGnssEnabled = mutableStateOf(true)
    private val statusPanelActive = mutableStateOf(false)
    private var autoNtpTried = false

    // ---------------- 标定 ----------------
    private val imuCollecting = mutableStateOf(false)
    private val imuProgress = mutableStateOf(0.0)
    private val imuResult = mutableStateOf<String?>(null)
    private var imuCalibJob: kotlinx.coroutines.Job? = null
    private val calLock = Any()
    private val calAccel = ArrayList<DoubleArray>()
    // ---- 六面法 ----
    // ---- 星垂评估 ----
    private val svEvalText = mutableStateOf<String?>(null)
    private val svSelected = mutableStateOf<Set<String>>(emptySet())
    private var svLastResult: StarVerticalFit.Result? = null
    /** 星图天顶法（star-positioning StarVerticalTool.fit 移植，含 ICRS→TOD 岁差修复）。 */
    private var svLastStarResult: StarZenithFit.Result? = null
    // ---- 标定页：外参/内参独立解算列表 ----
    private val extSelectedBundle = mutableStateOf<String?>(null)
    private val intrinsicSelectedBundle = mutableStateOf<String?>(null)
    private val extrinsicSolveText = mutableStateOf<String?>(null)
    private val intrinsicSolveText = mutableStateOf<String?>(null)
    private val bundleNoteCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private fun evalStarVertical() {
        svEvalText.value = "评估中…"
        lifecycleScope.launch {
            val cur = deviceCalib?.starVertical
            val names = svSelected.value
            val files: List<File> = bundleDir().listFiles { f ->
                f.isFile && f.name.endsWith(".zip") && (names.isEmpty() || names.contains(f.name))
            }?.toList() ?: emptyList()
            val catalog = withContext(Dispatchers.IO) { CatalogHolder.catalog(this@GyroHarnessActivity) }
            val altFiles = files.filter { it.name.startsWith("sun-") || it.name.startsWith("moon-") }
            val starFiles = files.filter { it.name.startsWith("star-") }
            val samples = withContext(Dispatchers.IO) {
                StarVerticalFit.scanFiles(
                    altFiles, starLat.value, starLon.value, catalog,
                    deviceCalib?.extrinsic, deviceCalib,
                )
            }
            val r = StarVerticalFit.fit(samples, starLat.value, starLon.value, deviceCalib?.extrinsic)
            svLastResult = r
            // 星图天顶法：StarVerticalTool.fit 的移植（修复 ICRS→TOD 岁差/章动，约 0.35° 的坐标系差）
            val starPoints = withContext(Dispatchers.IO) {
                if (starFiles.isEmpty()) emptyList() else StarZenithFit.scanFiles(
                    starFiles, catalog, deviceCalib?.extrinsic, deviceCalib,
                    accelMap = runCatching { AccelBiasStore.loadMap(this@GyroHarnessActivity) }.getOrNull(),
                )
            }
            val sr = StarZenithFit.fit(starPoints, deviceCalib?.extrinsic, cur)
            svLastStarResult = sr
            val src = if (names.isEmpty()) {
                "全部包（日/月 ${altFiles.size} 个 · 星包 ${starFiles.size} 个）"
            } else {
                names.joinToString("、")
            }
            val curLine = if (cur == null) {
                "未标定"
            } else {
                "|%.2f°| dt=[%.3f, %.3f, %.3f]°".format(
                    cur.magnitudeDeg,
                    Math.toDegrees(cur.dtRad[0]), Math.toDegrees(cur.dtRad[1]), Math.toDegrees(cur.dtRad[2]),
                )
            }
            val evalLine = if (r == null) {
                "评估失败（可用观测 %d 条，需 ≥5）".format(samples.size)
            } else {
                "|%.2f°| dt=[%.3f, %.3f, %.3f]° · rms %.3f° · %d 包".format(
                    r.magnitudeDeg,
                    Math.toDegrees(r.dtRad[0]), Math.toDegrees(r.dtRad[1]), Math.toDegrees(r.dtRad[2]),
                    r.rmsDeg, r.count,
                )
            }
            val starLine = if (starFiles.isEmpty()) {
                "未选 star-* 星包"
            } else if (sr == null) {
                "评估失败（可用帧 %d，需 ≥5）".format(starPoints.size)
            } else {
                sr.summary() + (if (sr.safe) "" else " · 安全闸：" + sr.reasons.joinToString("；"))
            }
            val willWrite = when {
                sr != null -> "星图天顶法"
                r != null -> "日月高度法"
                else -> "—（先成功评估）"
            }
            svEvalText.value = "数据来源：$src\n使用当前星垂：$curLine\n" +
                "日月高度法：" + (if (altFiles.isEmpty()) "未选日/月包" else evalLine) + "\n" +
                "星图天顶法（星图天顶 vs 重力，ICRS→TOD 已修正）：$starLine\n" +
                "写入将使用：$willWrite"
        }
    }

    private fun writeStarVertical(): String {
        val sr = svLastStarResult
        val r = svLastResult
        if (sr == null && r == null) return "先做一次评估"
        if (com.dsh.gyroharness.android.CalibrationProfiles.isActiveFrozen(this))
            return "当前 profile 已冻结，禁止写入星垂（到「成对 Profile 管理」解冻或新建 profile）"
        return runCatching {
            // 星垂绑定当前外参指纹：外参一变，这份星垂就自动失效
            val fp = deviceCalib?.extrinsic?.fingerprint() ?: ""
            val json = if (sr != null) sr.toStarVertical(fp).toJson() else r!!.toJson(fp)
            listOfNotNull(getExternalFilesDir(null), filesDir).forEach { d ->
                File(d, com.dsh.gyroharness.field.DeviceCalib.STAR_VERTICAL_FILE).writeText(json)
            }
            runCatching { com.dsh.gyroharness.android.CalibrationProfiles.syncActiveFromFiles(this) }
            deviceCalib = DeviceCalib.load(this)
            "星垂已写入（%s）：|%.2f°|（绑定外参指纹 %s）".format(
                if (sr != null) "星图天顶法" else "日月高度法",
                sr?.magnitudeDeg ?: r!!.magnitudeDeg, fp.take(16) + "…",
            )
        }.getOrElse { "写入失败：" + it.message }
    }

    private val sixFaceActive = mutableStateOf(false)
    private val sixFaceText = mutableStateOf<String?>(null)
    private val sixFaceProgress = mutableStateOf(0.0)
    private val sixFaceFace = mutableStateOf(-1)
    /** 一面采完，等待用户摆好下一面后手动确认。 */
    private val sixFaceAwaiting = mutableStateOf(false)
    @Volatile private var sixFaceContinue = false
    private var sixFaceJob: kotlinx.coroutines.Job? = null
    private val sixFaceMeans = ArrayList<DoubleArray>()
    private val faceLabels = arrayOf(
        "屏幕朝上（平放）", "屏幕朝下（扣放）",
        "立起，机头朝上", "立起，机头朝下",
        "侧立，右侧朝下", "侧立，左侧朝下",
    )
    private val calGyro = ArrayList<DoubleArray>()

    // ---------------- 权限 ----------------
    private val permCam = mutableStateOf(false)
    private val permLoc = mutableStateOf(false)
    private val camPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permCam.value = granted
        if (granted) openStarPreview()
    }
    private val permsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val camOk = result[Manifest.permission.CAMERA] == true
        val locOk = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        permCam.value = camOk
        permLoc.value = locOk
        if (camOk) openStarPreview()
        if (locOk) fillLocationFromSystem()
    }

    // ---------------- 传感器 ----------------
    private lateinit var sm: SensorManager
    private var sensorsOn = false
    private lateinit var sensorThread: HandlerThread
    private lateinit var sensorHandler: Handler
    private var gyro: Sensor? = null
    private var accel: Sensor? = null
    private var mag: Sensor? = null
    private var rotVec: Sensor? = null
    private val rotMat = FloatArray(9)
    private val rvBuf = FloatArray(4)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        DiagLog.init(this)
        runCatching { com.dsh.gyroharness.android.EphemerisAvailability.ensureInstalled(this) }
        applyTheme(night = false, colorAssist = false)

        val sp = getSharedPreferences("harness", MODE_PRIVATE)
        gyroScale = sp.getFloat("gyro_scale_v2", 1.0f).toDouble()
        bench.params = bench.params.copy(scale = gyroScale)

        deviceCalib = DeviceCalib.load(this)
        deviceCalib?.let {
            notice.value = "标定已加载：零偏 %.2f° · 外参 %.2f°".format(
                it.biasTiltDeg(), it.extrinsic?.angleDeg ?: 0.0,
            )
        }
        runCatching { AccelBiasStore.loadAndApply(this) }
        // 常用站点列表 + 把当前站点/NTP 钟差同步给采集控制器（写入解算快照）
        sites.value = runCatching { com.dsh.gyroharness.android.SiteStore.load(this) }.getOrDefault(emptyList())
        runCatching { syncSnapshotContext() }
        // 恢复上次选择的采集曝光/ISO（与控制器预览参数一起跨页面/重启保持）
        runCatching {
            val pp = getSharedPreferences("preview_params", MODE_PRIVATE)
            if (pp.contains("capture_exp_ns")) {
                exposureNs.value = pp.getLong("capture_exp_ns", exposureNs.value)
                isoState.value = pp.getInt("capture_iso", isoState.value)
            }
        }

        sm = getSystemService(SENSOR_SERVICE) as SensorManager
        permCam.value = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        permLoc.value = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (permLoc.value) fillLocationFromSystem()
        if (!permCam.value || !permLoc.value) {
            permsLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }

        onBackPressedDispatcher.addCallback(this) {
            if (mode.value == -1) {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            } else {
                if (mode.value == 1) north.reset()
                if (mode.value == 2) hold.reset()
                if (mode.value == 0) bench.reset()
                mode.value = 5
            }
        }

        sensorThread = HandlerThread("harness-sensors").also { it.start() }
        sensorHandler = Handler(sensorThread.looper)
        registerSensors()
        autoGnssEnabled.value = prefsStarpos.getBoolean("auto_gnss_time", true)
        clockStatus.value = clockMonitorPhone.status()
        syncNtp()
        refreshBundles()
        // 成对 profile：启动时把现有 active 外参/星垂迁移成一个 profile（不覆盖已有标定）
        runCatching { com.dsh.gyroharness.android.CalibrationProfiles.ensureInitialized(this) }

        // 控制器状态回流
        lifecycleScope.launch {
            var lastEpoch = -1
            fieldCtrl.state.collect { st ->
                fieldState.value = st
                if (lastEpoch >= 0 && st.previewEpoch != lastEpoch) previewView = null
                lastEpoch = st.previewEpoch
                // 打包完成后，把快门时刻的姿态书签绑定到新生成的包名；只有同一包的解算结果才能使用它。
                val pm = pendingNorthMark
                val bz = st.bundleZip
                if (pm != null && st.phase == "PACKAGED" && bz != null && bz.name != northBaseZipName) {
                    northMarks[bz.name] = pm
                    pendingNorthMark = null
                    while (northMarks.size > 8) northMarks.remove(northMarks.keys.first())
                }
            }
        }

        setContent {
            // 统一深色 MaterialTheme：harness 此前没有包 MaterialTheme，AlertDialog / OutlinedTextField /
            // Checkbox / RadioButton 等默认走浅色主题（淡紫底+白字 = 字体与背景同色）。所有显式 App* 颜色不变；
            // 未显式着色的 Material 默认控件随此深色 scheme 取色；夜间模式 themeKey 变化时重新计算。
            val themeRevision = themeKey.value
            var hubTick by remember { mutableStateOf(0L) }
            var showPlumbTool by remember { mutableStateOf(false) }
            var showProfiles by remember { mutableStateOf(false) }
            var showBiasCal by remember { mutableStateOf(false) }
            var showZenith by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                while (true) {
                    hubTick = SystemClock.elapsedRealtime()
                    delay(60)
                }
            }
            // 离开星图页后传感器不再喂 northHold；清掉跟踪与书签，避免回来时把旧姿态/大间隙当连续跟踪。
            LaunchedEffect(mode.value) {
                if (mode.value != 3) {
                    northHold.reset()
                    northUntilMs.value = 0L
                    northMarks.clear()
                    pendingNorthMark = null
                }
            }
            val st = fieldState.value
            // 状态聚合打开时：启动 GNSS 时间监听、实时安全闸检测；时钟陈旧且设置开启时自动一次可信 GNSS 对时（上游 0.9.139 逻辑）
            val statusActiveNow = statusPanelActive.value
            LaunchedEffect(statusActiveNow) {
                if (!statusActiveNow) {
                    runCatching { gnssTimeRecorder.stop() }
                    return@LaunchedEffect
                }
                runCatching { gnssTimeRecorder.start() }
                runCatching { fieldCtrl.refreshPreflight(fieldState.value.clock) }
                refreshBundles()
                clockStatus.value = runCatching { clockMonitorPhone.status() }.getOrNull()
                val prefs = prefsStarpos
                val clk0 = clockStatus.value
                if (!autoNtpTried && clk0 != null && clk0.stale && clk0.networkAvailable && prefs.getBoolean("auto_ntp", true)) {
                    autoNtpTried = true
                    syncNtp()
                }
                var autoGnssTried = false
                while (isActive) {
                    val trust = withContext(Dispatchers.IO) {
                        runCatching { gnssTimeRecorder.trustedTimeSample() }.getOrElse {
                            GnssRecorder.TimeTrust(false, "读取GPS时间异常：${it.message}")
                        }
                    }
                    gnssTimeTrust.value = trust
                    val stClock = runCatching { clockMonitorPhone.status() }.getOrNull()
                    if (stClock != null) clockStatus.value = stClock
                    if (!autoGnssTried && stClock != null && trust.trusted && trust.sample != null && stClock.stale &&
                        prefs.getBoolean("auto_gnss_time", true)
                    ) {
                        autoGnssTried = true
                        applyGnssTimeTrust(trust, automatic = true)
                    }
                    delay(1000)
                }
            }
            val holdSnap = remember(hubTick) { hold.snapshot() }
            val compassSnap = remember(hubTick) { compass.snapshot() }
            HarnessMaterialTheme {
            Column(Modifier.fillMaxSize().background(AppBg)) {
                key(themeRevision) {
                    Box(Modifier.weight(1f)) {
                        if (showBiasCal) {
                            com.dsh.gyroharness.ui.BiasCalibrationScreen(onBack = {
                                showBiasCal = false
                                runCatching { com.dsh.gyroharness.android.AccelBiasStore.loadAndApply(this@GyroHarnessActivity) }
                                deviceCalib = DeviceCalib.load(this@GyroHarnessActivity)
                                syncSnapshotContext()
                            })
                        } else if (showZenith) {
                            com.dsh.gyroharness.ui.ZenithDiagramScreen(onBack = { showZenith = false })
                        } else if (showPlumbTool) {
                            com.dsh.gyroharness.ui.PlumbCalibrationScreen(onBack = { showPlumbTool = false })
                        } else if (showProfiles) {
                            com.dsh.gyroharness.ui.ProfilesScreen(onBack = {
                                showProfiles = false
                                deviceCalib = DeviceCalib.load(this@GyroHarnessActivity)
                                syncSnapshotContext()
                            })
                        } else when (mode.value) {
                            -1 -> HomeHubScreen(
                                appName = "北辰星图",
                                subtitle = "星图定北 · 盲对时",
                                version = BuildConfig.VERSION_NAME,
                                status = remember(hubTick, gnssTimeTrust.value, syncMsg.value, ntpSyncing.value, autoGnssEnabled.value, clockStatus.value, deviceCalib, starLat.value, starLon.value) {
                                    hubStatuses()
                                },
                                onOpenStar = { mode.value = 3 },
                                onOpenSensors = { mode.value = 4 },
                                onOpenSettings = { mode.value = 5 },
                                onStatusActive = { active ->
                                    statusPanelActive.value = active
                                },
                                onRefreshStatus = {
                                    clockStatus.value = runCatching { clockMonitorPhone.status() }.getOrNull()
                                    runCatching { fieldCtrl.refreshPreflight(fieldState.value.clock) }
                                    refreshBundles()
                                },
                                onSyncNtpStatus = { syncNtp() },
                                onGnssSync = { syncGnssTime() },
                                onManualSync = { targetMs -> applyManualClockSync(targetMs) },
                                onOpenCapture = { openCapturePage() },
                                onOpenSessions = {
                                    openBundleSheetOnEnter.value = true
                                    mode.value = 3
                                },
                            )

                            0 -> HarnessScreen(
                                session = bench,
                                exportPath = benchPath.value,
                                exportError = benchExportError.value,
                                notice = notice.value,
                                onOpenNorth = { mode.value = 1 },
                                onOpenHold = { mode.value = 2 },
                                onOpenStarFix = { mode.value = 3 },
                                onPress = { bench.press(SystemClock.elapsedRealtimeNanos()) },
                                onSettle = { bench.settleNow(SystemClock.elapsedRealtimeNanos()) },
                                onRetry = { bench.reset() },
                                onExit = { mode.value = 5 },
                            )

                            1 -> NorthScreen(
                                session = north,
                                exportPath = northPath.value,
                                onStart = { northExported = false; northPath.value = null; north.start(SystemClock.elapsedRealtimeNanos()) },
                                onConfirm2 = { north.confirmPosition2(SystemClock.elapsedRealtimeNanos()) },
                                onReset = { north.reset() },
                                onOpenHold = { mode.value = 2 },
                                onOpenStarFix = { mode.value = 3 },
                                onBackBench = { north.reset(); mode.value = 5 },
                            )

                            2 -> HoldScreen(
                                session = hold,
                                exportPath = holdPath.value,
                                onLock = { hold.lock(SystemClock.elapsedRealtimeNanos()) },
                                onReanchor = { hold.reanchor(SystemClock.elapsedRealtimeNanos()) },
                                onFinish = { hold.finish(SystemClock.elapsedRealtimeNanos()) },
                                onReset = { holdExported = false; holdPath.value = null; hold.reset() },
                                onOpenStarFix = { mode.value = 3 },
                                onOpenNorth = { mode.value = 1 },
                                onBackBench = { hold.reset(); mode.value = 5 },
                            )

                            4 -> SensorsScreen(
                                snap = compassSnap,
                                gyroScale = gyroScale,
                                calibSummary = calibSummaryText(),
                                locked = needleLocked.value,
                                lockedAzDeg = lockedAzDeg,
                                lockedFrom = lockedFrom,
                                hasResult = starResult.value != null,
                                onLockNeedle = { lockNeedleToResult() },
                                onUnlockNeedle = { unlockNeedle() },
                                resultAgeMin = resultAgeMin(),
                                resultAgeText = resultAgeText(),
                            )

                            5 -> SettingsHubScreen(
                                night = nightMode.value,
                                onNightChange = { nightMode.value = it; applyTheme(it, colorAssist.value); themeKey.value++ },
                                colorAssist = colorAssist.value,
                                onColorAssistChange = { colorAssist.value = it; applyTheme(nightMode.value, it); themeKey.value++ },
                                gyroScale = gyroScale,
                                onGyroScaleReset = {
                                    gyroScale = 1.0
                                    bench.params = bench.params.copy(scale = 1.0)
                                    getSharedPreferences("harness", MODE_PRIVATE).edit().remove("gyro_scale_v2").apply()
                                },
                                calibSummary = calibSummaryText(),
                                version = BuildConfig.VERSION_NAME,
                                onOpenCapturePage = { openCapturePage() },
                                onOpenHold = { mode.value = 2 },
                                onOpenCalib = {
                                    // 先刷新预检：读取相机硬件 LENS_INTRINSIC_CALIBRATION（source=calibration）
                                    runCatching { fieldCtrl.refreshPreflight(fieldState.value.clock) }
                                    refreshBundles()
                                    mode.value = 6
                                },
                                onOpenNorth = { mode.value = 1 },
                                ntpServer = ntpServer.value,
                                ntpStatus = ntpStatus.value,
                                onNtpServerChange = { ntpServer.value = it },
                                onSyncNtp = { syncNtp() },
                                autoGnssEnabled = autoGnssEnabled.value,
                                onAutoGnssChange = { enabled ->
                                    autoGnssEnabled.value = enabled
                                    prefsStarpos.edit().putBoolean("auto_gnss_time", enabled).apply()
                                },
                                gnssStatus = gnssStatus.value,
                                onSyncGnss = { syncGnssTime() },
                                logText = logText(),
                                onExportLog = { exportDiagLog() },
                            )

                            6 -> {
                                val extNames = remember(bundles.value) {
                                    bundles.value.filter { it.name.startsWith("ext-") }.map { it.name }
                                }
                                val intrinsicNames = remember(bundles.value) {
                                    bundles.value.filter { isIntrinsicCalibZip(it) }.map { it.name }
                                }
                                LaunchedEffect(extNames) {
                                    if (extSelectedBundle.value == null || extSelectedBundle.value !in extNames) {
                                        extSelectedBundle.value = extNames.firstOrNull()
                                    }
                                }
                                LaunchedEffect(intrinsicNames) {
                                    if (intrinsicSelectedBundle.value == null || intrinsicSelectedBundle.value !in intrinsicNames) {
                                        intrinsicSelectedBundle.value = intrinsicNames.firstOrNull()
                                    }
                                }
                                CalibScreen(
                                accelBiasText = accelBiasText(),
                                gyroBiasText = gyroBiasText(),
                                extrinsicText = deviceCalib?.extrinsic?.angleDeg?.let { "%.2f°".format(it) } ?: "未加载",
                                starVerticalText = deviceCalib?.starVertical?.magnitudeDeg?.let { "%.2f°".format(it) } ?: "未加载",
                                imuCollecting = imuCollecting.value,
                                imuProgress = imuProgress.value,
                                imuResult = imuResult.value,
                                onStartImu = { startImuCalib() },
                                onCancelImu = { imuCalibJob?.cancel(); imuCollecting.value = false; imuResult.value = "已取消" },
                                onOpenCapture = { openCapturePage() },
                                pendingExtrinsic = pendingExtrinsic.value,
                                onConfirmExtrinsic = { confirmPendingExtrinsic() },
                                onCancelExtrinsic = { cancelPendingExtrinsic() },
                                extBundles = extNames,
                                extSelected = extSelectedBundle.value,
                                onSelectExtBundle = { extSelectedBundle.value = it },
                                onSolveExtrinsic = { name -> runExtrinsicOn(name) },
                                extrinsicSolveText = extrinsicSolveText.value,
                                twoBodyText = twoBodyText.value,
                                onRunTwoBody = { runTwoBodyFit() },
                                onWriteTwoBody = { imuResult.value = writeTwoBodyExtrinsic() },
                                svEvalText = svEvalText.value,
                                svSelected = svSelected.value,
                                svBundles = bundles.value.map { it.name },
                                onToggleSvBundle = { name ->
                                    svSelected.value = svSelected.value.let {
                                        if (it.contains(name)) it - name else it + name
                                    }
                                },
                                onEvalSv = { evalStarVertical() },
                                twoBodySelected = twoBodySelected.value,
                                onToggleTwoBodyBundle = { name ->
                                    twoBodySelected.value = twoBodySelected.value.let {
                                        if (it.contains(name)) it - name else it + name
                                    }
                                },
                                onWriteSv = { imuResult.value = writeStarVertical() },
                                sixFaceActive = sixFaceActive.value,
                                sixFaceFace = sixFaceFace.value,
                                sixFaceText = sixFaceText.value,
                                sixFaceProgress = sixFaceProgress.value,
                                onStartSixFace = { startSixFace() },
                                sixFaceAwaiting = sixFaceAwaiting.value,
                                onContinueSixFace = { continueSixFace() },
                                onCancelSixFace = { sixFaceJob?.cancel(); sixFaceActive.value = false; sixFaceFace.value = -1; sixFaceText.value = "已取消" },
                                onBack = { mode.value = 5 },
                                onOpenPlumbTool = { showPlumbTool = true },
                                onOpenProfiles = { showProfiles = true },
                                onOpenBiasCalib = { showBiasCal = true },
                                intrinsicsText = (st.intrinsics ?: com.dsh.gyroharness.android.CameraProbe.loadCalibrationFile(this@GyroHarnessActivity, "0"))?.let {
                                    "fx %.1f · fy %.1f · cx %.1f · cy %.1f（%s）".format(it.fx, it.fy, it.cx, it.cy, it.source)
                                } ?: "正在读取相机 calibration（若未显示，打开一次星图/采集页后返回）",
                                onStartIntrinsicCapture = { openCapturePage(intrinsic = true) },
                                onStartPlumbCapture = { openCapturePage(plumb = true) },
                                intrinsicBundles = intrinsicNames,
                                intrinsicSelected = intrinsicSelectedBundle.value,
                                onSelectIntrinsicBundle = { intrinsicSelectedBundle.value = it },
                                onSolveIntrinsic = { name -> runIntrinsicOn(name) },
                                intrinsicSolveText = intrinsicSolveText.value,
                            )
                            }

                            else -> StarFixScreen(
                                resultAgeMin = resultAgeMin(),
                                resultAgeText = resultAgeText(),
                                state = st,
                                controller = fieldCtrl,
                                exposureNs = exposureNs.value,
                                iso = isoState.value,
                                latDeg = starLat.value,
                                lonDeg = starLon.value,
                                onLatLonChange = { la, lo -> starLat.value = la; starLon.value = lo },
                                hasCamera = permCam.value && !st.cameraStatus.isBlank(),
                                hasLocation = !starLat.value.isNaN() && !starLon.value.isNaN(),
                                onRequestPerms = { camPermLauncher.launch(Manifest.permission.CAMERA) },
                                onUseLocation = { fillLocationFromSystem() },
                                solving = starBusy.value,
                                result = starResult.value,
                                error = starError.value,
                                onPreview = onPreviewBlock,
                                onExposureIso = { ns, iso ->
                                    exposureNs.value = ns
                                    isoState.value = iso
                                    if (fieldState.value.previewMode >= 3) fieldCtrl.setManualModeExposure(ns, iso)
                                    else fieldCtrl.updatePreviewParams(ns, iso)
                                    saveCaptureParams()
                                },
                                autoExposure = fieldState.value.autoExposure,
                                onAutoExposure = { fieldCtrl.setAutoExposure() },
                                onMode = { m ->
                                    if (m == 3 || m == 4 || m == 5) {
                                        // 恢复该模式上次保存的曝光/ISO（不再每次切模式都回到硬编码默认）
                                        val p = fieldCtrl.previewParamsFor(m)
                                        exposureNs.value = p.first
                                        isoState.value = p.second
                                    }
                                    fieldCtrl.setPreviewMode(m, exposureNs.value, isoState.value)
                                    saveCaptureParams()
                                },
                                onZoom = { z -> fieldCtrl.setPreviewZoom(z) },
                                onShoot = {
                                    val tv = previewView
                                    if (tv != null) {
                        starResult.value = null
                        starError.value = null
                        refResult.value = null
                        refLat.value = Double.NaN
                        refLon.value = Double.NaN
                        resultSteep.value = false
                        // 拍摄动作本身立即清掉旧北针，并从此刻开始连续跟踪姿态（含随后放平/转动的全过程）。
                        beginNorthTrackingForCapture()
                        syncSnapshotContext()
                        val s2 = fieldState.value
                                        val fixed = s2.previewMode >= 3
                                        var ns = if (fixed && s2.docExpMs > 0) (s2.docExpMs * 1_000_000).toLong() else exposureNs.value
                                        val isoUse = if (fixed && s2.docIso > 0) s2.docIso else isoState.value
                                        if (s2.previewMode == 4) ns = ns.coerceIn(34_700L, 100_000_000L)
                                        fieldCtrl.startCapture(
                                            tv,
                                            FieldSessionController.Spec(
                                                frames = 1,
                                                exposureNs = ns,
                                                iso = isoUse,
                                                note = if (s2.previewMode == 4) "STARFIX-SUN" else "STARFIX",
                                            ),
                                            null,
                                        )
                                    } else {
                                        starError.value = "预览还没就绪"
                                    }
                                },
                                onCancel = { fieldCtrl.cancelCapture() },
                                onStartNorth = {
                                    val r = starResult.value
                                    if (r != null && resultStale()) {
                                        android.widget.Toast.makeText(
                                            this@GyroHarnessActivity,
                                            "方位已退化（采集于 %.0f 分钟前），仅时间可参考，不送入守北".format(resultAgeMin()),
                                            android.widget.Toast.LENGTH_LONG,
                                        ).show()
                                    } else if (r != null && resultSteep.value) {
                                        android.widget.Toast.makeText(
                                            this@GyroHarnessActivity,
                                            "拍摄时手机近乎竖持（机头接近天顶）：机头方位不稳定，不送入北向指示；请水平持机重测（太阳/月亮模式可先看结果的「相机镜头朝向」）",
                                            android.widget.Toast.LENGTH_LONG,
                                        ).show()
                                    } else if (r != null) {
                                        val name = lastSolvedZip?.substringAfterLast("/")
                                        if (!activateNorthForResult(r.northAzDeg, name)) {
                                            northUntilMs.value = 0L
                                            android.widget.Toast.makeText(
                                                this@GyroHarnessActivity,
                                                "无法换算到当前姿态：这次拍摄没有连续姿态跟踪（解算前离开过星图页或传感器中断）。请重新拍一帧再看北向指示。",
                                                android.widget.Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }
                                },
                                onOpenCapturePage = { openCapturePage() },
                                onSolveLatestBundle = { solveLatestBundle() },
                                bortle = 5,
                                northHold = northHold,
                                northUntilMs = northUntilMs.value,
                                calibSummary = calibSummaryText(),
                                onCalibShot = { fieldCtrl.triggerCalibrationFrame() },
                                onCalibCancel = { fieldCtrl.cancelCapture() },
                                onSendToHold = {
                                    val r = starResult.value
                                    if (r != null && resultSteep.value) {
                                        android.widget.Toast.makeText(
                                            this@GyroHarnessActivity,
                                            "拍摄时手机近乎竖持：机头方位不稳定，不送入守北；请水平持机重测",
                                            android.widget.Toast.LENGTH_LONG,
                                        ).show()
                                    } else if (r != null) {
                                        val name = lastSolvedZip?.substringAfterLast("/")
                                        val curAz = trackedCurrentAzimuth(r.northAzDeg, name)
                                        if (curAz.isNaN()) {
                                            android.widget.Toast.makeText(
                                                this@GyroHarnessActivity,
                                                "无法把拍摄时的方位换算到当前姿态：这次拍摄没有连续姿态跟踪。请重新拍一帧再进入守北。",
                                                android.widget.Toast.LENGTH_LONG,
                                            ).show()
                                        } else {
                                            hold.reset()
                                            // 传当前姿态的真北，而不是拍摄姿态的真北；守北锁定前若再转动手机需重新锁定。
                                            hold.declaredAzDeg = curAz
                                            northUntilMs.value = 0L
                                            mode.value = 2
                                        }
                                    }
                                },
                                onLeave = {
                                    previewView = null
                                    runCatching { fieldCtrl.closePreview() }
                                },
                                jointText = jointText.value,
                                bundles = bundles.value,
                                selectedBundles = selectedBundles.value,
                                onRefreshBundles = { refreshBundles() },
                                onToggleBundle = { name ->
                                    selectedBundles.value = selectedBundles.value.let {
                                        if (it.contains(name)) it - name else it + name
                                    }
                                },
                                onSolveSelected = { solveSelectedBundles() },
                        onClearResult = {
                            starResult.value = null
                            starError.value = null
                            refResult.value = null
                            refLat.value = Double.NaN
                            refLon.value = Double.NaN
                            resultSteep.value = false
                            jointText.value = null
                                    jointRows.value = emptyList()
                                    solvedUtcMs.value = null
                            northUntilMs.value = 0L
                                },
                                ntpText = ntpStatus.value,
                                onSyncNtp = { syncNtp() },
                                jointRows = jointRows.value,
                                onExportReport = { notice.value = "报告已保存：" + exportJointReport() },
                                onSolveJoint = { solveSelectedBundles() },
                                onOpenHold = { mode.value = 2 },
                                onOpenNorth = { mode.value = 1 },
                                onBackBench = { runCatching { fieldCtrl.closePreview() }; mode.value = 5 },
                                refResult = refResult.value,
                                refLatDeg = refLat.value,
                                refLonDeg = refLon.value,
                                sites = sites.value,
                                onSelectSite = { s -> applySite(s.latDeg, s.lonDeg, s.name) },
                                onAddSite = { n, la, lo -> addSite(n, la, lo) },
                                onDeleteSite = { s -> deleteSite(s) },
                                onImportSites = { text -> importSites(text) },
                                onOpenZenith = { showZenith = true },
                                openBundleSheetOnEnter = openBundleSheetOnEnter.value,
                                onBundleSheetRequestHandled = { openBundleSheetOnEnter.value = false },
                            )
                        }
                    }
                }
                // 天顶误差示意（含全屏大星野）等 overlay 页面占满内容区时也隐藏底部主标签，
                // 否则 BottomNavBar 仍挂在 overlay 下方；全屏查看时尤其不能露出「首页/陀螺罗盘/星图/设置」。
                val overlayFullPage = showZenith || showBiasCal || showPlumbTool || showProfiles
                if (mode.value !in setOf(0, 1, 2, 6) && !overlayFullPage) {
                    BottomNavBar(
                        current = when (mode.value) {
                            -1 -> 0
                            4 -> 1
                            3 -> 2
                            else -> 3
                        },
                        onSelect = { tab ->
                            mode.value = when (tab) {
                                0 -> -1
                                1 -> 4
                                2 -> 3
                                else -> 5
                            }
                        },
                    )
                }
            }
            }
        }
    }

    private val onPreviewBlock: (TextureView) -> Unit = { tv ->
        previewView = tv
        tv.surfaceTextureListener = this
        // 工厂回调时 TextureView 还没挂到窗口，必须等 onSurfaceTextureAvailable 再开预览
        if (tv.isAttachedToWindow && tv.surfaceTexture != null) {
            runCatching { fieldCtrl.openPreview(tv) }
        }
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        val tv = previewView ?: return
        runCatching { fieldCtrl.openPreview(tv) }
        // 打开后读相机能力（曝光/ISO 上限、内参），否则界面显示"设备上限 0.0 s"
        runCatching { fieldCtrl.refreshPreflight(null) }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    // ------------------------------------------------------------------ 生命周期

    override fun onResume() {
        super.onResume()
        if (!sensorsOn) registerSensors()
        // 从完整采集页/标定采集页返回后刷新包列表（外参/内参/星垂列表自动跟上）
        refreshBundles()
        runCatching { clockStatus.value = clockMonitorPhone.status() }
    }

    override fun onPause() {
        super.onPause()
        if (sensorsOn) {
            runCatching { sm.unregisterListener(this) }
            sensorsOn = false
        }
    }

    override fun onStop() {
        runCatching { DiagLog.flush() }
        super.onStop()
    }

    override fun onDestroy() {
        if (fieldCtrlLazy.isInitialized()) runCatching { fieldCtrl.close() }
        runCatching { sm.unregisterListener(this) }
        runCatching { starCamera.close() }
        runCatching { sensorThread.quitSafely() }
        super.onDestroy()
    }

    // ------------------------------------------------------------------ 传感器

    private fun registerSensors() {
        gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        rotVec = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        runCatching {
            sm.registerListener(this, gyro, SensorManager.SENSOR_DELAY_FASTEST, sensorHandler)
            sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_FASTEST, sensorHandler)
            mag?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME, sensorHandler) }
            rotVec?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME, sensorHandler) }
            sensorsOn = true
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        val t = event.timestamp
        val v = event.values
        val x = v[0].toDouble()
        val y = v[1].toDouble()
        val z = v[2].toDouble()
        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                if (imuCollecting.value) {
                    synchronized(calLock) { if (calGyro.size < 20000) calGyro.add(doubleArrayOf(x, y, z)) }
                }
                when (mode.value) {
                    0 -> bench.onGyro(t, x, y, z)
                    1 -> north.onGyro(t, x, y, z)
                    else -> when (mode.value) {
                        3 -> northHold.onGyro(t, x, y, z)
                        4 -> compass.onGyro(t, x, y, z)
                        else -> hold.onGyro(t, x, y, z)
                    }
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                if (imuCollecting.value || sixFaceActive.value) {
                    synchronized(calLock) { if (calAccel.size < 20000) calAccel.add(doubleArrayOf(x, y, z)) }
                }
                val b = deviceCalib?.accelBias
                val ax = if (b != null) x - b[0] else x
                val ay = if (b != null) y - b[1] else y
                val az = if (b != null) z - b[2] else z
                lastAccelCal = doubleArrayOf(ax, ay, az)
                when (mode.value) {
                    0 -> bench.onAccel(t, ax, ay, az)
                    1 -> north.onAccel(t, ax, ay, az)
                    else -> when (mode.value) {
                        3 -> northHold.onAccel(t, ax, ay, az)
                        4 -> compass.onAccel(t, ax, ay, az)
                        else -> hold.onAccel(t, ax, ay, az)
                    }
                }
            }

            Sensor.TYPE_MAGNETIC_FIELD -> when (mode.value) {
                0 -> bench.onMag(t, x, y, z)
                1 -> north.onMag(t, x, y, z)
                else -> when (mode.value) {
                        3 -> northHold.onMag(t, x, y, z)
                        4 -> compass.onMag(t, x, y, z)
                        else -> hold.onMag(t, x, y, z)
                    }
            }

            Sensor.TYPE_ROTATION_VECTOR -> {
                rvBuf[0] = v[0]
                rvBuf[1] = v[1]
                rvBuf[2] = v[2]
                rvBuf[3] = if (v.size > 3) v[3] else 0f
                rotMat.fill(0f)
                SensorManager.getRotationMatrixFromVector(rotMat, rvBuf)
                val az = Math.toDegrees(kotlin.math.atan2(rotMat[1].toDouble(), rotMat[4].toDouble()))
                val azDeg = (az % 360.0 + 360.0) % 360.0
                when (mode.value) {
                    3 -> northHold.onSystemAzimuth(t, azDeg)
                    4 -> compass.onSystemAzimuth(t, azDeg)
                    else -> hold.onSystemAzimuth(t, azDeg)
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    // ------------------------------------------------------------------ 交互

    private fun onPress() {
        bench.press(SystemClock.elapsedRealtimeNanos())
    }

    private fun openCapturePage(plumb: Boolean = false, intrinsic: Boolean = false) {
        runCatching {
            startActivity(
                android.content.Intent(this, StarCaptureActivity::class.java)
                    .putExtra("auto_extrinsic", !plumb && !intrinsic && mode.value == 6)
                    .putExtra("auto_plumb", plumb)
                    .putExtra("auto_intrinsic", intrinsic),
            )
        }
    }

    private fun bundleDir(): File = File(getExternalFilesDir(null) ?: filesDir, "sessions")

    private fun refreshBundles() {
        runCatching {
            bundles.value = bundleDir().listFiles { f -> f.isFile && f.name.endsWith(".zip") }
                ?.sortedByDescending { it.lastModified() } ?: emptyList()
        }
    }

    private fun solveLatestBundle() {
        val zip = bundleDir().listFiles { f -> f.isFile && f.name.endsWith(".zip") }
            ?.maxByOrNull { it.lastModified() }
        if (zip == null) {
            starError.value = "没找到采集包：先拍一帧，或用「完整采集页」拍一组"
            return
        }
        solveBundle(zip)
    }

    /** 解算一个采集包；onDone 在成功/失败时都会回调。 */
    private fun solveBundle(zip: File, onDone: ((StarFix.Result?, String?) -> Unit)? = null) {
        if (starBusy.value) return
        starBusy.value = true
        starError.value = null
        lifecycleScope.launch {
            try {
                val catalog = withContext(Dispatchers.IO) { CatalogHolder.catalog(this@GyroHarnessActivity) }
                val outcome = withContext(Dispatchers.IO) {
                    com.dsh.gyroharness.field.BundleReader.open(zip).use { reader ->
                        // 2026-12-24（对应上游 0.9.124/125）：默认用当前 active profile（deviceCalib）解算；
                        // 旧包内 solve_snapshot 是采集时旧标定（如旧 5.669°/5.677°），参考系修复后已失效，
                        // 不能让它覆盖新 active 外参/星垂。跨终端历史复核才另开快照开关。
                        val snap = reader.manifest.solveSnapshot
                        val eff = com.dsh.gyroharness.field.resolveSolveInputs(
                            null, deviceCalib?.extrinsic, deviceCalib?.starVertical, deviceCalib?.accelBias, ntpOffsetMs,
                        )
                        val analysis = com.dsh.gyroharness.field.FieldAnalyzer.analyze(
                            reader, catalog,
                            extrinsic = eff.extrinsic,
                            starVertical = eff.starVertical,
                            accelBiasOverride = eff.accelBiasMps2,
                            accelMapOverride = eff.accelMap,
                        )
                        // NTP 钟差：包内快照（采集端的钟差）优先；旧包回退到本机当前 NTP offset
                        val clk = eff.ntpOffsetMs
                        // 新包的 utcMs 已含曝光中点与 NTP 修正（utcCorrected）；旧包回退到墙钟+钟差。
                        fun frameUtc(fr: com.dsh.gyroharness.field.FrameAnalysis): Long =
                            fr.wallClockUtcMs + if (fr.utcCorrected) 0L else clk
                        val isSun = zip.name.startsWith("sun-")
                        // 参考 GNSS：包内可信的 GPS 真值（network / last-known 不算）
                        val truth = analysis.truth?.takeIf { it.trusted }
                        val curLat = starLat.value
                        val curLon = starLon.value
                        var out: Pair<StarFix.Result?, String?> = null to "无可用帧"
                        var refOut: StarFix.Result? = null
                        var steep = false
                        val best = analysis.frames.maxByOrNull { it.matched }
                        // 上游 Analyzer 只在“星图解算成功”时填 FrameAnalysis.upModelCam；太阳/月亮帧本来就没有
                        // 星解，upModelCam 为 null。这里为这类帧补算重力天顶（同样扣零偏+外参；星垂只修正星光分支，
                        // 不能加到日月高度上）。否则 1.63 移植上游 Analyzer 后 SunFix/MoonFix 会被这里的 continue 跳过。
                        val imuForUp = runCatching { reader.readImu() }.getOrDefault(emptyList())
                        val metaForUp = runCatching { reader.frameMetas().associateBy { it.index } }.getOrDefault(emptyMap())
                        val sensorOrientationForUp = reader.manifest.camera?.sensorOrientation ?: 90
                        fun upFor(fr: com.dsh.gyroharness.field.FrameAnalysis): DoubleArray? {
                            fr.upModelCam?.let { return it }
                            val meta = metaForUp[fr.index] ?: return null
                            val g = com.dsh.gyroharness.field.FieldAnalyzer.gravityAt(
                                imuForUp, meta, sensorOrientationForUp,
                                extrinsic = eff.extrinsic,
                                accelBias = eff.accelBiasMps2,
                                accelMap = eff.accelMap,
                            )
                            return if (g.valid) g.upCam else null
                        }
                        for (fr in analysis.frames) {
                            val up = upFor(fr) ?: continue
                            val loaded = runCatching { reader.loadFrame(fr.index) }.getOrNull() ?: continue
                            val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                            if (isSun) {
                                val s = SunFix.solve(
                                    lum = loaded.luminance,
                                    width = loaded.width,
                                    height = loaded.height,
                                    camera = cam,
                                    upCam = up,
                                    latDeg = curLat,
                                    lonDeg = curLon,
                                    approxUtcMs = frameUtc(fr),
                                    deviceMs = frameUtc(fr),
                                    sigmaDeg = kotlin.math.hypot(0.10, fr.gravitySigmaDeg),
                                ) ?: continue
                                out = StarFix.Result(
                                    northAzDeg = s.northAzDeg,
                                    utcMillis = s.utcMillis,
                                    offsetMs = s.offsetMs,
                                    lstDeg = s.lstDeg,
                                    matched = 0,
                                    rmsArcsec = 0.0,
                                    detections = 0,
                                    sigmaAzDeg = s.sigmaAzDeg,
                                    sigmaMs = s.sigmaMs,
                                    zenithDecErrDeg = Double.NaN,
                                    upCam = null,
                                    rotationCamToTod = null,
                                    notes = listOf("太阳法：来自 ${zip.name} 第 ${fr.index} 帧") + s.notes,
                                ) to null
                                steep = headingElevationDeg(up) > 60.0
                                if (truth != null) {
                                    // 参考 GNSS 站点：用包内可信 GPS 坐标当站点再解一遍（与当前站点对照）
                                    val sr = runCatching {
                                        SunFix.solve(
                                            lum = loaded.luminance, width = loaded.width, height = loaded.height,
                                            camera = cam, upCam = up,
                                            latDeg = truth.lat, lonDeg = truth.lon,
                                            approxUtcMs = frameUtc(fr),
                                            deviceMs = frameUtc(fr),
                                            sigmaDeg = kotlin.math.hypot(0.10, fr.gravitySigmaDeg),
                                        )
                                    }.getOrNull()
                                    if (sr != null) refOut = StarFix.Result(
                                        northAzDeg = sr.northAzDeg, utcMillis = sr.utcMillis, offsetMs = sr.offsetMs,
                                        lstDeg = sr.lstDeg, matched = 0, rmsArcsec = 0.0, detections = 0,
                                        sigmaAzDeg = sr.sigmaAzDeg, sigmaMs = sr.sigmaMs,
                                        zenithDecErrDeg = Double.NaN, upCam = null, rotationCamToTod = null,
                                        notes = listOf("参考 GNSS 站点：%.6f, %.6f（%s）".format(truth.lat, truth.lon, truth.provider)) + sr.notes,
                                    )
                                }
                                break
                            }
                            if (fr.reason == null && fr.matched >= 5 && fr.rotation != null) {
                                // 天顶方向 σ：姿态协方差（plate）+ 重力散布（加速度方向 RMS）；下限 108″（旧默认）。
                                // 注意：只含随机项，不含标定残余（外参/星垂的系统误差）。
                                val zenithSigmaArcsec = kotlin.math.hypot(
                                    fr.attitudeSigmaDeg * 3600.0, fr.gravitySigmaDeg * 3600.0,
                                ).coerceAtLeast(108.0)
                                val chain = com.dsh.gyroharness.astro.SolveChain.fromPlate(
                                    fr.rotationTod!!, up,
                                    curLon, curLat,
                                    frameUtc(fr), frameUtc(fr),
                                    sigmaArcsec = zenithSigmaArcsec,
                                )
                                out = StarFix.Result(
                                    northAzDeg = chain.northAzDeg,
                                    utcMillis = chain.utcMillis,
                                    offsetMs = chain.offsetMs,
                                    lstDeg = chain.lstDeg,
                                    matched = fr.matched,
                                    rmsArcsec = fr.rmsArcsec,
                                    detections = fr.detections,
                                    sigmaAzDeg = chain.sigmaAzDeg,
                                    sigmaMs = chain.sigmaMs,
                                    zenithDecErrDeg = kotlin.math.abs(chain.zenithDecDeg - curLat),
                                    upCam = up,
                                    rotationCamToTod = fr.rotationTod,
                                    notes = listOf("星图法：${zip.name} 第 ${fr.index} 帧") + chain.notes,
                                ) to null
                                steep = headingElevationDeg(up) > 60.0
                                if (truth != null) {
                                    // 参考 GNSS 站点：同一帧姿态+天顶，用可信 GPS 坐标当站点再解一遍
                                    val rc = com.dsh.gyroharness.astro.SolveChain.fromPlate(
                                        fr.rotationTod!!, up,
                                        truth.lon, truth.lat,
                                        frameUtc(fr), frameUtc(fr),
                                        sigmaArcsec = zenithSigmaArcsec,
                                    )
                                    refOut = StarFix.Result(
                                        northAzDeg = rc.northAzDeg,
                                        utcMillis = rc.utcMillis,
                                        offsetMs = rc.offsetMs,
                                        lstDeg = rc.lstDeg,
                                        matched = fr.matched,
                                        rmsArcsec = fr.rmsArcsec,
                                        detections = fr.detections,
                                        sigmaAzDeg = rc.sigmaAzDeg,
                                        sigmaMs = rc.sigmaMs,
                                        zenithDecErrDeg = kotlin.math.abs(rc.zenithDecDeg - truth.lat),
                                        upCam = up,
                                        rotationCamToTod = fr.rotation,
                                        notes = listOf("参考 GNSS 站点：%.6f, %.6f（%s）".format(truth.lat, truth.lon, truth.provider)) + rc.notes,
                                    )
                                }
                                break
                            }
                            val m = MoonFix.solve(
                                lum = loaded.luminance,
                                width = loaded.width,
                                height = loaded.height,
                                camera = cam,
                                upCam = up,
                                latDeg = curLat,
                                lonDeg = curLon,
                                // 与星图/太阳分支一致：粗时间与设备钟都加上 NTP 钟差（2026-12-14 修复）
                                approxUtcMs = frameUtc(fr),
                                deviceMs = frameUtc(fr),
                                sigmaDeg = kotlin.math.hypot(0.05, fr.gravitySigmaDeg),
                            ) ?: continue
                            out = StarFix.Result(
                                northAzDeg = m.northAzDeg,
                                utcMillis = m.utcMillis,
                                offsetMs = m.offsetMs,
                                lstDeg = m.lstDeg,
                                matched = 0,
                                rmsArcsec = 0.0,
                                detections = 0,
                                sigmaAzDeg = m.sigmaAzDeg,
                                sigmaMs = m.sigmaMs,
                                zenithDecErrDeg = Double.NaN,
                                upCam = null,
                                rotationCamToTod = null,
                                notes = listOf("月亮法：${zip.name} 第 ${fr.index} 帧") + m.notes,
                            ) to null
                            steep = headingElevationDeg(up) > 60.0
                            if (truth != null) {
                                val mr = runCatching {
                                    MoonFix.solve(
                                        lum = loaded.luminance, width = loaded.width, height = loaded.height,
                                        camera = cam, upCam = up,
                                        latDeg = truth.lat, lonDeg = truth.lon,
                                        approxUtcMs = frameUtc(fr),
                                        deviceMs = frameUtc(fr),
                                        sigmaDeg = kotlin.math.hypot(0.05, fr.gravitySigmaDeg),
                                    )
                                }.getOrNull()
                                if (mr != null) refOut = StarFix.Result(
                                    northAzDeg = mr.northAzDeg, utcMillis = mr.utcMillis, offsetMs = mr.offsetMs,
                                    lstDeg = mr.lstDeg, matched = 0, rmsArcsec = 0.0, detections = 0,
                                    sigmaAzDeg = mr.sigmaAzDeg, sigmaMs = mr.sigmaMs,
                                    zenithDecErrDeg = Double.NaN, upCam = null, rotationCamToTod = null,
                                    notes = listOf("参考 GNSS 站点：%.6f, %.6f（%s）".format(truth.lat, truth.lon, truth.provider)) + mr.notes,
                                )
                            }
                            break
                        }
                        if (out.first == null) {
                            val why = best?.reason ?: "无姿态"
                            val hint = when {
                                best == null -> "包里没有可用帧"
                                best.upCam == null -> "重力方向解不出（IMU 数据不足或姿态异常）"
                                best.matched == 0 -> "一颗星都没匹配上：可能对着地面/云，或曝光太长拖线"
                                best.matched < 5 -> "只匹配 ${best.matched} 颗星（需 ≥5）：视野星太少或跟踪失败"
                                else -> "帧姿态不可用：$why"
                            }
                            out = null to "解算失败：$hint（检测 ${best?.detections ?: 0} 个候选，$why）"
                        }
                        SolveOutcome(out.first, out.second, refOut, truth?.lat, truth?.lon, steep)
                    }
                }
                val result = outcome.result
                val err = outcome.error
                if (result != null) {
                    starResult.value = result
                    refResult.value = outcome.refResult
                    refLat.value = outcome.refLat ?: Double.NaN
                    refLon.value = outcome.refLon ?: Double.NaN
                    resultSteep.value = outcome.steep
                    solvedUtcMs.value = result.utcMillis ?: zip.lastModified()
                    // 方位新鲜度：只有刚拍的包才自动把指针锁到解算方位；
                    // 历史包的方位已随时间退化，只保留时间读数。
                    if (resultStale()) {
                        northHold.reset()
                        northMarks.clear()
                        pendingNorthMark = null
                        northUntilMs.value = 0L
                    } else if (!outcome.steep) {
                        // 必须用拍摄时刻的姿态书签把“拍摄姿态的真北”换算到当前姿态；
                        // 不再在解算完成时重新 lock（那会把放平/转动后的当前姿态当拍摄姿态）。
                        if (!activateNorthForResult(result.northAzDeg, zip.name)) {
                            northUntilMs.value = 0L
                            android.widget.Toast.makeText(
                                this@GyroHarnessActivity,
                                "解算完成，但未开启北向指示：这包没有从拍摄时刻开始的连续姿态跟踪（可能解算前离开过星图页或传感器中断）。拍摄姿态的真北数值仍有效，可重拍一帧获取当前姿态北针。",
                                android.widget.Toast.LENGTH_LONG,
                            ).show()
                        }
                    } else {
                        // 竖持拍摄：机头 +Y 接近天顶 → 机头方位不可靠，不自动进入北向指示
                        northUntilMs.value = 0L
                    }
                    lastSolvedZip = zip.absolutePath
                    com.dsh.gyroharness.android.DiagLog.i(
                        "solve",
                        ("包=%s 真北=%.2f° UTC=%s dT=%+.1fs 匹配=%d 星点=%d 天顶差=%.3f° %s").format(
                            zip.name, result.northAzDeg,
                            result.utcMillis?.let { com.dsh.gyroharness.core.SolveResult.isoUtc(it) } ?: "—",
                            (result.offsetMs ?: 0L) / 1000.0,
                            result.matched, result.detections, result.zenithDecErrDeg,
                            result.notes.joinToString("；"),
                        ),
                    )
                    onDone?.invoke(result, null)
                } else {
                    starError.value = err
                    refResult.value = null
                    refLat.value = Double.NaN
                    refLon.value = Double.NaN
                    resultSteep.value = false
                    com.dsh.gyroharness.android.DiagLog.w("solve", "包=${zip.name} 失败：$err")
                    onDone?.invoke(null, err)
                }
            } catch (e: Throwable) {
                val msg = "解算异常：${e::class.java.simpleName}: ${e.message}"
                starError.value = msg
                refResult.value = null
                resultSteep.value = false
                onDone?.invoke(null, msg)
            } finally {
                starBusy.value = false
            }
        }
    }

    private fun solveSelectedBundles() {
        // 先刷新包列表：新拍的包可能还没进 bundles，否则"已选却没反应"
        refreshBundles()
        val sel = bundles.value.filter { selectedBundles.value.contains(it.name) }
        if (sel.isEmpty()) {
            starError.value = "没有可解算的包：请先在「采集包与解算」里勾选（列表可能过期，可点「刷新」）"
            return
        }
        // 单个包也走完整解算流程（不是只有 ≥2 才联解）
        if (sel.size == 1) {
            solveBundle(sel.first())
            return
        }
        jointText.value = "联解中…（${sel.size} 包）"
        jointRows.value = emptyList()
        val got = ArrayList<Pair<String, StarFix.Result>>()
        lifecycleScope.launch {
            for (z in sel) {
                var waited = 0L
                while (starBusy.value && waited < 180_000) {
                    delay(100)
                    waited += 100
                }
                val done = kotlinx.coroutines.CompletableDeferred<StarFix.Result?>()
                solveBundle(z) { r, _ -> if (!done.isCompleted) done.complete(r) }
                waited = 0
                while (!done.isCompleted && waited < 180_000) {
                    delay(100)
                    waited += 100
                }
                done.await()?.let { got.add(z.name to it) }
            }
            val n = got.size
            jointRows.value = got.map { (nm, r) -> Triple(nm, r.northAzDeg, (r.offsetMs ?: 0L) / 1000.0) }
            jointText.value = if (n == 0) {
                "联解失败：所选包都没解出来"
            } else {
                var se = 0.0
                var ce = 0.0
                got.forEach {
                    val rad = Math.toRadians(it.second.northAzDeg)
                    se += kotlin.math.sin(rad)
                    ce += kotlin.math.cos(rad)
                }
                val meanNorth = (Math.toDegrees(kotlin.math.atan2(se / n, ce / n)) % 360.0 + 360.0) % 360.0
                val sNorth = kotlin.math.sqrt(got.map {
                    var d = it.second.northAzDeg - meanNorth
                    d = (d + 540.0) % 360.0 - 180.0
                    d * d
                }.average())
                val dts = got.map { (it.second.offsetMs ?: 0L) / 1000.0 }
                val dtMean = dts.average()
                val sDt = kotlin.math.sqrt(dts.map { (it - dtMean) * (it - dtMean) }.average())
                val summary = "联解 %d 包 · 真北 %.2f°（离散 %.2f°）· δt %+.1f s（离散 %.1f s）".format(n, meanNorth, sNorth, dtMean, sDt)
                com.dsh.gyroharness.android.DiagLog.i("solve", summary)
                summary
            }
        }
    }

    private fun exportJointReport(): String {
        val rows = jointRows.value
        if (rows.isEmpty()) return "没有可导出的联解结果"
        return runCatching {
            val dir = File(getExternalFilesDir(null) ?: filesDir, "reports").apply { mkdirs() }
            val f = File(dir, "joint-" + System.currentTimeMillis() + ".txt")
            val sb = StringBuilder()
            sb.appendLine("北辰星图 · 联解报告")
            sb.appendLine("站点: %.6f, %.6f".format(starLat.value, starLon.value))
            val meanNorth = rows.map { it.second }.average()
            rows.forEach { r ->
                var d = r.second - meanNorth
                d = (d + 540.0) % 360.0 - 180.0
                sb.appendLine(r.first + "\t" + "%.3f".format(r.second) + "\t" + "%+.3f".format(d) + "\t" + "%+.1f".format(r.third))
            }
            jointText.value?.let { sb.appendLine("汇总: " + it) }
            f.writeText(sb.toString())
            f.absolutePath
        }.getOrElse { "导出失败：" + it.message }
    }

    // ------------------------------------------------------------------ 标定

    private fun calibSummaryText(): String = deviceCalib?.let {
        "零偏 %.2f° · 外参 %.2f° · 星垂 %.2f°".format(
            it.biasTiltDeg(), it.extrinsic?.angleDeg ?: 0.0, it.starVertical?.magnitudeDeg ?: 0.0,
        )
    } ?: "未加载标定"

    /** 陀螺零偏（rad/s 存储，显示成 °/s）。 */
    private fun gyroBiasText(): String {
        val s = getSharedPreferences("harness", MODE_PRIVATE).getString("gyro_bias", null) ?: return "未标定"
        val v = s.split(",").mapNotNull { it.trim().toDoubleOrNull() }
        if (v.size != 3) return "未标定"
        return "%.4f, %.4f, %.4f °/s".format(
            Math.toDegrees(v[0]), Math.toDegrees(v[1]), Math.toDegrees(v[2]),
        )
    }

    private fun accelBiasText(): String {
        val e = runCatching { AccelBiasStore.load(this) }.getOrNull() ?: return "未标定"
        return "%.3f, %.3f, %.3f m/s²".format(e.bias[0], e.bias[1], e.bias[2])
    }

    /**
     * 六面法加速度零偏：每面 **6 s 倒数**（留出翻手机的时间）+ **15 s 采集**，共 6 面。
     * 单面平放无法分离零偏与重力，必须多面。
     */
    private fun startSixFace() {
        sixFaceJob?.cancel()
        sixFaceMeans.clear()
        sixFaceActive.value = true
        sixFaceFace.value = 0
        sixFaceProgress.value = 0.0
        sixFaceText.value = "准备：" + faceLabels[0] + "（6 秒后开始采集）"
        sixFaceJob = lifecycleScope.launch {
            for (face in 0 until 6) {
                sixFaceFace.value = face
                // 倒数 6 秒
                var t0 = SystemClock.elapsedRealtime()
                while (SystemClock.elapsedRealtime() - t0 < 6_000L) {
                    sixFaceProgress.value = (SystemClock.elapsedRealtime() - t0) / 6_000.0
                    sixFaceText.value = "第 ${face + 1}/6 面：" + faceLabels[face] + " · 倒数 %d s"
                        .format(6 - (SystemClock.elapsedRealtime() - t0) / 1000)
                    delay(100)
                }
                // 采集 15 秒
                calAccel.clear()
                sixFaceProgress.value = 0.0
                t0 = SystemClock.elapsedRealtime()
                while (SystemClock.elapsedRealtime() - t0 < 15_000L) {
                    sixFaceProgress.value = (SystemClock.elapsedRealtime() - t0) / 15_000.0
                    sixFaceText.value = "第 ${face + 1}/6 面：" + faceLabels[face] + " · 采集中 %d%%"
                        .format(((SystemClock.elapsedRealtime() - t0) * 100 / 15_000).toInt())
                    delay(100)
                }
                val snap = synchronized(calLock) { calAccel.toList() }
                val n = snap.size
                if (n < 30) {
                    sixFaceText.value = "第 ${face + 1} 面样本太少（$n），重来"
                    sixFaceActive.value = false
                    sixFaceFace.value = -1
                    return@launch
                }
                sixFaceMeans.add(DoubleArray(3) { k -> snap.map { it[k] }.average() })
                // 一面采完先停住，等用户摆好下一面并手动确认
                if (face < 5) {
                    sixFaceAwaiting.value = true
                    sixFaceText.value = "第 ${face + 1}/6 面已完成。按「继续」后「${faceLabels[face + 1]}」"
                    sixFaceProgress.value = 0.0
                    while (!sixFaceContinue) delay(100)
                    sixFaceContinue = false
                    sixFaceAwaiting.value = false
                }
            }
            // 解算：±X/±Y/±Z 各取平均
            val b = doubleArrayOf(
                (sixFaceMeans[4][0] + sixFaceMeans[5][0]) / 2.0,
                (sixFaceMeans[2][1] + sixFaceMeans[3][1]) / 2.0,
                (sixFaceMeans[0][2] + sixFaceMeans[1][2]) / 2.0,
            )
            val mag = kotlin.math.sqrt(b[0] * b[0] + b[1] * b[1] + b[2] * b[2])
            if (mag > 3.0) {
                sixFaceText.value = "六面结果异常（|b|=%.2f m/s²），已丢弃".format(mag)
                sixFaceActive.value = false
                sixFaceFace.value = -1
                sixFaceMeans.clear()
                return@launch
            }
            val gMag = sixFaceMeans.map {
                kotlin.math.sqrt(it[0] * it[0] + it[1] * it[1] + it[2] * it[2])
            }.average()
            val ok = runCatching {
                AccelBiasStore.save(this@GyroHarnessActivity, b, gMag, 0.0, "六面法（本机）")
            }.getOrDefault(false)
            if (ok) AccelBiasStore.apply(b)
            sixFaceText.value = (if (ok) "六面法已保存：" else "保存失败：") +
                "%.3f, %.3f, %.3f m/s² · g=%.3f".format(b[0], b[1], b[2], gMag)
            sixFaceActive.value = false
            sixFaceFace.value = -1
            sixFaceMeans.clear()
        }
    }

    /** 用户确认后进入下一面。 */
    private fun continueSixFace() {
        sixFaceContinue = true
    }

    // ---- 两体拟合（日/月包 → 天顶偏差）----
    private val twoBodyText = mutableStateOf<String?>(null)
    private var twoBodyResult: TwoBodyCalib.Result? = null
    /** 外参解算结果待二次确认（映射差 > 3° 门限，尚未写入）。 */
    private val pendingExtrinsic = mutableStateOf(false)
    private var pendingExtrinsicCfg: com.dsh.gyroharness.field.ExtrinsicConfig? = null
    /** 两体拟合选中的包（空 = 全部）。 */
    private val twoBodySelected = mutableStateOf<Set<String>>(emptySet())
    private val twoBodyTimeOk = mutableStateOf(false)
    // ---- NTP ----
    private val ntpServer = mutableStateOf("ntp.aliyun.com")
    private val ntpStatus = mutableStateOf("未对时")
    private val ntpOk = mutableStateOf(false)
    /** GNSS 对时状态（脱网可用；需天空视野）。 */
    private val gnssStatus = mutableStateOf("未对时")

    /**
     * GNSS 对时：直接读卫星时刻（location.time 为 UTC 毫秒），**不需要网络**。
     * 干扰/欺骗防护：
     *  - 龄期 >5 s → 视为无星或过旧，不采用；
     *  - 精度 >100 m → 视为信号差/受干扰，不采用；
     *  - 与系统钟差 >1 天 → 时刻异常，不采用；
     *  - 若已有 NTP 结果且两者相差 >5 s → 疑似干扰，不采用。
     */
    private fun syncGnssTime() {
        if (gnssSyncing.value) return
        gnssSyncing.value = true
        gnssStatus.value = "检测 GNSS 时间可信度…"
        syncMsg.value = "检测 GNSS 时间可信度…"
        lifecycleScope.launch {
            try {
                runCatching { gnssTimeRecorder.start() }
                var trust = GnssRecorder.TimeTrust(false, "尚未取得 GPS 实时定位")
                val deadline = SystemClock.elapsedRealtime() + 5_000L
                while (SystemClock.elapsedRealtime() < deadline) {
                    trust = withContext(Dispatchers.IO) {
                        runCatching { gnssTimeRecorder.trustedTimeSample() }.getOrElse {
                            GnssRecorder.TimeTrust(false, "读取 GPS 时间异常：${it.message}")
                        }
                    }
                    gnssTimeTrust.value = trust
                    if (trust.trusted) break
                    delay(250)
                }
                if (!trust.trusted || trust.sample == null) {
                    val msg = "GNSS对时被安全闸拒绝：${trust.reason}"
                    gnssStatus.value = msg
                    syncMsg.value = msg
                } else {
                    applyGnssTimeTrust(trust, automatic = false)
                }
            } finally {
                gnssSyncing.value = false
                if (!statusPanelActive.value) runCatching { gnssTimeRecorder.stop() }
            }
        }
    }

    /** 通过安全闸的 GNSS 时间样本写入：按单调时钟外推到当前真实 UTC，基础不确定度 ±(100+龄期×20) ms。 */
    private fun applyGnssTimeTrust(trust: GnssRecorder.TimeTrust, automatic: Boolean): Boolean {
        val sample = trust.sample ?: return false
        if (!trust.trusted) return false
        val nowElapsed = SystemClock.elapsedRealtime()
        val trueUtcNow = sample.utcMs + (nowElapsed - sample.elapsedRealtimeMs)
        val offset = trueUtcNow - System.currentTimeMillis()
        val base = 100.0 + sample.ageSec.coerceIn(0.0, 30.0) * 20.0
        recordClockSync(offset, source = "gnss", baseUncertaintyMs = base)
        ntpOk.value = true
        twoBodyTimeOk.value = true
        gnssStatus.value = "钟差 %+.1f s · GNSS可信（GPS %d颗 · ±%.0f m · 龄期 %.1f s · 基础不确定度 ±%.0f ms）".format(
            offset / 1000.0, sample.satellitesUsed, sample.accuracyM, sample.ageSec, base,
        )
        ntpStatus.value = "钟差 %+.1f s · GNSS".format(offset / 1000.0)
        val msg = "GNSS可信${if (automatic) "自动" else "手动"}对时成功：GPS ${sample.satellitesUsed}颗 · 偏差 ${offset} ms · 基础不确定度 ±${base.toInt()} ms"
        syncMsg.value = msg
        return true
    }

    /** 手动对时：用户明确输入的 UTC（YYYY-MM-DD HH:mm:ss），只保存本 App 偏移，不改系统时间；基础不确定度按 ±750 ms 计。 */
    private fun applyManualClockSync(targetMs: Long) {
        val offset = targetMs - System.currentTimeMillis()
        recordClockSync(offset, source = "manual", baseUncertaintyMs = 750.0)
        ntpOk.value = true
        twoBodyTimeOk.value = true
        ntpStatus.value = "钟差 %+.1f s · 手动 UTC".format(-offset / 1000.0)
        syncMsg.value = "手动对时成功：UTC %s（用户确认；基础不确定度 ±750 ms）".format(
            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date(targetMs)),
        )
    }
    /** NTP 钟差（ms）：参考时刻 = 帧 wall clock + ntpOffsetMs。 */
    @Volatile private var ntpOffsetMs: Long = 0L
    /** 上次对时时刻（用于复用，避免每次拟合都重新 NTP）。 */
    @Volatile private var ntpAtMs: Long = 0L

    /** 把本次钟差写入 ClockMonitor 持久化，供完整采集页 (FieldScreen) 的曝光中点 UTC 使用。 */
    private fun recordClockSync(offsetMs: Long, source: String = "ntp", baseUncertaintyMs: Double = 5.0) {
        runCatching {
            clockMonitorPhone.recordSync(offsetMs, source = source, baseUncertaintyMs = baseUncertaintyMs)
            clockStatus.value = clockMonitorPhone.status()
            ntpOffsetMs = offsetMs
            ntpAtMs = System.currentTimeMillis()
            syncSnapshotContext()
        }
    }

    /** 对时一次；成功后顺便标记两体拟合的参考时间可信。 */
    private fun syncNtp() {
        if (ntpSyncing.value) return
        ntpSyncing.value = true
        ntpStatus.value = "对时中…"
        lifecycleScope.launch {
            try {
                val r = withContext(Dispatchers.IO) {
                    // 依次：用户选的服务器 → 多服务器回退 → HTTP 授时兜底
                    runCatching { com.dsh.gyroharness.core.NtpClient.query(ntpServer.value, 2000) }.getOrNull()
                        ?: runCatching { com.dsh.gyroharness.core.NtpClient.queryAny(1500) }.getOrNull()
                        ?: runCatching { com.dsh.gyroharness.core.NtpClient.queryHttp(3000) }.getOrNull()
                }
                if (r == null) {
                    ntpOk.value = false
                    twoBodyTimeOk.value = false
                    ntpStatus.value = "对时失败（${ntpServer.value}）"
                    syncMsg.value = "对时失败：无网络或 NTP 不可达（离线时请手动确认 UTC）"
                } else {
                    ntpOk.value = true
                    twoBodyTimeOk.value = true
                    recordClockSync(r.offsetMs, source = "ntp", baseUncertaintyMs = 5.0)
                    ntpStatus.value = "钟差 %+.1f s · %s".format(-r.offsetMs / 1000.0, r.server)
                    syncMsg.value = "对时成功（${r.server}）：偏差 ${r.offsetMs} ms，往返 ${r.rttMs} ms"
                }
            } finally {
                ntpSyncing.value = false
            }
        }
    }

    private fun runTwoBodyFit() {
        twoBodyText.value = "拟合中…"
        lifecycleScope.launch {
            // 提速 1：10 分钟内已对时过就复用结果，不再重复 NTP（每次省 ~20 s）
            val fresh = ntpOk.value && System.currentTimeMillis() - ntpAtMs < 10 * 60_000L
            val ntp = if (fresh) null else withContext(Dispatchers.IO) {
                runCatching { com.dsh.gyroharness.core.NtpClient.query(ntpServer.value, 2000) }.getOrNull()
                    ?: runCatching { com.dsh.gyroharness.core.NtpClient.queryAny(1500) }.getOrNull()
                    ?: runCatching { com.dsh.gyroharness.core.NtpClient.queryHttp(3000) }.getOrNull()
            }
        if (ntp != null) { ntpOffsetMs = ntp.offsetMs; recordClockSync(ntp.offsetMs); syncSnapshotContext(); ntpAtMs = System.currentTimeMillis(); twoBodyTimeOk.value = true }
            val clockOff = if (fresh) ntpOffsetMs else (ntp?.offsetMs ?: ntpOffsetMs)
            val catalog = withContext(Dispatchers.IO) { CatalogHolder.catalog(this@GyroHarnessActivity) }
            val sel = twoBodySelected.value
            val zips = (bundleDir().listFiles { f -> f.isFile && f.name.endsWith(".zip") }?.toList() ?: emptyList())
                .filter { sel.isEmpty() || sel.contains(it.name) }
            // 提速 2：按包并行（FieldAnalyzer 是 CPU 密集，4 路并发）
            val samples: List<TwoBodyFit.Sample> = withContext(Dispatchers.Default) {
                zips.chunked(4).map { chunk ->
                    async<List<TwoBodyFit.Sample>>(Dispatchers.Default) {
                        TwoBodyFit.scanFiles(
                            chunk, starLat.value, starLon.value, catalog, deviceCalib,
                            deviceClockOffsetMs = clockOff,
                        )
                    }
                }.awaitAll().flatten()
            }
            val r = TwoBodyCalib.fit(TwoBodyFit.toObs(samples))
            twoBodyResult = r
            twoBodyText.value = if (r == null) {
                "拟合失败：可用日/月包 ${samples.size} 个（需要 ≥3 个不同方位）"
            } else {
                ("天顶偏差 东 %+.3f° 北 %+.3f° · |%.3f°| · 方位 %.0f° · rms %.3f° · %d 包"
                    .format(r.eastDeg, r.northDeg, r.magnitudeDeg, TwoBodyCalib.directionDeg(r), r.rmsDeg, r.count)) +
                    "\n" + r.notes.joinToString("\n") +
                    (if (deviceCalib?.extrinsic != null) "\n当前外参 %.2f° → 以上是相对它的残余 %.3f°；写入时做增量合成 M_new = M_delta·M_old（不覆盖现有外参）".format(deviceCalib!!.extrinsic!!.angleDeg, r.magnitudeDeg) else "") +
                    if (twoBodyTimeOk.value) {
                        "\n参考时间：NTP 校时成功（钟差 %+.1f s），可用于写盘".format(-clockOff / 1000.0)
                    } else {
                        "\n⚠ NTP 校时失败：钟差会混进结果，只能粗估，禁止写盘"
                    }
            }
        }
    }

    /** 只在用户确认参考时间已校准后调用。 */
    private fun writeTwoBodyExtrinsic(): String {
        val r = twoBodyResult ?: return "还没有拟合结果"
        if (!twoBodyTimeOk.value) return "参考时间未校准（NTP 失败），不允许写盘"
        if (com.dsh.gyroharness.android.CalibrationProfiles.isActiveFrozen(this))
            return "当前 profile 已冻结，禁止写入外参（到「成对 Profile 管理」解冻或新建 profile）"
        // 两体拟合给的是"扣掉现有外参之后的**残余**倾角"，不是新外参本身。
        // 2026-12-14 起改为**增量合成**：M_new = M_delta · M_old（up' = M_delta·(M_old·up)），
        // 残余只修正现有映射、不再覆盖原外参（旧实现把残余当成完整外参写盘，属语义错误）。
        val cur = deviceCalib?.extrinsic
        if (cur != null && r.magnitudeDeg > 8.0) {
            return "拒绝写入：拟合残余 |%.2f°| 过大（>8°），观测几何或数据可疑，请先核对包".format(r.magnitudeDeg)
        }
        val cfg = r.composeOnto(cur)
        return runCatching {
            val json = cfg.toJson()
            listOfNotNull(getExternalFilesDir(null), filesDir).forEach { d ->
                File(d, com.dsh.gyroharness.field.ExtrinsicConfig.FILE).writeText(json)
            }
            // 外参变了，旧星垂不再适用（StarVertical.correctUp 内部使用外参）：
            // 备份并移除，强制重新拟星垂。
            val svInvalidated = com.dsh.gyroharness.android.DeviceParams.invalidateStarVerticalAfterExtrinsic(this)
            runCatching { com.dsh.gyroharness.android.CalibrationProfiles.captureActive(this) }
            deviceCalib = DeviceCalib.load(this)
            (if (cur != null) {
                "已写入外参（增量合成）：旧 %.3f° ∘ 残余 %.3f°（方位 %.0f°）→ 新 %.3f°".format(
                    cur.angleDeg, r.magnitudeDeg, TwoBodyCalib.directionDeg(r), cfg.angleDeg,
                )
            } else {
                "已写入外参：%.3f°（天顶偏差方向 %.0f°；此前未标定，残余即全部修正）".format(
                    cfg.angleDeg, TwoBodyCalib.directionDeg(r),
                )
            }) +
                if (svInvalidated) "\n旧星垂已备份并移除（外参已变，需重新拟星垂）" else ""
        }.getOrElse { "写入失败：" + it.message }
    }

    private fun startImuCalib() {
        imuCalibJob?.cancel()
        imuCollecting.value = false
        synchronized(calLock) { calAccel.clear(); calGyro.clear() }
        imuCollecting.value = true
        imuProgress.value = 0.0
        imuResult.value = "采集中：平放别动（只标陀螺零偏）"
        imuCalibJob = lifecycleScope.launch {
            val t0 = SystemClock.elapsedRealtime()
            while (SystemClock.elapsedRealtime() - t0 < 60_000L) {
                imuProgress.value = (SystemClock.elapsedRealtime() - t0) / 60_000.0
                delay(200)
            }
            imuCollecting.value = false
            imuProgress.value = 1.0
            val snap = synchronized(calLock) { calGyro.toList() }
            val n = snap.size
            if (n < 100) {
                imuResult.value = "样本太少（$n），重试"
                return@launch
            }
            val g = DoubleArray(3) { k -> snap.map { it[k] }.average() }
            getSharedPreferences("harness", MODE_PRIVATE).edit()
                .putString("gyro_bias", "%f,%f,%f".format(g[0], g[1], g[2])).apply()
            imuResult.value = "陀螺零偏已保存：%.4f, %.4f, %.4f °/s（样本 %d）· 加速度零偏未改动"
                .format(Math.toDegrees(g[0]), Math.toDegrees(g[1]), Math.toDegrees(g[2]), n)
        }
    }

    /** 读 zip 里的 session.json note（不解压整包；带 mtime 缓存），用于自动筛选 cal- 点阵内参包。 */
    private fun manifestNote(file: File): String {
        val key = file.absolutePath + "|" + file.lastModified()
        return bundleNoteCache.getOrPut(key) {
            runCatching {
                java.util.zip.ZipFile(file).use { z ->
                    val e = z.getEntry("session.json") ?: return@use ""
                    z.getInputStream(e).bufferedReader(Charsets.UTF_8).use {
                        com.dsh.gyroharness.field.SessionManifest.fromJson(it.readText()).note
                    }
                }
            }.getOrDefault("")
        }
    }

    /** cal- 前缀包含点阵内参、垂线/点阵板外参；内参列表只收真正的点阵内参包。 */
    private fun isIntrinsicCalibZip(file: File): Boolean {
        if (!file.name.startsWith("cal-")) return false
        val n = manifestNote(file).uppercase(java.util.Locale.US)
        return n.contains("CALIBRATION") && !n.contains("PLUMB") && !n.contains("DOTGRID")
    }

    private fun runExtrinsicOn(zipName: String) {
        lifecycleScope.launch {
            extrinsicSolveText.value = "解算外参标定包…"
            imuResult.value = extrinsicSolveText.value
            pendingExtrinsicCfg = null
            pendingExtrinsic.value = false
            val zip = bundles.value.firstOrNull { it.name == zipName } ?: File(bundleDir(), zipName).takeIf { it.isFile }
            if (zip == null) {
                val msg = "没找到所选 ext- 外参标定包：请刷新列表或先拍 8 帧"
                extrinsicSolveText.value = msg; imuResult.value = msg
                return@launch
            }
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    val catalog = CatalogHolder.catalog(this@GyroHarnessActivity)
                    com.dsh.gyroharness.field.BundleReader.open(zip).use { reader ->
                        com.dsh.gyroharness.field.ExtrinsicEstimator.estimate(reader, catalog)
                    }
                }.getOrNull()
            }
            val cfg = r?.config
            if (cfg == null) {
                val msg = "外参未通过：" + (r?.let { "帧对 ${it.pairsUsed} · ${it.message}" } ?: "解算失败")
                extrinsicSolveText.value = msg; imuResult.value = msg
                return@launch
            }
            val cur = deviceCalib?.extrinsic
            // 与完整采集页同一门闸：映射最大差 > 3° 需二次确认后才写入
            val diffDeg = cfg.maxMappingDiffDeg(cur)
            if (cur != null && diffDeg > 3.0) {
                pendingExtrinsicCfg = cfg
                pendingExtrinsic.value = true
                val msg = ("解出外参 %.2f°，与现有 %.2f° 的天顶映射最大差 %.1f°（超过 3° 门限）。\n" +
                    "默认不写入。确认数据可靠后点「强制写入（二次确认）」，否则点「取消」。")
                    .format(cfg.angleDeg, cur.angleDeg, diffDeg)
                extrinsicSolveText.value = msg; imuResult.value = msg
            } else {
                val msg = applyExtrinsicConfig(cfg, forced = false) + " · 帧对 ${r!!.pairsUsed} · ${r.message}"
                extrinsicSolveText.value = msg; imuResult.value = msg
            }
        }
    }

    private fun runIntrinsicOn(zipName: String) {
        lifecycleScope.launch {
            intrinsicSolveText.value = "解算内参中…（点阵检测 + 标定，约数秒）"
            val zip = bundles.value.firstOrNull { it.name == zipName } ?: File(bundleDir(), zipName).takeIf { it.isFile }
            if (zip == null) {
                intrinsicSolveText.value = "内参解算失败：没找到所选 cal- 点阵内参包，请刷新列表"
                return@launch
            }
            val outcome = withContext(Dispatchers.Default) {
                com.dsh.gyroharness.field.IntrinsicCalibrator.solve(zip)
            }
            val r = outcome.result
            if (r == null) {
                intrinsicSolveText.value = "内参解算失败：" + (outcome.error ?: "未知错误")
                return@launch
            }
            if (r.rmsPx > 8.0) {
                intrinsicSolveText.value = ("内参残差过大（rms %.2f px，可用 %d 帧 / 跳过 %d 帧），未写入。\n" +
                    "请检查点阵是否清晰、完整、占画面 1/2 以上，并覆盖更多俯仰/左右/距离后重拍。")
                    .format(r.rmsPx, r.framesUsed, r.framesSkipped)
                return@launch
            }
            val camId = Regex("cam(\\d+)").find(zipName)?.groupValues?.getOrNull(1) ?: "0"
            val json = org.json.JSONObject()
                .put("rms_px", r.rmsPx)
                .put("fx", r.fx).put("fy", r.fy).put("cx", r.cx).put("cy", r.cy)
                .put("width", r.width).put("height", r.height)
                .put("frames_used", r.framesUsed).put("frames_skipped", r.framesSkipped)
                .put("scale_applied", r.scaleApplied)
                .put("note", "Gyro Harness 机内点阵内参解算（零畸变针孔；桌面 Python/OpenCV 可补全畸变系数）")
                .toString(2)
            val wrote = runCatching {
                listOfNotNull(getExternalFilesDir(null), filesDir).forEach { dir ->
                    File(dir, "calibration-cam$camId.json").writeText(json, Charsets.UTF_8)
                }
                true
            }.getOrDefault(false)
            runCatching { fieldCtrl.refreshPreflight(fieldState.value.clock) }
            intrinsicSolveText.value = ("内参解算%s：fx=%.2f fy=%.2f cx=%.2f cy=%.2f · rms=%.2f px（%d/%d 帧，跳过 %d%s）\n" +
                "→ calibration-cam%s.json（%dx%d%s）")
                .format(
                    if (wrote) "成功并写入" else "成功但写入失败", r.fx, r.fy, r.cx, r.cy, r.rmsPx,
                    r.framesUsed, r.framesUsed + r.framesSkipped, r.framesSkipped,
                    if (r.scaleApplied == 2.0) "，raw16 已 ×2" else "",
                    camId, r.width, r.height, if (r.rmsPx > 2.5) "；残差偏大请复核" else "",
                )
        }
    }

    /** 写入外参配置（外部+私有），并使旧星垂失效；forced=二次确认后写入。 */
    private fun applyExtrinsicConfig(cfg: com.dsh.gyroharness.field.ExtrinsicConfig, forced: Boolean): String {
        if (com.dsh.gyroharness.android.CalibrationProfiles.isActiveFrozen(this))
            return "当前 profile 已冻结，禁止覆盖外参（到「成对 Profile 管理」解冻或新建 profile）"
        val json = cfg.toJson()
        listOfNotNull(getExternalFilesDir(null), filesDir).forEach { d ->
            File(d, com.dsh.gyroharness.field.ExtrinsicConfig.FILE).writeText(json)
        }
        val svInvalidated = com.dsh.gyroharness.android.DeviceParams.invalidateStarVerticalAfterExtrinsic(this)
        runCatching { com.dsh.gyroharness.android.CalibrationProfiles.captureActive(this) }
        deviceCalib = DeviceCalib.load(this)
        return "外参已%s：%.2f°".format(if (forced) "强制写入（二次确认）" else "写入", cfg.angleDeg) +
            if (svInvalidated) "；旧星垂已备份并移除（需重新拟星垂）" else ""
    }

    private fun confirmPendingExtrinsic() {
        val cfg = pendingExtrinsicCfg ?: return
        pendingExtrinsicCfg = null
        pendingExtrinsic.value = false
        imuResult.value = runCatching { applyExtrinsicConfig(cfg, forced = true) }
            .getOrElse { "写入失败：" + it.message }
    }

    private fun cancelPendingExtrinsic() {
        pendingExtrinsicCfg = null
        pendingExtrinsic.value = false
        imuResult.value = "已取消：保留现有外参，未写入。"
    }

    // ------------------------------------------------------------------ 辅助

    /** 最近日志（供设置页弹窗查看）。 */
    private fun logText(): String = com.dsh.gyroharness.android.DiagLog.tail(120).joinToString("\n")

    /** 导出日志到外部目录，返回路径。 */
    private fun exportDiagLog(): String = runCatching {
        val dir = File(getExternalFilesDir(null) ?: filesDir, "logs").apply { mkdirs() }
        val f = File(dir, "diag-" + java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date()) + ".txt")
        f.writeText(logText())
        val msg = "日志已导出：" + f.absolutePath
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show()
        msg
    }.getOrElse {
        val msg = "导出失败：" + it.message
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show()
        msg
    }

    /** 上游 0.9.139 StatusContent 模板的数据快照。 */
    private fun hubStatuses(): HubStatusSnapshot {
        val st = fieldState.value
        val clk = clockStatus.value ?: runCatching { clockMonitorPhone.status() }.getOrNull()
        val intr = st.intrinsics ?: runCatching { com.dsh.gyroharness.android.CameraProbe.loadCalibrationFile(this, "0") }.getOrNull()
        val bias = runCatching { AccelBiasStore.load(this) }.getOrNull()
        val biasText = bias?.let { b ->
            "(%.1f, %.1f, %.1f) mg · 等效倾斜 %.2f°".format(
                b.bias[0] * 101.97, b.bias[1] * 101.97, b.bias[2] * 101.97,
                Math.toDegrees(
                    Math.atan(
                        kotlin.math.sqrt(b.bias[0] * b.bias[0] + b.bias[1] * b.bias[1] + b.bias[2] * b.bias[2]) / 9.80665,
                    ),
                ),
            )
        } ?: "未标定（设置 → 标定）"
        return HubStatusSnapshot(
            cameraText = st.cameraLine.ifBlank { "未检查（点刷新）" },
            cameraOk = st.cameraLine.isNotBlank(),
            intrinsicsText = intr?.let { "fx=%.1f  fy=%.1f  来源 %s".format(it.fx, it.fy, it.source) } ?: "未检查",
            intrinsicsOk = intr != null,
            imuFallbackHz = hold.snapshot().gyroHz,
            extrinsicText = st.extrinsicText.ifBlank { deviceCalib?.extrinsic?.let { "外参 %.2f°".format(it.angleDeg) } ?: "未加载" },
            extrinsicOk = st.extrinsicText.contains("已载入") || deviceCalib?.extrinsic != null,
            ephemerisText = com.dsh.gyroharness.android.EphemerisAvailability.statusText(this),
            ephemerisOk = com.dsh.gyroharness.astro.ephemeris.JplEphemeris.isInstalled(),
            accelBiasText = biasText,
            accelBiasOk = bias?.calibrated == true,
            gnssText = "%s · %s · 卫星 %d".format(
                st.gnssPermission,
                if (st.gnssReady) st.gnssLastFixText else "尚未定位",
                st.gnssSatellites,
            ),
            gnssOk = st.gnssReady,
            clockText = if (clk == null || clk.offlineHours.isInfinite()) "从未对时" else "脱网 %.1f 小时 · ±%d ms".format(clk.offlineHours, clk.clockUncertaintyMs.toInt()),
            clockOk = clk != null && !clk.stale && !clk.offlineHours.isInfinite(),
            syncMsg = syncMsg.value,
            gnssTimeTrust = gnssTimeTrust.value,
            gnssAutoEnabled = autoGnssEnabled.value,
            syncingNtp = ntpSyncing.value,
            versionLabel = "${BuildConfig.VERSION_NAME}（versionCode ${BuildConfig.VERSION_CODE}）",
        )
    }

    private fun openStarPreview() {
        previewView?.let { runCatching { fieldCtrl.openPreview(it) } }
    }

    private fun fillLocationFromSystem() {
        runCatching {
            val lm = getSystemService(LOCATION_SERVICE) as android.location.LocationManager
            val loc = lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            if (loc != null) {
                starLat.value = loc.latitude
                starLon.value = loc.longitude
                syncSnapshotContext()
            }
        }
    }

    // ---------------- 解算快照上下文 / 常用站点 ----------------

    /** 保存当前选择的采集曝光/ISO（跨页面、重启保持）。 */
    private fun saveCaptureParams() {
        runCatching {
            getSharedPreferences("preview_params", MODE_PRIVATE).edit()
                .putLong("capture_exp_ns", exposureNs.value)
                .putInt("capture_iso", isoState.value)
                .apply()
        }
    }

    /**
     * 拍摄姿态：设备 +Y（机头）与水平面的夹角（度）。
     * 水平持机 ≈ 0°；竖直举机对着太阳/月亮时 +Y 接近天顶 → 60°–90°。
     * 机头方位 = 设备 +Y 在地面上的投影的方位；投影越短，对倾角越敏感、越不可靠。
     */
    private fun headingElevationDeg(upCam: DoubleArray): Double {
        val c = com.dsh.gyroharness.astro.DeviceFrame.cameraFromDevice(90)
        val yx = c[0][1]; val yy = c[1][1]; val yz = c[2][1]
        val d = yx * upCam[0] + yy * upCam[1] + yz * upCam[2]
        return Math.toDegrees(kotlin.math.asin(d.coerceIn(-1.0, 1.0)))
    }

    /** 把当前站点与 NTP 钟差同步给采集控制器（写入采集包的 solve_snapshot）。 */
    private fun syncSnapshotContext() {
        runCatching {
            fieldCtrl.snapshotSiteLat = starLat.value
            fieldCtrl.snapshotSiteLon = starLon.value
            fieldCtrl.snapshotNtpOffsetMs = ntpOffsetMs
        }
    }

    /** 切换当前站点（手动输入 / 常用站点列表）；同步解算快照上下文。 */
    private fun applySite(la: Double, lo: Double, name: String?) {
        starLat.value = la
        starLon.value = lo
        syncSnapshotContext()
        if (name != null) {
            android.widget.Toast.makeText(this@GyroHarnessActivity, "已切换站点：$name", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    /** 手动添加一个常用站点（也用于"保存当前为站点"）。 */
    private fun addSite(name: String, lat: Double, lon: Double) {
        val entry = com.dsh.gyroharness.field.SiteEntry(name.trim().ifBlank { "站点" }, lat, lon)
        val (merged, added) = com.dsh.gyroharness.field.SiteBook.merge(sites.value, listOf(entry))
        if (added > 0) {
            sites.value = merged
            com.dsh.gyroharness.android.SiteStore.save(this, merged)
            android.widget.Toast.makeText(this@GyroHarnessActivity, "已保存站点：${entry.name}", android.widget.Toast.LENGTH_SHORT).show()
        } else {
            android.widget.Toast.makeText(this@GyroHarnessActivity, "列表里已有相同站点", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun deleteSite(s: com.dsh.gyroharness.field.SiteEntry) {
        sites.value = sites.value.filterNot { it == s }
        com.dsh.gyroharness.android.SiteStore.save(this, sites.value)
    }

    /** 从文件文本导入常用站点（逐行 "名称,纬度,经度" 或 JSON；重复项跳过）。 */
    private fun importSites(text: String) {
        val parsed = runCatching { com.dsh.gyroharness.field.SiteBook.parseImport(text) }.getOrDefault(emptyList())
        if (parsed.isEmpty()) {
            android.widget.Toast.makeText(
                this@GyroHarnessActivity,
                "未解析到有效站点：每行「名称,纬度,经度」，或站点 JSON",
                android.widget.Toast.LENGTH_LONG,
            ).show()
            return
        }
        val (merged, added) = com.dsh.gyroharness.field.SiteBook.merge(sites.value, parsed)
        sites.value = merged
        com.dsh.gyroharness.android.SiteStore.save(this, merged)
        android.widget.Toast.makeText(
            this@GyroHarnessActivity,
            "导入完成：解析 ${parsed.size} 个，新增 $added 个" + if (parsed.size - added > 0) "（重复 ${parsed.size - added} 个跳过）" else "",
            android.widget.Toast.LENGTH_LONG,
        ).show()
    }
}
