package com.example.data.repository

import android.net.Uri
import androidx.room.withTransaction
import com.example.data.backup.BackupExportManager
import com.example.data.backup.BackupParseResult
import com.example.data.backup.BackupPayload
import com.example.data.local.AppFontOption
import com.example.data.local.AppPreferences
import com.example.data.local.AppearanceConfig
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FontSizeOption
import com.example.data.local.InOutFlowDatabase
import com.example.data.local.ReceiptStorage
import com.example.data.local.SampleDataSeeder
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePreset
import com.example.data.local.TransactionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class InOutFlowRepository(
    private val database: InOutFlowDatabase,
    private val preferences: AppPreferences,
    private val receiptStorage: ReceiptStorage
) {
    private val dao = database.dao()

    val books: Flow<List<BookEntity>> = dao.observeAllBooks()
    val categories: Flow<List<CategoryEntity>> = dao.observeAllCategories()
    val transactions: Flow<List<TransactionEntity>> = dao.observeAllTransactions()
    val activeBookId: Flow<Long?> = preferences.activeBookId
    val themeMode: Flow<ThemeMode> = preferences.themeMode
    val appearanceConfig: Flow<AppearanceConfig> = preferences.appearanceConfig
    val githubRepo: Flow<String> = preferences.githubRepo
    val tutorialCompleted: Flow<Boolean> = preferences.tutorialCompleted
    val widgetBalanceScope: Flow<String> = preferences.widgetBalanceScope
    val hideBalance: Flow<Boolean> = preferences.hideBalance

    suspend fun ensureInitialized() {
        val alreadySeeded = preferences.initialSeeded.first()
        val bookCount = dao.countBooks()
        if (!alreadySeeded && bookCount == 0) {
            seedSampleData()
            preferences.setInitialSeeded(true)
        } else if (bookCount == 0) {
            // Ensure at least one default book and default categories exist
            resetToEmptyWorkspace()
        }
    }

    suspend fun seedSampleData() {
        receiptStorage.clearAllReceipts()
        var firstBookId = 0L
        database.withTransaction {
            dao.deleteAllTransactions()
            dao.deleteAllCategories()
            dao.deleteAllBooks()

            val defaultBooks = SampleDataSeeder.defaultBooks()
            val bookIds = defaultBooks.map { dao.insertBook(it) }
            firstBookId = bookIds.first()

            val categoryMap = mutableMapOf<String, Long>()
            for (cat in SampleDataSeeder.defaultCategories()) {
                val id = dao.insertCategory(cat)
                categoryMap[cat.name] = id
            }

            val sampleTx = SampleDataSeeder.buildSampleTransactions(
                kasHarianId = bookIds[0],
                tabunganId = bookIds[1],
                projectId = bookIds[2],
                categoryIdByName = categoryMap
            )
            dao.insertTransactions(sampleTx)
        }
        preferences.setActiveBookId(firstBookId)
        preferences.setInitialSeeded(true)
    }

    suspend fun resetToEmptyWorkspace() {
        receiptStorage.clearAllReceipts()
        var defaultBookId = 0L
        database.withTransaction {
            dao.deleteAllTransactions()
            dao.deleteAllCategories()
            dao.deleteAllBooks()

            defaultBookId = dao.insertBook(
                BookEntity(
                    name = "Kas Harian",
                    openingBalance = 0L,
                    currency = "IDR",
                    createdAt = System.currentTimeMillis(),
                    isArchived = false
                )
            )
            for (cat in SampleDataSeeder.defaultCategories()) {
                dao.insertCategory(cat.copy(monthlyBudget = null))
            }
        }
        preferences.setActiveBookId(defaultBookId)
        preferences.setInitialSeeded(true)
    }

    suspend fun setActiveBookId(bookId: Long) = preferences.setActiveBookId(bookId)
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setThemePreset(preset: ThemePreset) = preferences.setThemePreset(preset)
    suspend fun setFontOption(font: AppFontOption) = preferences.setFontOption(font)
    suspend fun setFontSize(size: FontSizeOption) = preferences.setFontSize(size)
    suspend fun setGithubRepo(repo: String) = preferences.setGithubRepo(repo)
    suspend fun setTutorialCompleted(completed: Boolean) = preferences.setTutorialCompleted(completed)
    suspend fun setWidgetBalanceScope(scope: String) = preferences.setWidgetBalanceScope(scope)
    suspend fun setHideBalance(hidden: Boolean) = preferences.setHideBalance(hidden)

    // Books CRUD
    suspend fun addBook(name: String, openingBalance: Long, currency: String = "IDR"): Long {
        val id = dao.insertBook(
            BookEntity(
                name = name.trim(),
                openingBalance = openingBalance,
                currency = currency.ifBlank { "IDR" },
                createdAt = System.currentTimeMillis(),
                isArchived = false
            )
        )
        preferences.setActiveBookId(id)
        return id
    }

    suspend fun updateBook(book: BookEntity) {
        dao.updateBook(book.copy(name = book.name.trim()))
    }

    suspend fun setBookArchived(bookId: Long, archived: Boolean): Result<Unit> {
        val allBooks = dao.getAllBooksOnce()
        val activeBooks = allBooks.filter { !it.isArchived }
        if (archived && activeBooks.size <= 1 && activeBooks.any { it.id == bookId }) {
            return Result.failure(IllegalStateException("Minimal harus ada 1 buku kas yang aktif."))
        }
        dao.setBookArchived(bookId, archived)
        if (archived) {
            val fallback = allBooks.firstOrNull { !it.isArchived && it.id != bookId }
            if (fallback != null) {
                preferences.setActiveBookId(fallback.id)
            }
        }
        return Result.success(Unit)
    }

    // Categories CRUD
    suspend fun addCategory(
        name: String,
        flowType: String,
        icon: String,
        color: String,
        monthlyBudget: Long?
    ): Long {
        val existingCount = dao.getAllCategoriesOnce().count { it.flowType == flowType }
        return dao.insertCategory(
            CategoryEntity(
                name = name.trim(),
                flowType = flowType,
                icon = icon,
                color = color,
                monthlyBudget = monthlyBudget?.takeIf { it > 0L },
                sortOrder = existingCount + 1
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity) {
        dao.updateCategory(
            category.copy(
                name = category.name.trim(),
                monthlyBudget = category.monthlyBudget?.takeIf { it > 0L }
            )
        )
    }

    suspend fun deleteCategory(category: CategoryEntity): Result<Unit> {
        val txCount = dao.countTransactionsForCategory(category.id)
        if (txCount > 0) {
            return Result.failure(
                IllegalStateException("Kategori '${category.name}' masih digunakan oleh $txCount transaksi. Ubah transaksi terkait terlebih dahulu.")
            )
        }
        val sameFlowCount = dao.getAllCategoriesOnce().count { it.flowType == category.flowType }
        if (sameFlowCount <= 1) {
            return Result.failure(
                IllegalStateException("Minimal harus tersisa 1 kategori untuk tipe ${category.flowType}.")
            )
        }
        dao.deleteCategory(category)
        return Result.success(Unit)
    }

    // Transactions CRUD
    suspend fun saveReceiptImage(uri: Uri): String? = receiptStorage.saveReceiptFromUri(uri)

    suspend fun saveTransaction(
        existingId: Long? = null,
        bookId: Long,
        categoryId: Long,
        flowType: String,
        amount: Long,
        txDate: String,
        note: String,
        attachmentPath: String?,
        previousAttachmentPath: String? = null
    ) {
        val now = System.currentTimeMillis()
        if (existingId != null && existingId > 0L) {
            val all = dao.getAllTransactionsOnce()
            val old = all.firstOrNull { it.id == existingId }
            val updated = TransactionEntity(
                id = existingId,
                bookId = bookId,
                categoryId = categoryId,
                flowType = flowType,
                amount = amount,
                txDate = txDate,
                occurredAt = old?.occurredAt ?: now,
                note = note.trim(),
                attachmentPath = attachmentPath,
                createdAt = old?.createdAt ?: now,
                updatedAt = now
            )
            dao.updateTransaction(updated)
            if (previousAttachmentPath != null && previousAttachmentPath != attachmentPath) {
                receiptStorage.deleteReceipt(previousAttachmentPath)
            }
        } else {
            dao.insertTransaction(
                TransactionEntity(
                    bookId = bookId,
                    categoryId = categoryId,
                    flowType = flowType,
                    amount = amount,
                    txDate = txDate,
                    occurredAt = now,
                    note = note.trim(),
                    attachmentPath = attachmentPath,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        dao.deleteTransactionById(transaction.id)
        receiptStorage.deleteReceipt(transaction.attachmentPath)
    }

    // Export & Backup / Restore
    suspend fun buildCsvExport(bookIdFilter: Long? = null): String {
        val booksList = dao.getAllBooksOnce()
        val categoriesList = dao.getAllCategoriesOnce()
        val allTx = dao.getAllTransactionsOnce()
        val targetTx = if (bookIdFilter != null) allTx.filter { it.bookId == bookIdFilter } else allTx
        return BackupExportManager.exportToCsv(booksList, categoriesList, targetTx)
    }

    suspend fun buildJsonBackup(): String {
        val booksList = dao.getAllBooksOnce()
        val categoriesList = dao.getAllCategoriesOnce()
        val allTx = dao.getAllTransactionsOnce()
        return BackupExportManager.exportToJson(booksList, categoriesList, allTx)
    }

    fun validateBackupJson(rawJson: String): BackupParseResult {
        return BackupExportManager.parseAndValidateBackup(rawJson)
    }

    suspend fun applyValidatedBackup(payload: BackupPayload) {
        database.withTransaction {
            dao.deleteAllTransactions()
            dao.deleteAllCategories()
            dao.deleteAllBooks()

            dao.insertBooks(payload.books)
            dao.insertCategories(payload.categories)
            dao.insertTransactions(payload.transactions)
        }
        val firstActive = payload.books.firstOrNull { !it.isArchived } ?: payload.books.first()
        preferences.setActiveBookId(firstActive.id)
        preferences.setInitialSeeded(true)
    }
}
