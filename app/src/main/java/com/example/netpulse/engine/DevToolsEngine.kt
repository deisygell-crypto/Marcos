package com.example.netpulse.engine

import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.netpulse.data.CapturedFlowEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Real offline developer utilities (Burp Decoder, JSON Formatter, JWT Inspector,
 * Hasher, Diff Comparer) and request/session exporters (cURL, Python, Kotlin, JS, HAR 1.2).
 */
object DevToolsEngine {
    fun base64Encode(input: String): String =
        Base64.encodeToString(input.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun base64Decode(input: String): String =
        runCatching {
            val cleaned = input.trim().replace("-", "+").replace("_", "/")
            val padded = cleaned.padEnd(cleaned.length + (4 - cleaned.length % 4) % 4, '=')
            String(Base64.decode(padded, Base64.DEFAULT), Charsets.UTF_8)
        }.getOrElse { "خطأ: نص Base64 غير صالح" }

    fun urlEncode(input: String): String =
        runCatching { URLEncoder.encode(input, "UTF-8") }.getOrDefault(input)

    fun urlDecode(input: String): String =
        runCatching { URLDecoder.decode(input, "UTF-8") }.getOrDefault("خطأ في فك ترميز URL")

    fun hexEncode(input: String): String =
        input.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }

    fun hexDecode(input: String): String = runCatching {
        val clean = input.replace("\\s+".toRegex(), "")
        val bytes = ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        String(bytes, Charsets.UTF_8)
    }.getOrElse { "خطأ: نص Hex غير صالح" }

    fun hash(input: String, algorithm: String): String = runCatching {
        MessageDigest.getInstance(algorithm)
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }.getOrElse { "—" }

    fun prettyJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString(2)
                trimmed.startsWith("[") -> JSONArray(trimmed).toString(2)
                else -> raw
            }
        }.getOrDefault(raw)
    }

    fun minifyJson(raw: String): String {
        val trimmed = raw.trim()
        return runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString()
                trimmed.startsWith("[") -> JSONArray(trimmed).toString()
                else -> raw
            }
        }.getOrDefault(raw)
    }

    fun inspectJwt(token: String): String {
        val clean = token.trim().removePrefix("Bearer ").trim()
        val parts = clean.split(".")
        if (parts.size < 2) return "خطأ: صيغة JWT غير صالحة (يجب أن تحتوي على 3 أجزاء مفصولة بنقاط)"
        val header = prettyJson(base64Decode(parts[0]))
        val payload = prettyJson(base64Decode(parts[1]))
        val extra = runCatching {
            val obj = JSONObject(base64Decode(parts[1]))
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            buildString {
                if (obj.has("iat")) appendLine("وقت الإصدار (iat): ${fmt.format(Date(obj.getLong("iat") * 1000L))}")
                if (obj.has("exp")) {
                    val expMs = obj.getLong("exp") * 1000L
                    val expired = expMs < System.currentTimeMillis()
                    appendLine("انتهاء الصلاحية (exp): ${fmt.format(Date(expMs))} ${if (expired) "(منتهي)" else "(ساري)"}")
                }
            }
        }.getOrDefault("")
        return buildString {
            appendLine("=== HEADER ===")
            appendLine(header)
            appendLine("\n=== PAYLOAD ===")
            appendLine(payload)
            if (extra.isNotBlank()) {
                appendLine("\n=== TIMESTAMPS ===")
                appendLine(extra.trim())
            }
            if (parts.size >= 3) {
                appendLine("\n=== SIGNATURE ===")
                append(parts[2])
            }
        }
    }

    fun diffLines(left: String, right: String): List<Pair<String, String>> {
        val a = left.lines()
        val b = right.lines()
        val max = maxOf(a.size, b.size)
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until max) {
            val l = a.getOrNull(i)
            val r = b.getOrNull(i)
            when {
                l == r -> out += "SAME" to "${i + 1}: ${l.orEmpty()}"
                l != null && r == null -> out += "DEL" to "${i + 1}: - $l"
                l == null && r != null -> out += "ADD" to "${i + 1}: + $r"
                else -> {
                    out += "DEL" to "${i + 1}: - ${l.orEmpty()}"
                    out += "ADD" to "${i + 1}: + ${r.orEmpty()}"
                }
            }
        }
        return out
    }
}

object RequestExporter {
    fun parseHeaders(raw: String): List<Pair<String, String>> =
        raw.lines()
            .map { it.trim() }
            .filter { it.contains(":") }
            .map {
                val k = it.substringBefore(":").trim()
                val v = it.substringAfter(":").trim()
                k to v
            }
            .filter { it.first.isNotBlank() }

    fun toCurl(flow: CapturedFlowEntity): String = buildString {
        append("curl -X ${flow.method} '${flow.fullUrl.replace("'", "'\\''")}'")
        parseHeaders(flow.requestHeaders)
            .filterNot { it.first.equals("content-length", true) || it.first.equals("host", true) }
            .forEach { (k, v) ->
                append(" \\\n  -H '${k}: ${v.replace("'", "'\\''")}'")
            }
        if (flow.requestBody.isNotBlank()) {
            append(" \\\n  --data-raw '${flow.requestBody.replace("'", "'\\''")}'")
        }
    }

    fun toPythonRequests(flow: CapturedFlowEntity): String = buildString {
        appendLine("import requests")
        appendLine()
        appendLine("url = \"${flow.fullUrl.replace("\"", "\\\"")}\"")
        val headers = parseHeaders(flow.requestHeaders)
            .filterNot { it.first.equals("content-length", true) || it.first.equals("host", true) }
        appendLine("headers = {")
        headers.forEach { (k, v) ->
            appendLine("    \"${k.replace("\"", "\\\"")}\": \"${v.replace("\"", "\\\"")}\",")
        }
        appendLine("}")
        if (flow.requestBody.isNotBlank()) {
            val escaped = flow.requestBody.replace("\\", "\\\\").replace("\"\"\"", "\\\"\\\"\\\"")
            appendLine("data = \"\"\"$escaped\"\"\"")
            appendLine()
            appendLine("response = requests.request(\"${flow.method}\", url, headers=headers, data=data.encode('utf-8'))")
        } else {
            appendLine()
            appendLine("response = requests.request(\"${flow.method}\", url, headers=headers)")
        }
        appendLine("print(response.status_code)")
        append("print(response.text)")
    }

    fun toKotlinOkHttp(flow: CapturedFlowEntity): String = buildString {
        appendLine("val client = OkHttpClient()")
        val ct = parseHeaders(flow.requestHeaders).firstOrNull { it.first.equals("content-type", true) }?.second
            ?: "application/json; charset=utf-8"
        if (flow.requestBody.isNotBlank()) {
            appendLine("val body = \"\"\"${flow.requestBody}\"\"\".toRequestBody(\"$ct\".toMediaType())")
        }
        appendLine("val request = Request.Builder()")
        appendLine("    .url(\"${flow.fullUrl}\")")
        parseHeaders(flow.requestHeaders)
            .filterNot { it.first.equals("content-length", true) || it.first.equals("host", true) }
            .forEach { (k, v) ->
                appendLine("    .addHeader(\"${k.replace("\"", "\\\"")}\", \"${v.replace("\"", "\\\"")}\")")
            }
        val bodyArg = if (flow.requestBody.isNotBlank()) "body" else if (flow.method in listOf("POST", "PUT", "PATCH")) "\"\".toRequestBody()" else "null"
        appendLine("    .method(\"${flow.method}\", $bodyArg)")
        appendLine("    .build()")
        append("client.newCall(request).execute().use { println(it.body?.string()) }")
    }

    fun toJavaScriptFetch(flow: CapturedFlowEntity): String = buildString {
        appendLine("fetch(\"${flow.fullUrl}\", {")
        appendLine("  method: \"${flow.method}\",")
        appendLine("  headers: {")
        parseHeaders(flow.requestHeaders)
            .filterNot { it.first.equals("content-length", true) || it.first.equals("host", true) }
            .forEach { (k, v) ->
                appendLine("    \"$k\": \"${v.replace("\"", "\\\"")}\",")
            }
        appendLine("  },")
        if (flow.requestBody.isNotBlank()) {
            appendLine("  body: ${JSONObject.quote(flow.requestBody)},")
        }
        appendLine("})")
        appendLine("  .then(r => r.text())")
        append("  .then(console.log);")
    }

    fun toRawHttp(flow: CapturedFlowEntity): String = buildString {
        val target = if (flow.query.isNotBlank()) "${flow.path}?${flow.query}" else flow.path
        appendLine("${flow.method} $target ${flow.protocol}")
        appendLine("Host: ${flow.host}")
        if (flow.requestHeaders.isNotBlank()) appendLine(flow.requestHeaders.trim())
        appendLine()
        if (flow.requestBody.isNotBlank()) append(flow.requestBody)
    }

    fun buildHarJson(sessionName: String, flows: List<CapturedFlowEntity>): String {
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val entries = JSONArray()
        flows.forEach { f ->
            val reqHeaders = JSONArray().apply {
                parseHeaders(f.requestHeaders).forEach { (k, v) ->
                    put(JSONObject().put("name", k).put("value", v))
                }
            }
            val resHeaders = JSONArray().apply {
                parseHeaders(f.responseHeaders).forEach { (k, v) ->
                    put(JSONObject().put("name", k).put("value", v))
                }
            }
            val reqObj = JSONObject().apply {
                put("method", f.method)
                put("url", f.fullUrl)
                put("httpVersion", f.protocol)
                put("headers", reqHeaders)
                put("queryString", JSONArray())
                put("headersSize", f.requestHeaders.length)
                put("bodySize", f.requestSize)
                if (f.requestBody.isNotBlank()) {
                    put("postData", JSONObject().put("mimeType", "text/plain").put("text", f.requestBody))
                }
            }
            val resObj = JSONObject().apply {
                put("status", f.statusCode)
                put("statusText", f.statusMessage)
                put("httpVersion", f.protocol)
                put("headers", resHeaders)
                put("content", JSONObject().put("size", f.responseSize).put("mimeType", f.contentType).put("text", f.responseBody))
                put("headersSize", f.responseHeaders.length)
                put("bodySize", f.responseSize)
            }
            entries.put(JSONObject().apply {
                put("startedDateTime", iso.format(Date(f.timestampMs)))
                put("time", f.durationMs)
                put("request", reqObj)
                put("response", resObj)
                put("cache", JSONObject())
                put("timings", JSONObject().put("send", 0).put("wait", f.durationMs).put("receive", 0))
            })
        }
        val root = JSONObject().put(
            "log", JSONObject()
                .put("version", "1.2")
                .put("creator", JSONObject().put("name", "NetPulse Inspector").put("version", "1.0"))
                .put("comment", sessionName)
                .put("entries", entries)
        )
        return root.toString(2)
    }

    fun shareFile(context: Context, fileName: String, content: String, mimeType: String): Intent {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
