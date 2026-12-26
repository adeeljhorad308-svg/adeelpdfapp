package com.adeelit.pdf.feature.scan

import androidx.compose.ui.res.stringResource
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.ConfirmDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.ToolType

/**
 * Scan to PDF with the app's own camera: live document outline, auto-capture when steady,
 * crop, filters and PDF export. Everything happens on the phone.
 */
@Composable
fun ScanScreen(
    onBackClick: () -> Unit,
    onOpenPdf: (Uri) -> Unit,
    onCompressPdf: (Uri) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ScanViewModel = hiltViewModel(),
    session: ScanSessionViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val saveState by viewModel.uiState.collectAsStateWithLifecycle()
    val state by session.state.collectAsStateWithLifecycle()

    var useGoogleScanner by remember { mutableStateOf(false) }
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !askedOnce) {
            askedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            session.clearMessage()
        }
    }

    if (useGoogleScanner) {
        GoogleScanScreen(
            onBackClick = { useGoogleScanner = false; onBackClick() },
            onOpenPdf = onOpenPdf,
            onCompressPdf = onCompressPdf,
            modifier = modifier,
            viewModel = viewModel
        )
        return
    }

    // ---- Saving and result ----
    if (saveState.isSaving) {
        ProcessingScreen(
            title = stringResource(R.string.s_creating_pdf),
            icon = R.drawable.ic_sym_document_scanner,
            progressPercent = saveState.saveProgressPercent,
            statusText = "Saving to Documents/Adeel PDF...",
            onCancelClick = { viewModel.cancelSave() }
        )
        return
    }
    val savedUri = saveState.savedPdfUri
    if (savedUri != null) {
        val jobOutput = JobOutput(
            jobId = "scan_result",
            toolType = ToolType.SCAN,
            outputUri = savedUri,
            localFilePath = savedUri.toString(),
            outputFileName = saveState.fileName,
            pageCount = saveState.pageCount,
            fileSize = saveState.fileSizeBytes,
            executionTimeMs = 0L
        )
        ResultScreen(
            jobOutput = jobOutput,
            title = stringResource(R.string.s_document_saved),
            summaryText = "Documents/Adeel PDF/",
            actionButtonText = "Scan another",
            onOpenClick = { onOpenPdf(savedUri) },
            onShareClick = { ShareHelper.shareUri(context, savedUri) },
            onCompressClick = { onCompressPdf(savedUri) },
            onRenameConfirm = { newName -> viewModel.renameScan(newName) },
            onHomeClick = {
                viewModel.resetState()
                session.reset()
            },
            modifier = modifier
        )
        return
    }
    state.renderProgress?.let { progress ->
        ProcessingScreen(
            title = stringResource(R.string.s_preparing_pages),
            icon = R.drawable.ic_sym_document_scanner,
            progressPercent = progress,
            statusText = "Straightening and cleaning up your pages...",
            onCancelClick = { session.cancelRender() }
        )
        return
    }

    // ---- Camera permission ----
    if (!hasPermission) {
        CameraPermissionContent(
            onAllow = {
                val activity = context as? Activity
                val blocked = askedOnce && activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
                if (blocked) {
                    openAppSettings(context)
                } else {
                    askedOnce = true
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onUseGoogleScanner = { useGoogleScanner = true },
            onBackClick = onBackClick,
            modifier = modifier
        )
        return
    }

    val hasWork = state.pages.isNotEmpty()
    fun leave() {
        if (hasWork) confirmDiscard = true else onBackClick()
    }

    when (state.stage) {
        ScanStage.CAMERA -> {
            BackHandler { leave() }
            ScanCameraContent(
                session = session,
                state = state,
                onClose = { leave() },
                onUseGoogleScanner = { useGoogleScanner = true },
                modifier = modifier
            )
        }
        ScanStage.REVIEW -> {
            BackHandler { if (hasWork) session.backToCamera() else onBackClick() }
            ScanReviewContent(
                session = session,
                state = state,
                onSave = {
                    session.renderAllPages { files, title -> viewModel.createPdfFromPreparedPages(files, title) }
                },
                modifier = modifier
            )
        }
        ScanStage.CROP -> {
            BackHandler { session.closeCrop() }
            ScanCropContent(session = session, state = state, modifier = modifier)
        }
    }

    if (confirmDiscard) {
        ConfirmDialog(
            title = stringResource(R.string.s_discard_this_scan),
            message = stringResource(R.string.s_the_pages_you_scanned_will_be_deleted),
            confirmText = stringResource(R.string.s_discard),
            isDestructive = true,
            onConfirm = {
                confirmDiscard = false
                session.reset()
                onBackClick()
            },
            onDismiss = { confirmDiscard = false }
        )
    }
}

@Composable
private fun CameraPermissionContent(
    onAllow: () -> Unit,
    onUseGoogleScanner: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)
    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = Dimens.SpaceXl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_sym_photo_camera),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(Dimens.IconContainerHero)
        )
        Spacer(Modifier.height(Dimens.SpaceLg))
        Text(
            text = stringResource(R.string.s_allow_camera_to_scan),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Dimens.SpaceSm))
        Text(
            text = stringResource(R.string.s_adeel_pdf_uses_the_camera_only_while_thi),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Dimens.SpaceXl))
        PrimaryButton(text = stringResource(R.string.s_allow_camera), onClick = onAllow)
        Spacer(Modifier.height(Dimens.SpaceSm))
        SecondaryButton(text = stringResource(R.string.s_use_google_scanner_instead), onClick = onUseGoogleScanner)
        Spacer(Modifier.height(Dimens.SpaceSm))
        SecondaryButton(text = stringResource(R.string.s_go_back), onClick = onBackClick)
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
