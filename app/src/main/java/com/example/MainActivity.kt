package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.FirebaseAuthRepository
import com.example.data.FirestoreUserAndScanRepository
import com.example.data.GeminiVisionAnalyzer
import com.example.data.PreferencesRepository
import com.example.data.RoomScanHistoryRepository
import com.example.data.SampleScanRepository
import com.example.data.local.MultiScanDatabase
import com.example.firebase.configureAppCheck
import com.example.model.ThemeMode
import com.example.ui.components.BottomNavTab
import com.example.ui.components.MultiScanBottomBar
import com.example.ui.screens.AiAnalyzingScreen
import com.example.ui.screens.ChangePasswordScreen
import com.example.ui.screens.CheckEmailScreen
import com.example.ui.screens.CreateAccountScreen
import com.example.ui.screens.EditProfileScreen
import com.example.ui.screens.ForgotPasswordScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ImagePreviewScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ObjectDetailsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ScanHistoryScreen
import com.example.ui.screens.ScanResultsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UniversalScannerScreen
import com.example.ui.theme.MultiScanTheme
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.HistoryViewModel
import com.example.viewmodel.MultiScanViewModelFactory
import com.example.viewmodel.ScannerViewModel
import com.example.viewmodel.SessionViewModel

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val CREATE_ACCOUNT = "create_account"
    const val FORGOT_PASSWORD = "forgot_password"
    const val CHECK_EMAIL = "check_email"
    const val HOME = "home"
    const val SCANNER = "scanner"
    const val PREVIEW = "image_preview"
    const val ANALYZING = "ai_analyzing"
    const val RESULTS = "scan_results"
    const val OBJECT_DETAILS = "object_details/{scanId}/{objectId}"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val CHANGE_PASSWORD = "change_password"
    const val SETTINGS = "settings"

    fun objectDetails(scanId: String, objectId: String): String =
        "object_details/$scanId/$objectId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val prefs = PreferencesRepository(applicationContext)
        val scanRepo = SampleScanRepository()
        val database = MultiScanDatabase.getInstance(applicationContext)
        val historyRepo = RoomScanHistoryRepository(
            context = applicationContext,
            dao = database.scanHistoryDao(),
            prefs = prefs,
            sampleRepository = scanRepo
        )
        val firestoreRepo = FirestoreUserAndScanRepository(applicationContext)
        val authRepo = FirebaseAuthRepository(applicationContext, firestoreRepo)
        val geminiAnalyzer = GeminiVisionAnalyzer(applicationContext)
        val factory = MultiScanViewModelFactory(
            prefs = prefs,
            authGateway = authRepo,
            scanRepository = scanRepo,
            visionAnalyzer = geminiAnalyzer,
            historyRepository = historyRepo,
            cloudBackupGateway = firestoreRepo
        )

        setContent {
            MultiScanApp(factory = factory)
        }
    }
}

@Composable
private fun MultiScanApp(factory: MultiScanViewModelFactory) {
    val sessionViewModel: SessionViewModel = viewModel(factory = factory)
    val authViewModel: AuthViewModel = viewModel(factory = factory)

    val settings by sessionViewModel.settings.collectAsStateWithLifecycle()
    val userProfile by sessionViewModel.userProfile.collectAsStateWithLifecycle()
    val sessionBootstrap by sessionViewModel.sessionBootstrap.collectAsStateWithLifecycle()
    val profileError by sessionViewModel.profileError.collectAsStateWithLifecycle()
    val isSavingProfile by sessionViewModel.isSavingProfile.collectAsStateWithLifecycle()
    val canChangePassword by sessionViewModel.canChangePassword.collectAsStateWithLifecycle()
    val isGoogleOnlyAccount by sessionViewModel.isGoogleOnlyAccount.collectAsStateWithLifecycle()
    val isDeletingAccount by sessionViewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val deleteAccountError by sessionViewModel.deleteAccountError.collectAsStateWithLifecycle()

    val userScopeKey = sessionBootstrap.currentUid ?: "signed_out"
    val historyViewModel: HistoryViewModel = viewModel(
        key = "history_$userScopeKey",
        factory = factory
    )
    val scannerViewModel: ScannerViewModel = viewModel(
        key = "scanner_$userScopeKey",
        factory = factory
    )

    val allScans by historyViewModel.allScans.collectAsStateWithLifecycle()
    val showSavedToast by historyViewModel.showToast.collectAsStateWithLifecycle()
    val scannerState by scannerViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(settings.defaultCategory, userScopeKey) {
        scannerViewModel.applyDefaultCategory(settings.defaultCategory)
    }

    val isSystemDark = isSystemInDarkTheme()
    val isDarkTheme = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemDark
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }
        }
    }

    MultiScanTheme(darkTheme = isDarkTheme) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route

        val unauthenticatedAllowedRoutes = setOf(
            Routes.SPLASH,
            Routes.ONBOARDING,
            Routes.LOGIN,
            Routes.CREATE_ACCOUNT,
            Routes.FORGOT_PASSWORD,
            Routes.CHECK_EMAIL
        )

        LaunchedEffect(sessionBootstrap.isLoaded, sessionBootstrap.isLoggedIn, currentRoute) {
            if (!sessionBootstrap.isLoaded || currentRoute == null || currentRoute == Routes.SPLASH) {
                return@LaunchedEffect
            }
            if (!sessionBootstrap.isLoggedIn && currentRoute !in unauthenticatedAllowedRoutes) {
                authViewModel.clearTransientErrors()
                navController.navigate(Routes.LOGIN) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            } else if (sessionBootstrap.isLoggedIn &&
                currentRoute in setOf(Routes.LOGIN, Routes.CREATE_ACCOUNT, Routes.ONBOARDING)
            ) {
                navController.navigate(Routes.HOME) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }

        val showBottomBar = sessionBootstrap.isLoggedIn && currentRoute in setOf(
            Routes.HOME,
            Routes.HISTORY,
            Routes.PROFILE
        )

        Scaffold(
            containerColor = MultiScanTheme.colors.bgBase,
            bottomBar = {
                if (showBottomBar) {
                    MultiScanBottomBar(
                        currentRoute = currentRoute,
                        onTabSelected = { tab ->
                            if (tab == BottomNavTab.SCAN) {
                                navController.navigate(Routes.SCANNER)
                            } else {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.SPLASH
                ) {
                    composable(Routes.SPLASH) {
                        SplashScreen(
                            sessionBootstrap = sessionBootstrap,
                            onNavigateNext = { target ->
                                navController.navigate(target) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.ONBOARDING) {
                        OnboardingScreen(
                            onFinished = {
                                sessionViewModel.completeOnboarding()
                                navController.navigate(Routes.LOGIN) {
                                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.LOGIN) {
                        LoginScreen(
                            authViewModel = authViewModel,
                            onLoginSuccess = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToCreateAccount = {
                                navController.navigate(Routes.CREATE_ACCOUNT)
                            },
                            onNavigateToForgotPassword = {
                                navController.navigate(Routes.FORGOT_PASSWORD)
                            }
                        )
                    }

                    composable(Routes.CREATE_ACCOUNT) {
                        CreateAccountScreen(
                            authViewModel = authViewModel,
                            onBack = { navController.popBackStack() },
                            onAccountCreated = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToLogin = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.FORGOT_PASSWORD) {
                        ForgotPasswordScreen(
                            authViewModel = authViewModel,
                            onBack = { navController.popBackStack() },
                            onResetSent = { navController.navigate(Routes.CHECK_EMAIL) }
                        )
                    }

                    composable(Routes.CHECK_EMAIL) {
                        CheckEmailScreen(
                            authViewModel = authViewModel,
                            onBack = { navController.popBackStack() },
                            onBackToSignIn = {
                                navController.navigate(Routes.LOGIN) {
                                    popUpTo(Routes.LOGIN) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.HOME) {
                        Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                            HomeDashboardScreen(
                                userProfile = userProfile,
                                recentScans = allScans.filter { it.isSavedToHistory },
                                onStartScanning = { navController.navigate(Routes.SCANNER) },
                                onOpenSearchHistory = { category ->
                                    historyViewModel.selectCategoryFilter(category)
                                    navController.navigate(Routes.HISTORY) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenScanResult = { scan ->
                                    scannerViewModel.setActiveScan(scan)
                                    navController.navigate(Routes.RESULTS)
                                },
                                onOpenProfile = {
                                    navController.navigate(Routes.PROFILE) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }

                    composable(Routes.SCANNER) {
                        UniversalScannerScreen(
                            scannerViewModel = scannerViewModel,
                            onClose = { navController.popBackStack() },
                            onMediaReadyForPreview = { navController.navigate(Routes.PREVIEW) }
                        )
                    }

                    val runVisionAnalysis: () -> Unit = {
                        scannerViewModel.startAnalysis(
                            autoSave = settings.autoSaveScans,
                            defaultCategory = settings.defaultCategory,
                            highAccuracyMode = settings.highAccuracyMode
                        ) { completedScan ->
                            if (settings.autoSaveScans) {
                                historyViewModel.addOrSaveScan(
                                    completedScan,
                                    showSavedToast = false
                                )
                            }
                            navController.navigate(Routes.RESULTS) {
                                popUpTo(Routes.ANALYZING) { inclusive = true }
                            }
                        }
                    }

                    composable(Routes.PREVIEW) {
                        ImagePreviewScreen(
                            scannerViewModel = scannerViewModel,
                            onRetake = { navController.popBackStack() },
                            onAnalyze = {
                                navController.navigate(Routes.ANALYZING)
                                runVisionAnalysis()
                            }
                        )
                    }

                    composable(Routes.ANALYZING) {
                        AiAnalyzingScreen(
                            scannerViewModel = scannerViewModel,
                            onCancel = { navController.popBackStack() },
                            onRetry = runVisionAnalysis
                        )
                    }

                    composable(Routes.RESULTS) {
                        val activeScan = scannerState.activeResultScan
                        if (activeScan == null) {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        } else {
                            ScanResultsScreen(
                                scan = activeScan,
                                showSavedToast = showSavedToast,
                                onBack = { navController.popBackStack() },
                                onObjectClick = { obj ->
                                    navController.navigate(Routes.objectDetails(activeScan.id, obj.id))
                                },
                                onSaveAll = {
                                    historyViewModel.addOrSaveScan(activeScan, showSavedToast = true)
                                },
                                onScanAgain = {
                                    navController.navigate(Routes.SCANNER) {
                                        popUpTo(Routes.RESULTS) { inclusive = true }
                                    }
                                },
                                onViewHistory = {
                                    historyViewModel.dismissToast()
                                    navController.navigate(Routes.HISTORY) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }

                    composable(
                        route = Routes.OBJECT_DETAILS,
                        arguments = listOf(
                            navArgument("scanId") { type = NavType.StringType },
                            navArgument("objectId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val scanId = backStackEntry.arguments?.getString("scanId")
                        val objectId = backStackEntry.arguments?.getString("objectId").orEmpty()

                        val activeMatch = scannerState.activeResultScan?.let { active ->
                            if (active.id == scanId) {
                                active to active.objects.firstOrNull { it.id == objectId }
                            } else null
                        }
                        val repoMatch = historyViewModel.findObject(scanId, objectId)
                        val resolvedScan = activeMatch?.first ?: repoMatch.first
                        val resolvedObj = activeMatch?.second ?: repoMatch.second

                        if (resolvedObj == null) {
                            LaunchedEffect(Unit) {
                                navController.popBackStack()
                            }
                        } else {
                            ObjectDetailsScreen(
                                recognizedObject = resolvedObj,
                                showSavedToast = showSavedToast,
                                onBack = { navController.popBackStack() },
                                onToggleBookmark = {
                                    scannerViewModel.updateActiveResultBookmark(resolvedObj.id)
                                    historyViewModel.toggleObjectBookmark(resolvedObj.id)
                                },
                                onScanAnother = {
                                    navController.navigate(Routes.SCANNER) {
                                        popUpTo(Routes.HOME)
                                    }
                                },
                                onSaveToHistory = {
                                    if (resolvedScan != null) {
                                        historyViewModel.addOrSaveScan(resolvedScan, showSavedToast = true)
                                    } else {
                                        historyViewModel.triggerSavedToast()
                                    }
                                },
                                onViewHistory = {
                                    historyViewModel.dismissToast()
                                    navController.navigate(Routes.HISTORY) {
                                        popUpTo(Routes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }

                    composable(Routes.HISTORY) {
                        Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                            ScanHistoryScreen(
                                historyViewModel = historyViewModel,
                                onScanClick = { scan ->
                                    scannerViewModel.setActiveScan(scan)
                                    navController.navigate(Routes.RESULTS)
                                },
                                onStartScanning = { navController.navigate(Routes.SCANNER) }
                            )
                        }
                    }

                    composable(Routes.PROFILE) {
                        val savedScans = allScans.filter { it.isSavedToHistory }
                        Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding())) {
                            ProfileScreen(
                                userProfile = userProfile,
                                settings = settings,
                                scanCount = savedScans.size,
                                objectCount = savedScans.sumOf { it.objects.size },
                                categoryCount = savedScans.flatMap { it.objects }.map { it.category }.distinct().size,
                                profileError = profileError,
                                isGoogleOnlyAccount = isGoogleOnlyAccount,
                                isDeletingAccount = isDeletingAccount,
                                deleteAccountError = deleteAccountError,
                                onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                                onChangePassword = { navController.navigate(Routes.CHANGE_PASSWORD) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onTogglePushNotifications = sessionViewModel::setPushNotifications,
                                onSignOutConfirmed = {
                                    sessionViewModel.signOut {
                                        authViewModel.clearTransientErrors()
                                        navController.navigate(Routes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onDeleteAccountWithPassword = { password, onDone ->
                                    sessionViewModel.deleteAccountWithPassword(password) {
                                        authViewModel.clearTransientErrors()
                                        onDone()
                                        navController.navigate(Routes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onDeleteAccountWithGoogleIdToken = { idToken, onDone ->
                                    sessionViewModel.deleteAccountWithGoogleIdToken(idToken) {
                                        authViewModel.clearTransientErrors()
                                        onDone()
                                        navController.navigate(Routes.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                },
                                onGoogleDeleteReauthError = sessionViewModel::setDeleteAccountError,
                                onClearDeleteDialogState = sessionViewModel::clearDeleteAccountError
                            )
                        }
                    }

                    composable(Routes.EDIT_PROFILE) {
                        EditProfileScreen(
                            userProfile = userProfile,
                            isSaving = isSavingProfile,
                            onBack = { navController.popBackStack() },
                            onSaveProfile = sessionViewModel::updateProfile
                        )
                    }

                    composable(Routes.CHANGE_PASSWORD) {
                        ChangePasswordScreen(
                            canChangePassword = canChangePassword,
                            onBack = { navController.popBackStack() },
                            onUpdatePassword = sessionViewModel::updatePassword,
                            onForgotPassword = { navController.navigate(Routes.FORGOT_PASSWORD) }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            isSystemDark = isSystemDark,
                            onBack = { navController.popBackStack() },
                            onThemeModeChange = sessionViewModel::updateThemeMode,
                            onAutoSaveChange = sessionViewModel::setAutoSaveScans,
                            onHighAccuracyChange = sessionViewModel::setHighAccuracyMode,
                            onDefaultCategoryChange = sessionViewModel::setDefaultCategory,
                            onPushNotificationsChange = sessionViewModel::setPushNotifications,
                            onWeeklyInsightChange = sessionViewModel::setWeeklyInsightSummary,
                            onClearCache = sessionViewModel::clearCache
                        )
                    }
                }
            }
        }
    }
}
