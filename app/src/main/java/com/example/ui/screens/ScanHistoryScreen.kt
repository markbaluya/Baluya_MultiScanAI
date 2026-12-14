package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.ui.components.CategoryStyle
import com.example.ui.components.CircularIconButton
import com.example.ui.components.EmptyHistoryView
import com.example.ui.components.FigmaSearchBar
import com.example.ui.components.ScanImage
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme
import com.example.viewmodel.HistoryViewModel

@Composable
fun ScanHistoryScreen(
    historyViewModel: HistoryViewModel,
    onScanClick: (ScanRecord) -> Unit,
    onStartScanning: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val allScans by historyViewModel.allScans.collectAsStateWithLifecycle()
    val filteredScans by historyViewModel.filteredScans.collectAsStateWithLifecycle()
    val searchQuery by historyViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by historyViewModel.selectedCategory.collectAsStateWithLifecycle()
    var showOverflowMenu by remember { mutableStateOf(false) }

    val savedScans = remember(allScans) { allScans.filter { it.isSavedToHistory } }
    val totalObjects = remember(savedScans) { savedScans.sumOf { it.objects.size } }
    val groupedByDay = remember(filteredScans) { filteredScans.groupBy { it.dayLabel } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .testTag("scan_history_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scan History",
                            style = MultiScanTextStyles.TitleLarge,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (savedScans.isEmpty()) {
                                "Your recognition timeline lives here"
                            } else {
                                "${savedScans.size} ${if (savedScans.size == 1) "scan" else "scans"} · $totalObjects objects identified"
                            },
                            style = MultiScanTextStyles.BodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    Box {
                        CircularIconButton(
                            icon = Icons.Outlined.MoreHoriz,
                            contentDescription = "History options",
                            onClick = { showOverflowMenu = true },
                            testTag = "history_options_button"
                        )
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = colors.bgCard
                        ) {
                            if (allScans.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Clear history", color = colors.danger) },
                                    onClick = {
                                        showOverflowMenu = false
                                        historyViewModel.clearAllHistory()
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Restore sample scans", color = colors.primary) },
                                    onClick = {
                                        showOverflowMenu = false
                                        historyViewModel.restoreSampleScans()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Search Bar
            item {
                FigmaSearchBar(
                    query = searchQuery,
                    onQueryChange = historyViewModel::onSearchQueryChange,
                    placeholder = "Search scans or objects...",
                    testTag = "history_search_input"
                )
            }

            // Category Filter Chip Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HistoryFilterChip(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { historyViewModel.selectCategoryFilter(null) },
                        testTag = "history_chip_all"
                    )
                    ScanCategory.entries.forEach { category ->
                        HistoryFilterChip(
                            label = category.pluralLabel,
                            selected = selectedCategory == category,
                            onClick = { historyViewModel.selectCategoryFilter(category) },
                            testTag = "history_chip_${category.name.lowercase()}"
                        )
                    }
                }
            }

            if (filteredScans.isEmpty()) {
                item {
                    EmptyHistoryView(
                        title = if (allScans.isEmpty()) "No scans yet" else "No matching scans",
                        subtitle = if (allScans.isEmpty()) {
                            "Point your camera at plants, landmarks, products, pets, or food to build your timeline."
                        } else {
                            "Try clearing your search filter or scan something new."
                        },
                        ctaLabel = "Start Scanning",
                        onCtaClick = onStartScanning
                    )
                }
            } else {
                groupedByDay.forEach { (dayLabel, dayScans) ->
                    item(key = "day_$dayLabel") {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dayLabel,
                                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "${dayScans.size} ${if (dayScans.size == 1) "scan" else "scans"}",
                                    style = MultiScanTextStyles.Caption,
                                    color = colors.textTertiary
                                )
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = colors.bgCard,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Column {
                                    dayScans.forEachIndexed { index, scan ->
                                        HistoryGroupedRow(
                                            scan = scan,
                                            onClick = { onScanClick(scan) }
                                        )
                                        if (index < dayScans.lastIndex) {
                                            HorizontalDivider(
                                                color = colors.borderSubtle,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Weekly insight summary card matching Figma
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.bgCard,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.successContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                    contentDescription = null,
                                    tint = colors.success,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${savedScans.size} ${if (savedScans.size == 1) "scan" else "scans"} this week",
                                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (savedScans.size >= 4) {
                                        "You're 3 scans ahead of last week"
                                    } else {
                                        "Keep scanning to build your weekly streak"
                                    },
                                    style = MultiScanTextStyles.Caption,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = MultiScanTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (selected) {
                    Modifier.background(Brush.horizontalGradient(listOf(BrandBlue, BrandViolet)))
                } else {
                    Modifier
                        .background(colors.bgCard)
                        .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) Color.White else colors.textSecondary
        )
    }
}

@Composable
private fun HistoryGroupedRow(
    scan: ScanRecord,
    onClick: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val primaryCat = scan.objects.firstOrNull()?.category ?: ScanCategory.PLANT
    val (catFg, _, _) = CategoryStyle(primaryCat)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("history_row_${scan.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScanImage(
            imageSource = scan.imageSource,
            contentDescription = scan.title,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = scan.title,
                style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(catFg)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${primaryCat.singularLabel} · ${scan.timeLabel}",
                    style = MultiScanTextStyles.Caption,
                    color = colors.textSecondary
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.bgSubtle,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Text(
                text = "${scan.objects.size}",
                style = MultiScanTextStyles.Micro.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = "Open ${scan.title}",
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}
