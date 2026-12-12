package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.core.content.ContextCompat
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AppPreferences
import com.example.data.local.FlowType
import com.example.data.local.InOutFlowDatabase
import com.example.data.local.ReceiptStorage
import com.example.data.local.TransactionEntity
import com.example.data.ocr.ScannedTransactionPrefill
import com.example.data.repository.InOutFlowRepository
import com.example.data.update.InAppUpdateManager
import com.example.domain.TransactionWithDetails
import com.example.ui.AppTab
import com.example.ui.KasFloViewModel
import com.example.ui.components.BookSwitcherSheet
import com.example.ui.components.InAppUpdateSheet
import com.example.ui.components.InteractiveSpotlightOverlay
import com.example.ui.components.InteractiveTutorialOverlay
import com.example.ui.components.ProvideSpotlightRegistry
import com.example.ui.components.SpotlightTargetId
import com.example.ui.components.rememberSettingsSpotlightSteps
import com.example.ui.components.SpotlightTutorialOverlay
import com.example.ui.components.TransactionDetailSheet
import com.example.ui.components.UpdateStatusBanner
import com.example.ui.components.UpdateUiState
import com.example.ui.components.spotlightTarget
import com.example.ui.screens.BookFormDialog
import com.example.ui.screens.BooksAndCategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.KasFloSplashScreen
import com.example.ui.screens.QuickAddTransactionSheet
import com.example.ui.screens.ReceiptScannerDialog
import com.example.ui.screens.SettingsDataScreen
import com.example.ui.theme.InOutFlowTheme
import com.example.ui.theme.tr
import com.example.widget.KasFloWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

private data class WidgetQuickAddRequest(
    val token: Long,
    val flowType: String
)

class MainActivity : ComponentActivity() {
    private val widgetQuickAddRequest = MutableStateFlow<WidgetQuickAddRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleWidgetIntent(intent)

        val database = InOutFlowDatabase.getInstance(applicationContext)
        val preferences = AppPreferences(applicationContext)
        val receiptStorage = ReceiptStorage(applicationContext)
        val repository = InOutFlowRepository(database, preferences, receiptStorage)
        val updateManager = InAppUpdateManager(applicationContext)
        val factory = KasFloViewModel.Factory(
            repository = repository,
            updateManager = updateManager,
            onWidgetDataChanged = { KasFloWidgetProvider.requestRefreshAll(applicationContext) }
        )

        setContent {
            val viewModel: KasFloViewModel = viewModel(factory = factory)
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val pendingWidgetRequest by widgetQuickAddRequest.collectAsStateWithLifecycle()
            var splashTimerDone by rememberSaveable { mutableStateOf(pendingWidgetRequest != null) }

            LaunchedEffect(pendingWidgetRequest) {
                if (pendingWidgetRequest != null) {
                    splashTimerDone = true
                }
            }

            LaunchedEffect(Unit) {
                if (!splashTimerDone) {
                    delay(1250L)
                    splashTimerDone = true
                }
            }

            val showSplash = (!splashTimerDone && pendingWidgetRequest == null) || uiState.isLoading

            InOutFlowTheme(
                themeMode = uiState.themeMode,
                themePreset = uiState.themePreset,
                fontOption = uiState.fontOption,
                fontSize = uiState.fontSize,
                language = uiState.language
            ) {
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 420),
                    label = "splashCrossfade"
                ) { isSplashing ->
                    if (isSplashing) {
                        KasFloSplashScreen()
                    } else {
                        KasFloAppRoot(
                            viewModel = viewModel,
                            widgetQuickAddRequest = pendingWidgetRequest,
                            onConsumeWidgetQuickAdd = { widgetQuickAddRequest.value = null }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        KasFloWidgetProvider.requestRefreshAll(applicationContext)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent?.action == KasFloWidgetProvider.ACTION_WIDGET_QUICK_ADD) {
            val rawFlow = intent.getStringExtra(KasFloWidgetProvider.EXTRA_QUICK_ADD_FLOW) ?: FlowType.OUT
            val normalizedFlow = if (rawFlow == FlowType.IN) FlowType.IN else FlowType.OUT
            widgetQuickAddRequest.value = WidgetQuickAddRequest(
                token = System.nanoTime(),
                flowType = normalizedFlow
            )
            intent.action = Intent.ACTION_MAIN
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelId: String,
    val labelEn: String
)

private val navDestinations = listOf(
    NavDestination(AppTab.DASHBOARD, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "Ringkasan", "Overview"),
    NavDestination(AppTab.HISTORY, Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "Riwayat", "History"),
    NavDestination(AppTab.MANAGE, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "Buku", "Books"),
    NavDestination(AppTab.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings, "Data", "Settings")
)

@Composable
private fun KasFloAppRoot(
    viewModel: KasFloViewModel,
    widgetQuickAddRequest: WidgetQuickAddRequest?,
    onConsumeWidgetQuickAdd: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val pendingExcelImport by viewModel.pendingExcelImport.collectAsStateWithLifecycle()
    val restoreError by viewModel.restoreError.collectAsStateWithLifecycle()
    val availableRelease by viewModel.availableRelease.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateUiState.collectAsStateWithLifecycle()
    val showUpdateSheet by viewModel.showUpdateSheet.collectAsStateWithLifecycle()
    val showSpotlightTutorial by viewModel.showTutorial.collectAsStateWithLifecycle()
    val inputTutorialCompleted by viewModel.inputTutorialCompleted.collectAsStateWithLifecycle()
    val settingsTutorialCompleted by viewModel.settingsTutorialCompleted.collectAsStateWithLifecycle()
    val widgetBalanceScope by viewModel.widgetBalanceScope.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.resumeInstallAfterPermissionResult()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        // Optional permission for the post-update reopen notification; download runs regardless
    }

    LaunchedEffect(Unit) {
        viewModel.installConfirmIntent.collect { confirmIntent ->
            try {
                context.startActivity(confirmIntent)
            } catch (e: Exception) {
                viewModel.showMessage("Gagal membuka dialog pemasangan: ${e.localizedMessage}")
            }
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var manageInitialSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showQuickAdd by remember { mutableStateOf(false) }
    var quickAddInitialFlow by remember { mutableStateOf(FlowType.OUT) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var quickAddPrefill by remember { mutableStateOf<ScannedTransactionPrefill?>(null) }
    var showReceiptScanner by remember { mutableStateOf(false) }
    var inspectingTransaction by remember { mutableStateOf<TransactionWithDetails?>(null) }
    var showBookSwitcher by remember { mutableStateOf(false) }
    var showQuickCreateBook by remember { mutableStateOf(false) }
    var showSandboxTutorial by rememberSaveable { mutableStateOf(false) }
    var showSettingsSpotlight by rememberSaveable { mutableStateOf(false) }
    var settingsSpotlightIndex by rememberSaveable { mutableIntStateOf(0) }
    var autoTriggeredSettingsTutorial by rememberSaveable { mutableStateOf(false) }
    var isAnalyticsExpanded by rememberSaveable { mutableStateOf(true) }

    val triggerPinWidget: () -> Unit = {
        val requested = KasFloWidgetProvider.requestPinWidget(context)
        if (requested) {
            viewModel.showMessage(
                tr(
                    uiState.language,
                    "Konfirmasi penambahan widget KasFlo di layar utama.",
                    "Confirm adding the KasFlo widget on your home screen."
                )
            )
        } else {
            viewModel.showMessage(
                tr(
                    uiState.language,
                    "Tahan layar utama → pilih Widget → cari 'KasFlo Catat Cepat'.",
                    "Long-press home screen → Widgets → find 'KasFlo Quick Add'."
                )
            )
        }
    }

    LaunchedEffect(widgetQuickAddRequest, uiState.activeBooks) {
        if (widgetQuickAddRequest != null && uiState.activeBooks.isNotEmpty()) {
            editingTransaction = null
            quickAddInitialFlow = widgetQuickAddRequest.flowType
            showQuickAdd = true
            onConsumeWidgetQuickAdd()
        }
    }

    LaunchedEffect(showSpotlightTutorial) {
        if (showSpotlightTutorial) {
            showSettingsSpotlight = false
            currentTab = AppTab.DASHBOARD
        }
    }

    LaunchedEffect(
        currentTab,
        settingsTutorialCompleted,
        showSpotlightTutorial,
        showSandboxTutorial,
        showQuickAdd,
        showReceiptScanner,
        showUpdateSheet
    ) {
        if (
            currentTab == AppTab.SETTINGS &&
            settingsTutorialCompleted == false &&
            !autoTriggeredSettingsTutorial &&
            !showSpotlightTutorial &&
            !showSandboxTutorial &&
            !showQuickAdd &&
            !showReceiptScanner &&
            !showUpdateSheet
        ) {
            autoTriggeredSettingsTutorial = true
            settingsSpotlightIndex = 0
            showSettingsSpotlight = true
        }
        if (currentTab != AppTab.SETTINGS && showSettingsSpotlight) {
            showSettingsSpotlight = false
        }
    }

    val settingsSpotlightSteps = rememberSettingsSpotlightSteps(
        onToggleLanguage = {
            val nextLang = if (uiState.language == com.example.data.local.AppLanguage.INDONESIAN) {
                com.example.data.local.AppLanguage.ENGLISH
            } else {
                com.example.data.local.AppLanguage.INDONESIAN
            }
            viewModel.setLanguage(nextLang)
        },
        onCycleThemeMode = { viewModel.cycleThemeMode() },
        onOpenSandboxGuide = {
            showSettingsSpotlight = false
            viewModel.completeSettingsTutorial()
            showSandboxTutorial = true
        }
    )

    val activeSettingsSpotlightTargetId = if (
        showSettingsSpotlight &&
        currentTab == AppTab.SETTINGS &&
        !showQuickAdd &&
        !showReceiptScanner &&
        !showSandboxTutorial &&
        !showUpdateSheet
    ) {
        settingsSpotlightSteps.getOrNull(
            settingsSpotlightIndex.coerceIn(0, settingsSpotlightSteps.lastIndex)
        )?.targetId
    } else {
        null
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    // Back press from secondary tabs returns to Dashboard cleanly
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        currentTab = AppTab.DASHBOARD
    }

    ProvideSpotlightRegistry { spotlightRegistry ->
    Box(modifier = Modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useNavigationRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(Modifier.height(16.dp))
                    FloatingActionButton(
                        onClick = {
                            editingTransaction = null
                            quickAddPrefill = null
                            quickAddInitialFlow = FlowType.OUT
                            showQuickAdd = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .spotlightTarget(SpotlightTargetId.FAB_ADD)
                            .testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_transaction)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    SmallFloatingActionButton(
                        onClick = { showReceiptScanner = true },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("fab_scan_receipt_rail")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = stringResource(R.string.cd_scan_receipt)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    navDestinations.forEach { dest ->
                        val selected = currentTab == dest.tab
                        val destLabel = tr(dest.labelId, dest.labelEn)
                        val spotlightMod = when (dest.tab) {
                            AppTab.HISTORY -> Modifier.spotlightTarget(SpotlightTargetId.NAV_HISTORY)
                            AppTab.MANAGE -> Modifier.spotlightTarget(SpotlightTargetId.NAV_MANAGE)
                            AppTab.SETTINGS -> Modifier.spotlightTarget(SpotlightTargetId.NAV_SETTINGS)
                            AppTab.DASHBOARD -> Modifier
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = dest.tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = destLabel
                                )
                            },
                            label = { Text(destLabel) },
                            modifier = spotlightMod.testTag("nav_${dest.tab.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navDestinations.forEach { dest ->
                                val selected = currentTab == dest.tab
                                val destLabel = tr(dest.labelId, dest.labelEn)
                                val spotlightMod = when (dest.tab) {
                                    AppTab.HISTORY -> Modifier.spotlightTarget(SpotlightTargetId.NAV_HISTORY)
                                    AppTab.MANAGE -> Modifier.spotlightTarget(SpotlightTargetId.NAV_MANAGE)
                                    AppTab.SETTINGS -> Modifier.spotlightTarget(SpotlightTargetId.NAV_SETTINGS)
                                    AppTab.DASHBOARD -> Modifier
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = dest.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = destLabel
                                        )
                                    },
                                    label = { Text(destLabel) },
                                    modifier = spotlightMod.testTag("nav_${dest.tab.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (!useNavigationRail) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SmallFloatingActionButton(
                                onClick = { showReceiptScanner = true },
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("fab_scan_receipt")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DocumentScanner,
                                    contentDescription = stringResource(R.string.cd_scan_receipt)
                                )
                            }
                            ExtendedFloatingActionButton(
                                onClick = {
                                    editingTransaction = null
                                    quickAddPrefill = null
                                    quickAddInitialFlow = FlowType.OUT
                                    showQuickAdd = true
                                },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.cd_add_transaction)
                                    )
                                },
                                text = { Text(tr("Catat", "Add")) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .spotlightTarget(SpotlightTargetId.FAB_ADD)
                                    .testTag("fab_add_transaction")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (uiState.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            val showFloatingUpdateBanner = !showUpdateSheet &&
                                (updateUiState is UpdateUiState.Downloading || updateUiState is UpdateUiState.ReadyToInstall)
                            AnimatedVisibility(
                                visible = showFloatingUpdateBanner,
                                enter = slideInVertically { -it } + fadeIn(),
                                exit = slideOutVertically { -it } + fadeOut()
                            ) {
                                UpdateStatusBanner(
                                    state = updateUiState,
                                    onOpenSheet = { viewModel.openAvailableUpdateSheet() },
                                    onInstallNow = { viewModel.installDownloadedUpdate() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    uiState = uiState,
                                    onOpenBookSwitcher = { showBookSwitcher = true },
                                    onCycleTheme = { viewModel.cycleThemeMode() },
                                    onOpenTutorial = { viewModel.openTutorial() },
                                    onSelectPeriod = { viewModel.setPeriodFilter(it) },
                                    onShiftMonth = { viewModel.shiftSpecificMonth(it) },
                                    onOpenAllHistory = { currentTab = AppTab.HISTORY },
                                    onOpenBudgets = {
                                        manageInitialSubTab = 1
                                        currentTab = AppTab.MANAGE
                                    },
                                    onTransactionClick = { inspectingTransaction = it },
                                    isAnalyticsExpanded = isAnalyticsExpanded,
                                    onToggleAnalyticsExpanded = { isAnalyticsExpanded = !isAnalyticsExpanded },
                                    onToggleHideBalance = { viewModel.toggleHideBalance() }
                                )

                                AppTab.HISTORY -> HistoryScreen(
                                    uiState = uiState,
                                    onOpenBookSwitcher = { showBookSwitcher = true },
                                    onQueryChange = { viewModel.updateHistoryQuery(it) },
                                    onFlowFilterChange = { viewModel.updateHistoryFlowFilter(it) },
                                    onCategoryFilterChange = { viewModel.updateHistoryCategoryFilter(it) },
                                    onPeriodScopeToggle = { viewModel.toggleHistoryPeriodScope(it) },
                                    onTransactionClick = { inspectingTransaction = it }
                                )

                                AppTab.MANAGE -> BooksAndCategoriesScreen(
                                    uiState = uiState,
                                    initialSubTab = manageInitialSubTab,
                                    onSelectBook = { viewModel.selectBook(it) },
                                    onAddBook = { name, opening, curr -> viewModel.addBook(name, opening, curr) },
                                    onUpdateBook = { viewModel.updateBook(it) },
                                    onArchiveBook = { book, archived -> viewModel.setBookArchived(book, archived) },
                                    onAddCategory = { name, flow, icon, color, budget ->
                                        viewModel.addCategory(name, flow, icon, color, budget)
                                    },
                                    onUpdateCategory = { viewModel.updateCategory(it) },
                                    onDeleteCategory = { viewModel.deleteCategory(it) }
                                )

                                AppTab.SETTINGS -> SettingsDataScreen(
                                    uiState = uiState,
                                    widgetBalanceScope = widgetBalanceScope,
                                    availableRelease = availableRelease,
                                    pendingRestore = pendingRestore,
                                    pendingExcelImport = pendingExcelImport,
                                    restoreError = restoreError,
                                    onSelectLanguage = { viewModel.setLanguage(it) },
                                    onSelectThemeMode = { viewModel.setThemeMode(it) },
                                    onSelectThemePreset = { viewModel.setThemePreset(it) },
                                    onSelectFontOption = { viewModel.setFontOption(it) },
                                    onSelectFontSize = { viewModel.setFontSize(it) },
                                    onSelectWidgetBalanceScope = { viewModel.setWidgetBalanceScope(it) },
                                    onPinHomeWidget = triggerPinWidget,
                                    activeSpotlightTargetId = activeSettingsSpotlightTargetId,
                                    onStartSettingsSpotlight = {
                                        settingsSpotlightIndex = 0
                                        showSettingsSpotlight = true
                                    },
                                    onStartSpotlightTour = {
                                        showSettingsSpotlight = false
                                        currentTab = AppTab.DASHBOARD
                                        viewModel.openTutorial()
                                    },
                                    onOpenInteractiveGuide = { showSandboxTutorial = true },
                                    onCheckForUpdates = { viewModel.checkForUpdates() },
                                    onExportCsv = { uri, activeOnly ->
                                        viewModel.exportCsvToUri(context.contentResolver, uri, activeOnly)
                                    },
                                    onExportJson = { uri ->
                                        viewModel.exportJsonToUri(context.contentResolver, uri)
                                    },
                                    onInspectBackupFile = { uri ->
                                        viewModel.inspectBackupFromUri(context.contentResolver, uri)
                                    },
                                    onInspectSpreadsheetFile = { uri ->
                                        viewModel.inspectSpreadsheetFromUri(context.contentResolver, uri)
                                    },
                                    onConfirmRestore = { viewModel.confirmRestoreBackup() },
                                    onConfirmExcelImport = { replaceExisting ->
                                        viewModel.confirmSpreadsheetImport(replaceExisting)
                                    },
                                    onDismissRestoreDialog = { viewModel.dismissRestoreDialog() },
                                    onReloadSampleData = { viewModel.reloadSampleData() },
                                    onClearAllData = { viewModel.clearAllData() },
                                    onShowMessage = { viewModel.showMessage(it) }
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    // Live Spotlight Highlight Coachmark Tour directly over the UI
    if (showSpotlightTutorial && !showQuickAdd && !showReceiptScanner && !showSandboxTutorial && !showUpdateSheet) {
        SpotlightTutorialOverlay(
            registry = spotlightRegistry,
            onFinish = { viewModel.completeTutorial() },
            onOpenSandboxGuide = {
                viewModel.completeTutorial()
                showSandboxTutorial = true
            }
        )
    }

    // Live Spotlight Tour for Settings & Data screen
    if (
        showSettingsSpotlight &&
        currentTab == AppTab.SETTINGS &&
        !showSpotlightTutorial &&
        !showQuickAdd &&
        !showReceiptScanner &&
        !showSandboxTutorial &&
        !showUpdateSheet
    ) {
        InteractiveSpotlightOverlay(
            steps = settingsSpotlightSteps,
            registry = spotlightRegistry,
            currentIndex = settingsSpotlightIndex,
            onIndexChange = { settingsSpotlightIndex = it },
            onFinish = {
                showSettingsSpotlight = false
                viewModel.completeSettingsTutorial()
            },
            secondaryActionLabel = tr(uiState.language, "Coba Simulasi", "Try Sandbox"),
            onSecondaryAction = {
                showSettingsSpotlight = false
                viewModel.completeSettingsTutorial()
                showSandboxTutorial = true
            },
            testTagPrefix = "settings_spotlight"
        )
    }

    // Hands-On Interactive Feature Sandbox Guide
    if (showSandboxTutorial) {
        InteractiveTutorialOverlay(
            onPinWidget = triggerPinWidget,
            onFinish = {
                showSandboxTutorial = false
                viewModel.completeTutorial()
            },
            onFinishAndOpenData = {
                showSandboxTutorial = false
                viewModel.completeTutorial()
                currentTab = AppTab.SETTINGS
            }
        )
    }
    }
    }

    // Offline Receipt & Handwritten Note Scanner Dialog
    if (showReceiptScanner && uiState.activeBooks.isNotEmpty()) {
        val activeBook = uiState.activeBook ?: uiState.activeBooks.first().book
        ReceiptScannerDialog(
            currency = activeBook.currency,
            activeBookName = activeBook.name,
            inCategories = uiState.inCategories,
            outCategories = uiState.outCategories,
            onImportReceipt = { uri -> viewModel.importReceiptImage(uri) },
            onAddCategory = { name, flow, icon, color, budget ->
                viewModel.addCategoryAndReturnId(name, flow, icon, color, budget)
            },
            onUpdateCategory = { viewModel.updateCategory(it) },
            onDeleteCategory = { viewModel.deleteCategory(it) },
            onApplyToQuickAdd = { prefill ->
                showReceiptScanner = false
                editingTransaction = null
                quickAddPrefill = prefill
                quickAddInitialFlow = prefill.flowType
                showQuickAdd = true
            },
            onQuickSaveDirect = { prefill ->
                val targetCategories = if (prefill.flowType == FlowType.IN) uiState.inCategories else uiState.outCategories
                val resolvedCatId = prefill.categoryId?.takeIf { id -> targetCategories.any { it.id == id } }
                    ?: targetCategories.firstOrNull()?.id
                    ?: 0L
                if (prefill.amount > 0L && resolvedCatId > 0L) {
                    viewModel.saveTransaction(
                        existingId = null,
                        bookId = activeBook.id,
                        categoryId = resolvedCatId,
                        flowType = prefill.flowType,
                        amount = prefill.amount,
                        txDate = prefill.txDate,
                        note = prefill.note,
                        attachmentPath = prefill.attachmentPath,
                        previousAttachmentPath = null
                    )
                    showReceiptScanner = false
                } else {
                    showReceiptScanner = false
                    editingTransaction = null
                    quickAddPrefill = prefill
                    quickAddInitialFlow = prefill.flowType
                    showQuickAdd = true
                }
            },
            onBatchSaveDirect = { batchItems ->
                val resolved = batchItems.mapNotNull { item ->
                    val targetCats = if (item.flowType == FlowType.IN) uiState.inCategories else uiState.outCategories
                    val resolvedCatId = item.categoryId?.takeIf { id -> targetCats.any { it.id == id } }
                        ?: targetCats.firstOrNull()?.id
                        ?: 0L
                    if (item.amount > 0L && resolvedCatId > 0L) {
                        item.copy(categoryId = resolvedCatId)
                    } else null
                }
                if (resolved.isNotEmpty()) {
                    viewModel.saveBatchTransactions(
                        bookId = activeBook.id,
                        items = resolved
                    )
                    showReceiptScanner = false
                }
            },
            onDismiss = { showReceiptScanner = false }
        )
    }

    // Quick Add / Edit Transaction Modal Sheet
    if (showQuickAdd && uiState.activeBooks.isNotEmpty()) {
        QuickAddTransactionSheet(
            activeBooks = uiState.activeBooks.map { it.book },
            initialBookId = uiState.activeBook?.id ?: uiState.activeBooks.first().book.id,
            inCategories = uiState.inCategories,
            outCategories = uiState.outCategories,
            initialFlowType = quickAddInitialFlow,
            editingTransaction = editingTransaction,
            scannedPrefill = quickAddPrefill,
            inputTutorialCompleted = inputTutorialCompleted,
            onCompleteInputTutorial = { viewModel.completeInputTutorial() },
            onOpenReceiptScanner = {
                showQuickAdd = false
                showReceiptScanner = true
            },
            onImportReceipt = { uri -> viewModel.importReceiptImage(uri) },
            onAddCategory = { name, flow, icon, color, budget ->
                viewModel.addCategoryAndReturnId(name, flow, icon, color, budget)
            },
            onUpdateCategory = { viewModel.updateCategory(it) },
            onDeleteCategory = { viewModel.deleteCategory(it) },
            onSave = { existingId, bookId, catId, flowType, amount, txDate, note, attachPath, prevAttachPath ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    bookId = bookId,
                    categoryId = catId,
                    flowType = flowType,
                    amount = amount,
                    txDate = txDate,
                    note = note,
                    attachmentPath = attachPath,
                    previousAttachmentPath = prevAttachPath
                )
            },
            onDismiss = {
                showQuickAdd = false
                editingTransaction = null
                quickAddPrefill = null
            }
        )
    }

    // Transaction Detail Sheet
    if (inspectingTransaction != null) {
        val currentItem = inspectingTransaction!!
        val currency = currentItem.book?.currency ?: uiState.activeBook?.currency ?: "IDR"
        TransactionDetailSheet(
            item = currentItem,
            currency = currency,
            onDismiss = { inspectingTransaction = null },
            onEdit = {
                editingTransaction = currentItem.transaction
                inspectingTransaction = null
                showQuickAdd = true
            },
            onDelete = {
                viewModel.deleteTransaction(currentItem.transaction)
                inspectingTransaction = null
            }
        )
    }

    // Book Switcher Bottom Sheet
    if (showBookSwitcher) {
        BookSwitcherSheet(
            books = uiState.activeBooks,
            activeBookId = uiState.activeBook?.id,
            onSelectBook = { viewModel.selectBook(it) },
            onCreateNewBook = { showQuickCreateBook = true },
            onDismiss = { showBookSwitcher = false }
        )
    }

    // Quick Create Book Dialog from Switcher
    if (showQuickCreateBook) {
        BookFormDialog(
            initialBook = null,
            onDismiss = { showQuickCreateBook = false },
            onConfirm = { name, opening, curr ->
                viewModel.addBook(name, opening, curr)
                showQuickCreateBook = false
            }
        )
    }

    // Animated In-App Update Modal Sheet
    if (showUpdateSheet) {
        InAppUpdateSheet(
            state = updateUiState,
            onStartDownload = { release ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val hasNotifPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!hasNotifPerm) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                viewModel.startDownloadAndInstall(release)
            },
            onInstallNow = { viewModel.installDownloadedUpdate() },
            onMinimize = { viewModel.minimizeUpdateSheet() },
            onCancelDownload = { viewModel.cancelUpdateDownload() },
            onRequestInstallPermission = {
                installPermissionLauncher.launch(viewModel.createUnknownSourcesIntent())
            },
            onRestartApp = {
                val restartIntent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                context.startActivity(restartIntent)
            },
            onRetryCheck = { viewModel.checkForUpdates() },
            onDismiss = { viewModel.dismissUpdateSheet() }
        )
    }
}
