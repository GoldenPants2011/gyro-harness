// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import com.dsh.gyroharness.astro.DeviceFrame
import com.dsh.gyroharness.astro.Moon
import com.dsh.gyroharness.astro.SkyContext
import com.dsh.gyroharness.astro.StarCatalog
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.field.BundleReader
import com.dsh.gyroharness.field.DeviceCalib
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.field.FieldAnalyzer
import java.io.File
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin

/**
 * **固定外参、重拟星垂**。
 *
 * 星垂在 `StarVertical.correctUp` 里的作用是设备系小旋转 `dt`：
 * ```
 * E = M_ext · M_dev
 * up_dev = E⁻¹·up_cam ; up_dev' = up_dev + dt×up_dev ; up_cam' = E·up_dev'
 * ```
 * 等价于把**相机系天顶**绕 `e = E·dt` 转了一下：`up' ≈ up + e×up`。
 *
 * 天体高度对天顶旋转是线性的：
 * ```
 * d(alt) = e · (up × v̂)          （v̂ = 天体在相机系的方向）
 * ```
 * 未知量 4 个：`e`（3）+ 设备钟偏差 δt（1，因为模型高度随时间变）。
 * 观测：每个日/月包一条 `alt_model − alt_meas`。
 */
object StarVerticalFit {

    data class Obs(
        val tag: String,
        /** 相机系天顶（已过外参，**未过星垂**）。 */
        val upCam: DoubleArray,
        /** 天体在相机系的方向。 */
        val bodyDir: DoubleArray,
        /** 实测视高度（度，已扣折射）。 */
        val altMeasDeg: Double,
        /** 该包参考时刻（wall clock，ms）。 */
        val utcMs: Long,
    )

    data class Result(
        /** 设备系小旋转（弧度），可直接写 star-vertical.json 的 dt_deg。 */
        val dtRad: DoubleArray,
        /** 拟合出的设备钟偏差（s）。 */
        val clockOffsetSec: Double,
        /** 残差 rms（度）。 */
        val rmsDeg: Double,
        val count: Int,
        val notes: List<String>,
    ) {
        val magnitudeDeg: Double get() = Math.toDegrees(Math.sqrt(dtRad[0] * dtRad[0] + dtRad[1] * dtRad[1] + dtRad[2] * dtRad[2]))
        /**
         * 序列化；带 `extrinsicFingerprint` 时写入 `extrinsic_fingerprint`，
         * 供载入端校验"这份星垂是否仍配套当前外参"。
         */
        fun toJson(extrinsicFingerprint: String = ""): String =
            """{"dt_deg":[${Math.toDegrees(dtRad[0])},${Math.toDegrees(dtRad[1])},${Math.toDegrees(dtRad[2])}],""" +
                """"note":"固定外参重拟","source":"star-vertical-refit",""" +
                """"extrinsic_fingerprint":"$extrinsicFingerprint"}"""
    }

    /** 从采集包里提取观测（每个包取最能解出姿态的一帧）。 */
    fun scan(
        dir: File,
        latDeg: Double,
        lonDeg: Double,
        catalog: StarCatalog,
        extrinsic: ExtrinsicConfig?,
        calib: DeviceCalib?,
        orientation: Int = 90,
    ): List<Obs> {
        return scanFiles(dir.listFiles { f -> f.isFile && f.name.endsWith(".zip") }?.toList() ?: emptyList(), latDeg, lonDeg, catalog, extrinsic, calib, orientation)
    }

    /** 按指定文件列表提取观测。 */
    fun scanFiles(
        zips: List<File>,
        latDeg: Double,
        lonDeg: Double,
        catalog: StarCatalog,
        extrinsic: ExtrinsicConfig?,
        calib: DeviceCalib?,
        orientation: Int = 90,
    ): List<Obs> {
        val out = ArrayList<Obs>()
        for (zip in zips.sortedBy { it.name }) {
            val isSun = zip.name.startsWith("sun-")
            val isMoon = zip.name.startsWith("moon-")
            if (!isSun && !isMoon) continue
            runCatching {
                BundleReader.open(zip).use { reader ->
                    // 注意：这里**不传 starVertical**，观测的是"扣外参后、未扣星垂"的天顶
                    val analysis = FieldAnalyzer.analyze(
                        reader, catalog,
                        extrinsic = extrinsic,
                        starVertical = null,
                        accelBiasOverride = calib?.accelBias,
                    )
                    val fr = analysis.frames.firstOrNull { it.upCam != null } ?: return@use
                    val loaded = reader.loadFrame(fr.index)
                    val cam = analysis.intrinsics.toCameraIntrinsics(loaded.width, loaded.height)
                    val center = if (isSun) {
                        SunFix.matchedFilterSpot(
                            loaded.luminance, loaded.width, loaded.height,
                            kotlin.math.tan(Moon.SUN_RADIUS_KM / 1.496e8) * cam.fx,
                        )?.let { it.cx to it.cy }
                    } else {
                        Moon.fitDisk(
                            loaded.luminance, loaded.width, loaded.height,
                            minAreaPx = maxOf(32, loaded.width * loaded.height / 20000),
                            minRadiusPx = 2.5,
                        )?.let { it.cx to it.cy }
                    } ?: return@use
                    val up = V.unit(fr.upCam!!)
                    val body = V.unit(cam.unproject(center.first, center.second))
                    val altApp = Math.PI / 2 - acos(V.dot(body, up).coerceIn(-1.0, 1.0))
                    val altTrue = altApp - Moon.refractionRad(altApp)
                    if (altTrue < Math.toRadians(3.0)) return@use
                    out.add(
                        Obs(
                            tag = zip.name,
                            upCam = up,
                            bodyDir = body,
                            altMeasDeg = Math.toDegrees(altTrue),
                            utcMs = fr.wallClockUtcMs,
                        ),
                    )
                }
            }
        }
        return out
    }

    /** 联合最小二乘：e（3）+ δt（1）。 */
    fun fit(
        obs: List<Obs>,
        latDeg: Double,
        lonDeg: Double,
        extrinsic: ExtrinsicConfig?,
        orientation: Int = 90,
    ): Result? {
        if (obs.size < 5) return null
        val eMat = extrinsicMatrix(extrinsic)
        val mdev = DeviceFrame.cameraFromDevice(orientation)
        val E = matMul(eMat, mdev)
        val site = Moon.Site(Math.toRadians(latDeg), Math.toRadians(lonDeg))

        // 设计矩阵 4 列：w(3) + dAlt/dt(1)
        val rows = ArrayList<DoubleArray>()
        val rhs = ArrayList<Double>()
        for (o in obs) {
            val w = cross(o.upCam, o.bodyDir)
            val modelAlt0 = modelAlt(site, o.utcMs, isSun = o.tag.startsWith("sun-"))
            val modelAltP = modelAlt(site, o.utcMs + 60_000L, isSun = o.tag.startsWith("sun-"))
            val dPerSec = (modelAltP - modelAlt0)          // 弧度 / 60 s
            rows.add(doubleArrayOf(w[0], w[1], w[2], dPerSec * 60.0)) // 每 60 s 的贡献
            rhs.add(Math.toRadians(o.altMeasDeg) - modelAlt0)
        }
        val sol = solveLeastSquares(rows, rhs) ?: return null
        // e 是相机系天顶旋转；dt = E⁻¹ e = Eᵀ e
        val dt = matVec(transpose(E), doubleArrayOf(sol[0], sol[1], sol[2]))
        // 残差
        var ss = 0.0
        for (i in obs.indices) {
            val pred = rows[i].let { r -> r[0] * sol[0] + r[1] * sol[1] + r[2] * sol[2] + r[3] * sol[3] }
            val d = rhs[i] - pred
            ss += d * d
        }
        val rms = Math.toDegrees(Math.sqrt(ss / obs.size))
        val notes = ArrayList<String>()
        notes.add("参与 %d 个日月包".format(obs.size))
        if (rms > 0.5) notes.add("⚠ 残差 %.2f° 偏大：观测几何或时间可能有问题".format(rms))
        return Result(dt, sol[3], rms, obs.size, notes)
    }

    private fun modelAlt(site: Moon.Site, utcMs: Long, isSun: Boolean): Double {
        val gast = SkyContext.at(utcMs).gast
        val eph = if (isSun) Moon.sunEphemerisAt(utcMs) else Moon.ephemerisAt(utcMs)
        return Moon.altitudeRad(site, eph, utcMs, gast)
    }

    // ---- 线性代数 ----
    private fun solveLeastSquares(rows: List<DoubleArray>, rhs: List<Double>): DoubleArray? {
        val n = rows.first().size
        val ata = Array(n) { DoubleArray(n) }
        val atb = DoubleArray(n)
        for (i in rows.indices) {
            for (j in 0 until n) {
                for (k in 0 until n) ata[j][k] += rows[i][j] * rows[i][k]
                atb[j] += rows[i][j] * rhs[i]
            }
        }
        // 高斯消元（带部分主元）
        val m = Array(n) { r -> DoubleArray(n + 1) { c -> if (c < n) ata[r][c] else atb[r] } }
        for (col in 0 until n) {
            var piv = col
            for (r in col + 1 until n) if (kotlin.math.abs(m[r][col]) > kotlin.math.abs(m[piv][col])) piv = r
            if (kotlin.math.abs(m[piv][col]) < 1e-12) return null
            val tmp = m[col]; m[col] = m[piv]; m[piv] = tmp
            for (r in 0 until n) {
                if (r == col) continue
                val f = m[r][col] / m[col][col]
                for (c in col..n) m[r][c] -= f * m[col][c]
            }
        }
        return DoubleArray(n) { m[it][n] / m[it][it] }
    }

    private fun extrinsicMatrix(ext: ExtrinsicConfig?): Array<DoubleArray> {
        val mm = ext?.m
        if (mm != null) return arrayOf(
            doubleArrayOf(mm[0], mm[1], mm[2]),
            doubleArrayOf(mm[3], mm[4], mm[5]),
            doubleArrayOf(mm[6], mm[7], mm[8]),
        )
        val rx = ext?.rx ?: 0.0
        val ry = ext?.ry ?: 0.0
        val rz = ext?.rz ?: 0.0
        return arrayOf(
            doubleArrayOf(1.0, -rz, ry),
            doubleArrayOf(rz, 1.0, -rx),
            doubleArrayOf(-ry, rx, 1.0),
        )
    }

    private fun matMul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> =
        Array(3) { i -> DoubleArray(3) { j -> (0..2).sumOf { k -> a[i][k] * b[k][j] } } }

    private fun transpose(a: Array<DoubleArray>): Array<DoubleArray> =
        Array(3) { i -> DoubleArray(3) { j -> a[j][i] } }

    private fun matVec(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
        m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
        m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
        m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
    )

    private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(
        a[1] * b[2] - a[2] * b[1],
        a[2] * b[0] - a[0] * b[2],
        a[0] * b[1] - a[1] * b[0],
    )
}

