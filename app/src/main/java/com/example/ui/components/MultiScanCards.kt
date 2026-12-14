package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.IdentificationCertainty
import com.example.model.ImageSource
import com.example.model.RecognizedObject
import com.example.model.ReferenceVerification
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.model.VerificationStatus
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme

@Composable
fun ScanImage(
    imageSource: ImageSource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    when (imageSource) {
        is ImageSource.DrawableRes -> {
            Image(
                painter = painterResource(id = imageSource.resId),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        is ImageSource.UriString -> {
            AsyncImage(
                model = imageSource.uri,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}

@Composable
fun AppBrandLogo(
    size: Dp = 76.dp,
    cornerRadius: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val gradient = Brush.linearGradient(listOf(BrandBlue, BrandViolet))
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(gradient),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.54f)) {
            val w = this.size.width
            val h = this.size.height
            val stroke = Stroke(width = size.toPx() * 0.045f, cap = StrokeCap.Round)
            val corner = w * 0.24f

            // Top-left reticle bracket
            drawLine(Color.White, Offset(0f, corner), Offset(0f, w * 0.06f), stroke.width, StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 180f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(0f, 0f),
                size = Size(corner * 1.1f, corner * 1.1f),
                style = stroke
            )
            drawLine(Color.White, Offset(corner * 0.55f, 0f), Offset(corner, 0f), stroke.width, StrokeCap.Round)

            // Top-right reticle bracket
            drawLine(Color.White, Offset(w - corner, 0f), Offset(w - corner * 0.55f, 0f), stroke.width, StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 270f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(w - corner * 1.1f, 0f),
                size = Size(corner * 1.1f, corner * 1.1f),
                style = stroke
            )
            drawLine(Color.White, Offset(w, corner * 0.55f), Offset(w, corner), stroke.width, StrokeCap.Round)

            // Bottom-left reticle bracket
            drawLine(Color.White, Offset(0f, h - corner), Offset(0f, h - corner * 0.55f), stroke.width, StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 90f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(0f, h - corner * 1.1f),
                size = Size(corner * 1.1f, corner * 1.1f),
                style = stroke
            )
            drawLine(Color.White, Offset(corner * 0.55f, h), Offset(corner, h), stroke.width, StrokeCap.Round)

            // Bottom-right reticle bracket
            drawLine(Color.White, Offset(w - corner, h), Offset(w - corner * 0.55f, h), stroke.width, StrokeCap.Round)
            drawArc(
                color = Color.White,
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(w - corner * 1.1f, h - corner * 1.1f),
                size = Size(corner * 1.1f, corner * 1.1f),
                style = stroke
            )
            drawLine(Color.White, Offset(w, h - corner), Offset(w, h - corner * 0.55f), stroke.width, StrokeCap.Round)

            // Inner lens ring + dot
            drawCircle(
                color = Color.White,
                radius = w * 0.22f,
                center = center,
                style = stroke
            )
            drawCircle(
                color = Color.White,
                radius = w * 0.08f,
                center = center
            )
        }
    }
}

@Composable
fun ErrorBannerCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.dangerContainer,
        border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "Error",
                tint = colors.danger,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.danger
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MultiScanTextStyles.Caption,
                    color = colors.danger.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
fun SuccessToastBanner(
    message: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("success_toast_banner"),
        shape = RoundedCornerShape(16.dp),
        color = colors.bgCard,
        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.success.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = colors.success,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MultiScanTextStyles.BodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = actionLabel,
                style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("toast_view_action")
            )
        }
    }
}

@Composable
fun CategoryStyle(category: ScanCategory): Triple<Color, Color, ImageVector> {
    val colors = MultiScanTheme.colors
    return when (category) {
        ScanCategory.PLANT -> Triple(colors.plantFg, colors.plantBg, Icons.Outlined.Eco)
        ScanCategory.LANDMARK -> Triple(colors.landmarkFg, colors.landmarkBg, Icons.Outlined.LocationCity)
        ScanCategory.PRODUCT -> Triple(colors.productFg, colors.productBg, Icons.Outlined.Inventory2)
        ScanCategory.ANIMAL -> Triple(colors.animalFg, colors.animalBg, Icons.Outlined.Pets)
        ScanCategory.FOOD -> Triple(colors.foodFg, colors.foodBg, Icons.Outlined.Restaurant)
    }
}

@Composable
fun CategoryTileCard(
    category: ScanCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    val (fg, bg, icon) = CategoryStyle(category)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("category_tile_${category.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = colors.bgCard,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = category.pluralLabel,
                    tint = fg,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = category.pluralLabel,
                style = MultiScanTextStyles.Micro.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CategoryDotBadge(
    category: ScanCategory,
    modifier: Modifier = Modifier
) {
    val (fg, bg, _) = CategoryStyle(category)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = category.singularLabel,
                style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
fun ConfidencePill(
    confidencePercent: Int,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = colors.successContainer,
        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = colors.success,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$confidencePercent% match",
                style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.success
            )
        }
    }
}

@Composable
fun CertaintyPill(
    certainty: IdentificationCertainty,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    val (fg, bg, icon) = when (certainty) {
        IdentificationCertainty.HIGH -> Triple(
            colors.success,
            colors.successContainer,
            Icons.Outlined.Check
        )
        IdentificationCertainty.MEDIUM -> Triple(
            colors.warning,
            colors.warning.copy(alpha = 0.14f),
            Icons.AutoMirrored.Outlined.HelpOutline
        )
        IdentificationCertainty.UNCERTAIN -> Triple(
            colors.warning,
            colors.warning.copy(alpha = 0.18f),
            Icons.Outlined.ErrorOutline
        )
    }
    Surface(
        modifier = modifier.testTag("certainty_pill_${certainty.name.lowercase()}"),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.34f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = certainty.label,
                style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
fun VerificationSourcePill(
    verification: ReferenceVerification,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    val isWikipedia = verification.status == VerificationStatus.VERIFIED_WIKIPEDIA
    val fg = if (isWikipedia) colors.success else colors.accent
    val bg = if (isWikipedia) colors.successContainer else colors.infoBannerBg
    val icon = if (isWikipedia) Icons.Outlined.Verified else Icons.Outlined.AutoAwesome
    Surface(
        modifier = modifier.testTag("verification_pill_${verification.status.name.lowercase()}"),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = verification.status.label,
                style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
fun UncertaintyExplanationBanner(
    reason: String,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("uncertainty_explanation_banner"),
        shape = RoundedCornerShape(14.dp),
        color = colors.warning.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
                contentDescription = "Uncertain identification notice",
                tint = colors.warning,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Uncertain Identification · Why it's inconclusive",
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.warning
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = reason,
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun RecentScanCard(
    scan: ScanRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("recent_scan_card_${scan.id}"),
        shape = RoundedCornerShape(18.dp),
        color = colors.bgCard,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column {
            ScanImage(
                imageSource = scan.imageSource,
                contentDescription = scan.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = scan.title,
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${scan.objectCountLabel} · ${scan.dayLabel}",
                    style = MultiScanTextStyles.Caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ObjectRecognitionCard(
    item: RecognizedObject,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    val (fg, _, _) = CategoryStyle(item.category)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("recognition_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        color = colors.bgCard,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScanImage(
                imageSource = item.imageSource,
                contentDescription = item.name,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MultiScanTextStyles.CardTitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(fg)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.category.singularLabel,
                        style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.Medium),
                        color = fg
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${item.confidencePercent}% match",
                        style = MultiScanTextStyles.Caption,
                        color = colors.textSecondary
                    )
                    if (item.category == ScanCategory.LANDMARK || item.certainty != IdentificationCertainty.HIGH) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "· ${item.certainty.label}",
                            style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (item.certainty == IdentificationCertainty.HIGH) colors.success else colors.warning,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (item.category == ScanCategory.LANDMARK) {
                    item.verification?.let { verification ->
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = verification.status.label,
                            style = MultiScanTextStyles.Micro.copy(fontWeight = FontWeight.Medium),
                            color = if (verification.status == VerificationStatus.VERIFIED_WIKIPEDIA) {
                                colors.success
                            } else {
                                colors.textTertiary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!item.uncertaintyReason.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Missing clues: ${item.uncertaintyReason}",
                            style = MultiScanTextStyles.Micro,
                            color = colors.warning,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = "Open ${item.name} details",
                tint = colors.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun UserAvatar(
    initials: String,
    photoUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val gradient = Brush.linearGradient(listOf(BrandBlue, BrandViolet))
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(gradient)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUri.isNullOrBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = "User avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = if (size >= 56.dp) MultiScanTextStyles.TitleMedium else MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun SparkleTipBanner(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.infoBannerBg,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
fun EmptyHistoryView(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.bgCard)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.QrCodeScanner,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            style = MultiScanTextStyles.TitleMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MultiScanTextStyles.BodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        GradientPrimaryButton(
            text = ctaLabel,
            onClick = onCtaClick,
            testTag = "empty_start_scanning_button",
            modifier = Modifier.fillMaxWidth(0.75f)
        )
    }
}
