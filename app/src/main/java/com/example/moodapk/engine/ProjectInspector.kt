package com.example.moodapk.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.moodapk.model.ProjectFileEntry
import com.example.moodapk.model.ProjectInspectionResult
import com.example.moodapk.model.ProjectLanguage
import com.example.moodapk.model.StarterTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

/**
 * Safely inspects user-selected ZIP archives (Zip Slip + Zip Bomb guarded),
 * skips build artifacts/caches, auto-detects project language, and surfaces pre-build warnings.
 */
object ProjectInspector {
    private const val MAX_TOTAL_BYTES = 45L * 1024L * 1024L
    private const val MAX_SINGLE_FILE_BYTES = 10L * 1024L * 1024L
    private const val MAX_ENTRIES = 350

    private val IGNORED_SEGMENTS = setOf(
        ".git", "__MACOSX", "node_modules", "build", ".gradle",
        ".dart_tool", "__pycache__", "venv", ".venv", ".buildozer", "bin", ".idea", "dist"
    )

    private val BINARY_EXTENSIONS = setOf(
        "png", "jpg", "jpeg", "webp", "gif", "ico", "bmp", "svgz",
        "ttf", "otf", "woff", "woff2", "mp3", "ogg", "wav", "m4a",
        "mp4", "webm", "pdf", "jar", "aar", "so", "zip", "keystore", "jks"
    )

    suspend fun inspectZip(context: Context, uri: Uri): Result<ProjectInspectionResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val displayName = queryDisplayName(context, uri) ?: "project.zip"
                val rawEntries = mutableListOf<Pair<String, ByteArray>>()
                var totalBytes = 0L
                var skipped = 0

                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ZipInputStream(stream).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            if (entry.isDirectory) {
                                zis.closeEntry()
                                continue
                            }
                            val safePath = sanitizeZipPath(entry.name)
                            if (safePath == null) {
                                skipped++
                                zis.closeEntry()
                                continue
                            }
                            val segments = safePath.split("/")
                            if (segments.any { it in IGNORED_SEGMENTS } || segments.last().startsWith("._")) {
                                skipped++
                                zis.closeEntry()
                                continue
                            }
                            if (rawEntries.size >= MAX_ENTRIES) {
                                skipped++
                                zis.closeEntry()
                                continue
                            }

                            val out = ByteArrayOutputStream()
                            val buffer = ByteArray(16 * 1024)
                            var entrySize = 0L
                            var tooLarge = false
                            while (true) {
                                val read = zis.read(buffer)
                                if (read <= 0) break
                                entrySize += read
                                if (entrySize > MAX_SINGLE_FILE_BYTES || totalBytes + entrySize > MAX_TOTAL_BYTES) {
                                    tooLarge = true
                                    break
                                }
                                out.write(buffer, 0, read)
                            }
                            zis.closeEntry()

                            if (tooLarge) {
                                skipped++
                                continue
                            }
                            totalBytes += entrySize
                            rawEntries.add(safePath to out.toByteArray())
                        }
                    }
                } ?: error("تعذر قراءة ملف ZIP المختار")

                if (rawEntries.isEmpty()) {
                    error("ملف ZIP فارغ أو يحتوي فقط على ملفات مؤقتة مستبعدة")
                }

                // Strip single top-level wrapper folder (common in GitHub archives)
                val normalized = stripCommonRootFolder(rawEntries).map { (path, bytes) ->
                    val ext = path.substringAfterLast('.', "").lowercase()
                    ProjectFileEntry(path = path, bytes = bytes, isBinary = ext in BINARY_EXTENSIONS)
                }

                analyzeEntries(displayName, normalized, totalBytes, skipped)
            }
        }

    fun loadStarterTemplate(template: StarterTemplate): ProjectInspectionResult {
        val files = when (template) {
            StarterTemplate.WEB_APP -> listOf(
                ProjectFileEntry(
                    path = "index.html",
                    bytes = """
<!DOCTYPE html>
<html lang="ar" dir="rtl">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>تطبيقي الأول</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <main class="card">
    <div class="badge">Mood APK • HTML5</div>
    <h1>مرحباً بك في تطبيقك الجديد!</h1>
    <p>تم تحويل هذا المشروع إلى APK حقيقي تلقائياً عبر GitHub Actions.</p>
    <div class="counter" id="count">0</div>
    <button id="btn">اضغط للتجربة</button>
  </main>
  <script src="app.js"></script>
</body>
</html>
""".trimIndent().toByteArray()
                ),
                ProjectFileEntry(
                    path = "style.css",
                    bytes = """
* { box-sizing: border-box; font-family: system-ui, -apple-system, sans-serif; }
body { margin: 0; min-height: 100vh; display: flex; align-items: center; justify-content: center; background: #080C15; color: #F8FAFC; padding: 20px; }
.card { width: 100%; max-width: 380px; background: #111726; border: 1px solid #232F4B; border-radius: 24px; padding: 28px; text-align: center; }
.badge { display: inline-block; padding: 6px 14px; border-radius: 999px; background: rgba(16,185,129,0.16); color: #10B981; font-weight: 700; font-size: 12px; margin-bottom: 12px; }
h1 { margin: 0 0 8px; font-size: 22px; }
p { color: #94A3B8; font-size: 14px; line-height: 1.6; }
.counter { font-size: 48px; font-weight: 800; color: #38BDF8; margin: 18px 0; }
button { width: 100%; padding: 14px; border: 0; border-radius: 14px; background: #10B981; color: #080C15; font-size: 16px; font-weight: 700; }
button:active { transform: scale(0.98); }
""".trimIndent().toByteArray()
                ),
                ProjectFileEntry(
                    path = "app.js",
                    bytes = """
let c = 0;
const countEl = document.getElementById('count');
document.getElementById('btn').addEventListener('click', () => {
  c += 1;
  countEl.textContent = c;
});
""".trimIndent().toByteArray()
                )
            )

            StarterTemplate.PYTHON_KIVY -> listOf(
                ProjectFileEntry(
                    path = "main.py",
                    bytes = """
from kivy.app import App
from kivy.uix.boxlayout import BoxLayout
from kivy.uix.button import Button
from kivy.uix.label import Label
from kivy.core.window import Window

Window.clearcolor = (0.03, 0.05, 0.08, 1)


class MoodPythonApp(App):
    def build(self):
        self.count = 0
        layout = BoxLayout(orientation="vertical", padding=40, spacing=24)
        self.title_label = Label(
            text="Mood APK - Python Kivy",
            font_size="24sp",
            bold=True,
            color=(0.06, 0.73, 0.51, 1),
        )
        self.counter_label = Label(
            text="Count: 0",
            font_size="40sp",
            color=(0.22, 0.74, 0.97, 1),
        )
        btn = Button(
            text="Tap Me!",
            font_size="20sp",
            size_hint=(1, 0.3),
            background_normal="",
            background_color=(0.06, 0.73, 0.51, 1),
            color=(0.03, 0.05, 0.08, 1),
        )
        btn.bind(on_press=self.on_tap)
        layout.add_widget(self.title_label)
        layout.add_widget(self.counter_label)
        layout.add_widget(btn)
        return layout

    def on_tap(self, _instance):
        self.count += 1
        self.counter_label.text = f"Count: {self.count}"


if __name__ == "__main__":
    MoodPythonApp().run()
""".trimIndent().toByteArray()
                ),
                ProjectFileEntry(
                    path = "requirements.txt",
                    bytes = "kivy==2.3.0\n".toByteArray()
                )
            )
        }
        val total = files.sumOf { it.bytes.size.toLong() }
        return analyzeEntries(template.titleAr, files, total, 0)
    }

    private fun analyzeEntries(
        sourceLabel: String,
        files: List<ProjectFileEntry>,
        totalBytes: Long,
        skipped: Int
    ): ProjectInspectionResult {
        val paths = files.map { it.path.lowercase() }.toSet()
        val warnings = mutableListOf<String>()

        fun readText(targetLower: String): String =
            files.firstOrNull { it.path.equals(targetLower, ignoreCase = true) && !it.isBinary }
                ?.bytes?.toString(Charsets.UTF_8).orEmpty()

        val pubspec = readText("pubspec.yaml")
        val packageJson = readText("package.json")
        val mainPy = readText("main.py")
        val reqTxt = readText("requirements.txt")
        val hasGradle = paths.any {
            it == "build.gradle" || it == "build.gradle.kts" ||
                it == "app/build.gradle" || it == "app/build.gradle.kts"
        }
        val hasBuildozer = "buildozer.spec" in paths
        val hasPy = paths.any { it.endsWith(".py") }
        val isExpo = packageJson.contains("\"expo\"")
        val isRn = packageJson.contains("\"react-native\"") || isExpo
        val hasBuildScript = packageJson.contains("\"build\"")

        val webSubdir = when {
            "index.html" in paths -> ""
            "www/index.html" in paths -> "www"
            "public/index.html" in paths -> "public"
            "dist/index.html" in paths -> "dist"
            else -> ""
        }
        val hasIndexHtml = paths.any { it.endsWith("index.html") }

        val detected = when {
            hasGradle && !isRn -> ProjectLanguage.ANDROID_NATIVE
            pubspec.isNotBlank() -> ProjectLanguage.FLUTTER
            isRn -> ProjectLanguage.REACT_NATIVE
            hasBuildozer || (hasPy && (mainPy.contains("kivy") || reqTxt.contains("kivy", true))) ->
                ProjectLanguage.PYTHON_KIVY
            hasPy && (mainPy.contains("flet") || reqTxt.contains("flet", true)) ->
                ProjectLanguage.PYTHON_FLET
            hasIndexHtml || (packageJson.isNotBlank() && hasBuildScript) ->
                ProjectLanguage.WEB_HTML
            hasPy -> ProjectLanguage.PYTHON_KIVY
            else -> ProjectLanguage.WEB_HTML
        }

        // Pre-build honest health checks
        val detectedReqs = if (reqTxt.isNotBlank()) {
            reqTxt.lines()
                .map { it.trim().substringBefore("#").trim() }
                .filter { it.isNotEmpty() }
                .map { it.substringBefore("==").substringBefore(">=").substringBefore("<=").trim() }
                .distinct()
        } else emptyList()

        when (detected) {
            ProjectLanguage.PYTHON_KIVY -> {
                if ("main.py" !in paths) {
                    warnings.add("لم يُعثر على ملف main.py في جذر المشروع — يحتاجه Buildozer لتشغيل التطبيق.")
                }
                if (reqTxt.isBlank() && !hasBuildozer) {
                    warnings.add("لا يوجد requirements.txt — سيتم إضافة python3,kivy تلقائياً في buildozer.spec.")
                }
                if (mainPy.contains("tkinter") || mainPy.contains("PyQt")) {
                    warnings.add("تنبيه: tkinter وPyQt لا يعملان على Android — استخدم Kivy أو Flet لواجهة الهاتف.")
                }
            }
            ProjectLanguage.PYTHON_FLET -> {
                if ("main.py" !in paths) {
                    warnings.add("لم يُعثر على ملف main.py — تأكد من وجود نقطة التشغيل الأساسية.")
                }
            }
            ProjectLanguage.WEB_HTML -> {
                if (!hasIndexHtml && !hasBuildScript) {
                    warnings.add("لم يُعثر على ملف index.html — تأكد أن صفحة البداية موجودة.")
                }
            }
            ProjectLanguage.FLUTTER -> {
                if ("lib/main.dart" !in paths) {
                    warnings.add("لم يُعثر على lib/main.dart داخل مشروع Flutter.")
                }
            }
            ProjectLanguage.REACT_NATIVE -> {
                if (isExpo) {
                    warnings.add("تم اكتشاف مشروع Expo — سيشغّل البناء expo prebuild تلقائياً قبل Gradle.")
                }
            }
            ProjectLanguage.ANDROID_NATIVE -> {
                if ("gradlew" !in paths) {
                    warnings.add("لم يُعثر على ملف gradlew — سيستخدم سيرفر GitHub نسخة Gradle المثبّتة.")
                }
            }
        }

        if (skipped > 0) {
            warnings.add("تم تخطي $skipped ملف/مجلد مؤقت أو كبير لتسريع الرفع إلى GitHub.")
        }

        return ProjectInspectionResult(
            sourceLabel = sourceLabel,
            detectedLanguage = detected,
            files = files,
            totalBytes = totalBytes,
            skippedCount = skipped,
            warningsAr = warnings,
            webEntrySubdir = webSubdir,
            isExpo = isExpo,
            hasBuildScript = hasBuildScript,
            detectedRequirements = detectedReqs
        )
    }

    private fun sanitizeZipPath(raw: String): String? {
        val cleaned = raw.replace('\\', '/').trim().removePrefix("/")
        if (cleaned.isEmpty() || cleaned.contains('\u0000')) return null
        val parts = cleaned.split("/")
        if (parts.any { it.isEmpty() || it == "." || it == ".." }) return null
        return parts.joinToString("/")
    }

    private fun stripCommonRootFolder(entries: List<Pair<String, ByteArray>>): List<Pair<String, ByteArray>> {
        if (entries.isEmpty()) return entries
        val firstSegments = entries.map { it.first.substringBefore('/', "") }.toSet()
        if (firstSegments.size == 1 && entries.all { it.first.contains('/') }) {
            val prefix = firstSegments.first() + "/"
            return entries.map { (path, bytes) -> path.removePrefix(prefix) to bytes }
        }
        return entries
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
