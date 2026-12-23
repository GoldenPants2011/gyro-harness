// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.field.IntrinsicCalibrator
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** 机内点阵内参解算（Zhang）合成自检：合成 9×13 点阵投影 → 解 fx/fy/cx/cy。 */
class IntrinsicCalibratorTest {
    private fun rot(rx: Double, ry: Double, rz: Double): Array<DoubleArray> {
        val cx = cos(rx); val sx = sin(rx); val cy = cos(ry); val sy = sin(ry); val cz = cos(rz); val sz = sin(rz)
        val Rx = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, cx, -sx), doubleArrayOf(0.0, sx, cx))
        val Ry = arrayOf(doubleArrayOf(cy, 0.0, sy), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(-sy, 0.0, cy))
        val Rz = arrayOf(doubleArrayOf(cz, -sz, 0.0), doubleArrayOf(sz, cz, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>) = Array(3) { i -> DoubleArray(3) { j -> (0..2).sumOf { a[i][it] * b[it][j] } } }
        return mul(mul(Rz, Ry), Rx)
    }

    private fun makeFrames(w: Int = 1600, h: Int = 1200, cols: Int = 9, rows: Int = 13, spacing: Double = 20.0,
                           fx: Double = 1900.0, fy: Double = 1900.0, cx: Double = 806.0, cy: Double = 597.0): List<IntrinsicCalibrator.GrayFrame> {
        val views = ArrayList<IntrinsicCalibrator.GrayFrame>()
        val rots = listOf(
            Triple(0.25, 0.20, 0.10), Triple(-0.22, 0.25, -0.12), Triple(0.28, -0.20, 0.15), Triple(-0.26, -0.22, -0.10),
            Triple(0.18, 0.32, -0.18), Triple(-0.16, 0.30, 0.20), Triple(0.32, 0.05, 0.22), Triple(-0.30, 0.08, -0.22),
            Triple(0.12, -0.32, 0.08), Triple(-0.10, -0.30, -0.16), Triple(0.22, 0.22, 0.28), Triple(-0.24, -0.18, -0.26),
        )
        val ts = listOf(760.0, 800.0, 740.0, 820.0, 780.0, 730.0, 810.0, 770.0, 840.0, 750.0, 790.0, 815.0)
        val dxs = listOf(0.0, 15.0, -15.0, 10.0, -10.0, 20.0, -20.0, 5.0, -5.0, 12.0, -12.0, 0.0)
        val dys = listOf(0.0, -10.0, 12.0, 15.0, -15.0, 5.0, -8.0, -14.0, 10.0, 0.0, 8.0, -6.0)
        for (idx in rots.indices) {
            val (rx, ry, rz) = rots[idx]; val R = rot(rx, ry, rz)
            val tx = -cols * spacing / 2 + dxs[idx]; val ty = -rows * spacing / 2 + dys[idx]; val tz = ts[idx]
            val lum = FloatArray(w * h) { 0.92f }
            var ok = true
            for (r in 0 until rows) for (c in 0 until cols) {
                val X = c * spacing; val Y = r * spacing
                val Xc = R[0][0] * X + R[0][1] * Y + tx
                val Yc = R[1][0] * X + R[1][1] * Y + ty
                val Zc = R[2][0] * X + R[2][1] * Y + tz
                if (Zc <= 0) { ok = false; continue }
                val u = fx * Xc / Zc + cx; val v = fy * Yc / Zc + cy
                if (u < 35 || u > w - 35 || v < 35 || v > h - 35) { ok = false; continue }
                val cx0 = u.toInt(); val cy0 = v.toInt()
                for (yy in (cy0 - 6)..(cy0 + 6)) for (xx in (cx0 - 6)..(cx0 + 6)) {
                    if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue
                    val dx = xx + 0.5 - u; val dy = yy + 0.5 - v
                    val rr = sqrt(dx * dx + dy * dy)
                    if (rr <= 5.5) lum[yy * w + xx] = 0.10f
                    else if (rr <= 6.5) lum[yy * w + xx] = 0.40f
                }
            }
            if (ok) views.add(IntrinsicCalibrator.GrayFrame(w, h, lum, "synthetic_${idx}"))
        }
        return views
    }

    @Test
    fun `合成点阵解算 fx fy cx cy`() {
        val frames = makeFrames()
        require(frames.size >= 8) { "synthetic valid views only ${frames.size}" }
        val out = IntrinsicCalibrator.solveFrames(frames, 9, 13, 20.0)
        require(out.result != null) { "solve failed: ${out.error}" }
        val r = out.result!!
        println("SYNTH_INTRINSIC frames=${r.framesUsed} fx=${"%.2f".format(r.fx)} fy=${"%.2f".format(r.fy)} cx=${"%.2f".format(r.cx)} cy=${"%.2f".format(r.cy)} rms=${"%.3f".format(r.rmsPx)}")
        require(abs(r.fx - 1900.0) / 1900.0 < 0.03) { "fx 偏差过大: ${r.fx}" }
        require(abs(r.fy - 1900.0) / 1900.0 < 0.03) { "fy 偏差过大: ${r.fy}" }
        require(abs(r.cx - 806.0) < 25.0) { "cx 偏差过大: ${r.cx}" }
        require(abs(r.cy - 597.0) < 25.0) { "cy 偏差过大: ${r.cy}" }
        require(r.rmsPx < 3.0) { "rms 过大: ${r.rmsPx}" }
    }
}
