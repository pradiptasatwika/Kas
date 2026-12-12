package com.example.ui

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.backup.BackupParseResult
import com.example.data.backup.BackupPayload
import com.example.data.backup.ExcelImportManager
import com.example.data.backup.SpreadsheetImportPreview
import com.example.data.backup.SpreadsheetParseResult
import com.example.data.local.AppFontOption
import com.example.data.local.AppLanguage
import com.example.data.local.AppearanceConfig
import com.example.data.local.BookEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FlowType
import com.example.data.local.FontSizeOption
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePreset
import com.example.data.local.TransactionEntity
import com.example.data.ocr.ScannedTransactionBatchItem
import com.example.data.repository.InOutFlowRepository
import com.example.data.update.InAppUpdateManager
import com.example.data.update.InstallSessionEvent
import com.example.data.update.ReleaseInfo
import com.example.data.update.UpdateCheckResult
import com.example.data.update.UpdateInstallEventBus
import com.example.ui.components.UpdateUiState
import com.example.domain.BookWithStats
import com.example.domain.BudgetProgressItem
import com.example.domain.CashflowCalculator
import com.example.domain.CashflowSummary
import com.example.domain.CategoryBreakdownItem
import com.example.domain.DailyFlowPoint
import com.example.domain.DailyTransactionGroup
import com.example.domain.PeriodFilter
import com.example.domain.TransactionWithDetails
import com.example.util.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class AppTab(val route: String, val label: String) {
    DASHBOARD("dashboard", "Ringkasan"),
    HISTORY("history", "Riwayat"),
    MANAGE("manage", "Buku & Kategori"),
    SETTINGS("settings", "Data")
}

data class HistoryFilters(
    val query: String = "",
    val flowType: String? = null,
    val categoryId: Long? = null,
    val limitToSelectedPeriod: Boolean = true
)

data class KasFloUiState(
    val isLoading: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePreset: ThemePreset = ThemePreset.OCEAN_TEAL,
    val fontOption: AppFontOption = AppFontOption.PLUS_JAKARTA,
    val fontSize: FontSizeOption = FontSizeOption.NORMAL,
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val hideBalance: Boolean = false,
    val activeBook: BookEntity? = null,
    val activeBooks: List<BookWithStats> = emptyList(),
    val archivedBooks: List<BookWithStats> = emptyList(),
    val allCategories: List<CategoryEntity> = emptyList(),
    val inCategories: List<CategoryEntity> = emptyList(),
    val outCategories: List<CategoryEntity> = emptyList(),
    val periodFilter: PeriodFilter = PeriodFilter.ThisMonth,
    val summary: CashflowSummary = CashflowSummary(),
    val expenseBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val incomeBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val budgetProgress: List<BudgetProgressItem> = emptyList(),
    val budgetMonthLabel: String = "",
    val dailyTrend: List<DailyFlowPoint> = emptyList(),
    val recentTransactions: List<TransactionWithDetails> = emptyList(),
    val historyFilters: HistoryFilters = HistoryFilters(),
    val historyGroups: List<DailyTransactionGroup> = emptyList(),
    val filteredHistoryCount: Int = 0,
    val totalTransactionCountAllBooks: Int = 0
)

private data class RawDataBundle(
    val books: List<BookEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val activeBookId: Long?,
    val appearance: AppearanceConfig
)

class KasFloViewModel(
    private val repository: InOutFlowRepository,
    private val updateManager: InAppUpdateManager,
    private val onWidgetDataChanged: () -> Unit = {}
) : ViewModel() {

    private val _periodFilter = MutableStateFlow<PeriodFilter>(PeriodFilter.ThisMonth)
    private val _historyFilters = MutableStateFlow(HistoryFilters())
    private val _isInitialized = MutableStateFlow(false)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pendingRestore = MutableStateFlow<BackupPayload?>(null)
    val pendingRestore: StateFlow<BackupPayload?> = _pendingRestore.asStateFlow()

    private val _pendingExcelImport = MutableStateFlow<SpreadsheetImportPreview?>(null)
    val pendingExcelImport: StateFlow<SpreadsheetImportPreview?> = _pendingExcelImport.asStateFlow()

    private val _restoreError = MutableStateFlow<String?>(null)
    val restoreError: StateFlow<String?> = _restoreError.asStateFlow()

    // In-App Update Pipeline state
    val githubRepo: StateFlow<String> = repository.githubRepo.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )
    val widgetBalanceScope: StateFlow<String> = repository.widgetBalanceScope.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = com.example.data.local.AppPreferences.SCOPE_ACTIVE_BOOK
    )
    private val _updateUiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateUiState: StateFlow<UpdateUiState> = _updateUiState.asStateFlow()

    private val _showUpdateSheet = MutableStateFlow(false)
    val showUpdateSheet: StateFlow<Boolean> = _showUpdateSheet.asStateFlow()

    private val _showTutorial = MutableStateFlow(false)
    val showTutorial: StateFlow<Boolean> = _showTutorial.asStateFlow()

    val inputTutorialCompleted: StateFlow<Boolean?> = repository.inputTutorialCompleted.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val settingsTutorialCompleted: StateFlow<Boolean?> = repository.settingsTutorialCompleted.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val _availableRelease = MutableStateFlow<ReleaseInfo?>(null)
    val availableRelease: StateFlow<ReleaseInfo?> = _availableRelease.asStateFlow()

    private val _installConfirmIntent = MutableSharedFlow<Intent>(extraBufferCapacity = 4)
    val installConfirmIntent: SharedFlow<Intent> = _installConfirmIntent.asSharedFlow()

    private var downloadJob: Job? = null
    private var pendingApkForInstall: Pair<ReleaseInfo, File>? = null

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            _isInitialized.value = true
            onWidgetDataChanged()

            if (!repository.tutorialCompleted.first()) {
                _showTutorial.value = true
            }

            // Automatically clean up leftover installer APK after self-update
            val cleanedNotice = withContext(Dispatchers.IO) {
                updateManager.cleanupAfterStartupIfNeeded()
            }
            if (!cleanedNotice.isNullOrBlank()) {
                showMessage(cleanedNotice)
            }

            // Auto-check GitHub Releases on launch using hardcoded pradiptasatwika/Kas repository
            val res = updateManager.checkLatestRelease(
                InAppUpdateManager.DEFAULT_GITHUB_REPO,
                BuildConfig.VERSION_NAME
            )
            if (res is UpdateCheckResult.UpdateAvailable) {
                _availableRelease.value = res.release
                _updateUiState.value = UpdateUiState.Available(res.release)
                _showUpdateSheet.value = true
            }
        }

        // Listen to PackageInstaller BroadcastReceiver events
        viewModelScope.launch {
            UpdateInstallEventBus.events.collect { event ->
                when (event) {
                    is InstallSessionEvent.PendingUserConfirmation -> {
                        val current = _updateUiState.value
                        if (current is UpdateUiState.Installing) {
                            _updateUiState.value = current.copy(awaitingUserConfirm = true)
                        }
                        _installConfirmIntent.tryEmit(event.confirmIntent)
                    }
                    is InstallSessionEvent.Succeeded -> {
                        pendingApkForInstall = null
                        _availableRelease.value = null
                        val cleanedLabel = if (event.cleanedBytes > 0L) {
                            "File APK unduhan (${InAppUpdateManager.formatBytes(event.cleanedBytes)}) telah dihapus otomatis."
                        } else {
                            "File installer sementara sudah dibersihkan otomatis."
                        }
                        _updateUiState.value = UpdateUiState.Completed(
                            "KasFlo berhasil diperbarui! $cleanedLabel"
                        )
                    }
                    is InstallSessionEvent.Cancelled -> {
                        pendingApkForInstall = null
                        _updateUiState.value = UpdateUiState.Error(
                            message = "Pemasangan dibatalkan. File APK unduhan sudah dihapus otomatis agar penyimpanan tetap lega.",
                            canRetry = true
                        )
                    }
                    is InstallSessionEvent.Failed -> {
                        pendingApkForInstall = null
                        _updateUiState.value = UpdateUiState.Error(
                            message = "${event.message} File APK sementara telah dibersihkan.",
                            canRetry = true
                        )
                    }
                }
            }
        }
    }

    private val rawBundleFlow = combine(
        repository.books,
        repository.categories,
        repository.transactions,
        repository.activeBookId,
        repository.appearanceConfig
    ) { books, categories, transactions, activeBookId, appearance ->
        RawDataBundle(
            books = books,
            categories = categories,
            transactions = transactions,
            activeBookId = activeBookId,
            appearance = appearance
        )
    }

    val uiState: StateFlow<KasFloUiState> = combine(
        rawBundleFlow,
        _periodFilter,
        _historyFilters,
        _isInitialized,
        repository.hideBalance
    ) { bundle, periodFilter, historyFilters, initialized, hideBalance ->
        DateUtils.currentLanguage = bundle.appearance.language
        val bookStats = CashflowCalculator.calculateBookStats(bundle.books, bundle.transactions)
        val activeBooks = bookStats.filter { !it.book.isArchived }
        val archivedBooks = bookStats.filter { it.book.isArchived }

        val activeBook = activeBooks.firstOrNull { it.book.id == bundle.activeBookId }?.book
            ?: activeBooks.firstOrNull()?.book
            ?: bundle.books.firstOrNull()

        val categoriesById = bundle.categories.associateBy { it.id }
        val booksById = bundle.books.associateBy { it.id }

        val bookTransactions = if (activeBook != null) {
            bundle.transactions.filter { it.bookId == activeBook.id }
        } else {
            emptyList()
        }

        val (startDate, endDate) = periodFilter.dateRange()
        val periodTransactions = bookTransactions.filter { it.txDate in startDate..endDate }

        val summary = CashflowCalculator.calculateSummary(
            book = activeBook,
            allBookTransactions = bookTransactions,
            startDate = startDate,
            endDate = endDate
        )

        val expenseBreakdown = CashflowCalculator.calculateCategoryBreakdown(
            periodTransactions = periodTransactions,
            categoriesById = categoriesById,
            flowType = FlowType.OUT
        )
        val incomeBreakdown = CashflowCalculator.calculateCategoryBreakdown(
            periodTransactions = periodTransactions,
            categoriesById = categoriesById,
            flowType = FlowType.IN
        )

        val (budgetYear, budgetMonth) = periodFilter.budgetYearMonth()
        val budgetProgress = CashflowCalculator.calculateBudgetProgress(
            bookTransactions = bookTransactions,
            categories = bundle.categories,
            year = budgetYear,
            month = budgetMonth
        )

        val dailyTrend = CashflowCalculator.calculateDailyTrend(periodTransactions, maxBars = 7)

        val recentDetails = bookTransactions.take(5).map { tx ->
            TransactionWithDetails(
                transaction = tx,
                category = categoriesById[tx.categoryId],
                book = booksById[tx.bookId]
            )
        }

        // Filtered history for active book
        val baseHistoryPool = if (historyFilters.limitToSelectedPeriod) {
            periodTransactions
        } else {
            bookTransactions
        }
        val queryLower = historyFilters.query.trim().lowercase()
        val filteredDetails = baseHistoryPool
            .asSequence()
            .filter { tx ->
                historyFilters.flowType == null || tx.flowType == historyFilters.flowType
            }
            .filter { tx ->
                historyFilters.categoryId == null || tx.categoryId == historyFilters.categoryId
            }
            .map { tx ->
                TransactionWithDetails(
                    transaction = tx,
                    category = categoriesById[tx.categoryId],
                    book = booksById[tx.bookId]
                )
            }
            .filter { item ->
                if (queryLower.isEmpty()) true
                else {
                    item.transaction.note.lowercase().contains(queryLower) ||
                        (item.category?.name?.lowercase()?.contains(queryLower) == true) ||
                        item.transaction.amount.toString().contains(queryLower)
                }
            }
            .toList()

        val historyGroups = CashflowCalculator.groupTransactionsByDate(filteredDetails)

        KasFloUiState(
            isLoading = !initialized && bundle.books.isEmpty(),
            themeMode = bundle.appearance.themeMode,
            themePreset = bundle.appearance.themePreset,
            fontOption = bundle.appearance.fontOption,
            fontSize = bundle.appearance.fontSize,
            language = bundle.appearance.language,
            hideBalance = hideBalance,
            activeBook = activeBook,
            activeBooks = activeBooks,
            archivedBooks = archivedBooks,
            allCategories = bundle.categories,
            inCategories = bundle.categories.filter { it.flowType == FlowType.IN },
            outCategories = bundle.categories.filter { it.flowType == FlowType.OUT },
            periodFilter = periodFilter,
            summary = summary,
            expenseBreakdown = expenseBreakdown,
            incomeBreakdown = incomeBreakdown,
            budgetProgress = budgetProgress,
            budgetMonthLabel = DateUtils.formatMonthLabel(budgetYear, budgetMonth),
            dailyTrend = dailyTrend,
            recentTransactions = recentDetails,
            historyFilters = historyFilters,
            historyGroups = historyGroups,
            filteredHistoryCount = filteredDetails.size,
            totalTransactionCountAllBooks = bundle.transactions.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KasFloUiState()
    )

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun openTutorial() {
        _showTutorial.value = true
    }

    fun completeTutorial() {
        _showTutorial.value = false
        viewModelScope.launch {
            repository.setTutorialCompleted(true)
        }
    }

    fun completeInputTutorial() {
        viewModelScope.launch {
            repository.setInputTutorialCompleted(true)
        }
    }

    fun completeSettingsTutorial() {
        viewModelScope.launch {
            repository.setSettingsTutorialCompleted(true)
        }
    }

    fun setWidgetBalanceScope(scope: String) {
        viewModelScope.launch {
            repository.setWidgetBalanceScope(scope)
            onWidgetDataChanged()
            showMessage("Tampilan saldo widget diperbarui")
        }
    }

    fun toggleHideBalance() {
        val next = !uiState.value.hideBalance
        viewModelScope.launch {
            repository.setHideBalance(next)
            onWidgetDataChanged()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setThemePreset(preset: ThemePreset) {
        viewModelScope.launch { repository.setThemePreset(preset) }
    }

    fun setFontOption(font: AppFontOption) {
        viewModelScope.launch { repository.setFontOption(font) }
    }

    fun setFontSize(size: FontSizeOption) {
        viewModelScope.launch { repository.setFontSize(size) }
    }

    fun setLanguage(language: AppLanguage) {
        DateUtils.currentLanguage = language
        viewModelScope.launch {
            repository.setLanguage(language)
            onWidgetDataChanged()
            showMessage(
                if (language == AppLanguage.ENGLISH) "Language changed to English"
                else "Bahasa diubah ke Bahasa Indonesia"
            )
        }
    }

    fun cycleThemeMode() {
        val next = when (uiState.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
        val lang = uiState.value.language
        val prefix = if (lang == AppLanguage.ENGLISH) "Theme" else "Tema"
        showMessage("$prefix: ${next.displayLabel(lang)}")
    }

    fun selectBook(bookId: Long) {
        viewModelScope.launch {
            repository.setActiveBookId(bookId)
            onWidgetDataChanged()
        }
    }

    fun setPeriodFilter(filter: PeriodFilter) {
        _periodFilter.value = filter
    }

    fun shiftSpecificMonth(delta: Int) {
        val current = _periodFilter.value
        val (baseY, baseM) = when (current) {
            is PeriodFilter.SpecificMonth -> current.year to current.month
            else -> DateUtils.currentYearMonth()
        }
        val (newY, newM) = DateUtils.shiftMonth(baseY, baseM, delta)
        _periodFilter.value = PeriodFilter.SpecificMonth(newY, newM)
    }

    fun updateHistoryQuery(query: String) {
        _historyFilters.update { it.copy(query = query) }
    }

    fun updateHistoryFlowFilter(flowType: String?) {
        _historyFilters.update { current ->
            val clearCategory = flowType != null && current.categoryId != null &&
                uiState.value.allCategories.firstOrNull { it.id == current.categoryId }?.flowType != flowType
            current.copy(
                flowType = flowType,
                categoryId = if (clearCategory) null else current.categoryId
            )
        }
    }

    fun updateHistoryCategoryFilter(categoryId: Long?) {
        _historyFilters.update { it.copy(categoryId = categoryId) }
    }

    fun toggleHistoryPeriodScope(limitToPeriod: Boolean) {
        _historyFilters.update { it.copy(limitToSelectedPeriod = limitToPeriod) }
    }

    // Transactions
    suspend fun importReceiptImage(uri: Uri): String? = repository.saveReceiptImage(uri)

    fun saveTransaction(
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
        if (amount <= 0L) {
            showMessage("Nominal harus lebih dari 0.")
            return
        }
        viewModelScope.launch {
            repository.saveTransaction(
                existingId = existingId,
                bookId = bookId,
                categoryId = categoryId,
                flowType = flowType,
                amount = amount,
                txDate = txDate,
                note = note,
                attachmentPath = attachmentPath,
                previousAttachmentPath = previousAttachmentPath
            )
            val msg = if (existingId != null && existingId > 0L) {
                "Transaksi berhasil diperbarui"
            } else {
                if (flowType == FlowType.IN) "Uang masuk berhasil dicatat" else "Uang keluar berhasil dicatat"
            }
            onWidgetDataChanged()
            showMessage(msg)
        }
    }

    fun saveBatchTransactions(
        bookId: Long,
        items: List<ScannedTransactionBatchItem>
    ) {
        val valid = items.filter { it.amount > 0L }
        if (valid.isEmpty()) {
            showMessage(
                if (uiState.value.language == AppLanguage.ENGLISH) {
                    "Select at least 1 valid item to save."
                } else {
                    "Pilih minimal 1 item dengan nominal valid."
                }
            )
            return
        }
        viewModelScope.launch {
            repository.saveBatchTransactions(bookId = bookId, items = valid)
            onWidgetDataChanged()
            val msg = if (uiState.value.language == AppLanguage.ENGLISH) {
                "${valid.size} transactions saved"
            } else {
                "${valid.size} transaksi berhasil disimpan"
            }
            showMessage(msg)
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            onWidgetDataChanged()
            showMessage("Transaksi dihapus")
        }
    }

    // Books
    fun addBook(name: String, openingBalance: Long, currency: String = "IDR") {
        if (name.isBlank()) {
            showMessage("Nama buku kas tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            repository.addBook(name, openingBalance, currency)
            onWidgetDataChanged()
            showMessage("Buku kas '$name' ditambahkan")
        }
    }

    fun updateBook(book: BookEntity) {
        if (book.name.isBlank()) {
            showMessage("Nama buku kas tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            repository.updateBook(book)
            onWidgetDataChanged()
            showMessage("Buku kas '${book.name}' diperbarui")
        }
    }

    fun setBookArchived(book: BookEntity, archived: Boolean) {
        viewModelScope.launch {
            val res = repository.setBookArchived(book.id, archived)
            res.onSuccess {
                onWidgetDataChanged()
                showMessage(if (archived) "Buku '${book.name}' diarsipkan" else "Buku '${book.name}' diaktifkan kembali")
            }.onFailure { err ->
                showMessage(err.message ?: "Gagal mengubah status arsip buku.")
            }
        }
    }

    // Categories
    fun addCategory(
        name: String,
        flowType: String,
        icon: String,
        color: String,
        monthlyBudget: Long?
    ) {
        if (name.isBlank()) {
            showMessage("Nama kategori tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            repository.addCategory(name, flowType, icon, color, monthlyBudget)
            showMessage("Kategori '$name' ditambahkan")
        }
    }

    suspend fun addCategoryAndReturnId(
        name: String,
        flowType: String,
        icon: String,
        color: String,
        monthlyBudget: Long?
    ): Long? {
        if (name.isBlank()) {
            showMessage("Nama kategori tidak boleh kosong.")
            return null
        }
        val id = repository.addCategory(name, flowType, icon, color, monthlyBudget)
        showMessage("Kategori '${name.trim()}' ditambahkan")
        return id
    }

    fun updateCategory(category: CategoryEntity) {
        if (category.name.isBlank()) {
            showMessage("Nama kategori tidak boleh kosong.")
            return
        }
        viewModelScope.launch {
            repository.updateCategory(category)
            showMessage("Kategori '${category.name}' diperbarui")
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            val res = repository.deleteCategory(category)
            res.onSuccess {
                showMessage("Kategori '${category.name}' dihapus")
            }.onFailure { err ->
                showMessage(err.message ?: "Kategori tidak dapat dihapus.")
            }
        }
    }

    // Export / Backup / Restore / Sample Data
    fun exportCsvToUri(contentResolver: ContentResolver, uri: Uri, activeBookOnly: Boolean) {
        viewModelScope.launch {
            try {
                val bookId = if (activeBookOnly) uiState.value.activeBook?.id else null
                val csv = repository.buildCsvExport(bookId)
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Tidak dapat membuka file tujuan.")
                }
                showMessage("Berhasil ekspor laporan CSV")
            } catch (e: Exception) {
                showMessage("Gagal ekspor CSV: ${e.localizedMessage ?: "terjadi kesalahan"}")
            }
        }
    }

    fun exportJsonToUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            try {
                val json = repository.buildJsonBackup()
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: throw IllegalStateException("Tidak dapat membuka file tujuan.")
                }
                showMessage("Backup JSON berhasil disimpan")
            } catch (e: Exception) {
                showMessage("Gagal menyimpan backup JSON: ${e.localizedMessage ?: "terjadi kesalahan"}")
            }
        }
    }

    fun inspectBackupFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            try {
                val (bytes, displayName) = withContext(Dispatchers.IO) {
                    val data = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Tidak dapat membaca file yang dipilih.")
                    data to resolveDisplayName(contentResolver, uri)
                }

                // Auto-route Excel (.xlsx) or CSV files even if selected via the JSON Restore button
                val lowerName = displayName.lowercase()
                val looksLikeSpreadsheet = ExcelImportManager.isXlsxBytes(bytes) ||
                    lowerName.endsWith(".xlsx") ||
                    lowerName.endsWith(".csv") ||
                    lowerName.endsWith(".xls")

                if (looksLikeSpreadsheet) {
                    handleSpreadsheetBytes(bytes, displayName)
                    return@launch
                }

                val rawText = bytes.toString(Charsets.UTF_8)
                val trimmed = rawText.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
                if (!trimmed.startsWith("{") && !trimmed.startsWith("[")) {
                    // Fallback: treat non-JSON delimited text as CSV spreadsheet
                    handleSpreadsheetBytes(bytes, displayName)
                    return@launch
                }

                when (val result = repository.validateBackupJson(rawText)) {
                    is BackupParseResult.Valid -> {
                        _restoreError.value = null
                        _pendingExcelImport.value = null
                        _pendingRestore.value = result.payload
                    }
                    is BackupParseResult.Invalid -> {
                        _pendingRestore.value = null
                        _pendingExcelImport.value = null
                        _restoreError.value = result.errorMessage
                    }
                }
            } catch (e: Exception) {
                _pendingRestore.value = null
                _pendingExcelImport.value = null
                _restoreError.value = "Gagal membaca file backup: ${e.localizedMessage ?: "format tidak dikenali"}"
            }
        }
    }

    fun inspectSpreadsheetFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            try {
                val (bytes, displayName) = withContext(Dispatchers.IO) {
                    val data = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Tidak dapat membaca file Excel/CSV yang dipilih.")
                    data to resolveDisplayName(contentResolver, uri)
                }
                handleSpreadsheetBytes(bytes, displayName)
            } catch (e: Exception) {
                _pendingExcelImport.value = null
                _restoreError.value = "Gagal membaca file Excel/CSV: ${e.localizedMessage ?: "format tidak dikenali"}"
            }
        }
    }

    private suspend fun handleSpreadsheetBytes(bytes: ByteArray, displayName: String) {
        val defaultBookName = uiState.value.activeBook?.name?.ifBlank { "Kas Harian" } ?: "Kas Harian"
        val result = withContext(Dispatchers.Default) {
            ExcelImportManager.parseSpreadsheetBytes(
                bytes = bytes,
                fileName = displayName,
                defaultBookName = defaultBookName
            )
        }
        when (result) {
            is SpreadsheetParseResult.Valid -> {
                _restoreError.value = null
                _pendingRestore.value = null
                _pendingExcelImport.value = result.preview
            }
            is SpreadsheetParseResult.Invalid -> {
                _pendingExcelImport.value = null
                _pendingRestore.value = null
                _restoreError.value = result.errorMessage
            }
        }
    }

    private fun resolveDisplayName(contentResolver: ContentResolver, uri: Uri): String {
        return try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            } ?: uri.lastPathSegment ?: "file_excel"
        } catch (_: Exception) {
            uri.lastPathSegment ?: "file_excel"
        }
    }

    fun confirmRestoreBackup() {
        val payload = _pendingRestore.value ?: return
        viewModelScope.launch {
            try {
                repository.applyValidatedBackup(payload)
                _pendingRestore.value = null
                onWidgetDataChanged()
                showMessage("Restore selesai: ${payload.books.size} buku, ${payload.transactions.size} transaksi")
            } catch (e: Exception) {
                _pendingRestore.value = null
                _restoreError.value = "Restore dibatalkan untuk menjaga data tetap aman: ${e.localizedMessage}"
            }
        }
    }

    fun confirmSpreadsheetImport(replaceExisting: Boolean) {
        val preview = _pendingExcelImport.value ?: return
        viewModelScope.launch {
            try {
                val summary = repository.applySpreadsheetImport(
                    preview = preview,
                    replaceExisting = replaceExisting
                )
                _pendingExcelImport.value = null

                // If imported transactions span outside the current month, focus filter on the imported date range
                val (thisStart, thisEnd) = PeriodFilter.ThisMonth.dateRange()
                val hasOutsideCurrentMonth = preview.transactions.any { it.txDate !in thisStart..thisEnd }
                if (hasOutsideCurrentMonth) {
                    val minDate = preview.transactions.minOf { it.txDate }
                    val maxDate = preview.transactions.maxOf { it.txDate }
                    val (minY, minM) = DateUtils.yearMonthFromIso(minDate)
                    val (maxY, maxM) = DateUtils.yearMonthFromIso(maxDate)
                    _periodFilter.value = if (minY == maxY && minM == maxM) {
                        PeriodFilter.SpecificMonth(minY, minM)
                    } else {
                        PeriodFilter.CustomRange(minDate, maxDate)
                    }
                }

                onWidgetDataChanged()
                val modeLabel = if (replaceExisting) "Restore Excel selesai" else "Impor Excel selesai"
                showMessage("$modeLabel: ${summary.transactionsInserted} transaksi di ${summary.booksTotal} buku kas")
            } catch (e: Exception) {
                _pendingExcelImport.value = null
                _restoreError.value = "Impor Excel dibatalkan untuk menjaga data tetap aman: ${e.localizedMessage}"
            }
        }
    }

    fun dismissRestoreDialog() {
        _pendingRestore.value = null
        _pendingExcelImport.value = null
        _restoreError.value = null
    }

    fun reloadSampleData() {
        viewModelScope.launch {
            repository.seedSampleData()
            _periodFilter.value = PeriodFilter.ThisMonth
            onWidgetDataChanged()
            showMessage("Data contoh berhasil dimuat ulang")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.resetToEmptyWorkspace()
            _periodFilter.value = PeriodFilter.ThisMonth
            onWidgetDataChanged()
            showMessage("Semua transaksi dihapus. Buku Kas Harian siap dipakai!")
        }
    }

    // In-App Update Pipeline actions
    fun saveGithubRepo(rawRepo: String) {
        val normalized = InAppUpdateManager.normalizeRepoSlug(rawRepo)
        if (rawRepo.isNotBlank() && normalized.isEmpty()) {
            showMessage("Format repository harus 'username/nama-repo' (contoh: pradipta/KasFlo)")
            return
        }
        viewModelScope.launch {
            repository.setGithubRepo(normalized)
            showMessage(
                if (normalized.isEmpty()) "Repository GitHub dikosongkan"
                else "Repository update disimpan: $normalized"
            )
        }
    }

    fun checkForUpdates() {
        val current = _updateUiState.value
        if (current is UpdateUiState.Downloading || current is UpdateUiState.ReadyToInstall) {
            _showUpdateSheet.value = true
            return
        }
        viewModelScope.launch {
            _showUpdateSheet.value = true
            _updateUiState.value = UpdateUiState.Checking

            when (
                val res = updateManager.checkLatestRelease(
                    InAppUpdateManager.DEFAULT_GITHUB_REPO,
                    BuildConfig.VERSION_NAME
                )
            ) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _availableRelease.value = res.release
                    _updateUiState.value = UpdateUiState.Available(res.release)
                }
                is UpdateCheckResult.UpToDate -> {
                    _availableRelease.value = null
                    _updateUiState.value = UpdateUiState.UpToDate(res.currentVersion, res.latestVersion)
                }
                UpdateCheckResult.RepoNotConfigured -> {
                    _updateUiState.value = UpdateUiState.Error(
                        message = "Repository GitHub belum dikonfigurasi.",
                        canRetry = false
                    )
                }
                is UpdateCheckResult.Error -> {
                    _updateUiState.value = UpdateUiState.Error(res.message, canRetry = true)
                }
            }
        }
    }

    fun openAvailableUpdateSheet() {
        val current = _updateUiState.value
        if (current is UpdateUiState.Downloading || current is UpdateUiState.ReadyToInstall) {
            _showUpdateSheet.value = true
            return
        }
        val rel = _availableRelease.value
        if (rel != null) {
            _updateUiState.value = UpdateUiState.Available(rel)
            _showUpdateSheet.value = true
        } else {
            checkForUpdates()
        }
    }

    fun startDownloadAndInstall(release: ReleaseInfo) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateUiState.value = UpdateUiState.Downloading(
                release = release,
                bytesDownloaded = 0L,
                totalBytes = release.apkSizeBytes,
                progress = 0f,
                speedBytesPerSec = 0L
            )
            val result = updateManager.downloadApk(release) { progress ->
                _updateUiState.value = UpdateUiState.Downloading(
                    release = release,
                    bytesDownloaded = progress.bytesDownloaded,
                    totalBytes = progress.totalBytes,
                    progress = progress.progress,
                    speedBytesPerSec = progress.speedBytesPerSec
                )
            }
            result.onSuccess { apkFile ->
                pendingApkForInstall = release to apkFile
                // Move to ReadyToInstall so user stays in control of when Android closes the app to install
                _updateUiState.value = UpdateUiState.ReadyToInstall(release, apkFile)
                if (!_showUpdateSheet.value) {
                    showMessage("KasFlo v${release.versionName} selesai diunduh — ketuk 'Pasang' saat siap.")
                }
            }.onFailure { err ->
                if (err is CancellationException) {
                    _updateUiState.value = UpdateUiState.Idle
                    _showUpdateSheet.value = false
                    showMessage("Unduhan dibatalkan & file sementara dihapus")
                } else {
                    _updateUiState.value = UpdateUiState.Error(
                        message = "Unduhan gagal: ${err.localizedMessage ?: "terputus"}",
                        canRetry = true
                    )
                    _showUpdateSheet.value = true
                }
            }
        }
    }

    fun installDownloadedUpdate() {
        val pending = pendingApkForInstall ?: return
        if (!pending.second.exists()) {
            pendingApkForInstall = null
            _updateUiState.value = UpdateUiState.Available(pending.first)
            _showUpdateSheet.value = true
            showMessage("File unduhan tidak ditemukan, silakan unduh ulang.")
            return
        }
        _showUpdateSheet.value = true
        viewModelScope.launch {
            proceedToInstall(pending.first, pending.second)
        }
    }

    fun minimizeUpdateSheet() {
        val current = _updateUiState.value
        _showUpdateSheet.value = false
        if (current is UpdateUiState.Downloading) {
            showMessage("Mengunduh di latar belakang — Anda tetap bisa memakai KasFlo.")
        }
    }

    private suspend fun proceedToInstall(release: ReleaseInfo, apkFile: File) {
        if (!updateManager.canRequestPackageInstalls()) {
            _updateUiState.value = UpdateUiState.PermissionRequired(release, apkFile)
            return
        }
        _updateUiState.value = UpdateUiState.Installing(
            release = release,
            prepareProgress = 0.05f,
            awaitingUserConfirm = false
        )
        val installRes = updateManager.installApkInApp(apkFile) { prepProgress ->
            _updateUiState.value = UpdateUiState.Installing(
                release = release,
                prepareProgress = prepProgress,
                awaitingUserConfirm = prepProgress >= 1f
            )
        }
        installRes.onFailure { err ->
            pendingApkForInstall = null
            _updateUiState.value = UpdateUiState.Error(
                message = "Gagal memulai instalasi: ${err.localizedMessage ?: "tidak diketahui"}",
                canRetry = true
            )
        }
    }

    fun resumeInstallAfterPermissionResult() {
        val pending = pendingApkForInstall ?: return
        viewModelScope.launch {
            if (updateManager.canRequestPackageInstalls()) {
                proceedToInstall(pending.first, pending.second)
            } else {
                showMessage("Izin pemasangan belum diaktifkan")
            }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
        pendingApkForInstall = null
        viewModelScope.launch(Dispatchers.IO) {
            updateManager.cleanupUpdateFiles()
        }
        _updateUiState.value = UpdateUiState.Idle
        _showUpdateSheet.value = false
        showMessage("Pembaruan dibatalkan & file unduhan dibersihkan")
    }

    fun dismissUpdateSheet() {
        val current = _updateUiState.value
        if (current is UpdateUiState.Installing) return
        // Keep Downloading or ReadyToInstall alive in the background banner when sheet is closed
        if (current is UpdateUiState.Downloading || current is UpdateUiState.ReadyToInstall) {
            _showUpdateSheet.value = false
            return
        }
        _showUpdateSheet.value = false
        if (current is UpdateUiState.PermissionRequired) {
            pendingApkForInstall = null
            viewModelScope.launch(Dispatchers.IO) {
                updateManager.cleanupUpdateFiles()
            }
        }
    }

    fun createUnknownSourcesIntent(): Intent = updateManager.createUnknownSourcesSettingsIntent()

    class Factory(
        private val repository: InOutFlowRepository,
        private val updateManager: InAppUpdateManager,
        private val onWidgetDataChanged: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KasFloViewModel(repository, updateManager, onWidgetDataChanged) as T
        }
    }
}
