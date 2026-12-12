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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.backup.BackupPayload
import com.example.data.backup.SpreadsheetImportPreview
import com.example.data.local.AppFontOption
import com.example.data.local.AppLanguage
import com.example.data.local.AppPreferences
import com.example.data.local.FontSizeOption
import com.example.data.local.ThemeMode
import com.example.data.local.ThemePreset
import com.example.data.update.ReleaseInfo
import com.example.ui.KasFloUiState
import com.example.ui.components.SpotlightTargetId
import com.example.ui.components.spotlightTarget
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.fontFamilyFor
import com.example.ui.theme.tr
import com.example.util.DateUtils
import com.example.util.FeedbackCategory
import com.example.util.FeedbackHelper
import com.example.util.FormatUtils
import kotlinx.coroutines.delay

private enum class SettingsGroup(val key: String) {
    APPEARANCE("appearance"),
    DATA("data"),
    WIDGET_GUIDE("widget_guide"),
    APP("app")
}

@Composable
fun SettingsDataScreen(
    uiState: KasFloUiState,
    widgetBalanceScope: String,
    availableRelease: ReleaseInfo?,
    pendingRestore: BackupPayload?,
    pendingExcelImport: SpreadsheetImportPreview?,
    restoreError: String?,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePreset: (ThemePreset) -> Unit,
    onSelectFontOption: (AppFontOption) -> Unit,
    onSelectFontSize: (FontSizeOption) -> Unit,
    onSelectWidgetBalanceScope: (String) -> Unit,
    onPinHomeWidget: () -> Unit,
    activeSpotlightTargetId: String? = null,
    onStartSettingsSpotlight: () -> Unit = {},
    onStartSpotlightTour: () -> Unit,
    onOpenInteractiveGuide: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onExportCsv: (Uri, Boolean) -> Unit,
    onExportJson: (Uri) -> Unit,
    onInspectBackupFile: (Uri) -> Unit,
    onInspectSpreadsheetFile: (Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onConfirmExcelImport: (replaceExisting: Boolean) -> Unit,
    onDismissRestoreDialog: () -> Unit,
    onReloadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val flowColors = LocalFlowColors.current
    val listState = rememberLazyListState()
    var selectedGroup by remember { mutableStateOf(SettingsGroup.APPEARANCE) }
    var csvActiveBookOnly by remember { mutableStateOf(false) }
    var showSampleConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var feedbackCategory by remember { mutableStateOf(FeedbackCategory.SUGGESTION) }
    var feedbackTitle by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }

    LaunchedEffect(activeSpotlightTargetId) {
        val targetGroup = when (activeSpotlightTargetId) {
            SpotlightTargetId.SETTINGS_LANGUAGE,
            SpotlightTargetId.SETTINGS_THEME_TYPOGRAPHY -> SettingsGroup.APPEARANCE
            SpotlightTargetId.SETTINGS_BACKUP_EXPORT,
            SpotlightTargetId.SETTINGS_FEEDBACK_RESET -> SettingsGroup.DATA
            SpotlightTargetId.SETTINGS_WIDGET,
            SpotlightTargetId.SETTINGS_GUIDES -> SettingsGroup.WIDGET_GUIDE
            SpotlightTargetId.SETTINGS_UPDATES -> SettingsGroup.APP
            else -> null
        }
        if (targetGroup != null) {
            selectedGroup = targetGroup
            delay(45)
            val targetItemIndex = when (activeSpotlightTargetId) {
                SpotlightTargetId.SETTINGS_LANGUAGE -> 0
                SpotlightTargetId.SETTINGS_THEME_TYPOGRAPHY -> 1
                SpotlightTargetId.SETTINGS_BACKUP_EXPORT -> 0
                SpotlightTargetId.SETTINGS_FEEDBACK_RESET -> 1
                SpotlightTargetId.SETTINGS_WIDGET -> 0
                SpotlightTargetId.SETTINGS_GUIDES -> 1
                SpotlightTargetId.SETTINGS_UPDATES -> 0
                else -> null
            }
            if (targetItemIndex != null) {
                listState.animateScrollToItem(index = targetItemIndex, scrollOffset = -12)
            }
        }
    }

    LaunchedEffect(selectedGroup) {
        if (activeSpotlightTargetId == null) {
            listState.scrollToItem(0)
        }
    }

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

    val excelImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onInspectSpreadsheetFile(uri)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Fixed Top Header & Functional Category Switcher (keeps navigation zero-scroll!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_inout_flow_symbol),
                    contentDescription = "Logo KasFlo",
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "KasFlo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = tr(
                            "Pengaturan & Data • 100% offline-first lokal",
                            "Settings & Data • 100% offline-first local"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = flowColors.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onStartSettingsSpotlight,
                    modifier = Modifier.testTag("settings_help_tutorial")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.cd_open_settings_tutorial),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Functional Category Pills
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, flowColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val groups = listOf(
                        Triple(SettingsGroup.APPEARANCE, Icons.Rounded.Palette, tr("Tampilan", "Display")),
                        Triple(SettingsGroup.DATA, Icons.Rounded.TableChart, tr("Data", "Data")),
                        Triple(SettingsGroup.WIDGET_GUIDE, Icons.Rounded.Widgets, tr("Widget & Tur", "Widgets")),
                        Triple(SettingsGroup.APP, Icons.Rounded.SystemUpdate, tr("Aplikasi", "App"))
                    )
                    groups.forEach { (group, icon, label) ->
                        val selected = selectedGroup == group
                        val hasUpdateBadge = group == SettingsGroup.APP && availableRelease != null
                        Surface(
                            onClick = { selectedGroup = group },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_group_${group.key}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else flowColors.subtleText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (hasUpdateBadge) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) Color.White else flowColors.inflow)
                                        )
                                    }
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedGroup) {
                SettingsGroup.APPEARANCE -> {
                    // 1. App Language Switcher Card (Instant Live Switching)
                    item(key = "lang_card") {
                        DashboardSectionCard(
                            title = tr("Bahasa Aplikasi", "App Language"),
                            subtitle = tr(
                                "Berubah langsung di seluruh layar tanpa restart",
                                "Applies instantly across all screens without restart"
                            ),
                            modifier = Modifier.spotlightTarget(SpotlightTargetId.SETTINGS_LANGUAGE)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    val selected = uiState.language == lang
                                    Surface(
                                        onClick = { onSelectLanguage(lang) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("language_option_${lang.code}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (selected) {
                                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                                                        } else {
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                        }
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = lang.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    }
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (lang == AppLanguage.INDONESIAN) "Indonesia" else "English",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (lang == AppLanguage.INDONESIAN) "Bahasa ID" else "English (US)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                                                    } else {
                                                        flowColors.subtleText
                                                    },
                                                    maxLines = 1
                                                )
                                            }
                                            Icon(
                                                imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Translate,
                                                contentDescription = null,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    flowColors.subtleText
                                                },
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Theme, Color Preset, Font & Font Size Card
                    item(key = "theme_card") {
                        DashboardSectionCard(
                            title = tr("Tema & Tipografi", "Theme & Typography"),
                            subtitle = tr(
                                "Mode layar, palet warna, jenis font, & ukuran teks",
                                "Display mode, color palette, font style, & text scale"
                            ),
                            modifier = Modifier.spotlightTarget(SpotlightTargetId.SETTINGS_THEME_TYPOGRAPHY)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Light / Dark / System Mode
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = tr("Mode Layar", "Display Mode"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ThemeMode.entries.forEach { mode ->
                                            val selected = uiState.themeMode == mode
                                            Surface(
                                                onClick = { onSelectThemeMode(mode) },
                                                shape = RoundedCornerShape(12.dp),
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
                                                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = mode.displayLabel(uiState.language),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Color Theme Presets
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = tr("Preset Warna Tema", "Theme Color Preset"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(ThemePreset.entries, key = { it.key }) { preset ->
                                            val selected = uiState.themePreset == preset
                                            val lightSwatch = Color(preset.lightAccentHex)
                                            val darkSwatch = Color(preset.darkAccentHex)
                                            Surface(
                                                onClick = { onSelectThemePreset(preset) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                },
                                                border = BorderStroke(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                                                ),
                                                modifier = Modifier.testTag("theme_preset_${preset.key}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clip(CircleShape)
                                                            .background(lightSwatch),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(darkSwatch)
                                                        )
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = preset.displayLabel(uiState.language),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Font Family Picker
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = tr("Pilihan Font", "Font Family"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        items(AppFontOption.entries, key = { it.key }) { option ->
                                            val selected = uiState.fontOption == option
                                            val previewFamily = fontFamilyFor(option)
                                            Surface(
                                                onClick = { onSelectFontOption(option) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                                                ),
                                                modifier = Modifier.testTag("font_option_${option.key}")
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                                ) {
                                                    Text(
                                                        text = "Aa 123",
                                                        fontFamily = previewFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = option.label,
                                                        fontFamily = previewFamily,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = option.displayTagline(uiState.language),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f) else flowColors.subtleText,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Font Size Scale Picker + Inline Live Preview
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr("Ukuran Font", "Font Size"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${(uiState.fontSize.scale * 100).toInt()}% • Rp 1.250.000",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FontSizeOption.entries.forEach { sizeOption ->
                                            val selected = uiState.fontSize == sizeOption
                                            Surface(
                                                onClick = { onSelectFontSize(sizeOption) },
                                                shape = RoundedCornerShape(11.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("font_size_${sizeOption.key}")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = sizeOption.displayLabel(uiState.language),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsGroup.DATA -> {
                    // 1. Compact 2-Column Export, Backup & Restore Card
                    item(key = "data_backup_card") {
                        DashboardSectionCard(
                            title = tr("Ekspor, Backup & Restore", "Export, Backup & Restore"),
                            subtitle = tr(
                                "${uiState.activeBooks.size + uiState.archivedBooks.size} buku kas • ${uiState.allCategories.size} kategori • ${uiState.totalTransactionCountAllBooks} transaksi",
                                "${uiState.activeBooks.size + uiState.archivedBooks.size} cash books • ${uiState.allCategories.size} categories • ${uiState.totalTransactionCountAllBooks} transactions"
                            ),
                            modifier = Modifier.spotlightTarget(SpotlightTargetId.SETTINGS_BACKUP_EXPORT)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactGridActionCard(
                                        icon = Icons.Rounded.FileDownload,
                                        title = tr("Ekspor CSV (Buku Aktif)", "Export CSV (Active Book)"),
                                        subtitle = uiState.activeBook?.name ?: "-",
                                        accentColor = flowColors.inflow,
                                        onClick = {
                                            csvActiveBookOnly = true
                                            csvExportLauncher.launch("kasflo_buku_${DateUtils.timestampFileSuffix()}.csv")
                                        },
                                        testTag = "export_csv_active_button",
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                    CompactGridActionCard(
                                        icon = Icons.Rounded.Download,
                                        title = tr("Ekspor CSV (Semua)", "Export CSV (All Books)"),
                                        subtitle = tr("Semua buku dalam 1 file", "All books in 1 CSV"),
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        onClick = {
                                            csvActiveBookOnly = false
                                            csvExportLauncher.launch("kasflo_semua_${DateUtils.timestampFileSuffix()}.csv")
                                        },
                                        testTag = "export_csv_all_button",
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CompactGridActionCard(
                                        icon = Icons.Rounded.Download,
                                        title = tr("Backup Penuh (JSON)", "Full Backup (JSON)"),
                                        subtitle = tr("Buku, kategori & catatan", "Books, categories & notes"),
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        onClick = {
                                            jsonBackupLauncher.launch("kasflo_backup_${DateUtils.timestampFileSuffix()}.json")
                                        },
                                        testTag = "export_json_backup_button",
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                    CompactGridActionCard(
                                        icon = Icons.Rounded.TableChart,
                                        title = tr("Impor Excel / CSV", "Import Excel / CSV"),
                                        subtitle = tr("Deteksi otomatis .xlsx/.csv", "Auto-map .xlsx or .csv"),
                                        accentColor = flowColors.inflow,
                                        onClick = {
                                            excelImportLauncher.launch(
                                                arrayOf(
                                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                    "text/csv",
                                                    "text/comma-separated-values",
                                                    "application/csv",
                                                    "application/vnd.ms-excel",
                                                    "*/*"
                                                )
                                            )
                                        },
                                        testTag = "restore_excel_button",
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }

                                ActionTileButton(
                                    icon = Icons.Rounded.Restore,
                                    title = tr("Restore Data dari Backup JSON", "Restore from JSON Backup"),
                                    subtitle = tr(
                                        "Validasi struktur & proteksi anti-rusak otomatis",
                                        "Schema validation & automatic corruption protection"
                                    ),
                                    accentColor = flowColors.warning,
                                    onClick = {
                                        jsonRestoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    testTag = "restore_json_button"
                                )
                            }
                        }
                    }

                    // 2. Sample Data & Reset Card
                    item(key = "data_reset_card") {
                        DashboardSectionCard(
                            title = tr("Data Contoh & Reset", "Sample Data & Reset"),
                            subtitle = tr(
                                "Coba tampilan dashboard atau mulai dari buku kosong",
                                "Explore dashboard with sample data or start fresh"
                            ),
                            modifier = Modifier.spotlightTarget(SpotlightTargetId.SETTINGS_FEEDBACK_RESET)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showSampleConfirm = true },
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("reload_sample_data_button")
                                    ) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = tr("Data Contoh", "Sample Data"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showClearConfirm = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, flowColors.outflow.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = flowColors.outflow),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("clear_all_data_button")
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = tr("Hapus Semua", "Clear All"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(11.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = tr(
                                                "Disimpan 100% offline di SQLite internal HP Anda.",
                                                "Stored 100% offline in your phone's local SQLite."
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = flowColors.subtleText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsGroup.WIDGET_GUIDE -> {
                    // 1. Home Screen Quick-Add Widget Card
                    item(key = "widget_card") {
                        DashboardSectionCard(
                            title = tr("Widget Layar Utama", "Home Screen Widget"),
                            subtitle = tr(
                                "Catat lewat jendela melayang tanpa buka aplikasi • Auto-sinkron",
                                "Record via floating popup without opening the app • Auto-sync"
                            ),
                            modifier = Modifier.spotlightTarget(SpotlightTargetId.SETTINGS_WIDGET)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ActionTileButton(
                                    icon = Icons.Rounded.Widgets,
                                    title = tr("Pasang Widget KasFlo Catat Cepat", "Pin KasFlo Quick Add Widget"),
                                    subtitle = tr(
                                        "Semi-transparan 80% + tombol instan + Masuk & - Keluar",
                                        "80% frosted glass + instant + Income & - Expense buttons"
                                    ),
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = onPinHomeWidget,
                                    testTag = "pin_home_widget_button"
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(
                                        text = tr("Saldo yang Ditampilkan di Widget", "Balance Displayed on Widget"),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        item {
                                            WidgetScopeChip(
                                                label = tr("Semua Buku", "All Books"),
                                                icon = Icons.Rounded.Layers,
                                                selected = widgetBalanceScope == AppPreferences.SCOPE_ALL_BOOKS,
                                                onClick = { onSelectWidgetBalanceScope(AppPreferences.SCOPE_ALL_BOOKS) },
                                                testTag = "widget_scope_all"
                                            )
                                        }
                                        item {
                                            WidgetScopeChip(
                                                label = tr("Ikuti Buku Aktif", "Follow Active Book"),
                                                icon = Icons.Rounded.Sync,
                                                selected = widgetBalanceScope == AppPreferences.SCOPE_ACTIVE_BOOK,
                                                onClick = { onSelectWidgetBalanceScope(AppPreferences.SCOPE_ACTIVE_BOOK) },
                                                testTag = "widget_scope_active"
                                            )
                                        }
                                        items(uiState.activeBooks, key = { it.book.id }) { bookWithBalance ->
                                            val scopeKey = AppPreferences.bookScope(bookWithBalance.book.id)
                                            WidgetScopeChip(
                                                label = bookWithBalance.book.name,
                                                icon = Icons.Rounded.AccountBalanceWallet,
                                                selected = widgetBalanceScope == scopeKey,
                                                onClick = { onSelectWidgetBalanceScope(scopeKey) },
                                                testTag = "widget_scope_book_${bookWithBalance.book.id}"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Interactive Tutorial & Feature Guide Card
                    item(key = "guides_card") {
                        DashboardSectionCard(
                            title = tr("Panduan & Tutorial Fitur", "Feature Guide & Tutorials"),
                            subtitle = tr(
                                "Kenali fungsi tombol dan fitur KasFlo secara interaktif",
                                "Explore KasFlo buttons and features interactively"
                            ),
                            modifier = Modifier.spotlightTarget(SpotlightTargetId.SETTINGS_GUIDES)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActionTileButton(
                                    icon = Icons.Rounded.Tune,
                                    title = tr("Tur Interaktif Pengaturan", "Interactive Settings Tour"),
                                    subtitle = tr(
                                        "Kenali bahasa, tema, data, widget, & update di layar ini",
                                        "Explore language, themes, data, widget, & updates here"
                                    ),
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = onStartSettingsSpotlight,
                                    testTag = "start_settings_spotlight_button"
                                )
                                ActionTileButton(
                                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                                    title = tr("Tur Sorotan Dashboard", "Dashboard Spotlight Tour"),
                                    subtitle = tr(
                                        "Sorot langsung tombol & menu utama di layar Ringkasan",
                                        "Highlight key buttons & menus on the Overview screen"
                                    ),
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    onClick = onStartSpotlightTour,
                                    testTag = "start_spotlight_tour_button"
                                )
                                ActionTileButton(
                                    icon = Icons.Rounded.TouchApp,
                                    title = tr("Simulasi Interaktif Fitur", "Interactive Feature Sandbox"),
                                    subtitle = tr(
                                        "Coba simulasi multi-buku, catat cepat, analitik, & widget",
                                        "Try multi-book, quick add, analytics, & widget walkthrough"
                                    ),
                                    accentColor = flowColors.inflow,
                                    onClick = onOpenInteractiveGuide,
                                    testTag = "open_interactive_guide_button"
                                )
                            }
                        }
                    }
                }

                SettingsGroup.APP -> {
                    // 1. In-App Update Pipeline Card
                    item(key = "updates_card") {
                        DashboardSectionCard(
                            title = tr("Pembaruan Aplikasi (In-App)", "App Updates (In-App)"),
                            subtitle = tr(
                                "Versi terpasang: v${BuildConfig.VERSION_NAME} • Cek otomatis aktif",
                                "Installed version: v${BuildConfig.VERSION_NAME} • Auto-check enabled"
                            ),
                            modifier = Modifier.spotlightTarget(SpotlightTargetId.SETTINGS_UPDATES)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (availableRelease != null) {
                                    Surface(
                                        onClick = onCheckForUpdates,
                                        shape = RoundedCornerShape(14.dp),
                                        color = flowColors.inflowContainer.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, flowColors.inflow.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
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
                                                    text = tr(
                                                        "Pembaruan v${availableRelease.versionName} Tersedia!",
                                                        "Update v${availableRelease.versionName} Available!"
                                                    ),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = flowColors.inflow
                                                )
                                                Text(
                                                    text = tr(
                                                        "Ketuk untuk melihat Apa yang Baru & pasang langsung",
                                                        "Tap to see What's New & install directly"
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = flowColors.subtleText
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = tr(
                                        "Cek otomatis dari GitHub Releases (pradiptasatwika/Kas). Installer APK dihapus otomatis selesai pasang.",
                                        "Auto-checks GitHub Releases (pradiptasatwika/Kas). APK installer is auto-deleted after install."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = flowColors.subtleText
                                )

                                Button(
                                    onClick = onCheckForUpdates,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("check_update_button")
                                ) {
                                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(tr("Cek Pembaruan Sekarang", "Check for Updates Now"))
                                }
                            }
                        }
                    }

                    // 2. User Feedback & Bug Report Card (100% Free, No Google Sign-In Required)
                    item(key = "feedback_card") {
                        DashboardSectionCard(
                            title = tr("Saran & Lapor Bug", "Feedback & Bug Report"),
                            subtitle = tr(
                                "Bantu tingkatkan KasFlo • Gratis & tanpa login Google",
                                "Help improve KasFlo • Free & no Google Sign-In required"
                            )
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FeedbackCategory.entries.forEach { cat ->
                                        val selected = feedbackCategory == cat
                                        val catAccent = if (cat == FeedbackCategory.BUG) flowColors.outflow else MaterialTheme.colorScheme.primary
                                        val catIcon = if (cat == FeedbackCategory.BUG) Icons.Rounded.BugReport else Icons.Rounded.Lightbulb
                                        val catLabel = if (cat == FeedbackCategory.BUG) {
                                            tr("Lapor Bug", "Report Bug")
                                        } else {
                                            tr("Saran Fitur", "Feature Idea")
                                        }
                                        Surface(
                                            onClick = { feedbackCategory = cat },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) catAccent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) catAccent else flowColors.cardBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("feedback_category_${cat.key}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = catIcon,
                                                    contentDescription = null,
                                                    tint = if (selected) Color.White else catAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = catLabel,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = feedbackTitle,
                                    onValueChange = { feedbackTitle = it.take(80) },
                                    label = { Text(tr("Topik / Judul singkat (opsional)", "Short title / topic (optional)")) },
                                    placeholder = {
                                        Text(
                                            if (feedbackCategory == FeedbackCategory.BUG) {
                                                tr("Misal: Angka di widget belum berubah", "e.g., Widget balance didn't refresh")
                                            } else {
                                                tr("Misal: Tambah fitur target tabungan", "e.g., Add savings goal tracker")
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feedback_title_input")
                                )

                                OutlinedTextField(
                                    value = feedbackMessage,
                                    onValueChange = { feedbackMessage = it.take(1000) },
                                    label = {
                                        Text(
                                            if (feedbackCategory == FeedbackCategory.BUG) {
                                                tr("Jelaskan kendala atau langkah kejadiannya", "Describe the issue or steps to reproduce")
                                            } else {
                                                tr("Tulis saran perbaikan atau ide fitur Anda", "Write your suggestion or feature idea")
                                            }
                                        )
                                    },
                                    placeholder = { Text(tr("Tulis detail masukan Anda di sini...", "Write your feedback details here...")) },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("feedback_message_input")
                                )

                    Surface(
                        onClick = { includeDeviceInfo = !includeDeviceInfo },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = includeDeviceInfo,
                                onCheckedChange = { includeDeviceInfo = it }
                            )
                            Text(
                                text = tr(
                                    "Sertakan versi KasFlo (v${BuildConfig.VERSION_NAME}) & model HP",
                                    "Include KasFlo version (v${BuildConfig.VERSION_NAME}) & device model"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = flowColors.subtleText
                            )
                        }
                    }

                    val canSendFeedback = feedbackMessage.isNotBlank()
                    Button(
                        onClick = {
                            val status = FeedbackHelper.sendViaWhatsApp(
                                context = context,
                                category = feedbackCategory,
                                title = feedbackTitle,
                                message = feedbackMessage,
                                includeDeviceInfo = includeDeviceInfo
                            )
                            feedbackTitle = ""
                            feedbackMessage = ""
                            onShowMessage(status)
                        },
                        enabled = canSendFeedback,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = flowColors.inflow,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("feedback_send_whatsapp_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Kirim via WhatsApp", "Send via WhatsApp"), fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val status = FeedbackHelper.sendViaEmail(
                                    context = context,
                                    category = feedbackCategory,
                                    title = feedbackTitle,
                                    message = feedbackMessage,
                                    includeDeviceInfo = includeDeviceInfo
                                )
                                feedbackTitle = ""
                                feedbackMessage = ""
                                onShowMessage(status)
                            },
                            enabled = canSendFeedback,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("feedback_send_email_button")
                        ) {
                            Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Kirim Email", "Send Email"), maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                val status = FeedbackHelper.openGitHubIssue(
                                    context = context,
                                    category = feedbackCategory,
                                    title = feedbackTitle,
                                    message = feedbackMessage,
                                    includeDeviceInfo = includeDeviceInfo
                                )
                                feedbackTitle = ""
                                feedbackMessage = ""
                                onShowMessage(status)
                            },
                            enabled = canSendFeedback,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("feedback_send_github_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub Issue", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Offline Privacy Notice Card
        item(key = "privacy_notice_card") {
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
                            text = tr("Privasi & Penyimpanan Lokal", "Privacy & Local Storage"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tr(
                                "Semua catatan transaksi dan lampiran struk disimpan aman di database SQLite serta penyimpanan internal HP Anda. Aplikasi tetap berjalan lancar tanpa internet.",
                                "All transaction records and receipt attachments are stored safely in SQLite and your phone's internal storage. The app works smoothly 100% offline."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = flowColors.subtleText
                        )
                    }
                }
            }
        }
            }
        }
        }
    }

    // Validated Restore Confirmation Dialog
    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = onDismissRestoreDialog,
            title = { Text(tr("Konfirmasi Restore Backup", "Confirm Backup Restore")) },
            text = {
                Text(
                    tr(
                        "File backup valid (v${pendingRestore.schemaVersion}) ditemukan:\n" +
                            "• ${pendingRestore.books.size} Buku Kas\n" +
                            "• ${pendingRestore.categories.size} Kategori\n" +
                            "• ${pendingRestore.transactions.size} Transaksi\n\n" +
                            "Data saat ini akan digantikan secara atomik dengan isi backup ini. Lanjutkan?",
                        "Valid backup file (v${pendingRestore.schemaVersion}) found:\n" +
                            "• ${pendingRestore.books.size} Cash Books\n" +
                            "• ${pendingRestore.categories.size} Categories\n" +
                            "• ${pendingRestore.transactions.size} Transactions\n\n" +
                            "Current data will be atomically replaced by this backup. Continue?"
                    )
                )
            },
            confirmButton = {
                Button(onClick = onConfirmRestore) {
                    Text(tr("Ya, Restore Sekarang", "Yes, Restore Now"))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestoreDialog) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    // Validated Excel / CSV Restore Confirmation & Mode Dialog
    if (pendingExcelImport != null) {
        var replaceAllData by remember(pendingExcelImport) { mutableStateOf(false) }
        val moreLabel = tr("lainnya", "more")
        val booksPreview = pendingExcelImport.detectedBooks.take(4).joinToString(", ") +
            if (pendingExcelImport.detectedBooks.size > 4) " (+${pendingExcelImport.detectedBooks.size - 4} $moreLabel)" else ""

        AlertDialog(
            onDismissRequest = onDismissRestoreDialog,
            title = { Text(tr("Restore dari ${pendingExcelImport.sourceFormat}", "Import from ${pendingExcelImport.sourceFormat}")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(
                            "File '${pendingExcelImport.fileName}' terbaca dengan baik:",
                            "File '${pendingExcelImport.fileName}' parsed successfully:"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, flowColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tr(
                                    "• ${pendingExcelImport.transactions.size} Transaksi • ${pendingExcelImport.detectedCategories.size} Kategori",
                                    "• ${pendingExcelImport.transactions.size} Transactions • ${pendingExcelImport.detectedCategories.size} Categories"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr(
                                    "• Buku Kas (${pendingExcelImport.detectedBooks.size}): $booksPreview",
                                    "• Cash Books (${pendingExcelImport.detectedBooks.size}): $booksPreview"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = flowColors.subtleText
                            )
                            Text(
                                text = tr(
                                    "• Masuk: ${FormatUtils.formatRupiah(pendingExcelImport.totalInflow)} | Keluar: ${FormatUtils.formatRupiah(pendingExcelImport.totalOutflow)}",
                                    "• Income: ${FormatUtils.formatRupiah(pendingExcelImport.totalInflow)} | Expense: ${FormatUtils.formatRupiah(pendingExcelImport.totalOutflow)}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (pendingExcelImport.skippedRows > 0) {
                                Text(
                                    text = tr(
                                        "• ${pendingExcelImport.skippedRows} baris non-transaksi/kosong dilewati otomatis",
                                        "• ${pendingExcelImport.skippedRows} empty/non-transaction rows skipped"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = flowColors.subtleText
                                )
                            }
                        }
                    }

                    Text(
                        text = tr("Pilih cara penempatan data:", "Choose import mode:"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        onClick = { replaceAllData = false },
                        shape = RoundedCornerShape(12.dp),
                        color = if (!replaceAllData) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (!replaceAllData) MaterialTheme.colorScheme.primary else flowColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("excel_import_mode_merge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !replaceAllData,
                                onClick = { replaceAllData = false }
                            )
                            Column {
                                Text(
                                    text = tr("Gabungkan dengan Data Ada", "Merge with Existing Data"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr(
                                        "Tambahkan ke buku & kategori yang cocok tanpa menghapus data lama",
                                        "Add into matching books & categories without deleting old data"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = flowColors.subtleText
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { replaceAllData = true },
                        shape = RoundedCornerShape(12.dp),
                        color = if (replaceAllData) flowColors.outflow.copy(alpha = 0.08f) else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (replaceAllData) flowColors.outflow else flowColors.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("excel_import_mode_replace")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = replaceAllData,
                                onClick = { replaceAllData = true }
                            )
                            Column {
                                Text(
                                    text = tr("Ganti Semua Data (Restore Penuh)", "Replace All Data (Full Restore)"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr(
                                        "Hapus data saat ini dan isi ulang hanya dari file Excel ini",
                                        "Clear current data and populate only from this file"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = flowColors.subtleText
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmExcelImport(replaceAllData) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (replaceAllData) flowColors.outflow else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("confirm_excel_import_button")
                ) {
                    Text(
                        if (replaceAllData) tr("Ganti & Restore", "Replace & Restore") else tr("Impor Sekarang", "Import Now")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRestoreDialog) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    // Restore Validation Error Dialog
    if (restoreError != null) {
        AlertDialog(
            onDismissRequest = onDismissRestoreDialog,
            title = { Text(tr("File Restore Tidak Valid", "Invalid Restore File")) },
            text = {
                Text(
                    tr(
                        "$restoreError\n\nData Anda saat ini tidak diubah dan tetap aman.",
                        "$restoreError\n\nYour current data was not modified and remains safe."
                    )
                )
            },
            confirmButton = {
                Button(onClick = onDismissRestoreDialog) {
                    Text(tr("Mengerti", "Got it"))
                }
            }
        )
    }

    if (showSampleConfirm) {
        AlertDialog(
            onDismissRequest = { showSampleConfirm = false },
            title = { Text(tr("Muat Ulang Data Contoh?", "Reload Sample Data?")) },
            text = {
                Text(
                    tr(
                        "Data saat ini akan diganti dengan contoh 3 buku kas (Kas Harian, Tabungan, Project) beserta kategori dan transaksi contoh.",
                        "Current data will be replaced with 3 sample cash books (Kas Harian, Tabungan, Project) along with sample categories and transactions."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSampleConfirm = false
                        onReloadSampleData()
                    }
                ) {
                    Text(tr("Muat Data Contoh", "Load Sample Data"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSampleConfirm = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(tr("Hapus Semua Transaksi?", "Clear All Transactions?")) },
            text = {
                Text(
                    tr(
                        "Seluruh transaksi akan dihapus dan aplikasi direset ke 1 buku 'Kas Harian' (saldo Rp 0) dengan kategori bawaan. Disarankan Backup JSON terlebih dahulu.",
                        "All transactions will be deleted and the app will reset to 1 cash book 'Kas Harian' (balance Rp 0) with default categories. We recommend creating a JSON Backup first."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = flowColors.outflow)
                ) {
                    Text(tr("Ya, Mulai Kosong", "Yes, Start Fresh"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun CompactGridActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, flowColors.cardBorder),
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = flowColors.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, flowColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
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

@Composable
private fun WidgetScopeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val flowColors = LocalFlowColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else flowColors.cardBorder
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else flowColors.subtleText,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

