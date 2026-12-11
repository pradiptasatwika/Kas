package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FlowType
import com.example.domain.TransactionWithDetails
import com.example.ui.KasFloUiState
import com.example.ui.components.CategoryVisuals
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.tr
import com.example.util.FormatUtils

@Composable
fun HistoryScreen(
    uiState: KasFloUiState,
    onOpenBookSwitcher: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFlowFilterChange: (String?) -> Unit,
    onCategoryFilterChange: (Long?) -> Unit,
    onPeriodScopeToggle: (Boolean) -> Unit,
    onTransactionClick: (TransactionWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val currency = uiState.activeBook?.currency ?: "IDR"
    val filters = uiState.historyFilters
    var showCategoryDropdown by remember { mutableStateOf(false) }

    val selectableCategories = when (filters.flowType) {
        FlowType.IN -> uiState.inCategories
        FlowType.OUT -> uiState.outCategories
        else -> uiState.allCategories
    }
    val selectedCategory = selectableCategories.firstOrNull { it.id == filters.categoryId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(12.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = tr("Riwayat Transaksi", "Transaction History"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr(
                        "${uiState.filteredHistoryCount} transaksi ditampilkan",
                        "${uiState.filteredHistoryCount} transactions shown"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = flowColors.subtleText
                )
            }
            Surface(
                onClick = onOpenBookSwitcher,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, flowColors.cardBorder),
                modifier = Modifier.testTag("history_book_switcher")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = stringResource(R.string.cd_switch_book),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = uiState.activeBook?.name ?: "Kas Harian",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = flowColors.subtleText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Instant Search Bar
        OutlinedTextField(
            value = filters.query,
            onValueChange = onQueryChange,
            placeholder = { Text(tr("Cari catatan, kategori, atau nominal...", "Search notes, category, or amount...")) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = flowColors.subtleText
                )
            },
            trailingIcon = {
                if (filters.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input")
        )

        Spacer(Modifier.height(10.dp))

        // Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HistoryFilterChip(
                label = tr("Semua", "All"),
                selected = filters.flowType == null,
                selectedColor = MaterialTheme.colorScheme.primary,
                onClick = { onFlowFilterChange(null) },
                testTag = "filter_flow_all"
            )
            HistoryFilterChip(
                label = tr("Masuk (IN)", "Income (IN)"),
                selected = filters.flowType == FlowType.IN,
                selectedColor = flowColors.inflow,
                onClick = { onFlowFilterChange(FlowType.IN) },
                testTag = "filter_flow_in"
            )
            HistoryFilterChip(
                label = tr("Keluar (OUT)", "Expense (OUT)"),
                selected = filters.flowType == FlowType.OUT,
                selectedColor = flowColors.outflow,
                onClick = { onFlowFilterChange(FlowType.OUT) },
                testTag = "filter_flow_out"
            )

            // Category selector dropdown chip
            Box {
                Surface(
                    onClick = { showCategoryDropdown = true },
                    shape = RoundedCornerShape(50),
                    color = if (selectedCategory != null) {
                        CategoryVisuals.parseColor(selectedCategory.color).copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selectedCategory != null) CategoryVisuals.parseColor(selectedCategory.color)
                        else flowColors.cardBorder
                    ),
                    modifier = Modifier.testTag("filter_category_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = null,
                            tint = if (selectedCategory != null) CategoryVisuals.parseColor(selectedCategory.color)
                            else flowColors.subtleText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = selectedCategory?.name ?: tr("Semua Kategori", "All Categories"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selectedCategory != null) CategoryVisuals.parseColor(selectedCategory.color)
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                DropdownMenu(
                    expanded = showCategoryDropdown,
                    onDismissRequest = { showCategoryDropdown = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(tr("Semua Kategori", "All Categories")) },
                        onClick = {
                            onCategoryFilterChange(null)
                            showCategoryDropdown = false
                        }
                    )
                    selectableCategories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            leadingIcon = {
                                val c = CategoryVisuals.parseColor(cat.color)
                                Icon(
                                    imageVector = CategoryVisuals.iconForKey(cat.icon),
                                    contentDescription = null,
                                    tint = c,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                onCategoryFilterChange(cat.id)
                                showCategoryDropdown = false
                            }
                        )
                    }
                }
            }

            // Period scope chip
            HistoryFilterChip(
                label = if (filters.limitToSelectedPeriod) uiState.periodFilter.displayLabel(uiState.language) else tr("Semua Waktu", "All Time"),
                selected = filters.limitToSelectedPeriod,
                selectedColor = MaterialTheme.colorScheme.secondary,
                onClick = { onPeriodScopeToggle(!filters.limitToSelectedPeriod) },
                testTag = "filter_period_scope"
            )
        }

        Spacer(Modifier.height(12.dp))

        if (uiState.historyGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = tr("Tidak ada transaksi ditemukan", "No transactions found"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (filters.query.isNotBlank() || filters.flowType != null || filters.categoryId != null) {
                            tr(
                                "Coba ubah kata kunci pencarian atau filter periode.",
                                "Try adjusting your search keywords or period filter."
                            )
                        } else {
                            tr(
                                "Tekan tombol + di pojok kanan bawah untuk mencatat transaksi pertama.",
                                "Tap the + button in the bottom corner to record your first transaction."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = flowColors.subtleText
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.historyGroups, key = { it.date }) { group ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, flowColors.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(vertical = 8.dp)) {
                            // Daily header with daily net badge
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.displayDate,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val netColor = when {
                                    group.netAmount > 0L -> flowColors.inflow
                                    group.netAmount < 0L -> flowColors.outflow
                                    else -> flowColors.subtleText
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(netColor.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatRupiah(
                                            group.netAmount,
                                            showPlusSign = true,
                                            currency = currency
                                        ),
                                        style = MoneyRowStyle,
                                        color = netColor
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = flowColors.cardBorder.copy(alpha = 0.7f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )

                            group.items.forEachIndexed { idx, item ->
                                TransactionRowItem(
                                    item = item,
                                    currency = currency,
                                    onClick = { onTransactionClick(item) }
                                )
                                if (idx < group.items.lastIndex) {
                                    HorizontalDivider(
                                        color = flowColors.cardBorder.copy(alpha = 0.45f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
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

@Composable
private fun HistoryFilterChip(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val flowColors = LocalFlowColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) selectedColor else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) selectedColor else flowColors.cardBorder),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
        )
    }
}
