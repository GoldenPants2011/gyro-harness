// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.starpos

import com.dsh.starpos.astro.Geo
import com.dsh.starpos.astro.PositionSolver
import com.dsh.starpos.astro.SkyContext
import com.dsh.starpos.astro.V
import com.dsh.starpos.astro.identity3
import com.dsh.starpos.astro.norm2pi
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

/** TOD 天顶赤纬就是天文/大地纬度；PositionSolver 不能再做一次地心→大地转换。 */
class ZenithFrameTest {
    @Test
    fun `天顶赤纬直接输出大地纬度_北偏回归`() {
        val ms = Instant.parse("2026-12-22T00:50:13Z").toEpochMilli()
        val ctx = SkyContext.at(ms)
        val latDeg = 30.8
        val lonDeg = 120.7
        val latRad = Math.toRadians(latDeg)
        val lonRad = Math.toRadians(lonDeg)
        // 若相机系天顶就是 R_tod·upCam 的真天顶，则 PositionSolver 应原样还原大地纬度/经度。
        val z = V.unit(V.fromRaDec(norm2pi(ctx.gast + lonRad), latRad))
        val res = PositionSolver.solve(identity3(), z, ctx, 0.1, 0.03, 0.5)
        assertEquals("纬度不能多出地心→大地转换", latDeg, res.fix!!.latDeg, 1e-9)
        var dLon = Math.toDegrees(res.fix!!.lonDeg - lonDeg)
        while (dLon > 180) dLon -= 360
        while (dLon < -180) dLon += 360
        assertEquals("经度应一致", 0.0, dLon, 1e-9)
        // 旧实现会固定多出的量（记录在案，防回归）
        val oldLat = Math.toDegrees(Geo.geodeticFromGeocentric(latRad))
        assertEquals(0.169596, oldLat - latDeg, 1e-4)
    }
}
