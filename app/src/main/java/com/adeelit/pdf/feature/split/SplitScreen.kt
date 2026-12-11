package com.adeelit.pdf.feature.split

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.params.SplitMode
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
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

            val fieldRequester = remember { BringIntoViewRequester() }
            val coroutineScope = rememberCoroutineScope()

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
                            fileUri = state.documentInfo.uri.toString(),
                            isEncrypted = state.documentInfo.isEncrypted,
                            onClick = onSelectFileClick
                        )

                        Text(
                            text = "Example: 1-3, 5, 8-10 (this PDF has ${state.documentInfo.pageCount} pages)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        SectionHeader(title = "Split Mode")

                        val modeOptions = listOf(
                            SplitMode.CUSTOM_RANGES to "Custom Ranges",
                            SplitMode.EVERY_N_PAGES to "Every N Pages"
                        )

                        OptionChipGroup(
                            options = modeOptions,
                            selectedOption = state.mode,
                            onOptionSelected = { viewModel.setMode(it) },
                            iconFor = {
                                when (it) {
                                    SplitMode.CUSTOM_RANGES -> com.adeelit.pdf.R.drawable.ic_sym_call_split
                                    else -> com.adeelit.pdf.R.drawable.ic_sym_splitscreen
                                }
                            }
                        )

                        if (state.mode == SplitMode.CUSTOM_RANGES) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.setCustomRanges("1-${state.documentInfo.pageCount}") },
                                    label = { Text("Every page") }
                                )
                                val oddPages = (1..state.documentInfo.pageCount step 2).joinToString(",")
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.setCustomRanges(oddPages) },
                                    label = { Text("Odd") }
                                )
                                val evenPages = (2..state.documentInfo.pageCount step 2).joinToString(",")
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.setCustomRanges(evenPages) },
                                    label = { Text("Even") }
                                )
                            }

                            OutlinedTextField(
                                value = state.customRanges,
                                onValueChange = { viewModel.setCustomRanges(it) },
                                label = { Text("Page Ranges") },
                                placeholder = { Text("e.g. 1-3, 5, 7-10") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { viewModel.startSplit() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(fieldRequester)
                                    .onFocusChanged { if (it.isFocused) coroutineScope.launch { fieldRequester.bringIntoView() } }
                            )
                        } else {
                            OutlinedTextField(
                                value = state.pagesPerSplit.toString(),
                                onValueChange = { val n = it.toIntOrNull() ?: 1; viewModel.setPagesPerSplit(n) },
                                label = { Text("Pages per file (N)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { viewModel.startSplit() }),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bringIntoViewRequester(fieldRequester)
                                    .onFocusChanged { if (it.isFocused) coroutineScope.launch { fieldRequester.bringIntoView() } }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    ) {
                        PrimaryButton(
                            text = stringResource(id = R.string.tool_split_name),
                            onClick = { viewModel.startSplit() }
                        )
                    }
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
