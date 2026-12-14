package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.ScanImage
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.PlantDarkFg
import com.example.viewmodel.ScannerViewModel
import kotlin.math.roundToInt

@Composable
fun AiAnalyzingScreen(
    scannerViewModel: ScannerViewModel,
    onCancel: () -> Unit,
    onRetry: () -> Unit = {}
) {
    val uiState by scannerViewModel.uiState.collectAsStateWithLifecycle()
    val animatedProgress by animateFloatAsState(
        targetValue = uiState.analysisProgress,
        animationSpec = tween(durationMillis = 320),
        label = "analysis_progress"
    )
    val percent = (animatedProgress * 100).roundToInt().coerceIn(0, 100)

    BackHandler {
        scannerViewModel.cancelAnalysis()
        onCancel()
    }

    val spin = rememberInfiniteTransition(label = "radar_spin")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
        label = "angle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1120))
            .testTag("ai_analyzing_screen")
    ) {
        ScanImage(
            imageSource = uiState.previewImage,
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE00B1120))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .widthIn(max = 500.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Animated radar reticle circle
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(angle)
                ) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                BrandBlue,
                                BrandViolet
                            )
                        ),
                        startAngle = 0f,
                        sweepAngle = 290f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF172033)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))
            val errorMessage = uiState.analysisError
            if (errorMessage != null) {
                Text(
                    text = "Unable to analyze image",
                    style = MultiScanTextStyles.TitleLarge,
                    color = Color(0xFFF8FAFC),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                ErrorBannerCard(
                    title = "Gemini Vision Error",
                    subtitle = errorMessage,
                    modifier = Modifier.testTag("ai_analyzing_error_banner")
                )
                Spacer(modifier = Modifier.height(22.dp))
                GradientPrimaryButton(
                    text = "Retry",
                    onClick = onRetry,
                    testTag = "ai_analyzing_retry_button",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                SecondaryOutlineButton(
                    text = "Back to Preview",
                    onClick = {
                        scannerViewModel.cancelAnalysis()
                        onCancel()
                    },
                    testTag = "ai_analyzing_back_button",
                    containerColor = Color(0xFF172033),
                    contentColor = Color(0xFFF8FAFC),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Analyzing image",
                    style = MultiScanTextStyles.TitleLarge,
                    color = Color(0xFFF8FAFC),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Detecting objects and reading details...",
                    style = MultiScanTextStyles.BodyMedium,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // 3-step live checklist card
                val step1Done = animatedProgress >= 0.3f
                val step2Done = animatedProgress >= 0.6f
                val step3Done = animatedProgress >= 0.92f
                val categorySummary = uiState.activeResultScan?.categorySummary ?: "Identifying classes"
                val objCountText = uiState.activeResultScan?.objects?.size?.let { "$it found" } ?: "Detected"

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xCC162033),
                    border = BorderStroke(1.dp, Color(0xFF28354E))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AnalysisStepRow(
                            title = "Detecting objects",
                            subtitle = if (step1Done) objCountText else "Scanning regions...",
                            done = step1Done
                        )
                        AnalysisStepRow(
                            title = "Identifying categories",
                            subtitle = if (step2Done) categorySummary else "Matching classes...",
                            done = step2Done
                        )
                        AnalysisStepRow(
                            title = "Generating insights",
                            subtitle = if (step3Done) "Ready" else "In progress",
                            done = step3Done
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF1E293B))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceIn(0.05f, 1f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(listOf(BrandBlue, BrandViolet)))
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "$percent% complete",
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(0xFFF8FAFC)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Powered by Firebase AI Logic",
                    style = MultiScanTextStyles.Caption,
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}

@Composable
private fun AnalysisStepRow(
    title: String,
    subtitle: String,
    done: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (done) PlantDarkFg.copy(alpha = 0.2f) else BrandBlue.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = PlantDarkFg,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(BrandBlue)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MultiScanTextStyles.BodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Color(0xFFF8FAFC),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = subtitle,
            style = MultiScanTextStyles.Caption,
            color = if (done) PlantDarkFg else Color(0xFF94A3B8)
        )
    }
}
