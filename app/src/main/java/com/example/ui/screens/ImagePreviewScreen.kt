package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ImageSource
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.ScanImage
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme
import com.example.viewmodel.ScannerViewModel

@Composable
fun ImagePreviewScreen(
    scannerViewModel: ScannerViewModel,
    onRetake: () -> Unit,
    onAnalyze: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val uiState by scannerViewModel.uiState.collectAsStateWithLifecycle()
    var cropZoomed by remember { mutableStateOf(false) }

    BackHandler(onBack = onRetake)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
            .testTag("image_preview_screen")
    ) {
        // Captured photo top area
        ScanImage(
            imageSource = uiState.previewImage,
            contentDescription = "Captured photo preview",
            contentScale = if (cropZoomed) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .height(460.dp)
                .align(Alignment.TopCenter)
        )

        // Top overlay buttons (X and Crop)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onRetake,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("preview_close_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA0F172A))
                        .border(1.dp, Color(0x55FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Discard photo",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = { cropZoomed = !cropZoomed },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("preview_crop_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (cropZoomed) colors.primary else Color(0xAA0F172A))
                        .border(1.dp, Color(0x55FFFFFF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Crop,
                        contentDescription = "Toggle crop framing",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Bottom rounded sheet
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = colors.bgCard,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.border)
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Use this photo?",
                    style = MultiScanTextStyles.TitleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))

                val previewObjects = if (uiState.activePresetId != null) uiState.previewObjects else emptyList()
                Text(
                    text = when {
                        uiState.previewHasError -> "Could not load this image"
                        uiState.activePresetId == null -> "Ready for Gemini Vision analysis"
                        previewObjects.isEmpty() -> "Ready to analyze this image"
                        previewObjects.size == 1 -> "Sample preview: 1 object"
                        else -> "Sample preview: ${previewObjects.size} objects"
                    },
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary
                )

                if (uiState.previewHasError) {
                    Spacer(modifier = Modifier.height(14.dp))
                    ErrorBannerCard(
                        title = "Image unavailable",
                        subtitle = "Please retake the photo or pick another image from your gallery."
                    )
                } else {
                    if (previewObjects.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            previewObjects.take(3).forEach { obj ->
                                PreviewCropThumb(obj.imageSource, obj.name)
                            }
                            if (previewObjects.size > 3) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.bgSubtle)
                                        .border(1.dp, colors.border, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+${previewObjects.size - 3}",
                                        style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Quality banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.successContainer,
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.success,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Good lighting and focus — ideal for analysis",
                                style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.Medium),
                                color = colors.success
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Objects outside the frame won't be recognized.",
                    style = MultiScanTextStyles.Caption,
                    color = colors.textTertiary
                )

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Retake",
                        onClick = onRetake,
                        testTag = "preview_retake_button",
                        modifier = Modifier.weight(1f)
                    )
                    GradientPrimaryButton(
                        text = "Analyze",
                        leadingIcon = Icons.Outlined.AutoAwesome,
                        enabled = !uiState.previewHasError,
                        onClick = onAnalyze,
                        testTag = "preview_analyze_button",
                        modifier = Modifier.weight(1.35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewCropThumb(
    imageSource: ImageSource,
    description: String
) {
    val colors = MultiScanTheme.colors
    ScanImage(
        imageSource = imageSource,
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
    )
}
