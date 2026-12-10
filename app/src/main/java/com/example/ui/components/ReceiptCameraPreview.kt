package com.example.ui.components

import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Stable
class ReceiptCameraController {
    internal var imageCapture: ImageCapture? = null
    internal var camera: Camera? = null

    var hasFlash by mutableStateOf(false)
        internal set
    var isTorchOn by mutableStateOf(false)
        internal set
    var isCameraReady by mutableStateOf(false)
        internal set

    fun toggleTorch() {
        val cam = camera ?: return
        if (!cam.cameraInfo.hasFlashUnit()) return
        val next = !isTorchOn
        cam.cameraControl.enableTorch(next)
        isTorchOn = next
    }

    fun setTorchOff() {
        camera?.cameraControl?.enableTorch(false)
        isTorchOn = false
    }

    fun capturePhoto(
        context: android.content.Context,
        outputFile: File,
        onCaptured: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError("Kamera belum siap. Tunggu sebentar lalu coba lagi.")
            return
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    onCaptured(outputFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    onError(exception.localizedMessage ?: "Gagal mengambil foto nota.")
                }
            }
        )
    }
}

@Composable
fun rememberReceiptCameraController(): ReceiptCameraController {
    return remember { ReceiptCameraController() }
}

/**
 * Live CameraX viewfinder with tap-to-focus, torch support, and receipt framing brackets.
 */
@Composable
fun ReceiptCameraPreview(
    controller: ReceiptCameraController,
    isCapturing: Boolean,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val accentColor = MaterialTheme.colorScheme.primary

    var focusPoint by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(850L)
            focusPoint = null
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var providerRef: ProcessCameraProvider? = null

        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                providerRef = cameraProvider

                val preview = Preview.Builder()
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()

                val selector = when {
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> null
                }

                if (selector == null) {
                    onCameraError("Kamera tidak ditemukan pada perangkat ini. Gunakan tombol Galeri.")
                    return@Runnable
                }

                cameraProvider.unbindAll()
                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageCapture
                )

                controller.imageCapture = imageCapture
                controller.camera = boundCamera
                controller.hasFlash = boundCamera.cameraInfo.hasFlashUnit()
                controller.isTorchOn = false
                controller.isCameraReady = true
            } catch (e: Exception) {
                controller.isCameraReady = false
                onCameraError(e.localizedMessage ?: "Gagal memulai kamera.")
            }
        }

        cameraProviderFuture.addListener(listener, executor)

        onDispose {
            controller.setTorchOff()
            controller.imageCapture = null
            controller.camera = null
            controller.isCameraReady = false
            try {
                providerRef?.unbindAll()
            } catch (_: Exception) {
                // Ignore unbind errors on teardown
            }
        }
    }

    val scanTransition = rememberInfiniteTransition(label = "scanSweep")
    val sweepFraction by scanTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweepFraction"
    )

    Box(modifier = modifier) {
        AndroidView(
            factory = {
                previewView.apply {
                    setOnTouchListener { view, event ->
                        if (event.action == MotionEvent.ACTION_UP) {
                            val factory = meteringPointFactory
                            val point = factory.createPoint(event.x, event.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            )
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            controller.camera?.cameraControl?.startFocusAndMetering(action)
                            focusPoint = Offset(event.x, event.y)
                            view.performClick()
                        }
                        true
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Subtle receipt guide brackets & laser line overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frameWidth = size.width * 0.84f
            val frameHeight = size.height * 0.62f
            val left = (size.width - frameWidth) / 2f
            val top = (size.height - frameHeight) / 2f
            val right = left + frameWidth
            val bottom = top + frameHeight

            // Soft vignette outside receipt frame
            val maskColor = Color.Black.copy(alpha = 0.38f)
            drawRect(maskColor, Offset.Zero, Size(size.width, top))
            drawRect(maskColor, Offset(0f, bottom), Size(size.width, size.height - bottom))
            drawRect(maskColor, Offset(0f, top), Size(left, frameHeight))
            drawRect(maskColor, Offset(right, top), Size(size.width - right, frameHeight))

            // Subtle inner border
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(left, top),
                size = Size(frameWidth, frameHeight),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 2f)
            )

            // Crisp corner brackets
            val cornerLen = 44f
            val strokePx = 7f
            val bracketColor = if (isCapturing) accentColor else Color.White

            // Top-left
            drawLine(bracketColor, Offset(left, top + cornerLen), Offset(left, top), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(left, top), Offset(left + cornerLen, top), strokePx, StrokeCap.Round)
            // Top-right
            drawLine(bracketColor, Offset(right - cornerLen, top), Offset(right, top), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(right, top), Offset(right, top + cornerLen), strokePx, StrokeCap.Round)
            // Bottom-left
            drawLine(bracketColor, Offset(left, bottom - cornerLen), Offset(left, bottom), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokePx, StrokeCap.Round)
            // Bottom-right
            drawLine(bracketColor, Offset(right - cornerLen, bottom), Offset(right, bottom), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(right, bottom - cornerLen), Offset(right, bottom), strokePx, StrokeCap.Round)

            // Animated horizontal scan beam
            val beamY = top + 16f + (frameHeight - 32f) * sweepFraction
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = if (isCapturing) 0.9f else 0.55f),
                        Color.White.copy(alpha = if (isCapturing) 0.95f else 0.7f),
                        accentColor.copy(alpha = if (isCapturing) 0.9f else 0.55f),
                        Color.Transparent
                    ),
                    startX = left,
                    endX = right
                ),
                topLeft = Offset(left + 12f, beamY - 2f),
                size = Size(frameWidth - 24f, if (isCapturing) 5f else 3f)
            )
        }

        // Tap-to-focus ring indicator
        AnimatedVisibility(
            visible = focusPoint != null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(260))
        ) {
            val pt = focusPoint
            if (pt != null) {
                val ringRadiusPx = with(density) { 28.dp.toPx() }
                Canvas(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (pt.x - ringRadiusPx).roundToInt(),
                                y = (pt.y - ringRadiusPx).roundToInt()
                            )
                        }
                        .size(56.dp)
                ) {
                    drawCircle(
                        color = accentColor,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = 4.dp.toPx()
                    )
                }
            }
        }
    }
}
