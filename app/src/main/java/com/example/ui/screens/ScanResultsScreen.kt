package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.RecognizedObject
import com.example.model.ScanRecord
import com.example.model.VerificationStatus
import com.example.ui.components.CircularIconButton
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.ObjectRecognitionCard
import com.example.ui.components.ScanImage
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.SuccessToastBanner
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme

@Composable
fun ScanResultsScreen(
    scan: ScanRecord,
    showSavedToast: Boolean,
    onBack: () -> Unit,
    onObjectClick: (RecognizedObject) -> Unit,
    onSaveAll: () -> Unit,
    onScanAgain: () -> Unit,
    onViewHistory: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .testTag("scan_results_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CircularIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTag = "results_back_button"
                )
                Text(
                    text = "Scan Results",
                    style = MultiScanTextStyles.TitleSmall,
                    color = colors.textPrimary
                )
                CircularIconButton(
                    icon = Icons.Outlined.Share,
                    contentDescription = "Share results",
                    onClick = {
                        val summary = scan.objects.joinToString("\n") {
                            "• ${it.name} (${it.category.singularLabel}, ${it.confidencePercent}% match)"
                        }
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "MultiScan AI Results — ${scan.title}\n$summary"
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share scan results"))
                    },
                    testTag = "results_share_button"
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero image card with bottom gradient caption
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        ScanImage(
                            imageSource = scan.imageSource,
                            contentDescription = scan.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xBB090D16))
                                    )
                                )
                        )
                        Text(
                            text = "${scan.title} · ${scan.dayLabel}, ${scan.timeLabel}",
                            style = MultiScanTextStyles.Caption.copy(
                                color = Color.White
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        )
                    }
                }

                // Count + AI badge line
                item {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = "${scan.objects.size} ${if (scan.objects.size == 1) "object" else "objects"} found",
                            style = MultiScanTextStyles.TitleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val hasWikipediaVerified = scan.objects.any {
                                it.verification?.status == VerificationStatus.VERIFIED_WIKIPEDIA
                            }
                            Text(
                                text = if (hasWikipediaVerified) {
                                    "Reviewed by Gemini AI · Wikipedia cross-checked · ${scan.averageConfidence}% avg match"
                                } else {
                                    "Reviewed by Gemini AI · ${scan.averageConfidence}% average match"
                                },
                                style = MultiScanTextStyles.BodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                items(scan.objects, key = { it.id }) { obj ->
                    ObjectRecognitionCard(
                        item = obj,
                        onClick = { onObjectClick(obj) }
                    )
                }

                item {
                    Text(
                        text = if (scan.isSavedToHistory) {
                            "Results are saved automatically to your history."
                        } else {
                            "Tap Save All to keep these results in your history."
                        },
                        style = MultiScanTextStyles.Caption,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )
                }
            }

            // Bottom dual actions: Save All | Scan Again
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.bgBase,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Save All",
                        onClick = onSaveAll,
                        testTag = "results_save_all_button",
                        modifier = Modifier.weight(1f)
                    )
                    GradientPrimaryButton(
                        text = "Scan Again",
                        onClick = onScanAgain,
                        testTag = "results_scan_again_button",
                        modifier = Modifier.weight(1.25f)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showSavedToast,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 88.dp)
                .widthIn(max = 520.dp)
        ) {
            SuccessToastBanner(
                message = "Scan saved to history",
                actionLabel = "View",
                onActionClick = onViewHistory
            )
        }
    }
}
