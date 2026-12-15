package com.adeelit.pdf
import androidx.annotation.DrawableRes

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.adeelit.pdf.core.common.AppForegroundState
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.ToolItem
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import com.adeelit.pdf.domain.repository.CloudSyncRepository
import com.adeelit.pdf.feature.about.AboutScreen
import com.adeelit.pdf.feature.auth.AuthScreen
import com.adeelit.pdf.feature.compress.CompressScreen
import com.adeelit.pdf.feature.files.FilesScreen
import com.adeelit.pdf.feature.files.TrashScreen
import com.adeelit.pdf.feature.home.HomeScreen
import com.adeelit.pdf.feature.imagesepdf.ImagesToPdfScreen
import com.adeelit.pdf.feature.imagesepdf.ImagesToPdfViewModel
import com.adeelit.pdf.feature.merge.MergeScreen
import com.adeelit.pdf.feature.merge.MergeViewModel
import com.adeelit.pdf.feature.ocr.OcrScreen
import com.adeelit.pdf.feature.pdftoword.PdfToWordScreen
import com.adeelit.pdf.feature.onboarding.WelcomeScreen
import com.adeelit.pdf.feature.organize.OrganizeScreen
import com.adeelit.pdf.feature.pdftoimages.PdfToImagesScreen
import com.adeelit.pdf.feature.pagenumbers.PageNumbersScreen
import com.adeelit.pdf.feature.watermark.WatermarkScreen
import com.adeelit.pdf.feature.sign.SignScreen
import com.adeelit.pdf.feature.protect.ProtectScreen
import com.adeelit.pdf.feature.rotate.RotateScreen
import com.adeelit.pdf.feature.scan.ScanScreen
import com.adeelit.pdf.feature.settings.LegalDocumentScreen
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


private sealed class BottomNavItem(
    val titleResId: Int,
    @DrawableRes val selectedIcon: Int,
    @DrawableRes val unselectedIcon: Int
) {
    object Tools : BottomNavItem(R.string.nav_tools, R.drawable.ic_sym_handyman_fill, R.drawable.ic_sym_handyman)
    object Files : BottomNavItem(R.string.nav_files, R.drawable.ic_sym_folder_fill, R.drawable.ic_sym_folder)
    object Settings : BottomNavItem(R.string.nav_settings, R.drawable.ic_sym_settings_fill, R.drawable.ic_sym_settings)
}

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val incomingUriState = mutableStateOf<Uri?>(null)
    private val launchScanState = mutableStateOf(false)
    private var backgroundTimestamp = 0L
    private var isAuthenticating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { mainViewModel.onboardingDone.value == null }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        incomingUriState.value = extractIncomingUri(intent)
        launchScanState.value = intent?.action == ACTION_SCAN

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
            val launchScan by launchScanState

            AdeelPdfTheme(darkTheme = isDarkTheme) {
                MainAppContent(
                    mainViewModel = mainViewModel,
                    incomingUri = incomingUri,
                    launchScan = launchScan,
                    onLaunchScanHandled = { launchScanState.value = false }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppForegroundState.onActivityStarted()
    }

    override fun onStop() {
        super.onStop()
        AppForegroundState.onActivityStopped()
        backgroundTimestamp = System.currentTimeMillis()
    }

    override fun onResume() {
        super.onResume()
        val elapsed = System.currentTimeMillis() - backgroundTimestamp
        if (backgroundTimestamp > 0 && elapsed >= 60_000 && !isAuthenticating) {
            val appLock = mainViewModel.appLockEnabled.value
            val onboarding = mainViewModel.onboardingDone.value == true
            if (appLock && onboarding) {
                mainViewModel.setAppLocked(true)
                triggerAppLockPrompt()
            }
        }
    }

    fun triggerAppLockPrompt() {
        isAuthenticating = true
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = androidx.biometric.BiometricPrompt(this, executor,
            object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    isAuthenticating = false
                    mainViewModel.onAuthenticationSucceeded()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    isAuthenticating = false
                    mainViewModel.onAuthenticationFailedOrCancelled()
                }
                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    mainViewModel.onAuthenticationFailedOrCancelled()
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
        launchScanState.value = intent.action == ACTION_SCAN
    }

    companion object {
        /** Sent by the launcher shortcut and the home-screen widget to open the document scanner. */
        const val ACTION_SCAN = "com.adeelit.pdf.action.SCAN"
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
fun BrandIntroOverlay(onSkip: () -> Unit) {
    val transitionState = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
    val transition = rememberTransition(transitionState, label = "intro")

    val offsetY by transition.animateDp(
        transitionSpec = { androidx.compose.animation.core.tween(700) },
        label = "offset"
    ) { state -> if (state) (-28).dp else 0.dp }

    val alpha by transition.animateFloat(
        transitionSpec = { androidx.compose.animation.core.tween(700) },
        label = "alpha"
    ) { state -> if (state) 1f else 0f }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color(0xFF0F9F6E))
            .clickable { onSkip() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.offset(y = offsetY)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_splash_mark),
                contentDescription = null,
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(120.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Adeel",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        fontSize = 32.sp
                    ),
                    color = androidx.compose.ui.graphics.Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "PDF",
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = androidx.compose.ui.unit.TextUnit(0.3f, androidx.compose.ui.unit.TextUnitType.Em),
                        fontSize = 14.sp
                    ),
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.85f)
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
        ) {
            Text(
                text = "by Adeel IT Solution",
                style = MaterialTheme.typography.bodyMedium,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = alpha * 0.9f)
            )
        }
    }
}

@Composable
fun AppLockedOverlay(onUnlockClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Adeel PDF is locked",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Confirm biometric or device credential to unlock",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(32.dp))
            PrimaryButton(
                text = "Unlock",
                onClick = onUnlockClick
            )
        }
    }
}

@Composable
fun MainAppContent(
    mainViewModel: MainViewModel = hiltViewModel(),
    navController: NavHostController = rememberNavController(),
    incomingUri: Uri? = null,
    launchScan: Boolean = false,
    onLaunchScanHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val appLockEnabled by mainViewModel.appLockEnabled.collectAsStateWithLifecycle(initialValue = false)
    val isAppLocked by mainViewModel.appLocked.collectAsStateWithLifecycle(initialValue = false)
    val isOnboardingDone by mainViewModel.onboardingDone.collectAsStateWithLifecycle()

    var showBrandIntro by remember { mutableStateOf(true) }
    var pendingToolTarget by rememberSaveable { mutableStateOf<String?>(null) }

    val animScale = try {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    } catch (_: Exception) { 1f }

    LaunchedEffect(Unit) {
        if (animScale == 0f) {
            showBrandIntro = false
        } else {
            kotlinx.coroutines.delay(600L)
            showBrandIntro = false
        }
    }

    LaunchedEffect(showBrandIntro, isOnboardingDone, appLockEnabled) {
        if (!showBrandIntro && isOnboardingDone == true && appLockEnabled) {
            mainViewModel.setAppLocked(true)
            (context as? MainActivity)?.triggerAppLockPrompt()
        }
    }

    if (showBrandIntro) {
        BrandIntroOverlay(onSkip = { showBrandIntro = false })
        return
    }

    if (isAppLocked) {
        AppLockedOverlay(
            onUnlockClick = {
                (context as? MainActivity)?.triggerAppLockPrompt()
            }
        )
        return
    }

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

    LaunchedEffect(launchScan) {
        if (launchScan) {
            onLaunchScanHandled()
            navController.navigate(ScanRoute) {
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
                "pdf_to_word" -> {
                    navController.navigate(PdfToWordRoute(initialUri = selectedUri.toString()))
                }
                "organize" -> {
                    navController.navigate(OrganizeRoute(initialUri = selectedUri.toString()))
                }
                "pdf_to_images" -> {
                    navController.navigate(PdfToImagesRoute(initialUri = selectedUri.toString()))
                }
                "page_numbers" -> {
                    navController.navigate(PageNumbersRoute(initialUri = selectedUri.toString()))
                }
                "watermark" -> {
                    navController.navigate(WatermarkRoute(initialUri = selectedUri.toString()))
                }
                "sign" -> {
                    navController.navigate(SignRoute(initialUri = selectedUri.toString()))
                }
                else -> {
                    navController.navigate(ViewerRoute(uriString = selectedUri.toString()))
                }
            }
        }
        pendingToolTarget = null
    }

    val density = LocalDensity.current.density
    val slidePx = (8 * density).toInt()

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = Modifier.fillMaxSize(),
        enterTransition = {
            if (animScale == 0f) androidx.compose.animation.EnterTransition.None
            else fadeIn(animationSpec = tween(180)) + slideInHorizontally(animationSpec = tween(180)) { slidePx }
        },
        exitTransition = {
            if (animScale == 0f) androidx.compose.animation.ExitTransition.None
            else fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { -slidePx }
        },
        popEnterTransition = {
            if (animScale == 0f) androidx.compose.animation.EnterTransition.None
            else fadeIn(animationSpec = tween(180)) + slideInHorizontally(animationSpec = tween(180)) { -slidePx }
        },
        popExitTransition = {
            if (animScale == 0f) androidx.compose.animation.ExitTransition.None
            else fadeOut(animationSpec = tween(180)) + slideOutHorizontally(animationSpec = tween(180)) { slidePx }
        }
    ) {
        composable<HomeRoute> {
            MainPagerScreen(
                onToolClick = { tool ->
                    when (tool.id) {
                        "viewer" -> {
                            pendingToolTarget = "viewer"
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        // Tools that work on one PDF open the system file picker straight away
                        // (no empty "Select a PDF" screen); the picker result opens the tool with the file.
                        "rotate", "split", "compress", "protect", "unlock", "ocr", "organize",
                        "pdf_to_images", "pdf_to_word", "page_numbers", "watermark", "sign" -> {
                            pendingToolTarget = tool.id
                            pdfPickerLauncher.launch("application/pdf")
                        }
                        "merge" -> navController.navigate(MergeRoute())
                        "images_to_pdf" -> navController.navigate(ImagesToPdfRoute)
                        "scan" -> navController.navigate(ScanRoute)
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
                onToolWithUriSelected = { tool, uri ->
                    when (tool.id) {
                        "rotate" -> navController.navigate(RotateRoute(initialUri = uri.toString()))
                        "split" -> navController.navigate(SplitRoute(initialUri = uri.toString()))
                        "compress" -> navController.navigate(CompressRoute(initialUri = uri.toString()))
                        "protect" -> navController.navigate(ProtectRoute(initialUri = uri.toString()))
                        "unlock" -> navController.navigate(UnlockRoute(initialUri = uri.toString()))
                        "ocr" -> navController.navigate(OcrRoute(initialUri = uri.toString()))
                        "pdf_to_word" -> navController.navigate(PdfToWordRoute(initialUri = uri.toString()))
                        "organize" -> navController.navigate(OrganizeRoute(initialUri = uri.toString()))
                        "merge" -> navController.navigate(MergeRoute(initialUri = uri.toString()))
                        "pdf_to_images" -> navController.navigate(PdfToImagesRoute(initialUri = uri.toString()))
                        "page_numbers" -> navController.navigate(PageNumbersRoute(initialUri = uri.toString()))
                        "watermark" -> navController.navigate(WatermarkRoute(initialUri = uri.toString()))
                        "sign" -> navController.navigate(SignRoute(initialUri = uri.toString()))
                        else -> navController.navigate(ViewerRoute(uriString = uri.toString()))
                    }
                },
                onAboutClick = {
                    navController.navigate(AboutRoute)
                },
                onPrivacyClick = {
                    navController.navigate(PrivacyRoute)
                },
                onSignInClick = {
                    navController.navigate(AuthRoute)
                },
                onTrashClick = {
                    navController.navigate(TrashRoute)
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
                onBackClick = { navController.popBackStack() },
                onOpenDocument = { documentId -> navController.navigate(LegalRoute(documentId)) }
            )
        }

        composable<LegalRoute> { backStackEntry ->
            val route: LegalRoute = backStackEntry.toRoute()
            LegalDocumentScreen(
                documentId = route.documentId,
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
                        "pdf_to_word" -> {
                            navController.navigate(PdfToWordRoute(initialUri = targetUri.toString()))
                        }
                        "organize" -> {
                            navController.navigate(OrganizeRoute(initialUri = targetUri.toString()))
                        }
                        "merge" -> {
                            navController.navigate(MergeRoute(initialUri = targetUri.toString()))
                        }
                        "pdf_to_images" -> {
                            navController.navigate(PdfToImagesRoute(initialUri = targetUri.toString()))
                        }
                        "page_numbers" -> {
                            navController.navigate(PageNumbersRoute(initialUri = targetUri.toString()))
                        }
                        "watermark" -> {
                            navController.navigate(WatermarkRoute(initialUri = targetUri.toString()))
                        }
                        "sign" -> {
                            navController.navigate(SignRoute(initialUri = targetUri.toString()))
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

        composable<MergeRoute> { backStackEntry ->
            val route: MergeRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }
            val viewModel: MergeViewModel = hiltViewModel()

            val multiplePdfLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenMultipleDocuments()
            ) { uris ->
                if (uris.isNotEmpty()) {
                    viewModel.addUris(uris)
                }
            }

            MergeScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFilesClick = {
                    multiplePdfLauncher.launch(arrayOf("application/pdf"))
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
                initialUri = initialUri,
                viewModel = viewModel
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
            val viewModel: ImagesToPdfViewModel = hiltViewModel()

            val multipleImageLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickMultipleVisualMedia(200)
            ) { uris ->
                if (uris.isNotEmpty()) {
                    viewModel.addUris(uris)
                }
            }

            ImagesToPdfScreen(
                onBackClick = { navController.popBackStack() },
                onSelectImagesClick = {
                    multipleImageLauncher.launch(
                        PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.ImageOnly
                        )
                    )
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
                viewModel = viewModel
            )
        }

        composable<ScanRoute> {
            ScanScreen(
                onBackClick = { navController.popBackStack() },
                onOpenPdf = { uri ->
                    navController.navigate(ViewerRoute(uriString = uri.toString()))
                },
                onCompressPdf = { uri ->
                    navController.navigate(CompressRoute(initialUri = uri.toString()))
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

        composable<PdfToWordRoute> { backStackEntry ->
            val route: PdfToWordRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            PdfToWordScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "pdf_to_word"
                    pdfPickerLauncher.launch("application/pdf")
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

        composable<PdfToImagesRoute> { backStackEntry ->
            val route: PdfToImagesRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            PdfToImagesScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "pdf_to_images"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri -> ShareHelper.shareUri(context, uri) },
                onOpenOutput = { uri -> navController.navigate(ViewerRoute(uriString = uri.toString())) },
                onHomeClick = { navController.popBackStack(HomeRoute, inclusive = false) },
                initialUri = initialUri
            )
        }

        composable<PageNumbersRoute> { backStackEntry ->
            val route: PageNumbersRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            PageNumbersScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "page_numbers"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri -> ShareHelper.shareUri(context, uri) },
                onOpenOutput = { uri -> navController.navigate(ViewerRoute(uriString = uri.toString())) },
                onHomeClick = { navController.popBackStack(HomeRoute, inclusive = false) },
                initialUri = initialUri
            )
        }

        composable<WatermarkRoute> { backStackEntry ->
            val route: WatermarkRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            WatermarkScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "watermark"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri -> ShareHelper.shareUri(context, uri) },
                onOpenOutput = { uri -> navController.navigate(ViewerRoute(uriString = uri.toString())) },
                onHomeClick = { navController.popBackStack(HomeRoute, inclusive = false) },
                initialUri = initialUri
            )
        }

        composable<SignRoute> { backStackEntry ->
            val route: SignRoute = backStackEntry.toRoute()
            val initialUri = route.initialUri?.let { Uri.parse(it) }

            SignScreen(
                onBackClick = { navController.popBackStack() },
                onSelectFileClick = {
                    pendingToolTarget = "sign"
                    pdfPickerLauncher.launch("application/pdf")
                },
                onShareOutput = { uri -> ShareHelper.shareUri(context, uri) },
                onOpenOutput = { uri -> navController.navigate(ViewerRoute(uriString = uri.toString())) },
                onHomeClick = { navController.popBackStack(HomeRoute, inclusive = false) },
                initialUri = initialUri
            )
        }

        composable<AboutRoute> {
            AboutScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable<TrashRoute> {
            TrashScreen(
                onBackClick = { navController.popBackStack() },
                onOpenFile = { uri -> navController.navigate(ViewerRoute(uriString = uri.toString())) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainPagerScreen(
    onToolClick: (ToolItem) -> Unit,
    onOpenPdfClick: () -> Unit,
    onScanClick: () -> Unit,
    onOpenFile: (Uri) -> Unit,
    onToolWithUriSelected: (ToolItem, Uri) -> Unit = { _, _ -> },
    onAboutClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onSignInClick: () -> Unit = {},
    onTrashClick: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    LaunchedEffect(pagerState.currentPage) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    // Keep all three tabs composed once the first frame is done, so swiping never has to
    // build a tab (Settings/Files) in the middle of a gesture. Startup only composes 1 neighbour.
    var keepAllTabsAlive by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(900)
        keepAllTabsAlive = true
    }

    val bottomItems = listOf(
        BottomNavItem.Tools,
        BottomNavItem.Files,
        BottomNavItem.Settings
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                bottomItems.forEachIndexed { index, item ->
                    val isSelected = pagerState.currentPage == index
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (pagerState.currentPage != index) {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(
                                        index,
                                        animationSpec = tween(250, easing = EaseOut)
                                    )
                                }
                            }
                        },
                        icon = { Icon(painter = painterResource(id = if (isSelected) item.selectedIcon else item.unselectedIcon), contentDescription = null) },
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
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = if (keepAllTabsAlive) 2 else 1,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) { page ->
            when (page) {
                0 -> HomeScreen(
                    onToolClick = onToolClick,
                    onOpenPdfClick = onOpenPdfClick,
                    onScanClick = onScanClick,
                    onAboutClick = onAboutClick,
                    onSignInClick = onSignInClick,
                    onOpenFile = onOpenFile,
                    onToolWithUriSelected = onToolWithUriSelected
                )
                1 -> FilesScreen(
                    onSelectFileClick = onOpenPdfClick,
                    onOpenFile = onOpenFile,
                    onToolSelected = onToolWithUriSelected,
                    onTrashClick = onTrashClick
                )
                2 -> SettingsScreen(
                    onAboutClick = onAboutClick,
                    onPrivacyClick = onPrivacyClick,
                    onSignInClick = onSignInClick,
                    onRecentlyDeletedClick = onTrashClick
                )
            }
        }
    }
}
