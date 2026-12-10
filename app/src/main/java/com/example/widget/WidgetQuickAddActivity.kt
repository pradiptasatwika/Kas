package com.example.widget

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AppPreferences
import com.example.data.local.AppearanceConfig
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.local.InOutFlowDatabase
import com.example.data.local.ReceiptStorage
import com.example.data.repository.InOutFlowRepository
import com.example.domain.BookWithStats
import com.example.domain.CashflowCalculator
import com.example.ui.components.CategoryVisuals
import com.example.ui.theme.InOutFlowTheme
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.tr
import com.example.util.AmountExpressionEvaluator
import com.example.util.AmountExpressionVisualTransformation
import com.example.util.DateUtils
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class FloatingOverlayMode {
    data class QuickAdd(val token: Long, val initialFlow: String) : FloatingOverlayMode()
    data class PickScope(val token: Long) : FloatingOverlayMode()
}

private data class FloatingOverlayData(
    val isLoading: Boolean = true,
    val appearance: AppearanceConfig = AppearanceConfig(),
    val activeBooks: List<BookWithStats> = emptyList(),
    val activeBookId: Long? = null,
    val widgetScope: String = AppPreferences.SCOPE_ACTIVE_BOOK,
    val inCategories: List<CategoryEntity> = emptyList(),
    val outCategories: List<CategoryEntity> = emptyList()
)

class WidgetQuickAddActivity : ComponentActivity() {

    private val overlayMode = MutableStateFlow<FloatingOverlayMode>(
        FloatingOverlayMode.QuickAdd(System.nanoTime(), FlowType.OUT)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseOverlayIntent(intent)

        val database = InOutFlowDatabase.getInstance(applicationContext)
        val preferences = AppPreferences(applicationContext)
        val receiptStorage = ReceiptStorage(applicationContext)
        val repository = InOutFlowRepository(database, preferences, receiptStorage)

        setContent {
            val mode by overlayMode.collectAsStateWithLifecycle()
            var data by remember { mutableStateOf(FloatingOverlayData()) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(mode) {
                val loaded = withContext(Dispatchers.IO) {
                    repository.ensureInitialized()
                    val dao = database.dao()
                    val books = dao.getAllBooksOnce()
                    val txList = dao.getAllTransactionsOnce()
                    val categories = dao.getAllCategoriesOnce()
                    val activeBookId = preferences.activeBookId.first()
                    val appearance = preferences.appearanceConfig.first()
                    val widgetScope = preferences.widgetBalanceScope.first()
                    val stats = CashflowCalculator.calculateBookStats(books, txList)
                        .filter { !it.book.isArchived }
                    FloatingOverlayData(
                        isLoading = false,
                        appearance = appearance,
                        activeBooks = stats,
                        activeBookId = activeBookId,
                        widgetScope = widgetScope,
                        inCategories = categories.filter { it.flowType == FlowType.IN },
                        outCategories = categories.filter { it.flowType == FlowType.OUT }
                    )
                }
                data = loaded
            }

            BackHandler { finishCleanly() }

            InOutFlowTheme(
                themeMode = data.appearance.themeMode,
                themePreset = data.appearance.themePreset,
                fontOption = data.appearance.fontOption,
                fontSize = data.appearance.fontSize,
                language = data.appearance.language
            ) {
                // Transparent scrim — tapping outside closes floating window straight back to Home Screen
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finishCleanly() }
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (data.isLoading) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 12.dp
                        ) {
                            Box(
                                modifier = Modifier.padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            }
                        }
                    } else {
                        // Prevent scrim clicks inside the floating card
                        Box(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        ) {
                            when (val activeMode = mode) {
                                is FloatingOverlayMode.QuickAdd -> FloatingQuickAddCard(
                                    data = data,
                                    initialFlow = activeMode.initialFlow,
                                    onDismiss = { finishCleanly() },
                                    onSave = { bookId, categoryId, flowType, amount, note ->
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                repository.saveTransaction(
                                                    existingId = null,
                                                    bookId = bookId,
                                                    categoryId = categoryId,
                                                    flowType = flowType,
                                                    amount = amount,
                                                    txDate = DateUtils.todayIso(),
                                                    note = note,
                                                    attachmentPath = null
                                                )
                                                KasFloWidgetProvider.refreshAllSuspend(applicationContext)
                                            }
                                            val lang = data.appearance.language
                                            val label = if (flowType == FlowType.IN) {
                                                tr(lang, "Uang masuk", "Income")
                                            } else {
                                                tr(lang, "Uang keluar", "Expense")
                                            }
                                            val savedSuffix = tr(lang, "tersimpan", "saved")
                                            Toast.makeText(
                                                applicationContext,
                                                "$label ${FormatUtils.formatRupiah(amount)} $savedSuffix",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            finishCleanly()
                                        }
                                    }
                                )

                                is FloatingOverlayMode.PickScope -> FloatingBalanceScopeCard(
                                    data = data,
                                    onDismiss = { finishCleanly() },
                                    onSelectScope = { newScope ->
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                repository.setWidgetBalanceScope(newScope)
                                                KasFloWidgetProvider.refreshAllSuspend(applicationContext)
                                            }
                                            finishCleanly()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseOverlayIntent(intent)
    }

    private fun parseOverlayIntent(intent: Intent?) {
        overlayMode.value = when (intent?.action) {
            KasFloWidgetProvider.ACTION_WIDGET_PICK_SCOPE -> {
                FloatingOverlayMode.PickScope(System.nanoTime())
            }
            else -> {
                val rawFlow = intent?.getStringExtra(KasFloWidgetProvider.EXTRA_QUICK_ADD_FLOW) ?: FlowType.OUT
                val flow = if (rawFlow == FlowType.IN) FlowType.IN else FlowType.OUT
                FloatingOverlayMode.QuickAdd(System.nanoTime(), flow)
            }
        }
    }

    private fun finishCleanly() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}

@Composable
private fun FloatingQuickAddCard(
    data: FloatingOverlayData,
    initialFlow: String,
    onDismiss: () -> Unit,
    onSave: (bookId: Long, categoryId: Long, flowType: String, amount: Long, note: String) -> Unit
) {
    val flowColors = LocalFlowColors.current
    val books = data.activeBooks.map { it.book }
    val pinnedWidgetBookId = AppPreferences.parseBookId(data.widgetScope)
    val defaultBookId = pinnedWidgetBookId?.takeIf { id -> books.any { it.id == id } }
        ?: data.activeBookId?.takeIf { id -> books.any { it.id == id } }
        ?: books.firstOrNull()?.id
        ?: 0L

    var flowType by remember(initialFlow) { mutableStateOf(initialFlow) }
    var selectedBookId by remember(defaultBookId) { mutableLongStateOf(defaultBookId) }
    var amountInput by remember { mutableStateOf("") }
    val evaluatedAmount = remember(amountInput) { AmountExpressionEvaluator.evaluate(amountInput) }
    val resolvedAmount = evaluatedAmount.value
    val amountVisualTransformation = remember { AmountExpressionVisualTransformation() }
    var note by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var showBookMenu by remember { mutableStateOf(false) }

    val categories = if (flowType == FlowType.IN) data.inCategories else data.outCategories
    var selectedCategoryId by remember(flowType, categories) {
        mutableLongStateOf(categories.firstOrNull()?.id ?: 0L)
    }

    val selectedBook: BookEntity? = books.firstOrNull { it.id == selectedBookId } ?: books.firstOrNull()
    val currency = selectedBook?.currency ?: "IDR"
    val accentColor by animateColorAsState(
        targetValue = if (flowType == FlowType.IN) flowColors.inflow else flowColors.outflow,
        label = "floatingFlowAccent"
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder),
        shadowElevation = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floating_widget_quick_add_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            // Header: Title + Book Selector Pill + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tr("Catat Cepat", "Quick Add"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (selectedBook != null) {
                        Box {
                            Surface(
                                onClick = { showBookMenu = true },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, flowColors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = selectedBook.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = flowColors.subtleText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showBookMenu,
                                onDismissRequest = { showBookMenu = false }
                            ) {
                                books.forEach { book ->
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
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("Tutup", "Close"),
                        tint = flowColors.subtleText
                    )
                }
            }

            // Flow Type Switcher (Uang Masuk / Uang Keluar)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isIn = flowType == FlowType.IN
                Surface(
                    onClick = { flowType = FlowType.IN },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isIn) flowColors.inflow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("floating_toggle_in")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = null,
                            tint = if (isIn) Color.White else flowColors.subtleText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tr("Uang Masuk", "Income"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isIn) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    onClick = { flowType = FlowType.OUT },
                    shape = RoundedCornerShape(14.dp),
                    color = if (!isIn) flowColors.outflow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("floating_toggle_out")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = null,
                            tint = if (!isIn) Color.White else flowColors.subtleText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tr("Uang Keluar", "Expense"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (!isIn) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Calculator-Enabled Nominal Input + Operator Bar + Quick Shortcut Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw -> amountInput = AmountExpressionEvaluator.sanitizeInput(raw) },
                    label = {
                        Text(
                            tr(
                                "Nominal (${FormatUtils.currencySymbol(currency)} • bisa + − × ÷)",
                                "Amount (${FormatUtils.currencySymbol(currency)} • supports + − × ÷)"
                            )
                        )
                    },
                    prefix = {
                        Text(
                            text = "${FormatUtils.currencySymbol(currency)} ",
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                    },
                    trailingIcon = if (evaluatedAmount.isExpression && evaluatedAmount.isValid) {
                        {
                            Surface(
                                onClick = { amountInput = resolvedAmount.toString() },
                                shape = RoundedCornerShape(8.dp),
                                color = accentColor.copy(alpha = 0.16f),
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text(
                                    text = "= ${FormatUtils.formatPlainInteger(resolvedAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else null,
                    supportingText = if (!evaluatedAmount.errorMessage.isNullOrBlank()) {
                        {
                            Text(
                                text = evaluatedAmount.errorMessage,
                                color = flowColors.outflow
                            )
                        }
                    } else null,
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
                        .testTag("floating_amount_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf('+' to "+", '-' to "−", '×' to "×", '÷' to "÷").forEach { (opChar, label) ->
                        Surface(
                            onClick = {
                                amountInput = AmountExpressionEvaluator.appendOperatorToken(amountInput, opChar)
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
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
                        shape = RoundedCornerShape(9.dp),
                        color = if (evaluatedAmount.isExpression && evaluatedAmount.isValid) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier.weight(1f)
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
                        shape = RoundedCornerShape(9.dp),
                        color = flowColors.outflowContainer.copy(alpha = 0.65f),
                        modifier = Modifier.weight(0.9f)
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
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    10_000L to "+10rb",
                    25_000L to "+25rb",
                    50_000L to "+50rb",
                    100_000L to "+100rb",
                    500_000L to "+500rb"
                ).forEach { (delta, label) ->
                    Surface(
                        onClick = {
                            amountInput = AmountExpressionEvaluator.appendQuickDelta(amountInput, delta)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Compact Visual Category Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val selected = cat.id == selectedCategoryId
                    val catColor = CategoryVisuals.parseColor(cat.color)
                    Surface(
                        onClick = { selectedCategoryId = cat.id },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) catColor.copy(alpha = 0.18f) else Color.Transparent,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) catColor else flowColors.cardBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryVisuals.iconForKey(cat.icon),
                                contentDescription = cat.name,
                                tint = catColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) catColor else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Compact Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(tr("Catatan (opsional)", "Note (optional)")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            }

            // Sticky Save Button pinned above keyboard -> Writes to Room + Syncs Widget + Closes cleanly
            HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.8f))
            val canSave = evaluatedAmount.isValid && resolvedAmount > 0L && selectedBookId > 0L && selectedCategoryId > 0L && !isSaving
            val baseLabel = if (flowType == FlowType.IN) tr("Simpan Masuk", "Save Income") else tr("Simpan Keluar", "Save Expense")
            val buttonLabel = if (canSave) {
                "$baseLabel • ${FormatUtils.formatRupiah(resolvedAmount, currency = currency)}"
            } else {
                if (flowType == FlowType.IN) tr("Simpan Uang Masuk", "Save Income") else tr("Simpan Uang Keluar", "Save Expense")
            }
            Button(
                onClick = {
                    if (canSave) {
                        isSaving = true
                        onSave(selectedBookId, selectedCategoryId, flowType, resolvedAmount, note)
                    }
                },
                enabled = canSave,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(48.dp)
                    .testTag("floating_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = buttonLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingBalanceScopeCard(
    data: FloatingOverlayData,
    onDismiss: () -> Unit,
    onSelectScope: (String) -> Unit
) {
    val flowColors = LocalFlowColors.current
    val combinedTotal = data.activeBooks.sumOf { it.currentBalance }
    val primaryCurrency = data.activeBooks.firstOrNull()?.book?.currency ?: "IDR"
    val currentActiveBook = data.activeBooks.firstOrNull { it.book.id == data.activeBookId }
        ?: data.activeBooks.firstOrNull()

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder),
        shadowElevation = 16.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("floating_widget_scope_picker")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("Pilih Total Saldo Widget", "Select Widget Balance"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Otomatis sinkron dengan aplikasi KasFlo", "Automatically syncs with the KasFlo app"),
                        style = MaterialTheme.typography.bodySmall,
                        color = flowColors.subtleText
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = tr("Tutup", "Close"),
                        tint = flowColors.subtleText
                    )
                }
            }

            // Option 1: Total All Active Books
            ScopeOptionRow(
                title = tr(
                    "Total Semua Buku Aktif (${data.activeBooks.size})",
                    "All Active Books (${data.activeBooks.size})"
                ),
                subtitle = FormatUtils.formatRupiah(combinedTotal, currency = primaryCurrency),
                icon = Icons.Rounded.AllInclusive,
                selected = data.widgetScope == AppPreferences.SCOPE_ALL_BOOKS,
                onClick = { onSelectScope(AppPreferences.SCOPE_ALL_BOOKS) }
            )

            // Option 2: Follow Active Book in App
            ScopeOptionRow(
                title = tr("Ikuti Buku Aktif di Aplikasi", "Follow Active Book in App"),
                subtitle = if (currentActiveBook != null) {
                    "${currentActiveBook.book.name} • ${FormatUtils.formatRupiah(currentActiveBook.currentBalance, currency = currentActiveBook.book.currency)}"
                } else {
                    tr("Otomatis mengikuti pilihan buku di aplikasi", "Automatically follows the active book in the app")
                },
                icon = Icons.Rounded.Sync,
                selected = data.widgetScope == AppPreferences.SCOPE_ACTIVE_BOOK,
                onClick = { onSelectScope(AppPreferences.SCOPE_ACTIVE_BOOK) }
            )

            if (data.activeBooks.isNotEmpty()) {
                HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.7f))
                Text(
                    text = tr("Atau kunci ke buku tertentu:", "Or pin to a specific book:"),
                    style = MaterialTheme.typography.labelSmall,
                    color = flowColors.subtleText
                )

                data.activeBooks.forEach { item ->
                    val scopeKey = AppPreferences.bookScope(item.book.id)
                    ScopeOptionRow(
                        title = item.book.name,
                        subtitle = FormatUtils.formatRupiah(item.currentBalance, currency = item.book.currency),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        selected = data.widgetScope == scopeKey,
                        onClick = { onSelectScope(scopeKey) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScopeOptionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else flowColors.subtleText,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = tr("Dipilih", "Selected"),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
