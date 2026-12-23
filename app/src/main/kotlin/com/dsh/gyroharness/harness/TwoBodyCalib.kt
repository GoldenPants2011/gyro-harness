// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.astro.HandEye
import com.dsh.gyroharness.astro.mul
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * **两体天顶拟合**：用日月的高度角残差反推"天顶方向偏差"。
 *
 * 观测：每个日月包解出一条 (方位 az, 高度残差 δalt = 实测 − 模型)。
 * 若天顶在设备系里偏了一个小角度 (a, b)（东/北分量），则高度残差随方位呈：
 *
 *     δalt ≈ a·cos(az) + b·sin(az)
 *
 * 用多个方位不同的观测做线性最小二乘，解出 (a, b)，再转成 `ExtrinsicConfig`
 * 的小旋转（作用在"相机系天顶方向"上）。
 *
 * 与手眼标定的区别：手眼吃"星点姿态 + 陀螺帧间转动"，这条吃"日月视高度"，
 * 后者白天/有月亮就能做，且与现有 3.99° 外参同源（two-body-refit-20261121）。
 */
object TwoBodyCalib {

    /** 一条观测。 */
    data class Obs(
        /** 天体方位角（度，自北向东）。 */
        val azDeg: Double,
        /** 实测高度 − 模型高度（度）；正值 = 实测比模型高。 */
        val residualDeg: Double,
        /** 权重（1/σ²），缺省 1。 */
        val weight: Double = 1.0,
        /** 来源标签（包名/帧号），只用于展示。 */
        val tag: String = "",
    )

    data class Result(
        /** 天顶偏差在"东"方向的分量（度）。 */
        val eastDeg: Double,
        /** 天顶偏差在"北"方向的分量（度）。 */
        val northDeg: Double,
        /** 合成倾角（度）。 */
        val magnitudeDeg: Double,
        /** 拟合残差 rms（度）。 */
        val rmsDeg: Double,
        /** 参与观测数。 */
        val count: Int,
        val notes: List<String>,
    ) {
        /** 转成 ExtrinsicConfig（作用在相机系天顶上的小旋转，弧度）。 */
        fun toExtrinsic(note: String = "两体天顶拟合"): ExtrinsicConfig {
            val re = Math.toRadians(eastDeg)
            val rn = Math.toRadians(northDeg)
            // 天顶向东偏 re、向北偏 rn ≈ 绕北轴转 re、绕东轴转 rn
            return ExtrinsicConfig(
                rx = rn,
                ry = re,
                rz = 0.0,
                note = note,
                source = "two-body-fit",
            )
        }

        /**
         * 把拟合出的**残余**倾角增量和到现有外参上：`M_new = M_delta · M_old`。
         *
         * 两体拟合吃的是「套用现有外参之后」的日月高度残差（残余小 = 现有外参已接近最优），
         * 所以不能把残余当成完整外参去覆盖原文件（那是旧写盘逻辑的错误）。
         * `old == null`（此前未标定）时残余即全部修正。
         */
        fun composeOnto(old: ExtrinsicConfig?, note: String = "两体天顶拟合（增量合成）"): ExtrinsicConfig {
            val re = Math.toRadians(eastDeg)
            val rn = Math.toRadians(northDeg)
            val delta = ExtrinsicConfig(rx = rn, ry = re, rz = 0.0).matrix()
            if (old == null) {
                return ExtrinsicConfig(rx = rn, ry = re, rz = 0.0, note = note, source = "two-body-fit")
            }
            val mNew = mul(delta, old.matrix())
            val rv = HandEye.rotationVector(mNew)
            val flat = DoubleArray(9) { mNew[it / 3][it % 3] }
            val provisional = ExtrinsicConfig(rx = rv[0], ry = rv[1], rz = rv[2], note = note, source = "two-body-refit-incremental", m = flat)
            val text = "%s：旧 %.2f° ∘ 残余 %.2f°（方位 %.0f°）→ 新 %.2f°".format(
                note, old.angleDeg, magnitudeDeg, TwoBodyCalib.directionDeg(this), provisional.angleDeg,
            )
            return ExtrinsicConfig(rx = rv[0], ry = rv[1], rz = rv[2], note = text, source = "two-body-refit-incremental", m = flat)
        }
    }

    /**
     * 线性最小二乘解 (a, b)。
     *
     * 方程：a·cos(az_i) + b·sin(az_i) = δalt_i
     */
    fun fit(obs: List<Obs>): Result? {
        if (obs.size < 3) return null
        var scc = 0.0
        var scs = 0.0
        var sss = 0.0
        var scr = 0.0
        var ssr = 0.0
        var wsum = 0.0
        for (o in obs) {
            val az = Math.toRadians(o.azDeg)
            val c = cos(az)
            val s = sin(az)
            val w = o.weight
            scc += w * c * c
            scs += w * c * s
            sss += w * s * s
            scr += w * c * o.residualDeg
            ssr += w * s * o.residualDeg
            wsum += w
        }
        val det = scc * sss - scs * scs
        if (kotlin.math.abs(det) < 1e-9) return null
        val a = (scr * sss - ssr * scs) / det
        val b = (ssr * scc - scr * scs) / det
        // 残差
        var ss = 0.0
        for (o in obs) {
            val az = Math.toRadians(o.azDeg)
            val pred = a * cos(az) + b * sin(az)
            val d = o.residualDeg - pred
            ss += o.weight * d * d
        }
        val rms = if (wsum > 0) sqrt(ss / wsum) else Double.NaN
        // 方位覆盖度：太集中就分不开两分量
        val azSpan = obs.map { it.azDeg }.let { list ->
            val sorted = list.sorted()
            var maxGap = 360.0 - (sorted.last() - sorted.first())
            for (i in 1 until sorted.size) {
                maxGap = maxOf(maxGap, sorted[i] - sorted[i - 1])
            }
            maxGap
        }
        val notes = ArrayList<String>()
        notes.add("参与 %d 条观测（方位覆盖 %.0f°）".format(obs.size, 360.0 - azSpan))
        if (360.0 - azSpan < 60.0) {
            notes.add("⚠ 方位太集中：两分量分不开，结果仅供参考")
        }
        if (!rms.isNaN() && rms > 0.5) {
            notes.add("⚠ 拟合残差 %.2f° 偏大：观测本身误差大或不是同一姿态".format(rms))
        }
        return Result(
            eastDeg = a,
            northDeg = b,
            magnitudeDeg = sqrt(a * a + b * b),
            rmsDeg = rms,
            count = obs.size,
            notes = notes,
        )
    }

    /** 天顶偏差方向（度，自北向东）。 */
    fun directionDeg(r: Result): Double {
        var d = Math.toDegrees(atan2(r.eastDeg, r.northDeg))
        if (d < 0) d += 360.0
        return d
    }
}
