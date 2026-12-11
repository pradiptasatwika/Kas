package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ocr.ParsedReceiptResult
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.tr
import com.example.util.DateUtils
import com.example.util.FormatUtils

/**
 * Compact, high-clarity summary card for structured metadata parsed offline from a receipt or resi:
 * Store name, address, phone, receipt/waybill number, cashier/party, time, payment method, and totals breakdown.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetectedReceiptDetailsCard(
    parsed: ParsedReceiptResult,
    currency: String,
    showApplyNoteAction: Boolean,
    onApplyToNote: (String) -> Unit
) {
    val hasBreakdown = parsed.subtotalAmount != null ||
        parsed.discountAmount != null ||
        parsed.taxAmount != null ||
        parsed.paidAmount != null ||
        parsed.changeAmount != null ||
        parsed.detectedItemCount != null

    val hasAnyDetail = parsed.merchantOrTitle.isNotBlank() ||
        parsed.merchantAddress.isNotBlank() ||
        parsed.merchantPhone.isNotBlank() ||
        parsed.receiptNumber.isNotBlank() ||
        parsed.cashierOrParty.isNotBlank() ||
        parsed.receiptTime.isNotBlank() ||
        parsed.paymentMethod.isNotBlank() ||
        hasBreakdown

    if (!hasAnyDetail) return

    val flowColors = LocalFlowColors.current
    val context = LocalContext.current
    val copiedLabel = tr("Detail nota disalin", "Receipt details copied")

    val fullCopySummary = buildString {
        if (parsed.merchantOrTitle.isNotBlank()) appendLine(parsed.merchantOrTitle)
        if (parsed.merchantAddress.isNotBlank()) appendLine(parsed.merchantAddress)
        if (parsed.merchantPhone.isNotBlank()) appendLine("Telp: ${parsed.merchantPhone}")
        if (parsed.receiptNumber.isNotBlank()) {
            val lbl = parsed.receiptNumberLabel.ifBlank { "No. Struk" }
            appendLine("$lbl: ${parsed.receiptNumber}")
        }
        val datePart = parsed.detectedDateIso?.let { DateUtils.formatShortDate(it) }.orEmpty()
        val timePart = parsed.receiptTime
        if (datePart.isNotBlank() || timePart.isNotBlank()) {
            appendLine(listOf(datePart, timePart).filter { it.isNotBlank() }.joinToString(" • "))
        }
        if (parsed.cashierOrParty.isNotBlank()) appendLine(parsed.cashierOrParty)
        if (parsed.paymentMethod.isNotBlank()) appendLine("Pembayaran: ${parsed.paymentMethod}")
        parsed.detectedAmount?.let { amt ->
            appendLine("Total: ${FormatUtils.formatRupiah(amt, currency = currency)}")
        }
    }.trim()

    val compactNoteSummary = buildString {
        if (parsed.merchantOrTitle.isNotBlank()) append(parsed.merchantOrTitle)
        if (parsed.receiptNumber.isNotBlank()) {
            val lbl = parsed.receiptNumberLabel.ifBlank { "No." }
            if (isNotEmpty()) append(" • ")
            append("$lbl ${parsed.receiptNumber}")
        }
        if (isEmpty() && parsed.cashierOrParty.isNotBlank()) {
            append(parsed.cashierOrParty)
        }
        if (isEmpty() && parsed.merchantPhone.isNotBlank()) {
            append("Telp ${parsed.merchantPhone}")
        }
    }.take(75)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("scanner_details_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Detail Nota Terdeteksi", "Detected Receipt Details"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (fullCopySummary.isNotBlank()) {
                        Surface(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("KasFlo Receipt", fullCopySummary))
                                Toast.makeText(context, copiedLabel, Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.testTag("scanner_copy_details_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = tr("Salin detail nota", "Copy receipt details"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = tr("Salin", "Copy"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (showApplyNoteAction && compactNoteSummary.isNotBlank()) {
                        Surface(
                            onClick = { onApplyToNote(compactNoteSummary) },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.testTag("scanner_apply_details_note")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EditNote,
                                    contentDescription = tr("Pakai info ke catatan", "Use info in note"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = tr("Ke Catatan", "To Note"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (parsed.merchantOrTitle.isNotBlank()) {
                MetadataLineRow(
                    icon = Icons.Rounded.Storefront,
                    label = tr("Toko / Merchant", "Store / Merchant"),
                    value = parsed.merchantOrTitle,
                    emphasize = true,
                    modifier = Modifier.testTag("scanner_detail_merchant")
                )
            }

            if (parsed.merchantAddress.isNotBlank()) {
                MetadataLineRow(
                    icon = Icons.Rounded.LocationOn,
                    label = tr("Alamat", "Address"),
                    value = parsed.merchantAddress,
                    modifier = Modifier.testTag("scanner_detail_address")
                )
            }

            if (parsed.merchantPhone.isNotBlank()) {
                MetadataLineRow(
                    icon = Icons.Rounded.Phone,
                    label = tr("Telepon / WA", "Phone / WA"),
                    value = parsed.merchantPhone,
                    modifier = Modifier.testTag("scanner_detail_phone")
                )
            }

            if (parsed.receiptNumber.isNotBlank()) {
                MetadataLineRow(
                    icon = Icons.Rounded.ConfirmationNumber,
                    label = parsed.receiptNumberLabel.ifBlank { tr("No. Struk / Resi", "Receipt / AWB No.") },
                    value = parsed.receiptNumber,
                    emphasize = true,
                    modifier = Modifier.testTag("scanner_detail_receipt_no")
                )
            }

            // Compact chips for Time, Payment, Cashier/Party, and Item Count
            val hasChips = parsed.receiptTime.isNotBlank() ||
                parsed.paymentMethod.isNotBlank() ||
                parsed.cashierOrParty.isNotBlank() ||
                parsed.detectedItemCount != null

            if (hasChips) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (parsed.receiptTime.isNotBlank()) {
                        MetadataChip(
                            icon = Icons.Rounded.Schedule,
                            text = parsed.receiptTime
                        )
                    }
                    if (parsed.paymentMethod.isNotBlank()) {
                        MetadataChip(
                            icon = Icons.Rounded.Payments,
                            text = parsed.paymentMethod
                        )
                    }
                    if (parsed.cashierOrParty.isNotBlank()) {
                        MetadataChip(
                            icon = Icons.Rounded.Person,
                            text = parsed.cashierOrParty
                        )
                    }
                    parsed.detectedItemCount?.let { count ->
                        MetadataChip(
                            icon = Icons.Rounded.ShoppingCart,
                            text = tr("$count item", "$count items")
                        )
                    }
                }
            }

            // Financial Breakdown Strip (Subtotal, Discount, Tax, Cash, Change)
            if (parsed.subtotalAmount != null || parsed.discountAmount != null || parsed.taxAmount != null || parsed.paidAmount != null || parsed.changeAmount != null) {
                HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.55f))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    parsed.subtotalAmount?.let {
                        BreakdownText(tr("Subtotal", "Subtotal"), FormatUtils.formatRupiah(it, currency = currency))
                    }
                    parsed.discountAmount?.let {
                        BreakdownText(tr("Diskon", "Discount"), "-${FormatUtils.formatRupiah(it, currency = currency)}")
                    }
                    parsed.taxAmount?.let {
                        BreakdownText(tr("Pajak", "Tax"), FormatUtils.formatRupiah(it, currency = currency))
                    }
                    parsed.paidAmount?.let {
                        BreakdownText(tr("Bayar", "Paid"), FormatUtils.formatRupiah(it, currency = currency))
                    }
                    parsed.changeAmount?.let {
                        BreakdownText(tr("Kembali", "Change"), FormatUtils.formatRupiah(it, currency = currency))
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataLineRow(
    icon: ImageVector,
    label: String,
    value: String,
    emphasize: Boolean = false,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (emphasize) MaterialTheme.colorScheme.primary else flowColors.subtleText,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = flowColors.subtleText
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (emphasize) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetadataChip(
    icon: ImageVector,
    text: String
) {
    val flowColors = LocalFlowColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(0.8.dp, flowColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BreakdownText(label: String, formattedValue: String) {
    val flowColors = LocalFlowColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = flowColors.subtleText
        )
        Text(
            text = formattedValue,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
