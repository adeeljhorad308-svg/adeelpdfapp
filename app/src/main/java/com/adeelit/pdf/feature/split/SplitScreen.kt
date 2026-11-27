package com.adeelit.pdf.feature.split

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.OptionChipGroup
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.component.SectionHeader
import com.adeelit.pdf.core.pdf.params.SplitMode

@Composable
fun SplitScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    viewModel: SplitViewModel = hiltViewModel(),
    initialUri: Uri? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        if (initialUri != null && uiState is SplitUiState.Empty) {
            viewModel.loadPdf(initialUri)
        }
    }

    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is SplitUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    when (val state = uiState) {
        is SplitUiState.Empty -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_split_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Select a PDF to Split",
                        description = "Choose a PDF file from your device to extract or split pages.",
                        actionButton = {
                            PrimaryButton(
                                text = stringResource(id = R.string.files_action_select),
                                onClick = onSelectFileClick
                            )
                        }
                    )
                }
            }
        }

        is SplitUiState.LoadingFile -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_split_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        is SplitUiState.Ready -> {
            if (state.isPasswordRequired) {
                PasswordDialog(
                    onDismissRequest = { viewModel.clearSelectedFile() },
                    onConfirmPassword = { password -> viewModel.submitPassword(password) },
                    errorMessage = state.passwordError
                )
            }

            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_split_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    FileCard(
                        fileName = state.documentInfo.fileName,
                        pageCount = state.documentInfo.pageCount,
                        fileSizeText = state.documentInfo.formattedFileSize,
                        onClick = onSelectFileClick
                    )

                    SectionHeader(title = "Split Mode")

                    val modeOptions = listOf(
                        SplitMode.CUSTOM_RANGES to "Custom Ranges",
                        SplitMode.EVERY_N_PAGES to "Every N Pages"
                    )

                    OptionChipGroup(
                        options = modeOptions,
                        selectedOption = state.mode,
                        onOptionSelected = { viewModel.setMode(it) }
                    )

                    if (state.mode == SplitMode.CUSTOM_RANGES) {
                        OutlinedTextField(
                            value = state.customRanges,
                            onValueChange = { viewModel.setCustomRanges(it) },
                            label = { Text("Page Ranges") },
                            placeholder = { Text("e.g. 1-3, 5, 7-10") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = "${state.pagesPerSplit}",
                            onValueChange = { value ->
                                value.toIntOrNull()?.let { viewModel.setPagesPerSplit(it) }
                            },
                            label = { Text("Pages per file") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    PrimaryButton(
                        text = stringResource(id = R.string.tool_split_name),
                        onClick = { viewModel.startSplit() }
                    )
                }
            }
        }

        is SplitUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(id = R.string.tool_split_name),
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is SplitUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is SplitUiState.Error -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_split_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = "Split Failed",
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.retryAfterError() }
                    )
                }
            }
        }
    }
}
