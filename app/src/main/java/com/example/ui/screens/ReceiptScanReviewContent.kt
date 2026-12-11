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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import com.example.data.ocr.ScannedTransactionBatchItem
import com.example.ui.components.CategoryVisuals
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.tr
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
    onBatchSubmit: (List<ScannedTransactionBatchItem>) -> Unit,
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
    var autoItemCategoryIds by remember(parsed) {
        mutableStateOf(parsed.lineItems.associate { it.id to it.suggestedCategoryId })
    }
    var isBatchMode by remember(parsed) {
        mutableStateOf(parsed.lineItems.size >= 2)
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
    var pendingCategoryFlow by remember { mutableStateOf(FlowType.OUT) }
    var creatingCategoryForItemId by remember { mutableStateOf<Int?>(null) }

    // Inline Item Edit / Add / Category Picker states
    var editingItemTarget by remember { mutableStateOf<ReceiptLineItem?>(null) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var categoryPickerItem by remember { mutableStateOf<ReceiptLineItem?>(null) }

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

    fun resolveCategoryForItem(item: ReceiptLineItem): CategoryEntity? {
        val cats = if (item.flowType == FlowType.IN) inCategories else outCategories
        return cats.firstOrNull { it.id == item.suggestedCategoryId }
            ?: ReceiptOcrParser.suggestCategoryForText(item.label, item.flowType, cats)
            ?: cats.firstOrNull()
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
        autoItemCategoryIds = reparsed.lineItems.associate { it.id to it.suggestedCategoryId }
        isBatchMode = reparsed.lineItems.size >= 2
        if (reparsed.lineItems.isNotEmpty()) previewTab = 1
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
                            text = tr("Preview Hasil Scan", "Scan Result Preview"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val selectedValidItems = itemsState.filter { it.selected && it.amount > 0L && it.label.isNotBlank() }
                        Text(
                            text = when {
                                isBatchMode && itemsState.isNotEmpty() ->
                                    tr(
                                        "Mode banyak item (${selectedValidItems.size}/${itemsState.size} dipilih) • bisa diedit",
                                        "Multi-item mode (${selectedValidItems.size}/${itemsState.size} selected) • editable"
                                    )
                                activeParsed.detectedAmount != null && activeParsed.usedHighContrastPass ->
                                    tr("Kontras tinggi • semua hasil bisa diedit", "High contrast • all fields editable")
                                activeParsed.detectedAmount != null && activeParsed.isHandwrittenListLikely ->
                                    tr("Daftar catatan (${itemsState.size} item) • bisa diedit", "Itemized list (${itemsState.size} items) • editable")
                                activeParsed.detectedAmount != null ->
                                    tr("Terbaca offline • cek & edit bila perlu", "Scanned offline • review & edit if needed")
                                else ->
                                    tr("Nominal belum terdeteksi — edit teks atau ketik manual", "Amount not detected — edit text or type manually")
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
                                    contentDescription = tr("Perbesar foto nota", "Zoom receipt photo"),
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
                                            text = tr("Foto Ulang", "Retake"),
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
                                            text = tr("Galeri", "Gallery"),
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
                                            tr("Scan Ulang Mode Normal", "Rescan in Normal Mode")
                                        } else {
                                            tr("Tingkatkan Kontras (Struk Pudar / Tulisan)", "Boost Contrast (Faded / Handwritten)")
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

                // 1b. Detected Receipt & Resi Details Card (Store, Address, Phone, Resi/Struk, Time, Breakdown)
                DetectedReceiptDetailsCard(
                    parsed = activeParsed,
                    currency = currency,
                    showApplyNoteAction = !isBatchMode || itemsState.isEmpty(),
                    onApplyToNote = { detailNote -> note = detailNote }
                )

                // Mode Switcher: Simpan Banyak Item (Checklist) vs Simpan 1 Total
                if (itemsState.isNotEmpty()) {
                    val selectedItemsCount = itemsState.count { it.selected && it.amount > 0L }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, flowColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(
                                    true,
                                    tr("Banyak Item ($selectedItemsCount)", "Multi-Item ($selectedItemsCount)"),
                                    Icons.Rounded.Checklist
                                ),
                                Triple(
                                    false,
                                    tr("1 Total Nota", "Single Total"),
                                    Icons.AutoMirrored.Rounded.ReceiptLong
                                )
                            ).forEach { (batchOption, label, icon) ->
                                val selected = isBatchMode == batchOption
                                Surface(
                                    onClick = {
                                        isBatchMode = batchOption
                                        if (batchOption) previewTab = 1
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag(if (batchOption) "scanner_mode_batch" else "scanner_mode_single")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isBatchMode && itemsState.isNotEmpty()) {
                    val selectedItems = itemsState.filter { it.selected && it.amount > 0L }
                    val outSum = selectedItems.filter { it.flowType == FlowType.OUT }.sumOf { it.amount }
                    val inSum = selectedItems.filter { it.flowType == FlowType.IN }.sumOf { it.amount }
                    val allChecked = itemsState.isNotEmpty() && itemsState.all { it.selected }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr(
                                            "${selectedItems.size} dari ${itemsState.size} item dipilih",
                                            "${selectedItems.size} of ${itemsState.size} items selected"
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (activeParsed.merchantOrTitle.isNotBlank()) {
                                        Text(
                                            text = activeParsed.merchantOrTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = flowColors.subtleText
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { showDatePicker = true },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, flowColors.cardBorder),
                                    modifier = Modifier.testTag("scanner_batch_date_chip")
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
                                            text = if (txDate == DateUtils.todayIso()) tr("Hari Ini", "Today") else DateUtils.formatShortDate(txDate),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    if (outSum > 0L || inSum == 0L) {
                                        Text(
                                            text = if (inSum > 0L) {
                                                "${tr("Keluar", "Expense")}: ${FormatUtils.formatRupiah(outSum, currency = currency)}"
                                            } else {
                                                FormatUtils.formatRupiah(outSum, currency = currency)
                                            },
                                            style = MoneyDisplayStyle,
                                            color = flowColors.outflow
                                        )
                                    }
                                    if (inSum > 0L) {
                                        Text(
                                            text = "${tr("Masuk", "Income")}: +${FormatUtils.formatRupiah(inSum, currency = currency)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = flowColors.inflow
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        val nextChecked = !allChecked
                                        itemsState = itemsState.map { it.copy(selected = nextChecked) }
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("scanner_batch_select_all")
                                ) {
                                    Text(
                                        text = if (allChecked) tr("Hapus Pilihan", "Clear All") else tr("Pilih Semua", "Select All"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 2. Flow Type & Editable Nominal Card (Single-Total Mode)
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
                                Triple(FlowType.OUT, tr("Uang Keluar", "Expense"), Icons.Rounded.ArrowUpward),
                                Triple(FlowType.IN, tr("Uang Masuk", "Income"), Icons.Rounded.ArrowDownward)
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
                            label = { Text(tr("Nominal (bisa diedit / hitung + − × ÷)", "Amount (editable / calculator + − × ÷)")) },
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
                                    text = tr("Angka lain di nota (ketuk untuk ganti):", "Other numbers found (tap to switch):"),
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
                                        text = tr("Kategori", "Category"),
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
                                        text = tr(
                                            "Ketuk kategori untuk ubah nama, ikon, warna, atau hapus",
                                            "Tap a category to edit its name, icon, color, or delete it"
                                        ),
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
                                            text = if (txDate == DateUtils.todayIso()) tr("Hari Ini", "Today") else DateUtils.formatShortDate(txDate),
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
                                            contentDescription = if (isEditingCategories) {
                                                tr("Selesai ubah kategori", "Done editing categories")
                                            } else {
                                                tr("Edit kategori", "Edit categories")
                                            },
                                            tint = if (isEditingCategories) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = if (isEditingCategories) tr("Selesai", "Done") else tr("Edit", "Edit"),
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
                                                contentDescription = tr("Auto Kategori", "Auto Category"),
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
                                                    contentDescription = tr("Ubah ${cat.name}", "Edit ${cat.name}"),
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
                                            contentDescription = tr("Tambah kategori baru", "Add new category"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = tr("Kategori Baru", "New Category"),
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
                            label = { Text(tr("Catatan / Nama Toko", "Note / Merchant Name")) },
                            placeholder = { Text(tr("Misal: Indomaret, Belanja Pasar, Kopi", "e.g., Grocery Store, Market, Coffee")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("scanner_note_input")
                        )
                    }
                }
                } // End single-total cards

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
                                text = tr("Hasil Pembacaan Scan (Bisa Diedit)", "Scan Reading Preview (Editable)"),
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
                                1 to tr("Rincian Item (${itemsState.size})", "Line Items (${itemsState.size})"),
                                0 to tr("Teks Bacaan", "OCR Text")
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
                                label = { Text(tr("Teks hasil scan — edit jika ada salah baca", "Scanned text — edit if misread")) },
                                placeholder = {
                                    Text(
                                        tr(
                                            "Belum ada teks terbaca. Anda bisa ketik langsung, misal: Beras 65rb",
                                            "No text detected yet. You can type directly, e.g., Groceries 65k"
                                        )
                                    )
                                },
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
                                        text = if (isOcrTextDirty) {
                                            tr("Terapkan Perubahan & Auto Kategori", "Apply Changes & Auto Category")
                                        } else {
                                            tr("Analisis Ulang Teks", "Re-Analyze Text")
                                        },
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
                                            text = tr("Tambah Item", "Add Item"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                if (!isBatchMode && selectedSum > 0L) {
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
                                            text = tr(
                                                "Pakai Jumlah (${FormatUtils.formatRupiah(selectedSum, currency = currency)})",
                                                "Use Sum (${FormatUtils.formatRupiah(selectedSum, currency = currency)})"
                                            ),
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
                                    text = tr(
                                        "Belum ada rincian item terpisah. Buka tab 'Teks Bacaan' untuk mengedit teks struk atau tambah item manual.",
                                        "No separate line items detected. Open the 'OCR Text' tab to edit scanned text or add items manually."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = flowColors.subtleText,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            } else {
                                itemsState.forEachIndexed { idx, item ->
                                    val resolvedCat = resolveCategoryForItem(item)
                                    val catColor = resolvedCat?.let { CategoryVisuals.parseColor(it.color) }
                                        ?: MaterialTheme.colorScheme.primary
                                    val isItemIn = item.flowType == FlowType.IN
                                    val itemAccent = if (isItemIn) flowColors.inflow else flowColors.outflow
                                    val isItemAuto = resolvedCat != null && resolvedCat.id == autoItemCategoryIds[item.id]

                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (item.selected) {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.14f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (item.selected) flowColors.cardBorder
                                            else flowColors.cardBorder.copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    itemsState = itemsState.toMutableList().also { list ->
                                                        list[idx] = item.copy(selected = !item.selected)
                                                    }
                                                }
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = item.selected,
                                                onCheckedChange = { checked ->
                                                    itemsState = itemsState.toMutableList().also { list ->
                                                        list[idx] = item.copy(selected = checked)
                                                    }
                                                },
                                                modifier = Modifier.testTag("scanner_item_checkbox_${item.id}")
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = item.label,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (item.selected) MaterialTheme.colorScheme.onSurface else flowColors.subtleText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .padding(end = 6.dp)
                                                    )
                                                    Text(
                                                        text = (if (isItemIn) "+" else "") + FormatUtils.formatRupiah(item.amount, currency = currency),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (item.selected) itemAccent else flowColors.subtleText
                                                    )
                                                }

                                                if (item.quantity != 1.0 || item.unit.isNotBlank() || item.unitPrice != null) {
                                                    val qtyFormatted = ReceiptOcrParser.formatQuantity(item.quantity)
                                                    val qtyMeta = buildString {
                                                        append(qtyFormatted)
                                                        if (item.unit.isNotBlank()) {
                                                            append(' ').append(item.unit)
                                                        } else {
                                                            append('x')
                                                        }
                                                        item.unitPrice?.let { up ->
                                                            append(" × ")
                                                            append(FormatUtils.formatRupiah(up, currency = currency))
                                                        }
                                                    }
                                                    Text(
                                                        text = qtyMeta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = flowColors.subtleText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                // Clickable Flow & Per-Item Category Pill
                                                Surface(
                                                    onClick = { categoryPickerItem = item },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = catColor.copy(alpha = if (item.selected) 0.14f else 0.08f),
                                                    border = BorderStroke(0.8.dp, catColor.copy(alpha = 0.35f)),
                                                    modifier = Modifier.testTag("scanner_item_category_${item.id}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (resolvedCat != null) {
                                                            Icon(
                                                                imageVector = CategoryVisuals.iconForKey(resolvedCat.icon),
                                                                contentDescription = null,
                                                                tint = catColor,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                        }
                                                        Text(
                                                            text = buildString {
                                                                append(if (isItemIn) tr("Masuk", "In") else tr("Keluar", "Out"))
                                                                append(" • ")
                                                                append(resolvedCat?.name ?: tr("Pilih Kategori", "Pick Category"))
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = catColor,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (isItemAuto) {
                                                            Spacer(Modifier.width(4.dp))
                                                            Icon(
                                                                imageVector = Icons.Rounded.AutoAwesome,
                                                                contentDescription = tr("Auto Kategori", "Auto Category"),
                                                                tint = catColor,
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                        }
                                                        Spacer(Modifier.width(2.dp))
                                                        Icon(
                                                            imageVector = Icons.Rounded.KeyboardArrowDown,
                                                            contentDescription = null,
                                                            tint = catColor,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = { editingItemTarget = item },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("scanner_edit_item_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = tr("Edit ${item.label}", "Edit ${item.label}"),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    val remaining = itemsState.filterNot { it.id == item.id }
                                                    itemsState = remaining
                                                    if (remaining.isEmpty()) isBatchMode = false
                                                },
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .testTag("scanner_delete_item_${item.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = tr("Hapus ${item.label}", "Delete ${item.label}"),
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
                }

                // 5. Attach receipt toggle (or clear notice when Batch Mode is active)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isBatchMode && itemsState.isNotEmpty()) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(1.dp, flowColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isBatchMode && itemsState.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(
                                        "Foto nota tidak dilampirkan",
                                        "Receipt photo not attached"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr(
                                        "Simpan banyak item otomatis tanpa lampiran foto untuk buku $activeBookName.",
                                        "Multi-item batch save skips photo attachment automatically for book $activeBookName."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = flowColors.subtleText
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Lampirkan foto nota", "Attach receipt photo"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = tr(
                                        "Tersimpan lokal di perangkat untuk buku $activeBookName",
                                        "Saved locally on device for book $activeBookName"
                                    ),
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
                    if (isBatchMode && itemsState.isNotEmpty()) {
                        val batchReadyItems = itemsState.filter { it.selected && it.amount > 0L && it.label.isNotBlank() }
                        val canBatchSave = batchReadyItems.isNotEmpty() && !isSavingAttachment
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isBatchMode = false },
                                enabled = !isSavingAttachment,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("scanner_switch_single_mode")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tr("Mode 1 Total", "1-Total Mode"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = {
                                    val payload = batchReadyItems.map { item ->
                                        val resolvedCat = resolveCategoryForItem(item)
                                        val qtyPrefix = if (item.quantity != 1.0 || item.unit.isNotBlank()) {
                                            val qStr = ReceiptOcrParser.formatQuantity(item.quantity)
                                            if (item.unit.isNotBlank()) "$qStr ${item.unit} " else "${qStr}x "
                                        } else ""
                                        ScannedTransactionBatchItem(
                                            amount = item.amount,
                                            flowType = item.flowType,
                                            categoryId = resolvedCat?.id,
                                            txDate = txDate,
                                            note = "$qtyPrefix${item.label.trim()}".trim()
                                        )
                                    }
                                    onBatchSubmit(payload)
                                },
                                enabled = canBatchSave,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .testTag("scanner_batch_save_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (canBatchSave) {
                                        tr("Simpan ${batchReadyItems.size} Item", "Save ${batchReadyItems.size} Items")
                                    } else {
                                        tr("Pilih Minimal 1 Item", "Select at Least 1 Item")
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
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
                                    text = tr("Edit di Form", "Edit in Form"),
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
                                        text = if (canSave) tr("Simpan Langsung", "Save Directly") else tr("Isi Nominal", "Enter Amount"),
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

    // Edit or Add Scanned Line Item Dialog (with flowType & per-item Auto-Category)
    if (editingItemTarget != null || showAddItemDialog) {
        val target = editingItemTarget
        ReceiptItemEditorDialog(
            target = target,
            currency = currency,
            defaultFlowType = flowType,
            inCategories = inCategories,
            outCategories = outCategories,
            amountVisualTransformation = amountVisualTransformation,
            onDismiss = {
                editingItemTarget = null
                showAddItemDialog = false
            },
            onConfirm = { cleanLabel, amt, qty, unitText, unitPrice, itemFlow, catId, autoMatchedId ->
                val targetCats = if (itemFlow == FlowType.IN) inCategories else outCategories
                val resolvedCat = targetCats.firstOrNull { it.id == catId }
                if (target != null) {
                    itemsState = itemsState.map {
                        if (it.id == target.id) {
                            it.copy(
                                label = cleanLabel,
                                amount = amt,
                                quantity = qty,
                                unit = unitText,
                                unitPrice = unitPrice,
                                flowType = itemFlow,
                                suggestedCategoryId = resolvedCat?.id,
                                suggestedCategoryName = resolvedCat?.name
                            )
                        } else it
                    }
                    autoItemCategoryIds = autoItemCategoryIds + (target.id to autoMatchedId)
                } else {
                    val createdId = nextItemId++
                    itemsState = itemsState + ReceiptLineItem(
                        id = createdId,
                        label = cleanLabel,
                        amount = amt,
                        selected = true,
                        flowType = itemFlow,
                        suggestedCategoryId = resolvedCat?.id,
                        suggestedCategoryName = resolvedCat?.name,
                        quantity = qty,
                        unit = unitText,
                        unitPrice = unitPrice
                    )
                    autoItemCategoryIds = autoItemCategoryIds + (createdId to autoMatchedId)
                    if (itemsState.size >= 2) isBatchMode = true
                }
                editingItemTarget = null
                showAddItemDialog = false
            }
        )
    }

    // Per-Item Quick Flow & Category Picker Dialog
    if (categoryPickerItem != null) {
        val targetItem = categoryPickerItem!!
        ReceiptItemCategoryPickerDialog(
            item = targetItem,
            currency = currency,
            autoCategoryId = autoItemCategoryIds[targetItem.id],
            inCategories = inCategories,
            outCategories = outCategories,
            onDismiss = { categoryPickerItem = null },
            onCreateCategory = { requestedFlow ->
                pendingCategoryFlow = requestedFlow
                creatingCategoryForItemId = targetItem.id
                categoryPickerItem = null
                showAddCategoryDialog = true
            },
            onSelect = { chosenFlow, chosenCat ->
                itemsState = itemsState.map {
                    if (it.id == targetItem.id) {
                        it.copy(
                            flowType = chosenFlow,
                            suggestedCategoryId = chosenCat.id,
                            suggestedCategoryName = chosenCat.name
                        )
                    } else it
                }
                categoryPickerItem = null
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
                ) { Text(tr("Pilih", "Select")) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(tr("Batal", "Cancel")) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Inline Add / Edit Category Dialog (reuses KasFlo's CategoryFormDialog!)
    if (showAddCategoryDialog || editingCategoryTarget != null) {
        val target = editingCategoryTarget
        val itemTargetId = creatingCategoryForItemId
        CategoryFormDialog(
            initialCategory = target,
            defaultFlowType = if (itemTargetId != null) pendingCategoryFlow else flowType,
            currency = currency,
            onDismiss = {
                showAddCategoryDialog = false
                editingCategoryTarget = null
                creatingCategoryForItemId = null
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
                            if (itemTargetId != null) {
                                itemsState = itemsState.map {
                                    if (it.id == itemTargetId) {
                                        it.copy(
                                            flowType = catFlow,
                                            suggestedCategoryId = createdId,
                                            suggestedCategoryName = catName
                                        )
                                    } else it
                                }
                            } else {
                                selectedCategoryId = createdId
                                userManuallyPickedCategory = true
                            }
                        }
                    }
                }
                showAddCategoryDialog = false
                editingCategoryTarget = null
                creatingCategoryForItemId = null
            }
        )
    }

    if (deletingCategoryTarget != null) {
        val cat = deletingCategoryTarget!!
        AlertDialog(
            onDismissRequest = { deletingCategoryTarget = null },
            title = { Text(tr("Hapus Kategori?", "Delete Category?")) },
            text = {
                Text(
                    tr(
                        "Kategori '${cat.name}' akan dihapus jika belum digunakan oleh transaksi mana pun.",
                        "Category '${cat.name}' will be deleted if it is not used by any transactions."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat)
                        deletingCategoryTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = flowColors.outflow)
                ) {
                    Text(tr("Hapus", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategoryTarget = null }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}
