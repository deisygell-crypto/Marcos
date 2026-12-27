package com.example.moodvoice.bot

import com.example.moodvoice.model.BotLogEntry
import com.example.moodvoice.model.BotRunState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

data class BotRuntimeSnapshot(
    val runState: BotRunState = BotRunState.STOPPED,
    val botUsername: String = "",
    val sessionVoicesSent: Int = 0,
    val startedAtMs: Long = 0L,
    val lastError: String = "",
    val logs: List<BotLogEntry> = emptyList()
)

class BotRuntimeBus {
    private val seq = AtomicLong(1L)
    private val _state = MutableStateFlow(BotRuntimeSnapshot())
    val state: StateFlow<BotRuntimeSnapshot> = _state.asStateFlow()

    fun setState(runState: BotRunState, username: String? = null, error: String = "") {
        _state.update { cur ->
            cur.copy(
                runState = runState,
                botUsername = username ?: cur.botUsername,
                startedAtMs = if (runState == BotRunState.RUNNING && cur.startedAtMs == 0L) System.currentTimeMillis()
                else if (runState == BotRunState.STOPPED || runState == BotRunState.ERROR) 0L
                else cur.startedAtMs,
                lastError = error
            )
        }
    }

    fun incrementSessionVoices() {
        _state.update { it.copy(sessionVoicesSent = it.sessionVoicesSent + 1) }
    }

    fun resetSessionCounters() {
        _state.update { it.copy(sessionVoicesSent = 0) }
    }

    fun log(message: String, isError: Boolean = false) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val entry = BotLogEntry(
            id = seq.getAndIncrement(),
            timeLabel = time,
            message = message,
            isError = isError
        )
        _state.update { cur ->
            cur.copy(logs = (listOf(entry) + cur.logs).take(120))
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }
}
