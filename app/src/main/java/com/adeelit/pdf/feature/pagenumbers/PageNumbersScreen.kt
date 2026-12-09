package com.adeelit.pdf.feature.pagenumbers

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import com.adeelit.pdf.core.pdf.params.PageNumberFormat
import com.adeelit.pdf.core.pdf.params.PageNumberPosition
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageNumbersScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    initialUri: Uri? = null,
    viewModel: PageNumbersViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        initialUri?.let { viewModel.selectFile(it) }
    }

    when (val state = uiState) {
        is PageNumbersUiState.Idle -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Page Numbers", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Select PDF for Page Numbers",
                        description = "Choose a PDF file to add page numbers in your preferred position and format.",
                        icon = Icons.Default.FormatListNumbered,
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

        is PageNumbersUiState.FileSelected -> {
            val startNumberRequester = remember { BringIntoViewRequester() }
            val coroutineScope = rememberCoroutineScope()

            Scaffold(
                topBar = { AdeelTopBar(title = "Page Numbers", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .navigationBarsPadding()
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

                    Text(
                        text = "Position",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = state.position == PageNumberPosition.BOTTOM_CENTER,
                            onClick = { viewModel.updatePosition(PageNumberPosition.BOTTOM_CENTER) },
                            label = { Text("Bottom Center") }
                        )
                        FilterChip(
                            selected = state.position == PageNumberPosition.BOTTOM_RIGHT,
                            onClick = { viewModel.updatePosition(PageNumberPosition.BOTTOM_RIGHT) },
                            label = { Text("Bottom Right") }
                        )
                        FilterChip(
                            selected = state.position == PageNumberPosition.TOP_CENTER,
                            onClick = { viewModel.updatePosition(PageNumberPosition.TOP_CENTER) },
                            label = { Text("Top Center") }
                        )
                    }

                    Text(
                        text = "Format",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = state.format == PageNumberFormat.PAGE_N_OF_M,
                            onClick = { viewModel.updateFormat(PageNumberFormat.PAGE_N_OF_M) },
                            label = { Text("Page 1 of N") }
                        )
                        FilterChip(
                            selected = state.format == PageNumberFormat.PAGE_N,
                            onClick = { viewModel.updateFormat(PageNumberFormat.PAGE_N) },
                            label = { Text("Page 1") }
                        )
                        FilterChip(
                            selected = state.format == PageNumberFormat.NUMBER_ONLY,
                            onClick = { viewModel.updateFormat(PageNumberFormat.NUMBER_ONLY) },
                            label = { Text("1") }
                        )
                    }

                    OutlinedTextField(
                        value = state.startNumber.toString(),
                        onValueChange = { input ->
                            input.toIntOrNull()?.let { viewModel.updateStartNumber(it) }
                        },
                        label = { Text("Start Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { viewModel.startJob() }),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(startNumberRequester)
                            .onFocusChanged { if (it.isFocused) coroutineScope.launch { startNumberRequester.bringIntoView() } }
                    )

                    PrimaryButton(
                        text = "Add Page Numbers",
                        onClick = { viewModel.startJob() }
                    )
                }
            }
        }

        is PageNumbersUiState.Processing -> {
            ProcessingScreen(
                title = "Page Numbers",
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is PageNumbersUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                title = "Page Numbers Added!",
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is PageNumbersUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Page Numbers", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = "Failed to Add Page Numbers",
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelJob() }
                    )
                }
            }
        }
    }
}
