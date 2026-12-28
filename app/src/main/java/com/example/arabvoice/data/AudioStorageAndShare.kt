package com.example.arabvoice.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AudioStorageAndShare {

    private val TELEGRAM_PACKAGES = listOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram"
    )

    fun clipsDir(context: Context): File {
        val dir = File(context.filesDir, "voice_clips")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun saveInternalMp3(
        context: Context,
        clipId: String,
        mp3Bytes: ByteArray
    ): Pair<File, Int> = withContext(Dispatchers.IO) {
        val target = File(clipsDir(context), "arabvoice_$clipId.mp3")
        target.writeBytes(mp3Bytes)
        val durationMs = readAudioDurationMs(target)
        target to durationMs
    }

    fun readAudioDurationMs(file: File): Int {
        if (!file.exists()) return 0
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull() ?: 0
        } catch (_: Exception) {
            0
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun buildSuggestedFileName(dialect: ArabDialect, category: VoiceCategory): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "notq_${dialect.id}_${category.id}_$stamp.mp3"
    }

    /**
     * Resolves a human-friendly Arabic/readable folder label from a persisted SAF tree URI.
     */
    fun resolveFolderDisplayName(treeUri: Uri): String {
        return runCatching {
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            when {
                docId.startsWith("primary:") -> {
                    val rel = docId.removePrefix("primary:").trim('/')
                    if (rel.isBlank()) "التخزين الداخلي" else rel
                }
                docId.contains(':') -> {
                    val rel = docId.substringAfter(':').trim('/')
                    if (rel.isBlank()) "مجلد خارجي" else rel
                }
                else -> docId
            }
        }.getOrDefault("المجلد المختار")
    }

    /**
     * Saves an MP3 file directly inside a user-selected SAF folder (OpenDocumentTree) with zero broad storage permissions.
     */
    suspend fun saveMp3ToTreeFolder(
        context: Context,
        treeUri: Uri,
        sourceFile: File,
        desiredFileName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                throw IllegalStateException("ملف الصوت غير موجود أو فارغ")
            }

            val cleanName = desiredFileName
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .let { if (it.endsWith(".mp3", ignoreCase = true)) it else "$it.mp3" }

            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)

            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                "audio/mpeg",
                cleanName
            ) ?: throw IllegalStateException("تعذّر إنشاء ملف MP3 داخل المجلد. أعد اختيار المجلد.")

            context.contentResolver.openOutputStream(createdUri, "wt")?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: throw IllegalStateException("تعذّر فتح مسار الكتابة في المجلد")

            createdUri
        }
    }

    /**
     * Fallback writer for CreateDocument("audio/mpeg").
     */
    suspend fun saveMp3ToDocumentUri(
        context: Context,
        destinationUri: Uri,
        sourceFile: File
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                throw IllegalStateException("ملف الصوت غير موجود")
            }
            context.contentResolver.openOutputStream(destinationUri, "wt")?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("تعذّر حفظ الملف في المكان المحدد")
            Unit
        }
    }

    /**
     * Launches Telegram directly with the generated MP3 attached, or falls back to system share sheet.
     */
    fun sendMp3ToTelegram(context: Context, file: File, caption: String = ""): Boolean {
        if (!file.exists()) return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/mpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, caption.take(200))
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val pm = context.packageManager
        val installedTelegram = TELEGRAM_PACKAGES.firstOrNull { pkg ->
            runCatching {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                true
            }.recoverCatching {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }

        if (installedTelegram != null) {
            val tgIntent = Intent(baseIntent).apply { setPackage(installedTelegram) }
            val launched = runCatching {
                context.startActivity(tgIntent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }

        // Fallback safely to chooser if Telegram isn't installed or rejects direct launch
        val chooser = Intent.createChooser(baseIntent, "إرسال الصوت MP3 إلى تليجرام").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun formatDuration(ms: Int): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format(Locale.US, "%d:%02d", min, sec)
    }

    fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }
}
