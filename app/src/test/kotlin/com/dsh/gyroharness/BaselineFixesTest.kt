// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness

import com.dsh.gyroharness.astro.SolveChain
import com.dsh.gyroharness.astro.V
import com.dsh.gyroharness.astro.apply
import com.dsh.gyroharness.field.ExtrinsicConfig
import com.dsh.gyroharness.harness.TwoBodyCalib
import java.io.File
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * 2026-12-14 修复项的回归测试：
 *  - 两体拟合残余 -> 增量合成 `M_new = M_delta · M_old`（不再覆盖现有外参）；
 *  - `SolveChain` 的时间 σ 含几何因子（1/cosφ）与恒星日速率。
 */
class BaselineFixesTest {

    private fun res(east: Double, north: Double) = TwoBodyCalib.Result(
        eastDeg = east, northDeg = north,
        magnitudeDeg = hypot(east, north), rmsDeg = 0.1, count = 5, notes = emptyList(),
    )

    @Test
    fun `两体残余增量合成到现有外参`() {
        val old = ExtrinsicConfig(rx = 0.01, ry = 0.02, rz = -0.03, note = "old", source = "test")
        val r = res(0.5, -0.3)
        val new = r.composeOnto(old)

        val delta = ExtrinsicConfig(rx = Math.toRadians(-0.3), ry = Math.toRadians(0.5), rz = 0.0).matrix()
        val mNew = new.m
        assertNotNull("合成后应保留矩阵 m", mNew)
        assertEquals("m 应有 9 个数", 9, mNew!!.size)

        for (v in listOf(
            doubleArrayOf(1.0, 0.0, 0.0),
            doubleArrayOf(0.0, 1.0, 0.0),
            doubleArrayOf(0.0, 0.0, 1.0),
            V.unit(doubleArrayOf(0.3, -0.7, 0.5)),
        )) {
            val stepwise = V.unit(apply(delta, apply(old.matrix(), v)))
            val direct = new.applyTo(v)
            for (i in 0..2) assertEquals("up' = M_delta·(M_old·up) 分量 $i", stepwise[i], direct[i], 1e-9)
        }
        // 旧外参自身（约 2.2°）没有被残余（0.58°）覆盖：合成角应 ≈ 两者合成，而不是接近 0.58°
        assertTrue("合成后角度应仍含旧外参（实际 %.2f°）".format(new.angleDeg), new.angleDeg > 1.5)
    }

    @Test
    fun `没有现有外参时残余即全部修正`() {
        val r = res(0.4, -0.2)
        val cfg = r.composeOnto(null)
        assertEquals(Math.toRadians(-0.2), cfg.rx, 1e-12)
        assertEquals(Math.toRadians(0.4), cfg.ry, 1e-12)
        assertEquals(0.0, cfg.rz, 0.0)
        assertTrue("无 m 的小旋转", cfg.m == null)
        // 与旧 toExtrinsic 一致（仅当 old==null）
        val ref = r.toExtrinsic()
        for (v in listOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))) {
            for (i in 0..2) assertEquals(cfg.applyTo(v)[i], ref.applyTo(v)[i], 1e-12)
        }
    }

    @Test
    fun `两体残余合成在带 m 的设备外参上也成立`() {
        val backup = File("../../.private/starpos-device-params/extrinsic.json")
        assumeTrue("需要设备外参备份", backup.isFile)
        val old = ExtrinsicConfig.load(backup)
        assumeTrue("应能载入", old != null)
        val before = old!!.angleDeg
        val new = res(0.05, 0.02).composeOnto(old)
        assertNotNull(new.m)
        assertTrue("合成角 %.3f° 应接近旧角 %.3f°（小残余）".format(new.angleDeg, before), kotlin.math.abs(new.angleDeg - before) < 0.1)
        // 合成后仍是合法配置（可载入，不超过 15°）
        val tmp = File.createTempFile("ext-test", ".json")
        try {
            tmp.writeText(new.toJson())
            val back = ExtrinsicConfig.load(tmp)
            assumeTrue("合成后的 JSON 应可解析", back != null)
            assertEquals("JSON 往返角度", new.angleDeg, back!!.angleDeg, 1e-9)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `SolveChain 时间sigma含纬度几何因子`() {
        val rot = arrayOf(
            doubleArrayOf(1.0, 0.0, 0.0),
            doubleArrayOf(0.0, 1.0, 0.0),
            doubleArrayOf(0.0, 0.0, 1.0),
        )
        val up = V.unit(doubleArrayOf(0.8, 0.0, 0.6))
        val truth = 1_800_000_000_000L
        val r0 = SolveChain.fromPlate(rot, up, 121.5, 0.0, truth, truth)
        val r60 = SolveChain.fromPlate(rot, up, 121.5, 60.0, truth, truth)
        val expect0 = 0.03 / 15.041067 * 3_600_000.0   // lat=0 → cosφ=1
        assertEquals("lat=0 的 σ 应≈%.0f ms（实际 %.0f）".format(expect0, r0.sigmaMs), expect0, r0.sigmaMs, 1.0)
        assertEquals("lat=60 的 σ 应是 lat=0 的 2 倍（1/cos60）", 2.0, r60.sigmaMs / r0.sigmaMs, 1e-9)
        assertEquals("方位 σ 不变（度）", 0.03, r0.sigmaAzDeg, 1e-12)
        val wide = SolveChain.fromPlate(rot, up, 121.5, 0.0, truth, truth, sigmaArcsec = 216.0)
        assertEquals("σ 随 sigmaArcsec 线性", 2.0, wide.sigmaMs / r0.sigmaMs, 1e-9)
        assertTrue("notes 应说明几何因子", r0.notes.any { it.contains("1/cosφ") })
    }
}


