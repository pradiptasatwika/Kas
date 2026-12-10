package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.update.InAppUpdateManager
import com.example.data.update.ReleaseInfo
import com.example.ui.theme.LocalFlowColors
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.tr
import java.io.File
import kotlin.math.roundToInt

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data object Checking : UpdateUiState()
    data class UpToDate(val currentVersion: String, val latestVersion: String) : UpdateUiState()
    data class Available(val release: ReleaseInfo) : UpdateUiState()
    data class Downloading(
        val release: ReleaseInfo,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val progress: Float,
        val speedBytesPerSec: Long
    ) : UpdateUiState()
    data class ReadyToInstall(
        val release: ReleaseInfo,
        val apkFile: File
    ) : UpdateUiState()
    data class PermissionRequired(
        val release: ReleaseInfo,
        val apkFile: File
    ) : UpdateUiState()
    data class Installing(
        val release: ReleaseInfo,
        val prepareProgress: Float,
        val awaitingUserConfirm: Boolean
    ) : UpdateUiState()
    data class Completed(val message: String) : UpdateUiState()
    data class Error(val message: String, val canRetry: Boolean = true) : UpdateUiState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppUpdateSheet(
    state: UpdateUiState,
    onStartDownload: (ReleaseInfo) -> Unit,
    onInstallNow: () -> Unit,
    onMinimize: () -> Unit,
    onCancelDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onRestartApp: () -> Unit,
    onRetryCheck: () -> Unit,
    onDismiss: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isInstalling = state is UpdateUiState.Installing

    ModalBottomSheet(
        onDismissRequest = { if (!isInstalling) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
                .testTag("in_app_update_sheet"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_inout_flow_symbol),
                        contentDescription = "Logo KasFlo",
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = tr("Pembaruan KasFlo", "KasFlo Update"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (!isInstalling) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (state) {
                UpdateUiState.Idle, UpdateUiState.Checking -> {
                    CheckingUpdateVisual()
                }

                is UpdateUiState.UpToDate -> {
                    UpToDateVisual(
                        currentVersion = state.currentVersion,
                        onDismiss = onDismiss
                    )
                }

                is UpdateUiState.Available -> {
                    UpdateAvailableVisual(
                        release = state.release,
                        onStartDownload = { onStartDownload(state.release) },
                        onLater = onDismiss
                    )
                }

                is UpdateUiState.Downloading -> {
                    DownloadingUpdateVisual(
                        state = state,
                        onMinimize = onMinimize,
                        onCancel = onCancelDownload
                    )
                }

                is UpdateUiState.ReadyToInstall -> {
                    ReadyToInstallVisual(
                        release = state.release,
                        onInstallNow = onInstallNow,
                        onLater = onMinimize
                    )
                }

                is UpdateUiState.PermissionRequired -> {
                    PermissionRequiredVisual(
                        release = state.release,
                        onOpenSettings = onRequestInstallPermission,
                        onCancel = onCancelDownload
                    )
                }

                is UpdateUiState.Installing -> {
                    InstallingUpdateVisual(state = state)
                }

                is UpdateUiState.Completed -> {
                    CompletedUpdateVisual(
                        message = state.message,
                        onRestartApp = onRestartApp,
                        onDismiss = onDismiss
                    )
                }

                is UpdateUiState.Error -> {
                    ErrorUpdateVisual(
                        message = state.message,
                        canRetry = state.canRetry,
                        onRetry = onRetryCheck,
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
fun UpdateStatusBanner(
    state: UpdateUiState,
    onOpenSheet: () -> Unit,
    onInstallNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val flowColors = LocalFlowColors.current
    when (state) {
        is UpdateUiState.Downloading -> {
            val pct = (state.progress.coerceIn(0f, 1f) * 100f).roundToInt()
            Surface(
                onClick = onOpenSheet,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                shadowElevation = 4.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("update_downloading_banner")
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    "Mengunduh KasFlo v${state.release.versionName} • $pct%",
                                    "Downloading KasFlo v${state.release.versionName} • $pct%"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = tr("Detail", "Details"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { state.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = flowColors.inflow,
                        trackColor = flowColors.cardBorder
                    )
                }
            }
        }

        is UpdateUiState.ReadyToInstall -> {
            Surface(
                onClick = onOpenSheet,
                shape = RoundedCornerShape(16.dp),
                color = flowColors.inflowContainer.copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, flowColors.inflow.copy(alpha = 0.6f)),
                shadowElevation = 6.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .testTag("update_ready_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(flowColors.inflow.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = flowColors.inflow,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                "KasFlo v${state.release.versionName} siap dipasang",
                                "KasFlo v${state.release.versionName} ready to install"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tr(
                                "Unduhan selesai • Ketuk untuk pasang",
                                "Download complete • Tap to install"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = flowColors.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onInstallNow,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = flowColors.inflow,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("banner_install_restart_button")
                    ) {
                        Text(
                            text = tr("Pasang", "Install"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun CheckingUpdateVisual() {
    val flowColors = LocalFlowColors.current
    val primary = MaterialTheme.colorScheme.primary
    val transition = rememberInfiniteTransition(label = "checkingRadar")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarPulse"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarAlpha"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(104.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = primary.copy(alpha = pulseAlpha),
                    radius = (size.minDimension / 2f) * pulse,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr("Memeriksa pembaruan terbaru...", "Checking for updates..."),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tr(
                "Versi terpasang saat ini: v${BuildConfig.VERSION_NAME}",
                "Currently installed version: v${BuildConfig.VERSION_NAME}"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText
        )
    }
}

@Composable
private fun UpdateAvailableVisual(
    release: ReleaseInfo,
    onStartDownload: () -> Unit,
    onLater: () -> Unit
) {
    val flowColors = LocalFlowColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = flowColors.inflowContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, flowColors.inflow.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(flowColors.inflow.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = flowColors.inflow,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = release.releaseTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}  →  v${release.versionName} • ${InAppUpdateManager.formatBytes(release.apkSizeBytes)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = flowColors.inflow,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = tr("Apa yang Baru", "What's New"),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 80.dp, max = 210.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, flowColors.cardBorder)
        ) {
            Text(
                text = release.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CleaningServices,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = tr(
                    "Unduh bisa berjalan di latar belakang sambil tetap pakai KasFlo. File APK dihapus otomatis setelah selesai.",
                    "Download can run in the background while you keep using KasFlo. The APK file is deleted automatically afterward."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = flowColors.subtleText
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onLater,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .height(50.dp)
            ) {
                Text(tr("Nanti Saja", "Later"))
            }
            Button(
                onClick = onStartDownload,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = flowColors.inflow,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1.3f)
                    .height(50.dp)
                    .testTag("start_download_update_button")
            ) {
                Text(tr("Unduh Pembaruan", "Download Update"), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun DownloadingUpdateVisual(
    state: UpdateUiState.Downloading,
    onMinimize: () -> Unit,
    onCancel: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dlProgress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "dlAnim")
    val arrowBounce by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrowBounce"
    )
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dlShimmer"
    )

    val percentInt = (animatedProgress * 100f).roundToInt()
    val trackColor = flowColors.cardBorder

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Animated circular download ring
        Box(
            modifier = Modifier.size(136.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 12.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            flowColors.inflow,
                            Color(0xFF2DD4BF),
                            flowColors.inflow
                        )
                    ),
                    startAngle = -90f,
                    sweepAngle = (animatedProgress * 360f).coerceAtLeast(8f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = null,
                    tint = flowColors.inflow,
                    modifier = Modifier
                        .size(26.dp)
                        .offset(y = arrowBounce.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$percentInt%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = tr(
                "Mengunduh KasFlo v${state.release.versionName}",
                "Downloading KasFlo v${state.release.versionName}"
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        val speedUnit = tr("/dtk", "/s")
        Text(
            text = "${InAppUpdateManager.formatBytes(state.bytesDownloaded)} / ${InAppUpdateManager.formatBytes(state.totalBytes)} • ${InAppUpdateManager.formatBytes(state.speedBytesPerSec)}$speedUnit",
            style = MoneyRowStyle,
            color = flowColors.subtleText
        )

        Spacer(Modifier.height(14.dp))

        // Linear animated bar
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
        ) {
            val r = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, size = size, cornerRadius = r)
            val fillW = (size.width * animatedProgress).coerceAtLeast(size.height)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(flowColors.inflow, Color(0xFF2DD4BF), flowColors.inflow),
                    startX = size.width * (shimmer - 0.5f),
                    endX = size.width * (shimmer + 0.7f)
                ),
                size = Size(fillW, size.height),
                cornerRadius = r
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, flowColors.outflow.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = flowColors.outflow),
                modifier = Modifier
                    .weight(0.85f)
                    .height(48.dp)
                    .testTag("cancel_download_update_button")
            ) {
                Text(tr("Batalkan", "Cancel"), maxLines = 1)
            }
            Button(
                onClick = onMinimize,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .testTag("minimize_download_update_button")
            ) {
                Text(tr("Lanjut di Latar Belakang", "Continue in Background"), fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ReadyToInstallVisual(
    release: ReleaseInfo,
    onInstallNow: () -> Unit,
    onLater: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val badgeScale = remember { Animatable(0.65f) }
    LaunchedEffect(Unit) {
        badgeScale.animateTo(
            1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .scale(badgeScale.value)
                .size(76.dp)
                .clip(CircleShape)
                .background(flowColors.inflowContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                tint = flowColors.inflow,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = tr(
                "KasFlo v${release.versionName} Siap Dipasang!",
                "KasFlo v${release.versionName} Ready to Install!"
            ),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                "Paket pembaruan sudah selesai diunduh. Saat Anda menekan tombol di bawah, aplikasi akan menutup sesaat selama pemasangan lalu muncul notifikasi untuk langsung membuka kembali KasFlo.",
                "The update package has finished downloading. When you tap below, the app will close briefly during installation and show a notification to reopen KasFlo right away."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onLater,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .height(50.dp)
            ) {
                Text(tr("Nanti", "Later"))
            }
            Button(
                onClick = onInstallNow,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = flowColors.inflow,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1.45f)
                    .height(50.dp)
                    .testTag("install_and_restart_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Pasang & Restart", "Install & Restart"), fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PermissionRequiredVisual(
    release: ReleaseInfo,
    onOpenSettings: () -> Unit,
    onCancel: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(flowColors.warningContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = flowColors.warning,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = tr("Izin Pemasangan Diperlukan", "Install Permission Required"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                "KasFlo v${release.versionName} sudah selesai diunduh! Aktifkan izin \"Izinkan dari sumber ini\" satu kali saja agar aplikasi bisa memasang pembaruan langsung.",
                "KasFlo v${release.versionName} is downloaded! Enable \"Allow from this source\" once so the app can install updates directly."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .height(48.dp)
            ) {
                Text(tr("Batal", "Cancel"))
            }
            Button(
                onClick = onOpenSettings,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .testTag("open_install_permission_button")
            ) {
                Text(tr("Izinkan Instalasi", "Allow Installation"), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun InstallingUpdateVisual(
    state: UpdateUiState.Installing
) {
    val flowColors = LocalFlowColors.current
    val primary = MaterialTheme.colorScheme.primary
    val infiniteTransition = rememberInfiniteTransition(label = "installSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )
    val iconPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iconPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = 10.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = flowColors.cardBorder,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                rotate(degrees = spinAngle) {
                    drawArc(
                        color = flowColors.inflow,
                        startAngle = 0f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primary,
                        startAngle = 180f,
                        sweepAngle = 80f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .scale(iconPulse)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(flowColors.inflow.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.InstallMobile,
                    contentDescription = null,
                    tint = flowColors.inflow,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = if (state.awaitingUserConfirm) {
                tr(
                    "Memasang KasFlo v${state.release.versionName}...",
                    "Installing KasFlo v${state.release.versionName}..."
                )
            } else {
                tr(
                    "Menyiapkan Paket Instalasi (${(state.prepareProgress * 100f).roundToInt()}%)",
                    "Preparing Install Package (${(state.prepareProgress * 100f).roundToInt()}%)"
                )
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (state.awaitingUserConfirm) {
                tr(
                    "Konfirmasi pemasangan pada dialog sistem. File APK unduhan akan otomatis dihapus setelah selesai.",
                    "Confirm installation in the system dialog. The downloaded APK will be removed automatically when finished."
                )
            } else {
                tr(
                    "Memverifikasi dan menyalin paket APK ke Android PackageInstaller...",
                    "Verifying and copying APK package to Android PackageInstaller..."
                )
            },
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompletedUpdateVisual(
    message: String,
    onRestartApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    val checkScale = remember { Animatable(0.5f) }
    LaunchedEffect(Unit) {
        checkScale.animateTo(
            1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .scale(checkScale.value)
                .size(72.dp)
                .clip(CircleShape)
                .background(flowColors.inflowContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = flowColors.inflow,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = tr("Pembaruan Selesai!", "Update Complete!"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(0.85f)
                    .height(48.dp)
            ) {
                Text(tr("Tutup", "Close"))
            }
            Button(
                onClick = onRestartApp,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = flowColors.inflow,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1.35f)
                    .height(48.dp)
                    .testTag("restart_app_button")
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("Restart Aplikasi", "Restart App"), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun UpToDateVisual(
    currentVersion: String,
    onDismiss: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(flowColors.inflowContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = flowColors.inflow,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = tr("Aplikasi Sudah Paling Baru", "App Is Up to Date"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tr(
                "KasFlo v$currentVersion adalah versi terbaru yang tersedia.",
                "KasFlo v$currentVersion is the latest available version."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(tr("Mantap", "Great"))
        }
    }
}

@Composable
private fun ErrorUpdateVisual(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val flowColors = LocalFlowColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .background(flowColors.outflowContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = flowColors.outflow,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = tr("Pembaruan Belum Berhasil", "Update Failed"),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = flowColors.subtleText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(tr("Tutup", "Close"))
            }
            if (canRetry) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(tr("Coba Lagi", "Try Again"))
                }
            }
        }
    }
}
