package com.example

import com.example.data.ocr.ReceiptDetectionStatus
import com.example.data.ocr.ReceiptFrameDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptFrameDetectorTest {

    private fun buildUniformGrid(lum: Int): IntArray =
        IntArray(ReceiptFrameDetector.GRID_W * ReceiptFrameDetector.GRID_H) { lum }

    private fun buildSyntheticReceiptGrid(shiftRows: Int = 0): IntArray {
        val w = ReceiptFrameDetector.GRID_W
        val h = ReceiptFrameDetector.GRID_H
        // Bright thermal paper background (~225)
        val grid = IntArray(w * h) { 225 }

        // Draw 12 horizontal lines of dark printed ink (~35) with character-like horizontal gaps
        val baseRows = listOf(8, 12, 16, 20, 24, 28, 32, 36, 40, 44, 48, 52)
        for (rawY in baseRows) {
            val y = (rawY + shiftRows).coerceIn(2, h - 3)
            for (x in 5 until (w - 5)) {
                // Create crisp character strokes every 2-3 pixels
                if ((x % 3) != 0) {
                    grid[y * w + x] = 35
                    grid[(y + 1) * w + x] = 45
                }
            }
        }
        return grid
    }

    @Test
    fun uniformBlankDeskStaysInSearchingWithoutAutoCapture() {
        val detector = ReceiptFrameDetector(requiredSteadyFrames = 3)
        val blankDesk = buildUniformGrid(175)

        repeat(5) {
            val feedback = detector.evaluateLuminanceGrid(blankDesk)
            assertEquals(ReceiptDetectionStatus.SEARCHING, feedback.status)
            assertFalse(feedback.documentDetected)
            assertFalse(feedback.shouldAutoCapture)
        }
    }

    @Test
    fun darkFrameReportsTooDarkWithoutAutoCapture() {
        val detector = ReceiptFrameDetector(requiredSteadyFrames = 3)
        val darkGrid = buildUniformGrid(22)

        val feedback = detector.evaluateLuminanceGrid(darkGrid)
        assertEquals(ReceiptDetectionStatus.TOO_DARK, feedback.status)
        assertFalse(feedback.documentDetected)
        assertFalse(feedback.shouldAutoCapture)
    }

    @Test
    fun steadyReceiptFrameLocksInAndTriggersAutoCapture() {
        val detector = ReceiptFrameDetector(requiredSteadyFrames = 3)
        val receipt = buildSyntheticReceiptGrid()

        // Frame 1: document seen, no prior frame to compare steadiness yet
        val f1 = detector.evaluateLuminanceGrid(receipt)
        assertTrue(f1.documentDetected)
        assertEquals(ReceiptDetectionStatus.HOLD_STILL, f1.status)
        assertFalse(f1.shouldAutoCapture)

        // Frame 2..4: steady alignment builds lockProgress and triggers capture on 3rd steady frame
        val f2 = detector.evaluateLuminanceGrid(receipt)
        assertEquals(ReceiptDetectionStatus.LOCKING, f2.status)
        assertFalse(f2.shouldAutoCapture)

        val f3 = detector.evaluateLuminanceGrid(receipt)
        assertEquals(ReceiptDetectionStatus.LOCKING, f3.status)
        assertFalse(f3.shouldAutoCapture)

        val f4 = detector.evaluateLuminanceGrid(receipt)
        assertEquals(ReceiptDetectionStatus.LOCKED, f4.status)
        assertEquals(1f, f4.lockProgress, 0.01f)
        assertTrue(f4.shouldAutoCapture)
    }

    @Test
    fun movingCameraResetsToHoldStillAndPreventsBlurryAutoCapture() {
        val detector = ReceiptFrameDetector(requiredSteadyFrames = 3)
        val frameA = buildSyntheticReceiptGrid(shiftRows = 0)
        // Large vertical shift simulates moving hand/camera across the receipt
        val frameB = buildSyntheticReceiptGrid(shiftRows = 3)

        detector.evaluateLuminanceGrid(frameA)
        val steadyOne = detector.evaluateLuminanceGrid(frameA)
        assertEquals(ReceiptDetectionStatus.LOCKING, steadyOne.status)

        val shakyFrame = detector.evaluateLuminanceGrid(frameB)
        assertTrue(shakyFrame.documentDetected)
        assertEquals(ReceiptDetectionStatus.HOLD_STILL, shakyFrame.status)
        assertFalse(shakyFrame.shouldAutoCapture)
    }
}
