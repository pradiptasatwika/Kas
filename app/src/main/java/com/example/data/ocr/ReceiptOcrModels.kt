package com.example.data.ocr

import com.example.data.local.FlowType

/**
 * Spatial OCR text line with bounding box coordinates from on-device ML Kit.
 * Coordinates allow reconstructing visual rows on multi-column thermal receipts
 * (where item/label is on the left and nominal is right-aligned).
 */
data class OcrTextLine(
    val text: String,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0
) {
    val height: Int get() = (bottom - top).coerceAtLeast(1)
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * An itemized line parsed from a printed receipt or handwritten shopping list.
 */
data class ReceiptLineItem(
    val id: Int,
    val label: String,
    val amount: Long,
    val selected: Boolean = true
)

/**
 * A selectable nominal candidate extracted from the scanned document.
 */
data class DetectedAmountCandidate(
    val label: String,
    val amount: Long,
    val confidence: Int
)

/**
 * Structured output of the offline Indonesian receipt & handwritten note parser.
 */
data class ParsedReceiptResult(
    val detectedAmount: Long?,
    val flowType: String = FlowType.OUT,
    val detectedDateIso: String? = null,
    val merchantOrTitle: String = "",
    val suggestedNote: String = "",
    val suggestedCategoryId: Long? = null,
    val suggestedCategoryName: String? = null,
    val lineItems: List<ReceiptLineItem> = emptyList(),
    val amountCandidates: List<DetectedAmountCandidate> = emptyList(),
    val visualLines: List<String> = emptyList(),
    val rawText: String = "",
    val usedHighContrastPass: Boolean = false,
    val isHandwrittenListLikely: Boolean = false
)

/**
 * Pre-filled transaction payload handed off from ReceiptScannerSheet to QuickAddTransactionSheet.
 */
data class ScannedTransactionPrefill(
    val amount: Long,
    val flowType: String,
    val categoryId: Long?,
    val txDate: String,
    val note: String,
    val attachmentPath: String?
)
