package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.ThemeMode
import com.example.domain.PeriodFilter
import com.example.domain.TransactionWithDetails
import com.example.ui.KasFloUiState
import com.example.ui.components.BudgetProgressRow
import com.example.ui.components.DailyCashflowBarChart
import com.example.ui.components.ExpenseDonutChart
import com.example.ui.components.InOutComparisonBar
import com.example.ui.components.SpotlightTargetId
import com.example.ui.components.TransactionRowItem
import com.example.ui.components.spotlightTarget
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyDisplayStyle
import com.example.ui.theme.MoneyMetricStyle
import com.example.ui.theme.tr
import com.example.util.DateUtils
import com.example.util.FormatUtils

private enum class DashboardInsightTab(val labelId: String, val labelEn: String) {
    TREND("Tren", "Trend"),
    COMPOSITION("Komposisi", "Breakdown"),
    BUDGET("Anggaran", "Budget")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: KasFloUiState,
    onOpenBookSwitcher: () -> Unit,
    onCycleTheme: () -> Unit,
    onOpenTutorial: () -> Unit,
    onSelectPeriod: (PeriodFilter) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onOpenAllHistory: () -> Unit,
    onOpenBudgets: () -> Unit,
    onTransactionClick: (TransactionWithDetails) -> Unit,
    isAnalyticsExpanded: Boolean = true,
    onToggleAnalyticsExpanded: () -> Unit = {},
    onToggleHideBalance: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val currency = uiState.activeBook?.currency ?: "IDR"
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showIncomeDonut by rememberSaveable { mutableStateOf(false) }
    var selectedInsightTab by rememberSaveable { mutableStateOf(DashboardInsightTab.TREND) }
    var expandAllCategories by rememberSaveable { mutableStateOf(false) }
    var expandAllBudgets by rememberSaveable { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (isAnalyticsExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "analyticsChevronRotation"
    )

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 8
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // FIXED TOP SECTION: Brand Header + Pinned Saldo Saat Ini Card
        Surface(
            color = MaterialTheme.colorScheme.background,
            shadowElevation = if (isScrolled) 4.dp else 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Row: Brand + Version + Active Book Pill + Theme Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_inout_flow_symbol),
                            contentDescription = "Logo KasFlo",
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "KasFlo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("dashboard_app_version")
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = onOpenBookSwitcher,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, flowColors.cardBorder),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .spotlightTarget(SpotlightTargetId.BOOK_SWITCHER)
                                .testTag("dashboard_book_switcher")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = stringResource(R.string.cd_switch_book),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = uiState.activeBook?.name ?: "Kas Harian",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = flowColors.subtleText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenTutorial,
                            modifier = Modifier.testTag("dashboard_help_tutorial")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = stringResource(R.string.cd_open_tutorial),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onCycleTheme,
                            modifier = Modifier
                                .spotlightTarget(SpotlightTargetId.THEME_TOGGLE)
                                .testTag("dashboard_theme_toggle")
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

                // Fixed Hero Current Balance Card
                HeroBalanceCard(
                    bookName = uiState.activeBook?.name ?: "Kas Harian",
                    currentBalance = uiState.summary.currentBalance,
                    openingBalance = uiState.summary.openingBalance,
                    allTimeInflow = uiState.summary.allTimeInflow,
                    allTimeOutflow = uiState.summary.allTimeOutflow,
                    currency = currency,
                    hideBalance = uiState.hideBalance,
                    onToggleHideBalance = onToggleHideBalance,
                    modifier = Modifier.spotlightTarget(SpotlightTargetId.HERO_BALANCE)
                )
            }
        }

        if (isScrolled) {
            HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.65f))
        }

        // COMPACT SCROLLABLE BODY
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Period Filter Chips
            item {
                Column(
                    modifier = Modifier.spotlightTarget(SpotlightTargetId.PERIOD_FILTER),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PeriodPill(
                            label = tr("Hari Ini", "Today"),
                            selected = uiState.periodFilter is PeriodFilter.Today,
                            onClick = { onSelectPeriod(PeriodFilter.Today) },
                            testTag = "period_today"
                        )
                        PeriodPill(
                            label = tr("Minggu Ini", "This Week"),
                            selected = uiState.periodFilter is PeriodFilter.ThisWeek,
                            onClick = { onSelectPeriod(PeriodFilter.ThisWeek) },
                            testTag = "period_week"
                        )
                        PeriodPill(
                            label = tr("Bulan Ini", "This Month"),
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
                                tr("Pilih Bulan", "Pick Month")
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
                                uiState.periodFilter.displayLabel(uiState.language)
                            } else {
                                tr("Rentang", "Range")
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
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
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

            // Unified Compact Period Summary Card (Inflow + Outflow + Net Cashflow)
            item {
                CompactPeriodSummaryCard(
                    periodLabel = uiState.periodFilter.displayLabel(uiState.language),
                    totalInflow = uiState.summary.totalInflow,
                    totalOutflow = uiState.summary.totalOutflow,
                    netCashflow = uiState.summary.netCashflow,
                    currency = currency,
                    hideBalance = uiState.hideBalance
                )
            }

            // Unified Collapsible Tabbed Analytics Card (Tren | Komposisi | Anggaran)
            item {
                val totalFlow = (uiState.summary.totalInflow + uiState.summary.totalOutflow).coerceAtLeast(0L)
                val collapsedSummary = if (totalFlow > 0L) {
                    val inPct = ((uiState.summary.totalInflow * 100.0) / totalFlow).toInt().coerceIn(0, 100)
                    val outPct = 100 - inPct
                    tr(
                        "Masuk $inPct% • Keluar $outPct% • ${uiState.budgetProgress.size} anggaran",
                        "In $inPct% • Out $outPct% • ${uiState.budgetProgress.size} budgets"
                    )
                } else {
                    tr("Tren, Komposisi & Anggaran", "Trends, Breakdown & Budgets")
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .spotlightTarget(SpotlightTargetId.INSIGHT_TABS),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, flowColors.cardBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Tappable Open/Close Header (min 48dp touch target)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(onClick = onToggleAnalyticsExpanded)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("analytics_toggle_header"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Analitik & Grafik", "Analytics & Charts"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (isAnalyticsExpanded) {
                                            tr("Tren, Komposisi & Anggaran", "Trends, Breakdown & Budgets")
                                        } else {
                                            collapsedSummary
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = flowColors.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(Modifier.width(8.dp))

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, flowColors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isAnalyticsExpanded) tr("Tutup", "Hide") else tr("Buka", "Show"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = if (isAnalyticsExpanded) tr("Tutup Analitik", "Collapse Analytics") else tr("Buka Analitik", "Expand Analytics"),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .rotate(chevronRotation)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = isAnalyticsExpanded,
                            enter = expandVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.85f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + fadeIn(animationSpec = tween(180)),
                            exit = shrinkVertically(
                                animationSpec = spring(
                                    dampingRatio = 0.9f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeOut(animationSpec = tween(140))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                            ) {
                                // Segmented Tab Switcher
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DashboardInsightTab.entries.forEach { tab ->
                                        val selected = selectedInsightTab == tab
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                                                )
                                                .clickable { selectedInsightTab = tab }
                                                .padding(vertical = 8.dp)
                                                .testTag("insight_tab_${tab.name.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val badgeCount = if (tab == DashboardInsightTab.BUDGET && uiState.budgetProgress.isNotEmpty()) {
                                                " (${uiState.budgetProgress.size})"
                                            } else {
                                                ""
                                            }
                                            Text(
                                                text = "${tr(tab.labelId, tab.labelEn)}$badgeCount",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.primary else flowColors.subtleText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                Crossfade(
                                    targetState = selectedInsightTab,
                                    animationSpec = tween(durationMillis = 220),
                                    label = "insightTabCrossfade"
                                ) { tab ->
                            when (tab) {
                                DashboardInsightTab.TREND -> {
                                    Column {
                                        InOutComparisonBar(
                                            totalInflow = uiState.summary.totalInflow,
                                            totalOutflow = uiState.summary.totalOutflow,
                                            currency = currency
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Text(
                                            text = tr(
                                                "Pergerakan Harian (${uiState.periodFilter.displayLabel(uiState.language)})",
                                                "Daily Trend (${uiState.periodFilter.displayLabel(uiState.language)})"
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        DailyCashflowBarChart(
                                            points = uiState.dailyTrend,
                                            chartHeight = 92.dp
                                        )
                                    }
                                }

                                DashboardInsightTab.COMPOSITION -> {
                                    val breakdownItems = if (showIncomeDonut) uiState.incomeBreakdown else uiState.expenseBreakdown
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (showIncomeDonut) {
                                                    tr("Komposisi Pemasukan", "Income Breakdown")
                                                } else {
                                                    tr("Komposisi Pengeluaran", "Expense Breakdown")
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                                    .padding(2.dp)
                                            ) {
                                                MiniToggleChip(
                                                    label = tr("Keluar", "Out"),
                                                    selected = !showIncomeDonut,
                                                    onClick = { showIncomeDonut = false }
                                                )
                                                MiniToggleChip(
                                                    label = tr("Masuk", "In"),
                                                    selected = showIncomeDonut,
                                                    onClick = { showIncomeDonut = true }
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        ExpenseDonutChart(
                                            items = breakdownItems,
                                            totalAmount = if (showIncomeDonut) uiState.summary.totalInflow else uiState.summary.totalOutflow,
                                            currency = currency,
                                            centerLabel = if (showIncomeDonut) tr("Total Masuk", "Total Income") else tr("Total Keluar", "Total Expense"),
                                            donutSize = 132.dp,
                                            maxLegendItems = if (expandAllCategories) breakdownItems.size else 4
                                        )
                                        if (breakdownItems.size > 4) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                TextButton(onClick = { expandAllCategories = !expandAllCategories }) {
                                                    Text(
                                                        text = if (expandAllCategories) {
                                                            tr("Tampilkan Lebih Ringkas", "Show Less")
                                                        } else {
                                                            tr("Lihat Semua (${breakdownItems.size} Kategori)", "View All (${breakdownItems.size} Categories)")
                                                        },
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                DashboardInsightTab.BUDGET -> {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = tr("Pantauan Anggaran", "Budget Monitor"),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = uiState.budgetMonthLabel,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = flowColors.subtleText
                                                )
                                            }
                                            TextButton(onClick = onOpenBudgets) {
                                                Text(tr("Atur", "Manage"), style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        if (uiState.budgetProgress.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 18.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = tr(
                                                        "Belum ada batas anggaran bulanan. Tekan Atur untuk menambahkan.",
                                                        "No monthly budget limits yet. Tap Manage to add one."
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = flowColors.subtleText
                                                )
                                            }
                                        } else {
                                            val visibleBudgets = if (expandAllBudgets) {
                                                uiState.budgetProgress
                                            } else {
                                                uiState.budgetProgress.take(3)
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                visibleBudgets.forEach { budgetItem ->
                                                    BudgetProgressRow(
                                                        item = budgetItem,
                                                        currency = currency
                                                    )
                                                }
                                            }
                                            if (uiState.budgetProgress.size > 3) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(top = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    TextButton(onClick = { expandAllBudgets = !expandAllBudgets }) {
                                                        Text(
                                                            text = if (expandAllBudgets) {
                                                                tr("Ringkas", "Show Less")
                                                            } else {
                                                                tr("Lihat Semua (${uiState.budgetProgress.size} Anggaran)", "View All (${uiState.budgetProgress.size} Budgets)")
                                                            },
                                                            style = MaterialTheme.typography.labelMedium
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
                    }
                }
            }
            }

            // Compact Recent Transactions Card (latest 4 items)
            item {
                DashboardSectionCard(
                    title = tr("Transaksi Terbaru", "Recent Transactions"),
                    subtitle = uiState.activeBook?.name ?: "",
                    trailingAction = {
                        TextButton(
                            onClick = onOpenAllHistory,
                            modifier = Modifier.testTag("dashboard_see_all_history")
                        ) {
                            Text(tr("Lihat Semua", "See All"), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                ) {
                    val visibleRecent = uiState.recentTransactions.take(4)
                    if (visibleRecent.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr(
                                    "Belum ada transaksi. Tekan tombol + untuk mulai mencatat!",
                                    "No transactions yet. Tap the + button to add your first one!"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = flowColors.subtleText
                            )
                        }
                    } else {
                        Column {
                            visibleRecent.forEachIndexed { index, txItem ->
                                TransactionRowItem(
                                    item = txItem,
                                    currency = currency,
                                    onClick = { onTransactionClick(txItem) }
                                )
                                if (index < visibleRecent.lastIndex) {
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
                    Text(tr("Terapkan", "Apply"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangePicker = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                title = {
                    Text(
                        text = tr("Pilih Rentang Tanggal", "Select Date Range"),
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
    currency: String,
    hideBalance: Boolean,
    onToggleHideBalance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val gradient = Brush.linearGradient(
        colors = listOf(flowColors.heroGradientStart, flowColors.heroGradientEnd)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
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

        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("Saldo Saat Ini", "Current Balance"),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = bookName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hideBalance) {
                        FormatUtils.formatMaskedRupiah(currency = currency, dots = 7)
                    } else {
                        FormatUtils.formatRupiah(currentBalance, currency = currency)
                    },
                    style = MoneyDisplayStyle,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onToggleHideBalance,
                    modifier = Modifier.testTag("toggle_hide_balance_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (hideBalance) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(
                                if (hideBalance) R.string.cd_show_balance else R.string.cd_hide_balance
                            ),
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.18f))
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("Saldo Awal", "Opening"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)
                        } else {
                            FormatUtils.formatCompactRupiah(openingBalance, currency)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr("Total Masuk", "Total In"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF6EE7B7)
                    )
                    Text(
                        text = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 5, prefixSign = "+")
                        } else {
                            "+${FormatUtils.formatCompactRupiah(allTimeInflow, currency)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = tr("Total Keluar", "Total Out"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFDA4AF)
                    )
                    Text(
                        text = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 5, prefixSign = "-")
                        } else {
                            "-${FormatUtils.formatCompactRupiah(allTimeOutflow, currency)}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPeriodSummaryCard(
    periodLabel: String,
    totalInflow: Long,
    totalOutflow: Long,
    netCashflow: Long,
    currency: String,
    hideBalance: Boolean = false
) {
    val flowColors = LocalFlowColors.current
    val statusColor = when {
        netCashflow > 0L -> flowColors.inflow
        netCashflow < 0L -> flowColors.outflow
        else -> MaterialTheme.colorScheme.primary
    }
    val statusBadge = when {
        netCashflow > 0L -> tr("Surplus", "Surplus")
        netCashflow < 0L -> tr("Defisit", "Deficit")
        else -> tr("Seimbang", "Balanced")
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("metric_net_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Inflow Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_inflow_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(flowColors.inflowContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = flowColors.inflow,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr("Uang Masuk", "Income"),
                            style = MaterialTheme.typography.labelSmall,
                            color = flowColors.subtleText,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 6)
                        } else {
                            FormatUtils.formatRupiah(totalInflow, currency = currency)
                        },
                        style = MoneyMetricStyle,
                        color = flowColors.inflow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                VerticalDivider(
                    modifier = Modifier
                        .height(42.dp)
                        .padding(horizontal = 10.dp),
                    color = flowColors.cardBorder
                )

                // Outflow Column
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("metric_outflow_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(flowColors.outflowContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = flowColors.outflow,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr("Uang Keluar", "Expense"),
                            style = MaterialTheme.typography.labelSmall,
                            color = flowColors.subtleText,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 6)
                        } else {
                            FormatUtils.formatRupiah(totalOutflow, currency = currency)
                        },
                        style = MoneyMetricStyle,
                        color = flowColors.outflow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.7f))
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr("Bersih ($periodLabel):", "Net ($periodLabel):"),
                    style = MaterialTheme.typography.labelSmall,
                    color = flowColors.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (hideBalance) {
                        FormatUtils.formatMaskedRupiah(currency = currency, dots = 6)
                    } else {
                        FormatUtils.formatRupiah(netCashflow, showPlusSign = true, currency = currency)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else flowColors.subtleText,
                    modifier = Modifier.size(14.dp)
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
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val flowColors = LocalFlowColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, flowColors.cardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}
