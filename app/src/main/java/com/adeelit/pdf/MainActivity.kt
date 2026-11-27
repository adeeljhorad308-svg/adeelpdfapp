package com.adeelit.pdf

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.ToolItem
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import com.adeelit.pdf.feature.about.AboutScreen
import com.adeelit.pdf.feature.auth.AuthScreen
import com.adeelit.pdf.feature.compress.CompressScreen
import com.adeelit.pdf.feature.files.FilesScreen
import com.adeelit.pdf.feature.home.HomeScreen
import com.adeelit.pdf.feature.imagesepdf.ImagesToPdfScreen
import com.adeelit.pdf.feature.merge.MergeScreen
import com.adeelit.pdf.feature.ocr.OcrScreen
import com.adeelit.pdf.feature.onboarding.WelcomeScreen
import com.adeelit.pdf.feature.organize.OrganizeScreen
import com.adeelit.pdf.feature.protect.ProtectScreen
import com.adeelit.pdf.feature.rotate.RotateScreen
import com.adeelit.pdf.feature.scan.ScanScreen
import com.adeelit.pdf.feature.settings.PrivacyScreen
import com.adeelit.pdf.feature.settings.SettingsScreen
import com.adeelit.pdf.feature.split.SplitScreen
import com.adeelit.pdf.feature.unlock.UnlockScreen
import com.adeelit.pdf.feature.viewer.ViewerScreen
import com.adeelit.pdf.navigation.*
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val appTheme: StateFlow<AppTheme> = preferencesRepository.appTheme.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppTheme.SYSTEM
    )

    val appLockEnabled: StateFlow<Boolean> = preferencesRepository.appLockEnabled.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val onboardingDone: StateFlow<Boolean?> = preferencesRepository.onboardingDone
        .map<Boolean, Boolean?> { it }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    init {
        viewModelScope.launch {
            if (authRepository.currentUser.value == null) {
                authRepository.signInAnonymously()
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingDone(true)
        }
    }
}

private sealed class BottomNavItem(
    val titleResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Tools : BottomNavItem(R.string.nav_tools, Icons.Default.Build, Icons.Outlined.Build)
    object Files : BottomNavItem(R.string.nav_files, Icons.Default.Folder, Icons.Outlined.Folder)
    object Settings : BottomNavItem(R.string.nav_settings, Icons.Default.Settings, Icons.Outlined.Settings)
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val incomingUriState = mutableStateOf<Uri?>(null)
    private var backgroundTimestamp = 0L
    private var isAuthenticating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { mainViewModel.onboardingDone.value == null }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        incomingUriState.value = extractIncomingUri(intent)

        setContent {
            val themeState by mainViewModel.appTheme.collectAsStateWithLifecycle()

            val isDarkTheme = when (themeState) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }

            val windowInsetsController = WindowInsetsControllerCompat(window, window.decorView)
            windowInsetsController.isAppearanceLightStatusBars = !isDarkTheme

            val incomingUri by incomingUriState

            AdeelPdfTheme(darkTheme = isDarkTheme) {
                MainAppContent(
                    mainViewModel = mainViewModel,
                    incomingUri = incomingUri
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundTimestamp = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
        val elapsed = System.currentTimeMillis() - backgroundTimestamp
        if (backgroundTimestamp > 0 && elapsed > 60_000 && !isAuthenticating) {
            val appLock = mainViewModel.appLockEnabled.value
            val onboarding = mainViewModel.onboardingDone.value == true
            if (appLock && onboarding) {
                triggerAppLockPrompt()
            }
        }
    }

    private fun triggerAppLockPrompt() {
        isAuthenticating = true
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = androidx.biometric.BiometricPrompt(this, executor,
            object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    isAuthenticating = false
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    isAuthenticating = false
                    if (errorCode != androidx.biometric.BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != androidx.biometric.BiometricPrompt.ERROR_USER_CANCELED) {
                        finish()
                    }
                }
                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                }
            })

        val promptInfo = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Adeel PDF")
            .setSubtitle("Confirm biometric or device credential")
            .setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingUriState.value = extractIncomingUri(intent)
    }

    private fun extractIncomingUri(intent: Intent?): Uri? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                (intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri) ?: intent.data
            }
            else -> null
        }
    }
}

@Composable
fun MainAppContent(
    mainViewModel: MainViewModel = hiltViewModel(),
    navController: NavHostController = rememberNavController(),
    incomingUri: Uri? = null
) {
    val context = LocalContext.current
    var pendingToolTarget by remember { mutableStateOf<String?>(null) }
    val isOnboardingDone by mainViewModel.onboardingDone.collectAsStateWithLifecycle()

    if (isOnboardingDone == null) {
        return
    }

    if (isOnboardingDone == false) {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = Modifier.fillMaxSize()
        ) {
            composable<HomeRoute> {
                WelcomeScreen(
                    onContinueWithGoogle = {
                        navController.navigate(AuthRoute)
                    },
                    onEmailAuthClick = {
                        navController.navigate(AuthRoute)
                    },
                    onContinueAsGuest = {
                        mainViewModel.completeOnboarding()
                    }
                )
            }
            composable<AuthRoute> {
                AuthScreen(
                    onBackClick = { navController.popBackStack() },
                    onSuccess = {
                        mainViewModel.completeOnboarding()
                    }
                )
            }
        }
        return
    }

    LaunchedEffect(incomingUri) {
        incomingUri?.let { uri ->
            navController.navigate(ViewerRoute(uriString = uri.toString())) {
                launchSingleTop = true
            }
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            when (pendingToolTarget) {
                "viewer" -> {
                    navController.navigate(ViewerRoute(uriString = selectedUri.toString()))
                }
                "rotate" -> {
                    navController.navigate(RotateRoute(initialUri = selectedUri.toString()))
                }
                "split" -> {
                    navController.navigate(SplitRoute(initialUri = selectedUri.toString()))
                }
                "compress" -> {
                    navController.navigate(CompressRoute(initialUri = selectedUri.toString()))
                }
                "protect" -> {
                    navController.navigate(ProtectRoute(initialUri = selectedUri.toString()))
                }
                "unlock" -> {
                    navController.navigate(UnlockRoute(initialUri = selectedUri.toString()))
                }
                "ocr" -> {
                    navController.navigate(OcrRoute(initialUri = selectedUri.toString()))
                }
                "organize" -> {
                    navController.navigate(OrganizeRoute(initialUri = selectedUri.toString()))
                }
                else -> {
                    navController.navigate(ViewerRoute(uriString = selectedUri.toString()))
                }
            }
        }
        pendingToolTarget = null
    }

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = Modifier.fillMaxSize()
    ) {
        composable<HomeRoute> {
            MainPagerScreen(
                onToolClick = { tool ->
                    when (tool.id) {
                        "viewer" -> {
                            pendingToolTarget = "viewer"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "rotate" -> {
                            pendingToolTarget = "rotate"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "merge" -> {
                            navController.navigate(MergeRoute)
                        }
                        "split" -> {
                            pendingToolTarget = "split"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "compress" -> {
                            pendingToolTarget = "compress"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "images_to_pdf" -> {
                            navController.navigate(ImagesToPdfRoute)
                        }
                        "scan" -> {
                            navController.navigate(ScanRoute)
                        }
                        "protect" -> {
                            pendingToolTarget = "protect"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "unlock" -> {
                            pendingToolTarget = "unlock"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "ocr" -> {
                            pendingToolTarget = "ocr"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "organize" -> {
                            pendingToolTarget = "organize"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        else -> {
                            pendingToolTarget = "viewer"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                    }
                },
                onOpenPdfClick = {
                    pendingToolTarget = "viewer"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onScanClick = {
                    navController.navigate(ScanRoute)
                },
                onOpenFile = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onAboutClick = {
                    navController.navigate(AboutRoute)
                },
                onPrivacyClick = {
                    navController.navigate(PrivacyRoute)
                },
                onSignInClick = {
                    navController.navigate(AuthRoute)
                }
            )
        }

        composable<AuthRoute> {
            AuthScreen(
                onBackClick = { navController.popBackStack() },
                onSuccess = { navController.popBackStack() }
            )
        }

        composable<PrivacyRoute> {
            PrivacyScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<ViewerRoute> { backStackEntry ->
            val route: ViewerRoute = backStackEntry.toRoute()
            val uri = Uri.parse(route.uriString)

            ViewerScreen(
                onBackClick = { navController.popBackStack() },
                onToolSelected = { tool, targetUri ->
                    when (tool.id) {
                        "rotate" -> {
                            navController.navigate(RotateRoute(initialUri = targetUri.toString()))
                        }
                        "split" -> {
                            navController.navigate(SplitRoute(initialUri = targetUri.toString()))
                        }
                        "compress" -> {
                            navController.navigate(CompressRoute(initialUri = targetUri.toString()))
                        }
                        "protect" -> {
                            navController.navigate(ProtectRoute(initialUri = targetUri.toString()))
                        }
                        "unlock" -> {
                            navController.navigate(UnlockRoute(initialUri = targetUri.toString()))
                        }
                        "ocr" -> {
                            navController.navigate(OcrRoute(initialUri = targetUri.toString()))
                        }
                        "organize" -> {
                            navController.navigate(OrganizeRoute(initialUri = targetUri.toString()))
                        }
                        else -> {}
                    }
                },
                initialUri = uri
            )
        }

        composable<RotateRoute> { backStackEntry ->
            val route: RotateRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            RotateScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "rotate"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
                initialUri = initialUri
            )
        }

        composable<MergeRoute> {
            MergeScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFilesClick = {
                    pendingToolTarget = "merge"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                }
            )
        }

        composable<SplitRoute> { backStackEntry ->
            val route: SplitRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            SplitScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "split"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
                initialUri = initialUri
            )
        }

        composable<CompressRoute> { backStackEntry ->
            val route: CompressRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            CompressScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "compress"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
                initialUri = initialUri
            )
        }

        composable<ImagesToPdfRoute> {
            ImagesToPdfScreen(
                onBackClick = { navController.popBackStack() },
                onSelectImagesClick = {
                    pendingToolTarget = "images_to_pdf"
                    pdfPickerLauncher.launch("image/*")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                }
            )
        }

        composable<ScanRoute> {
            ScanScreen(
                onBackClick = { navController.popBackStack() },
                onOpenPdf = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onNavigateToImagesToPdf = {
                    navController.navigate(ImagesToPdfRoute)
                }
            )
        }

        composable<ProtectRoute> { backStackEntry ->
            val route: ProtectRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            ProtectScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "protect"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
                initialUri = initialUri
            )
        }

        composable<UnlockRoute> { backStackEntry ->
            val route: UnlockRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            UnlockScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "unlock"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
                initialUri = initialUri
            )
        }

        composable<OcrRoute> { backStackEntry ->
            val route: OcrRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            OcrScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "ocr"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
                initialUri = initialUri
            )
        }

        composable<OrganizeRoute> { backStackEntry ->
            val route: OrganizeRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            OrganizeScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "organize"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri ->
                    ShareHelper.shareUri(context, uri)
                },
                onOpenOutput = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onHomeClick = {
                    navController.popBackStack(HomeRoute, inclusive = false)
                },
                initialUri = initialUri
            )
        }

        composable<AboutRoute> {
            AboutScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun MainPagerScreen(
    onToolClick: (ToolItem) -> Unit,
    onOpenPdfClick: () -> Unit,
    onScanClick: () -> Unit,
    onOpenFile: (Uri) -> Unit,
    onAboutClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onSignInClick: () -> Unit = {}
) {
    val bottomNavController = rememberNavController()
    val haptic = LocalHapticFeedback.current
    var currentTabRoute by remember { mutableStateOf("tools_tab") }

    val bottomItems = listOf(
        BottomNavItem.Tools to "tools_tab",
        BottomNavItem.Files to "files_tab",
        BottomNavItem.Settings to "settings_tab"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                bottomItems.forEach { (item, route) ->
                    val isSelected = currentTabRoute == route
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (currentTabRoute != route) {
                                currentTabRoute = route
                                bottomNavController.navigate(route) {
                                    popUpTo(bottomNavController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon, contentDescription = null) },
                        label = { Text(text = stringResource(id = item.titleResId)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = bottomNavController,
            startDestination = "tools_tab",
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = { fadeIn(androidx.compose.animation.core.tween(150)) },
            exitTransition = { fadeOut(androidx.compose.animation.core.tween(150)) }
        ) {
            composable("tools_tab") {
                HomeScreen(
                    onToolClick = onToolClick,
                    onOpenPdfClick = onOpenPdfClick,
                    onScanClick = onScanClick,
                    onOpenFile = onOpenFile,
                    onAboutClick = onAboutClick,
                    onSignInClick = onSignInClick
                )
            }
            composable("files_tab") {
                FilesScreen(
                    onSelectFileClick = onOpenPdfClick,
                    onOpenFile = onOpenFile
                )
            }
            composable("settings_tab") {
                SettingsScreen(
                    onAboutClick = onAboutClick,
                    onPrivacyClick = onPrivacyClick
                )
            }
        }
    }
}
