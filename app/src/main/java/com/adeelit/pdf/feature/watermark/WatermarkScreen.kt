package com.adeelit.pdf.feature.watermark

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelSlider
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PasswordPromptDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.component.adeelFilterChipColors
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper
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

    val passwordPrompt by viewModel.passwordPrompt.collectAsStateWithLifecycle()
    PasswordPromptDialog(
        prompt = passwordPrompt,
        onSubmit = viewModel::submitPassword,
        onDismiss = viewModel::dismissPasswordPrompt
    )

    when (val state = uiState) {
        is WatermarkUiState.Idle -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_watermark_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.s_select_pdf_for_watermark),
                        description = "Choose a PDF file to add a custom text watermark with custom size, opacity, and angle.",
                        icon = com.adeelit.pdf.R.drawable.ic_sym_branding_watermark,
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

        is WatermarkUiState.FileSelected -> {
            val textRequester = remember { BringIntoViewRequester() }
            val coroutineScope = rememberCoroutineScope()

            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_watermark_name), onBackClick = onBackClick) },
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

                        val initialBmp = remember(state.documentInfo.uri) {
                            PdfThumbnailHelper.getMemoryCached(state.documentInfo.uri.toString(), 0, 160)
                        }

                        val previewBitmap by produceState<android.graphics.Bitmap?>(initialValue = initialBmp, key1 = state.documentInfo.uri) {
                            if (value == null) {
                                value = PdfThumbnailHelper.getThumbnail(context, state.documentInfo.uri.toString(), pageIndex = 0, targetWidthDp = 160)
                            }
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
                            Box(
                                modifier = Modifier
                                    .size(width = 150.dp, height = 212.dp)
                                    .clipToBounds(),
                                contentAlignment = Alignment.Center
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

                                if (state.text.isNotBlank()) {
                                    // The preview page is 150 dp wide for a 595 pt A4 page, so the text is
                                    // drawn at the same proportion as in the exported PDF, on ONE line,
                                    // and shrunk only if the rotated text would not fit inside the page.
                                    val previewFont = state.fontSize * (150f / 595f)
                                    val rad = Math.toRadians(state.rotationAngleDegrees.toDouble())
                                    val textW = state.text.length * previewFont * 0.6f
                                    val textH = previewFont * 1.2f
                                    val extentW = (kotlin.math.abs(textW * kotlin.math.cos(rad)) + kotlin.math.abs(textH * kotlin.math.sin(rad))).toFloat()
                                    val extentH = (kotlin.math.abs(textW * kotlin.math.sin(rad)) + kotlin.math.abs(textH * kotlin.math.cos(rad))).toFloat()
                                    val fitScale = minOf(1f, 138f / extentW.coerceAtLeast(1f), 200f / extentH.coerceAtLeast(1f))
                                    Text(
                                        text = state.text,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = state.opacity),
                                            fontSize = (previewFont * fitScale).sp
                                        ),
                                        modifier = Modifier
                                            .wrapContentSize(unbounded = true)
                                            .graphicsLayer(rotationZ = state.rotationAngleDegrees)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.text,
                            onValueChange = viewModel::updateText,
                            label = { Text(stringResource(R.string.s_watermark_text)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { viewModel.startJob() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(textRequester)
                                .onFocusChanged { if (it.isFocused) coroutineScope.launch { textRequester.bringIntoView() } }
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
                            listOf("CONFIDENTIAL", "DRAFT", "COPY").forEach { preset ->
                                FilterChip(
                                    selected = state.text == preset,
                                    onClick = { viewModel.updateText(preset) },
                                    label = { Text(preset) },
                                    colors = adeelFilterChipColors()
                                )
                            }
                        }

                        var showStyle by rememberSaveable { mutableStateOf(false) }
                        TextButton(onClick = { showStyle = !showStyle }) {
                            Text(
                                text = if (showStyle) "Hide style" else "Style (size, opacity, angle)",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        if (showStyle) {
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
                title = stringResource(R.string.tool_watermark_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_branding_watermark,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is WatermarkUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                title = stringResource(R.string.s_watermark_added),
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is WatermarkUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_watermark_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = stringResource(R.string.s_failed_to_add_watermark),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelJob() }
                    )
                }
            }
        }
    }
}
