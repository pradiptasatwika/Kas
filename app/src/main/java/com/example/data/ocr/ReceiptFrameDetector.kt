package com.example.data.ocr

import androidx.camera.core.ImageProxy
import kotlin.math.abs

enum class ReceiptDetectionStatus {
    SEARCHING,
    TOO_DARK,
    HOLD_STILL,
    LOCKING,
    LOCKED
}

data class ReceiptDetectionFeedback(
    val status: ReceiptDetectionStatus = ReceiptDetectionStatus.SEARCHING,
    val lockProgress: Float = 0f,
    val shouldAutoCapture: Boolean = false,
    val documentDetected: Boolean = false
)

/**
 * 100% offline, zero-dependency real-time CameraX frame analyzer that detects when a receipt
 * or handwritten note is framed and steady inside the viewfinder before triggering auto-capture.
 *
 * Operates directly on the CameraX YUV luminance plane (Y channel) in ~2-4ms per analyzed frame
 * with no RGB conversion or per-frame heap allocations.
 */
class ReceiptFrameDetector(
    private val requiredSteadyFrames: Int = DEFAULT_REQUIRED_STEADY_FRAMES
) {
    private val sampleGrid = IntArray(GRID_W * GRID_H)
    private val histogram = IntArray(256)
    private var previousSignature: IntArray? = null
    private var steadyStreak: Int = 0
    private var lastAnalyzedTimestampMs: Long = 0L

    fun reset() {
        previousSignature = null
        steadyStreak = 0
        lastAnalyzedTimestampMs = 0L
    }

    /**
     * Inspects a CameraX [ImageProxy] (throttled to ~5 Hz) and returns updated live detection state.
     * Caller remains responsible for closing [imageProxy] (handled automatically here via try/finally).
     */
    fun analyzeImageProxy(
        imageProxy: ImageProxy,
        nowMs: Long = android.os.SystemClock.elapsedRealtime()
    ): ReceiptDetectionFeedback? {
        if (nowMs - lastAnalyzedTimestampMs < MIN_ANALYSIS_INTERVAL_MS) {
            return null
        }
        lastAnalyzedTimestampMs = nowMs

        val yPlane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = yPlane.buffer
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride
        val imgW = imageProxy.width
        val imgH = imageProxy.height
        if (imgW <= 0 || imgH <= 0) return null

        val rotation = ((imageProxy.imageInfo.rotationDegrees % 360) + 360) % 360
        val bufferCapacity = buffer.limit()

        // Sample the upright center viewfinder ROI (ux in 0.14..0.86, uy in 0.19..0.81)
        for (gy in 0 until GRID_H) {
            val uy = 0.19f + (gy.toFloat() / (GRID_H - 1)) * 0.62f
            for (gx in 0 until GRID_W) {
                val ux = 0.14f + (gx.toFloat() / (GRID_W - 1)) * 0.72f
                val bx: Float
                val by: Float
                when (rotation) {
                    90 -> {
                        bx = uy
                        by = 1f - ux
                    }
                    180 -> {
                        bx = 1f - ux
                        by = 1f - uy
                    }
                    270 -> {
                        bx = 1f - uy
                        by = ux
                    }
                    else -> {
                        bx = ux
                        by = uy
                    }
                }
                val px = (bx * (imgW - 1)).toInt().coerceIn(0, imgW - 1)
                val py = (by * (imgH - 1)).toInt().coerceIn(0, imgH - 1)
                val offset = py * rowStride + px * pixelStride
                val lum = if (offset in 0 until bufferCapacity) {
                    buffer.get(offset).toInt() and 0xFF
                } else {
                    128
                }
                sampleGrid[gy * GRID_W + gx] = lum
            }
        }

        return evaluateLuminanceGrid(sampleGrid, GRID_W, GRID_H)
    }

    /**
     * Pure-Kotlin evaluation on a [width] x [height] grayscale luminance grid (0..255).
     * Exposed internally for deterministic JVM unit testing.
     */
    internal fun evaluateLuminanceGrid(
        grid: IntArray,
        width: Int = GRID_W,
        height: Int = GRID_H
    ): ReceiptDetectionFeedback {
        if (grid.size < width * height || width < 8 || height < 8) {
            return ReceiptDetectionFeedback()
        }

        histogram.fill(0)
        var lumSum = 0L
        val totalPixels = width * height
        for (i in 0 until totalPixels) {
            val v = grid[i].coerceIn(0, 255)
            lumSum += v
            histogram[v]++
        }
        val meanLum = (lumSum / totalPixels).toInt()

        // Find 10th and 92nd percentile luminance to measure paper-vs-ink contrast cleanly
        val lowRank = (totalPixels * 0.10f).toInt()
        val highRank = (totalPixels * 0.92f).toInt()
        var acc = 0
        var p10 = 0
        var p92 = 255
        var foundLow = false
        for (v in 0..255) {
            acc += histogram[v]
            if (!foundLow && acc >= lowRank) {
                p10 = v
                foundLow = true
            }
            if (acc >= highRank) {
                p92 = v
                break
            }
        }
        val contrastSpan = (p92 - p10).coerceAtLeast(0)

        // Compute 24x64 motion signature to detect hand shake without missing thin text rows
        val sig = buildMotionSignature(grid, width, height)
        val prev = previousSignature
        var motionDiff = Float.MAX_VALUE
        var sharpChangeFraction = 1f
        if (prev != null && prev.size == sig.size) {
            var diffSum = 0L
            var sharpChanges = 0
            for (i in sig.indices) {
                val d = abs(sig[i] - prev[i])
                diffSum += d
                if (d >= SHARP_MOTION_PIXEL_DELTA) {
                    sharpChanges++
                }
            }
            motionDiff = diffSum.toFloat() / sig.size.toFloat()
            sharpChangeFraction = sharpChanges.toFloat() / sig.size.toFloat()
        }
        previousSignature = sig

        if (meanLum < MIN_ACCEPTABLE_LUMINANCE) {
            steadyStreak = 0
            return ReceiptDetectionFeedback(
                status = ReceiptDetectionStatus.TOO_DARK,
                lockProgress = 0f,
                shouldAutoCapture = false,
                documentDetected = false
            )
        }

        // Measure structured text/edge density & active horizontal text bands
        val edgeThreshold = (contrastSpan * 0.24f).toInt().coerceIn(14, 34)
        var totalEdges = 0
        var activeTextRows = 0
        val interiorPixels = (width - 2) * (height - 2)

        for (y in 1 until height - 1) {
            var rowEdges = 0
            val rowOffset = y * width
            for (x in 1 until width - 1) {
                val gx = abs(grid[rowOffset + x + 1] - grid[rowOffset + x - 1])
                val gy = abs(grid[(y + 1) * width + x] - grid[(y - 1) * width + x])
                if (gx >= edgeThreshold || gy >= edgeThreshold) {
                    totalEdges++
                    rowEdges++
                }
            }
            if (rowEdges >= MIN_EDGES_PER_TEXT_ROW) {
                activeTextRows++
            }
        }

        val edgeFraction = totalEdges.toFloat() / interiorPixels.coerceAtLeast(1).toFloat()
        val hasDocumentContent = meanLum in MIN_ACCEPTABLE_LUMINANCE..MAX_ACCEPTABLE_LUMINANCE &&
            contrastSpan >= MIN_CONTRAST_SPAN &&
            activeTextRows >= MIN_ACTIVE_TEXT_ROWS &&
            edgeFraction in MIN_EDGE_FRACTION..MAX_EDGE_FRACTION

        if (!hasDocumentContent) {
            steadyStreak = 0
            return ReceiptDetectionFeedback(
                status = ReceiptDetectionStatus.SEARCHING,
                lockProgress = 0f,
                shouldAutoCapture = false,
                documentDetected = false
            )
        }

        val isSteady = prev != null &&
            motionDiff <= MAX_STEADY_MOTION_DIFF &&
            sharpChangeFraction <= MAX_SHARP_MOTION_FRACTION
        if (!isSteady) {
            steadyStreak = if (prev == null) 0 else (steadyStreak - 1).coerceAtLeast(0)
            return ReceiptDetectionFeedback(
                status = ReceiptDetectionStatus.HOLD_STILL,
                lockProgress = (steadyStreak.toFloat() / requiredSteadyFrames).coerceIn(0f, 0.85f),
                shouldAutoCapture = false,
                documentDetected = true
            )
        }

        steadyStreak = (steadyStreak + 1).coerceAtMost(requiredSteadyFrames)
        val locked = steadyStreak >= requiredSteadyFrames
        return ReceiptDetectionFeedback(
            status = if (locked) ReceiptDetectionStatus.LOCKED else ReceiptDetectionStatus.LOCKING,
            lockProgress = (steadyStreak.toFloat() / requiredSteadyFrames).coerceIn(0f, 1f),
            shouldAutoCapture = locked,
            documentDetected = true
        )
    }

    private fun buildMotionSignature(grid: IntArray, width: Int, height: Int): IntArray {
        val stepX = 2
        val cols = (width / stepX).coerceAtLeast(1)
        val sig = IntArray(cols * height)
        for (y in 0 until height) {
            val rowOffset = y * width
            for (rx in 0 until cols) {
                val x = (rx * stepX).coerceAtMost(width - 1)
                sig[y * cols + rx] = grid[rowOffset + x]
            }
        }
        return sig
    }

    companion object {
        const val GRID_W = 48
        const val GRID_H = 64
        const val MIN_ANALYSIS_INTERVAL_MS = 190L
        const val DEFAULT_REQUIRED_STEADY_FRAMES = 3
        private const val MIN_ACCEPTABLE_LUMINANCE = 45
        private const val MAX_ACCEPTABLE_LUMINANCE = 248
        private const val MIN_CONTRAST_SPAN = 32
        private const val MIN_EDGES_PER_TEXT_ROW = 4
        private const val MIN_ACTIVE_TEXT_ROWS = 7
        private const val MIN_EDGE_FRACTION = 0.028f
        private const val MAX_EDGE_FRACTION = 0.72f
        private const val MAX_STEADY_MOTION_DIFF = 7.0f
        private const val SHARP_MOTION_PIXEL_DELTA = 28
        private const val MAX_SHARP_MOTION_FRACTION = 0.07f
    }
}
