package com.example.netpulse.engine

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

enum class InterceptStage { REQUEST, RESPONSE }

data class InterceptDecision(
    val forward: Boolean,
    val modifiedUrlOrPath: String = "",
    val modifiedHeaders: String = "",
    val modifiedBody: String = "",
    val modifiedStatusCode: Int = 200
)

data class PendingIntercept(
    val id: Long,
    val stage: InterceptStage,
    val method: String,
    val url: String,
    val host: String,
    val statusCode: Int = 0,
    val headers: String,
    val body: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val ruleName: String = ""
)

/**
 * Real coroutine-suspending Breakpoint / Intercept queue (Burp Intercept / Reqable Breakpoint).
 * Proxy worker threads suspend cleanly until the user clicks Forward or Drop inside the UI.
 */
class BreakpointManager {
    private val idSeq = AtomicLong(1L)
    private val deferreds = mutableMapOf<Long, CompletableDeferred<InterceptDecision>>()

    private val _pending = MutableStateFlow<List<PendingIntercept>>(emptyList())
    val pending: StateFlow<List<PendingIntercept>> = _pending.asStateFlow()

    suspend fun pauseAndAwait(
        stage: InterceptStage,
        method: String,
        url: String,
        host: String,
        statusCode: Int = 0,
        headers: String,
        body: String,
        ruleName: String
    ): InterceptDecision {
        val id = idSeq.getAndIncrement()
        val deferred = CompletableDeferred<InterceptDecision>()
        val item = PendingIntercept(
            id = id,
            stage = stage,
            method = method,
            url = url,
            host = host,
            statusCode = statusCode,
            headers = headers,
            body = body,
            ruleName = ruleName
        )
        synchronized(deferreds) {
            deferreds[id] = deferred
        }
        _pending.update { listOf(item) + it }
        return try {
            deferred.await()
        } finally {
            synchronized(deferreds) { deferreds.remove(id) }
            _pending.update { list -> list.filterNot { it.id == id } }
        }
    }

    fun resolve(id: Long, decision: InterceptDecision) {
        val d = synchronized(deferreds) { deferreds[id] }
        d?.complete(decision)
    }

    fun forwardAll() {
        val snapshot = _pending.value
        snapshot.forEach { item ->
            resolve(
                item.id,
                InterceptDecision(
                    forward = true,
                    modifiedUrlOrPath = item.url,
                    modifiedHeaders = item.headers,
                    modifiedBody = item.body,
                    modifiedStatusCode = item.statusCode
                )
            )
        }
    }

    fun dropAll() {
        val snapshot = _pending.value
        snapshot.forEach { item ->
            resolve(item.id, InterceptDecision(forward = false))
        }
    }
}
