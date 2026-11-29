package com.rdp.sync.network

import android.os.SystemClock
import com.rdp.sync.data.Device
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

sealed interface ServerProbeResult {
    data object Checking : ServerProbeResult
    data class Online(val latencyMs: Long) : ServerProbeResult
    data class Offline(val reason: String) : ServerProbeResult
}

object ServerStatusProbe {
    private data class CachedResult(val result: ServerProbeResult, val cachedAt: Long)
    private val cache = ConcurrentHashMap<String, CachedResult>()
    private const val CACHE_DURATION_MS = 5_000L

    suspend fun probe(host: String, port: Int): ServerProbeResult = withContext(Dispatchers.IO) {
        val key = "$host:$port"
        cache[key]?.takeIf { SystemClock.elapsedRealtime() - it.cachedAt < CACHE_DURATION_MS }?.let {
            return@withContext it.result
        }
        val result = probeSocket(host, port)
        cache[key] = CachedResult(result, SystemClock.elapsedRealtime())
        result
    }

    suspend fun probeAll(devices: List<Device>): Map<Long, ServerProbeResult> = supervisorScope {
        devices.map { device ->
            async { device.id to probe(device.host, device.port) }
        }.awaitAll().toMap()
    }

    fun invalidate(host: String, port: Int) {
        cache.remove("$host:$port")
    }

    private fun probeSocket(host: String, port: Int): ServerProbeResult {
        var socket: Socket? = null
        return try {
            socket = Socket()
            val startedAt = SystemClock.elapsedRealtime()
            socket.connect(InetSocketAddress(host, port), 2_000)
            ServerProbeResult.Online(SystemClock.elapsedRealtime() - startedAt)
        } catch (exception: Exception) {
            ServerProbeResult.Offline(exception.localizedMessage ?: exception.javaClass.simpleName)
        } finally {
            try {
                socket?.close()
            } catch (exception: Exception) {
                android.util.Log.w("ServerStatusProbe", "Failed to close probe socket", exception)
            }
        }
    }
}
