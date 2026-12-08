package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ThemeMode
import com.example.domain.PeriodFilter
import com.example.domain.TransactionWithDetails
import com.example.ui.KasFloUiState
import com.example.ui.components.BudgetProgressRow
import com.example.ui.components.DailyCashflowBarChart
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.InOutComparisonBar
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMetricStyle
import com.example.util.DateUtils
import com.example.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: KasFloUiState,
    onOpenBookSwitcher: () -> Unit,
    onCycleTheme: () -> Unit,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onOpenAllHistory: () -> Unit,
    onOpenBudgets: () -> Unit,
    onTransactionClick: (TransactionWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val currency = uiState.activeBook?.currency ?: "IDR"
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showIncomeDonut by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row: Brand + Active Book Pill + Theme Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_inout_flow_symbol),
                        contentDescription = "Logo KasFlo",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "KasFlo",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        onClick = onOpenBookSwitcher,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, flowColors.cardBorder),
                        modifier = Modifier.testTag("dashboard_book_switcher")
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
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = flowColors.subtleText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onCycleTheme,
                    modifier = Modifier.testTag("dashboard_theme_toggle")
                ) {
                    val icon = when (uiState.themeMode) {
                        ThemeMode.DARK -> Icons.Rounded.LightMode
                        else -> Icons.Rounded.DarkMode
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero Current Balance Card
        item {
            HeroBalanceCard(
                bookName = uiState.activeBook?.name ?: "Kas Harian",
                currentBalance = uiState.summary.currentBalance,
                openingBalance = uiState.summary.openingBalance,
                allTimeInflow = uiState.summary.allTimeInflow,
                allTimeOutflow = uiState.summary.allTimeOutflow,
                currency = currency
            )
        }

        // Period Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeriodPill(
                        label = "Hari Ini",
                        selected = uiState.periodFilter is PeriodFilter.Today,
                        onClick = { onSelectPeriod(PeriodFilter.Today) },
                        testTag = "period_today"
                    )
                    PeriodPill(
                        label = "Minggu Ini",
                        selected = uiState.periodFilter is PeriodFilter.ThisWeek,
                        onClick = { onSelectPeriod(PeriodFilter.ThisWeek) },
                        testTag = "period_week"
                    )
                    PeriodPill(
                        label = "Bulan Ini",
                        selected = uiState.periodFilter is PeriodFilter.ThisMonth,
                        onClick = { onSelectPeriod(PeriodFilter.ThisMonth) },
                        testTag = "period_month"
                    )
                    PeriodPill(
                        label = if (uiState.periodFilter is PeriodFilter.SpecificMonth) {
                            DateUtils.formatMonthShortLabel(
                                uiState.periodFilter.year,
                                uiState.periodFilter.month
                            )
                        } else {
                            "Pilih Bulan"
                        },
                        icon = Icons.Rounded.CalendarMonth,
                        selected = uiState.periodFilter is PeriodFilter.SpecificMonth,
                        onClick = {
                            val (y, m) = DateUtils.currentYearMonth()
                            onSelectPeriod(PeriodFilter.SpecificMonth(y, m))
                        },
                        testTag = "period_specific_month"
                    )
                    PeriodPill(
                        label = if (uiState.periodFilter is PeriodFilter.CustomRange) {
                            uiState.periodFilter.displayLabel()
                        } else {
                            "Rentang"
                        },
                        icon = Icons.Rounded.DateRange,
                        selected = uiState.periodFilter is PeriodFilter.CustomRange,
                        onClick = { showDateRangePicker = true },
                        testTag = "period_custom_range"
                    )
                }

                if (uiState.periodFilter is PeriodFilter.SpecificMonth) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, flowColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { onShiftMonth(-1) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_prev_month)
                                )
                            }
                            Text(
                                text = DateUtils.formatMonthLabel(
                                    uiState.periodFilter.year,
                                    uiState.periodFilter.month
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { onShiftMonth(1) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_month)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3 Main Metric Cards: Total Inflow, Total Outflow, Net Cashflow
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FlowMetricCard(
                        title = "Uang Masuk",
                        amountText = FormatUtils.formatRupiah(uiState.summary.totalInflow, currency = currency),
                        accentColor = flowColors.inflow,
                        containerColor = flowColors.inflowContainer,
                        icon = Icons.Rounded.ArrowDownward,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_inflow_card")
                    )
                    FlowMetricCard(
                        title = "Uang Keluar",
                        amountText = FormatUtils.formatRupiah(uiState.summary.totalOutflow, currency = currency),
                        accentColor = flowColors.outflow,
                        containerColor = flowColors.outflowContainer,
                        icon = Icons.Rounded.ArrowUpward,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_outflow_card")
                    )
                }

                NetCashflowCard(
                    periodLabel = uiState.periodFilter.displayLabel(),
                    netCashflow = uiState.summary.netCashflow,
                    currency = currency
                )
            }
        }

        // In vs Out Visual Comparison + Daily Bars
        item {
            DashboardSectionCard(
                title = "Perbandingan Masuk vs Keluar",
                subtitle = "Periode: ${uiState.periodFilter.displayLabel()}"
            ) {
                InOutComparisonBar(
                    totalInflow = uiState.summary.totalInflow,
                    totalOutflow = uiState.summary.totalOutflow,
                    currency = currency
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Pergerakan Harian",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                DailyCashflowBarChart(points = uiState.dailyTrend)
            }
        }

        // Category Composition Donut Chart
        item {
            DashboardSectionCard(
                title = if (showIncomeDonut) "Komposisi Pemasukan" else "Komposisi Pengeluaran",
                subtitle = uiState.periodFilter.displayLabel(),
                trailingAction = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                            .padding(2.dp)
                    ) {
                        MiniToggleChip(
                            label = "Keluar",
                            selected = !showIncomeDonut,
                            onClick = { showIncomeDonut = false }
                        )
                        MiniToggleChip(
                            label = "Masuk",
                            selected = showIncomeDonut,
                            onClick = { showIncomeDonut = true }
                        )
                    }
                }
            ) {
                ExpenseDonutChart(
                    items = if (showIncomeDonut) uiState.incomeBreakdown else uiState.expenseBreakdown,
                    totalAmount = if (showIncomeDonut) uiState.summary.totalInflow else uiState.summary.totalOutflow,
                    currency = currency,
                    centerLabel = if (showIncomeDonut) "Total Masuk" else "Total Keluar"
                )
            }
        }

        // Monthly Budget Progress Cards
        if (uiState.budgetProgress.isNotEmpty()) {
            item {
                DashboardSectionCard(
                    title = "Pantauan Anggaran",
                    subtitle = uiState.budgetMonthLabel,
                    trailingAction = {
                        TextButton(onClick = onOpenBudgets) {
                            Text("Atur", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        uiState.budgetProgress.forEach { budgetItem ->
                            BudgetProgressRow(
                                item = budgetItem,
                                currency = currency
                            )
                        }
                    }
                }
            }
        }

        // Recent Transactions Card
        item {
            DashboardSectionCard(
                title = "Transaksi Terbaru",
                subtitle = uiState.activeBook?.name ?: "",
                trailingAction = {
                    TextButton(
                        onClick = onOpenAllHistory,
                        modifier = Modifier.testTag("dashboard_see_all_history")
                    ) {
                        Text("Lihat Semua", style = MaterialTheme.typography.labelLarge)
                    }
                }
            ) {
                if (uiState.recentTransactions.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada transaksi. Tekan tombol + untuk mulai mencatat!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = flowColors.subtleText
                        )
                    }
                } else {
                    Column {
                        uiState.recentTransactions.forEachIndexed { index, txItem ->
                            TransactionRowItem(
                                item = txItem,
                                currency = currency,
                                onClick = { onTransactionClick(txItem) }
                            )
                            if (index < uiState.recentTransactions.lastIndex) {
                                HorizontalDivider(
                                    color = flowColors.cardBorder.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDateRangePicker) {
        val rangeState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showDateRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = rangeState.selectedStartDateMillis
                        val end = rangeState.selectedEndDateMillis ?: start
                        if (start != null && end != null) {
                            onSelectPeriod(
                                PeriodFilter.CustomRange(
                                    startDate = DateUtils.millisToIso(start),
                                    endDate = DateUtils.millisToIso(end)
                                )
                            )
                        }
                        showDateRangePicker = false
                    },
                    enabled = rangeState.selectedStartDateMillis != null
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                title = {
                    Text(
                        text = "Pilih Rentang Tanggal",
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                modifier = Modifier.height(460.dp)
            )
        }
    }
}

@Composable
private fun HeroBalanceCard(
    bookName: String,
    currentBalance: Long,
    openingBalance: Long,
    allTimeInflow: Long,
    allTimeOutflow: Long,
    currency: String
) {
    val flowColors = LocalFlowColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(flowColors.heroGradientStart, flowColors.heroGradientEnd)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .testTag("hero_balance_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.height * 0.85f,
                center = Offset(size.width * 0.92f, size.height * 0.15f)
            )
            drawCircle(
                color = Color(0xFF2DD4BF).copy(alpha = 0.09f),
                radius = size.height * 0.55f,
                center = Offset(size.width * 0.12f, size.height * 0.95f)
            )
        }

        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saldo Saat Ini",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = bookName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = FormatUtils.formatRupiah(currentBalance, currency = currency),
                style = MoneyDisplayStyle,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.18f))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Saldo Awal",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = FormatUtils.formatCompactRupiah(openingBalance, currency),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Total Masuk",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF6EE7B7)
                    )
                    Text(
                        text = "+${FormatUtils.formatCompactRupiah(allTimeInflow, currency)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total Keluar",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDA4AF)
                    )
                    Text(
                        text = "-${FormatUtils.formatCompactRupiah(allTimeOutflow, currency)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowMetricCard(
    title: String,
    amountText: String,
    accentColor: Color,
    containerColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = flowColors.subtleText,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = amountText,
                style = MoneyMetricStyle,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NetCashflowCard(
    periodLabel: String,
    netCashflow: Long,
    currency: String
) {
    val flowColors = LocalFlowColors.current
    val statusColor = when {
        netCashflow > 0L -> flowColors.inflow
        netCashflow < 0L -> flowColors.outflow
        else -> MaterialTheme.colorScheme.primary
    }
    val statusBadge = when {
        netCashflow > 0L -> "Surplus"
        netCashflow < 0L -> "Defisit"
        else -> "Seimbang"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("metric_net_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Arus Kas Bersih ($periodLabel)",
                    style = MaterialTheme.typography.labelMedium,
                    color = flowColors.subtleText
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = FormatUtils.formatRupiah(netCashflow, showPlusSign = true, currency = currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = statusBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor
                )
            }
        }
    }
}

@Composable
private fun PeriodPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val flowColors = LocalFlowColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else flowColors.subtleText,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MiniToggleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else LocalFlowColors.current.subtleText
        )
    }
}

@Composable
fun DashboardSectionCard(
    title: String,
    subtitle: String = "",
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val flowColors = LocalFlowColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = flowColors.subtleText
                        )
                    }
                }
                if (trailingAction != null) {
                    trailingAction()
                }
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}
