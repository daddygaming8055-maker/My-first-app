package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.DrawableRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class StoredScreenshotFiles(
    val fullImageFile: File,
    val thumbnailFile: File,
)

class ImageStorageHelper(private val context: Context) {

    private val screenshotsDir: File
        get() = File(context.filesDir, "screenshots").apply { mkdirs() }

    private val thumbnailsDir: File
        get() = File(context.filesDir, "thumbs").apply { mkdirs() }

    suspend fun saveFromUri(uri: Uri): StoredScreenshotFiles = withContext(Dispatchers.IO) {
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: throw IllegalStateException("Could not read the selected image.")
        saveBitmapPair(rawBitmap)
    }

    suspend fun saveFromDrawable(@DrawableRes resId: Int): StoredScreenshotFiles =
        withContext(Dispatchers.IO) {
            val rawBitmap = BitmapFactory.decodeResource(context.resources, resId)
                ?: throw IllegalStateException("Could not load sample screenshot.")
            saveBitmapPair(rawBitmap)
        }

    fun deleteFiles(imagePath: String, thumbnailPath: String) {
        runCatching { File(imagePath).takeIf { it.exists() }?.delete() }
        runCatching { File(thumbnailPath).takeIf { it.exists() }?.delete() }
    }

    private fun saveBitmapPair(source: Bitmap): StoredScreenshotFiles {
        val id = UUID.randomUUID().toString()
        val fullFile = File(screenshotsDir, "snap_$id.jpg")
        val thumbFile = File(thumbnailsDir, "thumb_$id.jpg")

        val fullScaled = scaleDownIfNeeded(source, maxDimension = 1440)
        FileOutputStream(fullFile).use { out ->
            fullScaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }

        val thumbScaled = scaleDownIfNeeded(source, maxDimension = 420)
        FileOutputStream(thumbFile).use { out ->
            thumbScaled.compress(Bitmap.CompressFormat.JPEG, 76, out)
        }

        if (fullScaled !== source) fullScaled.recycle()
        if (thumbScaled !== source && thumbScaled !== fullScaled) thumbScaled.recycle()

        return StoredScreenshotFiles(fullImageFile = fullFile, thumbnailFile = thumbFile)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = maxOf(width, height)
        if (largest <= maxDimension) return bitmap

        val ratio = maxDimension.toFloat() / largest.toFloat()
        val targetWidth = (width * ratio).toInt().coerceAtLeast(1)
        val targetHeight = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
