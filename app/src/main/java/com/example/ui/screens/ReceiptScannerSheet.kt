package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.ocr.OfflineReceiptScanner
import com.example.data.ocr.ParsedReceiptResult
import com.example.data.ocr.ScannedTransactionBatchItem
import com.example.data.ocr.ScannedTransactionPrefill
import com.example.ui.components.ReceiptCameraController
import com.example.ui.components.ReceiptCameraPreview
import com.example.ui.components.rememberReceiptCameraController
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.tr
import kotlinx.coroutines.launch
import java.io.File

private sealed interface ScannerScreenStep {
    data object Camera : ScannerScreenStep
    data class Scanning(val imageUri: Uri) : ScannerScreenStep
    data class Review(
        val imageUri: Uri,
        val result: ParsedReceiptResult
    ) : ScannerScreenStep
}

/**
 * Full-screen 100% offline Receipt & Handwritten Note Scanner dialog.
 * Combines live CameraX capture, zero-permission Photo Picker, adaptive high-contrast
 * OCR rescanning, editable preview (text & items), Auto-Kategori, and inline category editing.
 */
@Composable
fun ReceiptScannerDialog(
    currency: String,
    activeBookName: String,
    inCategories: List<CategoryEntity>,
    outCategories: List<CategoryEntity>,
    onImportReceipt: suspend (Uri) -> String?,
    onAddCategory: suspend (name: String, flowType: String, icon: String, color: String, monthlyBudget: Long?) -> Long?,
    onUpdateCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onApplyToQuickAdd: (ScannedTransactionPrefill) -> Unit,
    onQuickSaveDirect: (ScannedTransactionPrefill) -> Unit,
    onBatchSaveDirect: (List<ScannedTransactionBatchItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scanner = remember(context) { OfflineReceiptScanner(context.applicationContext) }
    val cameraController = rememberReceiptCameraController()

    DisposableEffect(scanner) {
        onDispose {
            scanner.close()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionRequestedOnce = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var step by remember { mutableStateOf<ScannerScreenStep>(ScannerScreenStep.Camera) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    var preferHighContrast by remember { mutableStateOf(false) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    var isSavingAttachment by remember { mutableStateOf(false) }

    val appLanguage = LocalAppLanguage.current

    fun runOcrOnUri(uri: Uri, highContrast: Boolean) {
        scannerError = null
        step = ScannerScreenStep.Scanning(uri)
        scope.launch {
            try {
                val parsed = scanner.scanFromUri(
                    uri = uri,
                    inCategories = inCategories,
                    outCategories = outCategories,
                    forceHighContrast = highContrast
                )
                step = ScannerScreenStep.Review(imageUri = uri, result = parsed)
            } catch (e: Exception) {
                scannerError = e.localizedMessage ?: tr(
                    appLanguage,
                    "Gagal membaca nota. Coba ambil foto lebih jelas.",
                    "Failed to read receipt. Try taking a clearer photo."
                )
                step = ScannerScreenStep.Camera
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runOcrOnUri(uri, preferHighContrast)
        }
    }

    fun launchGallery() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun captureFromLiveCamera() {
        if (isCapturingPhoto) return
        isCapturingPhoto = true
        scannerError = null
        val scanDir = File(context.cacheDir, "ocr_scans").apply { if (!exists()) mkdirs() }
        scanDir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        val captureFile = File(scanDir, "scan_${System.currentTimeMillis()}.jpg")

        cameraController.capturePhoto(
            context = context,
            outputFile = captureFile,
            onCaptured = { savedFile ->
                isCapturingPhoto = false
                cameraController.setTorchOff()
                runOcrOnUri(Uri.fromFile(savedFile), preferHighContrast)
            },
            onError = { msg ->
                isCapturingPhoto = false
                scannerError = msg
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler {
            if (step is ScannerScreenStep.Review) {
                step = ScannerScreenStep.Camera
            } else {
                onDismiss()
            }
        }

        when (val current = step) {
            is ScannerScreenStep.Camera -> {
                CameraCaptureContent(
                    hasCameraPermission = hasCameraPermission,
                    cameraController = cameraController,
                    isCapturingPhoto = isCapturingPhoto,
                    preferHighContrast = preferHighContrast,
                    errorMessage = scannerError,
                    onToggleHighContrast = { preferHighContrast = !preferHighContrast },
                    onRequestPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    onCapture = { captureFromLiveCamera() },
                    onOpenGallery = { launchGallery() },
                    onCameraError = { scannerError = it },
                    onClose = onDismiss
                )
            }

            is ScannerScreenStep.Scanning -> {
                ScanningProgressContent(
                    imageUri = current.imageUri,
                    highContrast = preferHighContrast,
                    onCancel = { step = ScannerScreenStep.Camera }
                )
            }

            is ScannerScreenStep.Review -> {
                ScanReviewContent(
                    imageUri = current.imageUri,
                    parsed = current.result,
                    currency = currency,
                    activeBookName = activeBookName,
                    inCategories = inCategories,
                    outCategories = outCategories,
                    isSavingAttachment = isSavingAttachment,
                    onRetakeCamera = { step = ScannerScreenStep.Camera },
                    onPickAnotherGallery = { launchGallery() },
                    onRescanContrastToggle = { nextHighContrast ->
                        preferHighContrast = nextHighContrast
                        runOcrOnUri(current.imageUri, nextHighContrast)
                    },
                    onAddCategory = onAddCategory,
                    onUpdateCategory = onUpdateCategory,
                    onDeleteCategory = onDeleteCategory,
                    onSubmit = { amount, flowType, catId, txDate, note, attachReceipt, saveDirect ->
                        if (isSavingAttachment) return@ScanReviewContent
                        scope.launch {
                            isSavingAttachment = true
                            val savedPath = if (attachReceipt) {
                                onImportReceipt(current.imageUri)
                            } else {
                                null
                            }
                            isSavingAttachment = false
                            val payload = ScannedTransactionPrefill(
                                amount = amount,
                                flowType = flowType,
                                categoryId = catId,
                                txDate = txDate,
                                note = note,
                                attachmentPath = savedPath
                            )
                            if (saveDirect) {
                                onQuickSaveDirect(payload)
                            } else {
                                onApplyToQuickAdd(payload)
                            }
                        }
                    },
                    onBatchSubmit = { batchItems ->
                        if (isSavingAttachment || batchItems.isEmpty()) return@ScanReviewContent
                        onBatchSaveDirect(batchItems)
                    },
                    onClose = onDismiss
                )
            }
        }
    }
}

@Composable
private fun CameraCaptureContent(
    hasCameraPermission: Boolean,
    cameraController: ReceiptCameraController,
    isCapturingPhoto: Boolean,
    preferHighContrast: Boolean,
    errorMessage: String?,
    onToggleHighContrast: () -> Unit,
    onRequestPermission: () -> Unit,
    onCapture: () -> Unit,
    onOpenGallery: () -> Unit,
    onCameraError: (String) -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            ReceiptCameraPreview(
                controller = cameraController,
                isCapturing = isCapturingPhoto,
                onCameraError = onCameraError,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = tr("Scan Nota & Tulisan (Offline)", "Scan Receipt & Notes (Offline)"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tr(
                        "Izinkan akses kamera untuk memotret struk atau catatan tulisan tangan langsung, atau pilih foto dari galeri tanpa izin kamera.",
                        "Allow camera access to capture receipts or handwritten notes directly, or choose a photo from your gallery without camera permission."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onRequestPermission,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_request_camera_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Izinkan Kamera", "Allow Camera"), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenGallery,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scanner_fallback_gallery_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Pilih Foto / Screenshot dari Galeri", "Pick Photo / Screenshot from Gallery"), fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Top Bar overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .testTag("scanner_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = Color.White
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = tr("Scan Nota & Tulisan", "Scan Receipt & Notes"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OfflinePin,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "100% Offline • Tesseract FOSS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            if (hasCameraPermission && cameraController.hasFlash) {
                IconButton(
                    onClick = { cameraController.toggleTorch() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (cameraController.isTorchOn) MaterialTheme.colorScheme.primary
                            else Color.Black.copy(alpha = 0.45f)
                        )
                        .testTag("scanner_flash_toggle")
                ) {
                    Icon(
                        imageVector = if (cameraController.isTorchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = stringResource(R.string.cd_toggle_flash),
                        tint = Color.White
                    )
                }
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        if (hasCameraPermission) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = tr(
                            "Posisikan nota / tulisan di bingkai • ketuk layar untuk fokus",
                            "Align receipt / note in frame • tap screen to focus"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenGallery)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("scanner_gallery_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_pick_receipt_gallery),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr("Galeri", "Gallery"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .border(3.5.dp, Color.White, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCapturingPhoto) MaterialTheme.colorScheme.primary
                                else Color.White
                            )
                            .clickable(enabled = !isCapturingPhoto && cameraController.isCameraReady) {
                                onCapture()
                            }
                            .testTag("scanner_shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isCapturingPhoto) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = stringResource(R.string.cd_capture_receipt),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onToggleHighContrast)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("scanner_contrast_toggle")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (preferHighContrast) MaterialTheme.colorScheme.primary
                                    else Color.White.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contrast,
                                contentDescription = tr("Mode kontras tinggi untuk nota pudar", "High contrast mode for faded receipts"),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (preferHighContrast) tr("Kontras ON", "Contrast ON") else tr("Struk Pudar", "Faded Receipt"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (preferHighContrast) Color(0xFF34D399) else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanningProgressContent(
    imageUri: Uri,
    highContrast: Boolean,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageUri,
            contentDescription = stringResource(R.string.cd_receipt_preview),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.5.dp,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (highContrast) {
                        tr("Membaca dengan Kontras Tinggi...", "Scanning with High Contrast...")
                    } else {
                        tr("Membaca Nota Secara Offline...", "Scanning Receipt Offline...")
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        "Mengekstrak nominal, tanggal, item & kategori langsung di perangkat",
                        "Extracting amount, date, items & category directly on-device"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onCancel) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        }
    }
}
