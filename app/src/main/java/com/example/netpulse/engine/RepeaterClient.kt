package com.example.netpulse.engine

import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

data class RepeaterResult(
    val statusCode: Int,
    val statusMessage: String,
    val protocol: String,
    val durationMs: Long,
    val sizeBytes: Int,
    val headers: String,
    val body: String,
    val error: String? = null
)

/**
 * Real HTTP/HTTPS Repeater client powered by OkHttp (just like Burp Repeater / Reqable Replay).
 */
class RepeaterClient {
    private val defaultClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // Used only when the developer explicitly enables "Ignore TLS errors (debug servers)"
    private val trustAllClient: OkHttpClient by lazy {
        val tm = object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        }
        val ssl = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf<TrustManager>(tm), SecureRandom())
        }
        OkHttpClient.Builder()
            .sslSocketFactory(ssl.socketFactory, tm)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun send(
        method: String,
        url: String,
        rawHeaders: String,
        bodyText: String,
        ignoreTlsErrors: Boolean = false
    ): RepeaterResult = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim().let {
            if (!it.startsWith("http://") && !it.startsWith("https://")) "https://$it" else it
        }
        val t0 = SystemClock.elapsedRealtime()
        try {
            val builder = Request.Builder().url(cleanUrl)
            var contentType: String? = null
            RequestExporter.parseHeaders(rawHeaders).forEach { (k, v) ->
                if (k.equals("content-length", true) || k.equals("host", true)) return@forEach
                if (k.equals("content-type", true)) contentType = v
                builder.addHeader(k, v)
            }
            val upper = method.uppercase()
            val reqBody = when {
                upper in listOf("GET", "HEAD") -> null
                bodyText.isNotEmpty() -> bodyText.toRequestBody((contentType ?: "application/json; charset=utf-8").toMediaTypeOrNull())
                upper in listOf("POST", "PUT", "PATCH") -> "".toRequestBody((contentType ?: "text/plain").toMediaTypeOrNull())
                else -> null
            }
            builder.method(upper, reqBody)

            val client = if (ignoreTlsErrors) trustAllClient else defaultClient
            client.newCall(builder.build()).execute().use { resp ->
                val dur = SystemClock.elapsedRealtime() - t0
                val rawBodyBytes = resp.body?.bytes() ?: ByteArray(0)
                val bodyStr = if (rawBodyBytes.size > 512_000) {
                    String(rawBodyBytes, 0, 512_000, Charsets.UTF_8) + "\n\n... [تم اختصار الباقي — الحجم الكلي ${rawBodyBytes.size} بايت]"
                } else {
                    String(rawBodyBytes, Charsets.UTF_8)
                }
                val hdrs = buildString {
                    for (i in 0 until resp.headers.size) {
                        appendLine("${resp.headers.name(i)}: ${resp.headers.value(i)}")
                    }
                }.trim()
                RepeaterResult(
                    statusCode = resp.code,
                    statusMessage = resp.message,
                    protocol = resp.protocol.toString().uppercase(),
                    durationMs = dur,
                    sizeBytes = rawBodyBytes.size,
                    headers = hdrs,
                    body = bodyStr
                )
            }
        } catch (e: Exception) {
            RepeaterResult(
                statusCode = 0,
                statusMessage = "ERROR",
                protocol = "—",
                durationMs = SystemClock.elapsedRealtime() - t0,
                sizeBytes = 0,
                headers = "",
                body = "",
                error = e.message ?: "فشل إرسال الطلب"
            )
        }
    }
}
