package com.adeelit.pdf.feature.scan

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultCard
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.designsystem.theme.StatusSuccess
import com.adeelit.pdf.core.files.ShareHelper
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

@Composable
fun ScanScreen(
    onBackClick: () -> Unit,
    onOpenPdf: (Uri) -> Unit,
    onCompressPdf: (Uri) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ScanViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasLaunchedScanner by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val scanningResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pages = scanningResult?.pages
            val pdf = scanningResult?.pdf

            if (pages != null && pages.isNotEmpty()) {
                val imageUris = pages.map { it.imageUri }
                viewModel.createMultiPagePdfFromScan(imageUris)
            } else if (pdf != null) {
                val count = pdf.pageCount
                viewModel.processAndSaveScan(pdf.uri, count)
            } else {
                onBackClick()
            }
        } else {
            // User cancelled camera scan
            onBackClick()
        }
    }

    fun launchMlKitScanner() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(50)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()

        val activity = context as? Activity
        if (activity == null) {
            onBackClick()
            return
        }

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    context,
                    "Connect to the internet once to set up the scanner",
                    Toast.LENGTH_LONG
                ).show()
                onBackClick()
            }
    }

    LaunchedEffect(uiState.savedPdfUri, uiState.isSaving) {
        if (uiState.savedPdfUri == null && !uiState.isSaving && !hasLaunchedScanner) {
            hasLaunchedScanner = true
            launchMlKitScanner()
        }
    }

    if (uiState.isSaving) {
        ProcessingScreen(
            title = "Generating Document",
            progressPercent = uiState.saveProgressPercent,
            statusText = "Saving to Documents/Adeel PDF...",
            onCancelClick = { viewModel.cancelSave() }
        )
        return
    }

    // Result View after Document Creation
    Scaffold(
        topBar = {
            AdeelTopBar(
                title = "Scan Result",
                onBackClick = onBackClick
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.SpaceLg)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
        ) {
            val savedUri = uiState.savedPdfUri
            if (savedUri != null) {
                ResultCard(
                    title = "Document Scanned & Saved!",
                    fileName = uiState.fileName,
                    fileSizeText = uiState.fileSizeText,
                    pageCount = uiState.pageCount,
                    summaryText = "Saved in Documents/Adeel PDF/"
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.RadiusMedium),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.SpaceMd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(Dimens.IconStandard)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                        Text(
                            text = "Location: ${uiState.savedFolderText}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceSm))

                PrimaryButton(
                    text = "Open PDF",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenPdf(savedUri)
                    }
                )

                SecondaryButton(
                    text = "Share PDF",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        ShareHelper.shareUri(context, savedUri)
                    }
                )

                SecondaryButton(
                    text = "Compress PDF",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCompressPdf(savedUri)
                    }
                )

                SecondaryButton(
                    text = "Rename PDF",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showRenameDialog = true
                    }
                )

                SecondaryButton(
                    text = "Scan Another Document",
                    onClick = {
                        hasLaunchedScanner = false
                        viewModel.resetState()
                    }
                )
            }
        }
    }

    if (showRenameDialog) {
        var newNameInput by remember { mutableStateOf(uiState.fileName.substringBeforeLast('.')) }
        AdeelDialog(
            title = "Rename PDF",
            onDismissRequest = { showRenameDialog = false },
            onConfirm = {
                if (newNameInput.isNotBlank()) {
                    val fullNewName = if (newNameInput.endsWith(".pdf", ignoreCase = true)) newNameInput else "$newNameInput.pdf"
                    viewModel.renameScan(fullNewName)
                    showRenameDialog = false
                }
            },
            confirmText = "Rename",
            dismissText = stringResource(id = R.string.action_cancel),
            content = {
                OutlinedTextField(
                    value = newNameInput,
                    onValueChange = { newNameInput = it },
                    label = { Text("File Name") },
                    singleLine = true,
                    suffix = { Text(".pdf") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}
