// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.android

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.io.File

/** 采集单个姿态的静止加速度均值（用于六位置零偏标定）。 */
class ImuBiasCalibrator(context: Context) : SensorEventListener {

    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val samples = ArrayList<DoubleArray>(2048)
    @Volatile private var collecting = false
    @Volatile var lastStd = 0.0
        private set
    @Volatile var sampleCount = 0
        private set

    fun startPose() {
        samples.clear()
        lastStd = 0.0
        sampleCount = 0
        collecting = true
        accel?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    /** 取消/关闭时调用：停止采样并注销监听（保存前关闭不会遗留传感器监听）。 */
    fun cancel() {
        collecting = false
        runCatching { sm.unregisterListener(this) }
    }

    /** 结束当前姿态，返回平均加速度向量（设备系）与"抖动"标准差；无数据返回 null。 */
    fun endPose(): Pair<DoubleArray, Double>? {
        collecting = false
        sm.unregisterListener(this)
        if (samples.size < 40) return null
        val n = samples.size.toDouble()
        val mean = doubleArrayOf(
            samples.sumOf { it[0] } / n,
            samples.sumOf { it[1] } / n,
            samples.sumOf { it[2] } / n,
        )
        var varSum = 0.0
        for (s in samples) for (i in 0..2) {
            val d = s[i] - mean[i]
            varSum += d * d
        }
        lastStd = Math.sqrt(varSum / (samples.size * 3))
        return mean to lastStd
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        if (!collecting || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        samples.add(doubleArrayOf(event.values[0].toDouble(), event.values[1].toDouble(), event.values[2].toDouble()))
        sampleCount = samples.size
    }
}

/**
 * 加速度计零偏的持久化。
 *
 * 2026-12-14 统一优先级（与 DeviceCalib.load(context)、ExtrinsicConfig.load(context)、
 * DeviceParams.starVertical 一致）：**外部私有目录优先 → 内部私有目录回退**；
 * 写入时两个目录都写（外部不可写时至少内部成功）。
 */
object AccelBiasStore {
    private const val FILE = "accel-bias.json"
    private const val MAP_FILE = "accel-map.json"

    class Entry(val bias: DoubleArray, val g: Double, val rms: Double, val note: String, val savedAtUtcMs: Long) {
        /** 首次安装写入的零值不算已标定。 */
        val calibrated: Boolean get() = note.isNotBlank() && !note.startsWith("首次安装置零")
    }

    private fun dirs(context: Context): List<File> =
        listOfNotNull(context.getExternalFilesDir(null), context.filesDir)

    private fun parseEntry(f: File): Entry? {
        if (!f.isFile) return null
        val t = f.readText()
        fun num(key: String): Double =
            Regex("\"" + key + "\"\\s*:\\s*([-0-9.eE+]+)").find(t)?.groupValues?.get(1)?.toDouble() ?: 0.0
        fun str(key: String): String =
            Regex("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").find(t)?.groupValues?.get(1) ?: ""
        return Entry(
            doubleArrayOf(num("bx"), num("by"), num("bz")),
            num("g"), num("rms"), str("note"), num("saved_at").toLong(),
        )
    }

    fun load(context: Context): Entry? = runCatching {
        for (d in dirs(context)) parseEntry(File(d, FILE))?.let { return@runCatching it }
        null
    }.getOrNull()

    fun save(context: Context, bias: DoubleArray, g: Double, rms: Double, note: String = "六位置法标定"): Boolean =
        runCatching {
            val json = """{"bx":${bias[0]},"by":${bias[1]},"bz":${bias[2]},"g":$g,"rms":$rms,"note":"$note","saved_at":${System.currentTimeMillis()}}"""
            var any = false
            for (d in dirs(context)) {
                runCatching { File(d, FILE).writeText(json) }.onSuccess { any = true }
            }
            if (!any) return@runCatching false
            apply(bias)
            true
        }.getOrDefault(false)

    fun clear(context: Context) {
        dirs(context).forEach { d -> runCatching { File(d, FILE).delete() } }
        apply(null)
    }

    /** 把零偏应用到离线/在线重力估计（FieldAnalyzer.gravityAt）。 */
    fun apply(bias: DoubleArray?) {
        com.dsh.gyroharness.field.FieldAnalyzer.accelBias = bias
    }

    /** 加速度计映射矩阵（星空自标定结果），存 accel-map.json（外部优先 → 内部）。 */
    fun loadMap(context: Context): DoubleArray? = runCatching {
        for (d in dirs(context)) {
            val f = File(d, MAP_FILE)
            if (!f.isFile) continue
            val t = f.readText()
            val arr = Regex("""\[([^\]]*)\]""").find(t)?.groupValues?.get(1)
                ?.split(",")?.mapNotNull { it.trim().toDoubleOrNull() } ?: continue
            if (arr.size == 9) return@runCatching arr.toDoubleArray()
        }
        null
    }.getOrNull()


    fun applyMap(m: DoubleArray?) {
        com.dsh.gyroharness.field.FieldAnalyzer.accelMap = m
    }

    /** App 启动时调用：读取并生效。 */
    fun loadAndApply(context: Context) {
        apply(load(context)?.bias)
        applyMap(loadMap(context))
    }
}
