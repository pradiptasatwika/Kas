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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFlowColors

object SpotlightTargetId {
    const val BOOK_SWITCHER = "book_switcher"
    const val THEME_TOGGLE = "theme_toggle"
    const val HERO_BALANCE = "hero_balance"
    const val PERIOD_FILTER = "period_filter"
    const val INSIGHT_TABS = "insight_tabs"
    const val FAB_ADD = "fab_add"
    const val NAV_HISTORY = "nav_history"
    const val NAV_MANAGE = "nav_manage"
    const val NAV_SETTINGS = "nav_settings"
}

class SpotlightRegistry {
    private val targets = mutableStateMapOf<String, Rect>()

    fun register(id: String, bounds: Rect) {
        if (bounds.width > 0f && bounds.height > 0f) {
            targets[id] = bounds
        }
    }

    fun boundsOf(id: String): Rect? = targets[id]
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
            registry.register(id, coords.boundsInRoot())
        }
    }
}

private data class SpotlightStep(
    val targetId: String,
    val title: String,
    val description: String,
    val actionHint: String,
    val icon: ImageVector,
    val cornerRadiusDp: Float = 18f,
    val extraPaddingDp: Float = 6f
)

private val spotlightTourSteps = listOf(
    SpotlightStep(
        targetId = SpotlightTargetId.BOOK_SWITCHER,
        title = "Pilih Buku Kas Aktif",
        description = "Tap di sini untuk berpindah antar dompet atau pos keuangan (Kas Harian, Tabungan, Project) supaya saldo masing-masing tetap terpisah.",
        actionHint = "Tap area sorotan atau tombol Lanjut",
        icon = Icons.Rounded.AccountBalanceWallet,
        cornerRadiusDp = 24f,
        extraPaddingDp = 6f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.HERO_BALANCE,
        title = "Kartu Saldo Saat Ini (Fixed)",
        description = "Menampilkan saldo terkini buku aktif, Saldo Awal, Total Masuk, dan Total Keluar. Kartu ini selalu menempel di atas saat layar digulir.",
        actionHint = "Selalu terlihat saat memantau arus kas",
        icon = Icons.Rounded.Savings,
        cornerRadiusDp = 24f,
        extraPaddingDp = 6f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.PERIOD_FILTER,
        title = "Filter Periode Cepat",
        description = "Saring ringkasan dan grafik berdasarkan Hari Ini, Minggu Ini, Bulan Ini, Pilih Bulan tertentu, atau Rentang Tanggal sesuai kebutuhan.",
        actionHint = "Bisa digeser ke samping untuk opsi lainnya",
        icon = Icons.Rounded.DateRange,
        cornerRadiusDp = 20f,
        extraPaddingDp = 6f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.INSIGHT_TABS,
        title = "Analitik Ringkas Bertab",
        description = "Beralih cepat antara grafik Tren harian, Komposisi pengeluaran/pemasukan, dan Pantauan Anggaran bulanan dalam satu kartu ringkas.",
        actionHint = "Tidak perlu scroll panjang ke bawah",
        icon = Icons.Rounded.AutoGraph,
        cornerRadiusDp = 22f,
        extraPaddingDp = 6f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.FAB_ADD,
        title = "Tombol Catat Cepat (+ Catat)",
        description = "Tekan tombol ini untuk mencatat Uang Masuk atau Uang Keluar dalam hitungan detik—lengkap dengan shortcut nominal, foto struk, & edit kategori langsung.",
        actionHint = "Tombol utama pencatatan transaksi",
        icon = Icons.Rounded.AddCircle,
        cornerRadiusDp = 20f,
        extraPaddingDp = 8f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.NAV_HISTORY,
        title = "Tab Riwayat & Pencarian",
        description = "Lihat seluruh transaksi dikelompokkan per tanggal, cari berdasarkan catatan atau nominal, serta tap transaksi untuk melihat struk, ubah, atau hapus.",
        actionHint = "Lengkap dengan filter kategori & tipe arus kas",
        icon = Icons.AutoMirrored.Rounded.ReceiptLong,
        cornerRadiusDp = 16f,
        extraPaddingDp = 6f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.NAV_MANAGE,
        title = "Tab Buku Kas & Kategori",
        description = "Tambah buku kas baru, ubah nama/saldo awal (ikon pensil), arsipkan buku lama (ikon kotak), serta atur kategori & batas anggaran bulanan.",
        actionHint = "Pisahkan pos keuangan pribadi & usaha",
        icon = Icons.Rounded.AccountBalanceWallet,
        cornerRadiusDp = 16f,
        extraPaddingDp = 6f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.NAV_SETTINGS,
        title = "Tab Data, Widget & Backup",
        description = "Pasang Widget Home Screen Catat Cepat, ekspor laporan CSV ke Excel, Backup & Restore JSON, cek pembaruan aplikasi, atau reset data contoh.",
        actionHint = "100% offline di penyimpanan lokal perangkat",
        icon = Icons.Rounded.Settings,
        cornerRadiusDp = 16f,
        extraPaddingDp = 6f
    ),
    SpotlightStep(
        targetId = SpotlightTargetId.THEME_TOGGLE,
        title = "Tema Terang/Gelap & Bantuan",
        description = "Ganti tampilan siang/malam dengan satu sentuhan. Tekan ikon (?) di sebelahnya kapan pun ingin memutar ulang panduan sorotan ini.",
        actionHint = "Tur selesai — selamat mencatat dengan KasFlo!",
        icon = Icons.Rounded.LightMode,
        cornerRadiusDp = 24f,
        extraPaddingDp = 6f
    )
)

@Composable
fun SpotlightTutorialOverlay(
    registry: SpotlightRegistry,
    onFinish: () -> Unit,
    onOpenSandboxGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val density = LocalDensity.current
    var currentIndex by remember { mutableIntStateOf(0) }

    val availableSteps = remember(registry) {
        spotlightTourSteps
    }
    val step = availableSteps[currentIndex.coerceIn(0, availableSteps.lastIndex)]
    val isLastStep = currentIndex == availableSteps.lastIndex

    BackHandler {
        if (currentIndex > 0) {
            currentIndex -= 1
        } else {
            onFinish()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "spotlightPulse")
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
            .testTag("spotlight_tutorial_overlay")
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val padPx = with(density) { step.extraPaddingDp.dp.toPx() }
        val cornerPx = with(density) { step.cornerRadiusDp.dp.toPx() }

        val rawRect = registry.boundsOf(step.targetId)
        val validRect = rawRect?.takeIf { it.width > 0f && it.height > 0f }
        val hasTarget = validRect != null

        val targetLeft = if (validRect != null) (validRect.left - padPx).coerceAtLeast(4f) else screenWidthPx * 0.5f
        val targetTop = if (validRect != null) (validRect.top - padPx).coerceAtLeast(4f) else screenHeightPx * 0.35f
        val targetRight = if (validRect != null) (validRect.right + padPx).coerceAtMost(screenWidthPx - 4f) else screenWidthPx * 0.5f
        val targetBottom = if (validRect != null) (validRect.bottom + padPx).coerceAtMost(screenHeightPx - 4f) else screenHeightPx * 0.35f

        val animLeft by animateFloatAsState(targetLeft, tween(300, easing = FastOutSlowInEasing), label = "sLeft")
        val animTop by animateFloatAsState(targetTop, tween(300, easing = FastOutSlowInEasing), label = "sTop")
        val animRight by animateFloatAsState(targetRight, tween(300, easing = FastOutSlowInEasing), label = "sRight")
        val animBottom by animateFloatAsState(targetBottom, tween(300, easing = FastOutSlowInEasing), label = "sBottom")

        val animatedRect = Rect(animLeft, animTop, animRight, animBottom)

        // Dimmed Scrim with Transparent Cutout + Pulsing Glow Ring
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .pointerInput(currentIndex, isLastStep) {
                    detectTapGestures { tapOffset ->
                        // Tapping inside the highlighted target advances smoothly
                        if (animatedRect.contains(tapOffset)) {
                            if (isLastStep) onFinish() else currentIndex += 1
                        }
                    }
                }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.74f))

            val cutoutW = (animRight - animLeft).coerceAtLeast(0f)
            val cutoutH = (animBottom - animTop).coerceAtLeast(0f)
            if (hasTarget && cutoutW > 4f && cutoutH > 4f) {
                // Punch transparent spotlight hole
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animLeft, animTop),
                    size = Size(cutoutW, cutoutH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )

                // Outer pulsing halo
                val haloPx = pulseExpand.dp.toPx()
                drawRoundRect(
                    color = highlightAccent.copy(alpha = pulseAlpha),
                    topLeft = Offset(animLeft - haloPx, animTop - haloPx),
                    size = Size(cutoutW + haloPx * 2f, cutoutH + haloPx * 2f),
                    cornerRadius = CornerRadius(cornerPx + haloPx, cornerPx + haloPx),
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Crisp inner focus border
                drawRoundRect(
                    color = highlightAccent,
                    topLeft = Offset(animLeft, animTop),
                    size = Size(cutoutW, cutoutH),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        // Smart placement: place tooltip card below target if target is in upper half, else above target
        val targetCenterY = (targetTop + targetBottom) / 2f
        val placeTooltipAtBottom = !hasTarget || targetCenterY < screenHeightPx * 0.48f

        val overlayMaxHeight = maxHeight
        val topGapDp = with(density) { (animBottom + 14.dp.toPx()).toDp() }
        val bottomGapDp = with(density) { ((screenHeightPx - animTop) + 14.dp.toPx()).toDp() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            contentAlignment = if (placeTooltipAtBottom) Alignment.TopCenter else Alignment.BottomCenter
        ) {
            val cardModifier = if (placeTooltipAtBottom) {
                val safeTop = topGapDp.coerceIn(12.dp, (overlayMaxHeight - 280.dp).coerceAtLeast(12.dp))
                Modifier
                    .padding(top = safeTop)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            } else {
                val safeBottom = bottomGapDp.coerceIn(12.dp, (overlayMaxHeight - 280.dp).coerceAtLeast(12.dp))
                Modifier
                    .padding(bottom = safeBottom)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            }

            Surface(
                modifier = cardModifier.testTag("spotlight_tooltip_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, highlightAccent.copy(alpha = 0.65f)),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Row: Step pill + Progress dots + Skip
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
                                    text = "Sorotan ${currentIndex + 1} / ${availableSteps.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        TextButton(
                            onClick = onFinish,
                            modifier = Modifier.testTag("spotlight_skip_button")
                        ) {
                            Text(
                                text = "Lewati",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    // Mini Progress Capsules
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        repeat(availableSteps.size) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(if (idx == currentIndex) 2f else 1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        when {
                                            idx == currentIndex -> MaterialTheme.colorScheme.primary
                                            idx < currentIndex -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                            else -> flowColors.cardBorder
                                        }
                                    )
                            )
                        }
                    }

                    // Animated Title & Description
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "spotlightStepCopy"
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
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentIndex > 0) {
                            OutlinedButton(
                                onClick = { currentIndex -= 1 },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("spotlight_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Kembali")
                            }
                        } else {
                            TextButton(
                                onClick = onOpenSandboxGuide,
                                modifier = Modifier.testTag("spotlight_open_sandbox_button")
                            ) {
                                Text("Coba Simulasi", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        Button(
                            onClick = {
                                if (isLastStep) onFinish() else currentIndex += 1
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("spotlight_next_button")
                        ) {
                            if (isLastStep) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Selesai", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Lanjut", fontWeight = FontWeight.Bold)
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
