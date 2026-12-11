package com.example.data.ocr

import com.example.data.local.FlowType

/**
 * Spatial OCR text line with bounding box coordinates from on-device Tesseract OCR.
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
 * An itemized line parsed from a printed receipt or handwritten shopping list,
 * enriched with its own flow type and offline Auto-Category suggestion.
 */
data class ReceiptLineItem(
    val id: Int,
    val label: String,
    val amount: Long,
    val selected: Boolean = true,
    val flowType: String = FlowType.OUT,
    val suggestedCategoryId: Long? = null,
    val suggestedCategoryName: String? = null,
    val quantity: Double = 1.0,
    val unit: String = "",
    val unitPrice: Long? = null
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
    val receiptTime: String = "",
    val merchantOrTitle: String = "",
    val merchantAddress: String = "",
    val merchantPhone: String = "",
    val receiptNumber: String = "",
    val receiptNumberLabel: String = "",
    val paymentMethod: String = "",
    val cashierOrParty: String = "",
    val subtotalAmount: Long? = null,
    val discountAmount: Long? = null,
    val taxAmount: Long? = null,
    val paidAmount: Long? = null,
    val changeAmount: Long? = null,
    val detectedItemCount: Int? = null,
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
 * Pre-filled single transaction payload handed off from ReceiptScannerDialog.
 */
data class ScannedTransactionPrefill(
    val amount: Long,
    val flowType: String,
    val categoryId: Long?,
    val txDate: String,
    val note: String,
    val attachmentPath: String?
)

/**
 * Single item payload within a multi-transaction batch save from ReceiptScannerDialog.
 * Batch saves intentionally omit receipt photo attachments to keep storage clean.
 */
data class ScannedTransactionBatchItem(
    val amount: Long,
    val flowType: String,
    val categoryId: Long?,
    val txDate: String,
    val note: String
)
