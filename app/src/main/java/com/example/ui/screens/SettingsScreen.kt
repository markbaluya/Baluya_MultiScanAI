package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSettings
import com.example.model.ScanCategory
import com.example.model.ThemeMode
import com.example.ui.components.CircularIconButton
import com.example.ui.components.DefaultCategoryPickerDialog
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    isSystemDark: Boolean,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onHighAccuracyChange: (Boolean) -> Unit,
    onDefaultCategoryChange: (ScanCategory?) -> Unit,
    onPushNotificationsChange: (Boolean) -> Unit,
    onWeeklyInsightChange: (Boolean) -> Unit,
    onClearCache: () -> Unit
) {
    val colors = MultiScanTheme.colors
    var showCategoryDialog by remember { mutableStateOf(false) }
    var cacheNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(cacheNotice) {
        if (cacheNotice != null) {
            delay(2600L)
            cacheNotice = null
        }
    }

    val effectiveDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemDark
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("settings_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top bar matching Figma PDF3 (centered "Settings" + large heading below)
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularIconButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack,
                            testTag = "settings_back_button"
                        )
                        Text(
                            text = "Settings",
                            style = MultiScanTextStyles.TitleSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Settings",
                        style = MultiScanTextStyles.DisplayTitle,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Manage how MultiScan AI scans, looks and stores data.",
                        style = MultiScanTextStyles.BodyMedium,
                        color = colors.textSecondary
                    )
                }
            }

            // APPEARANCE
            item {
                Column {
                    SettingsSectionHeader("APPEARANCE")
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.bgCard,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Light / Dark segmented pills matching Figma PDF3
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.bgSubtle)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ThemeSegmentPill(
                                    label = "Light",
                                    icon = Icons.Outlined.LightMode,
                                    selected = !effectiveDark && settings.themeMode != ThemeMode.SYSTEM,
                                    onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                                    testTag = "theme_light_button",
                                    modifier = Modifier.weight(1f)
                                )
                                ThemeSegmentPill(
                                    label = "Dark",
                                    icon = Icons.Outlined.DarkMode,
                                    selected = effectiveDark && settings.themeMode != ThemeMode.SYSTEM,
                                    onClick = { onThemeModeChange(ThemeMode.DARK) },
                                    testTag = "theme_dark_button",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = colors.borderSubtle)
                            Spacer(modifier = Modifier.height(6.dp))

                            SettingsSwitchRow(
                                icon = Icons.Outlined.DesktopWindows,
                                title = "Use device theme",
                                checked = settings.themeMode == ThemeMode.SYSTEM,
                                onCheckedChange = { useDevice ->
                                    onThemeModeChange(
                                        if (useDevice) ThemeMode.SYSTEM
                                        else if (isSystemDark) ThemeMode.DARK
                                        else ThemeMode.LIGHT
                                    )
                                },
                                testTag = "switch_use_device_theme"
                            )
                        }
                    }
                }
            }

            // SCANNING
            item {
                Column {
                    SettingsSectionHeader("SCANNING")
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.bgCard,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Save,
                                title = "Auto-save scans to history",
                                checked = settings.autoSaveScans,
                                onCheckedChange = onAutoSaveChange,
                                testTag = "switch_auto_save"
                            )
                            HorizontalDivider(color = colors.borderSubtle)
                            SettingsSwitchRow(
                                icon = Icons.Outlined.CenterFocusStrong,
                                title = "High accuracy mode",
                                checked = settings.highAccuracyMode,
                                onCheckedChange = onHighAccuracyChange,
                                testTag = "switch_high_accuracy"
                            )
                            HorizontalDivider(color = colors.borderSubtle)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCategoryDialog = true }
                                    .padding(vertical = 14.dp)
                                    .testTag("settings_default_category_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Default category",
                                    style = MultiScanTextStyles.BodyLarge,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = settings.defaultCategory?.pluralLabel ?: "Auto detect",
                                    style = MultiScanTextStyles.BodyMedium,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // NOTIFICATIONS
            item {
                Column {
                    SettingsSectionHeader("NOTIFICATIONS")
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.bgCard,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                            SettingsSwitchRow(
                                icon = Icons.Outlined.Notifications,
                                title = "Push notifications",
                                checked = settings.pushNotifications,
                                onCheckedChange = onPushNotificationsChange,
                                testTag = "switch_push_notifications"
                            )
                            HorizontalDivider(color = colors.borderSubtle)
                            SettingsSwitchRow(
                                icon = Icons.Outlined.BarChart,
                                title = "Weekly insight summary",
                                checked = settings.weeklyInsightSummary,
                                onCheckedChange = onWeeklyInsightChange,
                                testTag = "switch_weekly_summary"
                            )
                        }
                    }
                }
            }

            // Clear Cache row
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            val previous = settings.cacheSizeMb
                            onClearCache()
                            cacheNotice = if (previous > 0.01) {
                                String.format(Locale.US, "Cleared %.1f MB of cached images", previous)
                            } else {
                                "Cache is already clear"
                            }
                        }
                        .testTag("settings_clear_cache_button"),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.bgCard,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Clear cache",
                            style = MultiScanTextStyles.BodyLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (settings.cacheSizeMb <= 0.01) {
                                "0.0 MB"
                            } else {
                                String.format(Locale.US, "%.1f MB", settings.cacheSizeMb)
                            },
                            style = MultiScanTextStyles.BodyMedium,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (cacheNotice != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.successContainer,
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                text = cacheNotice!!,
                                style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.success
                            )
                        }
                    }
                }
            }

            // Version footer
            item {
                Text(
                    text = "MultiScan AI · v1.0.0 · Build 104",
                    style = MultiScanTextStyles.Caption,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
        }
    }

    if (showCategoryDialog) {
        DefaultCategoryPickerDialog(
            selectedCategory = settings.defaultCategory,
            onSelect = { category ->
                onDefaultCategoryChange(category)
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val colors = MultiScanTheme.colors
    Text(
        text = title,
        style = MultiScanTextStyles.Micro.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        ),
        color = colors.textTertiary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun ThemeSegmentPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    val activeBg = if (colors.isDark) colors.bgElevated else colors.bgCard
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) activeBg else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, colors.border, RoundedCornerShape(11.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.primary else colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) colors.textPrimary else colors.textSecondary
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = MultiScanTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MultiScanTextStyles.BodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.bgSubtle,
                uncheckedBorderColor = colors.border
            )
        )
    }
}
