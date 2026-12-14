package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuthValidator
import com.example.data.GoogleAuthCredentialHelper
import com.example.data.GoogleCredentialOutcome
import com.example.model.AppSettings
import com.example.model.UserProfile
import com.example.ui.components.CircularIconButton
import com.example.ui.components.DangerOutlineButton
import com.example.ui.components.DeleteAccountConfirmationDialog
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.FigmaPasswordField
import com.example.ui.components.FigmaTextField
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.HelpSupportBottomSheet
import com.example.ui.components.SignOutConfirmationDialog
import com.example.ui.components.UserAvatar
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    settings: AppSettings,
    scanCount: Int,
    objectCount: Int,
    categoryCount: Int,
    profileError: String? = null,
    isGoogleOnlyAccount: Boolean = false,
    isDeletingAccount: Boolean = false,
    deleteAccountError: String? = null,
    onEditProfile: () -> Unit,
    onChangePassword: () -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePushNotifications: (Boolean) -> Unit,
    onSignOutConfirmed: () -> Unit,
    onDeleteAccountWithPassword: (String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onDeleteAccountWithGoogleIdToken: (String, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onGoogleDeleteReauthError: (String) -> Unit = {},
    onClearDeleteDialogState: () -> Unit = {}
) {
    val colors = MultiScanTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showHelpSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .testTag("profile_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Profile",
                        style = MultiScanTextStyles.TitleLarge,
                        color = colors.textPrimary
                    )
                    CircularIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        testTag = "profile_settings_gear_button"
                    )
                }
            }

            // User Info Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.bgCard,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            UserAvatar(
                                initials = userProfile.initials,
                                photoUri = userProfile.photoUri,
                                size = 64.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile.displayNameOrFallback,
                                    style = MultiScanTextStyles.TitleSmall,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = userProfile.email.ifBlank { "Signed-in account" },
                                    style = MultiScanTextStyles.BodyMedium,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val badgeText = if (userProfile.memberSince.isNotBlank()) {
                                    "${userProfile.planLabel} · since ${userProfile.memberSince}"
                                } else {
                                    userProfile.planLabel
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.successContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = colors.success,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = badgeText,
                                            style = MultiScanTextStyles.Micro.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.success
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(onClick = onEditProfile)
                                        .testTag("profile_edit_pill_button"),
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.primary.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                                ) {
                                    Text(
                                        text = "Edit profile",
                                        style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!profileError.isNullOrBlank()) {
                item {
                    ErrorBannerCard(
                        title = "Profile sync notice",
                        subtitle = profileError
                    )
                }
            }

            // 3-Column Stats Card (live counts)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.bgCard,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileStatColumn(
                            value = scanCount.toString(),
                            label = "Scans",
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(colors.border)
                        )
                        ProfileStatColumn(
                            value = objectCount.toString(),
                            label = "Objects",
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(colors.border)
                        )
                        ProfileStatColumn(
                            value = categoryCount.toString(),
                            label = "Categories",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ACCOUNT section
            item {
                Column {
                    SectionCaption("ACCOUNT")
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.bgCard,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            ProfileMenuRow(
                                icon = Icons.Outlined.Edit,
                                title = "Edit Profile",
                                onClick = onEditProfile,
                                testTag = "menu_edit_profile"
                            )
                            HorizontalDivider(
                                color = colors.borderSubtle,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.Lock,
                                title = "Change Password",
                                onClick = onChangePassword,
                                testTag = "menu_change_password"
                            )
                            HorizontalDivider(
                                color = colors.borderSubtle,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.Notifications,
                                title = "Notifications",
                                trailingText = if (settings.pushNotifications) "On" else "Off",
                                onClick = { onTogglePushNotifications(!settings.pushNotifications) },
                                testTag = "menu_notifications"
                            )
                        }
                    }
                }
            }

            // PREFERENCES section
            item {
                Column {
                    SectionCaption("PREFERENCES")
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.bgCard,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            ProfileMenuRow(
                                icon = Icons.Outlined.Settings,
                                title = "Settings",
                                onClick = onOpenSettings,
                                testTag = "menu_settings"
                            )
                            HorizontalDivider(
                                color = colors.borderSubtle,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            ProfileMenuRow(
                                icon = Icons.Outlined.HelpOutline,
                                title = "Help & Support",
                                onClick = { showHelpSheet = true },
                                testTag = "menu_help_support"
                            )
                        }
                    }
                }
            }

            // Sign Out & Delete Account
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DangerOutlineButton(
                        text = "Sign Out",
                        leadingIcon = Icons.AutoMirrored.Outlined.Logout,
                        onClick = { showSignOutDialog = true },
                        testTag = "profile_sign_out_button"
                    )
                    DangerOutlineButton(
                        text = "Delete Account",
                        leadingIcon = Icons.Outlined.DeleteOutline,
                        onClick = {
                            onClearDeleteDialogState()
                            showDeleteDialog = true
                        },
                        testTag = "profile_delete_account_button"
                    )
                }
            }
        }
    }

    if (showSignOutDialog) {
        SignOutConfirmationDialog(
            onDismiss = { showSignOutDialog = false },
            onConfirmSignOut = {
                showSignOutDialog = false
                onSignOutConfirmed()
            }
        )
    }

    if (showDeleteDialog) {
        DeleteAccountConfirmationDialog(
            requiresPassword = !isGoogleOnlyAccount,
            isDeleting = isDeletingAccount,
            errorText = deleteAccountError,
            onDismiss = {
                onClearDeleteDialogState()
                showDeleteDialog = false
            },
            onConfirmWithPassword = { password ->
                onDeleteAccountWithPassword(password) {
                    showDeleteDialog = false
                }
            },
            onConfirmWithGoogle = {
                coroutineScope.launch {
                    when (val outcome = GoogleAuthCredentialHelper.requestInteractiveGoogleIdToken(context)) {
                        is GoogleCredentialOutcome.Success -> {
                            onDeleteAccountWithGoogleIdToken(outcome.idToken) {
                                showDeleteDialog = false
                            }
                        }
                        is GoogleCredentialOutcome.Cancelled -> Unit
                        is GoogleCredentialOutcome.Error -> {
                            onGoogleDeleteReauthError(outcome.message)
                        }
                    }
                }
            }
        )
    }

    if (showHelpSheet) {
        HelpSupportBottomSheet(
            onDismiss = { showHelpSheet = false },
            onContactEmailClick = {
                showHelpSheet = false
                val emailIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "message/rfc822"
                    putExtra(Intent.EXTRA_EMAIL, arrayOf("support@multiscan.ai"))
                    putExtra(Intent.EXTRA_SUBJECT, "MultiScan AI Support")
                }
                runCatching { context.startActivity(Intent.createChooser(emailIntent, "Contact Support")) }
            }
        )
    }
}

@Composable
private fun ProfileStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = MultiScanTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MultiScanTextStyles.TitleMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MultiScanTextStyles.Caption,
            color = colors.textSecondary
        )
    }
}

@Composable
private fun SectionCaption(text: String) {
    val colors = MultiScanTheme.colors
    Text(
        text = text,
        style = MultiScanTextStyles.Micro.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        ),
        color = colors.textTertiary,
        modifier = Modifier.padding(start = 4.dp)
    )
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String,
    trailingText: String? = null
) {
    val colors = MultiScanTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp)
            .testTag(testTag),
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
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun EditProfileScreen(
    userProfile: UserProfile,
    isSaving: Boolean = false,
    onBack: () -> Unit,
    onSaveProfile: (
        fullName: String,
        username: String,
        bio: String,
        photoUri: String?,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit
) {
    val colors = MultiScanTheme.colors
    var fullName by remember(userProfile) { mutableStateOf(userProfile.fullName) }
    var username by remember(userProfile) { mutableStateOf(userProfile.username) }
    var bio by remember(userProfile) { mutableStateOf(userProfile.bio) }
    var photoUri by remember(userProfile) { mutableStateOf(userProfile.photoUri) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
            saveError = null
        }
    }

    fun handleSave() {
        if (isSaving) return
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            nameError = "Enter your full name"
            return
        }
        saveError = null
        onSaveProfile(cleanName, username, bio, photoUri) { result ->
            if (result.isSuccess) {
                onBack()
            } else {
                saveError = result.exceptionOrNull()?.message ?: "Could not save profile changes."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("edit_profile_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Bar: < | Edit Profile | Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = { if (!isSaving) onBack() },
                    testTag = "edit_profile_back_button"
                )
                Text(
                    text = "Edit Profile",
                    style = MultiScanTextStyles.TitleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = if (isSaving) "Saving..." else "Save",
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSaving) colors.textTertiary else colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isSaving) { handleSave() }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("edit_profile_top_save")
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Avatar + camera badge + Change photo
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    UserAvatar(
                        initials = userProfile.initials,
                        photoUri = photoUri,
                        size = 88.dp,
                        onClick = {
                            if (!isSaving) {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        }
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(BrandBlue, BrandViolet)))
                            .border(2.dp, colors.bgBase, CircleShape)
                            .clickable(enabled = !isSaving) {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = "Change avatar photo",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Change photo",
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isSaving) {
                            avatarPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("change_photo_button")
                )
            }

            if (saveError != null) {
                Spacer(modifier = Modifier.height(16.dp))
                ErrorBannerCard(
                    title = "Could not save profile",
                    subtitle = saveError!!
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            FigmaTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    nameError = null
                    saveError = null
                },
                label = "Full name",
                placeholder = "Your full name",
                leadingIcon = Icons.Outlined.PersonOutline,
                errorText = nameError,
                enabled = !isSaving,
                testTag = "edit_full_name_input"
            )
            Spacer(modifier = Modifier.height(16.dp))
            FigmaTextField(
                value = userProfile.email,
                onValueChange = {},
                label = "Email address",
                placeholder = "you@example.com",
                leadingIcon = Icons.Outlined.Email,
                helperText = "Email is linked to your Firebase sign-in account.",
                enabled = false,
                readOnly = true,
                keyboardType = KeyboardType.Email,
                testTag = "edit_email_input"
            )
            Spacer(modifier = Modifier.height(16.dp))
            FigmaTextField(
                value = username,
                onValueChange = {
                    username = it.removePrefix("@")
                    saveError = null
                },
                label = "Username",
                placeholder = "username",
                leadingPrefixText = "@",
                enabled = !isSaving,
                testTag = "edit_username_input"
            )
            Spacer(modifier = Modifier.height(16.dp))
            FigmaTextField(
                value = bio,
                onValueChange = {
                    bio = it
                    saveError = null
                },
                label = "Bio",
                placeholder = "Tell us what you love to scan...",
                helperText = "Bio helps personalise your scan suggestions.",
                enabled = !isSaving,
                singleLine = false,
                minLines = 3,
                testTag = "edit_bio_input"
            )

            Spacer(modifier = Modifier.height(24.dp))
            GradientPrimaryButton(
                text = if (isSaving) "Saving Changes..." else "Save Changes",
                isLoading = isSaving,
                onClick = ::handleSave,
                testTag = "edit_profile_save_button",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Changes sync with your Cloud Firestore profile.",
                style = MultiScanTextStyles.Caption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ChangePasswordScreen(
    canChangePassword: Boolean = true,
    onBack: () -> Unit,
    onUpdatePassword: (
        currentPassword: String,
        newPassword: String,
        onResult: (Result<Unit>) -> Unit
    ) -> Unit,
    onForgotPassword: () -> Unit
) {
    val colors = MultiScanTheme.colors
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var currentError by remember { mutableStateOf<String?>(null) }
    var newError by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var isUpdating by remember { mutableStateOf(false) }
    var passwordUpdated by remember { mutableStateOf(false) }

    LaunchedEffect(passwordUpdated) {
        if (passwordUpdated) {
            delay(1100L)
            onBack()
        }
    }

    val strengthScore = remember(newPw) {
        var score = 0
        if (newPw.length >= 8) score++
        if (newPw.any { it.isDigit() }) score++
        if (newPw.length >= 12 && newPw.any { !it.isLetterOrDigit() }) score++
        score
    }
    val strengthLabel = when (strengthScore) {
        0, 1 -> "Weak"
        2 -> "Medium"
        else -> "Strong"
    }
    val strengthColor = when (strengthScore) {
        0, 1 -> colors.danger
        2 -> colors.warning
        else -> colors.success
    }
    val passwordsMatch = newPw.isNotEmpty() && newPw == confirmPw
    val inputsEnabled = canChangePassword && !isUpdating && !passwordUpdated

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("change_password_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = { if (!isUpdating) onBack() },
                    testTag = "change_pw_back_button"
                )
                Text(
                    text = "Change Password",
                    style = MultiScanTextStyles.TitleSmall,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Change password",
                style = MultiScanTextStyles.DisplayTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Choose a strong password you haven't used before.",
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary
            )

            if (!canChangePassword) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.bgCard,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Signed in with Google",
                            style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "This account authenticates through Google Sign-In. Manage your password in your Google Account settings.",
                            style = MultiScanTextStyles.Caption,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (formError != null) {
                Spacer(modifier = Modifier.height(16.dp))
                ErrorBannerCard(
                    title = "Could not update password",
                    subtitle = formError!!
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            FigmaPasswordField(
                value = currentPw,
                onValueChange = {
                    currentPw = it
                    currentError = null
                    formError = null
                },
                label = "Current password",
                placeholder = "Enter current password",
                leadingIcon = Icons.Outlined.Lock,
                errorText = currentError,
                enabled = inputsEnabled,
                testTag = "current_password_input"
            )

            Spacer(modifier = Modifier.height(16.dp))
            FigmaPasswordField(
                value = newPw,
                onValueChange = {
                    newPw = it
                    newError = null
                    confirmError = null
                    formError = null
                },
                label = "New password",
                placeholder = "Enter new password",
                leadingIcon = Icons.Outlined.Lock,
                errorText = newError,
                enabled = inputsEnabled,
                testTag = "new_password_input"
            )

            // 3-segment strength bar card matching Figma PDF3
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (idx < strengthScore) strengthColor else colors.border
                                    )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (newPw.isEmpty()) "Enter password" else strengthLabel,
                            style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (newPw.isEmpty()) colors.textTertiary else strengthColor
                        )
                        Text(
                            text = "12+ characters, number and symbol",
                            style = MultiScanTextStyles.Micro,
                            color = colors.textTertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            FigmaPasswordField(
                value = confirmPw,
                onValueChange = {
                    confirmPw = it
                    confirmError = null
                    formError = null
                },
                label = "Confirm new password",
                placeholder = "Re-enter new password",
                leadingIcon = Icons.Outlined.Lock,
                errorText = confirmError,
                enabled = inputsEnabled,
                testTag = "confirm_password_input"
            )
            if (passwordsMatch) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Both passwords match",
                    style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.Medium),
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = colors.success,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "You'll stay signed in on this device",
                            style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Your account will be reauthenticated before updating credentials.",
                            style = MultiScanTextStyles.Caption,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            if (passwordUpdated) {
                Spacer(modifier = Modifier.height(14.dp))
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
                            text = "Password updated successfully",
                            style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.success
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
            GradientPrimaryButton(
                text = if (isUpdating) "Updating Password..." else "Update Password",
                enabled = canChangePassword && !passwordUpdated,
                isLoading = isUpdating,
                onClick = {
                    val validation = AuthValidator.validatePasswordUpdate(currentPw, newPw, confirmPw)
                    if (!validation.isValid) {
                        currentError = validation.currentPasswordError
                        newError = validation.newPasswordError
                        confirmError = validation.confirmPasswordError
                        return@GradientPrimaryButton
                    }
                    isUpdating = true
                    formError = null
                    onUpdatePassword(currentPw, newPw) { result ->
                        isUpdating = false
                        if (result.isSuccess) {
                            passwordUpdated = true
                        } else {
                            formError = result.exceptionOrNull()?.message
                                ?: "Failed to update password."
                        }
                    }
                },
                testTag = "update_password_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Forgot your current password?",
                style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !isUpdating, onClick = onForgotPassword)
                    .padding(vertical = 10.dp)
                    .testTag("change_pw_forgot_link")
            )
        }
    }
}
