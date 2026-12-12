package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.tr
import kotlinx.coroutines.launch

private data class TutorialStepMeta(
    val badge: String,
    val title: String,
    val description: String,
    val tips: List<String>,
    val icon: ImageVector
)

@Composable
private fun rememberTutorialSteps(): List<TutorialStepMeta> {
    val badge1 = tr("Ringkasan & Multi-Buku", "Overview & Multi-Book")
    val badge2 = tr("Catat Cepat & Scan Nota", "Quick Add & Receipt Scan")
    val badge3 = tr("Analitik & Anggaran", "Analytics & Budgets")
    val badge4 = tr("Widget Layar Utama", "Home Screen Widget")
    val badge5 = tr("Pengaturan, Backup & Offline", "Settings, Backup & Offline")

    return listOf(
        TutorialStepMeta(
            badge = badge1,
            title = tr("Pisahkan Pos Keuangan & Pantau Saldo Instan", "Separate Cash Books & Track Live Balances"),
            description = tr(
                "Gunakan beberapa Buku Kas agar uang harian, tabungan, dan proyek tidak tercampur. Kartu Saldo Saat Ini selalu menempel di atas.",
                "Use multiple Cash Books so daily cash, savings, and project funds never mix. The Current Balance card stays pinned at the top."
            ),
            tips = listOf(
                tr("Tap nama buku di bagian atas untuk pindah buku kas aktif.", "Tap the book name at the top to switch active cash books."),
                tr("Di tab Buku, ikon pensil untuk ubah nama/saldo awal dan ikon kotak untuk arsip.", "In the Books tab, use the pencil icon to edit or box icon to archive.")
            ),
            icon = Icons.Rounded.AccountBalanceWallet
        ),
        TutorialStepMeta(
            badge = badge2,
            title = tr("Input Transaksi, Kalkulator & Scan Nota Otomatis", "Quick Entry, Inline Calculator & Auto Receipt Scan"),
            description = tr(
                "Tekan + Catat untuk menghitung nominal langsung (+ − × ÷), memilih/edit kategori, atau tekan Scan Nota untuk membaca struk belanja secara otomatis.",
                "Tap + Add to compute amounts inline (+ − × ÷), pick/edit categories, or tap Scan Receipt to auto-read shopping receipts offline."
            ),
            tips = listOf(
                tr("Tekan ikon (?) di layar Catat Cepat kapan saja untuk panduan langkah demi langkah form input.", "Tap (?) in the Quick Add sheet anytime for a step-by-step input walkthrough."),
                tr("Lampirkan foto struk langsung tanpa izin akses seluruh galeri.", "Attach receipt photos safely without broad storage permissions.")
            ),
            icon = Icons.Rounded.AddCircle
        ),
        TutorialStepMeta(
            badge = badge3,
            title = tr("Tren, Komposisi & Anggaran dalam 1 Kartu", "Trends, Breakdown & Budgets in 1 Card"),
            description = tr(
                "Semua grafik dibuat ringkas dan bertab agar Anda bisa mengecek perbandingan arus kas, kategori terbesar, dan sisa anggaran tanpa scroll panjang.",
                "Charts are grouped cleanly into tabs so you can review cashflow trends, top categories, and budget limits without endless scrolling."
            ),
            tips = listOf(
                tr("Gunakan filter Hari Ini, Minggu Ini, Bulan Ini, Pilih Bulan, atau Rentang Tanggal.", "Filter by Today, This Week, This Month, Specific Month, or Custom Range."),
                tr("Atur batas anggaran bulanan tiap kategori di tab Buku → Kategori & Anggaran.", "Set monthly budgets per category under Books → Categories & Budget.")
            ),
            icon = Icons.Rounded.AutoGraph
        ),
        TutorialStepMeta(
            badge = badge4,
            title = tr("Catat Langsung dari Home Screen HP", "Record Straight from Your Home Screen"),
            description = tr(
                "Pasang widget KasFlo Catat Cepat di layar utama untuk melihat saldo aktif sekaligus mencatat Uang Masuk atau Keluar dalam 1 sentuhan.",
                "Pin the KasFlo Quick Add widget to view live balances and record Income or Expense in a single tap."
            ),
            tips = listOf(
                tr("Tap + Masuk atau - Keluar di widget langsung membuka form catat tanpa menunggu loading.", "Tapping + Income or - Expense opens Quick Add immediately."),
                tr("Pilih tampilan saldo widget (Semua Buku / Buku Aktif) di tab Data / Pengaturan.", "Choose the widget balance scope (All Books / Active Book) in Settings.")
            ),
            icon = Icons.Rounded.Widgets
        ),
        TutorialStepMeta(
            badge = badge5,
            title = tr("Personalisasi, Backup & Kendali Data Penuh", "Personalization, Backup & Full Data Control"),
            description = tr(
                "Atur bahasa (ID/EN), tema warna, gaya font, ekspor CSV, impor Excel, dan Backup JSON—semua tersimpan 100% offline di SQLite lokal perangkat.",
                "Customize language (ID/EN), theme presets, fonts, CSV export, Excel import, and JSON backup—all stored 100% offline in local SQLite."
            ),
            tips = listOf(
                tr("Buka tab Pengaturan/Data & tekan (?) untuk panduan lengkap setiap kartu pengaturan.", "Open the Settings/Data tab and tap (?) for an interactive tour of every setting."),
                tr("Anda bisa mulai bersih dari nol atau muat ulang data contoh kapan saja.", "Reset to an empty book or reload sample data whenever you want.")
            ),
            icon = Icons.Rounded.Shield
        )
    )
}

@Composable
fun InteractiveTutorialOverlay(
    onPinWidget: () -> Unit,
    onFinish: () -> Unit,
    onFinishAndOpenData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    val tutorialSteps = rememberTutorialSteps()
    val pagerState = rememberPagerState(pageCount = { tutorialSteps.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == tutorialSteps.lastIndex

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            onFinish()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("interactive_tutorial_overlay"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                // Top Bar: Logo + Step Counter + Skip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_inout_flow_symbol),
                            contentDescription = "Logo KasFlo",
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = tr("Panduan Interaktif", "Interactive Guide"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "Langkah ${pagerState.currentPage + 1} dari ${tutorialSteps.size}",
                                    "Step ${pagerState.currentPage + 1} of ${tutorialSteps.size}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = flowColors.subtleText
                            )
                        }
                    }

                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("tutorial_skip_button")
                    ) {
                        Text(
                            text = if (isLastPage) tr("Tutup", "Close") else tr("Lewati", "Skip"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Animated Step Capsule Indicators
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(tutorialSteps.size) { index ->
                        val active = index == pagerState.currentPage
                        val passed = index < pagerState.currentPage
                        val barHeight by animateDpAsState(
                            targetValue = if (active) 6.dp else 5.dp,
                            animationSpec = tween(220),
                            label = "indicatorHeight"
                        )
                        Box(
                            modifier = Modifier
                                .weight(if (active) 1.8f else 1f)
                                .height(barHeight)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        active -> MaterialTheme.colorScheme.primary
                                        passed -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        else -> flowColors.cardBorder
                                    }
                                )
                        )
                    }
                }

                // Swipeable Interactive Slides
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val step = tutorialSteps[page]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Category Pill Badge
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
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
                            Spacer(Modifier.width(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = step.badge,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Slide Headline + Subtitle
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = step.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = flowColors.subtleText
                            )
                        }

                        // Hands-On Interactive Sandbox for this slide
                        when (page) {
                            0 -> DemoMultiBookCard()
                            1 -> DemoQuickAddSandbox()
                            2 -> DemoAnalyticsBudgetCard()
                            3 -> DemoHomeWidgetCard(onPinWidget = onPinWidget)
                            else -> DemoOfflineDataCard()
                        }

                        // Compact Practical Tips Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, flowColors.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr("Tips Cepat", "Quick Tips"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                step.tips.forEach { tip ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 6.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = tip,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                    }
                }

                HorizontalDivider(color = flowColors.cardBorder.copy(alpha = 0.7f))

                // Bottom Navigation Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("tutorial_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Kembali", "Back"))
                        }
                    } else if (isLastPage) {
                        OutlinedButton(
                            onClick = onFinishAndOpenData,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(tr("Buka Data", "Open Settings"))
                        }
                    }

                    if (isLastPage) {
                        OutlinedButton(
                            onClick = onFinishAndOpenData,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("tutorial_open_data_button")
                        ) {
                            Text(tr("Menu Data", "Settings"))
                        }
                        Button(
                            onClick = onFinish,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tutorial_finish_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Mulai Pakai", "Get Started"), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tutorial_next_button")
                        ) {
                            Text(tr("Lanjut", "Next"), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
