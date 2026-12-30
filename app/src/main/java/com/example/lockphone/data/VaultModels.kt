package com.example.lockphone.data

data class ProtectedFolder(
    val uriString: String,
    val displayName: String,
    val addedAtMs: Long = System.currentTimeMillis(),
    val totalFiles: Int = 0,
    val encryptedCount: Int = 0,
    val plainCount: Int = 0,
    val totalBytes: Long = 0L,
    val isAccessible: Boolean = true
) {
    val isFullyEncrypted: Boolean
        get() = totalFiles > 0 && plainCount == 0 && encryptedCount == totalFiles

    val isFullyUnlocked: Boolean
        get() = totalFiles > 0 && encryptedCount == 0 && plainCount == totalFiles
}

data class VaultLogEntry(
    val id: String,
    val timestampMs: Long,
    val isEncryptAction: Boolean,
    val titleAr: String,
    val successCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val processedBytes: Long,
    val durationMs: Long,
    val noteAr: String = ""
)

data class VaultSettings(
    val isPasswordSet: Boolean = false,
    val saltBase64: String = "",
    val verifierBase64: String = "",
    val iterations: Int = 120_000,
    val autoLockOnBackground: Boolean = true,
    val hideFileNames: Boolean = true,
    val failedAttempts: Int = 0,
    val lockoutUntilMs: Long = 0L,
    val folders: List<ProtectedFolder> = emptyList(),
    val logs: List<VaultLogEntry> = emptyList()
)

data class OperationProgress(
    val isRunning: Boolean = false,
    val isEncrypting: Boolean = true,
    val currentFileName: String = "",
    val processedFiles: Int = 0,
    val totalFiles: Int = 0,
    val processedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val elapsedMs: Long = 0L
) {
    val fraction: Float
        get() = when {
            totalBytes > 0L -> (processedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            totalFiles > 0 -> (processedFiles.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

enum class LockTab(val route: String, val labelAr: String, val titleAr: String) {
    HOME("home", "التشفير", "خاص تشفير"),
    FOLDERS("folders", "المجلدات", "المجلدات المحمية"),
    SETTINGS("settings", "الإعدادات", "الأمان والسجل")
}

object VaultFormatters {
    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }

    fun formatDuration(ms: Long): String {
        if (ms < 1000L) return "$ms مللي ث"
        val sec = ms / 1000.0
        return if (sec < 60.0) {
            String.format("%.1f ثانية", sec)
        } else {
            val mins = (sec / 60.0).toInt()
            val remSec = (sec % 60.0).toInt()
            "${mins}د ${remSec}ث"
        }
    }

    fun formatSpeed(bytes: Long, durationMs: Long): String {
        if (bytes <= 0L || durationMs <= 0L) return "—"
        val mbPerSec = (bytes / (1024.0 * 1024.0)) / (durationMs / 1000.0)
        return String.format("%.1f MB/s", mbPerSec)
    }

    fun formatTimestamp(ms: Long): String {
        val sdf = java.text.SimpleDateFormat("yyyy/MM/dd HH:mm", java.util.Locale.ENGLISH)
        return sdf.format(java.util.Date(ms))
    }
}
