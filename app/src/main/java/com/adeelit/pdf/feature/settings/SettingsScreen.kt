package com.adeelit.pdf.feature.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adeelit.pdf.BuildConfig
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AccountAvatar
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.AdeelSnackbar
import com.adeelit.pdf.core.designsystem.component.AdeelSwitch
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.ConfirmDialog
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.component.SectionHeader
import com.adeelit.pdf.core.designsystem.component.SettingsGroup
import com.adeelit.pdf.core.designsystem.component.SettingsRow
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.scan.ScanFilter
import com.adeelit.pdf.core.scan.ScanQuality
import com.adeelit.pdf.data.repository.AppTheme
import com.adeelit.pdf.widget.ScanPinHelper
import androidx.compose.material3.SnackbarHost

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
    val scanner by viewModel.scannerSettings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var scanDialog by remember { mutableStateOf<ScannerDialog?>(null) }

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
            viewModel.showMessage("Notifications are blocked. Allow them in your phone's settings to get task alerts.")
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearUserMessage()
        }
    }

    SettingsDialogs(
        uiState = uiState,
        scanner = scanner,
        scanDialog = scanDialog,
        onScanDialogChange = { scanDialog = it },
        viewModel = viewModel
    )

    Scaffold(
        topBar = { AdeelTopBar(title = stringResource(id = R.string.settings_title)) },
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
            contentPadding = PaddingValues(
                start = Dimens.SpaceLg,
                end = Dimens.SpaceLg,
                top = Dimens.SpaceLg,
                bottom = 96.dp
            )
        ) {
            item { AccountCard(uiState, onSignInClick, viewModel::showAccountDetailsDialog) }

            item {
                SettingsSection("BACKUP") {
                    if (uiState.backupPhase == BackupPhase.SIGNED_OUT) {
                        SettingsRow(
                            icon = R.drawable.ic_sym_cloud_off,
                            title = "Automatic backup is off",
                            subtitle = "Sign in with your university account to keep your file list and settings safe, " +
                                "and get them back on a new phone",
                            onClick = onSignInClick,
                            showChevron = true
                        )
                    } else {
                        SettingsRow(
                            icon = if (uiState.backupPhase == BackupPhase.FAILED) R.drawable.ic_sym_cloud_off else R.drawable.ic_sym_cloud_done,
                            title = "Automatic backup",
                            subtitle = uiState.backupStatusText
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(
                            icon = R.drawable.ic_sym_cloud_sync,
                            title = "Back up now",
                            subtitle = "Needs an internet connection",
                            onClick = { if (!uiState.isBackupRunning) viewModel.performCloudSync() },
                            trailingContent = if (uiState.isBackupRunning) {
                                {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            } else null
                        )
                    }
                }
                SectionNote(
                    if (uiState.backupPhase == BackupPhase.SIGNED_OUT) {
                        "Your PDFs always stay on your phone."
                    } else {
                        "Only your file list and settings are backed up, never your PDFs."
                    }
                )
            }

            item {
                SettingsSection("GENERAL") {
                    SettingsRow(
                        icon = R.drawable.ic_sym_palette,
                        title = stringResource(id = R.string.settings_theme),
                        subtitle = themeLabel(uiState.currentTheme),
                        onClick = viewModel::showThemeDialog,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_notifications,
                        title = "Task alerts",
                        subtitle = if (notificationsOn) {
                            "Tell me when a task finishes while I'm away"
                        } else {
                            "Off. You won't be told when a task finishes."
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
                        icon = R.drawable.ic_sym_tune,
                        title = "Notification settings",
                        subtitle = "Sound and channels in your phone's settings",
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
            }

            item {
                SettingsSection("SCANNER") {
                    SettingsRow(
                        icon = R.drawable.ic_sym_document_scanner,
                        title = "Auto capture",
                        subtitle = if (scanner.autoCapture) {
                            "Takes the photo when the document is steady"
                        } else {
                            "Off. You press the shutter and set the corners."
                        },
                        trailingContent = {
                            AdeelSwitch(checked = scanner.autoCapture, onCheckedChange = viewModel::setScanAutoCapture)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_high_quality,
                        title = "PDF quality",
                        subtitle = "${scanner.quality.label} · ${scanner.quality.description}",
                        onClick = { scanDialog = ScannerDialog.QUALITY },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_palette,
                        title = "Default filter",
                        subtitle = scanner.filter.label,
                        onClick = { scanDialog = ScannerDialog.FILTER },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_apps,
                        title = "Add scan widget",
                        subtitle = "One tap on your home screen opens the scanner",
                        onClick = {
                            if (!ScanPinHelper.requestWidget(context)) {
                                viewModel.showMessage("Your launcher cannot add widgets from here. Long-press the home screen, choose Widgets, then Adeel PDF.")
                            }
                        },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_open_in_new,
                        title = "Add scan shortcut",
                        subtitle = "Put a Scan icon on your home screen",
                        onClick = {
                            if (!ScanPinHelper.requestShortcut(context)) {
                                viewModel.showMessage("Your launcher cannot add shortcuts from here. Long-press the Adeel PDF icon and drag Scan to the home screen.")
                            }
                        },
                        showChevron = true
                    )
                }
            }

            item {
                SettingsSection("STORAGE") {
                    SettingsRow(
                        icon = R.drawable.ic_sym_folder,
                        title = stringResource(id = R.string.settings_save_location),
                        subtitle = "Documents/Adeel PDF · Tap to open",
                        onClick = {
                            if (!openSaveFolder(context)) {
                                viewModel.showMessage("Open the Files app and look in Documents > Adeel PDF.")
                            }
                        },
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_delete,
                        title = "Recently Deleted",
                        subtitle = "Restore deleted files within 30 days",
                        onClick = onRecentlyDeletedClick,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_cleaning_services,
                        title = "Clear temporary files",
                        subtitle = uiState.cacheSizeText,
                        onClick = viewModel::showClearCacheDialog,
                        showChevron = true
                    )
                }
            }

            item {
                SettingsSection("SECURITY") {
                    SettingsRow(
                        icon = R.drawable.ic_sym_lock,
                        title = "App lock",
                        subtitle = "Ask for fingerprint, face or screen lock when the app opens",
                        trailingContent = {
                            AdeelSwitch(
                                checked = uiState.appLockEnabled,
                                onCheckedChange = { viewModel.setAppLockEnabled(it) }
                            )
                        }
                    )
                }
            }

            item {
                SettingsSection("ABOUT") {
                    SettingsRow(
                        icon = R.drawable.ic_sym_info,
                        title = stringResource(id = R.string.settings_about_app),
                        subtitle = "Version ${BuildConfig.VERSION_NAME}",
                        onClick = onAboutClick,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_shield,
                        title = "Privacy and legal",
                        subtitle = "Privacy Policy, Terms of Service, permissions, licenses",
                        onClick = onPrivacyClick,
                        showChevron = true
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = R.drawable.ic_sym_mail,
                        title = "Contact support",
                        subtitle = stringResource(id = R.string.company_email),
                        onClick = {
                            if (!sendSupportEmail(context)) {
                                viewModel.showMessage("No email app found. Write to ${context.getString(R.string.company_email)}.")
                            }
                        },
                        showChevron = true
                    )
                    val website = stringResource(id = R.string.company_website)
                    if (website.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        SettingsRow(
                            icon = R.drawable.ic_sym_open_in_new,
                            title = "Website",
                            subtitle = website.removePrefix("https://").removeSuffix("/"),
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(website)))
                                } catch (_: ActivityNotFoundException) {
                                    viewModel.showMessage("No browser found.")
                                }
                            },
                            showChevron = true
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Adeel PDF ${BuildConfig.VERSION_NAME}\nMade by ${stringResource(id = R.string.company_name)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Dimens.SpaceXl)
                )
            }
        }
    }
}

private enum class ScannerDialog { QUALITY, FILTER }

@Composable
private fun themeLabel(theme: AppTheme): String = when (theme) {
    AppTheme.SYSTEM -> stringResource(id = R.string.settings_theme_system)
    AppTheme.LIGHT -> stringResource(id = R.string.settings_theme_light)
    AppTheme.DARK -> stringResource(id = R.string.settings_theme_dark)
}

/** A titled group of rows with the spacing the whole screen uses. */
@Composable
private fun SettingsSection(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(top = Dimens.SpaceMd)) {
        SectionHeader(title = title, modifier = Modifier.semantics { heading() })
        Spacer(modifier = Modifier.height(8.dp))
        SettingsGroup(content = content)
    }
}

@Composable
private fun SectionNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = Dimens.SpaceXs, vertical = Dimens.SpaceSm)
    )
}

@Composable
private fun AccountCard(uiState: SettingsUiState, onSignInClick: () -> Unit, onShowAccount: () -> Unit) {
    val isGuest = uiState.userProfile.isGuest
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (isGuest) onSignInClick() else onShowAccount() },
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(Dimens.SpaceLg)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AccountAvatar(userProfile = uiState.userProfile, size = 48.dp)
                Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.userProfile.displayName ?: "University student",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isGuest || uiState.userProfile.email.isNullOrEmpty()) {
                            "Sign in with your university account"
                        } else {
                            uiState.userProfile.email.orEmpty()
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = when {
                            isGuest -> "Guest mode · Files stay on this phone"
                            uiState.backupPhase == BackupPhase.UP_TO_DATE -> "Automatic backup is on"
                            else -> uiState.backupStatusText
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = when (uiState.backupPhase) {
                            BackupPhase.FAILED -> MaterialTheme.colorScheme.error
                            BackupPhase.UP_TO_DATE -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (!isGuest) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_sym_chevron_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (isGuest) {
                Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                SecondaryButton(
                    text = "Sign in",
                    onClick = onSignInClick,
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsDialogs(
    uiState: SettingsUiState,
    scanner: ScannerSettings,
    scanDialog: ScannerDialog?,
    onScanDialogChange: (ScannerDialog?) -> Unit,
    viewModel: SettingsViewModel
) {
    if (uiState.showClearCacheDialog) {
        ConfirmDialog(
            title = "Clear temporary files?",
            message = "This frees space used by previews and unfinished work. Your saved PDFs are not touched.",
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
                AppTheme.entries.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setTheme(theme) }
                            .padding(vertical = Dimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = uiState.currentTheme == theme, onClick = { viewModel.setTheme(theme) })
                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                        Text(text = themeLabel(theme), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (scanDialog == ScannerDialog.QUALITY) {
        AdeelDialog(
            title = "PDF quality",
            message = "Long scans are kept under about 90 MB automatically.",
            onDismissRequest = { onScanDialogChange(null) },
            dismissText = "Close",
            confirmText = null,
            onConfirm = null
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                ScanQuality.entries.forEach { quality ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setScanQuality(quality); onScanDialogChange(null) }
                            .padding(vertical = Dimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = scanner.quality == quality,
                            onClick = { viewModel.setScanQuality(quality); onScanDialogChange(null) }
                        )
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

    if (scanDialog == ScannerDialog.FILTER) {
        AdeelDialog(
            title = "Default filter",
            message = "Used for new pages. You can change it for each page while reviewing.",
            onDismissRequest = { onScanDialogChange(null) },
            dismissText = "Close",
            confirmText = null,
            onConfirm = null
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
                ScanFilter.entries.forEach { filter ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.setScanFilter(filter); onScanDialogChange(null) }
                            .padding(vertical = Dimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = scanner.filter == filter,
                            onClick = { viewModel.setScanFilter(filter); onScanDialogChange(null) }
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                        Text(text = filter.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }

    if (uiState.showSignOutDialog) {
        AdeelDialog(
            title = "Sign out?",
            message = "Your files stay safely on this phone. Backup stops until you sign in again.",
            onDismissRequest = viewModel::dismissSignOutDialog,
            confirmText = "Sign out",
            onConfirm = viewModel::signOut
        )
    }

    if (uiState.showDeleteAccountDialog) {
        AdeelDialog(
            title = "Delete account?",
            message = "This permanently deletes your account and your backup (file list and settings). " +
                "Files on your phone are not touched.",
            onDismissRequest = viewModel::dismissDeleteAccountDialog,
            confirmText = "Delete account",
            onConfirm = viewModel::deleteAccount,
            isDestructive = true
        )
    }

    if (uiState.showAccountDetailsDialog) {
        AccountDetailsDialog(uiState, viewModel)
    }
}

@Composable
private fun AccountDetailsDialog(uiState: SettingsUiState, viewModel: SettingsViewModel) {
    AdeelDialog(
        title = "University account",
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
                    modifier = Modifier.size(64.dp).clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.userProfile.displayName?.take(2)?.uppercase() ?: "US",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = uiState.userProfile.displayName ?: "University student",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceSm))
            SecondaryButton(
                text = "Sign out",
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
                Text("Delete account", color = MaterialTheme.colorScheme.onError)
            }
        }
    }
}

/** Opens a new email to support with the app and phone model filled in, which is what support needs first. */
private fun sendSupportEmail(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:${context.getString(R.string.company_email)}")
        putExtra(Intent.EXTRA_SUBJECT, "Adeel PDF support")
        putExtra(
            Intent.EXTRA_TEXT,
            "\n\n---\nApp ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}"
        )
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}

/** Opens Documents/Adeel PDF in the system Files app. Returns false when no app can show it. */
private fun openSaveFolder(context: Context): Boolean {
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
