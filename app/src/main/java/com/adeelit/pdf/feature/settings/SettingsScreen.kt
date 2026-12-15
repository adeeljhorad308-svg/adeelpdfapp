package com.adeelit.pdf.feature.settings
import androidx.compose.ui.res.painterResource

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.adeelit.pdf.BuildConfig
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
    onRecentlyDeletedClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var permissionTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        permissionTick++
        onPauseOrDispose { }
    }
    val hasNotificationPermission = remember(permissionTick) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
    val notificationsOn = uiState.notificationsEnabled && hasNotificationPermission

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionTick++
        if (granted) {
            viewModel.setNotifyOnComplete(true)
        } else {
            viewModel.showMessage("Notifications are blocked. Allow them in Android settings to get task alerts.")
        }
    }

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

    val scanner by viewModel.scannerSettings.collectAsStateWithLifecycle()
    var scanDialog by remember { mutableStateOf<String?>(null) }

    if (scanDialog == "quality") {
        AdeelDialog(
            title = "PDF quality",
            message = "Long scans are kept under about 90 MB automatically.",
            onDismissRequest = { scanDialog = null },
            dismissText = "Close",
            confirmText = null,
            onConfirm = null
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                com.adeelit.pdf.core.scan.ScanQuality.entries.forEach { quality ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setScanQuality(quality); scanDialog = null }
                            .padding(vertical = Dimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = scanner.quality == quality, onClick = { viewModel.setScanQuality(quality); scanDialog = null })
                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                        Column {
                            Text(text = quality.label, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = quality.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (scanDialog == "filter") {
        AdeelDialog(
            title = "Default filter",
            message = "Used for new pages. You can change it for each page while reviewing.",
            onDismissRequest = { scanDialog = null },
            dismissText = "Close",
            confirmText = null,
            onConfirm = null
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                com.adeelit.pdf.core.scan.ScanFilter.entries.forEach { filter ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setScanFilter(filter); scanDialog = null }
                            .padding(vertical = Dimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = scanner.filter == filter, onClick = { viewModel.setScanFilter(filter); scanDialog = null })
                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                        Text(text = filter.label, style = MaterialTheme.typography.bodyLarge)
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
                if (!uiState.userProfile.provider.isNullOrBlank()) {
                    Text(
                        text = "Provider: ${uiState.userProfile.provider}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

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
                            AccountAvatar(
                                userProfile = uiState.userProfile,
                                size = 48.dp
                            )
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
                                if (!uiState.userProfile.isGuest && !uiState.userProfile.provider.isNullOrBlank()) {
                                    Text(
                                        text = "Provider: ${uiState.userProfile.provider}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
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
                                    painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_chevron_right),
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

            // PREFERENCES
            item {
                SectionHeader(title = "PREFERENCES")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_palette,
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
                        icon = com.adeelit.pdf.R.drawable.ic_sym_notifications,
                        title = "Task alerts",
                        subtitle = if (notificationsOn) {
                            "Notify me when a task finishes while I'm away"
                        } else {
                            "Off · You won't be notified"
                        },
                        trailingContent = {
                            AdeelSwitch(
                                checked = notificationsOn,
                                onCheckedChange = { enable ->
                                    if (enable && !hasNotificationPermission) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    } else {
                                        viewModel.setNotifyOnComplete(enable)
                                    }
                                }
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_tune,
                        title = "Notification settings",
                        subtitle = "Sound and channels in Android settings",
                        onClick = {
                            val intent = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                viewModel.showMessage("Could not open notification settings.")
                            }
                        },
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // SCANNER
            item {
                SectionHeader(title = "SCANNER")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_document_scanner,
                        title = "Auto capture",
                        subtitle = if (scanner.autoCapture) {
                            "Takes the photo when a document is steady"
                        } else {
                            "Off · You press the shutter and set the corners"
                        },
                        trailingContent = {
                            AdeelSwitch(checked = scanner.autoCapture, onCheckedChange = viewModel::setScanAutoCapture)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_high_quality,
                        title = "PDF quality",
                        subtitle = "${scanner.quality.label} · ${scanner.quality.description}",
                        onClick = { scanDialog = "quality" },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_palette,
                        title = "Default filter",
                        subtitle = scanner.filter.label,
                        onClick = { scanDialog = "filter" },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_apps,
                        title = "Add scan widget",
                        subtitle = "One tap on your home screen opens the scanner",
                        onClick = {
                            if (!com.adeelit.pdf.widget.ScanPinHelper.requestWidget(context)) {
                                viewModel.showMessage("Your launcher cannot add widgets from here. Long-press the home screen, choose Widgets, then Adeel PDF.")
                            }
                        },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_open_in_new,
                        title = "Add scan shortcut",
                        subtitle = "Put a Scan icon on your home screen",
                        onClick = {
                            if (!com.adeelit.pdf.widget.ScanPinHelper.requestShortcut(context)) {
                                viewModel.showMessage("Your launcher cannot add shortcuts from here. Long-press the Adeel PDF icon and drag Scan to the home screen.")
                            }
                        },
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // FILES & STORAGE
            item {
                SectionHeader(title = "FILES & STORAGE")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_folder,
                        title = stringResource(id = R.string.settings_save_location),
                        subtitle = "Documents/Adeel PDF · Tap to open the folder",
                        onClick = {
                            if (!openSaveFolder(context)) {
                                viewModel.showMessage("Open the Files app and look in Documents > Adeel PDF.")
                            }
                        },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_delete,
                        title = "Recently Deleted",
                        subtitle = "View and restore deleted files",
                        onClick = onRecentlyDeletedClick,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_cleaning_services,
                        title = stringResource(id = R.string.settings_clear_cache),
                        subtitle = uiState.cacheSizeText,
                        onClick = viewModel::showClearCacheDialog,
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // CLOUD BACKUP (automatic, university account)
            item {
                SectionHeader(title = "CLOUD BACKUP")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    if (uiState.userProfile.isGuest) {
                        SettingsRow(
                            icon = com.adeelit.pdf.R.drawable.ic_sym_cloud_off,
                            title = "Automatic backup is off",
                            subtitle = "Sign in with your university account to back up your file list and restore it on a new phone",
                            onClick = onSignInClick,
                            showChevron = true
                        )
                    } else {
                        SettingsRow(
                            icon = if (uiState.backupStatusText.contains("failed", ignoreCase = true)) {
                                com.adeelit.pdf.R.drawable.ic_sym_cloud_off
                            } else {
                                com.adeelit.pdf.R.drawable.ic_sym_cloud_done
                            },
                            title = "Automatic backup",
                            subtitle = uiState.backupStatusText + " · Your file list only, never the files"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(
                            icon = com.adeelit.pdf.R.drawable.ic_sym_cloud_sync,
                            title = "Back up now",
                            subtitle = if (uiState.isBackupRunning) "Backing up…" else "Needs an internet connection",
                            onClick = { if (!uiState.isBackupRunning) viewModel.performCloudSync() }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // BACKUP FILE (manual export / import)
            item {
                SectionHeader(title = "BACKUP FILE")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_cloud_upload,
                        title = "Export backup file",
                        subtitle = "Save your history and settings as a ZIP file you keep",
                        onClick = {
                            exportBackupLauncher.launch("adeel_pdf_backup_${System.currentTimeMillis()}.zip")
                        },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_history,
                        title = "Import backup file",
                        subtitle = "Replace your history and settings from a ZIP backup",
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
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_lock,
                        title = "App Lock",
                        subtitle = "Ask for fingerprint, face or screen lock on open",
                        trailingContent = {
                            AdeelSwitch(
                                checked = uiState.appLockEnabled,
                                onCheckedChange = { viewModel.setAppLockEnabled(it) }
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_shield,
                        title = "Privacy & legal",
                        subtitle = "Privacy Policy, Terms of Service, permissions",
                        onClick = onPrivacyClick,
                        showChevron = true
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // ABOUT
            item {
                SectionHeader(title = "ABOUT")
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_info,
                        title = stringResource(id = R.string.settings_about_app),
                        subtitle = "Version ${BuildConfig.VERSION_NAME}",
                        onClick = onAboutClick,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = com.adeelit.pdf.R.drawable.ic_sym_mail,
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
                }            }
        }
    }
}

/** Opens Documents/Adeel PDF in the system Files app. Returns false when no app can show it. */
private fun openSaveFolder(context: android.content.Context): Boolean {
    val folderUri = Uri.parse(
        "content://com.android.externalstorage.documents/document/primary%3ADocuments%2FAdeel%20PDF"
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(folderUri, "vnd.android.document/directory")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
