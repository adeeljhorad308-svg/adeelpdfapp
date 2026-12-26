package com.adeelit.pdf.feature.scan

import com.adeelit.pdf.R

import androidx.compose.ui.res.stringResource
import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.domain.model.JobOutput
import com.adeelit.pdf.domain.model.ToolType
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult

@Composable
/** Fallback scanner: Google's ML Kit document scanner (needs no camera permission in this app). */
fun GoogleScanScreen(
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
                val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val network = connectivityManager?.activeNetwork
                val caps = connectivityManager?.getNetworkCapabilities(network)
                val isOnline = caps != null && (
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                )

                val errorMsg = if (!isOnline) {
                    "Connect to the internet once to set up the scanner"
                } else {
                    e.localizedMessage ?: "Failed to launch document scanner"
                }
                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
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
            title = stringResource(R.string.s_generating_document),
            icon = com.adeelit.pdf.R.drawable.ic_sym_document_scanner,
            progressPercent = uiState.saveProgressPercent,
            statusText = "Saving to Documents/Adeel PDF...",
            onCancelClick = { viewModel.cancelSave() }
        )
        return
    }

    val savedUri = uiState.savedPdfUri
    if (savedUri != null) {
        val jobOutput = JobOutput(
            jobId = "scan_result",
            toolType = ToolType.SCAN,
            outputUri = savedUri,
            localFilePath = savedUri.toString(),
            outputFileName = uiState.fileName,
            pageCount = uiState.pageCount,
            fileSize = uiState.fileSizeBytes,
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
                hasLaunchedScanner = false
                viewModel.resetState()
            },
            modifier = modifier
        )
    } else {
        Scaffold(
            topBar = { AdeelTopBar(title = stringResource(R.string.s_scan_document), onBackClick = onBackClick) },
            modifier = modifier.fillMaxSize()
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {}
        }
    }
}
