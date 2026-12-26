package com.example.netpulse.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "captured_flows",
    indices = [Index("sessionId"), Index("host"), Index("timestampMs")]
)
data class CapturedFlowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long = 1L,
    val timestampMs: Long = System.currentTimeMillis(),
    val method: String = "GET", // GET, POST, PUT, PATCH, DELETE, CONNECT, DNS, TLS
    val scheme: String = "https", // http, https, dns, tls, ws, wss
    val host: String = "",
    val port: Int = 443,
    val path: String = "/",
    val query: String = "",
    val protocol: String = "HTTP/1.1",
    val statusCode: Int = 0,
    val statusMessage: String = "",
    val durationMs: Long = 0L,
    val requestSize: Int = 0,
    val responseSize: Int = 0,
    val requestHeaders: String = "", // "Key: Value\n..."
    val requestBody: String = "",
    val responseHeaders: String = "",
    val responseBody: String = "",
    val contentType: String = "",
    val tlsMode: String = "PLAIN", // PLAIN | DECRYPTED | TUNNEL | SNI_ONLY | MOCKED | DROPPED | ERROR
    val appPackage: String = "",
    val clientIp: String = "127.0.0.1",
    val isBookmarked: Boolean = false,
    val notes: String = ""
) {
    val fullUrl: String
        get() = when {
            scheme == "dns" -> "dns://$host"
            scheme == "tls" -> "tls://$host:$port"
            else -> {
                val portPart = if ((scheme == "http" && port == 80) || (scheme == "https" && port == 443)) "" else ":$port"
                val qPart = if (query.isNotBlank()) "?$query" else ""
                "$scheme://$host$portPart$path$qPart"
            }
        }
}

@Entity(tableName = "capture_sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAtMs: Long = System.currentTimeMillis(),
    val isActive: Boolean = false
)

@Entity(tableName = "rewrite_rules")
data class RewriteRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isEnabled: Boolean = true,
    val matchPattern: String, // host or URL substring
    val ruleType: String = "ADD_REQ_HEADER", // ADD_REQ_HEADER | ADD_RES_HEADER | REPLACE_REQ_BODY | REPLACE_RES_BODY | MOCK_RESPONSE | REDIRECT_URL
    val targetKey: String = "",
    val replacementValue: String = "",
    val mockStatusCode: Int = 200,
    val mockContentType: String = "application/json",
    val hitCount: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "breakpoint_rules")
data class BreakpointRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val isEnabled: Boolean = true,
    val matchPattern: String, // host or URL substring
    val interceptRequest: Boolean = true,
    val interceptResponse: Boolean = false,
    val hitCount: Int = 0
)

@Entity(tableName = "repeater_tabs")
data class RepeaterTabEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val method: String = "GET",
    val url: String = "https://httpbin.org/get",
    val headers: String = "Accept: application/json\nUser-Agent: NetPulse-Inspector/1.0",
    val body: String = "",
    val lastStatusCode: Int = 0,
    val lastDurationMs: Long = 0L,
    val lastResponseHeaders: String = "",
    val lastResponseBody: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)
