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
import kotlinx.coroutines.launch

private data class TutorialStepMeta(
    val badge: String,
    val title: String,
    val description: String,
    val tips: List<String>,
    val icon: ImageVector
)

private val tutorialSteps = listOf(
    TutorialStepMeta(
        badge = "Ringkasan & Multi-Buku",
        title = "Pisahkan Pos Keuangan & Pantau Saldo Instan",
        description = "Gunakan beberapa Buku Kas agar uang harian, tabungan, dan proyek tidak tercampur. Kartu Saldo Saat Ini selalu menempel di atas.",
        tips = listOf(
            "Tap nama buku di bagian atas untuk pindah buku kas aktif.",
            "Di tab Buku, ikon pensil untuk ubah nama/saldo awal dan ikon kotak untuk arsip."
        ),
        icon = Icons.Rounded.AccountBalanceWallet
    ),
    TutorialStepMeta(
        badge = "Catat Cepat",
        title = "Input Transaksi dalam Hitungan Detik",
        description = "Tekan tombol + Catat untuk mencatat Uang Masuk atau Keluar dengan shortcut nominal, foto struk, dan kategori yang bisa langsung diedit.",
        tips = listOf(
            "Tap tombol Edit di bagian kategori untuk ubah nama, ikon, warna, atau buat kategori baru.",
            "Lampirkan foto struk langsung tanpa izin akses seluruh galeri."
        ),
        icon = Icons.Rounded.AddCircle
    ),
    TutorialStepMeta(
        badge = "Analitik & Anggaran",
        title = "Tren, Komposisi & Anggaran dalam 1 Kartu",
        description = "Semua grafik dibuat ringkas dan bertab agar Anda bisa mengecek perbandingan arus kas, kategori terbesar, dan sisa anggaran tanpa scroll panjang.",
        tips = listOf(
            "Gunakan filter Hari Ini, Minggu Ini, Bulan Ini, Pilih Bulan, atau Rentang Tanggal.",
            "Atur batas anggaran bulanan tiap kategori di tab Buku → Kategori & Anggaran."
        ),
        icon = Icons.Rounded.AutoGraph
    ),
    TutorialStepMeta(
        badge = "Widget Layar Utama",
        title = "Catat Langsung dari Home Screen HP",
        description = "Pasang widget KasFlo Catat Cepat di layar utama untuk melihat saldo aktif sekaligus mencatat Uang Masuk atau Keluar dalam 1 sentuhan.",
        tips = listOf(
            "Tap + Masuk atau - Keluar di widget langsung membuka form catat tanpa menunggu loading.",
            "Saldo di widget otomatis terbarui setiap kali Anda menambah atau mengubah transaksi."
        ),
        icon = Icons.Rounded.Widgets
    ),
    TutorialStepMeta(
        badge = "Offline & Kendali Data",
        title = "Aman di Perangkat, Siap Ekspor & Backup",
        description = "KasFlo bekerja 100% offline dengan SQLite lokal. Data awal hanya contoh—Anda bisa mengekspor laporan, backup JSON, atau mulai bersih dari nol.",
        tips = listOf(
            "Buka tab Data untuk ekspor CSV ke Excel/Sheets atau Backup & Restore JSON.",
            "Anda bisa membuka ulang panduan ini kapan saja lewat ikon (?) di Ringkasan atau tab Data."
        ),
        icon = Icons.Rounded.Shield
    )
)

@Composable
fun InteractiveTutorialOverlay(
    onPinWidget: () -> Unit,
    onFinish: () -> Unit,
    onFinishAndOpenData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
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
                                text = "Panduan Interaktif",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Langkah ${pagerState.currentPage + 1} dari ${tutorialSteps.size}",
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
                            text = if (isLastPage) "Tutup" else "Lewati",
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
                                    text = "Tips Cepat",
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
                            Text("Kembali")
                        }
                    } else if (isLastPage) {
                        OutlinedButton(
                            onClick = onFinishAndOpenData,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Buka Data")
                        }
                    }

                    if (isLastPage) {
                        OutlinedButton(
                            onClick = onFinishAndOpenData,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("tutorial_open_data_button")
                        ) {
                            Text("Menu Data")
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
                            Text("Mulai Pakai", fontWeight = FontWeight.Bold)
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
                            Text("Lanjut", fontWeight = FontWeight.Bold)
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
