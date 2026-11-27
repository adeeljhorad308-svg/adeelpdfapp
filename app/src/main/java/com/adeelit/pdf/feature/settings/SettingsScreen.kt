package com.adeelit.pdf.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.*
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.data.repository.AppTheme
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException

@Composable
fun SettingsScreen(
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val gso = remember {
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
    }
    val googleSignInClient = remember(gso) { GoogleSignIn.getClient(context, gso) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                viewModel.handleGoogleSignInToken(idToken)
            }
        } catch (e: ApiException) {
            Toast.makeText(context, "Sign-In failed (${e.statusCode})", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearUserMessage()
        }
    }

    if (uiState.showClearCacheDialog) {
        ConfirmDialog(
            title = stringResource(id = R.string.settings_clear_cache),
            message = stringResource(id = R.string.settings_clear_cache_desc),
            onConfirm = viewModel::clearCache,
            onDismiss = viewModel::dismissClearCacheDialog
        )
    }

    if (uiState.showThemeDialog) {
        AdeelDialog(
            title = stringResource(id = R.string.settings_theme),
            onDismissRequest = viewModel::dismissThemeDialog,
            dismissText = "Cancel",
            confirmText = null,
            onConfirm = null
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
                listOf(
                    AppTheme.SYSTEM to stringResource(id = R.string.settings_theme_system),
                    AppTheme.LIGHT to stringResource(id = R.string.settings_theme_light),
                    AppTheme.DARK to stringResource(id = R.string.settings_theme_dark)
                ).forEach { (theme, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setTheme(theme) }
                            .padding(vertical = Dimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.currentTheme == theme,
                            onClick = { viewModel.setTheme(theme) }
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (uiState.showSignOutDialog) {
        AdeelDialog(
            title = "Sign Out?",
            message = "Your files stay safely on this phone.",
            onDismissRequest = viewModel::dismissSignOutDialog,
            confirmText = "Sign Out",
            onConfirm = viewModel::signOut
        )
    }

    if (uiState.showDeleteAccountDialog) {
        AdeelDialog(
            title = "Delete Account?",
            message = "This will permanently delete your university account data and backups. Local files on your phone will remain intact.",
            onDismissRequest = viewModel::dismissDeleteAccountDialog,
            confirmText = "Delete Account",
            onConfirm = viewModel::deleteAccount,
            isDestructive = true
        )
    }

    if (uiState.showAccountDetailsDialog) {
        AdeelDialog(
            title = "University Account",
            message = uiState.userProfile.email ?: "",
            onDismissRequest = viewModel::dismissAccountDetailsDialog,
            confirmText = null,
            dismissText = "Close"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)) {
                SecondaryButton(
                    text = "Sign Out",
                    onClick = {
                        viewModel.dismissAccountDetailsDialog()
                        viewModel.showSignOutDialog()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.dismissAccountDetailsDialog()
                        viewModel.showDeleteAccountDialog()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete Account", color = MaterialTheme.colorScheme.onError)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            AdeelTopBar(title = stringResource(id = R.string.settings_title))
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                snackbar = { data -> AdeelSnackbar(snackbarData = data) }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 80.dp, start = Dimens.SpaceLg, end = Dimens.SpaceLg, top = Dimens.SpaceLg)
        ) {
            // Account Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!uiState.userProfile.isGuest) {
                                viewModel.showAccountDetailsDialog()
                            } else {
                                googleSignInLauncher.launch(googleSignInClient.signInIntent)
                            }
                        },
                    shape = RoundedCornerShape(Dimens.RadiusLarge),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLg),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.userProfile.displayName ?: "University Student",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val emailOrPrompt = if (uiState.userProfile.isGuest || uiState.userProfile.email.isNullOrEmpty()) {
                                "Sign in with your university account"
                            } else {
                                uiState.userProfile.email!!
                            }
                            Text(
                                text = emailOrPrompt,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val backupText = if (uiState.userProfile.isGuest) {
                                "Local mode · Files stay on phone"
                            } else {
                                uiState.backupStatusText
                            }
                            Text(
                                text = backupText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (uiState.userProfile.isGuest) {
                            Button(
                                onClick = { googleSignInLauncher.launch(googleSignInClient.signInIntent) },
                                shape = RoundedCornerShape(Dimens.RadiusPill),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Text("Sign in", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // GENERAL
            item {
                SectionHeader(title = "GENERAL")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Palette,
                        title = stringResource(id = R.string.settings_theme),
                        subtitle = when (uiState.currentTheme) {
                            AppTheme.SYSTEM -> stringResource(id = R.string.settings_theme_system)
                            AppTheme.LIGHT -> stringResource(id = R.string.settings_theme_light)
                            AppTheme.DARK -> stringResource(id = R.string.settings_theme_dark)
                        },
                        onClick = viewModel::showThemeDialog,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.Folder,
                        title = stringResource(id = R.string.settings_save_location),
                        subtitle = stringResource(id = R.string.settings_save_location_value)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.CleaningServices,
                        title = stringResource(id = R.string.settings_clear_cache),
                        subtitle = "12.4 MB temporary files",
                        onClick = viewModel::showClearCacheDialog,
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // PRIVACY & SECURITY
            item {
                SectionHeader(title = "PRIVACY & SECURITY")
                SettingsGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                            Column {
                                Text(text = "App Lock", style = MaterialTheme.typography.bodyLarge)
                                Text(text = "Biometric prompt on app open", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(
                            checked = uiState.appLockEnabled,
                            onCheckedChange = { viewModel.setAppLockEnabled(it) }
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.Shield,
                        title = "Privacy & Data",
                        subtitle = "How your data is handled on-device",
                        onClick = {
                            Toast.makeText(context, "All processing occurs strictly on your device.", Toast.LENGTH_SHORT).show()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "adeelit.com/privacy-policy",
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://adeelit.com/privacy-policy")))
                            } catch (_: ActivityNotFoundException) {}
                        },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.Gavel,
                        title = "Terms of Service",
                        subtitle = "adeelit.com/terms",
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://adeelit.com/terms")))
                            } catch (_: ActivityNotFoundException) {}
                        },
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // ABOUT
            item {
                SectionHeader(title = "ABOUT")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Info,
                        title = stringResource(id = R.string.settings_about_app),
                        subtitle = "Version 1.1.0",
                        onClick = onAboutClick,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.Email,
                        title = stringResource(id = R.string.settings_contact_support),
                        subtitle = stringResource(id = R.string.company_email),
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:${context.getString(R.string.company_email)}")
                                putExtra(Intent.EXTRA_SUBJECT, "Support: Adeel PDF")
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {}
                        }
                    )
                }
            }
        }
    }
}
