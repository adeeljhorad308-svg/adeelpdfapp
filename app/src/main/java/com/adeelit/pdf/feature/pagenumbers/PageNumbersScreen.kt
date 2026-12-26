package com.adeelit.pdf.feature.pagenumbers

import com.adeelit.pdf.R
import androidx.compose.ui.res.stringResource
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.OptionChipGroup
import com.adeelit.pdf.core.designsystem.component.PasswordPromptDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.SectionHeader
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper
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

    val passwordPrompt by viewModel.passwordPrompt.collectAsStateWithLifecycle()
    PasswordPromptDialog(
        prompt = passwordPrompt,
        onSubmit = viewModel::submitPassword,
        onDismiss = viewModel::dismissPasswordPrompt
    )

    when (val state = uiState) {
        is PageNumbersUiState.Idle -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_page_numbers_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.s_select_pdf_for_page_numbers),
                        description = "Choose a PDF file to add page numbers in your preferred position and format.",
                        icon = com.adeelit.pdf.R.drawable.ic_sym_pin,
                        actionButton = {
                            PrimaryButton(
                                text = stringResource(R.string.files_action_select),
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
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_page_numbers_name), onBackClick = onBackClick) },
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

                        val previewBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = state.documentInfo.uri) {
                            value = PdfThumbnailHelper.getThumbnail(context, state.documentInfo.uri.toString(), pageIndex = 0, targetWidthDp = 160)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(RoundedCornerShape(Dimens.RadiusMedium))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), RoundedCornerShape(Dimens.RadiusMedium)),
                            contentAlignment = Alignment.Center
                        ) {
                          // The number is drawn inside the page itself, so it sits where it will print.
                          Box(
                              modifier = Modifier
                                  .size(width = 150.dp, height = 212.dp)
                                  .background(androidx.compose.ui.graphics.Color.White)
                          ) {
                            val bmp = previewBitmap
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = stringResource(R.string.a11y_page_preview),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            val sampleNumberText = when(state.format) {
                                PageNumberFormat.PAGE_N_OF_M -> "Page ${state.startNumber} of ${state.documentInfo.pageCount.coerceAtLeast(1)}"
                                PageNumberFormat.PAGE_N -> "Page ${state.startNumber}"
                                PageNumberFormat.NUMBER_ONLY -> "${state.startNumber}"
                                PageNumberFormat.NUM_OF_M -> "${state.startNumber} of ${state.documentInfo.pageCount.coerceAtLeast(1)}"
                            }

                            val badgeAlignment = when(state.position) {
                                PageNumberPosition.TOP_CENTER -> Alignment.TopCenter
                                PageNumberPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                                else -> Alignment.BottomCenter
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp),
                                contentAlignment = badgeAlignment
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    shadowElevation = 2.dp
                                ) {
                                    Text(
                                        text = sampleNumberText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                          }
                        }

                        SectionHeader(title = stringResource(R.string.s_position))

                        val posOptions = listOf(
                            PageNumberPosition.BOTTOM_CENTER to "Bottom Center",
                            PageNumberPosition.BOTTOM_RIGHT to "Bottom Right",
                            PageNumberPosition.TOP_CENTER to "Top Center"
                        )

                        OptionChipGroup(
                            options = posOptions,
                            selectedOption = state.position,
                            onOptionSelected = { viewModel.updatePosition(it) },
                            iconFor = {
                                when (it) {
                                    PageNumberPosition.BOTTOM_CENTER -> com.adeelit.pdf.R.drawable.ic_sym_vertical_align_bottom
                                    PageNumberPosition.BOTTOM_RIGHT -> com.adeelit.pdf.R.drawable.ic_sym_align_horizontal_right
                                    else -> com.adeelit.pdf.R.drawable.ic_sym_vertical_align_top
                                }
                            }
                        )

                        SectionHeader(title = stringResource(R.string.s_format))

                        val formatOptions = listOf(
                            PageNumberFormat.PAGE_N_OF_M to "Page 1 of N",
                            PageNumberFormat.PAGE_N to "Page 1",
                            PageNumberFormat.NUMBER_ONLY to "1"
                        )

                        OptionChipGroup(
                            options = formatOptions,
                            selectedOption = state.format,
                            onOptionSelected = { viewModel.updateFormat(it) }
                        )

                        OutlinedTextField(
                            value = state.startNumber.toString(),
                            onValueChange = { input ->
                                input.toIntOrNull()?.let { viewModel.updateStartNumber(it) }
                            },
                            label = { Text(stringResource(R.string.s_start_number)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { viewModel.startJob() }),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(startNumberRequester)
                                .onFocusChanged { if (it.isFocused) coroutineScope.launch { startNumberRequester.bringIntoView() } }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    ) {
                        PrimaryButton(
                            text = stringResource(R.string.s_add_page_numbers),
                            onClick = { viewModel.startJob() }
                        )
                    }
                }
            }
        }

        is PageNumbersUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(R.string.tool_page_numbers_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_pin,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is PageNumbersUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                title = stringResource(R.string.s_page_numbers_added),
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is PageNumbersUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_page_numbers_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = stringResource(R.string.s_failed_to_add_page_numbers),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelJob() }
                    )
                }
            }
        }
    }
}
