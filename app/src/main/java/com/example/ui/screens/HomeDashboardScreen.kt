package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.model.UserProfile
import com.example.ui.components.CategoryTileCard
import com.example.ui.components.CircularIconButton
import com.example.ui.components.FigmaSearchBar
import com.example.ui.components.RecentScanCard
import com.example.ui.components.SparkleTipBanner
import com.example.ui.components.UserAvatar
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme

@Composable
fun HomeDashboardScreen(
    userProfile: UserProfile,
    recentScans: List<ScanRecord>,
    onStartScanning: () -> Unit,
    onOpenSearchHistory: (ScanCategory?) -> Unit,
    onOpenScanResult: (ScanRecord) -> Unit,
    onOpenProfile: () -> Unit
) {
    val colors = MultiScanTheme.colors
    var showNotificationsDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .testTag("home_dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header row: Good morning / Name + Bell + Avatar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Good morning",
                            style = MultiScanTextStyles.BodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = userProfile.displayNameOrFallback,
                            style = MultiScanTextStyles.TitleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    CircularIconButton(
                        icon = Icons.Outlined.Notifications,
                        contentDescription = "Notifications",
                        onClick = { showNotificationsDialog = true },
                        testTag = "home_notifications_button"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    UserAvatar(
                        initials = userProfile.initials,
                        photoUri = userProfile.photoUri,
                        size = 42.dp,
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("home_avatar_button")
                    )
                }
            }

            // Search bar (navigates to History with search/filter ready)
            item {
                FigmaSearchBar(
                    query = "",
                    onQueryChange = {},
                    placeholder = "Search scans, objects...",
                    readOnlyOnClick = { onOpenSearchHistory(null) },
                    onFilterClick = { onOpenSearchHistory(null) },
                    testTag = "home_search_bar"
                )
            }

            // Hero Gradient Scanner Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(BrandBlue, BrandViolet)))
                        .clickable(onClick = onStartScanning)
                        .padding(20.dp)
                        .testTag("home_hero_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MULTI-CATEGORY AI",
                                style = MultiScanTextStyles.Micro.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.4.sp
                                ),
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "One photo.\nEverything identified.",
                                style = MultiScanTextStyles.TitleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onStartScanning)
                                    .testTag("home_start_scanning_button"),
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Start Scanning",
                                        style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = BrandBlue
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            // What Can You Discover?
            item {
                Column {
                    SectionHeaderRow(
                        title = "What Can You Discover?",
                        actionLabel = "View All",
                        onActionClick = { onOpenSearchHistory(null) },
                        actionTag = "home_categories_view_all"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScanCategory.entries.forEach { category ->
                            CategoryTileCard(
                                category = category,
                                onClick = { onOpenSearchHistory(category) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Recent Scans
            item {
                Column {
                    SectionHeaderRow(
                        title = "Recent Scans",
                        actionLabel = "View All",
                        onActionClick = { onOpenSearchHistory(null) },
                        actionTag = "home_recent_view_all"
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val featuredScans = recentScans.take(2)
                    if (featuredScans.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.bgCard,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Text(
                                text = "Tap Start Scanning above to identify your first scene.",
                                style = MultiScanTextStyles.BodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            featuredScans.forEach { scan ->
                                RecentScanCard(
                                    scan = scan,
                                    onClick = { onOpenScanResult(scan) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (featuredScans.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Tip banner
            item {
                SparkleTipBanner(
                    text = "Tip: natural light gives the most accurate results."
                )
            }
        }
    }

    if (showNotificationsDialog) {
        val latest = recentScans.firstOrNull()
        val totalObjects = recentScans.sumOf { it.objects.size }
        val activityMessage = if (latest != null) {
            "• ${latest.title} (${latest.objectCountLabel}) saved ${latest.dayLabel.lowercase()} at ${latest.timeLabel}.\n• Saved library: ${recentScans.size} ${if (recentScans.size == 1) "scan" else "scans"} ($totalObjects objects identified)."
        } else {
            "• No saved scans yet. Tap Start Scanning to capture your first discovery."
        }
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = colors.bgCard,
            title = {
                Text("Recent Activity", color = colors.textPrimary, style = MultiScanTextStyles.TitleSmall)
            },
            text = {
                Text(
                    activityMessage,
                    color = colors.textSecondary,
                    style = MultiScanTextStyles.BodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("Close", color = colors.primary)
                }
            }
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    actionTag: String
) {
    val colors = MultiScanTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MultiScanTextStyles.TitleSmall,
            color = colors.textPrimary
        )
        Text(
            text = actionLabel,
            style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primary,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onActionClick)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag(actionTag)
        )
    }
}
