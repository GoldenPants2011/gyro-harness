// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.field

import com.dsh.gyroharness.astro.DeviceFrame
import com.dsh.gyroharness.astro.V
import android.content.Context
import java.io.File
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 本机标定参数聚合：**加速度零偏 + 相机-IMU 外参 + 星垂修正**。
 *
 * 盲对时/定位链里，"天顶方向"必须经过这三步修正，否则时间会错到分钟级：
 *  - 加速度零偏 0.31 m/s² ≈ **1.8° 的倾角误差** → 恒星时错约 2.1° → **≈8 分钟**；
 *  - 外参 4.89° 同量级；
 *  - 星垂修正是残余 0.75° 级的小倾角。
 *
 * 这三份文件由 `DeviceParams` 在设备上初始化/标定，放在 App 私有目录；
 * 离线分析/单测可以直接 `load(dir)` 读。
 *
 * 纯 Kotlin（不依赖 Android），可直接单测。
 */
class DeviceCalib(
    /** 加速度计零偏（m/s²，设备系）。 */
    val accelBias: DoubleArray?,
    /** 相机-IMU 外参（残余旋转，作用在相机系）。 */
    val extrinsic: ExtrinsicConfig?,
    /** 仅星光定位分支的垂直修正（设备系小倾角）。 */
    val starVertical: StarVertical?,
    val sensorOrientation: Int = 90,
) {

    val biasMagnitude: Double
        get() = accelBias?.let { sqrt(it[0] * it[0] + it[1] * it[1] + it[2] * it[2]) } ?: 0.0

    /** 零偏带来的倾角误差（度）。 */
    fun biasTiltDeg(g: Double = DEFAULT_G): Double = if (g <= 0) 0.0 else {
        Math.toDegrees(kotlin.math.asin((biasMagnitude / g).coerceIn(0.0, 1.0)))
    }

    /**
     * 原始加速度（设备系，m/s²）→ 修正后的**相机系天顶**。
     *
     * 顺序与 `FieldAnalyzer.gravityAt` 一致：
     * 扣零偏 → 归一化 → 设备系到相机系 → 外参 → （可选）星垂修正。
     */
    fun upCamera(accel: DoubleArray, applyStarVertical: Boolean = true, g: Double = DEFAULT_G): DoubleArray {
        val a = accelBias?.let {
            doubleArrayOf(accel[0] - it[0], accel[1] - it[1], accel[2] - it[2])
        } ?: accel.copyOf()
        val upDev = V.unit(a)
        var upCam = V.unit(matVec(DeviceFrame.cameraFromDevice(sensorOrientation), upDev))
        extrinsic?.let { upCam = it.applyTo(upCam) }
        if (applyStarVertical) {
            starVertical?.let { upCam = it.correctUp(upCam, extrinsic, sensorOrientation) }
        }
        return V.unit(upCam)
    }

    /** 不做任何修正的天顶（对照用）。 */
    fun upCameraRaw(accel: DoubleArray): DoubleArray {
        val upDev = V.unit(accel)
        return V.unit(matVec(DeviceFrame.cameraFromDevice(sensorOrientation), upDev))
    }

    companion object {
        const val DEFAULT_G = 9.80665
                const val ACCEL_BIAS_FILE = "accel-bias.json"
        const val STAR_VERTICAL_FILE = "star-vertical.json"

        /**
         * 从目录读三份参数；一个都没有时返回 null（调用方按"零修正"处理）。
         * 缺哪个就当哪个是零修正。
         */
        fun load(dir: File): DeviceCalib? {
            if (!dir.isDirectory) return null
            val bias = readAccelBias(File(dir, ACCEL_BIAS_FILE))
            val ext = ExtrinsicConfig.load(File(dir, ExtrinsicConfig.FILE))
            // 星垂与外参联动：文件里记录了生成时的外参指纹，不匹配则拒绝使用
            // （旧文件没有指纹 → extrinsicFingerprint 为空 → 继续兼容）。
            val svRaw = StarVertical.load(File(dir, STAR_VERTICAL_FILE))
            val sv = if (svRaw == null) null else {
                val fp = ext?.fingerprint()
                if (svRaw.extrinsicFingerprint.isBlank() || fp == null || svRaw.extrinsicFingerprint == fp) svRaw else null
            }
            if (bias == null && ext == null && sv == null) return null
            return DeviceCalib(accelBias = bias, extrinsic = ext, starVertical = sv)
        }

        /**
         * **统一加载入口（2026-12-14 起全 App 只有这一套优先级）**：
         * 每个文件都独立按「外部私有目录优先 → 内部私有目录回退」解析。
         *
         * 为什么外部优先：外部目录 `/sdcard/Android/data/<pkg>/files/` 是 adb push / 用户可替换的
         * 目录（上一版界面与 DeviceCalib.load(external) 的既有约定）；内部目录是 App 自标定写入的副本。
         * 只要所有写入方同时写两个目录（`AccelBiasStore.save`、外参/星垂写入均已如此），两边就一致。
         *
         * 星垂还额外与解析出的外参做指纹校验：不匹配则丢弃（旧文件无指纹 → 兼容）。
         */
        fun load(context: Context): DeviceCalib? {
            val dirs = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
            val bias = dirs.firstNotNullOfOrNull { readAccelBias(File(it, ACCEL_BIAS_FILE)) }
            val ext = dirs.firstNotNullOfOrNull { ExtrinsicConfig.load(File(it, ExtrinsicConfig.FILE)) }
            val fp = ext?.fingerprint()
            val sv = dirs.firstNotNullOfOrNull { d ->
                val raw = StarVertical.load(File(d, STAR_VERTICAL_FILE)) ?: return@firstNotNullOfOrNull null
                if (raw.extrinsicFingerprint.isBlank() || fp == null || raw.extrinsicFingerprint == fp) raw else null
            }
            if (bias == null && ext == null && sv == null) return null
            return DeviceCalib(accelBias = bias, extrinsic = ext, starVertical = sv)
        }

        /** 解析 accel-bias.json（字段 bx/by/bz/g）。 */
        fun readAccelBias(file: File): DoubleArray? {
            if (!file.isFile) return null
            val txt = runCatching { file.readText() }.getOrNull() ?: return null
            fun field(name: String): Double? {
                val m = Regex("\"" + name + "\"\\s*:\\s*(-?[0-9.eE+]+)").find(txt) ?: return null
                return m.groupValues[1].toDoubleOrNull()
            }
            val bx = field("bx") ?: return null
            val by = field("by") ?: return null
            val bz = field("bz") ?: return null
            // 合理性：零偏不该超过 0.5 m/s²（≈5% g），否则多半是文件写坏了
            val n = sqrt(bx * bx + by * by + bz * bz)
            if (n > 0.5 || abs(bx) < 0.0) return null
            return doubleArrayOf(bx, by, bz)
        }
    }
}

private fun matVec(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(
    m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
    m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
    m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
)
