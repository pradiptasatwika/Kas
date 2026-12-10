package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.AppPreferences
import com.example.data.local.FlowType
import com.example.data.local.InOutFlowDatabase
import com.example.domain.CashflowCalculator
import com.example.domain.PeriodFilter
import com.example.ui.theme.tr
import com.example.util.DateUtils
import com.example.util.FormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class KasFloWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        widgetScope.launch {
            try {
                val snapshot = loadWidgetSnapshot(appContext)
                for (widgetId in appWidgetIds) {
                    val options = appWidgetManager.getAppWidgetOptions(widgetId)
                    val views = buildAdaptiveRemoteViews(appContext, snapshot, options)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        widgetScope.launch {
            try {
                val snapshot = loadWidgetSnapshot(appContext)
                val views = buildAdaptiveRemoteViews(appContext, snapshot, newOptions)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        requestRefreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_REFRESH -> {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                widgetScope.launch {
                    try {
                        refreshAllSuspend(appContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_WIDGET_TOGGLE_PRIVACY -> {
                val pendingResult = goAsync()
                val appContext = context.applicationContext
                widgetScope.launch {
                    try {
                        val prefs = AppPreferences(appContext)
                        val currentlyHidden = prefs.hideBalance.first()
                        prefs.setHideBalance(!currentlyHidden)
                        refreshAllSuspend(appContext)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private enum class WidgetSizeTier {
        MINI,           // ~2x1 (narrow & short)
        SLIM_WIDE,      // ~3x1 / 4x1 (wide & short)
        COMPACT_SQUARE, // ~2x2 (narrow & medium/tall)
        COMPACT_WIDE,   // ~3x2 / compact 4x2 (wide & medium-short)
        STANDARD,       // ~4x2 tall (wide & medium-tall)
        EXPANDED        // ~4x3 / 4x4+ (wide & tall)
    }

    private data class WidgetRecentItem(
        val title: String,
        val amountText: String,
        val isInflow: Boolean
    )

    private data class WidgetSnapshot(
        val scopePillLabel: String,
        val balanceSubtitle: String,
        val monthLabel: String,
        val balanceFormatted: String,
        val compactBalanceFormatted: String,
        val monthInFormatted: String,
        val monthOutFormatted: String,
        val compactInFormatted: String,
        val compactOutFormatted: String,
        val compactFlowLine: String,
        val netCashflowFormatted: String,
        val netIsNegative: Boolean,
        val recentItems: List<WidgetRecentItem>,
        val isBalanceHidden: Boolean = false,
        val actionInLabel: String = "+ Masuk",
        val actionOutLabel: String = "- Keluar",
        val slimInLabel: String = "+ In",
        val slimOutLabel: String = "- Out",
        val recentHeaderLabel: String = "Transaksi Terbaru",
        val recentEmptyLabel: String = "Belum ada transaksi di buku ini"
    )

    companion object {
        const val ACTION_WIDGET_QUICK_ADD = "com.example.kasflo.ACTION_WIDGET_QUICK_ADD"
        const val ACTION_WIDGET_PICK_SCOPE = "com.example.kasflo.ACTION_WIDGET_PICK_SCOPE"
        const val EXTRA_QUICK_ADD_FLOW = "extra_quick_add_flow"
        const val ACTION_WIDGET_REFRESH = "com.example.kasflo.ACTION_WIDGET_REFRESH"
        const val ACTION_WIDGET_TOGGLE_PRIVACY = "com.example.kasflo.ACTION_WIDGET_TOGGLE_PRIVACY"

        private const val REQ_OPEN_APP = 3001
        private const val REQ_QUICK_IN = 3002
        private const val REQ_QUICK_OUT = 3003
        private const val REQ_PICK_SCOPE = 3005
        private const val REQ_TOGGLE_PRIVACY = 3006

        private const val COLOR_INFLOW_TEXT = 0xFF6EE7B7.toInt()
        private const val COLOR_OUTFLOW_TEXT = 0xFFFDA4AF.toInt()
        private const val COLOR_NEUTRAL_NET = 0xFFA7F3D0.toInt()

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun requestRefreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, KasFloWidgetProvider::class.java))
            if (ids.isEmpty()) return
            widgetScope.launch {
                refreshAllSuspend(appContext)
            }
        }

        suspend fun refreshAllSuspend(context: Context) = withContext(Dispatchers.IO) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, KasFloWidgetProvider::class.java))
            if (ids.isEmpty()) return@withContext
            val snapshot = loadWidgetSnapshot(appContext)
            for (widgetId in ids) {
                val options = manager.getAppWidgetOptions(widgetId)
                val views = buildAdaptiveRemoteViews(appContext, snapshot, options)
                manager.updateAppWidget(widgetId, views)
            }
        }

        fun isPinWidgetSupported(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
            } else {
                false
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, KasFloWidgetProvider::class.java)
            return appWidgetManager.requestPinAppWidget(provider, null, null)
        }

        private suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
            return try {
                val db = InOutFlowDatabase.getInstance(context)
                val dao = db.dao()
                val prefs = AppPreferences(context)

                val language = prefs.appearanceConfig.first().language
                DateUtils.currentLanguage = language

                val books = dao.getAllBooksOnce()
                val categoriesById = dao.getAllCategoriesOnce().associateBy { it.id }
                val activeBooks = books.filter { !it.isArchived }
                val activeBookIds = activeBooks.map { it.id }.toSet()
                val activeBookId = prefs.activeBookId.first()
                val widgetScopePref = prefs.widgetBalanceScope.first()
                val hideBalance = prefs.hideBalance.first()
                val allTx = dao.getAllTransactionsOnce()

                val (startDate, endDate) = PeriodFilter.ThisMonth.dateRange()
                val (year, month) = DateUtils.currentYearMonth()
                val monthShort = DateUtils.formatMonthShortLabel(year, month)

                val inWord = tr(language, "Masuk", "In")
                val outWord = tr(language, "Keluar", "Out")
                val netWord = tr(language, "Bersih", "Net")
                val actionInLabel = tr(language, "+ Masuk", "+ Income")
                val actionOutLabel = tr(language, "- Keluar", "- Expense")
                val slimInLabel = "+ In"
                val slimOutLabel = "- Out"
                val recentHeaderLabel = tr(language, "Transaksi Terbaru", "Recent Transactions")
                val recentEmptyLabel = tr(language, "Belum ada transaksi di buku ini", "No transactions in this book yet")
                val fallbackTxTitle = tr(language, "Transaksi", "Transaction")

                if (widgetScopePref == AppPreferences.SCOPE_ALL_BOOKS && activeBooks.isNotEmpty()) {
                    var combinedBalance = 0L
                    var combinedIn = 0L
                    var combinedOut = 0L
                    for (book in activeBooks) {
                        val bookTx = allTx.filter { it.bookId == book.id }
                        val sum = CashflowCalculator.calculateSummary(
                            book = book,
                            allBookTransactions = bookTx,
                            startDate = startDate,
                            endDate = endDate
                        )
                        combinedBalance += sum.currentBalance
                        combinedIn += sum.totalInflow
                        combinedOut += sum.totalOutflow
                    }
                    val combinedNet = combinedIn - combinedOut
                    val currency = activeBooks.first().currency
                    val recentPool = allTx.filter { it.bookId in activeBookIds }.take(3)
                    val recentItems = recentPool.map { tx ->
                        val catName = categoriesById[tx.categoryId]?.name ?: fallbackTxTitle
                        val title = tx.note.ifBlank { catName }
                        val isIn = tx.flowType == FlowType.IN
                        val sign = if (isIn) "+" else "-"
                        val amt = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 4, prefixSign = sign)
                        } else {
                            "$sign${FormatUtils.formatCompactRupiah(tx.amount, currency)}"
                        }
                        WidgetRecentItem(title = title, amountText = amt, isInflow = isIn)
                    }

                    WidgetSnapshot(
                        scopePillLabel = tr(language, "Semua Buku ▾", "All Books ▾"),
                        balanceSubtitle = tr(
                            language,
                            "Total Saldo • ${activeBooks.size} Buku Aktif",
                            "Total Balance • ${activeBooks.size} Active Books"
                        ),
                        monthLabel = monthShort,
                        balanceFormatted = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 7)
                        } else {
                            FormatUtils.formatRupiah(combinedBalance, currency = currency)
                        },
                        compactBalanceFormatted = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)
                        } else {
                            FormatUtils.formatCompactRupiah(combinedBalance, currency)
                        },
                        monthInFormatted = if (hideBalance) {
                            "↓ $inWord ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↓ $inWord ${FormatUtils.formatCompactRupiah(combinedIn, currency)}"
                        },
                        monthOutFormatted = if (hideBalance) {
                            "↑ $outWord ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↑ $outWord ${FormatUtils.formatCompactRupiah(combinedOut, currency)}"
                        },
                        compactInFormatted = if (hideBalance) {
                            "↓ ••••"
                        } else {
                            "↓ ${FormatUtils.formatCompactRupiah(combinedIn, currency)}"
                        },
                        compactOutFormatted = if (hideBalance) {
                            "↑ ••••"
                        } else {
                            "↑ ${FormatUtils.formatCompactRupiah(combinedOut, currency)}"
                        },
                        compactFlowLine = if (hideBalance) {
                            "↓ •••• • ↑ ••••"
                        } else {
                            "↓ ${FormatUtils.formatCompactRupiah(combinedIn, currency)} • ↑ ${FormatUtils.formatCompactRupiah(combinedOut, currency)}"
                        },
                        netCashflowFormatted = if (hideBalance) {
                            "$netWord ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            val sign = if (combinedNet > 0L) "+" else ""
                            "$netWord $sign${FormatUtils.formatCompactRupiah(combinedNet, currency)}"
                        },
                        netIsNegative = combinedNet < 0L,
                        recentItems = recentItems,
                        isBalanceHidden = hideBalance,
                        actionInLabel = actionInLabel,
                        actionOutLabel = actionOutLabel,
                        slimInLabel = slimInLabel,
                        slimOutLabel = slimOutLabel,
                        recentHeaderLabel = recentHeaderLabel,
                        recentEmptyLabel = recentEmptyLabel
                    )
                } else {
                    val pinnedBookId = AppPreferences.parseBookId(widgetScopePref)
                    val targetBook = if (pinnedBookId != null) {
                        activeBooks.firstOrNull { it.id == pinnedBookId }
                            ?: books.firstOrNull { it.id == pinnedBookId }
                            ?: activeBooks.firstOrNull { it.id == activeBookId }
                            ?: activeBooks.firstOrNull()
                    } else {
                        activeBooks.firstOrNull { it.id == activeBookId }
                            ?: activeBooks.firstOrNull()
                            ?: books.firstOrNull()
                    }

                    val bookTx = if (targetBook != null) {
                        allTx.filter { it.bookId == targetBook.id }
                    } else {
                        emptyList()
                    }

                    val summary = CashflowCalculator.calculateSummary(
                        book = targetBook,
                        allBookTransactions = bookTx,
                        startDate = startDate,
                        endDate = endDate
                    )
                    val currency = targetBook?.currency ?: "IDR"
                    val displayName = targetBook?.name ?: "KasFlo"
                    val subtitle = if (pinnedBookId != null) {
                        tr(language, "Saldo Buku • Tersinkron Otomatis", "Book Balance • Auto-Synced")
                    } else {
                        tr(language, "Saldo Aktif • Ikuti Aplikasi", "Active Balance • Synced")
                    }

                    val recentItems = bookTx.take(3).map { tx ->
                        val catName = categoriesById[tx.categoryId]?.name ?: fallbackTxTitle
                        val title = tx.note.ifBlank { catName }
                        val isIn = tx.flowType == FlowType.IN
                        val sign = if (isIn) "+" else "-"
                        val amt = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 4, prefixSign = sign)
                        } else {
                            "$sign${FormatUtils.formatCompactRupiah(tx.amount, currency)}"
                        }
                        WidgetRecentItem(title = title, amountText = amt, isInflow = isIn)
                    }

                    WidgetSnapshot(
                        scopePillLabel = "$displayName ▾",
                        balanceSubtitle = subtitle,
                        monthLabel = monthShort,
                        balanceFormatted = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 7)
                        } else {
                            FormatUtils.formatRupiah(summary.currentBalance, currency = currency)
                        },
                        compactBalanceFormatted = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)
                        } else {
                            FormatUtils.formatCompactRupiah(summary.currentBalance, currency)
                        },
                        monthInFormatted = if (hideBalance) {
                            "↓ $inWord ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↓ $inWord ${FormatUtils.formatCompactRupiah(summary.totalInflow, currency)}"
                        },
                        monthOutFormatted = if (hideBalance) {
                            "↑ $outWord ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↑ $outWord ${FormatUtils.formatCompactRupiah(summary.totalOutflow, currency)}"
                        },
                        compactInFormatted = if (hideBalance) {
                            "↓ ••••"
                        } else {
                            "↓ ${FormatUtils.formatCompactRupiah(summary.totalInflow, currency)}"
                        },
                        compactOutFormatted = if (hideBalance) {
                            "↑ ••••"
                        } else {
                            "↑ ${FormatUtils.formatCompactRupiah(summary.totalOutflow, currency)}"
                        },
                        compactFlowLine = if (hideBalance) {
                            "↓ •••• • ↑ ••••"
                        } else {
                            "↓ ${FormatUtils.formatCompactRupiah(summary.totalInflow, currency)} • ↑ ${FormatUtils.formatCompactRupiah(summary.totalOutflow, currency)}"
                        },
                        netCashflowFormatted = if (hideBalance) {
                            "$netWord ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            val sign = if (summary.netCashflow > 0L) "+" else ""
                            "$netWord $sign${FormatUtils.formatCompactRupiah(summary.netCashflow, currency)}"
                        },
                        netIsNegative = summary.netCashflow < 0L,
                        recentItems = recentItems,
                        isBalanceHidden = hideBalance,
                        actionInLabel = actionInLabel,
                        actionOutLabel = actionOutLabel,
                        slimInLabel = slimInLabel,
                        slimOutLabel = slimOutLabel,
                        recentHeaderLabel = recentHeaderLabel,
                        recentEmptyLabel = recentEmptyLabel
                    )
                }
            } catch (_: Exception) {
                val lang = DateUtils.currentLanguage
                WidgetSnapshot(
                    scopePillLabel = "KasFlo ▾",
                    balanceSubtitle = tr(lang, "Saldo Aktif", "Active Balance"),
                    monthLabel = tr(lang, "Bulan Ini", "This Month"),
                    balanceFormatted = "Rp 0",
                    compactBalanceFormatted = "Rp 0",
                    monthInFormatted = tr(lang, "↓ Masuk Rp 0", "↓ In Rp 0"),
                    monthOutFormatted = tr(lang, "↑ Keluar Rp 0", "↑ Out Rp 0"),
                    compactInFormatted = "↓ Rp 0",
                    compactOutFormatted = "↑ Rp 0",
                    compactFlowLine = "↓ Rp 0 • ↑ Rp 0",
                    netCashflowFormatted = tr(lang, "Bersih Rp 0", "Net Rp 0"),
                    netIsNegative = false,
                    recentItems = emptyList(),
                    isBalanceHidden = false,
                    actionInLabel = tr(lang, "+ Masuk", "+ Income"),
                    actionOutLabel = tr(lang, "- Keluar", "- Expense"),
                    slimInLabel = "+ In",
                    slimOutLabel = "- Out",
                    recentHeaderLabel = tr(lang, "Transaksi Terbaru", "Recent Transactions"),
                    recentEmptyLabel = tr(lang, "Belum ada transaksi di buku ini", "No transactions in this book yet")
                )
            }
        }

        private fun buildAdaptiveRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            options: Bundle?
        ): RemoteViews {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val sizeMapping = mapOf(
                    SizeF(100f, 50f) to buildViewsForTier(context, snapshot, WidgetSizeTier.MINI),
                    SizeF(215f, 50f) to buildViewsForTier(context, snapshot, WidgetSizeTier.SLIM_WIDE),
                    SizeF(100f, 108f) to buildViewsForTier(context, snapshot, WidgetSizeTier.COMPACT_SQUARE),
                    SizeF(200f, 116f) to buildViewsForTier(context, snapshot, WidgetSizeTier.COMPACT_WIDE),
                    SizeF(200f, 190f) to buildViewsForTier(context, snapshot, WidgetSizeTier.STANDARD),
                    SizeF(200f, 260f) to buildViewsForTier(context, snapshot, WidgetSizeTier.EXPANDED)
                )
                return RemoteViews(sizeMapping)
            }

            val widthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) ?: 250
            val heightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 132) ?: 132
            val tier = resolveSizeTier(widthDp, heightDp)
            return buildViewsForTier(context, snapshot, tier)
        }

        private fun resolveSizeTier(widthDp: Int, heightDp: Int): WidgetSizeTier {
            return when {
                widthDp < 200 && heightDp < 108 -> WidgetSizeTier.MINI
                widthDp < 200 -> WidgetSizeTier.COMPACT_SQUARE
                heightDp < 116 -> if (widthDp >= 215) WidgetSizeTier.SLIM_WIDE else WidgetSizeTier.MINI
                heightDp < 190 -> WidgetSizeTier.COMPACT_WIDE
                heightDp < 260 -> WidgetSizeTier.STANDARD
                else -> WidgetSizeTier.EXPANDED
            }
        }

        private fun buildViewsForTier(
            context: Context,
            snapshot: WidgetSnapshot,
            tier: WidgetSizeTier
        ): RemoteViews {
            val layoutRes = when (tier) {
                WidgetSizeTier.MINI -> R.layout.widget_kasflo_mini
                WidgetSizeTier.SLIM_WIDE -> R.layout.widget_kasflo_slim_wide
                WidgetSizeTier.COMPACT_SQUARE -> R.layout.widget_kasflo_compact_square
                WidgetSizeTier.COMPACT_WIDE -> R.layout.widget_kasflo_compact_wide
                WidgetSizeTier.STANDARD -> R.layout.widget_kasflo_quick_add
                WidgetSizeTier.EXPANDED -> R.layout.widget_kasflo_expanded
            }

            val views = RemoteViews(context.packageName, layoutRes)

            // Common bindings present in ALL 6 responsive layouts
            views.setTextViewText(R.id.widget_book_name, snapshot.scopePillLabel)
            views.setTextViewText(
                R.id.widget_balance_value,
                if (tier == WidgetSizeTier.MINI) snapshot.compactBalanceFormatted else snapshot.balanceFormatted
            )
            views.setImageViewResource(
                R.id.widget_privacy_toggle,
                if (snapshot.isBalanceHidden) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_on
            )

            // Tier-specific extra info & localized button labels
            when (tier) {
                WidgetSizeTier.MINI -> {
                    // Ultra-compact 2x1: book scope + eye on top, compact balance + (+/-) on bottom
                }

                WidgetSizeTier.SLIM_WIDE -> {
                    views.setTextViewText(R.id.btn_widget_quick_in, snapshot.slimInLabel)
                    views.setTextViewText(R.id.btn_widget_quick_out, snapshot.slimOutLabel)
                }

                WidgetSizeTier.COMPACT_SQUARE -> {
                    views.setTextViewText(R.id.widget_compact_flow_line, snapshot.compactFlowLine)
                }

                WidgetSizeTier.COMPACT_WIDE -> {
                    views.setTextViewText(R.id.widget_month_badge, snapshot.monthLabel)
                    views.setTextViewText(R.id.widget_month_in, snapshot.compactInFormatted)
                    views.setTextViewText(R.id.widget_month_out, snapshot.compactOutFormatted)
                    views.setTextViewText(R.id.btn_widget_quick_in, snapshot.actionInLabel)
                    views.setTextViewText(R.id.btn_widget_quick_out, snapshot.actionOutLabel)
                }

                WidgetSizeTier.STANDARD -> {
                    views.setTextViewText(R.id.widget_balance_subtitle, snapshot.balanceSubtitle)
                    views.setTextViewText(R.id.widget_month_badge, snapshot.monthLabel)
                    views.setTextViewText(R.id.widget_month_in, snapshot.monthInFormatted)
                    views.setTextViewText(R.id.widget_month_out, snapshot.monthOutFormatted)
                    views.setTextViewText(R.id.btn_widget_quick_in, snapshot.actionInLabel)
                    views.setTextViewText(R.id.btn_widget_quick_out, snapshot.actionOutLabel)
                }

                WidgetSizeTier.EXPANDED -> {
                    views.setTextViewText(R.id.widget_balance_subtitle, snapshot.balanceSubtitle)
                    views.setTextViewText(R.id.widget_month_badge, snapshot.monthLabel)
                    views.setTextViewText(R.id.widget_month_in, snapshot.monthInFormatted)
                    views.setTextViewText(R.id.widget_month_out, snapshot.monthOutFormatted)
                    views.setTextViewText(R.id.widget_net_badge, snapshot.netCashflowFormatted)
                    views.setTextViewText(R.id.widget_recent_header, snapshot.recentHeaderLabel)
                    views.setTextViewText(R.id.widget_recent_empty, snapshot.recentEmptyLabel)
                    views.setTextViewText(R.id.btn_widget_quick_in, snapshot.actionInLabel)
                    views.setTextViewText(R.id.btn_widget_quick_out, snapshot.actionOutLabel)
                    views.setTextColor(
                        R.id.widget_net_badge,
                        if (snapshot.isBalanceHidden) Color.WHITE
                        else if (snapshot.netIsNegative) COLOR_OUTFLOW_TEXT
                        else COLOR_NEUTRAL_NET
                    )

                    val rowIds = listOf(
                        Triple(R.id.widget_recent_row_1, R.id.widget_recent_title_1, R.id.widget_recent_amount_1),
                        Triple(R.id.widget_recent_row_2, R.id.widget_recent_title_2, R.id.widget_recent_amount_2),
                        Triple(R.id.widget_recent_row_3, R.id.widget_recent_title_3, R.id.widget_recent_amount_3)
                    )

                    if (snapshot.recentItems.isEmpty()) {
                        views.setViewVisibility(R.id.widget_recent_empty, View.VISIBLE)
                        rowIds.forEach { (rowId, _, _) -> views.setViewVisibility(rowId, View.GONE) }
                    } else {
                        views.setViewVisibility(R.id.widget_recent_empty, View.GONE)
                        rowIds.forEachIndexed { idx, (rowId, titleId, amountId) ->
                            val item = snapshot.recentItems.getOrNull(idx)
                            if (item != null) {
                                views.setViewVisibility(rowId, View.VISIBLE)
                                views.setTextViewText(titleId, item.title)
                                views.setTextViewText(amountId, item.amountText)
                                views.setTextColor(
                                    amountId,
                                    if (item.isInflow) COLOR_INFLOW_TEXT else COLOR_OUTFLOW_TEXT
                                )
                            } else {
                                views.setViewVisibility(rowId, View.GONE)
                            }
                        }
                    }
                }
            }

            val hasLogo = tier == WidgetSizeTier.SLIM_WIDE ||
                tier == WidgetSizeTier.COMPACT_WIDE ||
                tier == WidgetSizeTier.STANDARD ||
                tier == WidgetSizeTier.EXPANDED
            bindClickActions(context, views, hasLogo = hasLogo)
            return views
        }

        private fun bindClickActions(context: Context, views: RemoteViews, hasLogo: Boolean) {
            val immutableFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            // Tap balance summary area (and logo when visible) opens full KasFlo app
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                context,
                REQ_OPEN_APP,
                openAppIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.widget_summary_container, openAppPendingIntent)
            if (hasLogo) {
                views.setOnClickPendingIntent(R.id.widget_logo, openAppPendingIntent)
            }

            // Tap scope pill opens Floating Balance Scope Picker over Home Screen
            val pickScopeIntent = Intent(context, WidgetQuickAddActivity::class.java).apply {
                action = ACTION_WIDGET_PICK_SCOPE
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
            }
            val pickScopePendingIntent = PendingIntent.getActivity(
                context,
                REQ_PICK_SCOPE,
                pickScopeIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.widget_scope_selector, pickScopePendingIntent)

            // Tap eye icon toggles hide/show balance directly & syncs with app
            val togglePrivacyIntent = Intent(context, KasFloWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TOGGLE_PRIVACY
            }
            val togglePrivacyPendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_TOGGLE_PRIVACY,
                togglePrivacyIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.widget_privacy_toggle, togglePrivacyPendingIntent)

            // Tap "+ Masuk" opens Floating Quick-Add Window directly over Home Screen
            val quickInIntent = Intent(context, WidgetQuickAddActivity::class.java).apply {
                action = ACTION_WIDGET_QUICK_ADD
                putExtra(EXTRA_QUICK_ADD_FLOW, FlowType.IN)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
            }
            val quickInPendingIntent = PendingIntent.getActivity(
                context,
                REQ_QUICK_IN,
                quickInIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.btn_widget_quick_in, quickInPendingIntent)

            // Tap "- Keluar" opens Floating Quick-Add Window directly over Home Screen
            val quickOutIntent = Intent(context, WidgetQuickAddActivity::class.java).apply {
                action = ACTION_WIDGET_QUICK_ADD
                putExtra(EXTRA_QUICK_ADD_FLOW, FlowType.OUT)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
            }
            val quickOutPendingIntent = PendingIntent.getActivity(
                context,
                REQ_QUICK_OUT,
                quickOutIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.btn_widget_quick_out, quickOutPendingIntent)
        }
    }
}
