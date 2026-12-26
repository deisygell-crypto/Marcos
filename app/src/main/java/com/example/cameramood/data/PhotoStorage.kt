package com.example.cameramood.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.example.cameramood.model.CapturedPhoto
import com.example.cameramood.model.ExifMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoStorage(private val context: Context) {
    private val capturesDir = File(context.filesDir, "captures").apply { mkdirs() }
    private val shareDir = File(context.cacheDir, "photos").apply { mkdirs() }

    fun createTempCaptureFile(): File =
        File(capturesDir, "RAW_${System.currentTimeMillis()}.jpg")

    suspend fun loadRecentCaptures(): List<CapturedPhoto> = withContext(Dispatchers.IO) {
        capturesDir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".jpg") || it.name.endsWith(".jpeg")) && it.name.startsWith("CM_") }
            ?.sortedByDescending { it.lastModified() }
            ?.take(60)
            ?.map { file ->
                val uri = Uri.fromFile(file)
                CapturedPhoto(
                    id = file.name,
                    uri = uri,
                    filePath = file.absolutePath,
                    timestampMs = file.lastModified(),
                    exif = readExif(file)
                )
            }
            .orEmpty()
    }

    suspend fun saveBitmapToAppAndGallery(
        bitmap: Bitmap,
        exifHint: ExifMetadata,
        saveToGallery: Boolean = true
    ): CapturedPhoto = withContext(Dispatchers.IO) {
        val ts = System.currentTimeMillis()
        val fileName = "CM_${SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(ts))}.jpg"
        val appFile = File(capturesDir, fileName)
        FileOutputStream(appFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        writeExifMetadata(appFile, exifHint)

        val publicUri: Uri = if (saveToGallery) {
            runCatching { exportToMediaStore(appFile, fileName) }.getOrNull() ?: Uri.fromFile(appFile)
        } else {
            Uri.fromFile(appFile)
        }

        val finalExif = exifHint.copy(
            width = bitmap.width,
            height = bitmap.height,
            dateText = exifHint.dateText.ifBlank {
                SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(Date(ts))
            }
        )
        CapturedPhoto(
            id = fileName,
            uri = publicUri,
            filePath = appFile.absolutePath,
            timestampMs = ts,
            exif = finalExif
        )
    }

    private fun exportToMediaStore(sourceFile: File, displayName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/CameraMood")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        return uri
    }

    suspend fun importBitmapFromUri(uri: Uri, maxDim: Int = 2048): Pair<Bitmap, ExifMetadata>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                } ?: return@runCatching null

                val orientation = context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL

                val oriented = rotateBitmapByExif(raw, orientation)
                val exif = context.contentResolver.openInputStream(uri)?.use {
                    parseExifInterface(ExifInterface(it), oriented.width, oriented.height)
                } ?: ExifMetadata(width = oriented.width, height = oriented.height)
                oriented to exif
            }.getOrNull()
        }

    suspend fun loadBitmapFromFile(file: File, maxDim: Int = 2200, mirrorHorizontal: Boolean = false): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return@runCatching null
                val orientation = runCatching {
                    ExifInterface(file.absolutePath).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                rotateBitmapByExif(raw, orientation, mirrorHorizontal)
            }.getOrNull()
        }

    fun readExif(file: File): ExifMetadata = runCatching {
        val e = ExifInterface(file.absolutePath)
        val w = e.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
        val h = e.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
        parseExifInterface(e, w, h)
    }.getOrDefault(ExifMetadata(dateText = SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(Date(file.lastModified()))))

    private fun parseExifInterface(e: ExifInterface, w: Int, h: Int): ExifMetadata {
        val iso = e.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)?.let { "ISO $it" } ?: "ISO 100"
        val expSec = e.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0)
        val shutter = when {
            expSec <= 0.0 -> "1/120s"
            expSec >= 1.0 -> "%.1fs".format(Locale.US, expSec)
            else -> "1/${(1.0 / expSec).toInt().coerceAtLeast(1)}s"
        }
        val fNum = e.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0)
        val aperture = if (fNum > 0.0) "f/%.1f".format(Locale.US, fNum) else "f/1.6"
        val focal35 = e.getAttributeInt(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0)
        val focal = if (focal35 > 0) "${focal35}mm" else "24mm"
        val model = e.getAttribute(ExifInterface.TAG_MODEL)?.takeIf { it.isNotBlank() } ?: "Camera Mood"
        val date = e.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
            ?.replace(":", ".")?.take(16)
            ?: SimpleDateFormat("yyyy.MM.dd  HH:mm", Locale.US).format(Date())
        return ExifMetadata(
            model = model,
            focalLengthMm = focal,
            aperture = aperture,
            shutterSpeed = shutter,
            iso = iso,
            dateText = date,
            width = w,
            height = h
        )
    }

    private fun writeExifMetadata(file: File, meta: ExifMetadata) {
        runCatching {
            val e = ExifInterface(file.absolutePath)
            e.setAttribute(ExifInterface.TAG_MODEL, meta.model)
            e.setAttribute(ExifInterface.TAG_SOFTWARE, "Camera Mood 1.0")
            meta.iso.filter(Char::isDigit).takeIf { it.isNotEmpty() }?.let {
                e.setAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, it)
            }
            meta.aperture.removePrefix("f/").toDoubleOrNull()?.let {
                e.setAttribute(ExifInterface.TAG_F_NUMBER, "%.2f".format(Locale.US, it))
            }
            meta.focalLengthMm.filter(Char::isDigit).takeIf { it.isNotEmpty() }?.let {
                e.setAttribute(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, it)
            }
            e.saveAttributes()
        }
    }

    suspend fun deleteCapture(photo: CapturedPhoto) = withContext(Dispatchers.IO) {
        photo.filePath?.let { runCatching { File(it).delete() } }
    }

    suspend fun buildShareIntent(bitmap: Bitmap, name: String): Intent = withContext(Dispatchers.IO) {
        val file = File(shareDir, "$name.jpg")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = maxOf(width, height)
        while (largest / sample > maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun rotateBitmapByExif(src: Bitmap, orientation: Int, mirrorH: Boolean = false): Bitmap {
        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
        }
        if (mirrorH) {
            m.postScale(-1f, 1f)
        }
        if (m.isIdentity) return src
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        if (rotated !== src) src.recycle()
        return rotated
    }
}
