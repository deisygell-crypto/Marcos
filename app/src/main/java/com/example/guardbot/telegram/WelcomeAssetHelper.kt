package com.example.guardbot.telegram

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WelcomeAssetHelper {
    suspend fun getWelcomePhotoFile(context: Context, customUri: String?): File? =
        withContext(Dispatchers.IO) {
            if (!customUri.isNullOrBlank()) {
                val custom = copyUriToCache(context, customUri)
                if (custom != null && custom.exists() && custom.length() > 0) {
                    return@withContext custom
                }
            }
            getDefaultBannerFile(context)
        }

    fun getDefaultBannerFile(context: Context): File? {
        val outFile = File(context.cacheDir, "guard_welcome_banner.jpg")
        if (outFile.exists() && outFile.length() > 10_000L) return outFile
        return runCatching {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_welcome_banner)
                ?: return null
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            bmp.recycle()
            outFile
        }.getOrNull()
    }

    private fun copyUriToCache(context: Context, uriString: String): File? = runCatching {
        val uri = Uri.parse(uriString)
        val outFile = File(context.cacheDir, "custom_welcome_${uriString.hashCode()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output ->
                input.copyTo(output)
            }
        }
        outFile
    }.getOrNull()
}
