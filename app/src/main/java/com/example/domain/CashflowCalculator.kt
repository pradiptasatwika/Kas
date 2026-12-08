package com.example.domain

import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.local.TransactionEntity
import com.example.util.DateUtils

object CashflowCalculator {

    fun calculateSummary(
        book: BookEntity?,
        allBookTransactions: List<TransactionEntity>,
        startDate: String,
        endDate: String
    ): CashflowSummary {
        val openingBalance = book?.openingBalance ?: 0L
        var allTimeInflow = 0L
        var allTimeOutflow = 0L
        var periodInflow = 0L
        var periodOutflow = 0L

        for (tx in allBookTransactions) {
            if (tx.flowType == FlowType.IN) {
                allTimeInflow += tx.amount
                if (tx.txDate in startDate..endDate) {
                    periodInflow += tx.amount
                }
            } else if (tx.flowType == FlowType.OUT) {
                allTimeOutflow += tx.amount
                if (tx.txDate in startDate..endDate) {
                    periodOutflow += tx.amount
                }
            }
        }

        val netCashflow = periodInflow - periodOutflow
        val currentBalance = openingBalance + allTimeInflow - allTimeOutflow

        return CashflowSummary(
            totalInflow = periodInflow,
            totalOutflow = periodOutflow,
            netCashflow = netCashflow,
            openingBalance = openingBalance,
            allTimeInflow = allTimeInflow,
            allTimeOutflow = allTimeOutflow,
            currentBalance = currentBalance
        )
    }

    fun calculateBookStats(
        books: List<BookEntity>,
        allTransactions: List<TransactionEntity>
    ): List<BookWithStats> {
        val groupedByBook = allTransactions.groupBy { it.bookId }
        return books.map { book ->
            val txs = groupedByBook[book.id].orEmpty()
            var inflow = 0L
            var outflow = 0L
            for (tx in txs) {
                if (tx.flowType == FlowType.IN) inflow += tx.amount
                else if (tx.flowType == FlowType.OUT) outflow += tx.amount
            }
            BookWithStats(
                book = book,
                currentBalance = book.openingBalance + inflow - outflow,
                totalInflowAllTime = inflow,
                totalOutflowAllTime = outflow,
                transactionCount = txs.size
            )
        }
    }

    fun calculateCategoryBreakdown(
        periodTransactions: List<TransactionEntity>,
        categoriesById: Map<Long, CategoryEntity>,
        flowType: String = FlowType.OUT
    ): List<CategoryBreakdownItem> {
        val filtered = periodTransactions.filter { it.flowType == flowType }
        val grandTotal = filtered.sumOf { it.amount }
        if (grandTotal <= 0L) return emptyList()

        return filtered
            .groupBy { it.categoryId }
            .mapNotNull { (catId, txs) ->
                val category = categoriesById[catId] ?: return@mapNotNull null
                val total = txs.sumOf { it.amount }
                val pct = ((total.toDouble() / grandTotal.toDouble()) * 100.0).toFloat()
                CategoryBreakdownItem(
                    category = category,
                    totalAmount = total,
                    percentage = pct,
                    transactionCount = txs.size
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    fun calculateBudgetProgress(
        bookTransactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        year: Int,
        month: Int
    ): List<BudgetProgressItem> {
        val (monthStart, monthEnd) = DateUtils.monthRangeIso(year, month)
        val spentByCategory = mutableMapOf<Long, Long>()

        for (tx in bookTransactions) {
            if (tx.flowType == FlowType.OUT && tx.txDate in monthStart..monthEnd) {
                spentByCategory[tx.categoryId] = (spentByCategory[tx.categoryId] ?: 0L) + tx.amount
            }
        }

        return categories
            .filter { it.flowType == FlowType.OUT && (it.monthlyBudget ?: 0L) > 0L }
            .map { category ->
                val budget = category.monthlyBudget ?: 0L
                val spent = spentByCategory[category.id] ?: 0L
                val utilization = if (budget > 0L) {
                    ((spent.toDouble() / budget.toDouble()) * 100.0).toFloat()
                } else {
                    0f
                }
                BudgetProgressItem(
                    category = category,
                    spentAmount = spent,
                    monthlyBudget = budget,
                    utilizationPercent = utilization,
                    remainingAmount = budget - spent
                )
            }
            .sortedByDescending { it.utilizationPercent }
    }

    fun calculateDailyTrend(
        periodTransactions: List<TransactionEntity>,
        maxBars: Int = 7
    ): List<DailyFlowPoint> {
        if (periodTransactions.isEmpty()) return emptyList()
        val byDate = periodTransactions.groupBy { it.txDate }
        val sortedDates = byDate.keys.sorted().takeLast(maxBars)
        return sortedDates.map { date ->
            val items = byDate[date].orEmpty()
            var inflow = 0L
            var outflow = 0L
            for (tx in items) {
                if (tx.flowType == FlowType.IN) inflow += tx.amount
                else if (tx.flowType == FlowType.OUT) outflow += tx.amount
            }
            DailyFlowPoint(
                date = date,
                shortLabel = DateUtils.formatShortDate(date),
                inflow = inflow,
                outflow = outflow
            )
        }
    }

    fun groupTransactionsByDate(
        transactions: List<TransactionWithDetails>
    ): List<DailyTransactionGroup> {
        if (transactions.isEmpty()) return emptyList()
        return transactions
            .groupBy { it.transaction.txDate }
            .entries
            .sortedByDescending { it.key }
            .map { (date, items) ->
                var inflow = 0L
                var outflow = 0L
                for (item in items) {
                    if (item.transaction.flowType == FlowType.IN) inflow += item.transaction.amount
                    else if (item.transaction.flowType == FlowType.OUT) outflow += item.transaction.amount
                }
                DailyTransactionGroup(
                    date = date,
                    displayDate = DateUtils.formatFriendlyDateHeader(date),
                    inflow = inflow,
                    outflow = outflow,
                    netAmount = inflow - outflow,
                    items = items.sortedWith(
                        compareByDescending<TransactionWithDetails> { it.transaction.occurredAt }
                            .thenByDescending { it.transaction.id }
                    )
                )
            }
    }
}
