package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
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
                    val views = buildRemoteViews(appContext, snapshot)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            widgetScope.launch {
                try {
                    updateAllWidgetsNow(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private data class WidgetSnapshot(
        val bookName: String,
        val monthLabel: String,
        val balanceFormatted: String,
        val monthInFormatted: String,
        val monthOutFormatted: String
    )

    companion object {
        const val ACTION_WIDGET_QUICK_ADD = "com.example.kasflo.ACTION_WIDGET_QUICK_ADD"
        const val EXTRA_QUICK_ADD_FLOW = "extra_quick_add_flow"
        const val ACTION_WIDGET_REFRESH = "com.example.kasflo.ACTION_WIDGET_REFRESH"

        private const val REQ_OPEN_APP = 3001
        private const val REQ_QUICK_IN = 3002
        private const val REQ_QUICK_OUT = 3003
        private const val REQ_REFRESH = 3004

        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun requestRefreshAll(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, KasFloWidgetProvider::class.java))
            if (ids.isEmpty()) return
            widgetScope.launch {
                updateAllWidgetsNow(appContext)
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

        private suspend fun updateAllWidgetsNow(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, KasFloWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val snapshot = loadWidgetSnapshot(context)
            val views = buildRemoteViews(context, snapshot)
            for (widgetId in ids) {
                manager.updateAppWidget(widgetId, views)
            }
        }

        private suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
            return try {
                val db = InOutFlowDatabase.getInstance(context)
                val dao = db.dao()
                val prefs = AppPreferences(context)

                val books = dao.getAllBooksOnce()
                val activeBookId = prefs.activeBookId.first()
                val activeBooks = books.filter { !it.isArchived }
                val activeBook = activeBooks.firstOrNull { it.id == activeBookId }
                    ?: activeBooks.firstOrNull()
                    ?: books.firstOrNull()

                val allTx = dao.getAllTransactionsOnce()
                val bookTx = if (activeBook != null) {
                    allTx.filter { it.bookId == activeBook.id }
                } else {
                    emptyList()
                }

                val (startDate, endDate) = PeriodFilter.ThisMonth.dateRange()
                val summary = CashflowCalculator.calculateSummary(
                    book = activeBook,
                    allBookTransactions = bookTx,
                    startDate = startDate,
                    endDate = endDate
                )

                val currency = activeBook?.currency ?: "IDR"
                val (year, month) = DateUtils.currentYearMonth()

                WidgetSnapshot(
                    bookName = activeBook?.name ?: "KasFlo",
                    monthLabel = DateUtils.formatMonthLabel(year, month),
                    balanceFormatted = FormatUtils.formatRupiah(summary.currentBalance, currency = currency),
                    monthInFormatted = "↓ ${FormatUtils.formatCompactRupiah(summary.totalInflow, currency)}",
                    monthOutFormatted = "↑ ${FormatUtils.formatCompactRupiah(summary.totalOutflow, currency)}"
                )
            } catch (_: Exception) {
                WidgetSnapshot(
                    bookName = "KasFlo",
                    monthLabel = "Bulan Ini",
                    balanceFormatted = "Rp 0",
                    monthInFormatted = "↓ Rp 0",
                    monthOutFormatted = "↑ Rp 0"
                )
            }
        }

        private fun buildRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_kasflo_quick_add)
            views.setTextViewText(R.id.widget_book_name, snapshot.bookName)
            views.setTextViewText(R.id.widget_month_badge, snapshot.monthLabel)
            views.setTextViewText(R.id.widget_balance_value, snapshot.balanceFormatted)
            views.setTextViewText(R.id.widget_month_in, snapshot.monthInFormatted)
            views.setTextViewText(R.id.widget_month_out, snapshot.monthOutFormatted)

            val immutableFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            // Tap header or balance opens Dashboard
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
            views.setOnClickPendingIntent(R.id.widget_book_name, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_logo, openAppPendingIntent)

            // Tap "+ Masuk" opens Quick Add pre-selected to FlowType.IN
            val quickInIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_WIDGET_QUICK_ADD
                putExtra(EXTRA_QUICK_ADD_FLOW, FlowType.IN)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val quickInPendingIntent = PendingIntent.getActivity(
                context,
                REQ_QUICK_IN,
                quickInIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.btn_widget_quick_in, quickInPendingIntent)

            // Tap "- Keluar" opens Quick Add pre-selected to FlowType.OUT
            val quickOutIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_WIDGET_QUICK_ADD
                putExtra(EXTRA_QUICK_ADD_FLOW, FlowType.OUT)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val quickOutPendingIntent = PendingIntent.getActivity(
                context,
                REQ_QUICK_OUT,
                quickOutIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.btn_widget_quick_out, quickOutPendingIntent)

            // Tap refresh icon syncs balance immediately
            val refreshIntent = Intent(context, KasFloWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_REFRESH,
                refreshIntent,
                immutableFlags
            )
            views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPendingIntent)

            return views
        }
    }
}
