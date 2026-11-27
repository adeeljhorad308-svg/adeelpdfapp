package com.adeelit.pdf.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelSnackbar
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.ConfirmDialog
import com.adeelit.pdf.core.designsystem.component.OptionChipGroup
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.component.SectionHeader
import com.adeelit.pdf.core.designsystem.component.SettingsGroup
import com.adeelit.pdf.core.designsystem.component.SettingsRow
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

    val googleSignInClient = remember(gso) {
        GoogleSignIn.getClient(context, gso)
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken != null) {
                viewModel.handleGoogleSignInToken(idToken)
            } else {
                Toast.makeText(context, "Sign-In failed: Could not get ID token", Toast.LENGTH_SHORT).show()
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
            // 1. Account Section
            item {
                SectionHeader(title = "Account")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.RadiusLarge),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.SpaceLg),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(Dimens.IconContainerTool)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Dimens.IconLarge)
                                )
                            }
                            Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.userProfile.displayName ?: "Guest User",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val statusText = if (uiState.userProfile.isGuest || uiState.userProfile.email.isNullOrEmpty()) {
                                    "Guest, files stay on this phone"
                                } else {
                                    uiState.userProfile.email ?: "Guest, files stay on this phone"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Action Buttons
                        if (uiState.userProfile.isGuest) {
                            PrimaryButton(
                                text = "Sign in with Google",
                                onClick = {
                                    googleSignInLauncher.launch(googleSignInClient.signInIntent)
                                }
                            )
                        } else {
                            SecondaryButton(
                                text = "Sign Out",
                                onClick = {
                                    googleSignInClient.signOut()
                                    viewModel.signOut()
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // 2. Backup Section
            item {
                SectionHeader(title = "Backup & Data")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.CloudUpload,
                        title = "Local Backup",
                        subtitle = "Export PDF history and preferences to file",
                        onClick = viewModel::performBackup
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.CloudDownload,
                        title = "Restore Backup",
                        subtitle = "Restore PDF history and preferences from file",
                        onClick = viewModel::restoreBackup
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // 3. Privacy Info Section
            item {
                SectionHeader(title = "Privacy & Storage")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.RadiusLarge),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.SpaceMd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.IconStandard)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                        Text(
                            text = "Your PDFs stay on your phone. If you sign in, only your file list and settings are backed up to your account.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // 4. Appearance Section
            item {
                SectionHeader(title = stringResource(id = R.string.settings_section_appearance))
                SettingsGroup {
                    Column(modifier = Modifier.padding(Dimens.SpaceLg)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                            Text(text = stringResource(id = R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                        OptionChipGroup(
                            options = listOf(
                                AppTheme.SYSTEM to stringResource(id = R.string.settings_theme_system),
                                AppTheme.LIGHT to stringResource(id = R.string.settings_theme_light),
                                AppTheme.DARK to stringResource(id = R.string.settings_theme_dark)
                            ),
                            selectedOption = uiState.currentTheme,
                            onOptionSelected = viewModel::setTheme
                        )
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // 5. Storage Section
            item {
                SectionHeader(title = stringResource(id = R.string.settings_section_storage))
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.Folder,
                        title = stringResource(id = R.string.settings_save_location),
                        subtitle = stringResource(id = R.string.settings_save_location_value)
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.CleaningServices,
                        title = stringResource(id = R.string.settings_clear_cache),
                        subtitle = stringResource(id = R.string.settings_clear_cache_desc),
                        onClick = viewModel::showClearCacheDialog
                    )
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // 6. About & Support Section
            item {
                SectionHeader(title = stringResource(id = R.string.settings_section_about))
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
                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }

            // 7. Legal Section
            item {
                SectionHeader(title = "Legal")
                SettingsGroup {
                    SettingsRow(
                        icon = Icons.Default.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "How your data is protected on your device",
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://adeelit.com/privacy-policy"))
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "Could not open privacy policy link", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingsRow(
                        icon = Icons.Default.Gavel,
                        title = "Terms of Service",
                        subtitle = "Terms and conditions for using Adeel PDF",
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://adeelit.com/terms"))
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "Could not open terms link", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }
        }
    }
}
