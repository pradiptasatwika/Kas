package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.ocr.ParsedReceiptResult
import com.example.data.ocr.ReceiptLineItem
import com.example.data.ocr.ReceiptOcrParser
import com.example.ui.components.CategoryVisuals
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.util.AmountExpressionEvaluator
import com.example.util.AmountExpressionVisualTransformation
import com.example.util.DateUtils
import com.example.util.FormatUtils
import kotlinx.coroutines.launch

/**
 * Interactive editable preview screen for offline OCR receipt & handwriting scan results.
 * Supports:
 * - Full-size photo preview zoom
 * - Editable OCR raw text preview with 1-tap offline re-parsing (updates nominal, date, items, note & auto-category)
 * - Editable line-item list (edit name/price, add item, delete item, sum checked items)
 * - Live offline Auto-Kategori detection with clear badge + full inline category editor & "+ Kategori Baru"
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ScanReviewContent(
    imageUri: Uri,
    parsed: ParsedReceiptResult,
    currency: String,
    activeBookName: String,
    inCategories: List<CategoryEntity>,
    outCategories: List<CategoryEntity>,
    isSavingAttachment: Boolean,
    onRetakeCamera: () -> Unit,
    onPickAnotherGallery: () -> Unit,
    onRescanContrastToggle: (Boolean) -> Unit,
    onAddCategory: suspend (name: String, flowType: String, icon: String, color: String, monthlyBudget: Long?) -> Long?,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onSubmit: (
        amount: Long,
        flowType: String,
        categoryId: Long?,
        txDate: String,
        note: String,
        attachReceipt: Boolean,
        saveDirect: Boolean
    ) -> Unit,
    onClose: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val scope = rememberCoroutineScope()
    val amountVisualTransformation = remember { AmountExpressionVisualTransformation() }

    // Active parsed snapshot (can be refreshed live when user edits the OCR text preview!)
    var activeParsed by remember(parsed) { mutableStateOf(parsed) }
    var editableOcrText by remember(parsed) { mutableStateOf(parsed.rawText) }
    var isOcrTextDirty by remember(parsed) { mutableStateOf(false) }

    var flowType by remember(parsed) { mutableStateOf(parsed.flowType) }
    var amountInput by remember(parsed) {
        mutableStateOf(parsed.detectedAmount?.takeIf { it > 0L }?.toString() ?: "")
    }
    val evaluated = remember(amountInput) { AmountExpressionEvaluator.evaluate(amountInput) }
    val resolvedAmount = evaluated.value

    val visibleCategories = if (flowType == FlowType.IN) inCategories else outCategories
    var autoDetectedCategoryId by remember(parsed) { mutableStateOf(parsed.suggestedCategoryId) }
    var userManuallyPickedCategory by remember(parsed) { mutableStateOf(false) }

    var selectedCategoryId by remember(parsed) {
        val initialCats = if (parsed.flowType == FlowType.IN) inCategories else outCategories
        mutableLongStateOf(
            parsed.suggestedCategoryId?.takeIf { id -> initialCats.any { it.id == id } }
                ?: initialCats.firstOrNull()?.id
                ?: 0L
        )
    }

    var txDate by remember(parsed) {
        mutableStateOf(parsed.detectedDateIso ?: DateUtils.todayIso())
    }
    var note by remember(parsed) {
        mutableStateOf(parsed.suggestedNote)
    }
    var itemsState by remember(parsed) {
        mutableStateOf(parsed.lineItems)
    }
    var nextItemId by remember(parsed) {
        mutableIntStateOf((parsed.lineItems.maxOfOrNull { it.id } ?: 0) + 1)
    }
    // 0 = Teks Bacaan (Edit), 1 = Rincian Item (Edit)
    var previewTab by remember(parsed) {
        mutableIntStateOf(if (parsed.lineItems.isNotEmpty()) 1 else 0)
    }

    var attachReceiptPhoto by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showFullPhotoPreview by remember { mutableStateOf(false) }

    // Inline Category Edit / Add / Delete states
    var isEditingCategories by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }

    // Inline Item Edit / Add dialog state
    var editingItemTarget by remember { mutableStateOf<ReceiptLineItem?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }

    // Keep selected category valid when switching OUT/IN or when categories change
    LaunchedEffect(flowType, visibleCategories) {
        if (visibleCategories.none { it.id == selectedCategoryId }) {
            val autoMatch = ReceiptOcrParser.suggestCategoryForText(
                text = "$note\n$editableOcrText",
                flowType = flowType,
                categories = visibleCategories
            )
            autoDetectedCategoryId = autoMatch?.id
            selectedCategoryId = autoMatch?.id ?: visibleCategories.firstOrNull()?.id ?: 0L
        }
    }

    // Live offline Auto-Kategori refresh when user edits note (unless they manually overrode category)
    LaunchedEffect(note, flowType, visibleCategories) {
        val autoMatch = ReceiptOcrParser.suggestCategoryForText(
            text = "$note\n$editableOcrText",
            flowType = flowType,
            categories = visibleCategories
        )
        autoDetectedCategoryId = autoMatch?.id
        if (!userManuallyPickedCategory && autoMatch != null) {
            selectedCategoryId = autoMatch.id
        }
    }

    fun reparseFromEditedText() {
        val reparsed = ReceiptOcrParser.parsePlainText(
            rawText = editableOcrText,
            inCategories = inCategories,
            outCategories = outCategories,
            usedHighContrastPass = activeParsed.usedHighContrastPass
        )
        activeParsed = reparsed
        isOcrTextDirty = false
        flowType = reparsed.flowType
        reparsed.detectedAmount?.takeIf { it > 0L }?.let { amountInput = it.toString() }
        reparsed.detectedDateIso?.let { txDate = it }
        if (reparsed.suggestedNote.isNotBlank()) note = reparsed.suggestedNote
        itemsState = reparsed.lineItems
        nextItemId = (reparsed.lineItems.maxOfOrNull { it.id } ?: 0) + 1
        val targetCats = if (reparsed.flowType == FlowType.IN) inCategories else outCategories
        autoDetectedCategoryId = reparsed.suggestedCategoryId
        if (reparsed.suggestedCategoryId != null && targetCats.any { it.id == reparsed.suggestedCategoryId }) {
            selectedCategoryId = reparsed.suggestedCategoryId
            userManuallyPickedCategory = false
        }
    }

    val isIn = flowType == FlowType.IN
    val accentColor by animateColorAsState(
        targetValue = if (isIn) flowColors.inflow else flowColors.outflow,
        label = "scanReviewAccent"
    )
    val autoMatchedCategory = visibleCategories.firstOrNull { it.id == autoDetectedCategoryId }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Preview Hasil Scan",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = when {
                                activeParsed.detectedAmount != null && activeParsed.usedHighContrastPass ->
                                    "Kontras tinggi • semua hasil bisa diedit"
                                activeParsed.detectedAmount != null && activeParsed.isHandwrittenListLikely ->
                                    "Daftar catatan (${itemsState.size} item) • bisa diedit"
                                activeParsed.detectedAmount != null ->
                                    "Terbaca offline • cek & edit bila perlu"
                                else ->
                                    "Nominal belum terdeteksi — edit teks atau ketik manual"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = flowColors.subtleText
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("scanner_review_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close)
                    )
                }
            }

            HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.7f))

            // Scrollable Preview & Editor Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Zoomable Receipt Thumbnail + Retake / High-Contrast Controls
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, flowColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, flowColors.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { showFullPhotoPreview = true }
                                .testTag("scanner_zoom_photo_button")
                        ) {
                            AsyncImage(
                                model = imageUri,
                                contentDescription = stringResource(R.string.cd_receipt_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.62f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = "Perbesar foto nota",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = onRetakeCamera,
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("scanner_retake_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Foto Ulang",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    onClick = onPickAnotherGallery,
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("scanner_repick_gallery_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Galeri",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { onRescanContrastToggle(!activeParsed.usedHighContrastPass) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (activeParsed.usedHighContrastPass) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (activeParsed.usedHighContrastPass) MaterialTheme.colorScheme.primary
                                    else flowColors.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scanner_rescan_contrast_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (activeParsed.usedHighContrastPass) {
                                            "Scan Ulang Mode Normal"
                                        } else {
                                            "Tingkatkan Kontras (Struk Pudar / Tulisan)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Flow Type & Editable Nominal Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = accentColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                Triple(FlowType.OUT, "Uang Keluar", Icons.Rounded.ArrowUpward),
                                Triple(FlowType.IN, "Uang Masuk", Icons.Rounded.ArrowDownward)
                            ).forEach { (type, label, icon) ->
                                val selected = flowType == type
                                val pillColor = if (type == FlowType.IN) flowColors.inflow else flowColors.outflow
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) pillColor else Color.Transparent)
                                        .clickable {
                                            flowType = type
                                            userManuallyPickedCategory = false
                                        }
                                        .padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = AmountExpressionEvaluator.sanitizeInput(it) },
                            label = { Text("Nominal (bisa diedit / hitung + − × ÷)") },
                            prefix = {
                                Text(
                                    text = "${FormatUtils.currencySymbol(currency)} ",
                                    style = MoneyDisplayStyle,
                                    color = accentColor
                                )
                            },
                            textStyle = MoneyDisplayStyle.copy(color = accentColor),
                            visualTransformation = amountVisualTransformation,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scanner_amount_input")
                        )

                        if (activeParsed.amountCandidates.size > 1) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Angka lain di nota (ketuk untuk ganti):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = flowColors.subtleText
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    activeParsed.amountCandidates.forEach { candidate ->
                                        val isCurrent = resolvedAmount == candidate.amount
                                        Surface(
                                            onClick = { amountInput = candidate.amount.toString() },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCurrent) accentColor else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isCurrent) accentColor else flowColors.cardBorder
                                            )
                                        ) {
                                            Text(
                                                text = "${candidate.label} • ${FormatUtils.formatRupiah(candidate.amount, currency = currency)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Auto-Kategori + Full Inline Editable Category Picker + Tanggal & Catatan
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, flowColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header: Auto-Kategori status + Date chip + Edit Kategori pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Kategori",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (autoMatchedCategory != null) {
                                        val isUsingAuto = selectedCategoryId == autoMatchedCategory.id
                                        Surface(
                                            onClick = {
                                                selectedCategoryId = autoMatchedCategory.id
                                                userManuallyPickedCategory = false
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = if (isUsingAuto) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            modifier = Modifier.testTag("scanner_auto_category_badge")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (isUsingAuto) "Auto" else "Auto: ${autoMatchedCategory.name}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isEditingCategories) {
                                    Text(
                                        text = "Ketuk kategori untuk ubah nama, ikon, warna, atau hapus",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.testTag("scanner_date_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarToday,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (txDate == DateUtils.todayIso()) "Hari Ini" else DateUtils.formatShortDate(txDate),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { isEditingCategories = !isEditingCategories },
                                    shape = RoundedCornerShape(50),
                                    color = if (isEditingCategories) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    },
                                    modifier = Modifier.testTag("scanner_toggle_edit_categories")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isEditingCategories) Icons.Rounded.Check else Icons.Rounded.Edit,
                                            contentDescription = if (isEditingCategories) "Selesai ubah kategori" else "Edit kategori",
                                            tint = if (isEditingCategories) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isEditingCategories) "Selesai" else "Edit",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isEditingCategories) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        // Wrapping Category FlowRow (with inline Edit & "+ Kategori Baru")
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleCategories.forEach { cat ->
                                val isSelected = cat.id == selectedCategoryId
                                val isAutoCat = cat.id == autoDetectedCategoryId
                                val catColor = CategoryVisuals.parseColor(cat.color)
                                Surface(
                                    onClick = {
                                        if (isEditingCategories) {
                                            editingCategoryTarget = cat
                                        } else {
                                            selectedCategoryId = cat.id
                                            userManuallyPickedCategory = (cat.id != autoDetectedCategoryId)
                                        }
                                    },
                                    shape = RoundedCornerShape(13.dp),
                                    color = when {
                                        isSelected && !isEditingCategories -> catColor.copy(alpha = 0.16f)
                                        isEditingCategories -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected || isEditingCategories) 1.5.dp else 1.dp,
                                        color = when {
                                            isEditingCategories -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                            isSelected -> catColor
                                            else -> flowColors.cardBorder
                                        }
                                    ),
                                    modifier = Modifier.testTag("scanner_category_chip_${cat.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(catColor.copy(alpha = if (isSelected) 0.25f else 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = CategoryVisuals.iconForKey(cat.icon),
                                                contentDescription = cat.name,
                                                tint = catColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected && !isEditingCategories) catColor else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isAutoCat && !isEditingCategories) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = "Auto Kategori",
                                                tint = catColor,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        if (isEditingCategories || isSelected) {
                                            Spacer(Modifier.width(5.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isEditingCategories) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                        else catColor.copy(alpha = 0.16f)
                                                    )
                                                    .clickable { editingCategoryTarget = cat }
                                                    .testTag("scanner_edit_category_${cat.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = "Ubah ${cat.name}",
                                                    tint = if (isEditingCategories) MaterialTheme.colorScheme.primary else catColor,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Inline "+ Kategori Baru" chip
                            Surface(
                                onClick = { showAddCategoryDialog = true },
                                shape = RoundedCornerShape(13.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("scanner_add_category_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Tambah kategori baru",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Kategori Baru",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Catatan / Nama Toko") },
                            placeholder = { Text("Misal: Indomaret, Belanja Pasar, Kopi") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scanner_note_input")
                        )
                    }
                }

                // 4. Prominent Editable Scan Reading Preview (Teks Bacaan & Rincian Item — Both Editable!)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, flowColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hasil Pembacaan Scan (Bisa Diedit)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Segmented switcher: Rincian Item vs Teks Nota
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                1 to "Rincian Item (${itemsState.size})",
                                0 to "Teks Bacaan"
                            ).forEach { (tabIdx, label) ->
                                val active = previewTab == tabIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                        .clickable { previewTab = tabIdx }
                                        .padding(vertical = 8.dp)
                                        .testTag("scanner_preview_tab_$tabIdx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (previewTab == 0) {
                            // Editable Multi-line OCR Text Preview + Live Re-Parse button
                            OutlinedTextField(
                                value = editableOcrText,
                                onValueChange = {
                                    editableOcrText = it
                                    isOcrTextDirty = true
                                },
                                label = { Text("Teks hasil scan — edit jika ada salah baca") },
                                placeholder = { Text("Belum ada teks terbaca. Anda bisa ketik langsung, misal: Beras 65rb") },
                                minLines = 5,
                                maxLines = 10,
                                shape = RoundedCornerShape(14.dp),
                                textStyle = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scanner_editable_ocr_text")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { reparseFromEditedText() },
                                    enabled = editableOcrText.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isOcrTextDirty) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = if (isOcrTextDirty) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("scanner_reparse_text_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isOcrTextDirty) "Terapkan Perubahan & Auto Kategori" else "Analisis Ulang Teks",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            // Editable Itemized List Preview
                            val selectedSum = itemsState.filter { it.selected }.sumOf { it.amount }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { showAddItemDialog = true },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.testTag("scanner_add_item_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Tambah Item",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                if (selectedSum > 0L) {
                                    Surface(
                                        onClick = {
                                            amountInput = selectedSum.toString()
                                            val selectedLabels = itemsState.filter { it.selected }.map { it.label }
                                            if (selectedLabels.isNotEmpty()) {
                                                val preview = selectedLabels.take(3).joinToString(", ")
                                                note = if (selectedLabels.size > 3) {
                                                    "$preview (+${selectedLabels.size - 3} item)"
                                                } else preview
                                            }
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        modifier = Modifier.testTag("scanner_sum_items_button")
                                    ) {
                                        Text(
                                            text = "Pakai Jumlah (${FormatUtils.formatRupiah(selectedSum, currency = currency)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            if (itemsState.isEmpty()) {
                                Text(
                                    text = "Belum ada rincian item terpisah. Buka tab 'Teks Bacaan' untuk mengedit teks struk atau tambah item manual.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = flowColors.subtleText,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                itemsState.forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
                                            .clickable {
                                                itemsState = itemsState.toMutableList().also { list ->
                                                    list[idx] = item.copy(selected = !item.selected)
                                                }
                                            }
                                            .padding(end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = item.selected,
                                            onCheckedChange = { checked ->
                                                itemsState = itemsState.toMutableList().also { list ->
                                                    list[idx] = item.copy(selected = checked)
                                                }
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = if (item.selected) MaterialTheme.colorScheme.onSurface else flowColors.subtleText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = FormatUtils.formatRupiah(item.amount, currency = currency),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (item.selected) accentColor else flowColors.subtleText
                                            )
                                        }
                                        IconButton(
                                            onClick = { editingItemTarget = item },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("scanner_edit_item_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit ${item.label}",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                itemsState = itemsState.filterNot { it.id == item.id }
                                            },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Hapus ${item.label}",
                                                tint = flowColors.subtleText,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Attach receipt toggle
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, flowColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Lampirkan foto nota",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tersimpan lokal di perangkat untuk buku $activeBookName",
                                style = MaterialTheme.typography.labelSmall,
                                color = flowColors.subtleText
                            )
                        }
                        Switch(
                            checked = attachReceiptPhoto,
                            onCheckedChange = { attachReceiptPhoto = it }
                        )
                    }
                }
            }

            // Sticky Bottom Action Bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.8f))
                    val canSave = evaluated.isValid && resolvedAmount > 0L && selectedCategoryId > 0L && !isSavingAttachment
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSubmit(
                                    resolvedAmount.coerceAtLeast(0L),
                                    flowType,
                                    selectedCategoryId.takeIf { it > 0L },
                                    txDate,
                                    note.trim(),
                                    attachReceiptPhoto,
                                    false
                                )
                            },
                            enabled = !isSavingAttachment,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("scanner_open_in_form_button")
                        ) {
                            Icon(Icons.Rounded.EditNote, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Edit di Form",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                onSubmit(
                                    resolvedAmount,
                                    flowType,
                                    selectedCategoryId.takeIf { it > 0L },
                                    txDate,
                                    note.trim(),
                                    attachReceiptPhoto,
                                    true
                                )
                            },
                            enabled = canSave,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("scanner_quick_save_button")
                        ) {
                            if (isSavingAttachment) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (canSave) "Simpan Langsung" else "Isi Nominal",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Full-Size Receipt Photo Lightbox Preview
    if (showFullPhotoPreview) {
        Dialog(
            onDismissRequest = { showFullPhotoPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { showFullPhotoPreview = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = stringResource(R.string.cd_receipt_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { showFullPhotoPreview = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(14.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close), tint = Color.White)
                }
            }
        }
    }

    // Edit or Add Scanned Line Item Dialog
    if (editingItemTarget != null || showAddItemDialog) {
        val target = editingItemTarget
        var labelInput by remember(target, showAddItemDialog) { mutableStateOf(target?.label ?: "") }
        var priceInput by remember(target, showAddItemDialog) { mutableStateOf(target?.amount?.toString() ?: "") }
        val evalPrice = remember(priceInput) { AmountExpressionEvaluator.evaluate(priceInput) }

        AlertDialog(
            onDismissRequest = {
                editingItemTarget = null
                showAddItemDialog = false
            },
            title = { Text(if (target != null) "Edit Item Nota" else "Tambah Item Nota") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text("Nama Item") },
                        placeholder = { Text("Misal: Kopi Susu, Beras 5kg") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = AmountExpressionEvaluator.sanitizeInput(it) },
                        label = { Text("Nominal") },
                        prefix = { Text("${FormatUtils.currencySymbol(currency)} ") },
                        visualTransformation = amountVisualTransformation,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleanLabel = labelInput.trim()
                        val amt = evalPrice.value
                        if (cleanLabel.isNotBlank() && evalPrice.isValid && amt > 0L) {
                            if (target != null) {
                                itemsState = itemsState.map {
                                    if (it.id == target.id) it.copy(label = cleanLabel, amount = amt) else it
                                }
                            } else {
                                itemsState = itemsState + ReceiptLineItem(
                                    id = nextItemId++,
                                    label = cleanLabel,
                                    amount = amt,
                                    selected = true
                                )
                            }
                            editingItemTarget = null
                            showAddItemDialog = false
                        }
                    },
                    enabled = labelInput.isNotBlank() && evalPrice.isValid && evalPrice.value > 0L
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingItemTarget = null
                        showAddItemDialog = false
                    }
                ) {
                    Text("Batal")
                }
            }
        )
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.isoToMillis(txDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            txDate = DateUtils.millisToIso(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Inline Add / Edit Category Dialog (reuses KasFlo's CategoryFormDialog!)
    if (showAddCategoryDialog || editingCategoryTarget != null) {
        val target = editingCategoryTarget
        CategoryFormDialog(
            initialCategory = target,
            defaultFlowType = flowType,
            currency = currency,
            onDismiss = {
                showAddCategoryDialog = false
                editingCategoryTarget = null
            },
            onDelete = if (target != null) {
                {
                    deletingCategoryTarget = target
                    editingCategoryTarget = null
                }
            } else null,
            onConfirm = { catName, catFlow, icon, colorHex, budget ->
                if (target != null) {
                    onUpdateCategory(
                        target.copy(
                            name = catName,
                            icon = icon,
                            color = colorHex,
                            monthlyBudget = if (catFlow == FlowType.OUT) budget else null
                        )
                    )
                } else {
                    scope.launch {
                        val createdId = onAddCategory(
                            catName,
                            catFlow,
                            icon,
                            colorHex,
                            if (catFlow == FlowType.OUT) budget else null
                        )
                        if (createdId != null && createdId > 0L) {
                            selectedCategoryId = createdId
                            userManuallyPickedCategory = true
                        }
                    }
                }
                showAddCategoryDialog = false
                editingCategoryTarget = null
            }
        )
    }

    if (deletingCategoryTarget != null) {
        val cat = deletingCategoryTarget!!
        AlertDialog(
            onDismissRequest = { deletingCategoryTarget = null },
            title = { Text("Hapus Kategori?") },
            text = { Text("Kategori '${cat.name}' akan dihapus jika belum digunakan oleh transaksi mana pun.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat)
                        deletingCategoryTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = flowColors.outflow)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategoryTarget = null }) {
                    Text("Batal")
                }
            }
        )
    }
}
