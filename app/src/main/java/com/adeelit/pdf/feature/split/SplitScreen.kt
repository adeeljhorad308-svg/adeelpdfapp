package com.adeelit.pdf.feature.split

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.cleanDisplayName
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.OptionChipGroup
import com.adeelit.pdf.core.designsystem.component.adeelFilterChipColors
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.PdfPageThumbnail
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.PageSelection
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
                        title = stringResource(R.string.s_select_a_pdf_to_split),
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
            val pageCount = state.documentInfo.pageCount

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
                        modifier = Modifier.padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cleanDisplayName(state.documentInfo.fileName),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = (if (pageCount == 1) "1 page" else "$pageCount pages") + " · " + state.documentInfo.formattedFileSize,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onSelectFileClick) {
                                Text(text = stringResource(R.string.s_change_file), style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        val modeOptions = listOf(
                            SplitMode.SELECT_PAGES to "Pick pages",
                            SplitMode.CUSTOM_RANGES to "Type ranges",
                            SplitMode.EVERY_N_PAGES to "Every N pages"
                        )
                        OptionChipGroup(
                            options = modeOptions,
                            selectedOption = state.mode,
                            onOptionSelected = { viewModel.setMode(it) },
                            iconFor = {
                                when (it) {
                                    SplitMode.SELECT_PAGES -> R.drawable.ic_sym_select_all
                                    SplitMode.CUSTOM_RANGES -> R.drawable.ic_sym_call_split
                                    else -> R.drawable.ic_sym_splitscreen
                                }
                            }
                        )
                    }

                    when (state.mode) {
                        SplitMode.SELECT_PAGES -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = Dimens.SpaceLg),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = state.selectedPages == PageSelection.all(pageCount),
                                    onClick = { viewModel.setSelectedPages(PageSelection.all(pageCount)) },
                                    label = { Text(stringResource(R.string.s_all)) },
                                    colors = adeelFilterChipColors()
                                )
                                FilterChip(
                                    selected = pageCount > 1 && state.selectedPages == PageSelection.odd(pageCount),
                                    onClick = { viewModel.setSelectedPages(PageSelection.odd(pageCount)) },
                                    label = { Text(stringResource(R.string.s_odd)) },
                                    colors = adeelFilterChipColors()
                                )
                                FilterChip(
                                    selected = pageCount > 1 && state.selectedPages == PageSelection.even(pageCount),
                                    onClick = { viewModel.setSelectedPages(PageSelection.even(pageCount)) },
                                    label = { Text(stringResource(R.string.s_even)) },
                                    colors = adeelFilterChipColors()
                                )
                                if (state.selectedPages.isNotEmpty()) {
                                    TextButton(onClick = { viewModel.setSelectedPages(emptySet()) }) {
                                        Text(text = stringResource(R.string.s_clear), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            Text(
                                text = if (state.selectedPages.isEmpty()) "Tap the pages you want to keep"
                                else "Keeping " + PageSelection.describe(state.selectedPages),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceXs)
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm),
                                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(
                                    items = (0 until pageCount).toList(),
                                    key = { it },
                                    contentType = { "page" }
                                ) { index ->
                                    PdfPageThumbnail(
                                        uriString = state.documentInfo.uri.toString(),
                                        pageIndex = index,
                                        isSelected = index in state.selectedPages,
                                        onClick = { viewModel.togglePage(index) }
                                    )
                                }
                            }
                        }

                        SplitMode.CUSTOM_RANGES -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(Dimens.SpaceLg),
                                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
                            ) {
                                Text(
                                    text = "Example: 1-3, 5, 8-10 (this PDF has $pageCount pages)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = state.customRanges,
                                    onValueChange = { viewModel.setCustomRanges(it) },
                                    label = { Text(stringResource(R.string.s_page_ranges)) },
                                    placeholder = { Text("e.g. 1-3, 5, 7-10") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { viewModel.startSplit() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(fieldRequester)
                                        .onFocusChanged { if (it.isFocused) coroutineScope.launch { fieldRequester.bringIntoView() } }
                                )
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(Dimens.SpaceLg),
                                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
                            ) {
                                OutlinedTextField(
                                    value = state.pagesPerSplit.toString(),
                                    onValueChange = { val n = it.toIntOrNull() ?: 1; viewModel.setPagesPerSplit(n) },
                                    label = { Text(stringResource(R.string.s_pages_per_file)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { viewModel.startSplit() }),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bringIntoViewRequester(fieldRequester)
                                        .onFocusChanged { if (it.isFocused) coroutineScope.launch { fieldRequester.bringIntoView() } }
                                )
                                val files = splitFileCount(pageCount, state.pagesPerSplit)
                                Text(
                                    text = "You will get $files " + (if (files == 1) "file." else "files."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    ) {
                        PrimaryButton(
                            text = splitButtonLabel(state),
                            enabled = state.mode != SplitMode.SELECT_PAGES || state.selectedPages.isNotEmpty(),
                            icon = R.drawable.ic_sym_call_split,
                            onClick = { viewModel.startSplit() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is SplitUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(id = R.string.tool_split_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_call_split,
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
                        title = stringResource(R.string.s_split_failed),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.retryAfterError() }
                    )
                }
            }
        }
    }
}

/** How many files "every N pages" will make. */
internal fun splitFileCount(pageCount: Int, pagesPerFile: Int): Int {
    val n = pagesPerFile.coerceAtLeast(1)
    return ((pageCount + n - 1) / n).coerceAtLeast(1)
}

/** Main button text: says what will happen. */
internal fun splitButtonLabel(state: SplitUiState.Ready): String = when (state.mode) {
    SplitMode.SELECT_PAGES -> when (state.selectedPages.size) {
        0 -> "Extract pages"
        1 -> "Extract 1 page"
        else -> "Extract ${state.selectedPages.size} pages"
    }
    SplitMode.CUSTOM_RANGES -> "Extract pages"
    else -> {
        val files = splitFileCount(state.documentInfo.pageCount, state.pagesPerSplit)
        if (files == 1) "Split into 1 file" else "Split into $files files"
    }
}
