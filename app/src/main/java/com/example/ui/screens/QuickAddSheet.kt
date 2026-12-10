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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.local.TransactionEntity
import com.example.data.ocr.ScannedTransactionPrefill
import com.example.ui.components.CategoryVisuals
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.tr
import com.example.util.AmountExpressionEvaluator
import com.example.util.AmountExpressionVisualTransformation
import com.example.util.DateUtils
import com.example.util.FormatUtils
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddTransactionSheet(
    activeBooks: List<BookEntity>,
    initialBookId: Long,
    inCategories: List<CategoryEntity>,
    outCategories: List<CategoryEntity>,
    initialFlowType: String = FlowType.OUT,
    editingTransaction: TransactionEntity? = null,
    scannedPrefill: ScannedTransactionPrefill? = null,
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

    LaunchedEffect(flowType, visibleCategories) {
        if (visibleCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = visibleCategories.firstOrNull()?.id ?: 0L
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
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
                    .padding(horizontal = 20.dp),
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
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (editingTransaction == null && onOpenReceiptScanner != null) {
                        Surface(
                            onClick = onOpenReceiptScanner,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.testTag("quick_add_scan_receipt_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close)
                        )
                    }
                }
            }

            // Scrollable Form Body (shrinks gracefully when soft keyboard opens while keeping Save button visible)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
            // Step 1: IN / OUT toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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

            Spacer(Modifier.height(14.dp))

            // Step 2: Calculator-Enabled Amount Input + Operator Bar + Quick Shortcuts
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = accentColor.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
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
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            amountInput = AmountExpressionEvaluator.sanitizeInput(raw)
                        },
                        placeholder = {
                            Text(
                                text = tr("0 atau 25000+20000", "0 or 25000+20000"),
                                style = MaterialTheme.typography.titleMedium,
                                color = flowColors.subtleText.copy(alpha = 0.5f)
                            )
                        },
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_add_amount_input")
                    )

                    Spacer(Modifier.height(8.dp))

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
                                    modifier = Modifier.padding(vertical = 8.dp),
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
                                modifier = Modifier.padding(vertical = 8.dp),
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
                                modifier = Modifier.padding(vertical = 8.dp),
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

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickAmounts.forEach { (delta, label) ->
                            Surface(
                                onClick = {
                                    amountInput = AmountExpressionEvaluator.appendQuickDelta(amountInput, delta)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, flowColors.cardBorder),
                                modifier = Modifier.testTag("quick_amount_$delta")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Step 3: Visual Category Picker (Editable Inline!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("Pilih Kategori", "Select Category"),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                visibleCategories.forEach { cat ->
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
                        shape = RoundedCornerShape(14.dp),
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
                        modifier = Modifier.testTag("category_chip_${cat.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(catColor.copy(alpha = if (isSelected) 0.25f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = CategoryVisuals.iconForKey(cat.icon),
                                    contentDescription = cat.name,
                                    tint = catColor,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected && !isEditingCategories) catColor else MaterialTheme.colorScheme.onSurface
                            )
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
                                        .testTag("quick_edit_category_${cat.id}"),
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

                // Inline "+ Baru" chip to add a custom category immediately
                Surface(
                    onClick = { showAddCategoryDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("quick_add_new_category_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = tr("Tambah kategori baru", "Add new category"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr("Kategori Baru", "New Category"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Date, Book, and Receipt quick chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, flowColors.cardBorder),
                    modifier = Modifier.testTag("quick_add_date_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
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
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, flowColors.cardBorder),
                        modifier = Modifier.testTag("quick_add_book_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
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
                    shape = RoundedCornerShape(12.dp),
                    color = if (attachmentPath != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(
                        1.dp,
                        if (attachmentPath != null) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                    ),
                    modifier = Modifier.testTag("quick_add_receipt_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = stringResource(R.string.cd_attach_receipt),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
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
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        AsyncImage(
                            model = previewFile,
                            contentDescription = stringResource(R.string.cd_receipt_preview),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth()
                        )
                        IconButton(
                            onClick = { attachmentPath = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_remove_receipt),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Optional short note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(tr("Catatan singkat (opsional)", "Short note (optional)")) },
                placeholder = { Text(tr("Misal: Kopi susu, Gaji bulanan, Token listrik", "e.g., Iced coffee, Monthly salary, Electricity")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_add_note_input")
            )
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
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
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
            .clip(RoundedCornerShape(13.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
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
