package com.adeelit.pdf.feature.sign

import com.adeelit.pdf.R
import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper
import kotlin.math.roundToInt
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PasswordPromptDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun SignScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    initialUri: Uri? = null,
    viewModel: SignViewModel = hiltViewModel()
) {
    com.adeelit.pdf.core.designsystem.component.SecureWindowEffect()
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
        is SignUiState.Idle -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_sign_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.s_select_pdf_to_sign),
                        description = "Choose a PDF file to draw and place your encrypted signature.",
                        icon = com.adeelit.pdf.R.drawable.ic_sym_draw,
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

        is SignUiState.FileSelected -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_sign_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                val showPlacement = !(state.isDrawingMode || state.savedSignatureBitmap == null)
                val pageCount = state.documentInfo.pageCount
                val previewPage = signPreviewPage(state.repeatMode, state.targetPageIndex, pageCount)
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
                    if (!showPlacement) {
                        FileCard(
                            fileName = state.documentInfo.fileName,
                            pageCount = state.documentInfo.pageCount,
                            fileSizeText = state.documentInfo.formattedFileSize,
                            onClick = {}
                        )
                    }

                    if (state.isDrawingMode || state.savedSignatureBitmap == null) {
                        Text(
                            text = stringResource(R.string.s_draw_your_signature),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        SignatureCanvas(
                            onSignatureDrawn = { bitmap ->
                                viewModel.saveSignature(bitmap)
                            }
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.s_drag_the_signature_to_where_it_should_go),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        state.savedSignatureBitmap?.let { sig ->
                            SignaturePlacementPreview(
                                documentUri = state.documentInfo.uri.toString(),
                                pageIndex = previewPage,
                                signature = sig,
                                placement = SignPlacement(state.normX, state.normY, state.normWidth),
                                onTransform = viewModel::transformSignature
                            )
                        }

                        if (state.repeatMode == "SINGLE" && pageCount > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.updatePage(previewPage - 1) },
                                    enabled = previewPage > 0
                                ) {
                                    Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_chevron_left), contentDescription = stringResource(R.string.s_previous_page))
                                }
                                Text(
                                    text = "Page ${previewPage + 1} of $pageCount",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { viewModel.updatePage(previewPage + 1) },
                                    enabled = previewPage < pageCount - 1
                                ) {
                                    Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_chevron_right), contentDescription = stringResource(R.string.s_next_page))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("This page", "All pages", "Last page").forEachIndexed { index, label ->
                                val mode = when(index) { 1 -> "ALL"; 2 -> "LAST"; else -> "SINGLE" }
                                val selected = when(index) { 1 -> state.repeatMode == "ALL"; 2 -> state.repeatMode == "LAST"; else -> state.repeatMode == "SINGLE" }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { viewModel.updateRepeatMode(mode) }
                                    )
                                    Text(text = label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        TextButton(onClick = { viewModel.setDrawingMode(true) }) {
                            Text(stringResource(R.string.s_draw_a_new_signature), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (showPlacement) {
                    PrimaryButton(
                        text = signButtonLabel(state.repeatMode, previewPage + 1, pageCount),
                        onClick = { viewModel.startJob() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    )
                }
                }
            }
        }

        is SignUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(R.string.tool_sign_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_signature,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is SignUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                title = stringResource(R.string.s_pdf_signed),
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is SignUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_sign_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = stringResource(R.string.s_failed_to_sign_pdf),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelJob() }
                    )
                }
            }
        }
    }
}

/** A page of the PDF with the signature on it. Drag anywhere to move the signature, pinch to resize it. */
@Composable
private fun SignaturePlacementPreview(
    documentUri: String,
    pageIndex: Int,
    signature: Bitmap,
    placement: SignPlacement,
    onTransform: (panX: Float, panY: Float, zoom: Float) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val pageBitmap by produceState<Bitmap?>(
        initialValue = PdfThumbnailHelper.getMemoryCached(documentUri, pageIndex, 320),
        key1 = documentUri,
        key2 = pageIndex
    ) {
        value = PdfThumbnailHelper.getThumbnail(context, documentUri, pageIndex = pageIndex, targetWidthDp = 320)
    }
    val page = pageBitmap?.takeIf { !it.isRecycled }
    val pageAspect = page?.let { it.width.toFloat() / it.height.coerceAtLeast(1) } ?: 0.707f
    val signatureAspect = signature.height.toFloat() / signature.width.coerceAtLeast(1)

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val previewWidth = minOf(maxWidth, 320.dp)
        val previewHeight = previewWidth / pageAspect
        val widthPx = with(density) { previewWidth.toPx() }
        val heightPx = with(density) { previewHeight.toPx() }
        val sigWidthPx = widthPx * placement.width
        val sigHeightPx = sigWidthPx * signatureAspect

        // The gesture handler outlives recompositions, so it always reads the newest values.
        val currentOnTransform by rememberUpdatedState(onTransform)

        Box(
            modifier = Modifier
                .size(previewWidth, previewHeight)
                .background(Color.White)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline))
                .clipToBounds()
                .pointerInput(widthPx, heightPx) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        currentOnTransform(pan.x / widthPx, pan.y / heightPx, zoom)
                    }
                }
        ) {
            if (page != null) {
                Image(
                    bitmap = page.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1} preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            Image(
                bitmap = signature.asImageBitmap(),
                contentDescription = stringResource(R.string.s_your_signature_on_the_page),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (widthPx * placement.x - sigWidthPx / 2f).roundToInt(),
                            (heightPx * placement.y - sigHeightPx / 2f).roundToInt()
                        )
                    }
                    .size(
                        with(density) { sigWidthPx.toDp() },
                        with(density) { sigHeightPx.toDp() }
                    )
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)))
            )
        }
    }
}

@Composable
private fun SignatureCanvas(
    onSignatureDrawn: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf<Path?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(Color.White, RoundedCornerShape(Dimens.RadiusMedium))
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            val path = Path().apply { moveTo(offset.x, offset.y) }
                            currentPath = path
                            paths.add(path)
                        },
                        onDrag = { change, _ ->
                            currentPath?.lineTo(change.position.x, change.position.y)
                        },
                        onDragEnd = {
                            currentPath = null
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                paths.forEach { path ->
                    drawPath(
                        path = path,
                        color = Color.Black,
                        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = { paths.clear() },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.s_clear))
            }

            PrimaryButton(
                text = stringResource(R.string.s_save_signature),
                onClick = {
                    if (paths.isNotEmpty()) {
                        val bounds = android.graphics.RectF()
                        var first = true
                        val androidPaths = paths.map { p ->
                            val ap = p.asAndroidPath()
                            val pathBounds = android.graphics.RectF()
                            ap.computeBounds(pathBounds, true)
                            if (first) {
                                bounds.set(pathBounds)
                                first = false
                            } else {
                                bounds.union(pathBounds)
                            }
                            ap
                        }

                        val strokeWidth = 10f
                        val padding = 8 * context.resources.displayMetrics.density
                        val left = (bounds.left - strokeWidth - padding).coerceAtLeast(0f)
                        val top = (bounds.top - strokeWidth - padding).coerceAtLeast(0f)
                        val right = bounds.right + strokeWidth + padding
                        val bottom = bounds.bottom + strokeWidth + padding

                        val width = (right - left).toInt().coerceAtLeast(50)
                        val height = (bottom - top).toInt().coerceAtLeast(50)

                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bitmap)
                        canvas.drawColor(android.graphics.Color.TRANSPARENT)
                        canvas.translate(-left, -top)

                        val paint = android.graphics.Paint().apply {
                            color = android.graphics.Color.BLACK
                            this.strokeWidth = strokeWidth
                            style = android.graphics.Paint.Style.STROKE
                            isAntiAlias = true
                            strokeCap = android.graphics.Paint.Cap.ROUND
                            strokeJoin = android.graphics.Paint.Join.ROUND
                        }
                        androidPaths.forEach { ap ->
                            canvas.drawPath(ap, paint)
                        }
                        onSignatureDrawn(bitmap)
                    }
                },
                enabled = paths.isNotEmpty(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
