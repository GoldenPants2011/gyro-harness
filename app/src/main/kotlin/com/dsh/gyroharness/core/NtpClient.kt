// SPDX-License-Identifier: GPL-3.0-or-later

package com.dsh.gyroharness.core

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.random.Random

/**
 * 极简 SNTP 客户端（需求 FR-06：系统不提供"上次对时偏差"，必须自行对时并持久化）。
 * 只做一次一问一答，失败即返回 null，不抛异常。
 */
object NtpClient {

    class SyncResult(val offsetMs: Long, val rttMs: Long, val server: String, val atUtcMs: Long)

    private const val NTP_EPOCH_DIFF_MS = 2_208_988_800_000L  // 1900-01-01 → 1970-01-01

    /** 一个对时端点：部分网络封 UDP 123，但放行 53（部分公共 NTP 同时监听 53）。 */
    data class Endpoint(val host: String, val port: Int = 123)

    /** 依次尝试的端点（国内优先，其次国际，最后是 53 端口变体）。 */
    val FALLBACK: List<Endpoint> = listOf(
        Endpoint("ntp.aliyun.com"),
        Endpoint("ntp1.aliyun.com"),
        Endpoint("ntp.tencent.com"),
        Endpoint("cn.pool.ntp.org"),
        Endpoint("pool.ntp.org"),
        Endpoint("time.apple.com"),
        Endpoint("ntp.aliyun.com", 53),
        Endpoint("pool.ntp.org", 53),
    )

    /**
     * HTTP 时间兜底：部分运营商封 UDP 123，但 HTTPS 一定通。
     * 取苏宁授时接口的服务器时间（返回 {"sysTime2":"yyyy-MM-dd HH:mm:ss"}）。
     */
    fun queryHttp(timeoutMs: Int = 3000): SyncResult? {
        val endpoints = listOf(
            "https://quan.suning.com/getSysTime.do",
            "https://f.m.suning.com/api/ct.do",
        )
        for (url in endpoints) {
            runCatching {
                val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = timeoutMs
                conn.readTimeout = timeoutMs
                conn.requestMethod = "GET"
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val m = Regex("""(20\d\d)-(\d\d)-(\d\d)[ T](\d\d):(\d\d):(\d\d)""").find(text) ?: return@runCatching null
                val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US)
                fmt.timeZone = java.util.TimeZone.getTimeZone("UTC")
                val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"))
                cal.set(
                    m.groupValues[1].toInt(), m.groupValues[2].toInt() - 1, m.groupValues[3].toInt(),
                    m.groupValues[4].toInt(), m.groupValues[5].toInt(), m.groupValues[6].toInt(),
                )
                // 服务器返回北京时间，换算成 UTC 毫秒
                val utc = cal.timeInMillis - 8 * 3600_000L
                val now = System.currentTimeMillis()
                return SyncResult(utc - now, 0, "http:$url", now + (utc - now))
            }
        }
        return null
    }

    /** 依次尝试 [FALLBACK]，返回第一个成功的结果。 */
    fun queryAny(timeoutMs: Int = 1800): SyncResult? {
        for (e in FALLBACK) {
            query(e.host, timeoutMs, e.port)?.let { return it }
        }
        return null
    }

    fun query(server: String = "ntp.aliyun.com", timeoutMs: Int = 2500, port: Int = 123): SyncResult? {
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val buffer = ByteArray(48)
                buffer[0] = 0x1B.toByte()   // LI=0, VN=3, Mode=3 (client)
                val t1 = System.currentTimeMillis()
                writeTimestamp(buffer, 40, t1)
                val address = InetAddress.getByName(server)
                socket.send(DatagramPacket(buffer, buffer.size, address, port))

                val response = ByteArray(48)
                val packet = DatagramPacket(response, response.size)
                socket.receive(packet)
                val t4 = System.currentTimeMillis()

                val t2 = readTimestamp(response, 32)
                val t3 = readTimestamp(response, 40)
                if (t2 <= 0 || t3 <= 0) return null
                val offset = ((t2 - t1) + (t3 - t4)) / 2
                val rtt = (t4 - t1) - (t3 - t2)
                SyncResult(offset, rtt, if (port == 123) server else "$server:$port", t4 + offset)
            }
        } catch (e: Exception) {
            com.dsh.gyroharness.android.DiagLog.w("ntp", "$server:$port ${e::class.java.simpleName}: ${e.message}")
            null
        }
    }

    private fun writeTimestamp(buffer: ByteArray, offset: Int, unixMs: Long) {
        val ntpMs = unixMs + NTP_EPOCH_DIFF_MS
        val seconds = ntpMs / 1000
        val fraction = ((ntpMs % 1000) * 0x100000000L) / 1000
        writeUInt32(buffer, offset, seconds)
        writeUInt32(buffer, offset + 4, fraction)
    }

    private fun readTimestamp(buffer: ByteArray, offset: Int): Long {
        val seconds = readUInt32(buffer, offset)
        val fraction = readUInt32(buffer, offset + 4)
        if (seconds == 0L && fraction == 0L) return 0
        return (seconds * 1000 + (fraction * 1000) / 0x100000000L) - NTP_EPOCH_DIFF_MS
    }

    private fun writeUInt32(buffer: ByteArray, offset: Int, value: Long) {
        buffer[offset] = ((value shr 24) and 0xFF).toByte()
        buffer[offset + 1] = ((value shr 16) and 0xFF).toByte()
        buffer[offset + 2] = ((value shr 8) and 0xFF).toByte()
        buffer[offset + 3] = (value and 0xFF).toByte()
    }

    private fun readUInt32(buffer: ByteArray, offset: Int): Long {
        return ((buffer[offset].toLong() and 0xFF) shl 24) or
            ((buffer[offset + 1].toLong() and 0xFF) shl 16) or
            ((buffer[offset + 2].toLong() and 0xFF) shl 8) or
            (buffer[offset + 3].toLong() and 0xFF)
    }
}

/** 演示/测试用的假时钟（不依赖 Android）。 */
class FakeTimeSource(
    private var wall: Long,
    private var elapsed: Long,
    private val autoTime: Boolean = true,
    private val network: Boolean = true,
) : TimeSource {
    override fun wallClockMs() = wall
    override fun elapsedRealtimeMs() = elapsed
    override fun autoTimeEnabled() = autoTime
    override fun networkAvailable() = network

    fun advance(ms: Long, wallDriftMs: Long = 0) {
        elapsed += ms
        wall += ms + wallDriftMs
    }

    fun jumpWallClock(deltaMs: Long) { wall += deltaMs }
}

/** 演示用：生成一份"刚刚对过时"的时钟状态。 */
fun syncedClockStatus(offlineHours: Double = 1.0, uncertaintyMs: Double = 250.0, stale: Boolean = false): ClockStatus {
    val now = System.currentTimeMillis()
    return ClockStatus(
        offlineHours = offlineHours,
        clockUncertaintyMs = uncertaintyMs,
        lastSyncUtcMs = now - (offlineHours * 3_600_000).toLong(),
        autoTimeEnabled = true,
        networkAvailable = true,
        stale = stale,
        warnings = if (stale) listOf("OFFLINE_TOO_LONG") else emptyList(),
    )
}

@Suppress("unused")
private val rngSeed = Random(1)



