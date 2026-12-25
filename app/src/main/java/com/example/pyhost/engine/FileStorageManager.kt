package com.example.pyhost.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class LocalFileItem(
    val name: String,
    val relativePath: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String
)

data class TransferProgress(
    val active: Boolean = false,
    val fileName: String = "",
    val copiedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val label: String = ""
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (copiedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class PythonTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val entryFile: String,
    val localPort: Int,
    val sectionName: String = "GENERAL",
    val files: Map<String, String>
)

class FileStorageManager(private val context: Context) {

    val projectsRoot: File
        get() = File(context.filesDir, "pyhost_projects").apply { mkdirs() }

    private val _transferProgress = MutableStateFlow(TransferProgress())
    val transferProgress: StateFlow<TransferProgress> = _transferProgress.asStateFlow()

    fun getProjectDir(projectId: String): File {
        return File(projectsRoot, projectId).apply { mkdirs() }
    }

    fun deleteProjectDir(projectId: String): Boolean {
        val dir = File(projectsRoot, projectId)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    fun calculateDirectorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { f ->
            if (f.isFile) total += f.length()
        }
        return total
    }

    fun countFiles(dir: File): Int {
        if (!dir.exists()) return 0
        return dir.walkTopDown().count { it.isFile }
    }

    fun listFiles(projectId: String, subPath: String = ""): List<LocalFileItem> {
        val root = getProjectDir(projectId)
        val target = resolveSafe(root, subPath) ?: root
        if (!target.exists() || !target.isDirectory) return emptyList()
        val children = target.listFiles() ?: return emptyList()
        return children.map { file ->
            val rel = file.toRelativeString(root).replace('\\', '/')
            LocalFileItem(
                name = file.name,
                relativePath = rel,
                absolutePath = file.absolutePath,
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isDirectory) 0L else file.length(),
                lastModified = file.lastModified(),
                extension = file.extension.lowercase()
            )
        }.sortedWith(compareByDescending<LocalFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun findPythonEntryFiles(projectId: String): List<String> {
        val root = getProjectDir(projectId)
        if (!root.exists()) return emptyList()
        return root.walkTopDown()
            .filter { it.isFile && it.extension.equals("py", ignoreCase = true) }
            .map { it.toRelativeString(root).replace('\\', '/') }
            .sorted()
            .toList()
    }

    /**
     * Streams any file size directly from Android SAF Uri to project directory in 64 KB chunks
     * without loading the file into RAM.
     */
    suspend fun streamImportUri(
        projectId: String,
        uri: Uri,
        targetSubDir: String = "",
        autoExtractZip: Boolean = false
    ): Result<LocalFileItem> = withContext(Dispatchers.IO) {
        val root = getProjectDir(projectId)
        val targetDir = resolveSafe(root, targetSubDir) ?: root
        targetDir.mkdirs()

        val (rawName, totalSize) = queryDisplayNameAndSize(uri)
        val safeName = sanitizeFileName(rawName.ifBlank { "uploaded_${System.currentTimeMillis()}.bin" })
        val destFile = File(targetDir, safeName)

        try {
            val resolver = context.contentResolver
            val input = resolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("تعذّر فتح الملف المختار"))

            val startNs = System.nanoTime()
            var copied = 0L
            var lastReportNs = startNs
            val buffer = ByteArray(64 * 1024)

            _transferProgress.value = TransferProgress(
                active = true,
                fileName = safeName,
                copiedBytes = 0L,
                totalBytes = totalSize,
                label = "جارٍ الرفع المتدفق..."
            )

            input.use { inStream ->
                BufferedOutputStream(FileOutputStream(destFile), 64 * 1024).use { outStream ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = inStream.read(buffer)
                        if (read == -1) break
                        outStream.write(buffer, 0, read)
                        copied += read
                        val nowNs = System.nanoTime()
                        if (nowNs - lastReportNs > 120_000_000L) {
                            val elapsedSec = ((nowNs - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
                            _transferProgress.value = TransferProgress(
                                active = true,
                                fileName = safeName,
                                copiedBytes = copied,
                                totalBytes = if (totalSize > 0) totalSize else copied,
                                speedBytesPerSec = (copied / elapsedSec).toLong(),
                                label = "جارٍ الرفع المتدفق..."
                            )
                            lastReportNs = nowNs
                        }
                    }
                    outStream.flush()
                }
            }

            if (autoExtractZip && destFile.extension.equals("zip", ignoreCase = true)) {
                _transferProgress.value = TransferProgress(
                    active = true,
                    fileName = safeName,
                    copiedBytes = copied,
                    totalBytes = copied,
                    label = "جارٍ فك ضغط المشروع بأمان..."
                )
                extractZipSafely(destFile, targetDir).getOrThrow()
                if (targetSubDir.isBlank()) {
                    flattenSingleRootIfNeeded(targetDir)
                }
            }

            val rel = destFile.toRelativeString(root).replace('\\', '/')
            Result.success(
                LocalFileItem(
                    name = destFile.name,
                    relativePath = rel,
                    absolutePath = destFile.absolutePath,
                    isDirectory = false,
                    sizeBytes = destFile.length(),
                    lastModified = destFile.lastModified(),
                    extension = destFile.extension.lowercase()
                )
            )
        } catch (t: Throwable) {
            if (destFile.exists()) destFile.delete()
            Result.failure(t)
        } finally {
            _transferProgress.value = TransferProgress(active = false)
        }
    }

    /**
     * Safe Zip extraction with Zip-Slip path traversal protection and 64 KB streaming.
     */
    suspend fun extractAssetZip(assetName: String, destDir: File): Result<Int> = withContext(Dispatchers.IO) {
        val tempZip = File(context.cacheDir, "asset_${System.currentTimeMillis()}.zip")
        try {
            context.assets.open(assetName).use { input ->
                tempZip.outputStream().use { output -> input.copyTo(output) }
            }
            val res = extractZipSafely(tempZip, destDir)
            if (res.isSuccess) flattenSingleRootIfNeeded(destDir)
            res
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { tempZip.delete() }
        }
    }

    suspend fun extractZipSafely(zipFile: File, destDir: File): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val destCanonical = destDir.canonicalPath + File.separator
            var extractedCount = 0
            val buffer = ByteArray(64 * 1024)
            ZipInputStream(BufferedInputStream(FileInputStream(zipFile))).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    currentCoroutineContext().ensureActive()
                    val entryName = entry.name
                    if (!entryName.startsWith("__MACOSX/") && !entryName.contains("..")) {
                        val outFile = File(destDir, entryName)
                        val outCanonical = outFile.canonicalPath
                        if (!outCanonical.startsWith(destCanonical)) {
                            throw SecurityException("مسار غير آمن داخل الأرشيف: $entryName")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            BufferedOutputStream(FileOutputStream(outFile), 64 * 1024).use { fos ->
                                while (true) {
                                    val len = zis.read(buffer)
                                    if (len == -1) break
                                    fos.write(buffer, 0, len)
                                }
                            }
                            extractedCount++
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            extractedCount
        }
    }

    suspend fun exportProjectToZip(projectId: String, projectName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = getProjectDir(projectId)
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val safeName = sanitizeFileName(projectName).replace(" ", "_")
                val zipFile = File(exportDir, "${safeName}_backup.zip")
                val buffer = ByteArray(64 * 1024)
                ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                    root.walkTopDown().filter { it.isFile }.forEach { file ->
                        val relPath = file.toRelativeString(root).replace('\\', '/')
                        zos.putNextEntry(ZipEntry(relPath))
                        BufferedInputStream(FileInputStream(file)).use { fis ->
                            while (true) {
                                val read = fis.read(buffer)
                                if (read == -1) break
                                zos.write(buffer, 0, read)
                            }
                        }
                        zos.closeEntry()
                    }
                }
                zipFile
            }
        }

    suspend fun readTextFileSafely(file: File, maxBytes: Long = 1024 * 1024): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!file.exists() || !file.isFile) throw IllegalArgumentException("الملف غير موجود")
                if (file.length() > maxBytes) {
                    throw IllegalStateException("حجم الملف أكبر من 1 ميجابايت — لا يمكن فتحه في محرر النصوص لمنع استهلاك الذاكرة.")
                }
                file.readText(Charsets.UTF_8)
            }
        }

    suspend fun writeTextFile(file: File, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(content, Charsets.UTF_8)
        }
    }

    suspend fun createNewFile(projectId: String, subDir: String, name: String, content: String = ""): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = getProjectDir(projectId)
                val parent = resolveSafe(root, subDir) ?: root
                val file = File(parent, sanitizeFileName(name))
                if (file.exists()) throw IllegalStateException("يوجد ملف بهذا الاسم مسبقاً")
                file.parentFile?.mkdirs()
                file.writeText(content, Charsets.UTF_8)
                file
            }
        }

    suspend fun createNewFolder(projectId: String, subDir: String, name: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = getProjectDir(projectId)
                val parent = resolveSafe(root, subDir) ?: root
                val dir = File(parent, sanitizeFileName(name))
                if (!dir.mkdirs() && !dir.exists()) {
                    throw IllegalStateException("تعذّر إنشاء المجلد")
                }
                dir
            }
        }

    suspend fun deleteItem(projectId: String, relativePath: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val root = getProjectDir(projectId)
                val target = resolveSafe(root, relativePath)
                    ?: throw SecurityException("مسار غير صالح")
                if (target.canonicalPath == root.canonicalPath) {
                    throw IllegalArgumentException("لا يمكن حذف جذر المشروع")
                }
                target.deleteRecursively()
            }
        }

    fun isEditableTextFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf(
            "py", "txt", "json", "env", "md", "html", "htm", "css", "js",
            "yml", "yaml", "toml", "ini", "cfg", "conf", "csv", "log", "sh", "xml", "sql"
        ) || name.equals(".env", ignoreCase = true) || name.equals("requirements.txt", ignoreCase = true)
    }

    fun getFile(projectId: String, relativePath: String): File? {
        return resolveSafe(getProjectDir(projectId), relativePath)
    }

    private fun resolveSafe(root: File, relativePath: String): File? {
        val clean = relativePath.trim().trimStart('/', '\\')
        val candidate = if (clean.isEmpty()) root else File(root, clean)
        val rootCanon = root.canonicalPath
        val candCanon = candidate.canonicalPath
        return if (candCanon == rootCanon || candCanon.startsWith(rootCanon + File.separator)) {
            candidate
        } else null
    }

    private fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
        return cleaned.ifEmpty { "file_${System.currentTimeMillis()}" }
    }

    fun queryFileMeta(uri: Uri): Pair<String, Long> = queryDisplayNameAndSize(uri)

    /**
     * If a ZIP archive extracted into a single wrapper directory (common for GitHub ZIPs),
     * move its contents up into project root so main.py / requirements.txt sit cleanly at top level.
     */
    private fun flattenSingleRootIfNeeded(projectDir: File) {
        runCatching {
            val entries = projectDir.listFiles()?.filter {
                !it.name.endsWith(".zip", ignoreCase = true) &&
                    !it.name.startsWith(".pyhost_") &&
                    it.name != "__MACOSX"
            } ?: return
            if (entries.size == 1 && entries[0].isDirectory) {
                val wrapper = entries[0]
                val children = wrapper.listFiles() ?: return
                children.forEach { child ->
                    val dest = File(projectDir, child.name)
                    if (!dest.exists()) {
                        child.renameTo(dest)
                    }
                }
                if (wrapper.listFiles().isNullOrEmpty()) {
                    wrapper.delete()
                }
            }
        }
    }

    /**
     * Intelligently picks the most likely entry Python script in a project directory.
     */
    fun detectBestEntryFile(projectId: String): String {
        val pyFiles = findPythonEntryFiles(projectId)
        if (pyFiles.isEmpty()) return "main.py"
        if (pyFiles.size == 1) return pyFiles.first()

        val priorityNames = listOf(
            "main.py", "app.py", "bot.py", "server.py", "run.py", "index.py", "start.py", "wsgi.py"
        )
        // First check root-level priority names
        for (name in priorityNames) {
            pyFiles.firstOrNull { it.equals(name, ignoreCase = true) }?.let { return it }
        }
        // Check nested priority names
        for (name in priorityNames) {
            pyFiles.firstOrNull { it.substringAfterLast('/').equals(name, ignoreCase = true) }?.let { return it }
        }
        // Score content of up to 15 candidates for __main__, Flask, TeleBot, HTTPServer
        val root = getProjectDir(projectId)
        val scored = pyFiles.take(15).map { rel ->
            val file = File(root, rel)
            val content = runCatching {
                if (file.length() <= 200_000L) file.readText(Charsets.UTF_8) else ""
            }.getOrDefault("")
            var score = 0
            if (content.contains("__name__") && content.contains("__main__")) score += 10
            if (content.contains("Flask(") || content.contains("ThreadingHTTPServer") || content.contains("HTTPServer(")) score += 8
            if (content.contains("TeleBot(") || content.contains("infinity_polling") || content.contains("ApplicationBuilder")) score += 8
            if (!rel.contains('/')) score += 4
            rel to score
        }
        return scored.maxByOrNull { it.second }?.first ?: pyFiles.first()
    }

    /**
     * Checks whether the detected entry script appears to launch a local web/HTTP server.
     */
    fun detectNeedsWebPort(projectId: String, entryFile: String): Boolean {
        val file = getFile(projectId, entryFile) ?: return false
        if (!file.exists() || file.length() > 300_000L) return false
        val code = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        return code.contains("Flask(") ||
            code.contains("ThreadingHTTPServer") ||
            code.contains("HTTPServer(") ||
            code.contains("app.run(") ||
            code.contains("uvicorn") ||
            code.contains("socketserver")
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "uploaded_file"
        var size = -1L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
        }
        return name to size
    }

    companion object {
        fun builtInTemplates(): List<PythonTemplate> = listOf(
            PythonTemplate(
                id = "flask_web",
                title = "خادم ويب Flask حقيقي",
                subtitle = "تطبيق ويب Flask متكامل مع JSON API ومنفذ معزول تلقائياً",
                entryFile = "app.py",
                localPort = 8080,
                sectionName = "WEB",
                files = mapOf(
                    "app.py" to """
import os
import platform
from flask import Flask, jsonify

app = Flask(__name__)
PROJECT_NAME = os.environ.get("PROJECT_TITLE", "Flask Service")
PORT = int(os.environ.get("PORT", "8080"))

@app.route("/")
def home():
    return f'''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><title>{PROJECT_NAME}</title>
<style>body{{background:#0d1117;color:#e6edf3;font-family:sans-serif;text-align:center;padding:40px}}
.box{{max-width:480px;margin:auto;background:#161b22;border:1px solid #30363d;border-radius:12px;padding:24px}}
code{{background:#0d1117;padding:4px 8px;border-radius:6px;color:#3fb950}}</style></head>
<body><div class="box"><h2>{PROJECT_NAME}</h2>
<p>يعمل على <code>Flask + Python {platform.python_version()}</code></p>
<p>المنفذ المعزول: <code>{PORT}</code></p>
<p><a style="color:#58a6ff" href="/api/health">/api/health</a></p></div></body></html>'''

@app.route("/api/health")
def health():
    return jsonify({
        "status": "ok",
        "project": PROJECT_NAME,
        "port": PORT,
        "python": platform.python_version(),
        "isolated_dir": os.environ.get("PYHOST_PROJECT_DIR", "")
    })

if __name__ == "__main__":
    print(f"[{PROJECT_NAME}] خادم Flask يعمل على http://127.0.0.1:{PORT}")
    app.run(host="127.0.0.1", port=PORT, debug=False, use_reloader=False, threaded=True)
""".trimIndent(),
                    ".env" to "PROJECT_TITLE=Flask API Server\nPORT=8080\n"
                )
            ),
            PythonTemplate(
                id = "http_server",
                title = "خادم HTTP خفيف (Stdlib)",
                subtitle = "يستضيف صفحة HTML وواجهة JSON مباشرة بدون حزم خارجية",
                entryFile = "main.py",
                localPort = 8081,
                sectionName = "WEB",
                files = mapOf(
                    "main.py" to """
import json
import os
import platform
import time
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

HOST = os.environ.get("HOST", "127.0.0.1")
PORT = int(os.environ.get("PORT", "8081"))
START_TIME = time.time()

class PyHostHandler(BaseHTTPRequestHandler):
    def do_GET(self):
        uptime = int(time.time() - START_TIME)
        payload = {
            "status": "online",
            "server": "PyHost VPS Isolated HTTP",
            "python": platform.python_version(),
            "port": PORT,
            "uptime_seconds": uptime,
            "time": datetime.now().isoformat()
        }
        body = json.dumps(payload, ensure_ascii=False, indent=2).encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):
        print(f"[HTTP:{PORT}] {self.address_string()} - {format % args}")

if __name__ == "__main__":
    server = ThreadingHTTPServer((HOST, PORT), PyHostHandler)
    server.timeout = 1.0
    print(f"الخادم يعمل الآن على الرابط: http://{HOST}:{PORT}")
    stop_event = globals().get("pyhost_stop_event")
    try:
        while stop_event is None or not stop_event.is_set():
            server.handle_request()
    finally:
        server.server_close()
        print("تم إغلاق منفذ الخادم بنظافة.")
""".trimIndent(),
                    ".env" to "HOST=127.0.0.1\nPORT=8081\n"
                )
            ),
            PythonTemplate(
                id = "bs4_scraper",
                title = "مستخرج بيانات ويب (BeautifulSoup4)",
                subtitle = "يجلب صفحة ويب حقيقية ويحلل العناوين والروابط عبر bs4 + requests",
                entryFile = "scraper.py",
                localPort = 0,
                sectionName = "AUTOMATION",
                files = mapOf(
                    "scraper.py" to """
import os
import requests
from bs4 import BeautifulSoup

URL = os.environ.get("TARGET_URL", "https://example.com")
print(f"جلب وتحليل الصفحة: {URL}")
resp = requests.get(URL, timeout=15)
resp.raise_for_status()
soup = BeautifulSoup(resp.text, "html.parser")
title = soup.title.string.strip() if soup.title and soup.title.string else "بدون عنوان"
links = [a.get("href") for a in soup.find_all("a", href=True)]
print(f"العنوان: {title}")
print(f"عدد الروابط: {len(links)}")
for link in links[:10]:
    print(f" • {link}")
""".trimIndent(),
                    ".env" to "TARGET_URL=https://example.com\n"
                )
            ),
            PythonTemplate(
                id = "sqlite_worker",
                title = "عامل خلفي مع قاعدة SQLite",
                subtitle = "يعمل بشكل متواصل ويسجّل نبضات التشغيل في قاعدة بيانات معزولة",
                entryFile = "worker.py",
                localPort = 0,
                sectionName = "DATA",
                files = mapOf(
                    "worker.py" to """
import os
import sqlite3
import time
from datetime import datetime

DB_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), "heartbeat.db")
INTERVAL = int(os.environ.get("INTERVAL_SECONDS", "5"))

conn = sqlite3.connect(DB_PATH)
conn.execute('''CREATE TABLE IF NOT EXISTS heartbeats (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    ts TEXT NOT NULL,
    note TEXT NOT NULL
)''')
conn.commit()

print(f"بدأ العامل الخلفي — قاعدة البيانات المعزولة: {os.path.basename(DB_PATH)}")
count = 0
stop_event = globals().get("pyhost_stop_event")
try:
    while stop_event is None or not stop_event.is_set():
        count += 1
        now = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        conn.execute("INSERT INTO heartbeats (ts, note) VALUES (?, ?)", (now, f"نبضة #{count}"))
        conn.commit()
        total = conn.execute("SELECT COUNT(*) FROM heartbeats").fetchone()[0]
        print(f"✓ [{now}] النبضة #{count} | إجمالي السجلات: {total}")
        time.sleep(INTERVAL)
finally:
    conn.close()
    print("تم إغلاق اتصال SQLite بأمان.")
""".trimIndent(),
                    ".env" to "INTERVAL_SECONDS=5\n"
                )
            ),
            PythonTemplate(
                id = "telegram_bot",
                title = "قالب بوت تليجرام (telebot)",
                subtitle = "جاهز لوضع توكن البوت في ملف .env وتشغيله معزولاً",
                entryFile = "bot.py",
                localPort = 0,
                sectionName = "BOTS",
                files = mapOf(
                    "bot.py" to """
import os
import telebot

TOKEN = os.environ.get("BOT_TOKEN", "").strip()
if not TOKEN:
    print("تنبيه: أضف BOT_TOKEN داخل تبويب الإعدادات أو ملف .env ثم أعد التشغيل.")
else:
    bot = telebot.TeleBot(TOKEN)
    @bot.message_handler(commands=["start", "help"])
    def welcome(msg):
        bot.reply_to(msg, "مرحباً! يعمل البوت الآن عبر PyHost VPS 🚀")
    print("جاري تشغيل البوت (Long Polling)...")
    bot.infinity_polling(timeout=20, long_polling_timeout=15)
""".trimIndent(),
                    ".env" to "BOT_TOKEN=\n"
                )
            ),
            PythonTemplate(
                id = "telegram_guard_pro",
                title = "حارس الكروبات العالمي Pro (ZIP جاهز)",
                subtitle = "أوامر للمشرفين والمدير فقط + اشتراك إجباري بقناتك + إذاعات ونشر + IPv4",
                entryFile = "main.py",
                localPort = 0,
                sectionName = "BOTS",
                files = emptyMap()
            ),
            PythonTemplate(
                id = "isolation_probe",
                title = "اختبار العزل بين المشاريع",
                subtitle = "يثبت أن config.py و .env لا تتداخل أبداً عند تشغيل عدة مشاريع معاً",
                entryFile = "main.py",
                localPort = 0,
                sectionName = "GENERAL",
                files = mapOf(
                    "config.py" to "import os\nPROJECT_LABEL = os.environ.get('PROJECT_LABEL', 'IsolatedInstance')\n",
                    "main.py" to """
import os, time
import config

pid = os.environ.get("PYHOST_PROJECT_ID", "?")[:8]
print(f"بدء اختبار العزل للمشروع [{pid}] -> config.PROJECT_LABEL = {config.PROJECT_LABEL}")
stop_event = globals().get("pyhost_stop_event")
i = 0
while stop_event is None or not stop_event.is_set():
    i += 1
    print(f"[{pid}] #{i} | label={config.PROJECT_LABEL} | cwd={os.path.basename(os.getcwd())}")
    time.sleep(4)
""".trimIndent(),
                    ".env" to "PROJECT_LABEL=Node-A\n"
                )
            )
        )
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 0) return "—"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format("%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}
