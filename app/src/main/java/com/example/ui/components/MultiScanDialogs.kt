package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.ScanCategory
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme

@Composable
fun SignOutConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirmSignOut: () -> Unit
) {
    val colors = MultiScanTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sign_out_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colors.bgCard,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.dangerContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Sign out of MultiScan AI?",
                    style = MultiScanTextStyles.TitleSmall,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your scan history and saved items will stay on your account for when you return.",
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Cancel",
                        onClick = onDismiss,
                        testTag = "sign_out_cancel_button",
                        height = 48.dp,
                        modifier = Modifier.weight(1f)
                    )
                    SolidDangerButton(
                        text = "Sign Out",
                        onClick = onConfirmSignOut,
                        testTag = "sign_out_confirm_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun DeleteAccountConfirmationDialog(
    requiresPassword: Boolean,
    isDeleting: Boolean,
    errorText: String?,
    onDismiss: () -> Unit,
    onConfirmWithPassword: (String) -> Unit,
    onConfirmWithGoogle: () -> Unit
) {
    val colors = MultiScanTheme.colors
    var password by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = {
            if (!isDeleting) onDismiss()
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("delete_account_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colors.bgCard,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.dangerContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Delete MultiScan account?",
                    style = MultiScanTextStyles.TitleSmall,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (requiresPassword) {
                        "This permanently deletes your Firebase account, profile document, and cloud scan backups. Enter your current password to confirm."
                    } else {
                        "This permanently deletes your Firebase account, profile document, and cloud scan backups. You'll confirm using your Google account."
                    },
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )

                if (requiresPassword) {
                    Spacer(modifier = Modifier.height(16.dp))
                    FigmaPasswordField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Current password",
                        placeholder = "Enter your password",
                        leadingIcon = Icons.Outlined.Lock,
                        enabled = !isDeleting,
                        onImeAction = { onConfirmWithPassword(password) },
                        testTag = "delete_account_password_input"
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorText,
                        style = MultiScanTextStyles.Caption,
                        color = colors.danger,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Cancel",
                        enabled = !isDeleting,
                        onClick = onDismiss,
                        testTag = "delete_account_cancel_button",
                        height = 48.dp,
                        modifier = Modifier.weight(1f)
                    )
                    SolidDangerButton(
                        text = if (isDeleting) "Deleting..." else "Delete",
                        isLoading = isDeleting,
                        enabled = !isDeleting,
                        onClick = {
                            if (requiresPassword) {
                                onConfirmWithPassword(password)
                            } else {
                                onConfirmWithGoogle()
                            }
                        },
                        testTag = "delete_account_confirm_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSupportBottomSheet(
    onDismiss: () -> Unit,
    onContactEmailClick: () -> Unit
) {
    val colors = MultiScanTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.bgCard,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.HelpOutline,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Help & Support",
                    style = MultiScanTextStyles.TitleMedium,
                    color = colors.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.bgSubtle,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tips for higher scan accuracy",
                            style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• Use bright, indirect natural lighting.\n• Keep the subject inside the corner brackets.\n• Avoid strong glare or motion blur when tapping capture.",
                        style = MultiScanTextStyles.BodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            SecondaryOutlineButton(
                text = "Email support@multiscan.ai",
                onClick = onContactEmailClick,
                leadingIcon = Icons.Outlined.Email,
                testTag = "support_email_button",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun DefaultCategoryPickerDialog(
    selectedCategory: ScanCategory?,
    onSelect: (ScanCategory?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MultiScanTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.bgCard,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Default Category",
                    style = MultiScanTextStyles.TitleSmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choose how the scanner prioritizes recognition.",
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                CategoryPickerRow(
                    label = "Auto detect",
                    selected = selectedCategory == null,
                    onClick = { onSelect(null) }
                )
                ScanCategory.entries.forEach { category ->
                    HorizontalDivider(color = colors.borderSubtle)
                    CategoryPickerRow(
                        label = category.pluralLabel,
                        selected = selectedCategory == category,
                        onClick = { onSelect(category) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryPickerRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MultiScanTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MultiScanTextStyles.BodyLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) colors.primary else colors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = colors.primary,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
