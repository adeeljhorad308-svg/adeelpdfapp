package com.adeelit.pdf.feature.sign

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Draw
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
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        initialUri?.let { viewModel.selectFile(it) }
    }

    when (val state = uiState) {
        is SignUiState.Idle -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Sign PDF", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Select PDF to Sign",
                        description = "Choose a PDF file to draw and place your encrypted signature.",
                        icon = Icons.Default.Draw,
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

        is SignUiState.FileSelected -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Sign PDF", onBackClick = onBackClick) },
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

                    if (state.isDrawingMode || state.savedSignatureBitmap == null) {
                        Text(
                            text = "Draw Your Signature",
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
                            text = "Signature Loaded (Encrypted)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            shape = RoundedCornerShape(Dimens.RadiusMedium),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(Dimens.SpaceMd),
                                contentAlignment = Alignment.Center
                            ) {
                                state.savedSignatureBitmap?.let { sig ->
                                    Image(
                                        bitmap = sig.asImageBitmap(),
                                        contentDescription = "Saved Signature",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Placement & Page Choice",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.setDrawingMode(true) },
                                modifier = Modifier.weight(1f),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Text("Draw New", maxLines = 1)
                            }

                            PrimaryButton(
                                text = "Apply signature",
                                onClick = { viewModel.startJob() },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        is SignUiState.Processing -> {
            ProcessingScreen(
                title = "Sign PDF",
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is SignUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                title = "PDF Signed!",
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is SignUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = "Sign PDF", onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = "Failed to Sign PDF",
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelJob() }
                    )
                }
            }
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
                Text("Clear")
            }

            PrimaryButton(
                text = "Save Signature",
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
