package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppPreferences
import com.example.data.AuthGateway
import com.example.data.AuthSessionUser
import com.example.data.AuthValidator
import com.example.data.CloudScanBackupGateway
import com.example.data.InMemoryScanHistoryRepository
import com.example.data.LocalSampleVisionAnalyzer
import com.example.data.SampleScanRepository
import com.example.data.ScanHistoryRepository
import com.example.data.VisionScanAnalyzer
import com.example.firebase.FirebaseErrorMapper
import com.example.model.AppSettings
import com.example.model.ImageSource
import com.example.model.RecognizedObject
import com.example.model.SampleScenePreset
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.model.ScannerMode
import com.example.model.SessionBootstrap
import com.example.model.ThemeMode
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModel(
    private val prefs: AppPreferences,
    private val authGateway: AuthGateway
) : ViewModel() {

    private val currentAuthUser: StateFlow<AuthSessionUser?> = authGateway.authStateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, authGateway.currentUser)

    private val onboardingFlow: StateFlow<Boolean?> = prefs.onboardingCompleted
        .map<Boolean, Boolean?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sessionBootstrap: StateFlow<SessionBootstrap> = combine(
        currentAuthUser,
        onboardingFlow
    ) { user, onboarding ->
        SessionBootstrap(
            isLoaded = onboarding != null,
            onboardingCompleted = (onboarding == true) || (user != null),
            isLoggedIn = user != null,
            currentUid = user?.uid
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        SessionBootstrap(
            isLoaded = false,
            onboardingCompleted = authGateway.currentUser != null,
            isLoggedIn = authGateway.currentUser != null,
            currentUid = authGateway.currentUser?.uid
        )
    )

    val onboardingCompleted: StateFlow<Boolean> = onboardingFlow
        .map { it == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isLoggedIn: StateFlow<Boolean> = currentAuthUser
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, authGateway.currentUser != null)

    val canChangePassword: StateFlow<Boolean> = currentAuthUser
        .map { it?.hasPasswordProvider == true }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            authGateway.currentUser?.hasPasswordProvider == true
        )

    val isGoogleOnlyAccount: StateFlow<Boolean> = currentAuthUser
        .map { user -> user != null && user.hasGoogleProvider && !user.hasPasswordProvider }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            authGateway.currentUser?.let { it.hasGoogleProvider && !it.hasPasswordProvider } == true
        )

    val settings: StateFlow<AppSettings> = prefs.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _profileError = MutableStateFlow<String?>(null)
    val profileError: StateFlow<String?> = _profileError.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val _deleteAccountError = MutableStateFlow<String?>(null)
    val deleteAccountError: StateFlow<String?> = _deleteAccountError.asStateFlow()

    private val ensuredMissingProfileUids = mutableSetOf<String>()

    val userProfile: StateFlow<UserProfile> = currentAuthUser
        .flatMapLatest { user ->
            if (user == null) {
                ensuredMissingProfileUids.clear()
                _profileError.value = null
                flowOf(UserProfile())
            } else {
                val fallback = fallbackProfileFromAuth(user)
                authGateway.observeUserProfile(user)
                    .transformLatest { result ->
                        if (result.isSuccess) {
                            val remote = result.getOrNull()
                            if (remote != null) {
                                _profileError.value = null
                                emit(remote)
                            } else {
                                emit(fallback)
                                if (ensuredMissingProfileUids.add(user.uid)) {
                                    viewModelScope.launch {
                                        val ensureRes = authGateway.ensureUserProfileExists(user)
                                        if (ensureRes.isFailure) {
                                            ensureRes.exceptionOrNull()?.let { err ->
                                                _profileError.value =
                                                    FirebaseErrorMapper.mapFirestoreMessage(err)
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            result.exceptionOrNull()?.let { err ->
                                _profileError.value = FirebaseErrorMapper.mapFirestoreMessage(err)
                            }
                            emit(fallback)
                        }
                    }
                    .onStart { emit(fallback) }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        _profileError.value = FirebaseErrorMapper.mapFirestoreMessage(error)
                        emit(fallback)
                    }
            }
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            authGateway.currentUser?.let(::fallbackProfileFromAuth) ?: UserProfile()
        )

    private fun fallbackProfileFromAuth(user: AuthSessionUser): UserProfile {
        val derivedUsername = user.displayName
            .ifBlank { user.email.substringBefore("@") }
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
        return UserProfile(
            uid = user.uid,
            fullName = user.displayName.ifBlank { user.email.substringBefore("@") },
            email = user.email,
            username = derivedUsername,
            bio = "",
            memberSince = "",
            planLabel = "MultiScan Member",
            photoUri = user.photoUrl,
            provider = user.providerLabel
        )
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefs.setOnboardingCompleted(true)
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.updateThemeMode(mode) }
    }

    fun setAutoSaveScans(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoSaveScans(enabled) }
    }

    fun setHighAccuracyMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setHighAccuracyMode(enabled) }
    }

    fun setDefaultCategory(category: ScanCategory?) {
        viewModelScope.launch { prefs.setDefaultCategory(category) }
    }

    fun setPushNotifications(enabled: Boolean) {
        viewModelScope.launch { prefs.setPushNotifications(enabled) }
    }

    fun setWeeklyInsightSummary(enabled: Boolean) {
        viewModelScope.launch { prefs.setWeeklyInsightSummary(enabled) }
    }

    fun clearCache() {
        viewModelScope.launch { prefs.clearCache() }
    }

    fun clearProfileError() {
        _profileError.value = null
    }

    fun clearDeleteAccountError() {
        _deleteAccountError.value = null
    }

    fun updateProfile(
        fullName: String,
        username: String,
        bio: String,
        photoUri: String?,
        onResult: (Result<Unit>) -> Unit
    ) {
        val uid = currentAuthUser.value?.uid
        if (uid.isNullOrBlank()) {
            onResult(Result.failure(IllegalStateException("Please sign in again before updating your profile.")))
            return
        }
        val cleanName = fullName.trim()
        if (cleanName.length < 2) {
            onResult(Result.failure(IllegalStateException("Enter your full name.")))
            return
        }
        viewModelScope.launch {
            _isSavingProfile.value = true
            _profileError.value = null
            val result = authGateway.updateProfile(
                uid = uid,
                fullName = cleanName,
                username = username.trim(),
                bio = bio.trim(),
                photoUri = photoUri
            )
            _isSavingProfile.value = false
            if (result.isSuccess) {
                onResult(Result.success(Unit))
            } else {
                val msg = result.exceptionOrNull()?.let { FirebaseErrorMapper.mapFirestoreMessage(it) }
                    ?: "Failed to update profile."
                _profileError.value = msg
                onResult(Result.failure(IllegalStateException(msg)))
            }
        }
    }

    fun updatePassword(
        currentPassword: String,
        newPassword: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = authGateway.updatePassword(currentPassword, newPassword)
            if (result.isSuccess) {
                onResult(Result.success(Unit))
            } else {
                val err = result.exceptionOrNull()
                val msg = if (err != null) {
                    FirebaseErrorMapper.mapAuthErrorMessage(err)
                } else {
                    "Failed to update password."
                }
                onResult(Result.failure(IllegalStateException(msg)))
            }
        }
    }

    fun deleteAccountWithPassword(
        password: String,
        onSuccess: () -> Unit
    ) {
        if (password.isBlank()) {
            _deleteAccountError.value = "Enter your current password to confirm account deletion."
            return
        }
        viewModelScope.launch {
            _isDeletingAccount.value = true
            _deleteAccountError.value = null
            val result = authGateway.deleteAccountWithPassword(password)
            _isDeletingAccount.value = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                _deleteAccountError.value = result.exceptionOrNull()
                    ?.let { FirebaseErrorMapper.mapAuthErrorMessage(it) }
                    ?: "Failed to delete account. Please try again."
            }
        }
    }

    fun deleteAccountWithGoogleIdToken(
        idToken: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isDeletingAccount.value = true
            _deleteAccountError.value = null
            val result = authGateway.deleteAccountWithGoogleIdToken(idToken)
            _isDeletingAccount.value = false
            if (result.isSuccess) {
                onSuccess()
            } else {
                _deleteAccountError.value = result.exceptionOrNull()
                    ?.let { FirebaseErrorMapper.mapAuthErrorMessage(it) }
                    ?: "Failed to delete account. Please try again."
            }
        }
    }

    fun setDeleteAccountError(message: String) {
        _isDeletingAccount.value = false
        _deleteAccountError.value = message
    }

    fun signOut(onSignedOut: () -> Unit = {}) {
        viewModelScope.launch {
            authGateway.signOut()
            onSignedOut()
        }
    }
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val rememberMe: Boolean = true,
    val isLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val formErrorTitle: String? = null,
    val formErrorSubtitle: String? = null
)

data class CreateAccountUiState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val agreedToTerms: Boolean = false,
    val isLoading: Boolean = false,
    val fullNameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val termsError: String? = null,
    val formErrorTitle: String? = null,
    val formErrorSubtitle: String? = null
)

data class ForgotPasswordUiState(
    val email: String = "",
    val emailError: String? = null,
    val formError: String? = null,
    val isLoading: Boolean = false,
    val resendSecondsRemaining: Int = 42,
    val resentBannerVisible: Boolean = false
)

class AuthViewModel(
    private val prefs: AppPreferences,
    private val authGateway: AuthGateway
) : ViewModel() {

    private val _loginState = MutableStateFlow(LoginUiState())
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _createState = MutableStateFlow(CreateAccountUiState())
    val createState: StateFlow<CreateAccountUiState> = _createState.asStateFlow()

    private val _forgotState = MutableStateFlow(ForgotPasswordUiState())
    val forgotState: StateFlow<ForgotPasswordUiState> = _forgotState.asStateFlow()

    private var countdownJob: Job? = null

    fun onLoginEmailChange(value: String) {
        _loginState.update {
            it.copy(email = value, emailError = null, formErrorTitle = null, formErrorSubtitle = null)
        }
    }

    fun onLoginPasswordChange(value: String) {
        _loginState.update {
            it.copy(password = value, passwordError = null, formErrorTitle = null, formErrorSubtitle = null)
        }
    }

    fun onRememberMeChange(checked: Boolean) {
        _loginState.update { it.copy(rememberMe = checked) }
    }

    fun submitLogin(onSuccess: () -> Unit) {
        if (_loginState.value.isLoading) return
        val current = _loginState.value
        val validation = AuthValidator.validateLogin(current.email, current.password)
        if (!validation.isValid) {
            _loginState.update {
                it.copy(
                    emailError = validation.emailError,
                    passwordError = validation.passwordError
                )
            }
            return
        }

        val email = current.email.trim()
        viewModelScope.launch {
            _loginState.update {
                it.copy(isLoading = true, formErrorTitle = null, formErrorSubtitle = null)
            }
            val result = authGateway.signInWithEmail(email, current.password)
            if (result.isSuccess) {
                prefs.setOnboardingCompleted(true)
                _loginState.update { it.copy(isLoading = false, password = "") }
                _forgotState.update { it.copy(email = email) }
                onSuccess()
            } else {
                val err = result.exceptionOrNull()
                val mapped = err?.let { FirebaseErrorMapper.mapAuthErrorMessage(it) }
                    ?: "Incorrect email or password. Please check your details and try again."
                _loginState.update {
                    it.copy(
                        isLoading = false,
                        formErrorTitle = "Sign in failed",
                        formErrorSubtitle = mapped
                    )
                }
            }
        }
    }

    fun signInWithGoogleIdToken(
        idToken: String,
        fromCreateAccount: Boolean = false,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (fromCreateAccount) {
                _createState.update {
                    it.copy(isLoading = true, formErrorTitle = null, formErrorSubtitle = null)
                }
            } else {
                _loginState.update {
                    it.copy(isLoading = true, formErrorTitle = null, formErrorSubtitle = null)
                }
            }

            val result = authGateway.signInWithGoogleIdToken(idToken)
            if (result.isSuccess) {
                prefs.setOnboardingCompleted(true)
                _loginState.update { it.copy(isLoading = false, password = "") }
                _createState.update { it.copy(isLoading = false, password = "", confirmPassword = "") }
                onSuccess()
            } else {
                val mapped = result.exceptionOrNull()
                    ?.let { FirebaseErrorMapper.mapAuthErrorMessage(it) }
                    ?: "Google Sign-In failed. Please try again."
                if (fromCreateAccount) {
                    _createState.update {
                        it.copy(
                            isLoading = false,
                            formErrorTitle = "Google Sign-In failed",
                            formErrorSubtitle = mapped
                        )
                    }
                } else {
                    _loginState.update {
                        it.copy(
                            isLoading = false,
                            formErrorTitle = "Google Sign-In failed",
                            formErrorSubtitle = mapped
                        )
                    }
                }
            }
        }
    }

    fun onGoogleSignInCancelled(fromCreateAccount: Boolean = false) {
        if (fromCreateAccount) {
            _createState.update { it.copy(isLoading = false) }
        } else {
            _loginState.update { it.copy(isLoading = false) }
        }
    }

    fun onGoogleSignInError(message: String, fromCreateAccount: Boolean = false) {
        if (fromCreateAccount) {
            _createState.update {
                it.copy(
                    isLoading = false,
                    formErrorTitle = "Google Sign-In failed",
                    formErrorSubtitle = message
                )
            }
        } else {
            _loginState.update {
                it.copy(
                    isLoading = false,
                    formErrorTitle = "Google Sign-In failed",
                    formErrorSubtitle = message
                )
            }
        }
    }

    fun onCreateNameChange(value: String) {
        _createState.update {
            it.copy(fullName = value, fullNameError = null, formErrorTitle = null, formErrorSubtitle = null)
        }
    }

    fun onCreateEmailChange(value: String) {
        _createState.update {
            it.copy(email = value, emailError = null, formErrorTitle = null, formErrorSubtitle = null)
        }
    }

    fun onCreatePasswordChange(value: String) {
        _createState.update {
            it.copy(password = value, passwordError = null, confirmPasswordError = null, formErrorTitle = null, formErrorSubtitle = null)
        }
    }

    fun onCreateConfirmPasswordChange(value: String) {
        _createState.update {
            it.copy(confirmPassword = value, confirmPasswordError = null, formErrorTitle = null, formErrorSubtitle = null)
        }
    }

    fun onCreateTermsChange(checked: Boolean) {
        _createState.update { it.copy(agreedToTerms = checked, termsError = null) }
    }

    fun submitCreateAccount(onSuccess: () -> Unit) {
        if (_createState.value.isLoading) return
        val current = _createState.value
        val validation = AuthValidator.validateRegistration(
            fullName = current.fullName,
            email = current.email,
            password = current.password,
            confirmPassword = current.confirmPassword,
            agreedToTerms = current.agreedToTerms
        )
        if (!validation.isValid) {
            _createState.update {
                it.copy(
                    fullNameError = validation.fullNameError,
                    emailError = validation.emailError,
                    passwordError = validation.passwordError,
                    confirmPasswordError = validation.confirmPasswordError,
                    termsError = validation.termsError
                )
            }
            return
        }

        val name = current.fullName.trim()
        val email = current.email.trim().lowercase()
        viewModelScope.launch {
            _createState.update {
                it.copy(isLoading = true, formErrorTitle = null, formErrorSubtitle = null)
            }
            val result = authGateway.registerWithEmail(
                fullName = name,
                email = email,
                password = current.password
            )
            if (result.isSuccess) {
                prefs.setOnboardingCompleted(true)
                _createState.update {
                    it.copy(isLoading = false, password = "", confirmPassword = "")
                }
                _loginState.update { it.copy(email = email, password = "") }
                onSuccess()
            } else {
                val err = result.exceptionOrNull()
                val mapped = err?.let { FirebaseErrorMapper.mapAuthErrorMessage(it, isRegistration = true) }
                    ?: "Account creation failed. Please try again."
                _createState.update {
                    it.copy(
                        isLoading = false,
                        formErrorTitle = "Could not create account",
                        formErrorSubtitle = mapped
                    )
                }
            }
        }
    }

    fun onForgotEmailChange(value: String) {
        _forgotState.update { it.copy(email = value, emailError = null, formError = null) }
    }

    fun submitForgotPassword(onSent: () -> Unit) {
        if (_forgotState.value.isLoading) return
        val email = _forgotState.value.email.trim()
        val emailErr = AuthValidator.validateEmail(email)
        if (emailErr != null) {
            _forgotState.update { it.copy(emailError = emailErr) }
            return
        }
        viewModelScope.launch {
            _forgotState.update { it.copy(isLoading = true, formError = null, resentBannerVisible = false) }
            val result = authGateway.sendPasswordResetEmail(email)
            if (result.isSuccess) {
                _forgotState.update { it.copy(isLoading = false, email = email) }
                startResendCountdown()
                onSent()
            } else {
                val msg = result.exceptionOrNull()
                    ?.let { FirebaseErrorMapper.mapAuthErrorMessage(it) }
                    ?: "Failed to send password reset email."
                _forgotState.update { it.copy(isLoading = false, formError = msg) }
            }
        }
    }

    fun resendResetLink() {
        val state = _forgotState.value
        if (state.resendSecondsRemaining > 0 || state.isLoading) return
        val email = state.email.trim()
        if (!AuthValidator.isValidEmail(email)) return

        viewModelScope.launch {
            _forgotState.update { it.copy(isLoading = true, formError = null) }
            val result = authGateway.sendPasswordResetEmail(email)
            if (result.isSuccess) {
                _forgotState.update { it.copy(isLoading = false, resentBannerVisible = true) }
                startResendCountdown()
            } else {
                val msg = result.exceptionOrNull()
                    ?.let { FirebaseErrorMapper.mapAuthErrorMessage(it) }
                    ?: "Failed to resend reset email."
                _forgotState.update { it.copy(isLoading = false, formError = msg) }
            }
        }
    }

    fun clearTransientErrors() {
        _loginState.update {
            it.copy(
                password = "",
                isLoading = false,
                emailError = null,
                passwordError = null,
                formErrorTitle = null,
                formErrorSubtitle = null
            )
        }
        _createState.update {
            it.copy(
                password = "",
                confirmPassword = "",
                isLoading = false,
                fullNameError = null,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null,
                termsError = null,
                formErrorTitle = null,
                formErrorSubtitle = null
            )
        }
        _forgotState.update {
            it.copy(isLoading = false, emailError = null, formError = null, resentBannerVisible = false)
        }
    }

    private fun startResendCountdown() {
        countdownJob?.cancel()
        _forgotState.update { it.copy(resendSecondsRemaining = 42) }
        countdownJob = viewModelScope.launch {
            while (_forgotState.value.resendSecondsRemaining > 0) {
                delay(1000L)
                _forgotState.update {
                    it.copy(resendSecondsRemaining = (it.resendSecondsRemaining - 1).coerceAtLeast(0))
                }
            }
        }
    }
}

class HistoryViewModel(
    private val repository: SampleScanRepository,
    private val historyRepository: ScanHistoryRepository = InMemoryScanHistoryRepository(repository),
    private val cloudBackupGateway: CloudScanBackupGateway? = null,
    private val currentUid: String? = null
) : ViewModel() {

    init {
        viewModelScope.launch {
            historyRepository.seedIfNeeded()
            syncCloudHistory()
        }
    }

    private suspend fun syncCloudHistory() {
        val uid = currentUid?.takeIf { it.isNotBlank() } ?: return
        val cloud = cloudBackupGateway ?: return
        val localScans = historyRepository.allScans.first()
        val remoteResult = cloud.fetchScanBackups(uid)
        if (remoteResult.isSuccess) {
            val remoteScans = remoteResult.getOrNull().orEmpty()
            val localIds = localScans.map { it.id }.toSet()
            val remoteIds = remoteScans.map { it.id }.toSet()
            remoteScans.forEach { remote ->
                if (remote.id !in localIds) {
                    historyRepository.saveScan(remote)
                }
            }
            localScans.filter { it.isSavedToHistory && it.id !in remoteIds }.forEach { local ->
                cloud.backupScan(uid, local)
            }
        } else {
            Log.w("HistoryViewModel", "Cloud scan sync deferred: ${remoteResult.exceptionOrNull()?.message}")
        }
    }

    val allScans: StateFlow<List<ScanRecord>> = historyRepository.allScans
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ScanCategory?>(null)
    val selectedCategory: StateFlow<ScanCategory?> = _selectedCategory.asStateFlow()

    private val _showToast = MutableStateFlow(false)
    val showToast: StateFlow<Boolean> = _showToast.asStateFlow()

    val filteredScans: StateFlow<List<ScanRecord>> = combine(
        allScans,
        _searchQuery,
        _selectedCategory
    ) { scans, query, category ->
        val savedScans = scans.filter { it.isSavedToHistory }
        savedScans.filter { scan ->
            val matchesCategory = category == null || scan.objects.any { it.category == category }
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                scan.title.lowercase().contains(q) ||
                scan.objects.any { obj ->
                    obj.name.lowercase().contains(q) ||
                        obj.category.singularLabel.lowercase().contains(q) ||
                        obj.subtitle.lowercase().contains(q)
                }
            matchesCategory && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectCategoryFilter(category: ScanCategory?) {
        _selectedCategory.value = category
    }

    fun addOrSaveScan(scan: ScanRecord, showSavedToast: Boolean = true) {
        viewModelScope.launch {
            historyRepository.saveScan(scan)
            val uid = currentUid?.takeIf { it.isNotBlank() }
            if (scan.isSavedToHistory && uid != null && cloudBackupGateway != null) {
                cloudBackupGateway.backupScan(uid, scan)
            }
        }
        if (showSavedToast) {
            triggerSavedToast()
        }
    }

    fun toggleObjectBookmark(objectId: String) {
        viewModelScope.launch {
            historyRepository.toggleObjectBookmark(objectId)
            val uid = currentUid?.takeIf { it.isNotBlank() }
            if (uid != null && cloudBackupGateway != null) {
                val updatedScan = historyRepository.allScans.first()
                    .firstOrNull { scan -> scan.objects.any { it.id == objectId } }
                if (updatedScan != null && updatedScan.isSavedToHistory) {
                    cloudBackupGateway.backupScan(uid, updatedScan)
                }
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAllHistory()
            val uid = currentUid?.takeIf { it.isNotBlank() }
            if (uid != null && cloudBackupGateway != null) {
                cloudBackupGateway.clearAllScanBackups(uid)
            }
        }
    }

    fun restoreSampleScans() {
        viewModelScope.launch {
            historyRepository.restoreSampleScans()
        }
    }

    fun findScanById(scanId: String): ScanRecord? {
        return allScans.value.firstOrNull { it.id == scanId }
    }

    fun findObject(scanId: String?, objectId: String): Pair<ScanRecord?, RecognizedObject?> {
        if (scanId != null) {
            val scan = allScans.value.firstOrNull { it.id == scanId }
            val obj = scan?.objects?.firstOrNull { it.id == objectId }
            if (obj != null) return scan to obj
        }
        for (scan in allScans.value) {
            val obj = scan.objects.firstOrNull { it.id == objectId }
            if (obj != null) return scan to obj
        }
        return null to null
    }

    fun triggerSavedToast() {
        viewModelScope.launch {
            _showToast.value = true
            delay(3200L)
            _showToast.value = false
        }
    }

    fun dismissToast() {
        _showToast.value = false
    }
}

data class ScannerUiState(
    val selectedMode: ScannerMode = ScannerMode.AUTO,
    val defaultCategory: ScanCategory? = null,
    val flashEnabled: Boolean = false,
    val useFrontCamera: Boolean = false,
    val selectedPresetIndex: Int = 0,
    val previewImage: ImageSource = ImageSource.DrawableRes(R.drawable.img_living_room),
    val activePresetId: String? = "preset_living_room",
    val previewObjects: List<RecognizedObject> = emptyList(),
    val previewHasError: Boolean = false,
    val isAnalyzing: Boolean = false,
    val analysisProgress: Float = 0.14f,
    val analysisError: String? = null,
    val activeResultScan: ScanRecord? = null
)

class ScannerViewModel(
    private val repository: SampleScanRepository,
    private val visionAnalyzer: VisionScanAnalyzer = LocalSampleVisionAnalyzer(repository)
) : ViewModel() {

    val scenePresets: List<SampleScenePreset> = repository.scenePresets

    private val _uiState = MutableStateFlow(
        ScannerUiState(
            previewObjects = repository.previewObjectsFor(
                imageSource = ImageSource.DrawableRes(R.drawable.img_living_room),
                presetId = "preset_living_room",
                mode = ScannerMode.AUTO,
                defaultCategory = null
            )
        )
    )
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private var analysisJob: Job? = null

    fun applyDefaultCategory(category: ScanCategory?) {
        _uiState.update { state ->
            val presetIdx = when (category) {
                ScanCategory.PLANT -> 1
                ScanCategory.ANIMAL -> 2
                ScanCategory.LANDMARK -> 3
                else -> 0
            }
            val preset = scenePresets[presetIdx]
            val targetMode = when (category) {
                ScanCategory.PLANT -> ScannerMode.PLANT
                ScanCategory.LANDMARK -> ScannerMode.LANDMARK
                ScanCategory.PRODUCT -> ScannerMode.BARCODE
                else -> preset.defaultMode
            }
            val source = ImageSource.DrawableRes(preset.drawableResId)
            state.copy(
                defaultCategory = category,
                selectedPresetIndex = presetIdx,
                activePresetId = preset.id,
                selectedMode = targetMode,
                previewImage = source,
                previewObjects = repository.previewObjectsFor(source, preset.id, targetMode, category)
            )
        }
    }

    fun selectMode(mode: ScannerMode) {
        _uiState.update { state ->
            state.copy(
                selectedMode = mode,
                previewObjects = repository.previewObjectsFor(
                    state.previewImage,
                    state.activePresetId,
                    mode,
                    state.defaultCategory
                )
            )
        }
    }

    fun toggleFlash() {
        _uiState.update { it.copy(flashEnabled = !it.flashEnabled) }
    }

    fun flipCamera() {
        _uiState.update { it.copy(useFrontCamera = !it.useFrontCamera) }
    }

    fun cycleSamplePreset() {
        val nextIndex = (_uiState.value.selectedPresetIndex + 1) % scenePresets.size
        val preset = scenePresets[nextIndex]
        val source = ImageSource.DrawableRes(preset.drawableResId)
        _uiState.update { state ->
            state.copy(
                selectedPresetIndex = nextIndex,
                activePresetId = preset.id,
                previewImage = source,
                selectedMode = preset.defaultMode,
                previewObjects = repository.previewObjectsFor(
                    source,
                    preset.id,
                    preset.defaultMode,
                    state.defaultCategory
                )
            )
        }
    }

    fun preparePreviewFromCurrentPreset(defaultCategory: ScanCategory? = _uiState.value.defaultCategory) {
        val preset = scenePresets[_uiState.value.selectedPresetIndex]
        val source = ImageSource.DrawableRes(preset.drawableResId)
        _uiState.update { state ->
            state.copy(
                defaultCategory = defaultCategory,
                previewImage = source,
                activePresetId = preset.id,
                previewHasError = false,
                analysisError = null,
                activeResultScan = null,
                previewObjects = repository.previewObjectsFor(
                    source,
                    preset.id,
                    state.selectedMode,
                    defaultCategory
                )
            )
        }
    }

    fun preparePreviewFromUri(
        uri: String,
        defaultCategory: ScanCategory? = _uiState.value.defaultCategory
    ) {
        val source = ImageSource.UriString(uri)
        _uiState.update { state ->
            state.copy(
                defaultCategory = defaultCategory,
                previewImage = source,
                activePresetId = null,
                previewHasError = uri.isBlank(),
                analysisError = null,
                activeResultScan = null,
                previewObjects = emptyList()
            )
        }
    }

    fun setPreviewError(hasError: Boolean) {
        _uiState.update { it.copy(previewHasError = hasError) }
    }

    fun startAnalysis(
        autoSave: Boolean,
        defaultCategory: ScanCategory? = _uiState.value.defaultCategory,
        highAccuracyMode: Boolean = true,
        onComplete: (ScanRecord) -> Unit
    ) {
        analysisJob?.cancel()
        val state = _uiState.value
        _uiState.update {
            it.copy(
                isAnalyzing = true,
                analysisError = null,
                analysisProgress = 0.12f,
                activeResultScan = null
            )
        }

        analysisJob = viewModelScope.launch {
            try {
                val resultScan = visionAnalyzer.analyze(
                    imageSource = state.previewImage,
                    presetId = state.activePresetId,
                    mode = state.selectedMode,
                    autoSave = autoSave,
                    defaultCategory = defaultCategory,
                    highAccuracyMode = highAccuracyMode,
                    onProgress = { progress ->
                        _uiState.update {
                            it.copy(analysisProgress = progress.coerceIn(0.12f, 0.99f))
                        }
                    }
                )
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysisProgress = 1.0f,
                        analysisError = null,
                        activeResultScan = resultScan
                    )
                }
                onComplete(resultScan)
            } catch (e: TimeoutCancellationException) {
                Log.e("ScannerViewModel", "Gemini Vision analysis timed out", e)
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysisError = "Analysis timed out. Please check your connection and try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ScannerViewModel", "Gemini Vision analysis failed", e)
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        analysisError = e.localizedMessage ?: "Failed to analyze image with Gemini Vision."
                    )
                }
            }
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        _uiState.update { it.copy(isAnalyzing = false, analysisError = null) }
    }

    fun updateActiveResultBookmark(objectId: String) {
        _uiState.update { state ->
            val current = state.activeResultScan ?: return@update state
            state.copy(
                activeResultScan = current.copy(
                    objects = current.objects.map {
                        if (it.id == objectId) it.copy(isBookmarked = !it.isBookmarked) else it
                    }
                )
            )
        }
    }

    fun setActiveScan(scan: ScanRecord) {
        _uiState.update { it.copy(activeResultScan = scan) }
    }
}

class MultiScanViewModelFactory(
    private val prefs: AppPreferences,
    private val authGateway: AuthGateway,
    private val scanRepository: SampleScanRepository,
    private val visionAnalyzer: VisionScanAnalyzer = LocalSampleVisionAnalyzer(scanRepository),
    private val historyRepository: ScanHistoryRepository = InMemoryScanHistoryRepository(scanRepository),
    private val cloudBackupGateway: CloudScanBackupGateway? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(SessionViewModel::class.java) ->
                SessionViewModel(prefs, authGateway) as T
            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(prefs, authGateway) as T
            modelClass.isAssignableFrom(HistoryViewModel::class.java) ->
                HistoryViewModel(
                    repository = scanRepository,
                    historyRepository = historyRepository,
                    cloudBackupGateway = cloudBackupGateway,
                    currentUid = authGateway.currentUser?.uid
                ) as T
            modelClass.isAssignableFrom(ScannerViewModel::class.java) ->
                ScannerViewModel(scanRepository, visionAnalyzer) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
