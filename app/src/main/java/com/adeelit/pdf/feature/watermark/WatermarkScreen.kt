package com.adeelit.pdf.feature.watermark

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelSlider
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.theme.Dimens
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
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
            val textRequester = remember { BringIntoViewRequester() }
            val coroutineScope = rememberCoroutineScope()

            Scaffold(
                topBar = { AdeelTopBar(title = "Watermark PDF", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { viewModel.startJob() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(textRequester)
                                .onFocusChanged { if (it.isFocused) coroutineScope.launch { textRequester.bringIntoView() } }
                        )

                        Column {
                            Text(
                                text = "Opacity: ${(state.opacity * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            AdeelSlider(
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
                            AdeelSlider(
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
                            AdeelSlider(
                                value = state.rotationAngleDegrees,
                                onValueChange = viewModel::updateRotation,
                                valueRange = 0f..90f
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    ) {
                        val pageCount = state.documentInfo.pageCount
                        val pagesText = pluralStringResource(R.plurals.page_count_plural, pageCount, pageCount)
                        PrimaryButton(
                            text = "Add Watermark to $pagesText",
                            onClick = { viewModel.startJob() }
                        )
                    }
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
