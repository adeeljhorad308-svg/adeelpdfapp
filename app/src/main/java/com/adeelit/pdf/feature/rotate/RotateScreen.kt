package com.adeelit.pdf.feature.rotate

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.cleanDisplayName
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper

@Composable
fun RotateScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    viewModel: RotateViewModel = hiltViewModel(),
    initialUri: Uri? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        if (initialUri != null && uiState is RotateUiState.Empty) {
            viewModel.loadPdf(initialUri)
        }
    }

    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is RotateUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    when (val state = uiState) {
        is RotateUiState.Empty -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_rotate_name),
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
                        title = stringResource(R.string.s_select_a_pdf_to_rotate),
                        description = "Choose a PDF file from your device to rotate pages.",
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

        is RotateUiState.LoadingFile -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_rotate_name),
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

        is RotateUiState.Ready -> {
            if (state.isPasswordRequired) {
                PasswordDialog(
                    onDismissRequest = { viewModel.clearSelectedFile() },
                    onConfirmPassword = { password -> viewModel.submitPassword(password) },
                    errorMessage = state.passwordError
                )
            }

            val changed = RotationPlan.changedPageCount(state.rotations)

            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_rotate_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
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
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (state.rotations.size == 1) "1 page · ${state.documentInfo.formattedFileSize}"
                                    else "${state.rotations.size} pages · ${state.documentInfo.formattedFileSize}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onSelectFileClick) {
                                Text(text = stringResource(R.string.s_change_file), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
                            SecondaryButton(
                                text = stringResource(R.string.s_rotate_left),
                                icon = R.drawable.ic_sym_rotate_left,
                                onClick = { viewModel.rotateAll(-90) },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryButton(
                                text = stringResource(R.string.s_rotate_right),
                                icon = R.drawable.ic_sym_rotate_right,
                                onClick = { viewModel.rotateAll(90) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.s_tap_a_page_to_turn_only_that_page),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            if (changed > 0) {
                                TextButton(onClick = viewModel::resetRotations) {
                                    Text(text = stringResource(R.string.s_reset), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = Dimens.SpaceLg,
                            vertical = Dimens.SpaceSm
                        ),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(
                            items = state.rotations,
                            key = { index, _ -> index },
                            contentType = { _, _ -> "page" }
                        ) { index, rotation ->
                            RotatePageCell(
                                uriString = state.documentInfo.uri.toString(),
                                pageIndex = index,
                                rotation = rotation,
                                onClick = { viewModel.rotatePage(index) }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    ) {
                        PrimaryButton(
                            text = RotationPlan.buttonLabel(state.rotations),
                            enabled = changed > 0,
                            icon = R.drawable.ic_sym_rotate_right,
                            onClick = { viewModel.startRotation() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is RotateUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(id = R.string.tool_rotate_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_rotate_right,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is RotateUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is RotateUiState.Error -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_rotate_name),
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
                        title = stringResource(R.string.s_rotation_failed),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.retryAfterError() }
                    )
                }
            }
        }
    }
}

/** One page of the document: thumbnail that turns smoothly, page number below. Tap turns it 90 degrees right. */
@Composable
private fun RotatePageCell(
    uriString: String,
    pageIndex: Int,
    rotation: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initial = remember(uriString, pageIndex) { PdfThumbnailHelper.getMemoryCached(uriString, pageIndex, 110) }
    val thumbnail by produceState<Bitmap?>(initialValue = initial, key1 = uriString, key2 = pageIndex) {
        if (value == null) value = PdfThumbnailHelper.getThumbnail(context, uriString, pageIndex = pageIndex, targetWidthDp = 110)
    }

    // Keep a running angle so 270 -> 0 keeps turning the same way instead of spinning back.
    var turns by remember { mutableFloatStateOf(rotation.toFloat()) }
    LaunchedEffect(rotation) {
        val current = ((turns % 360f) + 360f) % 360f
        var delta = rotation - current
        if (delta > 180f) delta -= 360f
        if (delta <= -180f) delta += 360f
        turns += delta
    }
    val animatedTurns by animateFloatAsState(targetValue = turns, animationSpec = tween(200), label = "pageTurn")
    val within180 = ((animatedTurns % 180f) + 180f) % 180f
    // 0 = upright, 1 = fully sideways. A sideways page must still fit its 3:4 box, so shrink it to 75%.
    val sidewaysAmount = minOf(within180, 180f - within180) / 90f
    val fit = 1f - 0.25f * sidewaysAmount

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(Dimens.RadiusMedium))
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Page ${pageIndex + 1}, turned $rotation degrees. Tap to turn right." },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(RoundedCornerShape(Dimens.RadiusMedium))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    BorderStroke(
                        if (rotation != 0) 2.dp else 1.dp,
                        if (rotation != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    RoundedCornerShape(Dimens.RadiusMedium)
                ),
            contentAlignment = Alignment.Center
        ) {
            val bmp = thumbnail
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(rotationZ = animatedTurns, scaleX = fit, scaleY = fit),
                    contentScale = ContentScale.Fit
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.ic_sym_picture_as_pdf),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer(rotationZ = animatedTurns)
                )
            }
        }
        Text(
            text = "${pageIndex + 1}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
