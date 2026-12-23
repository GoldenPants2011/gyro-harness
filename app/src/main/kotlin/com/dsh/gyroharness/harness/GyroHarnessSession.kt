// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/** 台架参数（可在界面上改）。 */
data class HarnessParams(
    /** 判"放平"的倾角门限（度），来自加速度计。 */
    val levelTolDeg: Double = 0.5,
    /** 倾角达标需要保持多久（ms）。 */
    val holdMs: Long = 800,
    /** 最短积分时间（ms）：只按快门不转手机时用它做"纯偏置"测量。 */
    val minIntegrateMs: Long = 3_000,
    /** 自动结算开关；关掉后只能手动结算。 */
    val autoSettle: Boolean = true,
    /** 是否扣除"按下前 1 s"的陀螺均值（ZUPT 式偏置标定）。 */
    val subtractPreBias: Boolean = false,
    /** 注入的"模拟磁偏角"（度）：0 表示把磁北当真北（与实体罗盘对比时应为 0）。 */
    val injectedOffsetDeg: Double = 0.0,
    /** 偏置估计用的回看窗口（ms）。 */
    val preBiasWindowMs: Long = 1_000,
    /**
     * 陀螺尺度修正：积分时角速率除以它。
     * 这台机器实测 1.023（2.3%）；由搬运时"纯陀螺倾角 / 重力倾角"自标定后回填。
     */
    val scale: Double = 1.0,
    /**
     * 无磁参考（闭环/几何法）：基准姿态只用重力构造，方位零点任意。
     * 结算时 `azGyro − 基准` 就是**纯陀螺的闭环误差**，全程不依赖磁力计。
     * 适用于"把手机放回原位"或"沿地砖缝转 90°/180°"这类纯几何真值。
     */
    val compassFree: Boolean = true,
)

enum class HarnessPhase { IDLE, TRANSIT, SETTLED, ERROR }

/** 一次结算的结果（也就是本次"测量"的输出）。 */
data class SettleResult(
    val runId: String,
    val elapsedMs: Long,
    /** 机头(+Y)方位：陀螺搬运得到的值。 */
    val azGyroDeg: Double,
    /** 机头方位：现场由磁场+重力独立算出的值（NaN = 无磁力计）。 */
    val azMagDeg: Double,
    /** azGyro − azMag（折到 ±180）；这是"陀螺搬运偏差"的主指标。 */
    val deltaDeg: Double,
    val tiltAccelDeg: Double,
    val tiltGyroDeg: Double,
    val sigmaDeg: Double,
    val gyroHz: Double,
    val accelHz: Double,
    val magHz: Double,
    val biasDegS: Double,
    val biasApplied: Boolean,
    val offsetDeg: Double,
    val samples: Int,
    val gaps: Int,
    /** 手动结算时为 true（未满足"放平保持"条件）。 */
    val interrupted: Boolean,
    /** 按下与结算时的重力方向夹角（度）：衡量这次测量里姿态变了多少。 */
    val postureChangeDeg: Double,
    /** 按下/结算时的磁场总强度（µT）：同一地点应恒定；变化即磁环境可疑。 */
    val magBAtPress: Double,
    val magBAtSettle: Double,
    /** OK / POSTURE_CHANGED / MAG_SUSPECT —— 决定 ΔA 能不能当陀螺指标。 */
    val quality: String,
    /** 本次搬运自标定出的陀螺尺度因子（NaN = 姿态没变够、标不了）。 */
    val scaleEst: Double = Double.NaN,
    /** 是否为无磁闭环模式（ΔA = 纯陀螺闭环误差）。 */
    val compassFree: Boolean = true,
) {
    fun verdict(): String = when {
        compassFree -> "无磁闭环误差 %+.2f°（前提：手机确实放回原位，或转到了几何 90°/180°）".format(deltaDeg)
        quality == "MAG_SUSPECT" ->
            "磁力计可疑：|B| 变了 %+.1f µT（应恒定）。ΔA 里混了罗盘误差，不能当陀螺指标".format(magBAtSettle - magBAtPress)
        quality == "POSTURE_CHANGED" ->
            "姿态变了 %.0f°：ΔA 含罗盘的姿态相关误差，不是纯陀螺偏差（同一姿态下复测才算）".format(postureChangeDeg)
        else -> when {
            interrupted -> "手动结算：未满足放平保持，结果仅供参考"
            abs(deltaDeg) <= 0.3 -> "好：姿态未变，搬运偏差 ≤0.3°"
            abs(deltaDeg) <= 1.0 -> "可用：偏差 ≤1°，只适合粗略指北"
            else -> "偏差 >1°：这段时长的搬运不可信"
        }
    }
}

/** 供 UI 每帧读取的一致快照。 */
data class HarnessSnapshot(
    val phase: HarnessPhase,
    val elapsedMs: Long,
    val tiltAccelDeg: Double,
    val tiltGyroDeg: Double,
    val azGyroDeg: Double,
    val azMagDeg: Double,
    val refAzDeg: Double,
    val northScreenDeg: Double,
    val magNorthScreenDeg: Double,
    val levelOk: Boolean,
    val holdProgress: Double,
    /** 加速度计给出的"上"在设备系中的 x/y 分量（画水准泡用）。 */
    val upAccelX: Double,
    val upAccelY: Double,
    val gyroHz: Double,
    val accelHz: Double,
    val magHz: Double,
    val biasDegS: Double,
    val biasApplied: Boolean,
    val offsetDeg: Double,
    val samples: Int,
    val magAgeMs: Long,
    /** 最新磁场总强度（µT）；同一地点应恒定，用来判断磁环境是否可疑。 */
    val magB: Double,
    val result: SettleResult?,
    val error: String?,
)

/** 一条原始传感器样本（kind: 'g' 陀螺 / 'a' 加速度 / 'm' 磁场）。 */
data class RawRow(val tNs: Long, val kind: Char, val x: Double, val y: Double, val z: Double)

/** 20 Hz 派生状态，便于直接画曲线。 */
data class StateRow(
    val tNs: Long,
    val azGyro: Double,
    val azMag: Double,
    val tiltGyro: Double,
    val tiltAccel: Double,
)

/** 一次运行的完整数据（写盘用）。 */
data class HarnessRunData(
    val runId: String,
    val pressNs: Long,
    val params: HarnessParams,
    val refAzDeg: Double,
    val refMagDeg: Double,
    val refAccel: DoubleArray,
    val refMagVec: DoubleArray,
    val refAccelNs: Long,
    val refMagNs: Long,
    val biasRadS: DoubleArray,
    val raw: List<RawRow>,
    val states: List<StateRow>,
    val result: SettleResult,
)

/**
 * 陀螺台架会话：**纯 Kotlin、无 Android 依赖**，可直接单测。
 *
 * 数据流：
 * 1. 传感器线程把三个传感器的样本喂进来（时间戳用 `SensorEvent.timestamp`，纳秒、BOOTTIME）；
 * 2. 按下按钮时，用当时的**加速度计 + 磁力计**求一次绝对姿态 `R0`（等于"由我指定的真北基准"），
 *    并在 `R0` 上施加"模拟磁偏角"注入；
 * 3. 之后只用陀螺积分：`R(t) = R0 · Δ(t)`，`Δ ← Δ · exp([ω−bias]×·dt)`；
 * 4. 放平（加速度计倾角 ≤ 门限）并保持 `holdMs` 且积分 ≥ `minIntegrateMs` → 自动结算；
 * 5. 结算时把"陀螺搬运出来的机头方位"与"现场磁+重力独立算出的机头方位"相减，
 *    得到**搬运偏差 ΔA**，这就是本次测量的核心指标。
 */
class GyroHarnessSession {

    @Volatile
    var params: HarnessParams = HarnessParams()

    private val lock = Any()

    // ---- 传感器最新值 ----
    private class VecSample(val tNs: Long, val v: DoubleArray)
    private class GyroSample(val tNs: Long, val x: Double, val y: Double, val z: Double)

    private var lastAccel: VecSample? = null
    private var lastMag: VecSample? = null
    private var lastMagAtt: Array<DoubleArray>? = null

    // ---- 预按下的环形缓存（给偏置估计与日志预填） ----
    private val gyroRing = ArrayDeque<GyroSample>()
    private val accelRing = ArrayDeque<VecSample>()
    private val magRing = ArrayDeque<VecSample>()

    // ---- 运行态 ----
    private var phase = HarnessPhase.IDLE
    private var error: String? = null
    private var pressNs = 0L
    private var anchorNs = 0L
    private var refR: Array<DoubleArray>? = null
    private var refAz = Double.NaN
    private var refMagDeg = Double.NaN
    private var refAccel: DoubleArray = DoubleArray(3)
    private var refMagVec: DoubleArray = DoubleArray(3)
    private var refAccelNs = 0L
    private var refMagNs = 0L
    private var acc: Array<DoubleArray> = HMat.identity()
    /** 不做重力修正的"纯陀螺上向量"，用来自标定尺度因子。 */
    private var upPure: DoubleArray? = null
    private var upRef0: DoubleArray? = null
    private var lastW: DoubleArray? = null
    private var bias = DoubleArray(3)
    private var biasApplied = false
    private var levelSinceNs = 0L
    private var lastStateNs = 0L
    private var runId: String = ""
    private var gaps = 0
    private var result: SettleResult? = null
    /** 结算瞬间就冻结一份完整数据，避免"用户太快再按一次"把待写盘的数据冲掉。 */
    private var pendingRun: HarnessRunData? = null

    private val runRaw = ArrayList<RawRow>(40_000)
    private val stateRows = ArrayList<StateRow>(2_000)
    private val deltaHist = ArrayDeque<Double>()

    private val rateG = RateMeter()
    private val rateA = RateMeter()
    private val rateM = RateMeter()

    // ------------------------------------------------------------------ 输入

    fun onGyro(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            push(gyroRing, GyroSample(tNs, x, y, z), CAP_GYRO)
            rateG.record(tNs)
            if (phase == HarnessPhase.TRANSIT) {
                if (runRaw.size < MAX_RAW) runRaw.add(RawRow(tNs, 'g', x, y, z))
                integrateLocked(tNs, x, y, z)
                sampleStateLocked(tNs)
                checkGatesLocked(tNs)
            }
        }
    }

    fun onAccel(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            val s = VecSample(tNs, doubleArrayOf(x, y, z))
            push(accelRing, s, CAP_ACC)
            lastAccel = s
            rateA.record(tNs)
            if (phase == HarnessPhase.TRANSIT) {
                if (runRaw.size < MAX_RAW) runRaw.add(RawRow(tNs, 'a', x, y, z))
                checkGatesLocked(tNs)
            }
        }
    }

    fun onMag(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            val s = VecSample(tNs, doubleArrayOf(x, y, z))
            push(magRing, s, CAP_MAG)
            lastMag = s
            rateM.record(tNs)
            val a = lastAccel
            if (a != null) {
                HMat.attitudeFromAccelMag(a.v, s.v)?.let { lastMagAtt = it }
            }
            if (phase == HarnessPhase.TRANSIT) {
                if (runRaw.size < MAX_RAW) runRaw.add(RawRow(tNs, 'm', x, y, z))
            }
        }
    }

    // ------------------------------------------------------------------ 控制

    /**
     * 按下快门：冻结基准并开始积分。
     * 返回 false 表示条件不足（缺传感器 / 磁场退化 / 已经在积分中）。
     */
    fun press(tNs: Long): Boolean {
        var ok = false
        synchronized(lock) {
            if (phase == HarnessPhase.TRANSIT) return@synchronized
            val a = lastAccel
            val m = lastMag
            if (a == null) {
                error = "缺少加速度计，无法建立基准"
                phase = HarnessPhase.ERROR
                return@synchronized
            }
            if (m == null && !params.compassFree) {
                error = "缺少磁力计，无法建立基准（可改用无磁闭环模式）"
                phase = HarnessPhase.ERROR
                return@synchronized
            }
            val base = if (params.compassFree) {
                HMat.attitudeFromUp(a.v)
            } else {
                HMat.attitudeFromAccelMag(a.v, m!!.v)
            }
            if (base == null) {
                error = "重力方向退化，换一个位置再试"
                phase = HarnessPhase.ERROR
                return@synchronized
            }
            val ref = HMat.yawWorld(base, Math.toRadians(params.injectedOffsetDeg))
            refR = ref
            refAz = HMat.azimuthDeg(ref)
            refMagDeg = if (params.compassFree) Double.NaN else HMat.azimuthDeg(base)
            refAccel = a.v.copyOf()
            refMagVec = if (m != null) m.v.copyOf() else DoubleArray(3)
            refAccelNs = a.tNs
            refMagNs = m?.tNs ?: 0L
            acc = HMat.identity()
            run {
                val n = sqrt(a.v[0] * a.v[0] + a.v[1] * a.v[1] + a.v[2] * a.v[2])
                if (n > 0.1) {
                    upRef0 = doubleArrayOf(a.v[0] / n, a.v[1] / n, a.v[2] / n)
                    upPure = upRef0!!.copyOf()
                }
            }
            pressNs = tNs
            anchorNs = tNs
            lastW = gyroRing.lastOrNull()?.let { doubleArrayOf(it.x, it.y, it.z) }
            bias = meanBiasLocked(tNs, params.preBiasWindowMs)
            biasApplied = params.subtractPreBias
            levelSinceNs = 0L
            lastStateNs = 0L
            gaps = 0
            result = null
            error = null
            runRaw.clear()
            stateRows.clear()
            deltaHist.clear()
            // 预填历史（让日志能覆盖按下之前 3 s）
            gyroRing.forEach { runRaw.add(RawRow(it.tNs, 'g', it.x, it.y, it.z)) }
            accelRing.forEach { runRaw.add(RawRow(it.tNs, 'a', it.v[0], it.v[1], it.v[2])) }
            magRing.forEach { runRaw.add(RawRow(it.tNs, 'm', it.v[0], it.v[1], it.v[2])) }
            runId = "run-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            phase = HarnessPhase.TRANSIT
            ok = true
        }
        return ok
    }

    /** 手动结算（不满足放平条件也结算，结果标记 interrupted）。 */
    fun settleNow(tNs: Long) {
        synchronized(lock) {
            if (phase != HarnessPhase.TRANSIT) return
            settleLocked(if (tNs > pressNs) tNs else pressNs + 1, interrupted = true)
        }
    }

    fun reset() {
        synchronized(lock) {
            phase = HarnessPhase.IDLE
            result = null
            error = null
            refR = null
            pressNs = 0L
            runRaw.clear()
            stateRows.clear()
            deltaHist.clear()
        }
    }

    /** 取走本次运行数据（写盘用）；取走后清空，避免重复写。 */
    fun takeRun(): HarnessRunData? {
        synchronized(lock) {
            val d = pendingRun ?: return null
            pendingRun = null
            return d
        }
    }

    private fun buildRunDataLocked(r: SettleResult): HarnessRunData = HarnessRunData(
        runId = runId,
        pressNs = pressNs,
        params = params,
        refAzDeg = refAz,
        refMagDeg = refMagDeg,
        refAccel = refAccel,
        refMagVec = refMagVec,
        refAccelNs = refAccelNs,
        refMagNs = refMagNs,
        biasRadS = bias.copyOf(),
        raw = ArrayList(runRaw),
        states = ArrayList(stateRows),
        result = r,
    )

    // ------------------------------------------------------------------ 快照

    fun snapshot(): HarnessSnapshot {
        synchronized(lock) {
            val r = displayRLocked()
            val azG = if (r != null) HMat.azimuthDeg(r) else Double.NaN
            val magAtt = lastMagAtt
            val azM = if (magAtt != null) HMat.azimuthDeg(HMat.yawWorld(magAtt, Math.toRadians(params.injectedOffsetDeg))) else Double.NaN
            val tiltA = lastAccel?.let { HMat.tiltFromAccelDeg(it.v) } ?: Double.NaN
            val tiltG = if (r != null) HMat.tiltDeg(r) else Double.NaN
            val now = maxOf(lastAccel?.tNs ?: 0L, 0L)
            val current = when (phase) {
                HarnessPhase.TRANSIT -> lastGyroNsLocked()
                HarnessPhase.SETTLED -> result?.let { pressNs + it.elapsedMs * 1_000_000 } ?: 0L
                else -> 0L
            }
            val elapsed = if (phase == HarnessPhase.TRANSIT || phase == HarnessPhase.SETTLED) {
                ((if (current > 0) current else pressNs) - pressNs).coerceAtLeast(0) / 1_000_000
            } else 0L
            val accelVec = lastAccel?.v
            val accelNorm = if (accelVec != null) {
                sqrt(accelVec[0] * accelVec[0] + accelVec[1] * accelVec[1] + accelVec[2] * accelVec[2])
            } else 0.0
            val levelOk = !tiltA.isNaN() && tiltA <= params.levelTolDeg &&
                (lastAccel?.v?.get(2) ?: 0.0) > 0.0
            val holdMs = if (levelSinceNs > 0 && current > 0) {
                ((current - levelSinceNs) / 1_000_000).coerceAtLeast(0)
            } else 0L
            val holdProgress = if (params.holdMs <= 0) 1.0 else (holdMs.toDouble() / params.holdMs).coerceIn(0.0, 1.0)
            return HarnessSnapshot(
                phase = phase,
                elapsedMs = elapsed,
                tiltAccelDeg = tiltA,
                tiltGyroDeg = tiltG,
                azGyroDeg = azG,
                azMagDeg = azM,
                refAzDeg = refAz,
                northScreenDeg = if (r != null) HMat.northScreenDeg(r) else Double.NaN,
                magNorthScreenDeg = if (magAtt != null) {
                    HMat.northScreenDeg(HMat.yawWorld(magAtt, Math.toRadians(params.injectedOffsetDeg)))
                } else Double.NaN,
                levelOk = levelOk,
                holdProgress = holdProgress,
                upAccelX = if (accelNorm > 0.1) accelVec!![0] / accelNorm else 0.0,
                upAccelY = if (accelNorm > 0.1) accelVec!![1] / accelNorm else 0.0,
                gyroHz = rateG.hz(),
                accelHz = rateA.hz(),
                magHz = rateM.hz(),
                biasDegS = Math.toDegrees(bias[2]),
                biasApplied = biasApplied,
                offsetDeg = params.injectedOffsetDeg,
                samples = runRaw.size,
                magAgeMs = if (lastMag != null && now > 0) (now - lastMag!!.tNs) / 1_000_000 else -1,
                magB = lastMag?.let { norm(it.v) } ?: Double.NaN,
                result = result,
                error = error,
            )
        }
    }

    // ------------------------------------------------------------------ 内部

    private fun lastGyroNsLocked(): Long = gyroRing.lastOrNull()?.tNs ?: 0L

    private fun displayRLocked(): Array<DoubleArray>? {
        val r0 = refR
        return when (phase) {
            HarnessPhase.TRANSIT, HarnessPhase.SETTLED -> if (r0 != null) HMat.mul(r0, acc) else lastMagAtt
            else -> lastMagAtt
        }
    }

    private fun integrateLocked(tNs: Long, wx: Double, wy: Double, wz: Double) {
        val dt = (tNs - anchorNs) / 1e9
        if (dt <= 0.0) return
        if (dt > 0.5) gaps++
        val wp = lastW ?: doubleArrayOf(wx, wy, wz)
        val w = doubleArrayOf(wx, wy, wz)
        val mean = DoubleArray(3) {
            var m = 0.5 * (wp[it] + w[it])
            if (biasApplied) m -= bias[it]
            m / (if (params.scale > 0.5) params.scale else 1.0)
        }
        val e = HMat.expSO3(mean, dt)
        acc = HMat.mul(acc, e)
        // 纯陀螺（不做重力修正）的上向量，供尺度自标定
        upPure?.let { u ->
            upPure = doubleArrayOf(
                e[0][0] * u[0] + e[1][0] * u[1] + e[2][0] * u[2],
                e[0][1] * u[0] + e[1][1] * u[1] + e[2][1] * u[2],
                e[0][2] * u[0] + e[1][2] * u[1] + e[2][2] * u[2],
            )
        }
        // 重力修正倾角：只在"准静止"（|a|≈g）时做，且只修倾角不动方位。
        // 陀螺尺度误差会让大角度搬运的倾角漂 4–11°；用重力钉住后只剩方位通道的误差。
        tiltCorrectLocked()
        anchorNs = tNs
        lastW = w
    }

    /** 用加速度计把姿态的"上"拉回来（互补滤波，一阶小量）。 */
    private fun tiltCorrectLocked() {
        val a = lastAccel ?: return
        val n = sqrt(a.v[0] * a.v[0] + a.v[1] * a.v[1] + a.v[2] * a.v[2])
        if (n < 0.1) return
        if (abs(n - 9.80665) > 0.30) return // 有明显线加速度，不信任
        val um = doubleArrayOf(a.v[0] / n, a.v[1] / n, a.v[2] / n) // 设备系的"上"
        val r = HMat.mul(refR ?: return, acc)
        val up = doubleArrayOf(r[2][0], r[2][1], r[2][2]) // 当前姿态给出的"上"
        // 误差轴 = up × um；右乘小旋转把 up 朝 um 拉
        val e = doubleArrayOf(
            up[1] * um[2] - up[2] * um[1],
            up[2] * um[0] - up[0] * um[2],
            up[0] * um[1] - up[1] * um[0],
        )
        val ang = sqrt(e[0] * e[0] + e[1] * e[1] + e[2] * e[2])
        if (ang < 1e-9) return
        val step = minOf(ang * 0.05, 0.002) // 增益 5%，单步上限 ~0.11°
        val k = -step / ang
        acc = HMat.mul(acc, HMat.expSO3(doubleArrayOf(e[0] * k, e[1] * k, e[2] * k), 1.0))
    }

    private fun sampleStateLocked(tNs: Long) {
        if (tNs - lastStateNs < STATE_PERIOD_NS) return
        lastStateNs = tNs
        val r = displayRLocked() ?: return
        val azG = HMat.azimuthDeg(r)
        val azM = lastMagAtt?.let {
            HMat.azimuthDeg(HMat.yawWorld(it, Math.toRadians(params.injectedOffsetDeg)))
        } ?: Double.NaN
        if (!azM.isNaN()) {
            deltaHist.addLast(HMat.wrap180(azG - azM))
            while (deltaHist.size > 40) deltaHist.removeFirst()
        }
        if (stateRows.size < MAX_STATE) {
            stateRows.add(
                StateRow(
                    tNs = tNs,
                    azGyro = azG,
                    azMag = azM,
                    tiltGyro = HMat.tiltDeg(r),
                    tiltAccel = lastAccel?.let { HMat.tiltFromAccelDeg(it.v) } ?: Double.NaN,
                ),
            )
        }
    }

    private fun checkGatesLocked(tNs: Long) {
        if (phase != HarnessPhase.TRANSIT) return
        val a = lastAccel ?: return
        val tilt = HMat.tiltFromAccelDeg(a.v)
        val screenUp = a.v[2] > 0.0
        if (tilt <= params.levelTolDeg && screenUp) {
            if (levelSinceNs == 0L) levelSinceNs = tNs
            if (params.autoSettle &&
                tNs - levelSinceNs >= params.holdMs * 1_000_000L &&
                tNs - pressNs >= params.minIntegrateMs * 1_000_000L
            ) {
                settleLocked(tNs, interrupted = false)
            }
        } else {
            levelSinceNs = 0L
        }
    }

    private fun settleLocked(tNs: Long, interrupted: Boolean) {
        val r = displayRLocked() ?: return
        val azG = HMat.azimuthDeg(r)
        // 无磁闭环模式：把"基准"当成参照，azG − 基准 就是纯陀螺闭环误差
        val azM = if (params.compassFree) {
            refAz
        } else {
            lastMagAtt?.let {
                HMat.azimuthDeg(HMat.yawWorld(it, Math.toRadians(params.injectedOffsetDeg)))
            } ?: Double.NaN
        }
        val delta = if (azM.isNaN()) Double.NaN else HMat.wrap180(azG - azM)
        val tiltA = lastAccel?.let { HMat.tiltFromAccelDeg(it.v) } ?: Double.NaN
        val tiltG = HMat.tiltDeg(r)
        val sd = sdOf(deltaHist)
        val sigma = sqrt(sd * sd + 0.1 * 0.1)
        // 姿态跨越角（纯重力，与磁力计无关）
        val upPress = normalizeOrZero(refAccel)
        val upSettle = lastAccel?.let { normalizeOrZero(it.v) } ?: DoubleArray(3)
        val posture = if (norm(upPress) > 0.5 && norm(upSettle) > 0.5) {
            val dot = (upPress[0] * upSettle[0] + upPress[1] * upSettle[1] + upPress[2] * upSettle[2])
            Math.toDegrees(kotlin.math.acos(dot.coerceIn(-1.0, 1.0)))
        } else Double.NaN
        val bP = norm(refMagVec)
        val bE = lastMag?.let { norm(it.v) } ?: Double.NaN
        val bBad = !params.compassFree && (
            (!bP.isNaN() && (bP < 20.0 || bP > 70.0)) ||
                (!bE.isNaN() && (bE < 20.0 || bE > 70.0)) ||
                (!bP.isNaN() && !bE.isNaN() && abs(bP - bE) > 3.0)
            )
        val quality = when {
            bBad -> "MAG_SUSPECT"
            !posture.isNaN() && posture > 10.0 -> "POSTURE_CHANGED"
            else -> "OK"
        }
        // 尺度自标定：纯陀螺积出的倾角变化 / 重力给出的倾角变化。
        // 姿态变化不够大时不可用（分母小，误差被放大）。
        val scaleEst = run {
            val u0 = upRef0
            val up = upPure
            if (u0 == null || up == null || posture.isNaN() || posture < 30.0) return@run Double.NaN
            val dot = (u0[0] * up[0] + u0[1] * up[1] + u0[2] * up[2]).coerceIn(-1.0, 1.0)
            val tiltPure = Math.toDegrees(kotlin.math.acos(dot))
            tiltPure / posture
        }
        val settled = SettleResult(
            runId = runId,
            elapsedMs = ((tNs - pressNs) / 1_000_000).coerceAtLeast(0),
            azGyroDeg = azG,
            azMagDeg = azM,
            deltaDeg = delta,
            tiltAccelDeg = tiltA,
            tiltGyroDeg = tiltG,
            sigmaDeg = sigma,
            gyroHz = rateG.hz(),
            accelHz = rateA.hz(),
            magHz = rateM.hz(),
            biasDegS = Math.toDegrees(bias[2]),
            biasApplied = biasApplied,
            offsetDeg = params.injectedOffsetDeg,
            samples = runRaw.size,
            gaps = gaps,
            interrupted = interrupted,
            postureChangeDeg = posture,
            magBAtPress = bP,
            magBAtSettle = bE,
            quality = quality,
            scaleEst = scaleEst,
            compassFree = params.compassFree,
        )
        result = settled
        pendingRun = buildRunDataLocked(settled)
        phase = HarnessPhase.SETTLED
        anchorNs = tNs
        lastW = null
    }

    private fun meanBiasLocked(tNs: Long, windowMs: Long): DoubleArray {
        val from = tNs - windowMs * 1_000_000
        var n = 0
        val sum = DoubleArray(3)
        for (s in gyroRing) {
            if (s.tNs < from) continue
            sum[0] += s.x; sum[1] += s.y; sum[2] += s.z; n++
        }
        if (n == 0) return DoubleArray(3)
        return doubleArrayOf(sum[0] / n, sum[1] / n, sum[2] / n)
    }

    private fun sdOf(hist: ArrayDeque<Double>): Double {
        if (hist.size < 5) return 0.3
        val mean = hist.average()
        var s = 0.0
        for (v in hist) s += (v - mean) * (v - mean)
        return sqrt(s / (hist.size - 1))
    }

    private fun <T> push(q: ArrayDeque<T>, v: T, cap: Int) {
        q.addLast(v)
        while (q.size > cap) q.removeFirst()
    }

    private fun norm(v: DoubleArray): Double = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])

    private fun normalizeOrZero(v: DoubleArray): DoubleArray {
        val n = norm(v)
        return if (n < 1e-6) DoubleArray(3) else doubleArrayOf(v[0] / n, v[1] / n, v[2] / n)
    }

    private class RateMeter(private val cap: Int = 64) {
        private val stamps = ArrayDeque<Long>()
        fun record(t: Long) {
            stamps.addLast(t)
            while (stamps.size > cap) stamps.removeFirst()
        }
        fun hz(): Double {
            if (stamps.size < 3) return 0.0
            val dt = (stamps.last() - stamps.first()) / 1e9
            return if (dt > 0) (stamps.size - 1) / dt else 0.0
        }
    }

    companion object {
        private const val CAP_GYRO = 2_000
        private const val CAP_ACC = 2_000
        private const val CAP_MAG = 400
        private const val MAX_RAW = 1_200_000
        private const val MAX_STATE = 20_000
        private const val STATE_PERIOD_NS = 50_000_000L // 20 Hz
    }
}









