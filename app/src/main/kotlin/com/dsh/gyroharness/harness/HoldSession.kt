// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.harness

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * 守北（HOLD）会话：锁定一个方位，之后**连续**保持它。
 *
 * 用途：星图解算给出真北后，用户从三脚架上取下手机、手持走动，
 * 屏幕上要一直有一个指向锁定方位的指针。这里不碰磁力计——
 * 姿态只用「重力钉住倾角 + 陀螺积分方位」，与 §166/§167 的实测一致。
 *
 * 误差预算（本机实测）：每圈 0.4–0.5°，静置 70 s 约 0.07°（偏置 ~3.6 °/h）。
 *
 * 纯 Kotlin，无 Android 依赖，可直接单测。
 */
class HoldSession(p: Params = Params()) {
    enum class Phase { IDLE, HOLDING, DONE, ERROR }

    data class Params(
        /** 锁定前要求静止的时长（ms）：避免"手还在动就锁定"污染基准。 */
        val stillGateMs: Long = 400,
        /** 静止判定：|a| 与 g 的偏差上限（m/s²）。 */
        val stillAccelTol: Double = 0.25,
        /** 倾角重力修正增益（每样本）。 */
        val tiltGain: Double = 0.05,
        /** 陀螺尺度修正：积分时角速率除以它。 */
        val scale: Double = 1.0,
        /** 偏置（°/h），只用于在界面上给"估计漂移"。 */
        val biasDegH: Double = 3.6,
    )

    var params: Params = Params()

    init { params = p }
    data class Snapshot(
        val phase: Phase,
        /** 锁定后经过的时间（ms）。 */
        val elapsedMs: Long,
        /** 锁定方位在屏幕上的角度：0 = 屏幕正上方，顺时针为正。 */
        val bearingScreenDeg: Double,
        /** 当前机头相对锁定方位的偏差（度，右正左负）。 */
        val deviationDeg: Double,
        /** 当前倾角（度，来自重力）。 */
        val tiltDeg: Double,
    /** 由加速度计直接算的倾角（不依赖锁定，未锁定时也有值）。 */
    val tiltAccelDeg: Double = Double.NaN,
        /** 按偏置估的漂移（度）。 */
        val driftEstDeg: Double,
        /** 磁北在屏幕上的方向（顺时针为正；NaN=磁力计不可用）。仅作磁场环境指示。 */
        val magNorthScreenDeg: Double = Double.NaN,
        /** 当前磁场总强度（µT）；同一地点应恒定，突变=磁干扰。 */
        val magB: Double = Double.NaN,
        /** 磁北 − 真北（度）＝磁偏角 + 当前磁干扰；未声明真北时为 NaN。 */
        val magVsTrueDeg: Double = Double.NaN,
        /** **真北在屏幕上的方向**（顺时针为正）；未声明真北时退回 bearingScreenDeg。 */
        val northNeedleDeg: Double = Double.NaN,
        /** 锁定后累计转过的角度（度）。 */
        val turnedDeg: Double,
        val gyroHz: Double,
        val accelHz: Double,
        /** 已连续静止的时长（ms），锁定按钮据此变为可用。 */
        val stableMs: Long,
        /** 当前是否可以锁定（静止住且姿态有效）。 */
        val canLock: Boolean,
        val anchors: Int,
        val result: Result?,
        val error: String?,
    )

    data class Result(
        val elapsedMs: Long,
        val turnedDeg: Double,
        val deviationDeg: Double,
        val tiltAccelDeg: Double,
        val tiltGyroDeg: Double,
        val driftEstDeg: Double,
        val anchors: Int,
        val samples: Int,
        val gaps: Int,
    )

    private val lock = Any()

    private class VecSample(val tNs: Long, val v: DoubleArray)

    private var phase = Phase.IDLE
    private var error: String? = null
    private var result: Result? = null

    private var lastAccel: VecSample? = null
    private var lastMag: VecSample? = null

    // 静止门
    private var stableSinceNs = 0L

    // 积分状态
    private var refR: Array<DoubleArray>? = null
    private var refAz: Double = Double.NaN
    private var acc: Array<DoubleArray> = HMat.identity()
    private var anchorNs = 0L
    private var startNs = 0L
    private var lastGyroNs = 0L
    private var lastW: DoubleArray? = null
    private var turnedRad = 0.0
    private var samples = 0
    private var gaps = 0
    private var anchors = 0

    /** 原始数据（落盘用），上限防止长时占内存。 */
    private val raw = ArrayList<RawRow>(8192)
    private val maxRaw = 900_000

    private var rateG = Rate()
    private var rateA = Rate()

    private class Rate {
        private var n = 0
        private var t0 = 0L
        private var t1 = 0L
        private var hzValue = Double.NaN

        fun add(tNs: Long) {
            if (n == 0) t0 = tNs
            t1 = tNs
            n++
            if (n % 64 == 0 && t1 > t0) {
                hzValue = (n - 1) * 1e9 / (t1 - t0)
            }
        }

        fun hz(): Double = hzValue

        fun reset() {
            n = 0
            t0 = 0L
            t1 = 0L
            hzValue = Double.NaN
        }
    }

    // ------------------------------------------------------------------ 输入

    fun onGyro(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            rateG.add(tNs)
            if (phase == Phase.HOLDING) {
                integrateLocked(tNs, x, y, z)
            }
            if (raw.size < maxRaw) raw.add(RawRow(tNs, 'g', x, y, z))
        }
    }

    fun onAccel(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            rateA.add(tNs)
            lastAccel = VecSample(tNs, doubleArrayOf(x, y, z))
            val n = sqrt(x * x + y * y + z * z)
            if (abs(n - 9.80665) <= params.stillAccelTol) {
                if (stableSinceNs == 0L) stableSinceNs = tNs
            } else {
                stableSinceNs = 0L
            }
            if (raw.size < maxRaw) raw.add(RawRow(tNs, 'a', x, y, z))
        }
    }

    fun onMag(tNs: Long, x: Double, y: Double, z: Double) {
        synchronized(lock) {
            // 只记录，不参与解算：QMC630x 在本环境不可用（§167）
            lastMag = VecSample(tNs, doubleArrayOf(x, y, z))
            if (raw.size < maxRaw) raw.add(RawRow(tNs, 'm', x, y, z))
        }

    }
    /**
     * 系统融合后的机头方位（TYPE_ROTATION_VECTOR，已校准）。
     *
     * 原始磁力计未做硬/软磁校准，航向可能偏几十甚至上百十度（实测与系统罗盘差 178°）；
     * 红针"磁北"用系统融合值才和手机自带罗盘一致。
     */
    fun onSystemAzimuth(tNs: Long, azDeg: Double) {
        synchronized(lock) {
            sysAzDeg = azDeg
        }
    }

    private var sysAzDeg: Double = Double.NaN

    // ------------------------------------------------------------------ 动作

    /** 锁定当前方位。要求：已静止 [Params.stillGateMs]，且有重力数据。 */
    fun lock(tNs: Long): Boolean {
        synchronized(lock) {
            if (phase == Phase.HOLDING) return false
            val a = lastAccel
            if (a == null) {
                error = "还没有加速度计数据"
                phase = Phase.ERROR
                return false
            }
            // 注意：stableSinceNs 是纳秒，stillGateMs 是毫秒
            val stillMs = if (stableSinceNs == 0L) 0L else (tNs - stableSinceNs) / 1_000_000L
            if (stillMs < params.stillGateMs) {
                error = "先让手机静止 %.1f 秒再锁定（现在只稳了 %.1f 秒）"
                    .format(params.stillGateMs / 1000.0, stillMs / 1000.0)
                return false
            }
            val base = HMat.attitudeFromUp(a.v)
            if (base == null) {
                error = "重力方向退化，换个姿势再试"
                phase = Phase.ERROR
                return false
            }
            refR = base
            refAz = HMat.azimuthDeg(base)
            acc = HMat.identity()
            anchorNs = tNs
            startNs = tNs
            lastGyroNs = 0L
            lastW = null
            turnedRad = 0.0
            samples = 0
            gaps = 0
            anchors = 0
            result = null
            error = null
            phase = Phase.HOLDING
            return true
        }
    }

    /** 重锚：把"现在指的方向"重新认定为锁定方位（用户需自己对准）。 */
    fun reanchor(tNs: Long) {
        synchronized(lock) {
            if (phase != Phase.HOLDING) return
            val r = currentR() ?: return
            refR = r
            refAz = HMat.azimuthDeg(r)
            acc = HMat.identity()
            anchorNs = tNs
            lastGyroNs = 0L
            lastW = null
            anchors++
        }
    }

    /** 结束本次守北，产出结果。 */
    fun finish(tNs: Long) {
        synchronized(lock) {
            if (phase != Phase.HOLDING) return
            val r = currentR()
            val a = lastAccel
            val tiltA = a?.let { HMat.tiltFromAccelDeg(it.v) } ?: Double.NaN
            val tiltG = r?.let { HMat.tiltDeg(it) } ?: Double.NaN
            val dev = if (r != null) {
                HMat.wrap180(HMat.azimuthDeg(r) - refAz)
            } else Double.NaN
            val elapsed = (tNs - startNs) / 1_000_000L
            result = Result(
                elapsedMs = elapsed,
                turnedDeg = Math.toDegrees(turnedRad),
                deviationDeg = dev,
                tiltAccelDeg = tiltA,
                tiltGyroDeg = tiltG,
                driftEstDeg = params.biasDegH * (elapsed / 3_600_000.0),
                anchors = anchors,
                samples = samples,
                gaps = gaps,
            )
            phase = Phase.DONE
        }
    }

    fun reset() {
        synchronized(lock) {
            phase = Phase.IDLE
            error = null
            result = null
            refR = null
            refAz = Double.NaN
            acc = HMat.identity()
            turnedRad = 0.0
            samples = 0
            gaps = 0
            anchors = 0
            raw.clear()
            rateG.reset()
            rateA.reset()
            stableSinceNs = 0L
        }
    }

    /** 是否正在连续跟踪（HOLDING）；只有 HOLDING 时 gyro 才会积分。 */
    val isTracking: Boolean
        get() = synchronized(lock) { phase == Phase.HOLDING }

    /** 当前跟踪帧内设备 +Y 轴的相对方位（度，零点任意）；未跟踪返回 NaN。拍摄时刻记书签用。 */
    fun trackAzimuthDeg(): Double {
        synchronized(lock) {
            val r = currentR() ?: return Double.NaN
            return HMat.azimuthDeg(r)
        }
    }

    /** 已发生的陀螺积分间隙数；书签前后数量不同说明跟踪中断过，不能用于姿态换算。 */
    fun integrationGaps(): Int = synchronized(lock) { gaps }

    /**
     * 把“某次拍摄时刻的真北方位 + 当时相对方位书签”绑定到当前连续跟踪帧。
     *
     * 之后 [snapshot] 的北针/机头真北自动包含从拍摄时刻到现在的转动（放平、转身等）。
     * 旧做法是在解算完成时重新 lock()：它把当前姿态当成拍摄姿态，若用户拍后放平/转动，
     * 北针会固定偏向拍摄时的机头方位，可能错几十度。
     */
    fun declareNorthAtMark(northAzAtMarkDeg: Double, markAzimuthDeg: Double): Boolean {
        synchronized(lock) {
            if (phase != Phase.HOLDING) return false
            if (northAzAtMarkDeg.isNaN() || markAzimuthDeg.isNaN()) return false
            currentR() ?: return false
            // refAz 是 snapshot 里 dev 的零点。把零点换成拍摄时刻书签后，
            // dev = wrap(az_now - markAz) 就是相对拍摄姿态的转动，declared 仍保持拍摄时的真北值。
            refAz = markAzimuthDeg
            declaredAzDeg = ((northAzAtMarkDeg % 360.0) + 360.0) % 360.0
            return true
        }
    }

    fun takeRaw(): List<RawRow> = synchronized(lock) { ArrayList(raw) }

    // ------------------------------------------------------------------ 解算

    private fun currentR(): Array<DoubleArray>? {
        val ref = refR ?: return null
        return HMat.mul(ref, acc)
    }

    private fun integrateLocked(tNs: Long, x: Double, y: Double, z: Double) {
        val dt = (tNs - anchorNs) / 1e9
        if (dt <= 0.0) return
        if (dt > 0.5) gaps++
        val wp = lastW ?: doubleArrayOf(x, y, z)
        val w = doubleArrayOf(x, y, z)
        val sc = if (params.scale > 0.5) params.scale else 1.0
        val mean = DoubleArray(3) { 0.5 * (wp[it] + w[it]) / sc }
        val e = HMat.expSO3(mean, dt)
        acc = HMat.mul(acc, e)
        val rate = sqrt(mean[0] * mean[0] + mean[1] * mean[1] + mean[2] * mean[2])
        turnedRad += rate * dt
        samples++
        tiltCorrectLocked()
        anchorNs = tNs
        lastW = w
        lastGyroNs = tNs
    }

    /** 用重力把姿态的"上"拉回来；只修倾角，不动方位。 */
    private fun tiltCorrectLocked() {
        val a = lastAccel ?: return
        val n = sqrt(a.v[0] * a.v[0] + a.v[1] * a.v[1] + a.v[2] * a.v[2])
        if (n < 0.1) return
        if (abs(n - 9.80665) > 0.30) return
        val ref = refR ?: return
        val r = HMat.mul(ref, acc)
        val um = doubleArrayOf(a.v[0] / n, a.v[1] / n, a.v[2] / n)
        val up = doubleArrayOf(r[2][0], r[2][1], r[2][2])
        val ex = up[1] * um[2] - up[2] * um[1]
        val ey = up[2] * um[0] - up[0] * um[2]
        val ez = up[0] * um[1] - up[1] * um[0]
        val ang = sqrt(ex * ex + ey * ey + ez * ez)
        if (ang < 1e-9) return
        val step = minOf(ang * params.tiltGain, 0.002)
        val k = -step / ang
        acc = HMat.mul(acc, HMat.expSO3(doubleArrayOf(ex * k, ey * k, ez * k), 1.0))
    }

    // ------------------------------------------------------------------ 快照

    fun snapshot(): Snapshot {
        synchronized(lock) {
            val r = currentR()
            val az = r?.let { HMat.azimuthDeg(it) } ?: Double.NaN
            val dev = if (az.isNaN() || refAz.isNaN()) Double.NaN else HMat.wrap180(az - refAz)
            val elapsed = if (phase == Phase.HOLDING) (lastGyroNs - startNs).coerceAtLeast(0) / 1_000_000L else 0L
            val tilt = r?.let { HMat.tiltDeg(it) } ?: Double.NaN
            val tiltA = lastAccel?.let { HMat.tiltFromAccelDeg(it.v) } ?: Double.NaN
            val stillMs = if (stableSinceNs == 0L) 0L else
                ((lastAccel?.tNs ?: 0L) - stableSinceNs) / 1_000_000L
            // ---- 指针角度（此前只在 Snapshot 里声明了字段，从没真正算过 → 指针永不显示）----
            // 蓝针 = 真北：设备当前真方位 = 声明真北 + 陀螺偏差，北在屏幕上的角度取反
            val trueAzDeg = if (declaredAzDeg.isNaN() || dev.isNaN()) {
                Double.NaN
            } else {
                ((declaredAzDeg + dev) % 360.0 + 360.0) % 360.0
            }
            val northNeedle = if (trueAzDeg.isNaN()) Double.NaN else HMat.wrap180(-trueAzDeg)
            // 红针 = 磁北：加速度计 + 磁力计直接求绝对姿态（不依赖锁定，任何时候都能算）
            val magR = run {
                val a = lastAccel?.v
                val m = lastMag?.v
                if (a == null || m == null) null else HMat.attitudeFromAccelMag(a, m)
            }
            // 红针（磁北）优先用原始加速度计+磁力计直接求北屏幕角：
            // 2026-12-24 室内实测（用户照片 20261224013711_35_308.jpg）：系统 TYPE_ROTATION_VECTOR
            // 的 yaw 约 150–200°（指向南），同一时刻 qmc630x 的 (x,y,z) 水平投影却指向北/西北约 14°
            // （tilt-compensated 后机头约 344°），与实体磁罗盘接近；先前调试过程中“红针翻转到接近正常”
            // 正是 RV sysAzDeg 暂不可用、回退到 magR 的时刻。因此不再无条件让系统 RV 覆盖磁力计解，
            // 只有 accel+mag 退化/缺磁力计时才回退系统 RV。
            val magNorthRaw = magR?.let { HMat.northScreenDeg(it) } ?: Double.NaN
            val magNorth = if (!magNorthRaw.isNaN()) {
                magNorthRaw
            } else if (!sysAzDeg.isNaN()) {
                HMat.wrap180(-sysAzDeg)
            } else {
                Double.NaN
            }
            val magB = lastMag?.let {
                sqrt(it.v[0] * it.v[0] + it.v[1] * it.v[1] + it.v[2] * it.v[2])
            } ?: Double.NaN
            val magVsTrue = if (northNeedle.isNaN() || magNorth.isNaN()) {
                Double.NaN
            } else {
                HMat.wrap180(magNorth - northNeedle)
            }
            return Snapshot(
                phase = phase,
                elapsedMs = elapsed,
                bearingScreenDeg = if (dev.isNaN()) Double.NaN else -dev,
                deviationDeg = dev,
                tiltDeg = tilt,
                tiltAccelDeg = tiltA,
                driftEstDeg = params.biasDegH * (elapsed / 3_600_000.0),
                turnedDeg = Math.toDegrees(turnedRad),
                gyroHz = rateG.hz(),
                accelHz = rateA.hz(),
                stableMs = stillMs.coerceAtLeast(0),
                canLock = phase != Phase.HOLDING && lastAccel != null &&
                    stillMs >= params.stillGateMs,
                anchors = anchors,
                result = result,
                error = error,
                northNeedleDeg = northNeedle,
                magNorthScreenDeg = magNorth,
                magB = magB,
                magVsTrueDeg = magVsTrue,
            )
        }
    }

    /** 守北时"北针该指向屏幕的哪个角度"。逻辑封装在这里，UI 只画。 */
    fun needleDeg(): Double = snapshot().bearingScreenDeg

    /** 允许把锁定方位标注成一个具体方位角（星图给的真北；默认 NaN = 任意零点）。 */
    var declaredAzDeg: Double = Double.NaN

    /** 若已声明真北方位，当前机头的真北方位 = 声明值 + 偏差。 */
    fun trueAzimuthDeg(): Double {
        val s = snapshot()
        if (s.deviationDeg.isNaN() || declaredAzDeg.isNaN()) return Double.NaN
        return (declaredAzDeg + s.deviationDeg + 720.0) % 360.0
    }

    companion object {
        /** 供口径检查用的常量：本机实测偏置量级。 */
        const val TYPICAL_DRIFT_DEG_PER_H = 3.6
        @Suppress("unused")
        private fun unusedMaxGuard(a: Int): Int = max(a, 0)
    }
}






