// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.offline

import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.ephemeris.JplEphemeris
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.FieldAnalyzer
import com.dsh.gyroharness.harness.MoonFix
import com.dsh.gyroharness.harness.SunFix
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.system.exitProcess

/**
 * 纯 JVM 离线批量评测 CLI（不需要手机；由 tools/offline 下各 PowerShell 脚本调用 :app:offlineEval）。
 *
 * 模式：
 *   stars    星光包：FieldAnalyzer(当前标定/星表/DE440s) + SolveChain → 对时误差/天顶赤纬误差/rms
 *   starpair 同 stars，并 includeStarPairZenith=true → 输出星对支持数/星对与Wahba矢量差（诊断）
 *   sun      太阳包：SunFix（天顶=upModelCam 或 gravityAt 回退，同生产 Activity）
 *   moon     月亮包：MoonFix（同上）
 *   inspect  读取包 manifest：相机/内参/帧尺寸缩放/畸变/来源 一览（不跑解算）
 *
 * 大目录：协调进程按 --jobs N 拉起 N 个独立 JVM worker 分片处理，再合并 CSV 与 summary；
 * 每个 worker 只加载一次星表/kernel；FieldAnalyzer 不要求线程安全（进程隔离）。
 */
object OfflineEvalMain {
    private val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    @JvmStatic
    fun main(args: Array<String>) {
        try {
            if (args.isEmpty() || args[0] in setOf("--help", "-h", "help")) {
                println(USAGE)
                return
            }
            var cfgPath: String? = null
            var worker: Pair<Int, Int>? = null
            var i = 0
            while (i < args.size) {
                when (args[i]) {
                    "--config" -> { cfgPath = args.getOrNull(i + 1); i += 2 }
                    "--worker" -> {
                        val parts = (args.getOrNull(i + 1) ?: "").split(",")
                        worker = (parts.getOrNull(0)?.toIntOrNull() ?: 0) to (parts.getOrNull(1)?.toIntOrNull() ?: 1)
                        i += 2
                    }
                    else -> i++
                }
            }
            val cfgFile = File(cfgPath ?: error("缺少 --config <config.txt>"))
            val cfg = Config.load(cfgFile)
            val zips = collectInputs(cfg)
            if (zips.isEmpty()) error("没有找到符合条件的 zip：inputs=${cfg.inputs.map { it.absolutePath }} mode=${cfg.mode}")
            if (worker != null) {
                val (idx, total) = worker
                val shard = zips.filterIndexed { n, _ -> n % total == idx }
                val out = File(cfg.outDir, "parts/$idx").apply { mkdirs() }
                out.resolve("worker.log").appendText("worker $idx/$total zips=${shard.size}\n")
                if (shard.isNotEmpty()) runTask(cfg, shard, out)
                return
            }
            if (cfg.mode == "inspect") {
                cfg.outDir.mkdirs()
                runInspect(cfg, zips, cfg.outDir)
                return
            }
            val jobs = cfg.jobs.coerceIn(1, 32)
            if (jobs <= 1 || zips.size <= 1) {
                cfg.outDir.mkdirs()
                runTask(cfg, zips, cfg.outDir)
                return
            }
            createWorkers(cfg, cfgFile, zips, jobs)
        } catch (e: Throwable) {
            System.err.println("OFFLINE_EVAL_ERROR: ${e::class.java.simpleName}: ${e.message}")
            e.printStackTrace()
            exitProcess(1)
        }
    }

    private const val USAGE = """OfflineEvalMain --config <config.txt>

config.txt（UTF-8，每行 key=value，# 注释；input 可重复）：
 mode=stars|starpair|sun|moon|inspect
 input=<zip 文件或目录，可多行>
 outDir=<输出目录>
 jobs=4                         # >1 且多个 zip 时进程级并行（每个 worker 独立 JVM）
 catalog=hybrid                 # hybrid|j2000|j2016|path
 calib=docs/diagnostics/active-pair-20261222   # current|old|目录
 accelBiasDir=app/src/test/resources/device-params
 kernel=app/src/main/assets/de440s.bsp
 de440s=true                    # false 回退旧 Meeus（太阳/月亮）
 starPair=false                 # stars 模式也可开启
 minMatched=5
 maxDecErr=1.0
 lat=30.8                  # 太阳/月亮解算站点（生产默认当前站点）
 lon=120.7
 useTruthSite=false         # sun/moon：true 时优先用包内可信 GNSS 真值站点；无真值回退 lat/lon（eval-sunmoon 默认 true）
 ntpOffsetMs=0                  # 仅旧包（无 utcExposureMidMs）回退加钟差

输出（outDir）：star_frames.csv / sun_frames.csv / moon_frames.csv / intrinsics.csv + summary.txt
"""

    private class Config(
        val mode: String,
        val inputs: List<File>,
        val outDir: File,
        val jobs: Int,
        val catalog: String,
        val calib: File,
        val accelBiasDir: File,
        val kernel: File,
        val de440s: Boolean,
        val starPair: Boolean,
        val minMatched: Int,
        val maxDecErr: Double,
        val lat: Double,
        val lon: Double,
        val ntpOffsetMs: Long,
        val useTruthSite: Boolean,
    ) {
        companion object {
            fun load(f: File): Config {
                val map = linkedMapOf<String, MutableList<String>>()
                f.readLines(Charsets.UTF_8).forEach { raw ->
                    val line = raw.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEach
                    val p = line.indexOf('=')
                    if (p <= 0) return@forEach
                    val k = line.substring(0, p).trim().lowercase(Locale.US)
                    val v = line.substring(p + 1).trim()
                    map.getOrPut(k) { ArrayList() }.add(v)
                }
                fun one(k: String, d: String): String =
                    map[k.lowercase(Locale.US)]?.lastOrNull()?.takeIf { it.isNotEmpty() } ?: d
                fun bool(k: String, d: Boolean) = when (one(k, d.toString()).lowercase(Locale.US)) {
                    "1", "true", "on", "yes" -> true
                    "0", "false", "off", "no" -> false
                    else -> d
                }
                val mode = one("mode", "stars").lowercase(Locale.US)
                val inputs = map["input"].orEmpty().map { File(it) }
                val outDir = File(one("outDir", "app/build/offline-eval/run-${System.currentTimeMillis()}"))
                val catalogPath = when (one("catalog", "hybrid").lowercase(Locale.US)) {
                    "hybrid" -> "app/src/main/assets/stars-hybrid.bin"
                    "j2000", "stars" -> "app/src/main/assets/stars.bin"
                    "j2016" -> "app/src/main/assets/stars-j2016.bin"
                    else -> one("catalog", "app/src/main/assets/stars-hybrid.bin")
                }
                val calib = when (one("calib", "current").lowercase(Locale.US)) {
                    "current" -> File("docs/diagnostics/active-pair-20261222")
                    "old" -> File("docs/diagnostics/backup-before-plumb-pair-20261222")
                    else -> File(one("calib", "docs/diagnostics/active-pair-20261222"))
                }
                return Config(
                    mode = mode, inputs = inputs, outDir = outDir,
                    jobs = one("jobs", "1").toIntOrNull() ?: 1,
                    catalog = catalogPath, calib = calib,
                    accelBiasDir = File(one("accelBiasDir", "app/src/test/resources/device-params")),
                    kernel = File(one("kernel", "app/src/main/assets/de440s.bsp")),
                    de440s = bool("de440s", true), starPair = bool("starPair", mode == "starpair"),
                    minMatched = one("minMatched", "5").toIntOrNull() ?: 5,
                    maxDecErr = one("maxDecErr", "1.0").toDoubleOrNull() ?: 1.0,
                    lat = one("lat", "30.8").toDoubleOrNull() ?: 30.8,
                    lon = one("lon", "120.7").toDoubleOrNull() ?: 120.7,
                    ntpOffsetMs = one("ntpOffsetMs", "0").toLongOrNull() ?: 0L,
                    useTruthSite = bool("useTruthSite", false),
                )
            }
        }
    }

    private fun collectInputs(cfg: Config): List<File> {
        val out = LinkedHashSet<File>()
        val mode = cfg.mode
        for (inp in cfg.inputs) {
            if (!inp.exists()) { System.err.println("跳过不存在输入：${inp.absolutePath}"); continue }
            if (inp.isFile) { if (inp.name.endsWith(".zip", true)) out.add(inp.canonicalFile); continue }
            if (inp.isDirectory) {
                inp.walkTopDown().filter { it.isFile && it.name.endsWith(".zip", true) }
                    .forEach { f ->
                        val n = f.name.lowercase(Locale.US)
                        val keep = when (mode) {
                            "sun" -> n.startsWith("sun-")
                            "moon" -> n.startsWith("moon-")
                            "stars", "starpair" -> !(n.startsWith("sun-") || n.startsWith("moon-") || n.startsWith("cal-") || n.startsWith("ext-") || n.startsWith("synthetic-"))
                            else -> true
                        }
                        if (keep) out.add(f.canonicalFile)
                    }
            }
        }
        return out.sortedBy { it.name }
    }

    // ------------------------------------------------------------------ output

    private fun esc(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    private fun csvRow(vararg v: Any?): String = v.joinToString(",") { esc(it?.toString() ?: "") }

    private class Table(val headers: List<String>) {
        val rows = ArrayList<List<String>>()
        fun add(vararg v: Any?) { rows.add(v.map { it?.toString() ?: "" }) }
        fun header(): String = csvRow(*headers.toTypedArray())
    }

    private fun writeTable(dir: File, name: String, t: Table): File {
        dir.mkdirs()
        val f = File(dir, name)
        f.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write(t.header()); w.write("\n")
            for (r in t.rows) { w.write(csvRow(*r.toTypedArray())); w.write("\n") }
        }
        return f
    }

    private fun parseCsv(line: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var q = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (q) {
                if (c == '"') {
                    if (i + 1 < line.length && line[i + 1] == '"') { sb.append('"'); i++ } else q = false
                } else sb.append(c)
            } else {
                when (c) {
                    '"' -> q = true
                    ',' -> { out.add(sb.toString()); sb.setLength(0) }
                    else -> sb.append(c)
                }
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    private fun readMaps(f: File): List<Map<String, String>> {
        if (!f.isFile) return emptyList()
        val lines = f.readLines(Charsets.UTF_8).filter { it.isNotEmpty() }
        if (lines.isEmpty()) return emptyList()
        val head = parseCsv(lines[0])
        return lines.drop(1).mapNotNull { ln ->
            val vals = parseCsv(ln)
            if (vals.size != head.size) null else head.indices.associate { head[it] to vals[it] }
        }
    }

    private fun median(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]
    private fun mean(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.average()
    private fun f3(x: Double): String = if (x.isNaN()) "" else "%.3f".format(Locale.US, x)
    private fun f2(x: Double): String = if (x.isNaN()) "" else "%.2f".format(Locale.US, x)
    private fun f1(x: Double): String = if (x.isNaN()) "" else "%.1f".format(Locale.US, x)

    // ------------------------------------------------------------------ workers

    private fun createWorkers(cfg: Config, cfgFile: File, zips: List<File>, jobs: Int) {
        val outDir = cfg.outDir
        val partsDir = File(outDir, "parts")
        if (partsDir.exists()) partsDir.deleteRecursively()
        partsDir.mkdirs()
        val cp = System.getProperty("offline.classpath") ?: System.getProperty("java.class.path")
        val javaBin = File(File(System.getProperty("java.home"), "bin"), "java.exe").takeIf { it.isFile } ?: File(File(System.getProperty("java.home"), "bin"), "java")
        val fileName = tableName(cfg.mode)
        val procs = ArrayList<Pair<Int, Process>>()
        for (idx in 0 until jobs) {
            val partOut = File(partsDir, idx.toString()).apply { mkdirs() }
            val log = File(partOut, "worker.log")
            val arg = File(partOut, "worker.args")
            arg.writeText(
                listOf(
                    "-Xmx2g", "-Dfile.encoding=UTF-8",
                    "-cp", "\"" + cp.replace('\\', '/') + "\"",
                    "com.dsh.gyroharness.offline.OfflineEvalMain",
                    "--config", "\"" + cfgFile.absolutePath.replace('\\', '/') + "\"",
                    "--worker", "$idx,$jobs",
                ).joinToString("\n"), Charsets.UTF_8,
            )
            val pb = ProcessBuilder(javaBin.absolutePath, "@" + arg.absolutePath)
            pb.directory(File("").absoluteFile)
            pb.redirectErrorStream(true)
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(log))
            val p = pb.start()
            procs.add(idx to p)
        }
        var failed = false
        for ((idx, p) in procs) {
            val code = p.waitFor()
            if (code != 0) {
                failed = true
                val log = File(partsDir, "$idx/worker.log")
                System.err.println("worker $idx 退出码 $code；日志：${log.absolutePath}\n" + log.readText().takeLast(2000))
            }
        }
        if (failed) error("至少一个 worker 失败；保留 parts 目录以便排查")
        // 合并各分片 CSV
        val out = File(outDir, fileName)
        out.bufferedWriter(Charsets.UTF_8).use { w ->
            var head: String? = null
            for (idx in 0 until jobs) {
                val f = File(partsDir, "$idx/$fileName")
                if (!f.isFile) continue
                val lines = f.readLines(Charsets.UTF_8).filter { it.isNotEmpty() }
                if (lines.isEmpty()) continue
                if (head == null) { head = lines[0]; w.write(head); w.write("\n") }
                for (ln in lines.drop(1)) { w.write(ln); w.write("\n") }
            }
        }
        writeSummary(cfg.mode, File(outDir, fileName), File(outDir, "summary.txt"))
    }

    private fun tableName(mode: String): String = when (mode) {
        "stars", "starpair" -> "star_frames.csv"
        "sun" -> "sun_frames.csv"
        "moon" -> "moon_frames.csv"
        "inspect" -> "intrinsics.csv"
        else -> error("未知 mode=$mode（支持 stars|starpair|sun|moon|inspect）")
    }

    private fun runTask(cfg: Config, zips: List<File>, dir: File) {
        dir.mkdirs()
        when (cfg.mode) {
            "stars", "starpair" -> evalStars(cfg, zips, dir)
            "sun" -> evalSunMoon(cfg, zips, dir, sun = true)
            "moon" -> evalSunMoon(cfg, zips, dir, sun = false)
            "inspect" -> runInspect(cfg, zips, dir)
            else -> error("未知 mode=${cfg.mode}")
        }
        writeSummary(cfg.mode, File(dir, tableName(cfg.mode)), File(dir, "summary.txt"))
    }

    private fun loadCalib(cfg: Config): Pair<DeviceCalib, DoubleArray?> {
        val c = DeviceCalib.load(cfg.calib) ?: error("读不到标定目录：${cfg.calib.absolutePath}")
        val bias = c.accelBias ?: DeviceCalib.load(cfg.accelBiasDir)?.accelBias
        return c to bias
    }

    private fun loadCatalog(cfg: Config): StarCatalog {
        val f = File(cfg.catalog)
        require(f.isFile) { "星表不存在：${f.absolutePath}" }
        return StarCatalog.fromFile(f)
    }

    private fun setEphemeris(cfg: Config) {
        if (cfg.de440s) {
            val k = cfg.kernel
            require(k.isFile) { "DE440s kernel 不存在：${k.absolutePath}" }
            require(JplEphemeris.install(k)) { "DE440s 安装失败：${k.absolutePath}" }
        } else {
            JplEphemeris.uninstall()
        }
    }

    // ------------------------------------------------------------------ stars

    private fun evalStars(cfg: Config, zips: List<File>, dir: File) {
        val calib = loadCalib(cfg).first
        val catalog = loadCatalog(cfg)
        setEphemeris(cfg)
        val pair = cfg.starPair || cfg.mode == "starpair"
        val t = Table(listOf(
            "package", "frame", "valid", "matched", "detections", "rms_arcsec", "gravity_sigma_deg",
            "utc_frame_ms", "utc_solved_ms", "dt_frame_s", "utc_gnss_ms", "dt_gnss_s",
            "dec_err_deg", "north_az_deg", "zenith_sigma_arcsec", "reason",
            "pair_support", "pair_total", "pair_diff_arcsec",
        ))
        println("[stars] de440s=${JplEphemeris.isInstalled()} pair=$pair calib=${cfg.calib.name} catalog=${File(cfg.catalog).name} zips=${zips.size}")
        for (zip in zips) {
            runCatching {
                BundleReader.open(zip).use { reader ->
                    val analysis = FieldAnalyzer.analyze(
                        reader, catalog,
                        extrinsic = calib.extrinsic, starVertical = calib.starVertical,
                        accelBiasOverride = calib.accelBias, accelMapOverride = null,
                        includeStarPairZenith = pair,
                    )
                    val truth = analysis.truth?.takeIf { it.trusted }
                    for (fr in analysis.frames) {
                        val frameUtc = fr.wallClockUtcMs + if (fr.utcCorrected) 0L else cfg.ntpOffsetMs
                        val rot = fr.rotationTod
                        val up = fr.upModelCam
                        var solved: SolveChain.Result? = null
                        if (rot != null && up != null) {
                            solved = runCatching {
                                SolveChain.fromPlate(rot, up, cfg.lon, cfg.lat, frameUtc, frameUtc)
                            }.getOrNull()
                        }
                        val decErr = solved?.let { it.zenithDecDeg - cfg.lat } ?: Double.NaN
                        val dt = solved?.let { (it.utcMillis - frameUtc) / 1000.0 } ?: Double.NaN
                        val dtGnss = if (solved != null && truth != null) (solved.utcMillis - truth.utcMillis) / 1000.0 else Double.NaN
                        val valid = solved != null && fr.reason == null && fr.matched >= cfg.minMatched && abs(decErr) <= cfg.maxDecErr
                        t.add(
                            zip.name, fr.index, if (valid) 1 else 0, fr.matched, fr.detections, f1(fr.rmsArcsec), f3(fr.gravitySigmaDeg),
                            frameUtc, solved?.utcMillis ?: "", f2(dt), truth?.utcMillis ?: "", f2(dtGnss),
                            f3(decErr), solved?.let { f2(it.northAzDeg) } ?: "", solved?.let { f0(it.sigmaAzDeg * 3600.0) } ?: "", fr.reason ?: "",
                            if (pair) fr.pairSupport else "", if (pair) fr.pairTotal else "",
                            if (pair) fr.pairZenithDiffArcsec?.let { f1(it) } ?: "" else "",
                        )
                    }
                }
            }.onFailure { System.err.println("  ${zip.name}: ${it::class.java.simpleName}: ${it.message}") }
        }
        writeTable(dir, tableName(cfg.mode), t)
    }

    private fun f0(x: Double): String = if (x.isNaN()) "" else "%.0f".format(Locale.US, x)

    // ------------------------------------------------------------------ sun/moon

    private fun evalSunMoon(cfg: Config, zips: List<File>, dir: File, sun: Boolean) {
        val (calib, defaultBias) = loadCalib(cfg)
        val catalog = loadCatalog(cfg)
        setEphemeris(cfg)
        val t = Table(listOf(
            "package", "frame", "kind", "solved", "utc_frame_ms", "utc_solved_ms", "dt_frame_s",
            "utc_gnss_ms", "dt_gnss_s", "alt_resid_deg", "north_az_deg", "sigma_ms",
            "gravity_sigma_deg", "quality", "notes", "site_lat", "site_lon", "site_source",
        ))
        println("[${if (sun) "sun" else "moon"}] de440s=${JplEphemeris.isInstalled()} calib=${cfg.calib.name} zips=${zips.size}")
        for (zip in zips) {
            runCatching {
                BundleReader.open(zip).use { reader ->
                    val analysis = FieldAnalyzer.analyze(
                        reader, catalog,
                        extrinsic = calib.extrinsic, starVertical = calib.starVertical,
                        accelBiasOverride = calib.accelBias, accelMapOverride = null,
                    )
                    val truth = analysis.truth?.takeIf { it.trusted }
                    // 2026-12-25：太阳/月亮计时评测优先使用包内可信 GNSS 真值站点，避免像
                    // 30.8/120.7 这种脱敏取整坐标引入约 7–11 s 的站点偏差；没有可信真值时回退配置站点。
                    val siteLat = if (cfg.useTruthSite) truth?.lat ?: cfg.lat else cfg.lat
                    val siteLon = if (cfg.useTruthSite) truth?.lon ?: cfg.lon else cfg.lon
                    val siteSource = when {
                        cfg.useTruthSite && truth != null -> "gnss_truth"
                        cfg.useTruthSite -> "config_fallback_no_truth"
                        else -> "config"
                    }
                    val imu = reader.readImu()
                    val metas = reader.frameMetas().associateBy { it.index }
                    val ori = reader.manifest.camera?.sensorOrientation ?: 90
                    for (fr in analysis.frames) {
                        val loaded = runCatching { reader.loadFrame(fr.index) }.getOrNull() ?: continue
                        val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                        val top = fr.upModelCam ?: run {
                            val meta = metas[fr.index] ?: return@run null
                            val g = FieldAnalyzer.gravityAt(
                                imu, meta, ori, extrinsic = calib.extrinsic,
                                accelBias = calib.accelBias ?: defaultBias, accelMap = null,
                            )
                            if (g.valid) g.upCam else null
                        } ?: continue
                        val frameUtc = fr.wallClockUtcMs + if (fr.utcCorrected) 0L else cfg.ntpOffsetMs
                        var utc = 0L
                        var altResid = Double.NaN
                        var north = Double.NaN
                        var sigmaMs = Double.NaN
                        var quality = ""
                        var notes = ""
                        val ok: Boolean
                        if (sun) {
                            val s = SunFix.solve(
                                lum = loaded.luminance, width = loaded.width, height = loaded.height,
                                camera = cam, upCam = top, latDeg = siteLat, lonDeg = siteLon,
                                approxUtcMs = frameUtc, deviceMs = frameUtc,
                                sigmaDeg = hypot(0.10, fr.gravitySigmaDeg),
                            )
                            ok = s != null
                            if (s != null) {
                                utc = s.utcMillis; altResid = s.altResidDeg; north = s.northAzDeg; sigmaMs = s.sigmaMs
                                quality = "r=%.1fpx peak=%.3f".format(Locale.US, s.diskRadiusPx, s.peak)
                                notes = s.notes.joinToString(" | ")
                            }
                        } else {
                            val m = MoonFix.solve(
                                lum = loaded.luminance, width = loaded.width, height = loaded.height,
                                camera = cam, upCam = top, latDeg = siteLat, lonDeg = siteLon,
                                approxUtcMs = frameUtc, deviceMs = frameUtc,
                                sigmaDeg = hypot(0.05, fr.gravitySigmaDeg),
                            )
                            ok = m != null
                            if (m != null) {
                                utc = m.utcMillis; altResid = m.altResidDeg; north = m.northAzDeg; sigmaMs = m.sigmaMs
                                quality = "r=%.1fpx lit=%.3f".format(Locale.US, m.diskRadiusPx, m.litFraction)
                                notes = m.notes.joinToString(" | ")
                            }
                        }
                        val dt = if (ok) (utc - frameUtc) / 1000.0 else Double.NaN
                        val dtGnss = if (ok && truth != null) (utc - truth.utcMillis) / 1000.0 else Double.NaN
                        t.add(
                            zip.name, fr.index, if (sun) "sun" else "moon", if (ok) 1 else 0, frameUtc,
                            if (ok) utc else "", f2(dt), truth?.utcMillis ?: "", f2(dtGnss),
                            f3(altResid), if (ok) f2(north) else "", if (ok) f0(sigmaMs) else "",
                            f3(fr.gravitySigmaDeg), quality, notes.replace("\n", " "),
                            "%.7f".format(Locale.US, siteLat), "%.7f".format(Locale.US, siteLon), siteSource,
                        )
                    }
                }
            }.onFailure { System.err.println("  ${zip.name}: ${it::class.java.simpleName}: ${it.message}") }
        }
        writeTable(dir, tableName(cfg.mode), t)
    }

    // ------------------------------------------------------------------ inspect

    private fun runInspect(cfg: Config, zips: List<File>, dir: File) {
        val t = Table(listOf(
            "package", "app_version", "camera_id", "active_array", "pixel_array", "sensor_mm", "focal_mm",
            "lens_intrinsic_calibration", "lens_distortion", "intrinsics_wxh", "fx", "fy", "cx", "cy",
            "k1", "k2", "k3", "p1", "p2", "source", "projection", "frame_wxh", "frame_source",
            "scaled_fx", "scaled_fy", "scaled_cx", "scaled_cy", "scaled_k1", "scaled_p2",
        ))
        for (zip in zips) {
            runCatching {
                BundleReader.open(zip).use { reader ->
                    val m = reader.manifest
                    val intr = m.intrinsics
                    val cam = m.camera
                    val fr = m.frames.firstOrNull()
                    var sfx = ""; var sfy = ""; var scx = ""; var scy = ""; var sk1 = ""; var sp2 = ""
                    if (intr != null && fr != null) {
                        val c = intr.toCameraIntrinsics(fr.width.takeIf { it > 0 } ?: intr.width, fr.height.takeIf { it > 0 } ?: intr.height)
                        sfx = f3(c.fx); sfy = f3(c.fy); scx = f3(c.cx); scy = f3(c.cy); sk1 = "%.8f".format(Locale.US, c.k1); sp2 = "%.8f".format(Locale.US, c.p2)
                    }
                    t.add(
                        zip.name, m.appVersion, cam?.usedCameraId ?: "",
                        cam?.let { "${it.activeArrayW}x${it.activeArrayH}" } ?: "", cam?.let { "${it.pixelArrayW}x${it.pixelArrayH}" } ?: "",
                        cam?.let { "%.6fx%.6f".format(Locale.US, it.sensorPhysicalWmm, it.sensorPhysicalHmm) } ?: "",
                        cam?.focalLengthsMm?.joinToString("+") { "%.6f".format(Locale.US, it) } ?: "",
                        cam?.intrinsicCalibration?.joinToString(";") { "%.8f".format(Locale.US, it) } ?: "",
                        cam?.distortion?.joinToString(";") { "%.8f".format(Locale.US, it) } ?: "",
                        intr?.let { "${it.width}x${it.height}" } ?: "", f3(intr?.fx ?: Double.NaN), f3(intr?.fy ?: Double.NaN),
                        f3(intr?.cx ?: Double.NaN), f3(intr?.cy ?: Double.NaN), intr?.let { "%.8f".format(Locale.US, it.k1) } ?: "",
                        intr?.let { "%.8f".format(Locale.US, it.k2) } ?: "", intr?.let { "%.8f".format(Locale.US, it.k3) } ?: "",
                        intr?.let { "%.8f".format(Locale.US, it.p1) } ?: "", intr?.let { "%.8f".format(Locale.US, it.p2) } ?: "",
                        intr?.source ?: "", intr?.projection ?: "", fr?.let { "${it.width}x${it.height}" } ?: "", fr?.source ?: "",
                        sfx, sfy, scx, scy, sk1, sp2,
                    )
                }
            }.onFailure { System.err.println("  ${zip.name}: ${it::class.java.simpleName}: ${it.message}") }
        }
        writeTable(dir, "intrinsics.csv", t)
        println("[inspect] ${t.rows.size} packages → ${File(dir, "intrinsics.csv").absolutePath}")
    }

    // ------------------------------------------------------------------ summary

    private fun writeSummary(mode: String, csv: File, out: File) {
        val rows = readMaps(csv)
        val sb = StringBuilder()
        sb.appendLine("mode=$mode")
        sb.appendLine("csv=${csv.absolutePath}")
        sb.appendLine("rows=${rows.size}")
        when (mode) {
            "stars", "starpair" -> {
                val ok = rows.filter { it["valid"] == "1" }
                val dts = ok.mapNotNull { it["dt_frame_s"]?.toDoubleOrNull() }.map { abs(it) }
                val dtG = ok.mapNotNull { it["dt_gnss_s"]?.toDoubleOrNull() }.map { abs(it) }
                val dec = ok.mapNotNull { it["dec_err_deg"]?.toDoubleOrNull() }.map { abs(it) }
                val rms = ok.mapNotNull { it["rms_arcsec"]?.toDoubleOrNull() }
                sb.appendLine("valid_frames=${ok.size} packages=${ok.map { it["package"] }.distinct().size}")
                sb.appendLine("mean_abs_dt_s=${f2(mean(dts))} median_abs_dt_s=${f2(median(dts))} max_abs_dt_s=${f2(dts.maxOrNull() ?: Double.NaN)}")
                sb.appendLine("mean_abs_dt_gnss_s=${f2(mean(dtG))} mean_abs_dec_err_deg=${f3(mean(dec))} mean_rms_arcsec=${f1(mean(rms))}")
                if (mode == "starpair") {
                    val pr = ok.filter { it["pair_diff_arcsec"].orEmpty().isNotEmpty() }
                    val pd = pr.mapNotNull { it["pair_diff_arcsec"]?.toDoubleOrNull() }
                    sb.appendLine("pair_frames=${pr.size} pair_support_sum=${pr.sumOf { it["pair_support"]?.toIntOrNull() ?: 0 }} pair_total_sum=${pr.sumOf { it["pair_total"]?.toIntOrNull() ?: 0 }}")
                    sb.appendLine("pair_diff_arcsec mean=${f1(mean(pd))} median=${f1(median(pd))} min=${f1(pd.minOrNull() ?: Double.NaN)} max=${f1(pd.maxOrNull() ?: Double.NaN)}")
                }
            }
            "sun", "moon" -> {
                val ok = rows.filter { it["solved"] == "1" }
                val dts = ok.mapNotNull { it["dt_frame_s"]?.toDoubleOrNull() }.map { abs(it) }
                val dtG = ok.mapNotNull { it["dt_gnss_s"]?.toDoubleOrNull() }.map { abs(it) }
                val sig = ok.mapNotNull { it["sigma_ms"]?.toDoubleOrNull() }.map { it / 1000.0 }
                sb.appendLine("solved_frames=${ok.size} packages=${ok.map { it["package"] }.distinct().size}")
                sb.appendLine("mean_abs_dt_s=${f2(mean(dts))} median_abs_dt_s=${f2(median(dts))} max_abs_dt_s=${f2(dts.maxOrNull() ?: Double.NaN)}")
                sb.appendLine("mean_abs_dt_gnss_s=${f2(mean(dtG))} mean_sigma_s=${f1(mean(sig))}")
            }
            else -> {}
        }
        out.writeText(sb.toString(), Charsets.UTF_8)
        print(sb.toString())
        if (mode != "inspect") println("CSV: ${csv.absolutePath}\nSUMMARY: ${out.absolutePath}")
    }
}
