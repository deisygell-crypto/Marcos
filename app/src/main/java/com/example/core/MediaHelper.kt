package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object MediaHelper {
    private const val MAX_IMAGE_DIMENSION = 1280
    private const val IMAGES_DIR = "generated_images"
    private const val SHARED_DIR = "shared_images"

    suspend fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int = MAX_IMAGE_DIMENSION): Bitmap? =
        withContext(Dispatchers.IO) {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (
                boundsOptions.outWidth / sampleSize > maxDim * 2 ||
                boundsOptions.outHeight / sampleSize > maxDim * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            scaleDownIfNeeded(decoded, maxDim)
        }

    fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int = MAX_IMAGE_DIMENSION): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = maxOf(width, height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    suspend fun saveBitmapInternally(context: Context, bitmap: Bitmap, prefix: String = "ofuq"): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, IMAGES_DIR).apply { if (!exists()) mkdirs() }
            val file = File(dir, "${prefix}_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        }

    suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val safeName = displayName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "ofuq_ai" }
                val fileName = "${safeName}_${System.currentTimeMillis()}.png"
                val contentValues = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/OfuqAI")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                    ?: return@withContext false

                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: return@withContext false

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                true
            } catch (e: Exception) {
                false
            }
        }

    suspend fun shareBitmap(context: Context, bitmap: Bitmap, caption: String) =
        withContext(Dispatchers.IO) {
            val shareDir = File(context.cacheDir, SHARED_DIR).apply { if (!exists()) mkdirs() }
            val file = File(shareDir, "share_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            withContext(Dispatchers.Main) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, caption.ifBlank { "مشاركة الصورة" }))
            }
        }

    fun copyToClipboard(context: Context, text: String, label: String = "Ofuq AI") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareText(context: Context, text: String, title: String = "مشاركة") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    suspend fun saveCodeFileToDownloads(
        context: Context,
        content: String,
        baseName: String,
        extension: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val safeBase = baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_").trim('_').ifBlank { "ofuq_code" }.take(32)
            val safeExt = extension.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "txt" }
            val fileName = "${safeBase}_${System.currentTimeMillis()}.$safeExt"
            val mimeType = when (safeExt) {
                "html", "htm" -> "text/html"
                "py" -> "text/x-python"
                "kt" -> "text/x-kotlin"
                "js" -> "application/javascript"
                "sql" -> "application/sql"
                "cpp" -> "text/x-c++src"
                "dart" -> "application/dart"
                else -> "text/plain"
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/OfuqAI")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext false
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: return@withContext false
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "OfuqAI")
                    .apply { if (!exists()) mkdirs() }
                File(dir, fileName).writeText(content, Charsets.UTF_8)
                true
            }
        } catch (e: Exception) {
            false
        }
    }

    fun clearSavedImagesDir(context: Context) {
        val dir = File(context.filesDir, IMAGES_DIR)
        if (dir.exists()) dir.deleteRecursively()
    }
}
