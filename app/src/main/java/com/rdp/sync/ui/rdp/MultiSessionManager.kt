package com.rdp.sync.ui.rdp

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * UI-facing registry of concurrent RDP sessions owned by the shared native layer.
 * Process-lifetime only: explicit disconnect, foreground-service removal, or process
 * death clears the whole group (the native table is destroyed the same way).
 */
@Immutable
data class MultiSessionEntry(
    val sessionId: Long,
    val deviceId: Long,
    val name: String,
    val hostPort: String,
    val connected: Boolean = false,
    val pingMs: Int = -1,
) {
    val pingAvailable: Boolean get() = pingMs >= 0
}

object MultiSessionManager {
    private val _sessions = MutableStateFlow<List<MultiSessionEntry>>(emptyList())
    val sessions: StateFlow<List<MultiSessionEntry>> = _sessions

    private val _activeId = MutableStateFlow(0L)
    val activeId: StateFlow<Long> = _activeId

    fun register(entry: MultiSessionEntry) {
        _sessions.value = _sessions.value.filterNot {
            it.sessionId == entry.sessionId || it.deviceId == entry.deviceId
        } + entry
        _activeId.value = entry.sessionId
    }

    fun update(sessionId: Long, connected: Boolean, pingMs: Int) {
        if (sessionId <= 0L) return
        var changed = false
        val next = _sessions.value.map { entry ->
            if (entry.sessionId == sessionId && (entry.connected != connected || entry.pingMs != pingMs)) {
                changed = true
                entry.copy(connected = connected, pingMs = pingMs)
            } else entry
        }
        if (changed) _sessions.value = next
    }

    fun setActive(sessionId: Long) {
        if (sessionId > 0L && _sessions.value.any { it.sessionId == sessionId }) {
            _activeId.value = sessionId
        }
    }

    fun remove(sessionId: Long) {
        val remaining = _sessions.value.filterNot { it.sessionId == sessionId }
        _sessions.value = remaining
        if (_activeId.value == sessionId) {
            _activeId.value = remaining.lastOrNull()?.sessionId ?: 0L
        }
    }

    fun clear() {
        _sessions.value = emptyList()
        _activeId.value = 0L
    }

    fun activeEntry(): MultiSessionEntry? =
        _sessions.value.firstOrNull { it.sessionId == _activeId.value }
}
