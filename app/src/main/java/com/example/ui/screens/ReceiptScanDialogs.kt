package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.ocr.ReceiptLineItem
import com.example.data.ocr.ReceiptOcrParser
import com.example.ui.components.CategoryVisuals
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.tr
import com.example.util.AmountExpressionEvaluator
import com.example.util.FormatUtils

/**
 * Dialog for editing or adding a single scanned line item, including its
 * OUT/IN flow type and per-item Auto-Kategori selection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReceiptItemEditorDialog(
    target: ReceiptLineItem?,
    currency: String,
    defaultFlowType: String,
    inCategories: List<CategoryEntity>,
    outCategories: List<CategoryEntity>,
    amountVisualTransformation: VisualTransformation,
    onDismiss: () -> Unit,
    onConfirm: (
        label: String,
        amount: Long,
        quantity: Double,
        unit: String,
        unitPrice: Long?,
        flowType: String,
        categoryId: Long?,
        autoMatchedCatId: Long?
    ) -> Unit
) {
    val flowColors = LocalFlowColors.current
    var labelInput by remember(target) { mutableStateOf(target?.label ?: "") }
    var qtyInput by remember(target) {
        mutableStateOf(
            target?.quantity?.takeIf { it > 0.0 }?.let { ReceiptOcrParser.formatQuantity(it) } ?: "1"
        )
    }
    var priceInput by remember(target) { mutableStateOf(target?.amount?.toString() ?: "") }
    var itemFlowType by remember(target) { mutableStateOf(target?.flowType ?: defaultFlowType) }

    val availableCats = if (itemFlowType == FlowType.IN) inCategories else outCategories
    var userManuallyPicked by remember(target) { mutableStateOf(false) }
    var autoMatchedId by remember(target, itemFlowType) {
        mutableStateOf(
            target?.suggestedCategoryId?.takeIf { id -> availableCats.any { it.id == id } }
                ?: ReceiptOcrParser.suggestCategoryForText(labelInput, itemFlowType, availableCats)?.id
        )
    }
    var selectedCatId by remember(target) {
        val initCats = if ((target?.flowType ?: defaultFlowType) == FlowType.IN) inCategories else outCategories
        mutableLongStateOf(
            target?.suggestedCategoryId?.takeIf { id -> initCats.any { it.id == id } }
                ?: initCats.firstOrNull()?.id
                ?: 0L
        )
    }

    LaunchedEffect(labelInput, itemFlowType, availableCats) {
        val suggested = ReceiptOcrParser.suggestCategoryForText(labelInput, itemFlowType, availableCats)
        autoMatchedId = suggested?.id
        if (!userManuallyPicked) {
            if (suggested != null) {
                selectedCatId = suggested.id
            } else if (availableCats.none { it.id == selectedCatId }) {
                selectedCatId = availableCats.firstOrNull()?.id ?: 0L
            }
        } else if (availableCats.none { it.id == selectedCatId }) {
            selectedCatId = suggested?.id ?: availableCats.firstOrNull()?.id ?: 0L
        }
    }

    val evalPrice = remember(priceInput) { AmountExpressionEvaluator.evaluate(priceInput) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (target != null) tr("Edit Item Nota", "Edit Receipt Item")
                else tr("Tambah Item Nota", "Add Receipt Item")
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Flow Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(FlowType.OUT, tr("Keluar", "Expense"), Icons.Rounded.ArrowUpward),
                        Triple(FlowType.IN, tr("Masuk", "Income"), Icons.Rounded.ArrowDownward)
                    ).forEach { (type, label, icon) ->
                        val active = itemFlowType == type
                        val pillColor = if (type == FlowType.IN) flowColors.inflow else flowColors.outflow
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) pillColor else Color.Transparent)
                                .clickable {
                                    itemFlowType = type
                                    userManuallyPicked = false
                                }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text(tr("Nama Item", "Item Name")) },
                    placeholder = { Text(tr("Misal: Kopi Susu, Beras 5kg", "e.g., Iced Coffee, Rice 5kg")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_item_dialog_label")
                )

                val parsedQty = remember(qtyInput) {
                    qtyInput.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 && it <= 999.0 } ?: 1.0
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = qtyInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }
                            if (filtered.length <= 6) qtyInput = filtered
                        },
                        label = { Text(tr("Jumlah", "Qty")) },
                        suffix = if (!target?.unit.isNullOrBlank()) {
                            { Text(target.unit, style = MaterialTheme.typography.labelSmall) }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(0.36f)
                            .testTag("scanner_item_dialog_qty")
                    )

                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = AmountExpressionEvaluator.sanitizeInput(it) },
                        label = { Text(tr("Nominal", "Amount")) },
                        prefix = { Text("${FormatUtils.currencySymbol(currency)} ") },
                        visualTransformation = amountVisualTransformation,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .weight(0.64f)
                            .testTag("scanner_item_dialog_amount")
                    )
                }

                if (parsedQty > 1.0 && evalPrice.isValid && evalPrice.value > 0L) {
                    val unitNominal = kotlin.math.round(evalPrice.value.toDouble() / parsedQty).toLong()
                    val unitLabel = target?.unit?.takeIf { it.isNotBlank() } ?: "pcs"
                    Text(
                        text = tr(
                            "Harga satuan: ${FormatUtils.formatRupiah(unitNominal, currency = currency)} / $unitLabel",
                            "Unit price: ${FormatUtils.formatRupiah(unitNominal, currency = currency)} / $unitLabel"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = flowColors.subtleText
                    )
                }

                Text(
                    text = tr("Kategori Item", "Item Category"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableCats.forEach { cat ->
                        val isSelected = cat.id == selectedCatId
                        val isAuto = cat.id == autoMatchedId
                        val catColor = CategoryVisuals.parseColor(cat.color)
                        Surface(
                            onClick = {
                                selectedCatId = cat.id
                                userManuallyPicked = (cat.id != autoMatchedId)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) catColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) catColor else flowColors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = CategoryVisuals.iconForKey(cat.icon),
                                    contentDescription = cat.name,
                                    tint = catColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) catColor else MaterialTheme.colorScheme.onSurface
                                )
                                if (isAuto) {
                                    Spacer(Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = tr("Auto Kategori", "Auto Category"),
                                        tint = catColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLabel = labelInput.trim()
                    val amt = evalPrice.value
                    val parsedQty = qtyInput.replace(',', '.').toDoubleOrNull()
                        ?.takeIf { it > 0.0 && it <= 999.0 } ?: 1.0
                    val unitText = target?.unit.orEmpty()
                    val unitPrice = if (parsedQty > 1.0 && amt > 0L) {
                        kotlin.math.round(amt.toDouble() / parsedQty).toLong()
                    } else null
                    if (cleanLabel.isNotBlank() && evalPrice.isValid && amt > 0L) {
                        onConfirm(
                            cleanLabel,
                            amt,
                            parsedQty,
                            unitText,
                            unitPrice,
                            itemFlowType,
                            selectedCatId.takeIf { it > 0L },
                            autoMatchedId
                        )
                    }
                },
                enabled = labelInput.isNotBlank() && evalPrice.isValid && evalPrice.value > 0L,
                modifier = Modifier.testTag("scanner_item_dialog_save")
            ) {
                Text(tr("Simpan", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}

/**
 * Quick 1-tap picker for changing a specific scanned line item's OUT/IN flow and category,
 * or launching "+ Kategori Baru" directly for that item.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReceiptItemCategoryPickerDialog(
    item: ReceiptLineItem,
    currency: String,
    autoCategoryId: Long?,
    inCategories: List<CategoryEntity>,
    outCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onCreateCategory: (flowType: String) -> Unit,
    onSelect: (flowType: String, category: CategoryEntity) -> Unit
) {
    val flowColors = LocalFlowColors.current
    var pickerFlow by remember(item) { mutableStateOf(item.flowType) }
    val cats = if (pickerFlow == FlowType.IN) inCategories else outCategories

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = FormatUtils.formatRupiah(item.amount, currency = currency),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (pickerFlow == FlowType.IN) flowColors.inflow else flowColors.outflow
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(FlowType.OUT, tr("Uang Keluar", "Expense"), Icons.Rounded.ArrowUpward),
                        Triple(FlowType.IN, tr("Uang Masuk", "Income"), Icons.Rounded.ArrowDownward)
                    ).forEach { (type, label, icon) ->
                        val active = pickerFlow == type
                        val pillColor = if (type == FlowType.IN) flowColors.inflow else flowColors.outflow
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) pillColor else Color.Transparent)
                                .clickable { pickerFlow = type }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cats.forEach { cat ->
                        val isSelected = item.flowType == pickerFlow && item.suggestedCategoryId == cat.id
                        val isAuto = cat.id == autoCategoryId && item.flowType == pickerFlow
                        val catColor = CategoryVisuals.parseColor(cat.color)
                        Surface(
                            onClick = { onSelect(pickerFlow, cat) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) catColor.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) catColor else flowColors.cardBorder
                            ),
                            modifier = Modifier.testTag("scanner_item_picker_cat_${cat.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(catColor.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryVisuals.iconForKey(cat.icon),
                                        contentDescription = cat.name,
                                        tint = catColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) catColor else MaterialTheme.colorScheme.onSurface
                                )
                                if (isAuto) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = tr("Auto Kategori", "Auto Category"),
                                        tint = catColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                if (isSelected) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = catColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { onCreateCategory(pickerFlow) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = tr("Kategori Baru", "New Category"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = tr("Kategori Baru", "New Category"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Tutup", "Close"))
            }
        }
    )
}
