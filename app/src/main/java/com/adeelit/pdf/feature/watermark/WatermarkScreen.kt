package com.adeelit.pdf.feature.watermark

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun WatermarkScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    initialUri: Uri? = null,
    viewModel: WatermarkViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        initialUri?.let { viewModel.selectFile(it) }
    }

    when (val state = uiState) {
        is WatermarkUiState.Idle -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Watermark PDF", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Select PDF for Watermark",
                        description = "Choose a PDF file to add a custom text watermark with custom size, opacity, and angle.",
                        icon = Icons.Default.BrandingWatermark,
                        actionButton = {
                            PrimaryButton(
                                text = "Select PDF File",
                                onClick = onSelectFileClick
                            )
                        }
                    )
                }
            }
        }

        is WatermarkUiState.FileSelected -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Watermark PDF", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Dimens.SpaceLg),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
                ) {
                    FileCard(
                        fileName = state.documentInfo.fileName,
                        pageCount = state.documentInfo.pageCount,
                        fileSizeText = state.documentInfo.formattedFileSize,
                        onClick = {}
                    )

                    OutlinedTextField(
                        value = state.text,
                        onValueChange = viewModel::updateText,
                        label = { Text("Watermark Text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column {
                        Text(
                            text = "Opacity: ${(state.opacity * 100).toInt()}%",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = state.opacity,
                            onValueChange = viewModel::updateOpacity,
                            valueRange = 0.1f..0.8f
                        )
                    }

                    Column {
                        Text(
                            text = "Font Size: ${state.fontSize.toInt()} pt",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = state.fontSize,
                            onValueChange = viewModel::updateFontSize,
                            valueRange = 20f..80f
                        )
                    }

                    Column {
                        Text(
                            text = "Rotation Angle: ${state.rotationAngleDegrees.toInt()}°",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = state.rotationAngleDegrees,
                            onValueChange = viewModel::updateRotation,
                            valueRange = 0f..90f
                        )
                    }

                    PrimaryButton(
                        text = "Add Watermark to ${state.documentInfo.pageCount} Pages",
                        onClick = { viewModel.startJob() }
                    )
                }
            }
        }

        is WatermarkUiState.Processing -> {
            ProcessingScreen(
                title = "Watermark PDF",
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is WatermarkUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                title = "Watermark Added!",
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is WatermarkUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Watermark PDF", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = "Failed to Add Watermark",
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelJob() }
                    )
                }
            }
        }
    }
}
