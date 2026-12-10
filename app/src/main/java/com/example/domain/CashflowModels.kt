package com.example.domain

import com.example.data.local.AppLanguage
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.util.DateUtils

sealed class PeriodFilter {
    data object Today : PeriodFilter()
    data object ThisWeek : PeriodFilter()
    data object ThisMonth : PeriodFilter()
    data class SpecificMonth(val year: Int, val month: Int) : PeriodFilter()
    data class CustomRange(val startDate: String, val endDate: String) : PeriodFilter()

    fun dateRange(): Pair<String, String> = when (this) {
        Today -> {
            val t = DateUtils.todayIso()
            t to t
        }
        ThisWeek -> DateUtils.weekRangeIso()
        ThisMonth -> {
            val (y, m) = DateUtils.currentYearMonth()
            DateUtils.monthRangeIso(y, m)
        }
        is SpecificMonth -> DateUtils.monthRangeIso(year, month)
        is CustomRange -> if (startDate <= endDate) startDate to endDate else endDate to startDate
    }

    fun budgetYearMonth(): Pair<Int, Int> = when (this) {
        is SpecificMonth -> year to month
        is CustomRange -> DateUtils.yearMonthFromIso(dateRange().second)
        Today, ThisWeek, ThisMonth -> DateUtils.currentYearMonth()
    }

    fun displayLabel(language: AppLanguage = DateUtils.currentLanguage): String = when (this) {
        Today -> if (language == AppLanguage.ENGLISH) "Today" else "Hari Ini"
        ThisWeek -> if (language == AppLanguage.ENGLISH) "This Week" else "Minggu Ini"
        ThisMonth -> if (language == AppLanguage.ENGLISH) "This Month" else "Bulan Ini"
        is SpecificMonth -> DateUtils.formatMonthLabel(year, month)
        is CustomRange -> {
            val (s, e) = dateRange()
            "${DateUtils.formatShortDate(s)} - ${DateUtils.formatShortDate(e)}"
        }
    }
}

data class CashflowSummary(
    val totalInflow: Long = 0L,
    val totalOutflow: Long = 0L,
    val netCashflow: Long = 0L,
    val openingBalance: Long = 0L,
    val allTimeInflow: Long = 0L,
    val allTimeOutflow: Long = 0L,
    val currentBalance: Long = 0L
)

data class CategoryBreakdownItem(
    val category: CategoryEntity,
    val totalAmount: Long,
    val percentage: Float,
    val transactionCount: Int
)

data class BudgetProgressItem(
    val category: CategoryEntity,
    val spentAmount: Long,
    val monthlyBudget: Long,
    val utilizationPercent: Float,
    val remainingAmount: Long
)

data class DailyFlowPoint(
    val date: String,
    val shortLabel: String,
    val inflow: Long,
    val outflow: Long
)

data class TransactionWithDetails(
    val transaction: TransactionEntity,
    val category: CategoryEntity?,
    val book: BookEntity?
)

data class DailyTransactionGroup(
    val date: String,
    val displayDate: String,
    val inflow: Long,
    val outflow: Long,
    val netAmount: Long,
    val items: List<TransactionWithDetails>
)

data class BookWithStats(
    val book: BookEntity,
    val currentBalance: Long,
    val totalInflowAllTime: Long,
    val totalOutflowAllTime: Long,
    val transactionCount: Int
)
