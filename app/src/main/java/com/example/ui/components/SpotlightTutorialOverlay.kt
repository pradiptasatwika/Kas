package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.tr
import kotlin.math.abs
import kotlin.math.roundToInt

object SpotlightTargetId {
    // Dashboard & Navigation targets
    const val BOOK_SWITCHER = "book_switcher"
    const val THEME_TOGGLE = "theme_toggle"
    const val HERO_BALANCE = "hero_balance"
    const val PERIOD_FILTER = "period_filter"
    const val INSIGHT_TABS = "insight_tabs"
    const val FAB_ADD = "fab_add"
    const val NAV_HISTORY = "nav_history"
    const val NAV_MANAGE = "nav_manage"
    const val NAV_SETTINGS = "nav_settings"

    // Quick Add / Input sheet targets
    const val INPUT_SCAN_RECEIPT = "input_scan_receipt"
    const val INPUT_FLOW_TOGGLE = "input_flow_toggle"
    const val INPUT_AMOUNT_CALC = "input_amount_calc"
    const val INPUT_CATEGORY_PICKER = "input_category_picker"
    const val INPUT_META_CHIPS = "input_meta_chips"
    const val INPUT_NOTE_FIELD = "input_note_field"
    const val INPUT_SAVE_BUTTON = "input_save_button"

    // Settings & Data screen targets
    const val SETTINGS_LANGUAGE = "settings_language"
    const val SETTINGS_THEME_TYPOGRAPHY = "settings_theme_typography"
    const val SETTINGS_WIDGET = "settings_widget"
    const val SETTINGS_GUIDES = "settings_guides"
    const val SETTINGS_BACKUP_EXPORT = "settings_backup_export"
    const val SETTINGS_UPDATES = "settings_updates"
    const val SETTINGS_FEEDBACK_RESET = "settings_feedback_reset"
}

class SpotlightRegistry {
    private val targetCoords = mutableStateMapOf<String, LayoutCoordinates>()
    private val lastRootBounds = mutableMapOf<String, Rect>()
    var revision by mutableIntStateOf(0)
        private set

    fun registerCoordinates(id: String, coords: LayoutCoordinates) {
        if (!coords.isAttached) return
        val bounds = coords.boundsInRoot()
        if (bounds.width <= 0f || bounds.height <= 0f) return
        targetCoords[id] = coords
        val prev = lastRootBounds[id]
        val changed = prev == null ||
            abs(prev.left - bounds.left) > 0.5f ||
            abs(prev.top - bounds.top) > 0.5f ||
            abs(prev.right - bounds.right) > 0.5f ||
            abs(prev.bottom - bounds.bottom) > 0.5f
        if (changed) {
            lastRootBounds[id] = bounds
            revision += 1
        }
    }

    fun coordinatesOf(id: String): LayoutCoordinates? = targetCoords[id]?.takeIf { it.isAttached }

    fun boundsIn(overlayCoords: LayoutCoordinates?, id: String): Rect? {
        // Read revision so callers recompute when targets scroll or re-layout
        @Suppress("UNUSED_VARIABLE")
        val rev = revision
        val coords = targetCoords[id]?.takeIf { it.isAttached } ?: return null
        val rect = if (overlayCoords != null && overlayCoords.isAttached) {
            runCatching { overlayCoords.localBoundingBoxOf(coords, clipBounds = false) }
                .getOrElse { coords.boundsInRoot() }
        } else {
            coords.boundsInRoot()
        }
        return rect.takeIf { it.width > 0f && it.height > 0f }
    }

    fun boundsOf(id: String): Rect? = boundsIn(overlayCoords = null, id = id)
}

val LocalSpotlightRegistry = compositionLocalOf<SpotlightRegistry?> { null }

@Composable
fun ProvideSpotlightRegistry(
    registry: SpotlightRegistry = remember { SpotlightRegistry() },
    content: @Composable (SpotlightRegistry) -> Unit
) {
    CompositionLocalProvider(LocalSpotlightRegistry provides registry) {
        content(registry)
    }
}

fun Modifier.spotlightTarget(id: String): Modifier = composed {
    val registry = LocalSpotlightRegistry.current
    if (registry == null) {
        this
    } else {
        this.onGloballyPositioned { coords ->
            registry.registerCoordinates(id, coords)
        }
    }
}

data class SpotlightStep(
    val targetId: String,
    val title: String,
    val description: String,
    val actionHint: String,
    val icon: ImageVector,
    val cornerRadiusDp: Float = 18f,
    val extraPaddingDp: Float = 6f,
    val interactiveActionLabel: String? = null,
    val onInteractiveAction: (() -> Unit)? = null
)

@Composable
private fun rememberDashboardSpotlightSteps(): List<SpotlightStep> {
    val bookTitle = tr("Pilih Buku Kas Aktif", "Switch Active Cash Book")
    val bookDesc = tr(
        "Tap di sini untuk berpindah antar dompet atau pos keuangan (Kas Harian, Tabungan, Project) supaya saldo masing-masing tetap terpisah.",
        "Tap here to switch between wallets or financial books (Daily Cash, Savings, Project) so balances stay cleanly separated."
    )
    val bookHint = tr("Tap area sorotan atau tombol Lanjut", "Tap the highlighted area or Next")

    val heroTitle = tr("Kartu Saldo Saat Ini (Fixed)", "Current Balance Card (Pinned)")
    val heroDesc = tr(
        "Menampilkan saldo terkini buku aktif, Saldo Awal, Total Masuk, dan Total Keluar. Kartu ini selalu menempel di atas saat layar digulir.",
        "Shows the active book's live balance, opening balance, total income, and total expense. It stays pinned while scrolling."
    )
    val heroHint = tr("Selalu terlihat saat memantau arus kas", "Always visible while tracking cashflow")

    val periodTitle = tr("Filter Periode Cepat", "Quick Period Filter")
    val periodDesc = tr(
        "Saring ringkasan dan grafik berdasarkan Hari Ini, Minggu Ini, Bulan Ini, Pilih Bulan tertentu, atau Rentang Tanggal sesuai kebutuhan.",
        "Filter summaries and charts by Today, This Week, This Month, Specific Month, or Custom Date Range."
    )
    val periodHint = tr("Bisa digeser ke samping untuk opsi lainnya", "Swipe horizontally for more options")

    val insightTitle = tr("Analitik Ringkas Bertab", "Tabbed Quick Analytics")
    val insightDesc = tr(
        "Beralih cepat antara grafik Tren harian, Komposisi pengeluaran/pemasukan, dan Pantauan Anggaran bulanan dalam satu kartu ringkas.",
        "Switch quickly between Daily Trend charts, Income/Expense Breakdown, and Monthly Budget tracking in one compact card."
    )
    val insightHint = tr("Tidak perlu scroll panjang ke bawah", "No endless vertical scrolling needed")

    val fabTitle = tr("Tombol Catat Cepat (+ Catat)", "Quick Add Button (+ Add)")
    val fabDesc = tr(
        "Tekan tombol ini untuk mencatat Uang Masuk atau Uang Keluar dalam hitungan detik—lengkap dengan kalkulator, scan nota, foto struk, & edit kategori langsung.",
        "Tap here to record Income or Expense in seconds—complete with calculator, receipt scanner, receipt photos, & inline category editor."
    )
    val fabHint = tr("Tombol utama pencatatan transaksi", "Primary button for recording transactions")

    val histTitle = tr("Tab Riwayat & Pencarian", "History & Search Tab")
    val histDesc = tr(
        "Lihat seluruh transaksi dikelompokkan per tanggal, cari berdasarkan catatan atau nominal, serta tap transaksi untuk melihat struk, ubah, atau hapus.",
        "Browse all transactions grouped by date, search by note or amount, and tap any entry to view its receipt, edit, or delete."
    )
    val histHint = tr("Lengkap dengan filter kategori & tipe arus kas", "Includes category & cashflow type filters")

    val manageTitle = tr("Tab Buku Kas & Kategori", "Books & Categories Tab")
    val manageDesc = tr(
        "Tambah buku kas baru, ubah nama/saldo awal (ikon pensil), arsipkan buku lama (ikon kotak), serta atur kategori & batas anggaran bulanan.",
        "Add new cash books, edit names/opening balances, archive old books, and customize categories & monthly budgets."
    )
    val manageHint = tr("Pisahkan pos keuangan pribadi & usaha", "Separate personal & business funds")

    val settingsTitle = tr("Tab Data, Widget & Pengaturan", "Data, Widget & Settings Tab")
    val settingsDesc = tr(
        "Atur bahasa, tema & font, pasang Widget Home Screen Catat Cepat, ekspor laporan CSV, Backup & Restore JSON/Excel, atau cek pembaruan aplikasi.",
        "Customize language, theme & fonts, pin the Home Screen Quick Add widget, export CSV, Backup & Restore JSON/Excel, or check for updates."
    )
    val settingsHint = tr("100% offline di penyimpanan lokal perangkat", "100% offline in local device storage")

    val themeTitle = tr("Tema Terang/Gelap & Bantuan", "Light/Dark Theme & Help")
    val themeDesc = tr(
        "Ganti tampilan siang/malam dengan satu sentuhan. Tekan ikon (?) di sebelahnya kapan pun ingin memutar ulang panduan sorotan ini.",
        "Switch light/dark appearance in one tap. Press the (?) icon beside it anytime to replay this spotlight tour."
    )
    val themeHint = tr("Tur selesai — selamat mencatat dengan KasFlo!", "Tour complete — happy tracking with KasFlo!")

    return remember(bookTitle, themeTitle) {
        listOf(
            SpotlightStep(SpotlightTargetId.BOOK_SWITCHER, bookTitle, bookDesc, bookHint, Icons.Rounded.AccountBalanceWallet, 24f, 6f),
            SpotlightStep(SpotlightTargetId.HERO_BALANCE, heroTitle, heroDesc, heroHint, Icons.Rounded.Savings, 24f, 6f),
            SpotlightStep(SpotlightTargetId.PERIOD_FILTER, periodTitle, periodDesc, periodHint, Icons.Rounded.DateRange, 20f, 6f),
            SpotlightStep(SpotlightTargetId.INSIGHT_TABS, insightTitle, insightDesc, insightHint, Icons.Rounded.AutoGraph, 22f, 6f),
            SpotlightStep(SpotlightTargetId.FAB_ADD, fabTitle, fabDesc, fabHint, Icons.Rounded.AddCircle, 20f, 8f),
            SpotlightStep(SpotlightTargetId.NAV_HISTORY, histTitle, histDesc, histHint, Icons.AutoMirrored.Rounded.ReceiptLong, 16f, 6f),
            SpotlightStep(SpotlightTargetId.NAV_MANAGE, manageTitle, manageDesc, manageHint, Icons.Rounded.AccountBalanceWallet, 16f, 6f),
            SpotlightStep(SpotlightTargetId.NAV_SETTINGS, settingsTitle, settingsDesc, settingsHint, Icons.Rounded.Settings, 16f, 6f),
            SpotlightStep(SpotlightTargetId.THEME_TOGGLE, themeTitle, themeDesc, themeHint, Icons.Rounded.LightMode, 24f, 6f)
        )
    }
}

@Composable
fun rememberSettingsSpotlightSteps(
    onToggleLanguage: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onOpenSandboxGuide: () -> Unit
): List<SpotlightStep> {
    val langTitle = tr("Bahasa Aplikasi (ID / EN)", "App Language (ID / EN)")
    val langDesc = tr(
        "Ubah bahasa tampilan KasFlo antara Bahasa Indonesia dan English kapan saja. Perubahan diterapkan seketika tanpa perlu restart.",
        "Switch KasFlo's interface between Indonesian and English anytime. Changes apply instantly with zero restart."
    )
    val langHint = tr("Tap tombol di bawah untuk mencoba ganti bahasa langsung", "Tap below to try switching language live")
    val langTry = tr("Coba Ganti ke English", "Try Switch to Bahasa Indonesia")

    val themeTitle = tr("Tema, Preset Warna & Tipografi", "Theme, Color Preset & Typography")
    val themeDesc = tr(
        "Sesuaikan mode Terang/Gelap, pilih 6 palet warna aksen, gaya font lokal, serta skala ukuran teks agar paling nyaman di mata.",
        "Customize Light/Dark mode, pick from 6 color presets, bundled font styles, and text size scale."
    )
    val themeHint = tr("Tap tombol di bawah untuk pratinjau ganti mode layar", "Tap below to preview cycling display mode")
    val themeTry = tr("Coba Ganti Mode Layar", "Try Cycle Display Mode")

    val widgetTitle = tr("Widget Layar Utama & Scope Saldo", "Home Widget & Balance Scope")
    val widgetDesc = tr(
        "Pasang widget Catat Cepat 80% frosted glass di Home Screen dan pilih apakah widget menampilkan Buku Aktif, Semua Buku, atau buku tertentu.",
        "Pin the Quick Add home widget and choose whether it tracks the Active Book, All Books, or a specific book."
    )
    val widgetHint = tr("Saldo widget otomatis sinkron setiap kali Anda mencatat", "Widget balance auto-syncs whenever you log entries")

    val guideTitle = tr("Pusat Panduan & Simulasi Interaktif", "Feature Guide & Interactive Sandbox")
    val guideDesc = tr(
        "Putar ulang Tur Sorotan Pengaturan, Tur Dashboard, atau buka Simulasi Interaktif Fitur kapan saja dari kartu ini.",
        "Replay Settings Spotlight, Dashboard Tour, or open the Interactive Feature Sandbox anytime from this card."
    )
    val guideHint = tr("Atau ketuk ikon (?) di kanan atas layar Pengaturan", "Or tap the (?) icon at the top right of Settings")
    val guideTry = tr("Buka Simulasi Fitur", "Open Feature Sandbox")

    val backupTitle = tr("Ekspor CSV, Backup JSON & Impor Excel", "Export CSV, JSON Backup & Excel Import")
    val backupDesc = tr(
        "Ekspor laporan ke Excel/Sheets (CSV), buat Backup Penuh (JSON) sebelum ganti HP, atau impor langsung file .xlsx/.csv milik Anda.",
        "Export CSV spreadsheets, create full JSON backups before switching phones, or import your own .xlsx/.csv files."
    )
    val backupHint = tr("Semua file diproses lokal dengan proteksi anti-rusak", "All files are processed locally with schema validation")

    val updateTitle = tr("Pembaruan Aplikasi In-App", "In-App Application Updates")
    val updateDesc = tr(
        "KasFlo mengecek rilis terbaru otomatis dan mengunduh pembaruan di dalam aplikasi, lalu menghapus installer sementara setelah selesai.",
        "KasFlo checks for new releases automatically, installs updates in-app, and cleans up temporary APK files afterward."
    )
    val updateHint = tr("Tur Pengaturan selesai — atur KasFlo sesuai gaya Anda!", "Settings tour complete — tailor KasFlo your way!")

    val resetTitle = tr("Data Contoh & Mulai dari Nol", "Sample Data & Start Fresh")
    val resetDesc = tr(
        "Gunakan 'Muat Ulang Data Contoh' untuk latihan, atau pilih 'Hapus Semua Transaksi' saat siap mencatat keuangan pribadi dari nol.",
        "Use 'Reload Sample Data' to explore, or 'Clear All Transactions' when ready to track your own finances from zero."
    )
    val resetHint = tr("Selalu buat Backup JSON dulu sebelum mengosongkan data", "Always create a JSON Backup first before clearing data")

    return remember(langTitle, langTry, themeTry, guideTry) {
        listOf(
            SpotlightStep(
                targetId = SpotlightTargetId.SETTINGS_LANGUAGE,
                title = langTitle,
                description = langDesc,
                actionHint = langHint,
                icon = Icons.Rounded.Translate,
                cornerRadiusDp = 22f,
                extraPaddingDp = 6f,
                interactiveActionLabel = langTry,
                onInteractiveAction = onToggleLanguage
            ),
            SpotlightStep(
                targetId = SpotlightTargetId.SETTINGS_THEME_TYPOGRAPHY,
                title = themeTitle,
                description = themeDesc,
                actionHint = themeHint,
                icon = Icons.Rounded.Palette,
                cornerRadiusDp = 22f,
                extraPaddingDp = 6f,
                interactiveActionLabel = themeTry,
                onInteractiveAction = onCycleThemeMode
            ),
            SpotlightStep(
                targetId = SpotlightTargetId.SETTINGS_BACKUP_EXPORT,
                title = backupTitle,
                description = backupDesc,
                actionHint = backupHint,
                icon = Icons.Rounded.FileDownload,
                cornerRadiusDp = 22f,
                extraPaddingDp = 6f
            ),
            SpotlightStep(
                targetId = SpotlightTargetId.SETTINGS_FEEDBACK_RESET,
                title = resetTitle,
                description = resetDesc,
                actionHint = resetHint,
                icon = Icons.Rounded.RestartAlt,
                cornerRadiusDp = 22f,
                extraPaddingDp = 6f
            ),
            SpotlightStep(
                targetId = SpotlightTargetId.SETTINGS_WIDGET,
                title = widgetTitle,
                description = widgetDesc,
                actionHint = widgetHint,
                icon = Icons.Rounded.Widgets,
                cornerRadiusDp = 22f,
                extraPaddingDp = 6f
            ),
            SpotlightStep(
                targetId = SpotlightTargetId.SETTINGS_GUIDES,
                title = guideTitle,
                description = guideDesc,
                actionHint = guideHint,
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                cornerRadiusDp = 22f,
                extraPaddingDp = 6f,
                interactiveActionLabel = guideTry,
                onInteractiveAction = onOpenSandboxGuide
            ),
            SpotlightStep(
                targetId = SpotlightTargetId.SETTINGS_UPDATES,
                title = updateTitle,
                description = updateDesc,
                actionHint = updateHint,
                icon = Icons.Rounded.SystemUpdate,
                cornerRadiusDp = 22f,
                extraPaddingDp = 6f
            )
        )
    }
}

@Composable
fun SpotlightTutorialOverlay(
    registry: SpotlightRegistry,
    onFinish: () -> Unit,
    onOpenSandboxGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = rememberDashboardSpotlightSteps()
    var currentIndex by remember { mutableIntStateOf(0) }
    InteractiveSpotlightOverlay(
        steps = steps,
        registry = registry,
        currentIndex = currentIndex,
        onIndexChange = { currentIndex = it },
        onFinish = onFinish,
        secondaryActionLabel = tr("Coba Simulasi", "Try Sandbox"),
        onSecondaryAction = onOpenSandboxGuide,
        testTagPrefix = "spotlight",
        modifier = modifier
    )
}

@Composable
fun InteractiveSpotlightOverlay(
    steps: List<SpotlightStep>,
    registry: SpotlightRegistry,
    currentIndex: Int,
    onIndexChange: (Int) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    useSystemBarsPadding: Boolean = true,
    testTagPrefix: String = "spotlight"
) {
    if (steps.isEmpty()) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onFinish() }
        return
    }
    val flowColors = LocalFlowColors.current
    val density = LocalDensity.current
    val safeIndex = currentIndex.coerceIn(0, steps.lastIndex)
    val step = steps[safeIndex]
    val isLastStep = safeIndex == steps.lastIndex

    var overlayCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    BackHandler {
        if (safeIndex > 0) {
            onIndexChange(safeIndex - 1)
        } else {
            onFinish()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "${testTagPrefix}Pulse")
    val pulseExpand by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseExpand"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val highlightAccent = Color(0xFF2DD4BF)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { overlayCoords = it }
            .testTag("${testTagPrefix}_tutorial_overlay")
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { step.extraPaddingDp.dp.toPx() }
        val cornerPx = with(density) { step.cornerRadiusDp.dp.toPx() }

        val validRect = registry.boundsIn(overlayCoords, step.targetId)
        val hasTarget = validRect != null

        val targetLeft = if (validRect != null) (validRect.left - padPx).coerceAtLeast(4f) else screenWidthPx * 0.5f
        val targetTop = if (validRect != null) (validRect.top - padPx).coerceAtLeast(4f) else screenHeightPx * 0.35f
        val targetRight = if (validRect != null) (validRect.right + padPx).coerceAtMost(screenWidthPx - 4f) else screenWidthPx * 0.5f
        val targetBottom = if (validRect != null) (validRect.bottom + padPx).coerceAtMost(screenHeightPx - 4f) else screenHeightPx * 0.35f

        val animLeft by animateFloatAsState(targetLeft, tween(280, easing = FastOutSlowInEasing), label = "sLeft")
        val animTop by animateFloatAsState(targetTop, tween(280, easing = FastOutSlowInEasing), label = "sTop")
        val animRight by animateFloatAsState(targetRight, tween(280, easing = FastOutSlowInEasing), label = "sRight")
        val animBottom by animateFloatAsState(targetBottom, tween(280, easing = FastOutSlowInEasing), label = "sBottom")

        val animatedRect = Rect(animLeft, animTop, animRight, animBottom)

        // Dimmed Scrim with Transparent Cutout + Pulsing Glow Ring
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .pointerInput(safeIndex, isLastStep) {
                    detectTapGestures { tapOffset ->
                        // Tapping inside the highlighted target advances smoothly
                        if (animatedRect.contains(tapOffset)) {
                            if (isLastStep) onFinish() else onIndexChange(safeIndex + 1)
                        }
                    }
                }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.74f))

            val cutoutW = (animRight - animLeft).coerceAtLeast(0f)
            val cutoutH = (animBottom - animTop).coerceAtLeast(0f)
            if (hasTarget && cutoutW > 4f && cutoutH > 4f) {
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animLeft, animTop),
                    size = Size(cutoutW, cutoutH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )

                val haloPx = pulseExpand.dp.toPx()
                drawRoundRect(
                    color = highlightAccent.copy(alpha = pulseAlpha),
                    topLeft = Offset(animLeft - haloPx, animTop - haloPx),
                    size = Size(cutoutW + haloPx * 2f, cutoutH + haloPx * 2f),
                    cornerRadius = CornerRadius(cornerPx + haloPx, cornerPx + haloPx),
                    style = Stroke(width = 2.5.dp.toPx())
                )

                drawRoundRect(
                    color = highlightAccent,
                    topLeft = Offset(animLeft, animTop),
                    size = Size(cutoutW, cutoutH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // Smart placement: measure available room above/below target and clamp offset cleanly so action buttons are NEVER clipped
        var innerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        var tooltipHeightPx by remember { mutableIntStateOf(0) }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (useSystemBarsPadding) {
                        Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    } else {
                        Modifier.navigationBarsPadding()
                    }
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .onGloballyPositioned { innerCoords = it },
            contentAlignment = Alignment.TopCenter
        ) {
            val containerHeightPx = with(density) { maxHeight.toPx() }
            val gapPx = with(density) { 12.dp.toPx() }

            val innerOffsetInOverlayY = if (
                overlayCoords != null &&
                innerCoords != null &&
                overlayCoords!!.isAttached &&
                innerCoords!!.isAttached
            ) {
                runCatching { overlayCoords!!.localPositionOf(innerCoords!!, Offset.Zero).y }
                    .getOrDefault(0f)
            } else {
                0f
            }

            val targetTopLocal = animTop - innerOffsetInOverlayY
            val targetBottomLocal = animBottom - innerOffsetInOverlayY
            val spaceAbove = targetTopLocal - gapPx
            val spaceBelow = (containerHeightPx - targetBottomLocal) - gapPx

            val desiredOffsetY = if (!hasTarget) {
                (containerHeightPx - tooltipHeightPx) * 0.5f
            } else if (tooltipHeightPx > 0 && spaceBelow >= tooltipHeightPx) {
                targetBottomLocal + gapPx
            } else if (tooltipHeightPx > 0 && spaceAbove >= tooltipHeightPx) {
                targetTopLocal - gapPx - tooltipHeightPx
            } else if (spaceBelow >= spaceAbove) {
                containerHeightPx - tooltipHeightPx
            } else {
                0f
            }

            val clampedOffsetY = desiredOffsetY
                .coerceIn(0f, (containerHeightPx - tooltipHeightPx).coerceAtLeast(0f))
                .roundToInt()

            Surface(
                modifier = Modifier
                    .offset { IntOffset(0, clampedOffsetY) }
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .onSizeChanged { tooltipHeightPx = it.height }
                    .testTag("${testTagPrefix}_tooltip_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, highlightAccent.copy(alpha = 0.65f)),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Row: Step pill + Skip (always visible)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = tr(
                                        "Sorotan ${safeIndex + 1} / ${steps.size}",
                                        "Spotlight ${safeIndex + 1} / ${steps.size}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("${testTagPrefix}_skip_button")
                        ) {
                            Text(
                                text = tr("Lewati", "Skip"),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // Mini Progress Capsules
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(steps.size) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(if (idx == safeIndex) 2f else 1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        when {
                                            idx == safeIndex -> MaterialTheme.colorScheme.primary
                                            idx < safeIndex -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            else -> flowColors.cardBorder
                                        }
                                    )
                            )
                        }
                    }

                    // Middle Body: scrollable fallback on tiny heights so footer buttons never clip
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                    ) {
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            label = "${testTagPrefix}StepCopy"
                        ) { currentStep ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = currentStep.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentStep.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = flowColors.subtleText
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TouchApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = currentStep.actionHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (!currentStep.interactiveActionLabel.isNullOrBlank() && currentStep.onInteractiveAction != null) {
                                    OutlinedButton(
                                        onClick = currentStep.onInteractiveAction,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, highlightAccent.copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = highlightAccent.copy(alpha = 0.1f),
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("${testTagPrefix}_try_action_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = currentStep.interactiveActionLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pinned Action Buttons Row (always visible!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (safeIndex > 0) {
                            OutlinedButton(
                                onClick = { onIndexChange(safeIndex - 1) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(tr("Kembali", "Back"))
                            }
                        } else if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                            TextButton(
                                onClick = onSecondaryAction,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("${testTagPrefix}_open_sandbox_button")
                            ) {
                                Text(secondaryActionLabel, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastStep) onFinish() else onIndexChange(safeIndex + 1)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("${testTagPrefix}_next_button")
                        ) {
                            if (isLastStep) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(tr("Selesai", "Done"), fontWeight = FontWeight.Bold)
                            } else {
                                Text(tr("Lanjut", "Next"), fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
