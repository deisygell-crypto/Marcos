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

    suspend fun saveInternalAudio(
        context: Context,
        clipId: String,
        audioBytes: ByteArray,
        fileExtension: String = "mp3"
    ): Pair<File, Int> = withContext(Dispatchers.IO) {
        val ext = fileExtension.trimStart('.').lowercase().ifBlank { "mp3" }
        val target = File(clipsDir(context), "soundegypt_$clipId.$ext")
        target.writeBytes(audioBytes)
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

    fun buildSuggestedFileName(
        dialect: ArabDialect,
        category: VoiceCategory,
        extension: String = "mp3"
    ): String {
        val ext = extension.trimStart('.').lowercase().ifBlank { "mp3" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "soundegypt_${dialect.id}_${category.id}_$stamp.$ext"
    }

    fun extensionForMime(mimeType: String, filePath: String = ""): String {
        return when {
            mimeType.contains("wav", ignoreCase = true) || filePath.endsWith(".wav", ignoreCase = true) -> "wav"
            else -> "mp3"
        }
    }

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

    suspend fun saveAudioToTreeFolder(
        context: Context,
        treeUri: Uri,
        sourceFile: File,
        desiredFileName: String,
        mimeType: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                throw IllegalStateException("ملف الصوت غير موجود أو فارغ")
            }

            val ext = extensionForMime(mimeType, sourceFile.name)
            val cleanName = desiredFileName
                .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                .let { if (it.endsWith(".$ext", ignoreCase = true)) it else "$it.$ext" }

            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)

            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                mimeType,
                cleanName
            ) ?: throw IllegalStateException("تعذّر إنشاء الملف الصوتي داخل المجلد. أعد اختيار المجلد.")

            context.contentResolver.openOutputStream(createdUri, "wt")?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("تعذّر فتح مسار الكتابة في المجلد")

            createdUri
        }
    }

    suspend fun saveAudioToDocumentUri(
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

    fun sendAudioToTelegram(
        context: Context,
        file: File,
        mimeType: String = "audio/mpeg",
        caption: String = ""
    ): Boolean {
        if (!file.exists()) return false
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "audio/*" }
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

        val chooser = Intent.createChooser(baseIntent, "إرسال الصوت إلى تليجرام").apply {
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
