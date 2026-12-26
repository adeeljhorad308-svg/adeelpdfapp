package com.adeelit.pdf.feature.merge
import androidx.compose.ui.res.painterResource

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import com.adeelit.pdf.core.common.cleanDisplayName
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens

/** First-page preview of one file in the merge list; a PDF icon while it loads or for protected files. */
@Composable
private fun MergeThumbnail(uriString: String) {
    val context = LocalContext.current
    val initial = remember(uriString) { PdfThumbnailHelper.getMemoryCached(uriString, 0, 48) }
    val thumbnail by produceState<Bitmap?>(initialValue = initial, key1 = uriString) {
        if (value == null) value = PdfThumbnailHelper.getThumbnail(context, uriString, pageIndex = 0, targetWidthDp = 48)
    }
    Box(
        modifier = Modifier
            .size(width = 40.dp, height = 52.dp)
            .clip(RoundedCornerShape(Dimens.RadiusSmall))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(Dimens.RadiusSmall)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = thumbnail
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_sym_picture_as_pdf),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun MergeScreen(
    onBackClick: () -> Unit,
    onSelectFilesClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    initialUri: Uri? = null,
    viewModel: MergeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        initialUri?.let { viewModel.addUris(listOf(it)) }
    }

    when (val state = uiState) {
        is MergeUiState.Ready -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_merge_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                if (state.selectedUris.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = stringResource(R.string.s_select_pdfs_to_merge),
                            description = "Choose 2 or more PDF documents to combine into a single file.",
                            icon = com.adeelit.pdf.R.drawable.ic_sym_merge,
                            actionButton = {
                                PrimaryButton(
                                    text = stringResource(R.string.s_select_pdf_files),
                                    onClick = onSelectFilesClick
                                )
                            }
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(Dimens.SpaceLg),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
                    ) {
                        Text(
                            text = "Selected Files (${state.selectedUris.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                        ) {
                            itemsIndexed(state.selectedUris, key = { _, uri -> uri.toString() }) { index, uri ->
                                val fileName = state.fileNames[uri] ?: "document.pdf"
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(Dimens.RadiusMedium),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(Dimens.SpaceMd),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(end = Dimens.SpaceSm)
                                        )
                                        MergeThumbnail(uriString = uri.toString())
                                        Text(
                                            text = cleanDisplayName(fileName),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = Dimens.SpaceSm),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        IconButton(
                                            onClick = { viewModel.moveUriUp(index) },
                                            enabled = index > 0
                                        ) {
                                            Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_arrow_upward), contentDescription = stringResource(R.string.s_move_up))
                                        }

                                        IconButton(
                                            onClick = { viewModel.moveUriDown(index) },
                                            enabled = index < state.selectedUris.size - 1
                                        ) {
                                            Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_arrow_downward), contentDescription = stringResource(R.string.s_move_down))
                                        }

                                        IconButton(
                                            onClick = { viewModel.removeUri(uri) }
                                        ) {
                                            Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_close), contentDescription = stringResource(R.string.s_remove))
                                        }
                                    }
                                }
                            }
                        }

                        if (state.selectedUris.size < 2) {
                            Text(
                                text = stringResource(R.string.s_add_at_least_one_more_pdf_to_merge),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        SecondaryButton(
                            text = stringResource(R.string.s_add_more_files),
                            icon = R.drawable.ic_sym_add,
                            onClick = onSelectFilesClick,
                            modifier = Modifier.fillMaxWidth()
                        )

                        PrimaryButton(
                            text = if (state.selectedUris.size < 2) "Merge files" else "Merge ${state.selectedUris.size} files",
                            onClick = { viewModel.startMerge() },
                            enabled = state.selectedUris.size >= 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is MergeUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(id = R.string.tool_merge_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_merge,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelMerge() }
            )
        }

        is MergeUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is MergeUiState.Error -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_merge_name),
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
                        title = stringResource(R.string.s_merge_failed),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelMerge() }
                    )
                }
            }
        }
    }
}
