package com.adeelit.pdf.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import coil3.compose.AsyncImage
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.*
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.data.repository.AppTheme

@Composable
fun SettingsScreen(
    onAboutClick: () -> Unit,
    onPrivacyClick: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportLocalBackup(it) }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.confirmAndRestoreLocalBackup(it) }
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
            Column(
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (!uiState.userProfile.photoUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = uiState.userProfile.photoUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = uiState.userProfile.displayName?.take(2)?.uppercase() ?: "US"
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = uiState.userProfile.displayName ?: "University Student",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = uiState.userProfile.email ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(Dimens.SpaceSm))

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

    if (uiState.showRestoreConfirmDialog) {
        ConfirmDialog(
            title = "Restore Backup?",
            message = "This will replace your current history database with the backup file. Are you sure you want to proceed?",
            confirmText = "Restore",
            onConfirm = viewModel::performRestore,
            onDismiss = viewModel::dismissRestoreDialog,
            isDestructive = true
        )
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
                            if (uiState.userProfile.isGuest) {
                                onSignInClick()
                            } else {
                                viewModel.showAccountDetailsDialog()
                            }
                        },
                    shape = RoundedCornerShape(Dimens.RadiusLarge),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.SpaceLg)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!uiState.userProfile.photoUrl.isNullOrEmpty()) {
                                AsyncImage(
                                    model = uiState.userProfile.photoUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val initials = uiState.userProfile.displayName?.take(2)?.uppercase() ?: "US"
                                    Text(
                                        text = if (uiState.userProfile.isGuest) "G" else initials,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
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
                                val statusColor = when {
                                    uiState.userProfile.isGuest -> MaterialTheme.colorScheme.onSurfaceVariant
                                    uiState.backupStatusText.contains("failed", ignoreCase = true) -> MaterialTheme.colorScheme.error
                                    uiState.backupStatusText.contains("Backed up", ignoreCase = true) -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(
                                    text = backupText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    modifier = if (uiState.backupStatusText.contains("failed", ignoreCase = true)) {
                                        Modifier.clickable { viewModel.performCloudSync() }
                                    } else {
                                        Modifier
                                    }
                                )
                            }
                            if (!uiState.userProfile.isGuest) {
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (uiState.userProfile.isGuest) {
                            Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                            SecondaryButton(
                                text = "Sign in",
                                onClick = onSignInClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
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
                        subtitle = uiState.cacheSizeText,
                        onClick = viewModel::showClearCacheDialog,
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // BACKUP & RESTORE
            item {
                SectionHeader(title = "BACKUP & RESTORE")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Backup,
                        title = "Export Backup",
                        subtitle = "Save a ZIP backup of history and settings",
                        onClick = {
                            exportBackupLauncher.launch("adeel_pdf_backup_${System.currentTimeMillis()}.zip")
                        },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.Restore,
                        title = "Restore Backup",
                        subtitle = "Restore history and settings from backup file",
                        onClick = {
                            restoreBackupLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*"))
                        },
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // PRIVACY & SECURITY
            item {
                SectionHeader(title = "PRIVACY & SECURITY")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Lock,
                        title = "App Lock",
                        subtitle = "Biometric prompt on app open",
                        trailingContent = {
                            Switch(
                                checked = uiState.appLockEnabled,
                                onCheckedChange = { viewModel.setAppLockEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                                )
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.Shield,
                        title = "Privacy & Data",
                        subtitle = "How your data is handled on-device",
                        onClick = onPrivacyClick,
                        showChevron = true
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
