package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.IdentificationCertainty
import com.example.model.ObjectFactBlock
import com.example.model.RecognizedObject
import com.example.model.ScanCategory
import com.example.model.VerificationStatus
import com.example.ui.components.CategoryDotBadge
import com.example.ui.components.CertaintyPill
import com.example.ui.components.ConfidencePill
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.ScanImage
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.components.SparkleTipBanner
import com.example.ui.components.SuccessToastBanner
import com.example.ui.components.UncertaintyExplanationBanner
import com.example.ui.components.VerificationSourcePill
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ObjectDetailsScreen(
    recognizedObject: RecognizedObject,
    showSavedToast: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onScanAnother: () -> Unit,
    onSaveToHistory: () -> Unit,
    onViewHistory: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val context = LocalContext.current
    val landmarkDetails = recognizedObject.landmarkDetails
    val verification = recognizedObject.verification

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .testTag("object_details_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                // Hero Image
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp)
                ) {
                    ScanImage(
                        imageSource = recognizedObject.imageSource,
                        contentDescription = recognizedObject.name,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x66090D16), Color.Transparent, Color(0x44090D16))
                                )
                            )
                    )

                    // Floating top overlay controls
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroOverlayCircleButton(
                            onClick = onBack,
                            testTag = "details_back_button"
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            HeroOverlayCircleButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${recognizedObject.name} (${recognizedObject.category.singularLabel} · ${recognizedObject.confidencePercent}% match · ${recognizedObject.certainty.label})\n${recognizedObject.aboutText}"
                                        )
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share ${recognizedObject.name}")
                                    )
                                },
                                testTag = "details_share_button"
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Share object",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            HeroOverlayCircleButton(
                                onClick = onToggleBookmark,
                                testTag = "details_bookmark_button"
                            ) {
                                Icon(
                                    imageVector = if (recognizedObject.isBookmarked) {
                                        Icons.Filled.Bookmark
                                    } else {
                                        Icons.Outlined.BookmarkBorder
                                    },
                                    contentDescription = "Bookmark object",
                                    tint = if (recognizedObject.isBookmarked) Color(0xFFFBBF24) else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Overlapping rounded sheet content
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 276.dp),
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    color = colors.bgBase
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.border)
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CategoryDotBadge(category = recognizedObject.category)
                            ConfidencePill(confidencePercent = recognizedObject.confidencePercent)
                            if (recognizedObject.category == ScanCategory.LANDMARK || recognizedObject.certainty != IdentificationCertainty.HIGH) {
                                CertaintyPill(certainty = recognizedObject.certainty)
                            }
                            if (verification != null) {
                                VerificationSourcePill(verification = verification)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = recognizedObject.name,
                            style = MultiScanTextStyles.DisplayTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = recognizedObject.subtitle,
                            style = MultiScanTextStyles.BodyMedium,
                            color = colors.textSecondary
                        )

                        val showUncertaintyBanner =
                            recognizedObject.certainty == IdentificationCertainty.UNCERTAIN ||
                                (recognizedObject.certainty == IdentificationCertainty.MEDIUM &&
                                    !recognizedObject.uncertaintyReason.isNullOrBlank())
                        if (showUncertaintyBanner) {
                            Spacer(modifier = Modifier.height(16.dp))
                            UncertaintyExplanationBanner(
                                reason = recognizedObject.uncertaintyReason
                                    ?: "Visual details in this image are insufficient to confirm an exact landmark match."
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = if (landmarkDetails != null) "Historical Background" else "About",
                            style = MultiScanTextStyles.CardTitle,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = landmarkDetails?.historicalBackground?.takeIf { it.isNotBlank() }
                                ?: recognizedObject.aboutText,
                            style = MultiScanTextStyles.BodyMedium,
                            color = colors.textSecondary
                        )

                        if (landmarkDetails != null && landmarkDetails.culturalSignificance.isNotBlank()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = "Cultural Significance",
                                style = MultiScanTextStyles.CardTitle,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = landmarkDetails.culturalSignificance,
                                style = MultiScanTextStyles.BodyMedium,
                                color = colors.textSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        when (val block = recognizedObject.factBlock) {
                            is ObjectFactBlock.FactGrid -> {
                                Text(
                                    text = block.sectionTitle,
                                    style = MultiScanTextStyles.CardTitle,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                val rows = block.items.chunked(2)
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    rows.forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { fact ->
                                                Surface(
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = colors.bgCard,
                                                    border = BorderStroke(1.dp, colors.border)
                                                ) {
                                                    Column(modifier = Modifier.padding(14.dp)) {
                                                        Text(
                                                            text = fact.label,
                                                            style = MultiScanTextStyles.Caption,
                                                            color = colors.textTertiary
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = fact.value,
                                                            style = MultiScanTextStyles.LabelMedium.copy(
                                                                fontWeight = FontWeight.SemiBold
                                                            ),
                                                            color = colors.textPrimary
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            is ObjectFactBlock.NutritionTable -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = block.sectionTitle,
                                        style = MultiScanTextStyles.CardTitle,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = block.servingNote,
                                        style = MultiScanTextStyles.Caption,
                                        color = colors.textTertiary
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.bgCard,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Column {
                                        block.rows.forEachIndexed { index, row ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = row.label,
                                                    style = MultiScanTextStyles.BodyMedium,
                                                    color = colors.textSecondary
                                                )
                                                Text(
                                                    text = row.value,
                                                    style = MultiScanTextStyles.LabelMedium.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = colors.textPrimary
                                                )
                                            }
                                            if (index < block.rows.lastIndex) {
                                                HorizontalDivider(color = colors.borderSubtle)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        if (landmarkDetails != null && landmarkDetails.interestingFacts.size > 1) {
                            Text(
                                text = "Interesting Facts",
                                style = MultiScanTextStyles.CardTitle,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                landmarkDetails.interestingFacts.forEach { fact ->
                                    SparkleTipBanner(text = fact)
                                }
                            }
                        } else {
                            SparkleTipBanner(text = recognizedObject.tipText)
                        }

                        if (recognizedObject.category == ScanCategory.LANDMARK || verification != null) {
                            Spacer(modifier = Modifier.height(18.dp))
                            LandmarkSourceVerificationCard(
                                verification = verification,
                                onOpenUrl = { url ->
                                    runCatching {
                                        val parsed = Uri.parse(url.trim())
                                        if (parsed.scheme.equals("https", ignoreCase = true) &&
                                            !parsed.host.isNullOrBlank()
                                        ) {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
                                        }
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }
            }

            // Bottom action bar: Scan Another | Save to History
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.bgBase,
                border = BorderStroke(1.dp, colors.borderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Scan Another",
                        onClick = onScanAnother,
                        testTag = "details_scan_another_button",
                        modifier = Modifier.weight(1f)
                    )
                    GradientPrimaryButton(
                        text = "Save to History",
                        onClick = onSaveToHistory,
                        testTag = "details_save_history_button",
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
                .offset(y = (-86).dp)
                .padding(horizontal = 20.dp)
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

@Composable
private fun LandmarkSourceVerificationCard(
    verification: com.example.model.ReferenceVerification?,
    onOpenUrl: (String) -> Unit
) {
    val colors = MultiScanTheme.colors
    val isWikipediaVerified = verification?.status == VerificationStatus.VERIFIED_WIKIPEDIA
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("landmark_verification_card"),
        shape = RoundedCornerShape(16.dp),
        color = colors.bgCard,
        border = BorderStroke(
            1.dp,
            if (isWikipediaVerified) colors.success.copy(alpha = 0.36f) else colors.border
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isWikipediaVerified) {
                        Icons.Outlined.Verified
                    } else {
                        Icons.Outlined.AutoAwesome
                    },
                    contentDescription = null,
                    tint = if (isWikipediaVerified) colors.success else colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isWikipediaVerified) {
                        "AI Identification + Wikipedia Reference"
                    } else {
                        "AI-Generated Identification"
                    },
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = verification?.note
                    ?: "Identified visually by Gemini Vision. Recognition depends on visible architectural and geographic cues and may not cover every landmark.",
                style = MultiScanTextStyles.Caption,
                color = colors.textSecondary
            )
            if (isWikipediaVerified && !verification.summarySnippet.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Wikipedia (${verification.matchedTitle.orEmpty()}): ${verification.summarySnippet}",
                    style = MultiScanTextStyles.Caption,
                    color = colors.textSecondary
                )
            }
            val articleUrl = verification?.referenceUrl
            if (isWikipediaVerified && !articleUrl.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onOpenUrl(articleUrl) }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("open_wikipedia_reference_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "View Wikipedia Article",
                        style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = "Open Wikipedia article",
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroOverlayCircleButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xAA0F172A))
                .border(1.dp, Color(0x55FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
    }
}
