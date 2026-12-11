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
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 100% offline, 100% FOSS (Apache 2.0) on-device OCR engine powered by Tesseract 5 LSTM
 * (`tesseract4android`) with bundled Indonesian + English (`ind+eng`) fast models.
 *
 * Accuracy pipeline tailored for thermal receipts, transfer screenshots, and paper notes:
 * 1. EXIF-aware upright high-resolution decode (up to 2048px) with white quiet-zone border.
 * 2. Pass 1: Auto-leveled grayscale contrast enhancement (optimal for clean print & screenshots).
 * 3. Pass 2 (auto rescue or "Struk Pudar" mode): Integral-image local adaptive binarization
 *    (Bradley/Sauvola style) that neutralizes uneven lighting/shadows and rescues faded thermal ink.
 * 4. Spatial bounding-box extraction via ResultIterator (RIL_TEXTLINE) fed into ReceiptOcrParser.
 */
class OfflineReceiptScanner(private val context: Context) {

    private val mutex = Mutex()
    private var tessApi: TessBaseAPI? = null
    private var initialized = false

    private val tessRootDir: File
        get() = File(context.filesDir, "tesseract")

    suspend fun scanFromUri(
        uri: Uri,
        inCategories: List<CategoryEntity>,
        outCategories: List<CategoryEntity>,
        forceHighContrast: Boolean = false
    ): ParsedReceiptResult = withContext(Dispatchers.Default) {
        val uprightBitmap = decodeUprightBitmapFromUri(uri)
            ?: throw IllegalStateException("Gagal memuat gambar nota. Coba ambil foto ulang.")

        try {
            mutex.withLock {
                val tess = ensureTesseractInitialized()

                var bestResult = scanSingleOrientation(
                    tess = tess,
                    bitmap = uprightBitmap,
                    inCategories = inCategories,
                    outCategories = outCategories,
                    forceHighContrast = forceHighContrast
                )

                // If image is landscape or OCR failed to find amount/items (common when receipts are photographed sideways without EXIF rotation),
                // try 90° CW and 270° CW orientations automatically and keep the strongest parse.
                val shouldTryRotated = bestResult.detectedAmount == null ||
                    bestResult.lineItems.isEmpty() ||
                    (uprightBitmap.width > uprightBitmap.height && bestResult.lineItems.size <= 1)

                if (shouldTryRotated) {
                    for (angle in listOf(90f, 270f)) {
                        val rotated = rotateBitmap(uprightBitmap, angle)
                        try {
                            val candidate = scanSingleOrientation(
                                tess = tess,
                                bitmap = rotated,
                                inCategories = inCategories,
                                outCategories = outCategories,
                                forceHighContrast = forceHighContrast
                            )
                            bestResult = pickBetterResult(bestResult, candidate)
                            if (bestResult.detectedAmount != null && bestResult.lineItems.size >= 3) {
                                break
                            }
                        } finally {
                            if (rotated !== uprightBitmap) rotated.recycle()
                        }
                    }
                }

                bestResult
            }
        } finally {
            uprightBitmap.recycle()
        }
    }

    private fun scanSingleOrientation(
        tess: TessBaseAPI,
        bitmap: Bitmap,
        inCategories: List<CategoryEntity>,
        outCategories: List<CategoryEntity>,
        forceHighContrast: Boolean
    ): ParsedReceiptResult {
        if (forceHighContrast) {
            val binarized = createAdaptiveBinarizedBitmap(bitmap)
            try {
                val lines = recognizeLinesWithTesseract(tess, binarized)
                return ReceiptOcrParser.parseSpatialLines(
                    spatialLines = lines,
                    inCategories = inCategories,
                    outCategories = outCategories,
                    usedHighContrastPass = true
                )
            } finally {
                if (binarized !== bitmap) binarized.recycle()
            }
        }

        // Pass 1: Crisp auto-leveled grayscale (preserves thin anti-aliased strokes)
        val leveled = createAutoLeveledGrayBitmap(bitmap)
        val pass1Result = try {
            val pass1Lines = recognizeLinesWithTesseract(tess, leveled)
            ReceiptOcrParser.parseSpatialLines(
                spatialLines = pass1Lines,
                inCategories = inCategories,
                outCategories = outCategories,
                usedHighContrastPass = false
            )
        } finally {
            if (leveled !== bitmap) leveled.recycle()
        }

        // Automatic rescue pass for shadowed photos, faded thermal paper, or missed line items
        val needsRescue = pass1Result.detectedAmount == null ||
            pass1Result.visualLines.size < 2 ||
            (pass1Result.lineItems.isEmpty() && pass1Result.visualLines.size >= 4)
        return if (needsRescue) {
            val binarized = createAdaptiveBinarizedBitmap(bitmap)
            try {
                val pass2Lines = recognizeLinesWithTesseract(tess, binarized)
                val pass2Result = ReceiptOcrParser.parseSpatialLines(
                    spatialLines = pass2Lines,
                    inCategories = inCategories,
                    outCategories = outCategories,
                    usedHighContrastPass = true
                )
                pickBetterResult(pass1Result, pass2Result)
            } finally {
                if (binarized !== bitmap) binarized.recycle()
            }
        } else {
            pass1Result
        }
    }

    private fun rotateBitmap(source: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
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

    private fun ensureTesseractInitialized(): TessBaseAPI {
        val existing = tessApi
        if (initialized && existing != null) return existing

        val dataDir = File(tessRootDir, "tessdata").apply { if (!exists()) mkdirs() }
        val bundledLanguages = listOf("ind", "eng")
        val availableLangs = mutableListOf<String>()

        for (lang in bundledLanguages) {
            val fileName = "$lang.traineddata"
            val target = File(dataDir, fileName)
            if (!target.exists() || target.length() < 50_000L) {
                try {
                    context.assets.open("tessdata/$fileName").use { input ->
                        FileOutputStream(target).use { output ->
                            input.copyTo(output)
                        }
                    }
                } catch (_: Exception) {
                    // Skip missing optional language asset
                }
            }
            if (target.exists() && target.length() >= 50_000L) {
                availableLangs.add(lang)
            }
        }

        if (availableLangs.isEmpty()) {
            throw IllegalStateException("Model bahasa OCR offline (tessdata) tidak ditemukan.")
        }

        val api = TessBaseAPI()
        val langSpec = availableLangs.joinToString("+")
        val ok = api.init(tessRootDir.absolutePath, langSpec, TessBaseAPI.OEM_LSTM_ONLY)
        if (!ok) {
            api.recycle()
            throw IllegalStateException("Gagal menginisialisasi mesin OCR offline Tesseract.")
        }
        api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
        api.setVariable("preserve_interword_spaces", "1")
        api.setVariable("user_defined_dpi", "300")

        tessApi = api
        initialized = true
        return api
    }

    private fun recognizeLinesWithTesseract(tess: TessBaseAPI, bitmap: Bitmap): List<OcrTextLine> {
        val padded = addWhiteQuietZone(bitmap, paddingPx = 24)
        try {
            tess.setImage(padded)
            // Trigger recognition and read spatial text lines with bounding boxes
            val fullText = tess.utF8Text.orEmpty()
            val extracted = mutableListOf<OcrTextLine>()
            val iterator = tess.resultIterator
            if (iterator != null) {
                try {
                    iterator.begin()
                    do {
                        val lineText = iterator.getUTF8Text(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE)
                            ?.trim()
                            .orEmpty()
                        if (lineText.isNotBlank()) {
                            val rect = iterator.getBoundingRect(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE)
                            extracted.add(
                                OcrTextLine(
                                    text = lineText,
                                    left = rect?.left ?: 0,
                                    top = rect?.top ?: 0,
                                    right = rect?.right ?: 0,
                                    bottom = rect?.bottom ?: 0
                                )
                            )
                        }
                    } while (iterator.next(TessBaseAPI.PageIteratorLevel.RIL_TEXTLINE))
                } finally {
                    iterator.delete()
                }
            }

            if (extracted.isNotEmpty()) return extracted

            // Fallback to plain UTF-8 lines if iterator returned no regions
            return fullText.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .map { OcrTextLine(text = it) }
        } finally {
            tess.clear()
            if (padded !== bitmap) padded.recycle()
        }
    }

    private fun pickBetterResult(
        primary: ParsedReceiptResult,
        enhanced: ParsedReceiptResult
    ): ParsedReceiptResult {
        val primaryHasAmount = primary.detectedAmount != null && primary.detectedAmount > 0L
        val enhancedHasAmount = enhanced.detectedAmount != null && enhanced.detectedAmount > 0L
        return when {
            enhancedHasAmount && !primaryHasAmount -> enhanced
            primaryHasAmount && !enhancedHasAmount -> primary
            enhanced.lineItems.size > primary.lineItems.size -> enhanced
            primary.lineItems.size > enhanced.lineItems.size -> primary
            enhanced.visualLines.size > primary.visualLines.size + 1 -> enhanced
            else -> primary
        }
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
     * Adds a clean white margin around the image so Tesseract LSTM never clips edge digits.
     */
    private fun addWhiteQuietZone(source: Bitmap, paddingPx: Int): Bitmap {
        val out = Bitmap.createBitmap(
            source.width + paddingPx * 2,
            source.height + paddingPx * 2,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(source, paddingPx.toFloat(), paddingPx.toFloat(), null)
        return out
    }

    /**
     * Pass 1: Auto-leveled grayscale stretch (keeps paper bright and ink crisp while preserving
     * anti-aliased edges for Tesseract 5 LSTM).
     */
    private fun createAutoLeveledGrayBitmap(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val gray = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(gray)

        val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(grayMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)

        val pixels = IntArray(width * height)
        gray.getPixels(pixels, 0, width, 0, 0, width, height)

        val histogram = IntArray(256)
        val step = ((pixels.size) / 60_000).coerceAtLeast(1)
        var sampledCount = 0
        var i = 0
        while (i < pixels.size) {
            histogram[Color.red(pixels[i])]++
            sampledCount++
            i += step
        }

        val lowTarget = (sampledCount * 0.03f).toInt()
        val highTarget = (sampledCount * 0.95f).toInt()
        var acc = 0
        var blackPoint = 20
        var whitePoint = 235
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
            val norm = ((v - blackPoint) / range).coerceIn(0f, 1f)
            val boosted = if (norm < 0.5f) {
                2f * norm * norm
            } else {
                1f - 2f * (1f - norm) * (1f - norm)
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

    /**
     * Pass 2: Fast O(W*H) Bradley integral-image adaptive local thresholding.
     * Eliminates phone shadows, uneven room lighting, yellowed thermal paper, and light pencil ink.
     */
    private fun createAdaptiveBinarizedBitmap(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)

        // Extract luminance and build 2D integral image (summed-area table)
        val lum = IntArray(width * height)
        val integral = LongArray((width + 1) * (height + 1))
        val stride = width + 1

        for (y in 0 until height) {
            var rowSum = 0L
            val rowOffset = y * width
            val intRow = (y + 1) * stride
            val prevIntRow = y * stride
            for (x in 0 until width) {
                val c = pixels[rowOffset + x]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val grayVal = (r * 77 + g * 150 + b * 29) shr 8
                lum[rowOffset + x] = grayVal
                rowSum += grayVal
                integral[intRow + x + 1] = integral[prevIntRow + x + 1] + rowSum
            }
        }

        // Window radius proportional to image size (~3% of smaller dimension, clamped 15..36px)
        val radius = (minOf(width, height) / 36).coerceIn(15, 36)
        // Pixel is ink (black) if it is >= 11% darker than its local neighborhood mean
        val thresholdFactor = 0.89f

        for (y in 0 until height) {
            val y1 = (y - radius).coerceAtLeast(0)
            val y2 = (y + radius).coerceAtMost(height - 1)
            val rowOffset = y * width
            val topRow = y1 * stride
            val botRow = (y2 + 1) * stride

            for (x in 0 until width) {
                val x1 = (x - radius).coerceAtLeast(0)
                val x2 = (x + radius).coerceAtMost(width - 1)
                val count = (x2 - x1 + 1) * (y2 - y1 + 1)
                val sum = integral[botRow + x2 + 1] -
                    integral[topRow + x2 + 1] -
                    integral[botRow + x1] +
                    integral[topRow + x1]

                val localMean = sum.toFloat() / count
                val isInk = lum[rowOffset + x] < (localMean * thresholdFactor)
                pixels[rowOffset + x] = if (isInk) Color.BLACK else Color.WHITE
            }
        }

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, width, 0, 0, width, height)
        return out
    }

    fun close() {
        try {
            tessApi?.recycle()
        } catch (_: Exception) {
            // Ignore teardown errors
        } finally {
            tessApi = null
            initialized = false
        }
    }
}
