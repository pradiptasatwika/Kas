package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.FlowType
import com.example.data.local.InOutFlowDatabase
import com.example.domain.CashflowCalculator
import com.example.domain.PeriodFilter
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
                val views = buildRemoteViews(appContext, snapshot)
                for (widgetId in appWidgetIds) {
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
                appWidgetManager.updateAppWidget(appWidgetId, buildRemoteViews(appContext, snapshot))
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

    private data class WidgetSnapshot(
        val scopePillLabel: String,
        val balanceSubtitle: String,
        val monthLabel: String,
        val balanceFormatted: String,
        val monthInFormatted: String,
        val monthOutFormatted: String,
        val isBalanceHidden: Boolean = false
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
            val views = buildRemoteViews(appContext, snapshot)
            for (widgetId in ids) {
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

                val books = dao.getAllBooksOnce()
                val activeBooks = books.filter { !it.isArchived }
                val activeBookId = prefs.activeBookId.first()
                val widgetScopePref = prefs.widgetBalanceScope.first()
                val hideBalance = prefs.hideBalance.first()
                val allTx = dao.getAllTransactionsOnce()

                val (startDate, endDate) = PeriodFilter.ThisMonth.dateRange()
                val (year, month) = DateUtils.currentYearMonth()
                val monthShort = DateUtils.formatMonthShortLabel(year, month)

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
                    val currency = activeBooks.first().currency
                    WidgetSnapshot(
                        scopePillLabel = "Semua Buku ▾",
                        balanceSubtitle = "Total Saldo • ${activeBooks.size} Buku Aktif",
                        monthLabel = monthShort,
                        balanceFormatted = if (hideBalance) {
                            FormatUtils.formatMaskedRupiah(currency = currency, dots = 7)
                        } else {
                            FormatUtils.formatRupiah(combinedBalance, currency = currency)
                        },
                        monthInFormatted = if (hideBalance) {
                            "↓ Masuk ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↓ Masuk ${FormatUtils.formatCompactRupiah(combinedIn, currency)}"
                        },
                        monthOutFormatted = if (hideBalance) {
                            "↑ Keluar ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↑ Keluar ${FormatUtils.formatCompactRupiah(combinedOut, currency)}"
                        },
                        isBalanceHidden = hideBalance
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
                        "Saldo Buku • Tersinkron Otomatis"
                    } else {
                        "Saldo Aktif • Ikuti Aplikasi"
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
                        monthInFormatted = if (hideBalance) {
                            "↓ Masuk ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↓ Masuk ${FormatUtils.formatCompactRupiah(summary.totalInflow, currency)}"
                        },
                        monthOutFormatted = if (hideBalance) {
                            "↑ Keluar ${FormatUtils.formatMaskedRupiah(currency = currency, dots = 5)}"
                        } else {
                            "↑ Keluar ${FormatUtils.formatCompactRupiah(summary.totalOutflow, currency)}"
                        },
                        isBalanceHidden = hideBalance
                    )
                }
            } catch (_: Exception) {
                WidgetSnapshot(
                    scopePillLabel = "KasFlo ▾",
                    balanceSubtitle = "Saldo Aktif",
                    monthLabel = "Bulan Ini",
                    balanceFormatted = "Rp 0",
                    monthInFormatted = "↓ Masuk Rp 0",
                    monthOutFormatted = "↑ Keluar Rp 0",
                    isBalanceHidden = false
                )
            }
        }

        private fun buildRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_kasflo_quick_add)
            views.setTextViewText(R.id.widget_book_name, snapshot.scopePillLabel)
            views.setTextViewText(R.id.widget_balance_subtitle, snapshot.balanceSubtitle)
            views.setTextViewText(R.id.widget_month_badge, snapshot.monthLabel)
            views.setTextViewText(R.id.widget_balance_value, snapshot.balanceFormatted)
            views.setTextViewText(R.id.widget_month_in, snapshot.monthInFormatted)
            views.setTextViewText(R.id.widget_month_out, snapshot.monthOutFormatted)
            views.setImageViewResource(
                R.id.widget_privacy_toggle,
                if (snapshot.isBalanceHidden) R.drawable.ic_widget_eye_off else R.drawable.ic_widget_eye_on
            )

            val immutableFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            // Tap balance area or logo opens full KasFlo app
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
            views.setOnClickPendingIntent(R.id.widget_logo, openAppPendingIntent)

            // Tap book/balance pill opens Floating Balance Scope Picker over Home Screen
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

            // Tap eye icon on widget toggles hide/show balance directly & syncs with app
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

            return views
        }
    }
}
