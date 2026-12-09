package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.backup.BackupPayload
import com.example.data.local.ThemeMode
import com.example.data.update.ReleaseInfo
import com.example.ui.KasFloUiState
import com.example.ui.theme.LocalFlowColors
import com.example.util.DateUtils

@Composable
fun SettingsDataScreen(
    uiState: KasFloUiState,
    availableRelease: ReleaseInfo?,
    pendingRestore: BackupPayload?,
    restoreError: String?,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onPinHomeWidget: () -> Unit,
    onStartSpotlightTour: () -> Unit,
    onOpenInteractiveGuide: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onExportCsv: (Uri, Boolean) -> Unit,
    onExportJson: (Uri) -> Unit,
    onInspectBackupFile: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onDismissRestoreDialog: () -> Unit,
    onReloadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    var csvActiveBookOnly by remember { mutableStateOf(false) }
    var showSampleConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportCsv(uri, csvActiveBookOnly)
    }

    val jsonBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportJson(uri)
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onInspectBackupFile(uri)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_inout_flow_symbol),
                    contentDescription = "Logo KasFlo",
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "KasFlo • Data & Tampilan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "100% offline-first di SQLite lokal perangkat Anda",
                        style = MaterialTheme.typography.bodySmall,
                        color = flowColors.subtleText
                    )
                }
            }
        }

        // Theme Picker Card
        item {
            DashboardSectionCard(
                title = "Tema Tampilan",
                subtitle = "Nyaman di mata siang maupun malam"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = uiState.themeMode == mode
                        Surface(
                            onClick = { onSelectThemeMode(mode) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_option_${mode.key}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Home Screen Quick-Add Widget Card
        item {
            DashboardSectionCard(
                title = "Widget Layar Utama",
                subtitle = "Catat uang masuk/keluar langsung dari home screen"
            ) {
                ActionTileButton(
                    icon = Icons.Rounded.Widgets,
                    title = "Pasang Widget KasFlo Catat Cepat",
                    subtitle = "Tampilkan saldo aktif + tombol instan + Masuk & - Keluar",
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = onPinHomeWidget,
                    testTag = "pin_home_widget_button"
                )
            }
        }

        // Interactive Tutorial & Feature Guide Card
        item {
            DashboardSectionCard(
                title = "Panduan & Tutorial Fitur",
                subtitle = "Kenali fungsi setiap tombol dan fitur KasFlo secara interaktif"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTileButton(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = "Tur Sorotan Tombol (Highlight)",
                        subtitle = "Sorot langsung tombol & menu di layar beserta fungsinya",
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onStartSpotlightTour,
                        testTag = "start_spotlight_tour_button"
                    )
                    ActionTileButton(
                        icon = Icons.Rounded.TouchApp,
                        title = "Simulasi Interaktif Fitur",
                        subtitle = "Coba simulasi multi-buku, catat cepat, analitik, & widget",
                        accentColor = flowColors.inflow,
                        onClick = onOpenInteractiveGuide,
                        testTag = "open_interactive_guide_button"
                    )
                }
            }
        }

        // Export & Backup Card
        item {
            DashboardSectionCard(
                title = "Ekspor & Backup Lokal",
                subtitle = "${uiState.activeBooks.size + uiState.archivedBooks.size} buku kas • ${uiState.allCategories.size} kategori • ${uiState.totalTransactionCountAllBooks} transaksi"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTileButton(
                        icon = Icons.Rounded.FileDownload,
                        title = "Ekspor CSV (Buku Aktif: ${uiState.activeBook?.name ?: "-"})",
                        subtitle = "Siap dibuka di Excel atau Google Sheets",
                        accentColor = flowColors.inflow,
                        onClick = {
                            csvActiveBookOnly = true
                            csvExportLauncher.launch("kasflo_buku_${DateUtils.timestampFileSuffix()}.csv")
                        },
                        testTag = "export_csv_active_button"
                    )
                    ActionTileButton(
                        icon = Icons.Rounded.Download,
                        title = "Ekspor CSV (Semua Buku Kas)",
                        subtitle = "Gabungkan seluruh transaksi dalam 1 file CSV",
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = {
                            csvActiveBookOnly = false
                            csvExportLauncher.launch("kasflo_semua_${DateUtils.timestampFileSuffix()}.csv")
                        },
                        testTag = "export_csv_all_button"
                    )
                    ActionTileButton(
                        icon = Icons.Rounded.Download,
                        title = "Backup Penuh (JSON)",
                        subtitle = "Simpan seluruh buku kas, kategori, anggaran, & transaksi",
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = {
                            jsonBackupLauncher.launch("kasflo_backup_${DateUtils.timestampFileSuffix()}.json")
                        },
                        testTag = "export_json_backup_button"
                    )
                    ActionTileButton(
                        icon = Icons.Rounded.Restore,
                        title = "Restore Data dari Backup JSON",
                        subtitle = "Dengan validasi struktur & proteksi anti-rusak otomatis",
                        accentColor = flowColors.warning,
                        onClick = {
                            jsonRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        testTag = "restore_json_button"
                    )
                }
            }
        }

        // In-App Update Pipeline Card
        item {
            DashboardSectionCard(
                title = "Pembaruan Aplikasi (In-App)",
                subtitle = "Versi terpasang: v${BuildConfig.VERSION_NAME} • Cek otomatis aktif"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (availableRelease != null) {
                        Surface(
                            onClick = onCheckForUpdates,
                            shape = RoundedCornerShape(14.dp),
                            color = flowColors.inflowContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, flowColors.inflow.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = flowColors.inflow,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pembaruan v${availableRelease.versionName} Tersedia!",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = flowColors.inflow
                                    )
                                    Text(
                                        text = "Ketuk untuk melihat Apa yang Baru & pasang langsung",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = flowColors.subtleText
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Pembaruan dicek otomatis dari GitHub Releases (pradiptasatwika/Kas). File installer APK akan dihapus otomatis setelah pemasangan selesai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = flowColors.subtleText
                    )

                    Button(
                        onClick = onCheckForUpdates,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("check_update_button")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cek Pembaruan Sekarang")
                    }
                }
            }
        }

        // Sample Data & Reset Card
        item {
            DashboardSectionCard(
                title = "Data Contoh & Reset",
                subtitle = "Coba tampilan dashboard atau mulai dari buku kosong"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showSampleConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reload_sample_data_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Muat Ulang Data Contoh")
                    }
                    OutlinedButton(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, flowColors.outflow.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = flowColors.outflow),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clear_all_data_button")
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Hapus Semua Transaksi (Mulai Kosong)")
                    }
                }
            }
        }

        // Offline Privacy Notice Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Privasi & Penyimpanan Lokal",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Semua catatan transaksi dan lampiran struk disimpan aman di database SQLite serta penyimpanan internal HP Anda. Aplikasi tetap berjalan lancar tanpa internet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = flowColors.subtleText
                        )
                    }
                }
            }
        }
    }

    // Validated Restore Confirmation Dialog
    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = onDismissRestoreDialog,
            title = { Text("Konfirmasi Restore Backup") },
            text = {
                Text(
                    "File backup valid (v${pendingRestore.schemaVersion}) ditemukan:\n" +
                        "• ${pendingRestore.books.size} Buku Kas\n" +
                        "• ${pendingRestore.categories.size} Kategori\n" +
                        "• ${pendingRestore.transactions.size} Transaksi\n\n" +
                        "Data saat ini akan digantikan secara atomik dengan isi backup ini. Lanjutkan?"
                )
            },
            confirmButton = {
                Button(onClick = onConfirmRestore) {
                    Text("Ya, Restore Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestoreDialog) {
                    Text("Batal")
                }
            }
        )
    }

    // Restore Validation Error Dialog
    if (restoreError != null) {
        AlertDialog(
            onDismissRequest = onDismissRestoreDialog,
            title = { Text("Backup Tidak Valid") },
            text = {
                Text("$restoreError\n\nData Anda saat ini tidak diubah dan tetap aman.")
            },
            confirmButton = {
                Button(onClick = onDismissRestoreDialog) {
                    Text("Mengerti")
                }
            }
        )
    }

    if (showSampleConfirm) {
        AlertDialog(
            onDismissRequest = { showSampleConfirm = false },
            title = { Text("Muat Ulang Data Contoh?") },
            text = {
                Text("Data saat ini akan diganti dengan contoh 3 buku kas (Kas Harian, Tabungan, Project) beserta kategori dan transaksi contoh.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSampleConfirm = false
                        onReloadSampleData()
                    }
                ) {
                    Text("Muat Data Contoh")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSampleConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Hapus Semua Transaksi?") },
            text = {
                Text("Seluruh transaksi akan dihapus dan aplikasi direset ke 1 buku 'Kas Harian' (saldo Rp 0) dengan kategori bawaan. Disarankan Backup JSON terlebih dahulu.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = flowColors.outflow)
                ) {
                    Text("Ya, Mulai Kosong")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ActionTileButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val flowColors = LocalFlowColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, flowColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = flowColors.subtleText
                )
            }
        }
    }
}
