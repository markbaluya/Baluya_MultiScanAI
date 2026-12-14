package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GoogleAuthCredentialHelper
import com.example.data.GoogleCredentialOutcome
import com.example.ui.components.AppBrandLogo
import com.example.ui.components.CircularIconButton
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.FigmaPasswordField
import com.example.ui.components.FigmaTextField
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.SecondaryOutlineButton
import com.example.ui.theme.MultiScanTextStyles
import com.example.ui.theme.MultiScanTheme
import com.example.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    onNavigateToCreateAccount: () -> Unit,
    onNavigateToForgotPassword: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by authViewModel.loginState.collectAsStateWithLifecycle()
    var showTermsDialog by remember { mutableStateOf(false) }
    var isGoogleLaunching by remember { mutableStateOf(false) }
    val busy = state.isLoading || isGoogleLaunching

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("login_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 24.dp, bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppBrandLogo(size = 42.dp, cornerRadius = 12.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "MultiScan AI",
                    style = MultiScanTextStyles.TitleSmall,
                    color = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text(
                text = "Welcome back",
                style = MultiScanTextStyles.DisplayTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sign in to keep exploring the world around you with AI vision.",
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary
            )

            if (state.formErrorTitle != null && state.formErrorSubtitle != null) {
                Spacer(modifier = Modifier.height(18.dp))
                ErrorBannerCard(
                    title = state.formErrorTitle!!,
                    subtitle = state.formErrorSubtitle!!
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            FigmaTextField(
                value = state.email,
                onValueChange = authViewModel::onLoginEmailChange,
                label = "Email",
                placeholder = "you@example.com",
                leadingIcon = Icons.Outlined.Email,
                errorText = state.emailError,
                enabled = !busy,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                testTag = "login_email_input"
            )

            Spacer(modifier = Modifier.height(16.dp))
            FigmaPasswordField(
                value = state.password,
                onValueChange = authViewModel::onLoginPasswordChange,
                label = "Password",
                placeholder = "Enter your password",
                leadingIcon = Icons.Outlined.Lock,
                errorText = state.passwordError,
                enabled = !busy,
                imeAction = ImeAction.Done,
                onImeAction = { authViewModel.submitLogin(onLoginSuccess) },
                testTag = "login_password_input"
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !busy) { authViewModel.onRememberMeChange(!state.rememberMe) }
                        .padding(end = 8.dp)
                ) {
                    Checkbox(
                        checked = state.rememberMe,
                        onCheckedChange = authViewModel::onRememberMeChange,
                        enabled = !busy,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.primary,
                            uncheckedColor = colors.border,
                            checkmarkColor = Color.White
                        )
                    )
                    Text(
                        text = "Remember me",
                        style = MultiScanTextStyles.BodyMedium,
                        color = colors.textSecondary
                    )
                }

                Text(
                    text = "Forgot password?",
                    style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !busy, onClick = onNavigateToForgotPassword)
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .testTag("forgot_password_link")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            GradientPrimaryButton(
                text = if (state.isLoading && !isGoogleLaunching) "Signing In..." else "Sign In",
                isLoading = state.isLoading && !isGoogleLaunching,
                enabled = !isGoogleLaunching,
                onClick = { authViewModel.submitLogin(onLoginSuccess) },
                testTag = "login_submit_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))
            AuthOrDivider("or continue with")
            Spacer(modifier = Modifier.height(18.dp))

            SecondaryOutlineButton(
                text = if (isGoogleLaunching) "Connecting Google..." else "Continue with Google",
                isLoading = isGoogleLaunching,
                enabled = !state.isLoading,
                onClick = {
                    if (busy) return@SecondaryOutlineButton
                    coroutineScope.launch {
                        isGoogleLaunching = true
                        when (val outcome = GoogleAuthCredentialHelper.requestInteractiveGoogleIdToken(context)) {
                            is GoogleCredentialOutcome.Success -> {
                                isGoogleLaunching = false
                                authViewModel.signInWithGoogleIdToken(
                                    idToken = outcome.idToken,
                                    fromCreateAccount = false,
                                    onSuccess = onLoginSuccess
                                )
                            }
                            is GoogleCredentialOutcome.Cancelled -> {
                                isGoogleLaunching = false
                                authViewModel.onGoogleSignInCancelled(fromCreateAccount = false)
                            }
                            is GoogleCredentialOutcome.Error -> {
                                isGoogleLaunching = false
                                authViewModel.onGoogleSignInError(outcome.message, fromCreateAccount = false)
                            }
                        }
                    }
                },
                leadingContent = { GoogleBadgeIcon() },
                testTag = "login_google_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Don't have an account? ",
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "Create Account",
                    style = MultiScanTextStyles.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !busy, onClick = onNavigateToCreateAccount)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("go_to_create_account")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "By continuing you agree to our Terms and Privacy Policy.",
                style = MultiScanTextStyles.Caption,
                color = colors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTermsDialog = true }
                    .padding(vertical = 8.dp)
            )
        }
    }

    if (showTermsDialog) {
        TermsInfoDialog(onDismiss = { showTermsDialog = false })
    }
}

@Composable
fun CreateAccountScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onAccountCreated: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state by authViewModel.createState.collectAsStateWithLifecycle()
    var showTermsDialog by remember { mutableStateOf(false) }
    var isGoogleLaunching by remember { mutableStateOf(false) }
    val busy = state.isLoading || isGoogleLaunching

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("create_account_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 12.dp, bottom = 28.dp)
        ) {
            CircularIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                onClick = { if (!busy) onBack() },
                testTag = "create_account_back_button"
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Create account",
                style = MultiScanTextStyles.DisplayTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Start identifying plants, landmarks, products, pets, and food in seconds.",
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary
            )

            if (state.formErrorTitle != null && state.formErrorSubtitle != null) {
                Spacer(modifier = Modifier.height(18.dp))
                ErrorBannerCard(
                    title = state.formErrorTitle!!,
                    subtitle = state.formErrorSubtitle!!
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            FigmaTextField(
                value = state.fullName,
                onValueChange = authViewModel::onCreateNameChange,
                label = "Full name",
                placeholder = "Your full name",
                leadingIcon = Icons.Outlined.PersonOutline,
                errorText = state.fullNameError,
                enabled = !busy,
                imeAction = ImeAction.Next,
                testTag = "create_name_input"
            )

            Spacer(modifier = Modifier.height(14.dp))
            FigmaTextField(
                value = state.email,
                onValueChange = authViewModel::onCreateEmailChange,
                label = "Email",
                placeholder = "you@example.com",
                leadingIcon = Icons.Outlined.Email,
                errorText = state.emailError,
                enabled = !busy,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                testTag = "create_email_input"
            )

            Spacer(modifier = Modifier.height(14.dp))
            FigmaPasswordField(
                value = state.password,
                onValueChange = authViewModel::onCreatePasswordChange,
                label = "Password",
                placeholder = "Create a strong password",
                leadingIcon = Icons.Outlined.Lock,
                errorText = state.passwordError,
                helperText = "Use at least 8 characters with letters and a number",
                enabled = !busy,
                imeAction = ImeAction.Next,
                testTag = "create_password_input"
            )

            Spacer(modifier = Modifier.height(14.dp))
            FigmaPasswordField(
                value = state.confirmPassword,
                onValueChange = authViewModel::onCreateConfirmPasswordChange,
                label = "Confirm password",
                placeholder = "Re-enter your password",
                leadingIcon = Icons.Outlined.Lock,
                errorText = state.confirmPasswordError,
                enabled = !busy,
                imeAction = ImeAction.Done,
                onImeAction = { authViewModel.submitCreateAccount(onAccountCreated) },
                testTag = "create_confirm_password_input"
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !busy) { authViewModel.onCreateTermsChange(!state.agreedToTerms) }
            ) {
                Checkbox(
                    checked = state.agreedToTerms,
                    onCheckedChange = authViewModel::onCreateTermsChange,
                    enabled = !busy,
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.primary,
                        uncheckedColor = colors.border,
                        checkmarkColor = Color.White
                    )
                )
                Text(
                    text = buildAnnotatedString {
                        append("I agree to the ")
                        withStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.Medium)) {
                            append("Terms of Service")
                        }
                        append(" and ")
                        withStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.Medium)) {
                            append("Privacy Policy")
                        }
                        append(".")
                    },
                    style = MultiScanTextStyles.Caption,
                    color = colors.textSecondary,
                    modifier = Modifier.clickable { showTermsDialog = true }
                )
            }
            if (state.termsError != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.termsError!!,
                    style = MultiScanTextStyles.Caption,
                    color = colors.danger
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            GradientPrimaryButton(
                text = if (state.isLoading && !isGoogleLaunching) "Creating Account..." else "Create Account",
                isLoading = state.isLoading && !isGoogleLaunching,
                enabled = !isGoogleLaunching,
                onClick = { authViewModel.submitCreateAccount(onAccountCreated) },
                testTag = "create_account_submit_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
            AuthOrDivider("or sign up with")
            Spacer(modifier = Modifier.height(16.dp))

            SecondaryOutlineButton(
                text = if (isGoogleLaunching) "Connecting Google..." else "Continue with Google",
                isLoading = isGoogleLaunching,
                enabled = !state.isLoading,
                onClick = {
                    if (busy) return@SecondaryOutlineButton
                    coroutineScope.launch {
                        isGoogleLaunching = true
                        when (val outcome = GoogleAuthCredentialHelper.requestInteractiveGoogleIdToken(context)) {
                            is GoogleCredentialOutcome.Success -> {
                                isGoogleLaunching = false
                                authViewModel.signInWithGoogleIdToken(
                                    idToken = outcome.idToken,
                                    fromCreateAccount = true,
                                    onSuccess = onAccountCreated
                                )
                            }
                            is GoogleCredentialOutcome.Cancelled -> {
                                isGoogleLaunching = false
                                authViewModel.onGoogleSignInCancelled(fromCreateAccount = true)
                            }
                            is GoogleCredentialOutcome.Error -> {
                                isGoogleLaunching = false
                                authViewModel.onGoogleSignInError(outcome.message, fromCreateAccount = true)
                            }
                        }
                    }
                },
                leadingContent = { GoogleBadgeIcon() },
                testTag = "create_google_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account? ",
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "Sign In",
                    style = MultiScanTextStyles.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(enabled = !busy, onClick = onNavigateToLogin)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("go_to_login")
                )
            }
        }
    }

    if (showTermsDialog) {
        TermsInfoDialog(onDismiss = { showTermsDialog = false })
    }
}

@Composable
fun ForgotPasswordScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onResetSent: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val state by authViewModel.forgotState.collectAsStateWithLifecycle()
    var showSupportDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .testTag("forgot_password_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 12.dp, bottom = 28.dp)
        ) {
            CircularIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                onClick = { if (!state.isLoading) onBack() },
                testTag = "forgot_back_button"
            )

            Spacer(modifier = Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.primary.copy(alpha = 0.14f))
                    .border(1.dp, colors.primary.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Forgot password?",
                style = MultiScanTextStyles.DisplayTitle,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Enter the email linked to your account and we'll send you a reset link.",
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary
            )

            if (state.formError != null) {
                Spacer(modifier = Modifier.height(18.dp))
                ErrorBannerCard(
                    title = "Could not send reset email",
                    subtitle = state.formError!!
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            FigmaTextField(
                value = state.email,
                onValueChange = authViewModel::onForgotEmailChange,
                label = "Email",
                placeholder = "you@example.com",
                leadingIcon = Icons.Outlined.Email,
                errorText = state.emailError,
                helperText = "Check your inbox and spam folder after requesting.",
                enabled = !state.isLoading,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                onImeAction = { authViewModel.submitForgotPassword(onResetSent) },
                testTag = "forgot_email_input"
            )

            Spacer(modifier = Modifier.height(22.dp))
            GradientPrimaryButton(
                text = if (state.isLoading) "Sending Link..." else "Send Reset Link",
                isLoading = state.isLoading,
                onClick = { authViewModel.submitForgotPassword(onResetSent) },
                testTag = "send_reset_link_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Didn't get the email? Check your spam folder or try a different address.",
                        style = MultiScanTextStyles.BodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Contact support",
                        style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showSupportDialog = true }
                            .padding(vertical = 4.dp)
                            .testTag("contact_support_link")
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Remember your password? ",
                    style = MultiScanTextStyles.BodyMedium,
                    color = colors.textSecondary
                )
                Text(
                    text = "Sign In",
                    style = MultiScanTextStyles.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onBack)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
        }
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = colors.bgCard,
            title = {
                Text("MultiScan AI Support", color = colors.textPrimary, style = MultiScanTextStyles.TitleSmall)
            },
            text = {
                Text(
                    "Need account help? Reach us anytime at support@multiscan.ai and our team will respond within 24 hours.",
                    color = colors.textSecondary,
                    style = MultiScanTextStyles.BodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showSupportDialog = false }) {
                    Text("Got it", color = colors.primary)
                }
            }
        )
    }
}

@Composable
fun CheckEmailScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onBackToSignIn: () -> Unit
) {
    val colors = MultiScanTheme.colors
    val context = LocalContext.current
    val state by authViewModel.forgotState.collectAsStateWithLifecycle()
    var emailClientNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .testTag("check_email_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(top = 12.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                CircularIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    testTag = "check_email_back_button"
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Large green check halo matching Figma
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(colors.success.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(colors.success),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Email sent",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Check your email",
                style = MultiScanTextStyles.DisplayTitle,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "We sent a password reset link to",
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MarkEmailRead,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = state.email.ifBlank { "your email address" },
                        style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Tap the link in the email to choose a new password. The link expires shortly for security.",
                style = MultiScanTextStyles.BodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            if (state.formError != null) {
                Spacer(modifier = Modifier.height(14.dp))
                ErrorBannerCard(
                    title = "Resend failed",
                    subtitle = state.formError!!
                )
            }

            Spacer(modifier = Modifier.height(28.dp))
            GradientPrimaryButton(
                text = "Open Email App",
                onClick = {
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_APP_EMAIL)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure { emailClientNotice = true }
                },
                testTag = "open_email_app_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
            SecondaryOutlineButton(
                text = if (state.isLoading) "Sending..." else "Resend Link",
                isLoading = state.isLoading,
                enabled = state.resendSecondsRemaining == 0 && !state.isLoading,
                onClick = authViewModel::resendResetLink,
                testTag = "resend_link_button",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
            val secs = state.resendSecondsRemaining
            Text(
                text = if (secs > 0) {
                    "Resend available in 0:${secs.toString().padStart(2, '0')}"
                } else {
                    "Tap Resend Link to send another email"
                },
                style = MultiScanTextStyles.Caption,
                color = colors.textTertiary
            )

            if (state.resentBannerVisible) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.successContainer,
                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "A new reset link was sent to ${state.email.ifBlank { "your email" }}.",
                        style = MultiScanTextStyles.Caption.copy(fontWeight = FontWeight.Medium),
                        color = colors.success,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            if (emailClientNotice) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No email app is configured on this device. Open your inbox on the web.",
                    style = MultiScanTextStyles.Caption,
                    color = colors.primary,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Back to Sign In",
                style = MultiScanTextStyles.LabelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackToSignIn)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("back_to_sign_in_button")
            )
        }
    }
}

@Composable
private fun AuthOrDivider(label: String) {
    val colors = MultiScanTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
        Text(
            text = label,
            style = MultiScanTextStyles.Caption,
            color = colors.textTertiary,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(modifier = Modifier.weight(1f), color = colors.border)
    }
}

@Composable
private fun GoogleBadgeIcon() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        drawArc(Color(0xFFEA4335), startAngle = 200f, sweepAngle = 115f, useCenter = false, style = stroke)
        drawArc(Color(0xFFFBBC05), startAngle = 125f, sweepAngle = 75f, useCenter = false, style = stroke)
        drawArc(Color(0xFF34A853), startAngle = 40f, sweepAngle = 85f, useCenter = false, style = stroke)
        drawArc(Color(0xFF4285F4), startAngle = -15f, sweepAngle = 60f, useCenter = false, style = stroke)
    }
}

@Composable
private fun TermsInfoDialog(onDismiss: () -> Unit) {
    val colors = MultiScanTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.bgCard,
        title = {
            Text("Terms & Privacy", color = colors.textPrimary, style = MultiScanTextStyles.TitleSmall)
        },
        text = {
            Text(
                "MultiScan AI uses Firebase Authentication, Cloud Firestore, and Gemini Vision via Firebase AI Logic to analyze photos you capture or select and sync your profile and scan history.",
                color = colors.textSecondary,
                style = MultiScanTextStyles.BodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.primary)
            }
        }
    )
}
