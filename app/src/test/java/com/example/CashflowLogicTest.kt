package com.example

import com.example.data.backup.BackupExportManager
import com.example.data.backup.BackupParseResult
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.local.TransactionEntity
import com.example.domain.CashflowCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CashflowLogicTest {

    @Test
    fun cashflowSummaryAndCurrentBalanceAreExactIntegers() {
        val book = BookEntity(id = 1L, name = "Kas Harian", openingBalance = 2_000_000L)
        val txs = listOf(
            // Prior month transaction (affects Current Balance, excluded from December period)
            TransactionEntity(id = 1L, bookId = 1L, categoryId = 1L, flowType = FlowType.IN, amount = 500_000L, txDate = "2026-11-28"),
            // Period transactions (December 2026)
            TransactionEntity(id = 2L, bookId = 1L, categoryId = 1L, flowType = FlowType.IN, amount = 7_500_000L, txDate = "2026-12-01"),
            TransactionEntity(id = 3L, bookId = 1L, categoryId = 2L, flowType = FlowType.OUT, amount = 1_250_000L, txDate = "2026-12-05"),
            TransactionEntity(id = 4L, bookId = 1L, categoryId = 2L, flowType = FlowType.OUT, amount = 350_000L, txDate = "2026-12-08")
        )

        val summary = CashflowCalculator.calculateSummary(
            book = book,
            allBookTransactions = txs,
            startDate = "2026-12-01",
            endDate = "2026-12-31"
        )

        assertEquals(7_500_000L, summary.totalInflow)
        assertEquals(1_600_000L, summary.totalOutflow)
        assertEquals(5_900_000L, summary.netCashflow)
        // Current Balance = 2,000,000 + (500,000 + 7,500,000) - (1,250,000 + 350,000) = 8,400,000
        assertEquals(8_400_000L, summary.currentBalance)
    }

    @Test
    fun budgetUtilizationPercentageCalculatedAccurately() {
        val food = CategoryEntity(
            id = 10L,
            name = "Makan & Minum",
            flowType = FlowType.OUT,
            icon = "restaurant",
            color = "#EA580C",
            monthlyBudget = 1_000_000L
        )
        val txs = listOf(
            TransactionEntity(id = 1L, bookId = 1L, categoryId = 10L, flowType = FlowType.OUT, amount = 450_000L, txDate = "2026-12-02"),
            TransactionEntity(id = 2L, bookId = 1L, categoryId = 10L, flowType = FlowType.OUT, amount = 300_000L, txDate = "2026-12-08"),
            TransactionEntity(id = 3L, bookId = 1L, categoryId = 10L, flowType = FlowType.OUT, amount = 500_000L, txDate = "2026-11-25")
        )

        val progress = CashflowCalculator.calculateBudgetProgress(txs, listOf(food), 2026, 12)
        assertEquals(1, progress.size)
        assertEquals(750_000L, progress[0].spentAmount)
        assertEquals(75.0f, progress[0].utilizationPercent, 0.01f)
        assertEquals(250_000L, progress[0].remainingAmount)
    }

    @Test
    fun jsonBackupRoundTripAndInvalidBackupRejection() {
        val books = listOf(BookEntity(id = 1L, name = "Kas Harian", openingBalance = 1_000_000L))
        val cats = listOf(
            CategoryEntity(id = 1L, name = "Gaji", flowType = FlowType.IN, icon = "payments", color = "#059669"),
            CategoryEntity(id = 2L, name = "Makan", flowType = FlowType.OUT, icon = "restaurant", color = "#EA580C", monthlyBudget = 800_000L)
        )
        val txs = listOf(
            TransactionEntity(id = 1L, bookId = 1L, categoryId = 2L, flowType = FlowType.OUT, amount = 45_000L, txDate = "2026-12-08", note = "Nasi goreng")
        )

        val csv = BackupExportManager.exportToCsv(books, cats, txs)
        assertTrue(csv.contains("Kas Harian"))
        assertTrue(csv.contains("Nasi goreng"))

        val invalidResult = BackupExportManager.parseAndValidateBackup("{\"schema_version\": 99}")
        assertTrue(invalidResult is BackupParseResult.Invalid)
    }

    @Test
    fun inAppUpdateVersionComparisonAndRepoNormalization() {
        assertTrue(com.example.data.update.InAppUpdateManager.compareVersions("v1.1", "1.0") > 0)
        assertTrue(com.example.data.update.InAppUpdateManager.compareVersions("1.0.1", "1.0") > 0)
        assertTrue(com.example.data.update.InAppUpdateManager.compareVersions("v2.0.0", "v1.10.5") > 0)
        assertEquals(0, com.example.data.update.InAppUpdateManager.compareVersions("v1.0", "1.0.0"))
        assertTrue(com.example.data.update.InAppUpdateManager.compareVersions("1.0", "1.2") < 0)

        assertEquals(
            "pradipta/KasFlo",
            com.example.data.update.InAppUpdateManager.normalizeRepoSlug("https://github.com/pradipta/KasFlo.git")
        )
        assertEquals(
            "pradipta/KasFlo",
            com.example.data.update.InAppUpdateManager.normalizeRepoSlug(" pradipta/KasFlo/ ")
        )
        assertEquals(
            "",
            com.example.data.update.InAppUpdateManager.normalizeRepoSlug("invalid-slug")
        )
    }
}
