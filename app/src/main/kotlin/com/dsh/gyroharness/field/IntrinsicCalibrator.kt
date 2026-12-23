// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.field

import org.apache.commons.math3.linear.Array2DRowRealMatrix
import org.apache.commons.math3.linear.SingularValueDecomposition
import java.io.File
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 机内点阵内参标定（零畸变针孔模型 fx/fy/cx/cy）：
 * 检测 9×13 暗点阵 → 估计每帧单应 → Zhang 闭式内参 → 重投影 RMS 评估。
 * 与桌面 tools/calibrate_intrinsics.py 的流程对应（桌面版用 OpenCV 完整畸变标定；App 侧只写 fx/fy/cx/cy，
 * 与 CameraProbe.loadCalibrationFile 的既有 JSON 口径一致）。RAW 2×2 合并包按 raw16 自动 ×2 换回全分辨率。
 */
object IntrinsicCalibrator {
    data class GrayFrame(val width: Int, val height: Int, val luminance: FloatArray, val name: String = "")
    data class Result(
        val fx: Double, val fy: Double, val cx: Double, val cy: Double,
        val width: Int, val height: Int, val rmsPx: Double,
        val framesUsed: Int, val framesSkipped: Int, val scaleApplied: Double,
        val usedFrames: List<String>, val skippedFrames: List<String>,
    )
    data class Outcome(val result: Result? = null, val error: String? = null)

    private data class Pt(val x: Double, val y: Double)
    private data class Blob(val area: Int, val cx: Double, val cy: Double)

    fun solve(source: File, cols: Int = 9, rows: Int = 13, spacingMm: Double = 20.0): Outcome {
        return runCatching {
            BundleReader.open(source).use { reader ->
                val metas = reader.frameMetas()
                val raw = metas.any { it.source.equals("raw16", ignoreCase = true) } ||
                    (reader.manifest.capture["mode"] as? String)?.equals("raw16", ignoreCase = true) == true
                val frames = ArrayList<GrayFrame>()
                val skipped0 = ArrayList<String>()
                for (m in metas) {
                    val loaded = runCatching { reader.loadFrame(m.index) }.getOrNull()
                    if (loaded == null) { skipped0.add("frame_%03d".format(m.index)); continue }
                    frames.add(GrayFrame(loaded.width, loaded.height, loaded.luminance, "frame_%03d".format(m.index)))
                }
                val o = solveFrames(frames, cols, rows, spacingMm)
                val res = o.result ?: return@use o
                val scale = if (raw) 2.0 else 1.0
                val r = if (scale == 1.0) res.copy(skippedFrames = res.skippedFrames + skipped0)
                else res.copy(
                    fx = res.fx * scale, fy = res.fy * scale,
                    cx = res.cx * scale, cy = res.cy * scale,
                    width = (res.width * scale).toInt(), height = (res.height * scale).toInt(),
                    scaleApplied = scale, skippedFrames = res.skippedFrames + skipped0,
                )
                Outcome(result = r)
            }
        }.getOrElse { Outcome(error = "读取标定包失败：${it.message ?: it::class.java.simpleName}") }
    }

    /** 对已解码的灰度帧检测点阵并求内参；返回的宽高/内参是输入帧像素（未做 raw16 缩放）。 */
    fun solveFrames(frames: List<GrayFrame>, cols: Int = 9, rows: Int = 13, spacingMm: Double = 20.0): Outcome {
        if (frames.isEmpty()) return Outcome(error = "包里没有帧")
        val expected = cols * rows
        val used = ArrayList<GrayFrame>()
        val usedPts = ArrayList<List<Pt>>()
        val skipped = ArrayList<String>()
        for (f in frames) {
            val pts = detectGrid(f.luminance, f.width, f.height, cols, rows)
            if (pts == null) { skipped.add(f.name); continue }
            used.add(f); usedPts.add(pts)
        }
        if (used.size < 4) return Outcome(error = "可用点阵帧只有 ${used.size} 张（至少 4 张；建议 8–12 张），已跳过 ${skipped.size} 张")
        val w = used.first().width; val h = used.first().height
        if (used.any { it.width != w || it.height != h }) return Outcome(error = "采集包内帧尺寸不一致，无法联合标定")
        // 物点（mm）：row-major，与检测输出顺序一致
        val obj = ArrayList<Pt>(expected)
        for (r in 0 until rows) for (c in 0 until cols) obj.add(Pt(c * spacingMm, r * spacingMm))
        val hs = ArrayList<Array<DoubleArray>>()
        for (i in used.indices) {
            val H = estimateHomography(obj, usedPts[i]) ?: continue
            hs.add(H)
        }
        if (hs.size < 4) return Outcome(error = "有效单应只有 ${hs.size} 张（至少 4 张），请让点阵完整入镜、占画面 1/2 以上")
        val intrin = zhangIntrinsics(hs) ?: return Outcome(error = "内参线性估计失败（点阵姿态变化/覆盖不足，请换更多俯仰、左右、距离再拍）")
        val fx = intrin[0]; val fy = intrin[1]; val cx = intrin[2]; val cy = intrin[3]
        if (!fx.isFinite() || !fy.isFinite() || !cx.isFinite() || !cy.isFinite() ||
            fx <= 50.0 || fy <= 50.0 || fx > 1e6 || fy > 1e6 || cx < -w || cx > 2.0 * w || cy < -h || cy > 2.0 * h) {
            return Outcome(error = "内参估计异常（fx=%.2f fy=%.2f cx=%.2f cy=%.2f），请补拍更多角度".format(fx, fy, cx, cy))
        }
        // 重投影 RMS（零畸变、每帧由单应分解姿态；仅作质量门槛/报告，不再改内参）
        var se = 0.0; var n = 0
        for (i in usedPts.indices) {
            val H = hs.getOrNull(i) ?: continue
            val pose = poseFromHomography(H, fx, fy, cx, cy) ?: continue
            for (k in obj.indices) {
                val p = obj[k]; val q = usedPts[i][k]
                val X = pose.r[0][0] * p.x + pose.r[0][1] * p.y + pose.t[0]
                val Y = pose.r[1][0] * p.x + pose.r[1][1] * p.y + pose.t[1]
                val Z = pose.r[2][0] * p.x + pose.r[2][1] * p.y + pose.t[2]
                if (abs(Z) < 1e-9) continue
                val u = fx * X / Z + cx; val v = fy * Y / Z + cy
                val dx = u - q.x; val dy = v - q.y
                se += dx * dx + dy * dy; n++
            }
        }
        if (n == 0) return Outcome(error = "位姿分解失败，无法计算重投影误差")
        val rms = sqrt(se / n)
        val res = Result(
            fx = fx, fy = fy, cx = cx, cy = cy, width = w, height = h, rmsPx = rms,
            framesUsed = used.size, framesSkipped = skipped.size, scaleApplied = 1.0,
            usedFrames = used.map { it.name }, skippedFrames = skipped,
        )
        return Outcome(result = res)
    }

    /** 返回 row-major（行=纵、列=横）的 cols×rows 点阵坐标；失败返回 null。 */
    private fun detectGrid(lum: FloatArray, w: Int, h: Int, cols: Int, rows: Int): List<Pt>? {
        val n = w * h
        if (lum.size < n || n <= 0) return null
        // 积分图求 41×41 局部均值；暗于局部均值 >12/255 视为暗点（对应 Python adaptiveThreshold(41,12)）
        val iw = w + 1
        val integral = DoubleArray((w + 1) * (h + 1))
        for (y in 0 until h) {
            var rowSum = 0.0
            for (x in 0 until w) {
                rowSum += lum[y * w + x]
                integral[(y + 1) * iw + (x + 1)] = integral[y * iw + (x + 1)] + rowSum
            }
        }
        val dark = BooleanArray(n)
        val rad = 20
        val thr = 12.0 / 255.0
        for (y in 0 until h) {
            val y0 = maxOf(0, y - rad); val y1 = minOf(h - 1, y + rad)
            for (x in 0 until w) {
                val x0 = maxOf(0, x - rad); val x1 = minOf(w - 1, x + rad)
                val area = (x1 - x0 + 1) * (y1 - y0 + 1)
                val sum = integral[(y1 + 1) * iw + (x1 + 1)] - integral[y0 * iw + (x1 + 1)] -
                    integral[(y1 + 1) * iw + x0] + integral[y0 * iw + x0]
                val mean = sum / area
                dark[y * w + x] = (mean - lum[y * w + x]) > thr
            }
        }
        val seen = BooleanArray(n)
        val queue = IntArray(n)
        val blobs = ArrayList<Blob>(cols * rows + 16)
        val maxArea = n / 100
        for (start in 0 until n) {
            if (!dark[start] || seen[start]) continue
            var head = 0; var tail = 0
            queue[tail++] = start; seen[start] = true
            var area = 0; var sx = 0.0; var sy = 0.0
            var minx = w; var maxx = -1; var miny = h; var maxy = -1
            while (head < tail) {
                val p = queue[head++]
                val x = p % w; val y = p / w
                area++; sx += x; sy += y
                if (x < minx) minx = x; if (x > maxx) maxx = x
                if (y < miny) miny = y; if (y > maxy) maxy = y
                for (dy in -1..1) for (dx in -1..1) {
                    if (dx == 0 && dy == 0) continue
                    val nx = x + dx; val ny = y + dy
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                    val q = ny * w + nx
                    if (!seen[q] && dark[q]) { seen[q] = true; queue[tail++] = q }
                }
            }
            if (area < 12 || area > maxArea) continue
            val bw = maxx - minx + 1; val bh = maxy - miny + 1
            if (bw <= 0 || bh <= 0) continue
            if (maxOf(bw, bh).toDouble() / minOf(bw, bh).toDouble() > 2.2) continue
            blobs.add(Blob(area, sx / area, sy / area))
        }
        if (blobs.isEmpty()) return null
        // 真实点通常比噪点/字迹更大；多于目标数时取面积最大的前 N 个，再由网格排序校验。
        val orderedByArea = blobs.sortedByDescending { it.area }
        if (orderedByArea.size < cols * rows) return null
        val pick = orderedByArea.take(cols * rows).map { Pt(it.cx, it.cy) }
        return orderGrid(pick, cols, rows)
    }

    /** 按最近邻方向直方图估计点阵两轴，旋转后按行聚类；对应桌面脚本 _order_grid/_cluster_rows。 */
    private fun orderGrid(pts: List<Pt>, cols: Int, rows: Int): List<Pt>? {
        val n = pts.size
        if (n != cols * rows) return null
        val k = minOf(7, n - 1)
        val angles = ArrayList<Double>()
        for (i in 0 until n) {
            val ds = ArrayList<Pair<Double, Int>>(n - 1)
            for (j in 0 until n) if (i != j) ds.add(hypot(pts[j].x - pts[i].x, pts[j].y - pts[i].y) to j)
            ds.sortBy { it.first }
            for (t in 0 until k) {
                val j = ds[t].second
                var ang = Math.toDegrees(atan2(pts[j].y - pts[i].y, pts[j].x - pts[i].x)) % 180.0
                if (ang < 0) ang += 180.0
                angles.add(ang)
            }
        }
        if (angles.isEmpty()) return null
        fun hist(vals: List<Double>): Int {
            val bins = IntArray(36)
            for (a in vals) { val b = (a / 5.0).toInt().coerceIn(0, 35); bins[b]++ }
            return bins.indices.maxByOrNull { bins[it] } ?: 0
        }
        val a1 = hist(angles) * 5.0 + 2.5
        val mask = angles.filter { abs(((it - a1 + 90.0) % 180.0) - 90.0) > 15.0 }
        val a2 = if (mask.size > 5) hist(mask) * 5.0 + 2.5 else (a1 + 90.0) % 180.0
        val candidates = listOf(a1, a2, (a1 + 90.0) % 180.0, (a2 + 90.0) % 180.0)
        for (rowAng in candidates) {
            val th = Math.toRadians(rowAng)
            val cs = cos(th); val sn = sin(th)
            val rp = pts.map { Pt(cs * it.x + sn * it.y, -sn * it.x + cs * it.y) }
            val out = clusterRows(rp, cols, rows) ?: continue
            return out.map { pts[it] }
        }
        return null
    }

    /** 输入旋转后的点与原始下标，返回 row-major 的原始下标顺序；失败 null。 */
    private fun clusterRows(rp: List<Pt>, cols: Int, rows: Int): List<Int>? {
        val idxByY = rp.indices.sortedBy { rp[it].y }
        val span = rp[idxByY.last()].y - rp[idxByY.first()].y
        if (span <= 0.0) return null
        val rowStep = if (rows > 1) span / (rows - 1) else span
        val tol = 0.5 * rowStep
        val groups = ArrayList<MutableList<Int>>()
        var cur = ArrayList<Int>(); cur.add(idxByY[0])
        for (t in 1 until idxByY.size) {
            val i = idxByY[t]
            val meanY = cur.sumOf { rp[it].y } / cur.size
            if (abs(rp[i].y - meanY) > tol) { groups.add(cur); cur = ArrayList(); cur.add(i) } else cur.add(i)
        }
        groups.add(cur)
        if (groups.size != rows || groups.any { it.size != cols }) return null
        val out = ArrayList<Int>(rows * cols)
        for (g in groups) {
            g.sortBy { rp[it].x }
            out.addAll(g)
        }
        return out
    }

    // ---------------- 单应（Hartley 归一化 DLT + SVD） ----------------

    private fun normalize(points: List<Pt>): Pair<List<Pt>, Array<DoubleArray>> {
        val mx = points.sumOf { it.x } / points.size; val my = points.sumOf { it.y } / points.size
        val md = points.sumOf { hypot(it.x - mx, it.y - my) } / points.size
        val s = if (md > 1e-12) sqrt(2.0) / md else 1.0
        val T = arrayOf(
            doubleArrayOf(s, 0.0, -s * mx),
            doubleArrayOf(0.0, s, -s * my),
            doubleArrayOf(0.0, 0.0, 1.0),
        )
        return points.map { Pt(s * (it.x - mx), s * (it.y - my)) } to T
    }

    private fun mul3(a: Array<DoubleArray>, b: Array<DoubleArray>) = Array(3) { i ->
        DoubleArray(3) { j -> a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j] }
    }

    private fun invNorm(T: Array<DoubleArray>): Array<DoubleArray> {
        // T = [[s,0,-s*mx],[0,s,-s*my],[0,0,1]] → T^-1 = [[1/s,0,mx],[0,1/s,my],[0,0,1]]
        val s = T[0][0]; val mx = -T[0][2] / s; val my = -T[1][2] / s
        return arrayOf(
            doubleArrayOf(1.0 / s, 0.0, mx),
            doubleArrayOf(0.0, 1.0 / s, my),
            doubleArrayOf(0.0, 0.0, 1.0),
        )
    }

    private fun estimateHomography(obj: List<Pt>, img: List<Pt>): Array<DoubleArray>? {
        if (obj.size != img.size || obj.size < 4) return null
        val (o, To) = normalize(obj); val (q, Tq) = normalize(img)
        val a = Array(obj.size * 2) { DoubleArray(9) }
        for (i in obj.indices) {
            val x = o[i].x; val y = o[i].y; val u = q[i].x; val v = q[i].y
            a[2 * i] = doubleArrayOf(-x, -y, -1.0, 0.0, 0.0, 0.0, u * x, u * y, u)
            a[2 * i + 1] = doubleArrayOf(0.0, 0.0, 0.0, -x, -y, -1.0, v * x, v * y, v)
        }
        val svd = runCatching { SingularValueDecomposition(Array2DRowRealMatrix(a, false)) }.getOrNull() ?: return null
        val v = svd.v
        val hn = Array(3) { r -> DoubleArray(3) { c -> v.getEntry(r * 3 + c, 8) } }
        val h = mul3(mul3(invNorm(Tq), hn), To)
        val sc = h[2][2]
        if (abs(sc) < 1e-12) return null
        for (r in 0..2) for (c in 0..2) h[r][c] /= sc
        return h
    }

    // ---------------- Zhang 闭式内参（零倾斜：求解 B11,B22,B13,B23,B33 的零空间） ----------------

    private fun zhangIntrinsics(hs: List<Array<DoubleArray>>): DoubleArray? {
        val rows = ArrayList<DoubleArray>(hs.size * 2)
        for (H in hs) {
            // v01：h1^T B h2 = 0 的系数（B12 置 0）
            val r1 = doubleArrayOf(
                H[0][0] * H[0][1],
                H[1][0] * H[1][1],
                H[2][0] * H[0][1] + H[0][0] * H[2][1],
                H[2][0] * H[1][1] + H[1][0] * H[2][1],
                H[2][0] * H[2][1],
            )
            // v00 - v11：h1^T B h1 - h2^T B h2 = 0
            val r2 = doubleArrayOf(
                H[0][0] * H[0][0] - H[0][1] * H[0][1],
                H[1][0] * H[1][0] - H[1][1] * H[1][1],
                2.0 * (H[2][0] * H[0][0] - H[2][1] * H[0][1]),
                2.0 * (H[2][0] * H[1][0] - H[2][1] * H[1][1]),
                H[2][0] * H[2][0] - H[2][1] * H[2][1],
            )
            val n1 = sqrt(r1.sumOf { it * it }); val n2 = sqrt(r2.sumOf { it * it })
            if (n1 > 1e-15) rows.add(DoubleArray(5) { r1[it] / n1 })
            if (n2 > 1e-15) rows.add(DoubleArray(5) { r2[it] / n2 })
        }
        if (rows.size < 5) return null
        val A = Array(rows.size) { rows[it] }
        val svd = runCatching { SingularValueDecomposition(Array2DRowRealMatrix(A, false)) }.getOrNull() ?: return null
        val V = svd.v
        var B11 = V.getEntry(0, 4); var B22 = V.getEntry(1, 4); var B13 = V.getEntry(2, 4); var B23 = V.getEntry(3, 4); var B33 = V.getEntry(4, 4)
        val norm = sqrt(B11 * B11 + B22 * B22 + B13 * B13 + B23 * B23 + B33 * B33)
        if (norm < 1e-15) return null
        B11 /= norm; B22 /= norm; B13 /= norm; B23 /= norm; B33 /= norm
        if (B11 < 0) { B11 = -B11; B22 = -B22; B13 = -B13; B23 = -B23; B33 = -B33 }
        if (B11 <= 1e-15 || B22 <= 1e-15) return null
        val cx = -B13 / B11
        val cy = -B23 / B22
        val lambda = B33 - (B13 * B13) / B11 - (B23 * B23) / B22
        if (lambda <= 1e-15) return null
        val fx = sqrt(lambda / B11)
        val fy = sqrt(lambda * B11 / (B11 * B22))
        return doubleArrayOf(fx, fy, cx, cy)
    }

    private data class Pose(val r: Array<DoubleArray>, val t: DoubleArray)

    private fun poseFromHomography(H: Array<DoubleArray>, fx: Double, fy: Double, cx: Double, cy: Double): Pose? {
        // Hn = K^-1 H
        val a = Array(3) { DoubleArray(3) }
        for (c in 0..2) {
            a[0][c] = (H[0][c] - cx * H[2][c]) / fx
            a[1][c] = (H[1][c] - cy * H[2][c]) / fy
            a[2][c] = H[2][c]
        }
        val n1 = sqrt(a[0][0] * a[0][0] + a[1][0] * a[1][0] + a[2][0] * a[2][0])
        val n2 = sqrt(a[0][1] * a[0][1] + a[1][1] * a[1][1] + a[2][1] * a[2][1])
        val lam = 2.0 / (n1 + n2)
        if (!lam.isFinite() || lam <= 0) return null
        var r1 = doubleArrayOf(a[0][0] * lam, a[1][0] * lam, a[2][0] * lam)
        var r2 = doubleArrayOf(a[0][1] * lam, a[1][1] * lam, a[2][1] * lam)
        val t = doubleArrayOf(a[0][2] * lam, a[1][2] * lam, a[2][2] * lam)
        // Gram-Schmidt 正交化
        val nA = sqrt(r1.sumOf { it * it }); if (nA < 1e-12) return null
        r1 = r1.map { it / nA }.toDoubleArray()
        val dot = r1[0] * r2[0] + r1[1] * r2[1] + r1[2] * r2[2]
        r2 = DoubleArray(3) { r2[it] - dot * r1[it] }
        val nB = sqrt(r2.sumOf { it * it }); if (nB < 1e-12) return null
        r2 = r2.map { it / nB }.toDoubleArray()
        val r3 = doubleArrayOf(
            r1[1] * r2[2] - r1[2] * r2[1],
            r1[2] * r2[0] - r1[0] * r2[2],
            r1[0] * r2[1] - r1[1] * r2[0],
        )
        // 若 t_z<0，翻转使物体在相机前方（不影响重投影符号一致性，但便于检查）
        val R = Array(3) { i -> doubleArrayOf(r1[i], r2[i], r3[i]) }
        return Pose(R, t)
    }
}
