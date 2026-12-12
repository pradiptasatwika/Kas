package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.local.TransactionEntity
import com.example.data.ocr.ScannedTransactionPrefill
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.InteractiveSpotlightOverlay
import com.example.ui.components.ProvideSpotlightRegistry
import com.example.ui.components.SpotlightStep
import com.example.ui.components.SpotlightTargetId
import com.example.ui.components.spotlightTarget
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.tr
import com.example.util.AmountExpressionEvaluator
import com.example.util.AmountExpressionVisualTransformation
import com.example.util.DateUtils
import com.example.util.FormatUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddTransactionSheet(
    activeBooks: List<BookEntity>,
    initialBookId: Long,
    inCategories: List<CategoryEntity>,
    outCategories: List<CategoryEntity>,
    initialFlowType: String = FlowType.OUT,
    editingTransaction: TransactionEntity? = null,
    scannedPrefill: ScannedTransactionPrefill? = null,
    inputTutorialCompleted: Boolean? = true,
    onCompleteInputTutorial: () -> Unit = {},
    onOpenReceiptScanner: (() -> Unit)? = null,
    onImportReceipt: suspend (Uri) -> String?,
    onAddCategory: suspend (name: String, flowType: String, icon: String, color: String, monthlyBudget: Long?) -> Long?,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onSave: (
        existingId: Long?,
        bookId: Long,
        categoryId: Long,
        flowType: String,
        amount: Long,
        txDate: String,
        note: String,
        attachmentPath: String?,
        previousAttachmentPath: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val formScrollState = rememberScrollState()

    var flowType by remember(editingTransaction, scannedPrefill, initialFlowType) {
        mutableStateOf(editingTransaction?.flowType ?: scannedPrefill?.flowType ?: initialFlowType)
    }
    var amountInput by remember(editingTransaction, scannedPrefill) {
        mutableStateOf(
            (editingTransaction?.amount ?: scannedPrefill?.amount)
                ?.takeIf { it > 0L }
                ?.toString()
                ?: ""
        )
    }
    val evaluatedAmount = remember(amountInput) {
        AmountExpressionEvaluator.evaluate(amountInput)
    }
    val resolvedAmount = evaluatedAmount.value
    val amountVisualTransformation = remember { AmountExpressionVisualTransformation() }
    var selectedBookId by remember(editingTransaction, initialBookId) {
        mutableLongStateOf(editingTransaction?.bookId ?: initialBookId)
    }
    val visibleCategories = if (flowType == FlowType.IN) inCategories else outCategories
    var selectedCategoryId by remember(editingTransaction, scannedPrefill, initialFlowType) {
        mutableLongStateOf(
            editingTransaction?.categoryId
                ?: scannedPrefill?.categoryId?.takeIf { id -> visibleCategories.any { it.id == id } }
                ?: visibleCategories.firstOrNull()?.id
                ?: 0L
        )
    }
    var txDate by remember(editingTransaction, scannedPrefill) {
        mutableStateOf(editingTransaction?.txDate ?: scannedPrefill?.txDate ?: DateUtils.todayIso())
    }
    var note by remember(editingTransaction, scannedPrefill) {
        mutableStateOf(editingTransaction?.note ?: scannedPrefill?.note ?: "")
    }
    var attachmentPath by remember(editingTransaction, scannedPrefill) {
        mutableStateOf(editingTransaction?.attachmentPath ?: scannedPrefill?.attachmentPath)
    }
    var isImportingReceipt by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showBookMenu by remember { mutableStateOf(false) }
    var isEditingCategories by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategoryTarget by remember { mutableStateOf<CategoryEntity?>(null) }
    var showInputTutorial by remember { mutableStateOf(false) }
    var inputTutorialIndex by remember { mutableIntStateOf(0) }
    var autoTriggeredInputTutorial by remember { mutableStateOf(false) }
    var scrollContentCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var scrollViewportHeightPx by remember { mutableIntStateOf(0) }
    val categoryScrollState = rememberScrollState()
    val categoryChipLeftPositions = remember { mutableMapOf<Long, Float>() }

    val finishInputTutorial: () -> Unit = {
        showInputTutorial = false
        onCompleteInputTutorial()
    }

    LaunchedEffect(inputTutorialCompleted, editingTransaction, scannedPrefill) {
        if (
            inputTutorialCompleted == false &&
            editingTransaction == null &&
            scannedPrefill == null &&
            !autoTriggeredInputTutorial
        ) {
            autoTriggeredInputTutorial = true
            focusManager.clearFocus()
            keyboardController?.hide()
            inputTutorialIndex = 0
            showInputTutorial = true
        }
    }

    LaunchedEffect(flowType, visibleCategories) {
        if (visibleCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = visibleCategories.firstOrNull()?.id ?: 0L
        }
    }

    LaunchedEffect(selectedCategoryId, visibleCategories.size) {
        val targetX = categoryChipLeftPositions[selectedCategoryId]
        if (targetX != null) {
            val desiredX = (targetX - 48f).toInt().coerceIn(0, categoryScrollState.maxValue)
            categoryScrollState.animateScrollTo(desiredX)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isImportingReceipt = true
                val savedPath = onImportReceipt(uri)
                if (savedPath != null) {
                    attachmentPath = savedPath
                }
                isImportingReceipt = false
            }
        }
    }

    val isIn = flowType == FlowType.IN
    val accentColor by animateColorAsState(
        targetValue = if (isIn) flowColors.inflow else flowColors.outflow,
        label = "quickAddAccent"
    )
    val selectedBook = activeBooks.firstOrNull { it.id == selectedBookId } ?: activeBooks.firstOrNull()
    val currency = selectedBook?.currency ?: "IDR"

    val quickAmounts = listOf(
        10_000L to "+10rb",
        25_000L to "+25rb",
        50_000L to "+50rb",
        100_000L to "+100rb",
        500_000L to "+500rb"
    )

    val canShowScanButton = editingTransaction == null && onOpenReceiptScanner != null
    val inputSpotlightSteps = buildList {
        if (canShowScanButton) {
            add(
                SpotlightStep(
                    targetId = SpotlightTargetId.INPUT_SCAN_RECEIPT,
                    title = tr("Scan Nota Otomatis (Offline)", "Auto Receipt Scanner (Offline)"),
                    description = tr(
                        "Arahkan kamera ke struk belanja atau pilih dari galeri. KasFlo otomatis mengenali nama toko, daftar barang, kategori, dan totalnya.",
                        "Point the camera at a receipt or pick from gallery. KasFlo auto-detects store, items, category, and total."
                    ),
                    actionHint = tr("Berjalan 100% offline tanpa internet", "Runs 100% offline with zero internet"),
                    icon = Icons.Rounded.DocumentScanner,
                    cornerRadiusDp = 24f,
                    extraPaddingDp = 6f,
                    interactiveActionLabel = tr("Buka Scanner Nota Sekarang", "Open Receipt Scanner Now"),
                    onInteractiveAction = {
                        finishInputTutorial()
                        onOpenReceiptScanner?.invoke()
                    }
                )
            )
        }
        add(
            SpotlightStep(
                targetId = SpotlightTargetId.INPUT_FLOW_TOGGLE,
                title = tr("Pilih Uang Keluar atau Masuk", "Choose Expense or Income"),
                description = tr(
                    "Tentukan apakah transaksi ini Uang Keluar (OUT) atau Uang Masuk (IN). Warna aksen dan pilihan kategori menyesuaikan otomatis.",
                    "Pick Expense (OUT) or Income (IN). Form accent colors and category options update automatically."
                ),
                actionHint = tr("Tap tombol di bawah untuk mencoba ganti tipe", "Tap below to try switching type live"),
                icon = Icons.Rounded.SwapHoriz,
                cornerRadiusDp = 18f,
                extraPaddingDp = 6f,
                interactiveActionLabel = if (isIn) {
                    tr("Coba Ubah ke Uang Keluar", "Try Switch to Expense")
                } else {
                    tr("Coba Ubah ke Uang Masuk", "Try Switch to Income")
                },
                onInteractiveAction = {
                    flowType = if (isIn) FlowType.OUT else FlowType.IN
                }
            )
        )
        add(
            SpotlightStep(
                targetId = SpotlightTargetId.INPUT_AMOUNT_CALC,
                title = tr("Nominal & Kalkulator Belanja", "Amount & Inline Calculator"),
                description = tr(
                    "Ketik angka atau langsung hitung dengan tombol (+ − × ÷ = C). Chip +10rb hingga +500rb menambah nominal dalam 1 sentuhan.",
                    "Type an amount or calculate inline with (+ − × ÷ = C). Quick chips (+10rb to +500rb) add amounts in one tap."
                ),
                actionHint = tr("Praktis untuk menjumlahkan beberapa item sekaligus", "Handy for adding multiple items together"),
                icon = Icons.Rounded.Calculate,
                cornerRadiusDp = 20f,
                extraPaddingDp = 6f,
                interactiveActionLabel = if (amountInput == "25000+15000") {
                    tr("Hitung Hasilnya (= Rp 40.000)", "Evaluate Result (= Rp 40,000)")
                } else {
                    tr("Coba Isi: 25.000 + 15.000", "Try Fill: 25,000 + 15,000")
                },
                onInteractiveAction = {
                    amountInput = if (amountInput == "25000+15000") "40000" else "25000+15000"
                }
            )
        )
        add(
            SpotlightStep(
                targetId = SpotlightTargetId.INPUT_CATEGORY_PICKER,
                title = tr("Pilih, Edit & Tambah Kategori", "Select, Edit & Add Category"),
                description = tr(
                    "Geser daftar 2 baris ini untuk memilih kategori, tekan 'Edit' untuk mengubah nama/ikon/anggaran, atau tap '+ Baru' untuk kategori kustom.",
                    "Swipe this 2-row strip to pick a category, tap 'Edit' to update name/icon/budget, or tap '+ New' for a custom one."
                ),
                actionHint = tr("Kategori kustom juga otomatis dipakai saat Scan Nota", "Custom categories are also matched by Receipt Scan"),
                icon = Icons.Rounded.Category,
                cornerRadiusDp = 16f,
                extraPaddingDp = 6f,
                interactiveActionLabel = if (visibleCategories.size > 1) {
                    tr("Coba Ganti Kategori", "Try Next Category")
                } else null,
                onInteractiveAction = if (visibleCategories.size > 1) {
                    {
                        val curIdx = visibleCategories.indexOfFirst { it.id == selectedCategoryId }
                        val nextCat = visibleCategories[(curIdx + 1) % visibleCategories.size]
                        selectedCategoryId = nextCat.id
                    }
                } else null
            )
        )
        add(
            SpotlightStep(
                targetId = SpotlightTargetId.INPUT_META_CHIPS,
                title = tr("Tanggal, Buku Kas & Lampiran Struk", "Date, Cash Book & Receipt"),
                description = tr(
                    "Ganti tanggal bila mencatat transaksi lama, pilih buku kas tujuan, atau lampirkan foto bukti struk dari galeri.",
                    "Change the date for backdated entries, choose the target cash book, or attach a receipt photo."
                ),
                actionHint = tr("Pilih foto memakai Photo Picker tanpa izin galeri penuh", "Uses privacy-safe Photo Picker without broad storage permission"),
                icon = Icons.Rounded.CalendarToday,
                cornerRadiusDp = 14f,
                extraPaddingDp = 6f
            )
        )
        add(
            SpotlightStep(
                targetId = SpotlightTargetId.INPUT_NOTE_FIELD,
                title = tr("Catatan Singkat (Opsional)", "Short Note (Optional)"),
                description = tr(
                    "Tulis keterangan seperti nama toko atau detail barang agar mudah dicari kembali di tab Riwayat.",
                    "Write a store name or item detail so it is easy to search later in History."
                ),
                actionHint = tr("Lanjut untuk melihat tombol Simpan", "Next to see the Save button"),
                icon = Icons.Rounded.EventNote,
                cornerRadiusDp = 16f,
                extraPaddingDp = 6f
            )
        )
        add(
            SpotlightStep(
                targetId = SpotlightTargetId.INPUT_SAVE_BUTTON,
                title = tr("Simpan Transaksi", "Save Transaction"),
                description = tr(
                    "Tombol simpan selalu menempel di bawah meski keyboard aktif. Saldo buku kas dan Widget Layar Utama otomatis diperbarui.",
                    "The save button stays pinned even when the keyboard is open. Your book balance and Home Widget update automatically."
                ),
                actionHint = tr("Tutorial input selesai — selamat mencatat!", "Input tutorial complete — ready to save!"),
                icon = Icons.Rounded.Check,
                cornerRadiusDp = 18f,
                extraPaddingDp = 6f
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        ProvideSpotlightRegistry { inputSpotlightRegistry ->
        val activeInputStepTargetId = inputSpotlightSteps.getOrNull(
            inputTutorialIndex.coerceIn(0, inputSpotlightSteps.lastIndex.coerceAtLeast(0))
        )?.targetId

        LaunchedEffect(showInputTutorial, activeInputStepTargetId) {
            if (showInputTutorial && activeInputStepTargetId != null) {
                if (activeInputStepTargetId == SpotlightTargetId.INPUT_SCAN_RECEIPT ||
                    activeInputStepTargetId == SpotlightTargetId.INPUT_FLOW_TOGGLE
                ) {
                    formScrollState.animateScrollTo(0)
                } else if (activeInputStepTargetId != SpotlightTargetId.INPUT_SAVE_BUTTON) {
                    delay(40)
                    val targetCoords = inputSpotlightRegistry.coordinatesOf(activeInputStepTargetId)
                    val parentCoords = scrollContentCoords
                    if (targetCoords != null && parentCoords != null && targetCoords.isAttached && parentCoords.isAttached) {
                        val relY = parentCoords.localPositionOf(targetCoords, Offset.Zero).y
                        val desiredScroll = (relY - scrollViewportHeightPx * 0.25f)
                            .toInt()
                            .coerceIn(0, formScrollState.maxValue)
                        formScrollState.animateScrollTo(desiredScroll)
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Fixed Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTransaction != null) {
                        tr("Ubah Transaksi", "Edit Transaction")
                    } else {
                        tr("Catat Cepat", "Quick Add")
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (canShowScanButton) {
                        Surface(
                            onClick = { onOpenReceiptScanner?.invoke() },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .spotlightTarget(SpotlightTargetId.INPUT_SCAN_RECEIPT)
                                .testTag("quick_add_scan_receipt_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DocumentScanner,
                                    contentDescription = stringResource(R.string.cd_scan_receipt),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = tr("Scan Nota", "Scan Receipt"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            inputTutorialIndex = 0
                            showInputTutorial = true
                        },
                        modifier = Modifier.testTag("quick_add_help_tutorial")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.cd_open_input_tutorial),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close)
                        )
                    }
                }
            }

            // Compact 1-Page Form Body (scrolls automatically only when soft keyboard opens or on tiny screens)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .onSizeChanged { scrollViewportHeightPx = it.height }
                    .verticalScroll(formScrollState)
                    .onGloballyPositioned { scrollContentCoords = it }
                    .padding(horizontal = 16.dp)
                    .padding(top = 2.dp, bottom = 10.dp)
            ) {
            // Step 1: IN / OUT toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .spotlightTarget(SpotlightTargetId.INPUT_FLOW_TOGGLE)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                FlowTogglePill(
                    label = tr("Uang Keluar (OUT)", "Expense (OUT)"),
                    icon = Icons.Rounded.ArrowUpward,
                    selected = !isIn,
                    activeColor = flowColors.outflow,
                    onClick = { flowType = FlowType.OUT },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_flow_out")
                )
                FlowTogglePill(
                    label = tr("Uang Masuk (IN)", "Income (IN)"),
                    icon = Icons.Rounded.ArrowDownward,
                    selected = isIn,
                    activeColor = flowColors.inflow,
                    onClick = { flowType = FlowType.IN },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("toggle_flow_in")
                )
            }

            Spacer(Modifier.height(10.dp))

            // Step 2: Calculator-Enabled Amount Input + Operator Bar + Quick Shortcuts
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .spotlightTarget(SpotlightTargetId.INPUT_AMOUNT_CALC),
                shape = RoundedCornerShape(18.dp),
                color = accentColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tr("Nominal • bisa hitung (+ − × ÷)", "Amount • calculator (+ − × ÷)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = flowColors.subtleText
                            )
                        }
                        if (evaluatedAmount.isExpression && evaluatedAmount.isValid) {
                            Surface(
                                onClick = { amountInput = resolvedAmount.toString() },
                                shape = RoundedCornerShape(8.dp),
                                color = accentColor.copy(alpha = 0.16f),
                                modifier = Modifier.testTag("quick_add_apply_calc_result")
                            ) {
                                Text(
                                    text = "= ${FormatUtils.formatRupiah(resolvedAmount, currency = currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        } else if (!evaluatedAmount.errorMessage.isNullOrBlank()) {
                            Text(
                                text = evaluatedAmount.errorMessage,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = flowColors.outflow
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    val amountFieldStyle = MoneyDisplayStyle.copy(
                        fontSize = 24.sp,
                        lineHeight = 28.sp,
                        color = accentColor
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${FormatUtils.currencySymbol(currency)} ",
                                style = amountFieldStyle
                            )
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (amountInput.isEmpty()) {
                                    Text(
                                        text = tr("0 atau 25000+20000", "0 or 25000+20000"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = flowColors.subtleText.copy(alpha = 0.5f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = amountInput,
                                    onValueChange = { raw ->
                                        amountInput = AmountExpressionEvaluator.sanitizeInput(raw)
                                    },
                                    textStyle = amountFieldStyle,
                                    cursorBrush = SolidColor(accentColor),
                                    visualTransformation = amountVisualTransformation,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (evaluatedAmount.isExpression && evaluatedAmount.isValid) {
                                                amountInput = resolvedAmount.toString()
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_add_amount_input")
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(7.dp))

                    // Inline 1-tap Calculator Operator Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val operators = listOf(
                            '+' to "+",
                            '-' to "−",
                            '×' to "×",
                            '÷' to "÷"
                        )
                        operators.forEach { (opChar, opLabel) ->
                            Surface(
                                onClick = {
                                    amountInput = AmountExpressionEvaluator.appendOperatorToken(amountInput, opChar)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_op_$opChar")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = opLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                if (evaluatedAmount.isValid && resolvedAmount > 0L) {
                                    amountInput = resolvedAmount.toString()
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (evaluatedAmount.isExpression && evaluatedAmount.isValid) {
                                accentColor
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("calc_op_equals")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "=",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (evaluatedAmount.isExpression && evaluatedAmount.isValid) {
                                        Color.White
                                    } else {
                                        flowColors.subtleText
                                    }
                                )
                            }
                        }

                        Surface(
                            onClick = { amountInput = "" },
                            shape = RoundedCornerShape(10.dp),
                            color = flowColors.outflowContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("calc_op_clear")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "C",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = flowColors.outflow
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(7.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickAmounts.forEach { (delta, label) ->
                            Surface(
                                onClick = {
                                    amountInput = AmountExpressionEvaluator.appendQuickDelta(amountInput, delta)
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, flowColors.cardBorder),
                                modifier = Modifier.testTag("quick_amount_$delta")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Step 3: Compact 2-Row Horizontal Category Picker (Editable Inline!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .spotlightTarget(SpotlightTargetId.INPUT_CATEGORY_PICKER)
            ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Pilih Kategori", "Select Category"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isEditingCategories) {
                        Text(
                            text = tr(
                                "Ketuk kategori untuk ubah atau hapus",
                                "Tap a category to edit or delete"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showAddCategoryDialog = true },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("quick_add_new_category_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = tr("Tambah kategori baru", "Add new category"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = tr("Baru", "New"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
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
                        modifier = Modifier.testTag("quick_add_toggle_edit_categories")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isEditingCategories) Icons.Rounded.Check else Icons.Rounded.Edit,
                                contentDescription = if (isEditingCategories) {
                                    tr("Selesai ubah kategori", "Done editing categories")
                                } else {
                                    tr("Ubah daftar kategori", "Edit category list")
                                },
                                tint = if (isEditingCategories) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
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

            Spacer(Modifier.height(8.dp))

            val topRowCategories = remember(visibleCategories) {
                visibleCategories.filterIndexed { index, _ -> index % 2 == 0 }
            }
            val bottomRowCategories = remember(visibleCategories) {
                visibleCategories.filterIndexed { index, _ -> index % 2 == 1 }
            }
            val categoryRowModifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(categoryScrollState)

            Column(
                modifier = categoryRowModifier,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(topRowCategories, bottomRowCategories)
                    .filter { it.isNotEmpty() }
                    .forEach { rowCategories ->
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            rowCategories.forEach { cat ->
                                val isSelected = cat.id == selectedCategoryId
                                val catColor = CategoryVisuals.parseColor(cat.color)
                                Surface(
                                    onClick = {
                                        if (isEditingCategories) {
                                            editingCategoryTarget = cat
                                        } else {
                                            selectedCategoryId = cat.id
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected && !isEditingCategories) {
                                        catColor.copy(alpha = 0.16f)
                                    } else if (isEditingCategories) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected || isEditingCategories) 1.5.dp else 1.dp,
                                        color = if (isEditingCategories) {
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                        } else if (isSelected) {
                                            catColor
                                        } else {
                                            flowColors.cardBorder
                                        }
                                    ),
                                    modifier = Modifier
                                        .onGloballyPositioned { coords ->
                                            val parent = scrollContentCoords
                                            if (coords.isAttached && parent != null && parent.isAttached) {
                                                // Track chip X within scrollable strip via categoryScrollState offset + screen X relative to sheet
                                                categoryChipLeftPositions[cat.id] =
                                                    parent.localPositionOf(coords, Offset.Zero).x + categoryScrollState.value
                                            }
                                        }
                                        .testTag("category_chip_${cat.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(catColor.copy(alpha = if (isSelected) 0.25f else 0.14f)),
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
                                            color = if (isSelected && !isEditingCategories) catColor else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        if (isEditingCategories || isSelected) {
                                            Spacer(Modifier.width(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isEditingCategories) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                        else catColor.copy(alpha = 0.16f)
                                                    )
                                                    .clickable { editingCategoryTarget = cat }
                                                    .testTag("quick_edit_category_${cat.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = tr("Ubah ${cat.name}", "Edit ${cat.name}"),
                                                    tint = if (isEditingCategories) MaterialTheme.colorScheme.primary else catColor,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
            }
            }

            Spacer(Modifier.height(10.dp))

            // Date, Book, and Receipt quick chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .spotlightTarget(SpotlightTargetId.INPUT_META_CHIPS)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(11.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, flowColors.cardBorder),
                    modifier = Modifier.testTag("quick_add_date_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (txDate == DateUtils.todayIso()) tr("Hari Ini", "Today") else DateUtils.formatShortDate(txDate),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Box {
                    Surface(
                        onClick = { showBookMenu = true },
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, flowColors.cardBorder),
                        modifier = Modifier.testTag("quick_add_book_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = selectedBook?.name ?: tr("Buku Kas", "Cash Book"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showBookMenu,
                        onDismissRequest = { showBookMenu = false }
                    ) {
                        activeBooks.forEach { book ->
                            DropdownMenuItem(
                                text = { Text(book.name) },
                                onClick = {
                                    selectedBookId = book.id
                                    showBookMenu = false
                                }
                            )
                        }
                    }
                }

                Surface(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(11.dp),
                    color = if (attachmentPath != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (attachmentPath != null) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                    ),
                    modifier = Modifier.testTag("quick_add_receipt_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = stringResource(R.string.cd_attach_receipt),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when {
                                isImportingReceipt -> tr("Menyimpan...", "Saving...")
                                attachmentPath != null -> tr("Ganti Struk", "Change Receipt")
                                else -> tr("Bukti/Struk", "Receipt")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!attachmentPath.isNullOrBlank()) {
                val previewFile = remember(attachmentPath) { File(attachmentPath!!) }
                if (previewFile.exists()) {
                    Spacer(Modifier.height(7.dp))
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = previewFile,
                                contentDescription = stringResource(R.string.cd_receipt_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(7.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr("Struk terlampir", "Receipt attached"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { attachmentPath = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_remove_receipt),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Optional compact short note
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, flowColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .spotlightTarget(SpotlightTargetId.INPUT_NOTE_FIELD)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventNote,
                        contentDescription = null,
                        tint = flowColors.subtleText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (note.isEmpty()) {
                            Text(
                                text = tr("Catatan singkat (opsional) — misal: Kopi susu", "Short note (optional) — e.g., Iced coffee"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = flowColors.subtleText.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = note,
                            onValueChange = { note = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(accentColor),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_add_note_input")
                        )
                    }
                }
            }
            }

            // Step 4: Sticky Save Footer (always stays visible right above soft keyboard!)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.8f))
                    val canSave = evaluatedAmount.isValid && resolvedAmount > 0L && selectedCategoryId > 0L && !isImportingReceipt
                    val saveChangesText = tr("Simpan Perubahan", "Save Changes")
                    val saveTxText = tr("Simpan Transaksi", "Save Transaction")
                    val saveLabel = when {
                        editingTransaction != null && canSave ->
                            "$saveChangesText • ${FormatUtils.formatRupiah(resolvedAmount, currency = currency)}"
                        editingTransaction != null -> saveChangesText
                        canSave ->
                            "$saveTxText • ${FormatUtils.formatRupiah(resolvedAmount, currency = currency)}"
                        else -> saveTxText
                    }
                    Button(
                        onClick = {
                            val catId = if (selectedCategoryId > 0L) selectedCategoryId
                            else visibleCategories.firstOrNull()?.id ?: 0L
                            if (evaluatedAmount.isValid && resolvedAmount > 0L && catId > 0L && selectedBookId > 0L) {
                                onSave(
                                    editingTransaction?.id,
                                    selectedBookId,
                                    catId,
                                    flowType,
                                    resolvedAmount,
                                    txDate,
                                    note,
                                    attachmentPath,
                                    editingTransaction?.attachmentPath
                                )
                                onDismiss()
                            }
                        },
                        enabled = canSave,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .spotlightTarget(SpotlightTargetId.INPUT_SAVE_BUTTON)
                            .testTag("save_transaction_button")
                    ) {
                        Text(
                            text = saveLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (showInputTutorial) {
            InteractiveSpotlightOverlay(
                steps = inputSpotlightSteps,
                registry = inputSpotlightRegistry,
                currentIndex = inputTutorialIndex,
                onIndexChange = { inputTutorialIndex = it },
                onFinish = { finishInputTutorial() },
                useSystemBarsPadding = false,
                testTagPrefix = "input_spotlight",
                modifier = Modifier.matchParentSize()
            )
        }
        }
        }
    }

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
                ) {
                    Text(tr("Pilih", "Select"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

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

@Composable
private fun FlowTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeColor else Color.Transparent,
        label = "pillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "pillContent"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
