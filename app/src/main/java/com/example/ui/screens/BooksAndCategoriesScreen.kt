package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.domain.BookWithStats
import com.example.ui.KasFloUiState
import com.example.ui.components.BudgetProgressRow
import com.example.ui.components.CategoryVisuals
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.tr
import com.example.util.FormatUtils

@Composable
fun BooksAndCategoriesScreen(
    uiState: KasFloUiState,
    initialSubTab: Int = 0,
    onSelectBook: (Long) -> Unit,
    onAddBook: (name: String, openingBalance: Long, currency: String) -> Unit,
    onUpdateBook: (BookEntity) -> Unit,
    onArchiveBook: (BookEntity, Boolean) -> Unit,
    onAddCategory: (name: String, flowType: String, icon: String, color: String, monthlyBudget: Long?) -> Unit,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    var selectedSubTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var categoryFlowTab by remember { mutableStateOf(FlowType.OUT) }

    var editingBook by remember { mutableStateOf<BookEntity?>(null) }
    var showAddBookDialog by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val currency = uiState.activeBook?.currency ?: "IDR"
    val budgetByCategoryId = remember(uiState.budgetProgress) {
        uiState.budgetProgress.associateBy { it.category.id }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = tr("Buku Kas & Kategori", "Cash Books & Categories"),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = tr(
                "Pisahkan pos keuangan dan atur batas anggaran bulanan",
                "Organize your cash accounts and manage monthly budgets"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText
        )
        Spacer(Modifier.height(12.dp))

        // Segmented Sub-Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SubTabPill(
                label = tr("Buku Kas (${uiState.activeBooks.size})", "Cash Books (${uiState.activeBooks.size})"),
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manage_tab_books")
            )
            SubTabPill(
                label = tr("Kategori & Anggaran", "Categories & Budgets"),
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manage_tab_categories")
            )
        }

        Spacer(Modifier.height(14.dp))

        if (selectedSubTab == 0) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = { showAddBookDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("add_book_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Tambah Buku Kas Baru", "Add New Cash Book"))
                    }
                }

                items(uiState.activeBooks, key = { it.book.id }) { stats ->
                    BookCardItem(
                        stats = stats,
                        isActive = stats.book.id == uiState.activeBook?.id,
                        hideBalance = uiState.hideBalance,
                        onSelect = { onSelectBook(stats.book.id) },
                        onEdit = { editingBook = stats.book },
                        onToggleArchive = { onArchiveBook(stats.book, true) }
                    )
                }

                if (uiState.archivedBooks.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "Buku Diarsipkan (${uiState.archivedBooks.size})",
                                "Archived Books (${uiState.archivedBooks.size})"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = flowColors.subtleText
                        )
                    }
                    items(uiState.archivedBooks, key = { it.book.id }) { stats ->
                        BookCardItem(
                            stats = stats,
                            isActive = false,
                            hideBalance = uiState.hideBalance,
                            onSelect = { onArchiveBook(stats.book, false) },
                            onEdit = { editingBook = stats.book },
                            onToggleArchive = { onArchiveBook(stats.book, false) }
                        )
                    }
                }
            }
        } else {
            // Categories & Monthly Budget Management
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { categoryFlowTab = FlowType.OUT },
                    shape = RoundedCornerShape(50),
                    color = if (categoryFlowTab == FlowType.OUT) flowColors.outflow else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (categoryFlowTab == FlowType.OUT) flowColors.outflow else flowColors.cardBorder),
                    modifier = Modifier.testTag("cat_filter_out")
                ) {
                    Text(
                        text = tr("Uang Keluar (${uiState.outCategories.size})", "Expense (${uiState.outCategories.size})"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (categoryFlowTab == FlowType.OUT) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
                Surface(
                    onClick = { categoryFlowTab = FlowType.IN },
                    shape = RoundedCornerShape(50),
                    color = if (categoryFlowTab == FlowType.IN) flowColors.inflow else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (categoryFlowTab == FlowType.IN) flowColors.inflow else flowColors.cardBorder),
                    modifier = Modifier.testTag("cat_filter_in")
                ) {
                    Text(
                        text = tr("Uang Masuk (${uiState.inCategories.size})", "Income (${uiState.inCategories.size})"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (categoryFlowTab == FlowType.IN) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            val shownCategories = if (categoryFlowTab == FlowType.OUT) uiState.outCategories else uiState.inCategories

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = { showAddCategoryDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("add_category_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (categoryFlowTab == FlowType.OUT) tr("Tambah Kategori Pengeluaran", "Add Expense Category")
                            else tr("Tambah Kategori Pemasukan", "Add Income Category")
                        )
                    }
                }

                items(shownCategories, key = { it.id }) { cat ->
                    val catColor = CategoryVisuals.parseColor(cat.color)
                    val budgetStatus = budgetByCategoryId[cat.id]

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, flowColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(catColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryVisuals.iconForKey(cat.icon),
                                        contentDescription = cat.name,
                                        tint = catColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (cat.flowType == FlowType.OUT) {
                                            val budget = cat.monthlyBudget ?: 0L
                                            if (budget > 0L) {
                                                tr(
                                                    "Anggaran: ${FormatUtils.formatRupiah(budget, currency = currency)}/bln",
                                                    "Budget: ${FormatUtils.formatRupiah(budget, currency = currency)}/mo"
                                                )
                                            } else {
                                                tr("Belum ada batas anggaran bulanan", "No monthly budget limit")
                                            }
                                        } else {
                                            tr("Kategori Uang Masuk", "Income Category")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = flowColors.subtleText
                                    )
                                }
                                IconButton(
                                    onClick = { editingCategory = cat },
                                    modifier = Modifier.testTag("edit_category_${cat.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.cd_edit),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { deletingCategory = cat },
                                    modifier = Modifier.testTag("delete_category_${cat.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete),
                                        tint = flowColors.outflow
                                    )
                                }
                            }

                            if (budgetStatus != null) {
                                Spacer(Modifier.height(10.dp))
                                BudgetProgressRow(item = budgetStatus, currency = currency)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBookDialog || editingBook != null) {
        BookFormDialog(
            initialBook = editingBook,
            onDismiss = {
                showAddBookDialog = false
                editingBook = null
            },
            onConfirm = { name, openingBalance, curr ->
                val target = editingBook
                if (target != null) {
                    onUpdateBook(
                        target.copy(
                            name = name,
                            openingBalance = openingBalance,
                            currency = curr
                        )
                    )
                } else {
                    onAddBook(name, openingBalance, curr)
                }
                showAddBookDialog = false
                editingBook = null
            }
        )
    }

    if (showAddCategoryDialog || editingCategory != null) {
        CategoryFormDialog(
            initialCategory = editingCategory,
            defaultFlowType = categoryFlowTab,
            currency = currency,
            onDismiss = {
                showAddCategoryDialog = false
                editingCategory = null
            },
            onConfirm = { name, flow, icon, colorHex, budget ->
                val target = editingCategory
                if (target != null) {
                    onUpdateCategory(
                        target.copy(
                            name = name,
                            icon = icon,
                            color = colorHex,
                            monthlyBudget = if (flow == FlowType.OUT) budget else null
                        )
                    )
                } else {
                    onAddCategory(name, flow, icon, colorHex, if (flow == FlowType.OUT) budget else null)
                }
                showAddCategoryDialog = false
                editingCategory = null
            }
        )
    }

    if (deletingCategory != null) {
        val cat = deletingCategory!!
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text(tr("Hapus Kategori?", "Delete Category?")) },
            text = {
                Text(
                    tr(
                        "Kategori '${cat.name}' akan dihapus jika belum digunakan oleh transaksi mana pun.",
                        "Category '${cat.name}' will be deleted if not used by any transaction."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat)
                        deletingCategory = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = flowColors.outflow)
                ) {
                    Text(tr("Hapus", "Delete"))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun BookCardItem(
    stats: BookWithStats,
    isActive: Boolean,
    hideBalance: Boolean = false,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val book = stats.book
    Surface(
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("book_card_${book.id}"),
        shape = RoundedCornerShape(20.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else flowColors.cardBorder
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = book.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isActive) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = tr("Aktif", "Active"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                    Text(
                        text = if (hideBalance) {
                            tr(
                                "${stats.transactionCount} transaksi • Saldo awal ${FormatUtils.formatMaskedRupiah(book.currency, dots = 5)}",
                                "${stats.transactionCount} tx • Opening ${FormatUtils.formatMaskedRupiah(book.currency, dots = 5)}"
                            )
                        } else {
                            tr(
                                "${stats.transactionCount} transaksi • Saldo awal ${FormatUtils.formatCompactRupiah(book.openingBalance, book.currency)}",
                                "${stats.transactionCount} tx • Opening ${FormatUtils.formatCompactRupiah(book.openingBalance, book.currency)}"
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = flowColors.subtleText
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onToggleArchive) {
                    Icon(
                        imageVector = if (book.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        contentDescription = stringResource(if (book.isArchived) R.string.cd_unarchive else R.string.cd_archive),
                        tint = flowColors.subtleText
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Saldo Saat Ini", "Current Balance"),
                    style = MaterialTheme.typography.labelMedium,
                    color = flowColors.subtleText
                )
                Text(
                    text = if (hideBalance) {
                        FormatUtils.formatMaskedRupiah(currency = book.currency, dots = 7)
                    } else {
                        FormatUtils.formatRupiah(stats.currentBalance, currency = book.currency)
                    },
                    style = MoneyRowStyle,
                    color = if (hideBalance || stats.currentBalance >= 0L) MaterialTheme.colorScheme.onSurface else flowColors.outflow
                )
            }
        }
    }
}

@Composable
private fun SubTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else LocalFlowColors.current.subtleText
        )
    }
}

@Composable
fun BookFormDialog(
    initialBook: BookEntity?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, openingBalance: Long, currency: String) -> Unit
) {
    var name by remember(initialBook) { mutableStateOf(initialBook?.name ?: "") }
    var openingBalance by remember(initialBook) { mutableLongStateOf(initialBook?.openingBalance ?: 0L) }
    var currency by remember(initialBook) { mutableStateOf(initialBook?.currency ?: "IDR") }
    val currencies = listOf("IDR", "USD", "SGD", "MYR", "EUR")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialBook != null) tr("Ubah Buku Kas", "Edit Cash Book") else tr("Buku Kas Baru", "New Cash Book")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Nama Buku Kas", "Cash Book Name")) },
                    placeholder = { Text(tr("Misal: Kas Harian, Tabungan, Project", "e.g., Daily Cash, Savings, Project")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("book_name_input")
                )
                OutlinedTextField(
                    value = if (openingBalance == 0L) "" else FormatUtils.formatPlainInteger(openingBalance),
                    onValueChange = { openingBalance = FormatUtils.parseIntegerDigits(it) },
                    label = { Text(tr("Saldo Awal (bilangan bulat)", "Opening Balance (whole number)")) },
                    prefix = { Text("${FormatUtils.currencySymbol(currency)} ") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("book_opening_balance_input")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("Mata Uang", "Currency"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        currencies.forEach { code ->
                            val selected = currency == code
                            Surface(
                                onClick = { currency = code },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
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
                onClick = { onConfirm(name.trim(), openingBalance, currency) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_book_confirm")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryFormDialog(
    initialCategory: CategoryEntity?,
    defaultFlowType: String,
    currency: String,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onConfirm: (name: String, flowType: String, icon: String, colorHex: String, monthlyBudget: Long?) -> Unit
) {
    val flowType = initialCategory?.flowType ?: defaultFlowType
    var name by remember(initialCategory) { mutableStateOf(initialCategory?.name ?: "") }
    var selectedIcon by remember(initialCategory) { mutableStateOf(initialCategory?.icon ?: "category") }
    var selectedColor by remember(initialCategory) { mutableStateOf(initialCategory?.color ?: "#059669") }
    var monthlyBudget by remember(initialCategory) { mutableLongStateOf(initialCategory?.monthlyBudget ?: 0L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialCategory != null) tr("Ubah Kategori", "Edit Category")
                else if (flowType == FlowType.OUT) tr("Kategori Keluar Baru", "New Expense Category")
                else tr("Kategori Masuk Baru", "New Income Category")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr("Nama Kategori", "Category Name")) },
                    placeholder = { Text(tr("Misal: Kopi, Gaji, Investasi", "e.g., Coffee, Salary, Investments")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                if (flowType == FlowType.OUT) {
                    OutlinedTextField(
                        value = if (monthlyBudget == 0L) "" else FormatUtils.formatPlainInteger(monthlyBudget),
                        onValueChange = { monthlyBudget = FormatUtils.parseIntegerDigits(it) },
                        label = { Text(tr("Batas Anggaran Bulanan (opsional)", "Monthly Budget Limit (optional)")) },
                        prefix = { Text("${FormatUtils.currencySymbol(currency)} ") },
                        placeholder = { Text(tr("Kosongkan jika tanpa batas", "Leave blank for no limit")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_budget_input")
                    )
                }

                Text(tr("Pilih Warna", "Pick Color"), style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryVisuals.availableColorHexes.forEach { hex ->
                        val color = CategoryVisuals.parseColor(hex)
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = tr("Dipilih", "Selected"),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Text(tr("Pilih Ikon", "Pick Icon"), style = MaterialTheme.typography.labelMedium)
                val previewColor = CategoryVisuals.parseColor(selectedColor)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryVisuals.availableIcons.forEach { option ->
                        val isSelected = selectedIcon == option.key
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) previewColor.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.dp,
                                    color = if (isSelected) previewColor else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedIcon = option.key },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = if (isSelected) previewColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.trim(),
                        flowType,
                        selectedIcon,
                        selectedColor,
                        monthlyBudget.takeIf { it > 0L }
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_category_confirm")
            ) {
                Text(tr("Simpan", "Save"))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialCategory != null && onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = LocalFlowColors.current.outflow
                        ),
                        modifier = Modifier.testTag("dialog_delete_category_button")
                    ) {
                        Text(tr("Hapus", "Delete"))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        }
    )
}
