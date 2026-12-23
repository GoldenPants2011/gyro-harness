// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * GYRO_NORTH 会话：两次静置测量 + 一次翻转，解出真北方位。
 *
 * 流程（两个动作）：
 * ```
 * 点「开始」 → 位置1：静置 20 s（丢弃）→ 平均 30 s
 * 提示「转到垂直的另一条边」→ 用户转动 → 点「放好了」
 *          → 位置2：静置 20 s（丢弃）→ 平均 30 s → 解算
 * ```
 *
 * 静置段必须丢弃：数据实测"刚碰过手机"的头 15 s 会有 30–100 °/h 的假读数。
 */
class GyroNorthSession {

    data class Params(
        val settleMs: Long = 60_000,
        val avgMs: Long = 600_000,
        val latDeg: Double = 31.2,
        /** 判"手机被拿起/在动"的硬门限（rad/s）。桌面轻微震动不算。 */
        val movingSigma: Double = 0.01,
        /** "安静"参考线（rad/s）：超过只提示噪声偏高，不拦结果。 */
        val quietSigma: Double = 0.0006,
        /** 位置 1/2 的倾角上限（度），超过只提醒不算失败。 */
        val tiltWarnDeg: Double = 3.0,
    )

    enum class Phase { IDLE, SETTLE1, AVG1, BETWEEN, SETTLE2, AVG2, DONE, ERROR }

    data class Snapshot(
        val phase: Phase,
        val pos: Int,
        val remainingMs: Long,
        val progress: Double,
        val tiltDeg: Double,
        val gyroHz: Double,
        val moving: Boolean,
        /** 当前窗口每轴 σ 的最大值（rad/s）；判"在动"和估 σ 都用它。 */
        val maxSigma: Double,
        val samples: Int,
        val betaGyroDeg: Double,
        val result: GyroNorth.Result?,
        val error: String?,
    )

    @Volatile
    var params: Params = Params()

    private val lock = Any()

    // 累计
    private class Acc {
        var n = 0L
        var accN = 0L
        val sum = DoubleArray(3)
        val sum2 = DoubleArray(3)
        val accSum = DoubleArray(3)
        var lastNs = 0L

        fun addGyro(t: Long, v: DoubleArray) {
            if (lastNs > 0) spanNs += t - lastNs
            lastNs = t
            n++
            for (i in 0..2) {
                sum[i] += v[i]
                sum2[i] += v[i] * v[i]
            }
        }

        fun addAccel(v: DoubleArray) {
            accN++
            for (i in 0..2) accSum[i] += v[i]
        }

        var magN = 0L
        val magSum = DoubleArray(3)

        fun addMag(v: DoubleArray) {
            magN++
            for (i in 0..2) magSum[i] += v[i]
        }

        var spanNs = 0L

        fun reset() {
            n = 0; accN = 0; magN = 0; lastNs = 0; spanNs = 0
            sum.fill(0.0); sum2.fill(0.0); accSum.fill(0.0); magSum.fill(0.0)
        }

        fun window(): GyroNorth.Window {
            val cnt = n.coerceAtLeast(1)
            val mean = DoubleArray(3) { sum[it] / cnt }
            val sigma = DoubleArray(3) {
                val v = sum2[it] / cnt - mean[it] * mean[it]
                if (v > 0) sqrt(v) else 0.0
            }
            val up = if (accN > 0) {
                val a = DoubleArray(3) { accSum[it] / accN }
                val nn = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]).coerceAtLeast(1e-9)
                doubleArrayOf(a[0] / nn, a[1] / nn, a[2] / nn)
            } else {
                doubleArrayOf(0.0, 0.0, 1.0)
            }
            val mag = if (magN > 0) DoubleArray(3) { magSum[it] / magN } else null
            return GyroNorth.Window(mean, up, sigma, n.toInt(), mag)
        }

        fun tiltDeg(): Double {
            if (accN == 0L) return Double.NaN
            val a = DoubleArray(3) { accSum[it] / accN }
            val nn = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2])
            if (nn < 1e-6) return Double.NaN
            return Math.toDegrees(kotlin.math.acos((a[2] / nn).coerceIn(-1.0, 1.0)))
        }

        fun maxSigma(): Double {
            val cnt = n.coerceAtLeast(1)
            var m = 0.0
            for (i in 0..2) {
                val mean = sum[i] / cnt
                val v = sum2[i] / cnt - mean * mean
                if (v > 0) m = maxOf(m, sqrt(v))
            }
            return m
        }

        fun moving(threshold: Double): Boolean {
            val cnt = n.coerceAtLeast(1)
            for (i in 0..2) {
                val mean = sum[i] / cnt
                val v = sum2[i] / cnt - mean * mean
                if (v > threshold * threshold) return true
            }
            return false
        }
    }

    private var phase = Phase.IDLE
    private var error: String? = null
    private var phaseStartNs = 0L
    private var lastNs = 0L
    private val acc = Acc()
    private var window1: GyroNorth.Window? = null
    private var result: GyroNorth.Result? = null
    private var betaGyroDeg = Double.NaN
    private var debugInfo: Debug? = null

    /** 解算的完整输入，写盘用。 */
    data class Debug(
        val w1: GyroNorth.Window,
        val w2: GyroNorth.Window,
        val betaGyroDeg: Double,
        val latDeg: Double,
    )

    fun debug(): Debug? = synchronized(lock) { debugInfo }

    // 姿态积分（只为拿翻转的符号）
    private var delta: Array<DoubleArray> = identity()
    private var delta1: Array<DoubleArray>? = null
    private var delta2: Array<DoubleArray>? = null
    private var lastW: DoubleArray? = null
    private var anchorNs = 0L

    private val rateStamps = ArrayDeque<Long>()

    // ------------------------------------------------------------------ 输入

    fun onGyro(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            rateStamps.addLast(tNs)
            while (rateStamps.size > 64) rateStamps.removeFirst()
            if (phaseStartNs == 0L) {
                phaseStartNs = tNs
                anchorNs = tNs
            }
            lastNs = tNs
            val w = doubleArrayOf(x, y, z)
            // 全程积分（用于 β 的符号）
            integrate(tNs, w)
            when (phase) {
                // 静置段也累计：只为了在界面上提前看到噪声，静置结束时会 reset 掉
                Phase.SETTLE1, Phase.AVG1, Phase.SETTLE2, Phase.AVG2 -> acc.addGyro(tNs, w)
                else -> Unit
            }
            tick(tNs)
        }
    }

    fun onMag(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            if (phase == Phase.AVG1 || phase == Phase.AVG2) {
                acc.addMag(doubleArrayOf(x, y, z))
            }
        }
    }

    fun onAccel(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            if (phase == Phase.AVG1 || phase == Phase.AVG2) {
                acc.addAccel(doubleArrayOf(x, y, z))
            }
        }
    }

    // ------------------------------------------------------------------ 控制

    fun start(tNs: Long): Boolean {
        synchronized(lock) {
            if (phase == Phase.SETTLE1 || phase == Phase.AVG1 || phase == Phase.SETTLE2 || phase == Phase.AVG2) {
                return false
            }
            acc.reset()
            window1 = null
            result = null
            error = null
            betaGyroDeg = Double.NaN
            delta = identity()
            delta1 = null
            delta2 = null
            lastW = null
            phaseStartNs = tNs
            anchorNs = tNs
            lastNs = tNs
            phase = Phase.SETTLE1
            return true
        }
    }

    /** 用户说"已经转到第二个位置并放好"。 */
    fun confirmPosition2(tNs: Long): Boolean {
        synchronized(lock) {
            if (phase != Phase.BETWEEN) return false
            lastW = null
            anchorNs = tNs
            phaseStartNs = tNs
            acc.reset()
            phase = Phase.SETTLE2
            return true
        }
    }

    fun reset() {
        synchronized(lock) {
            phase = Phase.IDLE
            acc.reset()
            window1 = null
            result = null
            error = null
            betaGyroDeg = Double.NaN
            delta = identity()
            delta1 = null
            delta2 = null
            phaseStartNs = 0L
        }
    }

    // ------------------------------------------------------------------ 快照

    fun snapshot(): Snapshot {
        synchronized(lock) {
            val now = lastNs
            val p = params
            val (base, length) = when (phase) {
                Phase.SETTLE1, Phase.SETTLE2 -> phaseStartNs to p.settleMs * 1_000_000L
                Phase.AVG1, Phase.AVG2 -> phaseStartNs to p.avgMs * 1_000_000L
                else -> 0L to 0L
            }
            val elapsed = if (base > 0 && now > base) now - base else 0L
            val remaining = if (length > 0) ((length - elapsed) / 1_000_000L).coerceAtLeast(0) else 0L
            val progress = if (length > 0) (elapsed.toDouble() / length).coerceIn(0.0, 1.0) else 0.0
            val pos = when (phase) {
                Phase.SETTLE1, Phase.AVG1 -> 1
                Phase.SETTLE2, Phase.AVG2, Phase.DONE -> 2
                else -> 0
            }
            return Snapshot(
                phase = phase,
                pos = pos,
                remainingMs = remaining,
                progress = progress,
                tiltDeg = acc.tiltDeg(),
                gyroHz = rateHz(),
                moving = (phase == Phase.AVG1 || phase == Phase.AVG2) && acc.moving(p.movingSigma),
                maxSigma = if (phase == Phase.IDLE || phase == Phase.BETWEEN) Double.NaN else acc.maxSigma(),
                samples = acc.n.toInt(),
                betaGyroDeg = betaGyroDeg,
                result = result,
                error = error,
            )
        }
    }

    // ------------------------------------------------------------------ 内部

    private fun tick(tNs: Long) {
        if (phase == Phase.IDLE || phase == Phase.DONE || phase == Phase.ERROR) return
        val p = params
        when (phase) {
            Phase.SETTLE1 -> if (tNs - phaseStartNs >= p.settleMs * 1_000_000L) {
                acc.reset()
                phaseStartNs = tNs
                phase = Phase.AVG1
            }
            Phase.AVG1 -> if (tNs - phaseStartNs >= p.avgMs * 1_000_000L) {
                window1 = acc.window()
                delta1 = delta
                phase = Phase.BETWEEN
            }
            Phase.SETTLE2 -> if (tNs - phaseStartNs >= p.settleMs * 1_000_000L) {
                // 转角必须在**第二窗口真正开始**时取样：用户在"确认"之后还可能在转/调整
                delta2 = delta
                acc.reset()
                phaseStartNs = tNs
                phase = Phase.AVG2
            }
            Phase.AVG2 -> if (tNs - phaseStartNs >= p.avgMs * 1_000_000L) {
                finish()
            }
            else -> Unit
        }
    }

    private fun finish() {
        val w1 = window1 ?: run { fail("位置 1 没有数据"); return }
        val w2 = acc.window()
        val d1 = delta1 ?: run { fail("缺少位置 1 的姿态"); return }
        val d2 = delta2 ?: run { fail("缺少翻转过程"); return }
        // 采样窗口必须是静的：真机实测"安静"时每轴 σ≈1.1e-4 rad/s，被碰过会高一个数量级
        val noisy = listOf(w1, w2).filter { it.samples > 100 }
            .maxByOrNull { it.omegaSigma.max() }
        if (noisy != null && noisy.omegaSigma.max() > params.movingSigma) {
            fail(
                "采样窗口里手机在动（每轴 σ=%.4f rad/s，要求 <%.4f）：这次作废，请放稳后再按开始"
                    .format(noisy.omegaSigma.max(), params.movingSigma),
            )
            return
        }
        // G = Δ2ᵀ·Δ1：把位置 1 设备系的分量映射到位置 2 设备系
        val g3 = mulT(d2, d1)
        val m1 = GyroNorth.levelMatrix(w1.up)
        val yAxis = doubleArrayOf(0.0, 1.0, 0.0)
        val v = transposeTimes(m1, apply(g3, yAxis))
        betaGyroDeg = Math.toDegrees(atan2(v[1], v[0]))
        debugInfo = Debug(w1, w2, betaGyroDeg, params.latDeg)
        if (abs(betaGyroDeg) < 15.0) {
            fail("两次位置几乎没转（陀螺只看到 %.1f°），至少转 45° 再测".format(betaGyroDeg))
            return
        }
        val r = GyroNorth.solve(w1, w2, params.latDeg, betaGyroDeg)
        if (r == null) {
            fail("解算失败：两次测量差太小或几何退化（转角 %.1f°）".format(betaGyroDeg))
            return
        }
        // 磁力计交叉参考（只做提示，不参与解算；磁干扰时不可信）
        val magAz = w1.mag?.let { m ->
            HMat.attitudeFromAccelMag(w1.up, m)?.let { HMat.azimuthDeg(it) }
        } ?: Double.NaN
        val magB = w1.mag?.let { m -> sqrt(m[0] * m[0] + m[1] * m[1] + m[2] * m[2]) } ?: Double.NaN
        val withMag = r.copy(magAzDeg = magAz, magFieldUT = magB)
        // 物理反解的转角与陀螺必须自洽；对不上说明两窗口之间不只发生了"绕竖直轴转"。
        // 门限必须按噪声放大：β 的不确定度 = σg/(Ωh·cos(β/2))，桌面噪声大时能到 ±10°。
        val tol = maxOf(15.0, 3.0 * r.sigmaBetaDeg)
        if (r.betaMismatchDeg > tol) {
            fail(
                "转角不自洽：物理 %.1f° vs 陀螺 %.1f°（差 %.1f°，允许 %.1f°）。\n"
                    .format(r.betaDeg, r.betaFromGyroDeg, r.betaMismatchDeg, tol) +
                    "常见原因：两次之间手机被拿起翻动、桌面在震、或没等放稳就按了开始。",
            )
            return
        }
        result = withMag
        phase = Phase.DONE
    }

    private fun fail(msg: String) {
        error = msg
        phase = Phase.ERROR
    }

    private fun integrate(tNs: Long, w: DoubleArray) {
        if (lastNs > 0 && tNs <= anchorNs) return
        val dt = (tNs - anchorNs) / 1e9
        if (dt <= 0) return
        val wp = lastW ?: w
        val mean = doubleArrayOf(
            0.5 * (wp[0] + w[0]),
            0.5 * (wp[1] + w[1]),
            0.5 * (wp[2] + w[2]),
        )
        delta = mul(delta, expSO3(mean, dt))
        anchorNs = tNs
        lastW = w
    }

    private fun rateHz(): Double {
        if (rateStamps.size < 3) return 0.0
        val dt = (rateStamps.last() - rateStamps.first()) / 1e9
        return if (dt > 0) (rateStamps.size - 1) / dt else 0.0
    }

    // ------------------------------------------------------------------ 小线代

    private fun identity() = arrayOf(
        doubleArrayOf(1.0, 0.0, 0.0),
        doubleArrayOf(0.0, 1.0, 0.0),
        doubleArrayOf(0.0, 0.0, 1.0),
    )

    private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val out = Array(3) { DoubleArray(3) }
        for (i in 0..2) for (j in 0..2) {
            out[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j]
        }
        return out
    }

    private fun mulT(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
        val out = Array(3) { DoubleArray(3) }
        for (i in 0..2) for (j in 0..2) {
            out[i][j] = a[0][i] * b[0][j] + a[1][i] * b[1][j] + a[2][i] * b[2][j]
        }
        return out
    }

    private fun apply(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
        m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
        m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
        m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2],
    )

    private fun transposeTimes(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
        m[0][0] * v[0] + m[1][0] * v[1] + m[2][0] * v[2],
        m[0][1] * v[0] + m[1][1] * v[1] + m[2][1] * v[2],
        m[0][2] * v[0] + m[1][2] * v[1] + m[2][2] * v[2],
    )

    private fun expSO3(w: DoubleArray, dt: Double): Array<DoubleArray> {
        val wx = w[0] * dt
        val wy = w[1] * dt
        val wz = w[2] * dt
        val th = sqrt(wx * wx + wy * wy + wz * wz)
        if (th < 1e-12) {
            return arrayOf(
                doubleArrayOf(1.0, -wz, wy),
                doubleArrayOf(wz, 1.0, -wx),
                doubleArrayOf(-wy, wx, 1.0),
            )
        }
        val kx = wx / th
        val ky = wy / th
        val kz = wz / th
        val c = kotlin.math.cos(th)
        val s = kotlin.math.sin(th)
        val v = 1.0 - c
        return arrayOf(
            doubleArrayOf(c + kx * kx * v, kx * ky * v - kz * s, kx * kz * v + ky * s),
            doubleArrayOf(ky * kx * v + kz * s, c + ky * ky * v, ky * kz * v - kx * s),
            doubleArrayOf(kz * kx * v - ky * s, kz * ky * v + kx * s, c + kz * kz * v),
        )
    }
}







