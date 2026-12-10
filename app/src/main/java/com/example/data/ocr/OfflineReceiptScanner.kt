package com.example.data.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import com.example.data.local.CategoryEntity
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 100% offline on-device OCR engine powered by bundled Google ML Kit Text Recognition v2.
 *
 * Features for real-world receipt & handwriting accuracy:
 * 1. EXIF-aware high-resolution decoding (up to 2048px) so small receipt digits remain sharp.
 * 2. Spatial bounding-box extraction to preserve left-label / right-price columns.
 * 3. Adaptive auto-level grayscale contrast boost for faded thermal paper & light handwriting.
 */
class OfflineReceiptScanner(private val context: Context) {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun scanFromUri(
        uri: Uri,
        inCategories: List<CategoryEntity>,
        outCategories: List<CategoryEntity>,
        forceHighContrast: Boolean = false
    ): ParsedReceiptResult = withContext(Dispatchers.Default) {
        val uprightBitmap = decodeUprightBitmapFromUri(uri)
            ?: throw IllegalStateException("Gagal memuat gambar nota. Coba ambil foto ulang.")

        try {
            if (forceHighContrast) {
                val enhanced = createHighContrastReceiptBitmap(uprightBitmap)
                try {
                    val lines = recognizeLines(enhanced)
                    ReceiptOcrParser.parseSpatialLines(
                        spatialLines = lines,
                        inCategories = inCategories,
                        outCategories = outCategories,
                        usedHighContrastPass = true
                    )
                } finally {
                    if (enhanced !== uprightBitmap) enhanced.recycle()
                }
            } else {
                // Pass 1: Fast native ML Kit recognition on crisp original photo
                val pass1Lines = recognizeLines(uprightBitmap)
                val pass1Result = ReceiptOcrParser.parseSpatialLines(
                    spatialLines = pass1Lines,
                    inCategories = inCategories,
                    outCategories = outCategories,
                    usedHighContrastPass = false
                )

                // Smart rescue pass: if thermal receipt/handwriting is faded and no amount was found,
                // automatically run adaptive high-contrast grayscale pass and pick the stronger result.
                if (pass1Result.detectedAmount == null || pass1Result.visualLines.size < 2) {
                    val enhanced = createHighContrastReceiptBitmap(uprightBitmap)
                    try {
                        val pass2Lines = recognizeLines(enhanced)
                        val pass2Result = ReceiptOcrParser.parseSpatialLines(
                            spatialLines = pass2Lines,
                            inCategories = inCategories,
                            outCategories = outCategories,
                            usedHighContrastPass = true
                        )
                        pickBetterResult(pass1Result, pass2Result)
                    } finally {
                        if (enhanced !== uprightBitmap) enhanced.recycle()
                    }
                } else {
                    pass1Result
                }
            }
        } finally {
            uprightBitmap.recycle()
        }
    }

    suspend fun scanFromFile(
        file: File,
        inCategories: List<CategoryEntity>,
        outCategories: List<CategoryEntity>,
        forceHighContrast: Boolean = false
    ): ParsedReceiptResult = scanFromUri(
        uri = Uri.fromFile(file),
        inCategories = inCategories,
        outCategories = outCategories,
        forceHighContrast = forceHighContrast
    )

    private fun pickBetterResult(
        primary: ParsedReceiptResult,
        enhanced: ParsedReceiptResult
    ): ParsedReceiptResult {
        val primaryHasAmount = primary.detectedAmount != null && primary.detectedAmount > 0L
        val enhancedHasAmount = enhanced.detectedAmount != null && enhanced.detectedAmount > 0L
        return when {
            enhancedHasAmount && !primaryHasAmount -> enhanced
            primaryHasAmount && !enhancedHasAmount -> primary
            enhanced.visualLines.size > primary.visualLines.size + 1 -> enhanced
            else -> primary
        }
    }

    private suspend fun recognizeLines(bitmap: Bitmap): List<OcrTextLine> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val visionText = suspendCancellableCoroutine<Text> { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) continuation.resume(result)
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
        }

        val extracted = mutableListOf<OcrTextLine>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox
                extracted.add(
                    OcrTextLine(
                        text = line.text,
                        left = box?.left ?: 0,
                        top = box?.top ?: 0,
                        right = box?.right ?: 0,
                        bottom = box?.bottom ?: 0
                    )
                )
            }
        }
        return extracted
    }

    private fun decodeUprightBitmapFromUri(uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val rotationDegrees = try {
            resolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val maxDim = 2048
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        if (rotationDegrees == 0f) return decoded

        val matrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    /**
     * Adaptive grayscale contrast stretching designed specifically for faint thermal receipts
     * and pencil/pen handwriting on off-white or shadowed paper.
     */
    private fun createHighContrastReceiptBitmap(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val gray = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(gray)

        val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(grayMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        // Sub-sampled luminance histogram to find 4th and 94th percentiles (auto-levels)
        val histogram = IntArray(256)
        val step = ((width * height) / 60_000).coerceAtLeast(1)
        val pixels = IntArray(width * height)
        gray.getPixels(pixels, 0, width, 0, 0, width, height)

        var sampledCount = 0
        var i = 0
        while (i < pixels.size) {
            val lum = Color.red(pixels[i])
            histogram[lum]++
            sampledCount++
            i += step
        }

        val lowTarget = (sampledCount * 0.04f).toInt()
        val highTarget = (sampledCount * 0.94f).toInt()
        var acc = 0
        var blackPoint = 25
        var whitePoint = 230
        for (v in 0..255) {
            acc += histogram[v]
            if (acc >= lowTarget) {
                blackPoint = v
                break
            }
        }
        acc = 0
        for (v in 0..255) {
            acc += histogram[v]
            if (acc >= highTarget) {
                whitePoint = v
                break
            }
        }

        val range = (whitePoint - blackPoint).coerceAtLeast(32).toFloat()
        val lut = IntArray(256) { v ->
            val normalized = ((v - blackPoint) / range).coerceIn(0f, 1f)
            // Gentle S-curve contrast boost: darkens ink while keeping paper crisp white
            val boosted = if (normalized < 0.5f) {
                2f * normalized * normalized
            } else {
                1f - 2f * (1f - normalized) * (1f - normalized)
            }
            (boosted * 255f).toInt().coerceIn(0, 255)
        }

        for (idx in pixels.indices) {
            val mapped = lut[Color.red(pixels[idx])]
            pixels[idx] = (0xFF shl 24) or (mapped shl 16) or (mapped shl 8) or mapped
        }
        gray.setPixels(pixels, 0, width, 0, 0, width, height)
        return gray
    }

    fun close() {
        try {
            recognizer.close()
        } catch (_: Exception) {
            // Ignore close errors
        }
    }
}
