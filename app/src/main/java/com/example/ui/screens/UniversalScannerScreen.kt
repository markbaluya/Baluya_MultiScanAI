package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ScannerMode
import com.example.ui.components.ErrorBannerCard
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.PlantDarkFg
import com.example.viewmodel.ScannerViewModel
import java.io.File

@Composable
fun UniversalScannerScreen(
    scannerViewModel: ScannerViewModel,
    onClose: () -> Unit,
    onMediaReadyForPreview: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by scannerViewModel.uiState.collectAsStateWithLifecycle()
    val currentPreset = scannerViewModel.scenePresets[uiState.selectedPresetIndex]

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scannerViewModel.preparePreviewFromUri(uri.toString())
            onMediaReadyForPreview()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraFailed by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }

    val scanAnim = rememberInfiniteTransition(label = "scan_beam")
    val beamFraction by scanAnim.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_y"
    )

    LaunchedEffect(uiState.flashEnabled, boundCamera) {
        runCatching {
            boundCamera?.cameraControl?.enableTorch(uiState.flashEnabled)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
            .testTag("universal_scanner_screen")
    ) {
        // Live CameraX Preview if permission granted & camera binds; otherwise crisp sample scene fallback
        if (hasCameraPermission && !cameraFailed) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val capture = ImageCapture.Builder()
                                .setFlashMode(
                                    if (uiState.flashEnabled) ImageCapture.FLASH_MODE_ON
                                    else ImageCapture.FLASH_MODE_OFF
                                )
                                .build()
                            imageCapture = capture
                            val selector = if (uiState.useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            cameraProvider.unbindAll()
                            boundCamera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                capture
                            )
                        }.onFailure {
                            cameraFailed = true
                        }
                    }, ContextCompat.getMainExecutor(context))
                },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(Unit) {
                onDispose {
                    runCatching {
                        ProcessCameraProvider.getInstance(context).get().unbindAll()
                    }
                }
            }
        } else {
            Image(
                painter = painterResource(id = currentPreset.drawableResId),
                contentDescription = currentPreset.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle dark gradient scrims for crisp legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xCC090D16), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xEE090D16))
                    )
                )
        )

        // Top Bar: X, "Universal Scanner", Flash
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScannerCircleButton(
                onClick = onClose,
                testTag = "scanner_close_button"
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close scanner",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Universal Scanner",
                    style = MultiScanTextStyles.CardTitle,
                    color = Color.White
                )
                if (!hasCameraPermission || cameraFailed) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                if (!hasCameraPermission) {
                                    permissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    scannerViewModel.cycleSamplePreset()
                                }
                            },
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x991E293B),
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Text(
                            text = if (!hasCameraPermission) {
                                "Sample: ${currentPreset.title} · Enable Camera"
                            } else {
                                "Scene: ${currentPreset.title} (tap to switch)"
                            },
                            style = MultiScanTextStyles.Micro,
                            color = Color(0xFFE2E8F0),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            ScannerCircleButton(
                onClick = scannerViewModel::toggleFlash,
                testTag = "scanner_flash_button"
            ) {
                Icon(
                    imageVector = if (uiState.flashEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                    contentDescription = if (uiState.flashEnabled) "Flash on" else "Flash off",
                    tint = if (uiState.flashEnabled) Color(0xFFFBBF24) else Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Center Viewfinder Reticle + animated laser beam
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .clickable(enabled = !hasCameraPermission || cameraFailed) {
                        scannerViewModel.cycleSamplePreset()
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = 34.dp.toPx()
                    val stroke = 3.5.dp.toPx()
                    val c = Color.White.copy(alpha = 0.92f)

                    drawLine(c, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                    drawLine(c, Offset(0f, 0f), Offset(0f, corner), stroke, StrokeCap.Round)

                    drawLine(c, Offset(size.width - corner, 0f), Offset(size.width, 0f), stroke, StrokeCap.Round)
                    drawLine(c, Offset(size.width, 0f), Offset(size.width, corner), stroke, StrokeCap.Round)

                    drawLine(c, Offset(0f, size.height), Offset(corner, size.height), stroke, StrokeCap.Round)
                    drawLine(c, Offset(0f, size.height - corner), Offset(0f, size.height), stroke, StrokeCap.Round)

                    drawLine(c, Offset(size.width - corner, size.height), Offset(size.width, size.height), stroke, StrokeCap.Round)
                    drawLine(c, Offset(size.width, size.height - corner), Offset(size.width, size.height), stroke, StrokeCap.Round)

                    // Animated gradient scan beam
                    val y = size.height * beamFraction
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                BrandBlue,
                                BrandViolet,
                                Color.Transparent
                            )
                        ),
                        start = Offset(12.dp.toPx(), y),
                        end = Offset(size.width - 12.dp.toPx(), y),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Align the object inside the frame",
                style = MultiScanTextStyles.BodyMedium,
                color = Color.White.copy(alpha = 0.88f)
            )
        }

        // Bottom Controls Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (captureError != null) {
                ErrorBannerCard(
                    title = "Capture failed",
                    subtitle = captureError!!,
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .clickable { captureError = null }
                        .testTag("scanner_capture_error")
                )
            }

            // Floating AI status pill (ready-to-scan on live camera, sample label only on sample presets)
            val isLiveCamera = hasCameraPermission && !cameraFailed
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xCC0F172A),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLiveCamera) BrandBlue.copy(alpha = 0.25f)
                                else PlantDarkFg.copy(alpha = 0.22f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLiveCamera) Icons.Outlined.AutoAwesome else Icons.Outlined.Check,
                            contentDescription = null,
                            tint = if (isLiveCamera) BrandBlue else PlantDarkFg,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLiveCamera) {
                            "AI Vision Ready · ${uiState.selectedMode.label} mode"
                        } else {
                            "Sample scene: ${currentPreset.title}"
                        },
                        style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.Medium),
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Mode Chips: Auto, Plant, Landmark, Barcode, Text
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScannerMode.entries.forEach { mode ->
                    val selected = uiState.selectedMode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .then(
                                if (selected) {
                                    Modifier.background(Brush.horizontalGradient(listOf(BrandBlue, BrandViolet)))
                                } else {
                                    Modifier
                                        .background(Color(0x991E293B))
                                        .border(1.dp, Color(0xFF334155), RoundedCornerShape(999.dp))
                                }
                            )
                            .clickable { scannerViewModel.selectMode(mode) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("scanner_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.label,
                            style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Dock: Gallery | Capture Shutter | Flip / Scene Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScannerCircleButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    size = 52.dp,
                    testTag = "scanner_gallery_button"
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = "Choose from gallery",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Double-ring gradient shutter button
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(BrandBlue, BrandViolet)))
                            .clickable {
                                captureError = null
                                val capture = imageCapture
                                if (hasCameraPermission && !cameraFailed && capture != null) {
                                    val file = File(
                                        context.cacheDir,
                                        "multiscan_capture_${System.currentTimeMillis()}.jpg"
                                    )
                                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                                    capture.takePicture(
                                        options,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                val savedUri = outputFileResults.savedUri ?: Uri.fromFile(file)
                                                scannerViewModel.preparePreviewFromUri(savedUri.toString())
                                                onMediaReadyForPreview()
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                captureError = exception.localizedMessage
                                                    ?: "Could not capture photo. Try again or pick from gallery."
                                            }
                                        }
                                    )
                                } else {
                                    scannerViewModel.preparePreviewFromCurrentPreset()
                                    onMediaReadyForPreview()
                                }
                            }
                            .testTag("scanner_shutter_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "Capture photo",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap to capture",
                        style = MultiScanTextStyles.Micro,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                ScannerCircleButton(
                    onClick = {
                        if (hasCameraPermission && !cameraFailed) {
                            scannerViewModel.flipCamera()
                        } else {
                            scannerViewModel.cycleSamplePreset()
                        }
                    },
                    size = 52.dp,
                    testTag = "scanner_flip_button"
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Cameraswitch,
                        contentDescription = "Switch camera",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScannerCircleButton(
    onClick: () -> Unit,
    testTag: String,
    size: androidx.compose.ui.unit.Dp = 42.dp,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp.coerceAtLeast(size))
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0x990F172A))
                .border(1.dp, Color(0x55FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
