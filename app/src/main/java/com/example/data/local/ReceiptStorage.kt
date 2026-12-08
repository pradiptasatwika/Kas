package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class ReceiptStorage(private val context: Context) {

    private val receiptsDir: File
        get() = File(context.filesDir, "receipts").apply {
            if (!exists()) mkdirs()
        }

    /**
     * Copies and downscales an image picked via Android Photo Picker into internal storage
     * so the receipt remains readable offline without needing persistent URI permissions.
     */
    suspend fun saveReceiptFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            val maxDimension = 1440
            var sampleSize = 1
            while (
                boundsOptions.outWidth / sampleSize > maxDimension ||
                boundsOptions.outHeight / sampleSize > maxDimension
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext null

            val outFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            bitmap.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteReceipt(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        try {
            val file = File(path)
            if (file.exists() && file.parentFile?.absolutePath == receiptsDir.absolutePath) {
                file.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup error
        }
    }

    suspend fun clearAllReceipts() = withContext(Dispatchers.IO) {
        try {
            receiptsDir.listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {
            // Ignore
        }
    }
}
