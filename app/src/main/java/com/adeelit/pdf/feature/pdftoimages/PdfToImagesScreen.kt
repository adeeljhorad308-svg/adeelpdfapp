package com.adeelit.pdf.feature.pdftoimages
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource

import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adeelit.pdf.R
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextOverflow
import com.adeelit.pdf.core.common.cleanDisplayName
import com.adeelit.pdf.core.designsystem.component.OptionChipGroup
import com.adeelit.pdf.core.designsystem.component.adeelFilterChipColors
import com.adeelit.pdf.core.designsystem.component.PdfPageThumbnail
import com.adeelit.pdf.core.pdf.PageSelection
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PasswordPromptDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.files.ShareHelper

@Composable
fun PdfToImagesScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    initialUri: Uri? = null,
    viewModel: PdfToImagesViewModel = hiltViewModel()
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
        is PdfToImagesUiState.Idle -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_pdf_to_images_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.s_select_pdf_to_convert),
                        description = "Choose a PDF file to extract all pages as high quality JPEG images.",
                        icon = com.adeelit.pdf.R.drawable.ic_sym_image,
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

        is PdfToImagesUiState.FileSelected -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_pdf_to_images_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                val pageCount = state.documentInfo.pageCount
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

                        OptionChipGroup(
                            options = ImageQuality.values().map { it to it.label },
                            selectedOption = state.quality,
                            onOptionSelected = { viewModel.setQuality(it) }
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = state.selectedPages.size == pageCount,
                                onClick = { viewModel.setSelectedPages(PageSelection.all(pageCount)) },
                                label = { Text(stringResource(R.string.s_all)) },
                                colors = adeelFilterChipColors()
                            )
                            if (state.selectedPages.isNotEmpty()) {
                                TextButton(onClick = { viewModel.setSelectedPages(emptySet()) }) {
                                    Text(text = stringResource(R.string.s_clear), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Text(
                            text = if (state.selectedPages.isEmpty()) "Tap the pages you want as pictures"
                            else "Exporting " + PageSelection.describe(state.selectedPages),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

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

                    PrimaryButton(
                        text = exportButtonLabel(state.selectedPages.size),
                        onClick = { viewModel.startConversion() },
                        enabled = state.selectedPages.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    )
                }
            }
        }

        is PdfToImagesUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(R.string.tool_pdf_to_images_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_imagesmode,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is PdfToImagesUiState.Success -> {
            val imageUris = state.jobOutput.outputUris.ifEmpty { listOf(state.jobOutput.outputUri) }
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.s_pages_exported), onBackClick = onHomeClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Dimens.SpaceLg),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
                ) {
                    Text(
                        text = "${imageUris.size} ${if (imageUris.size == 1) "page" else "pages"} exported to Pictures/Adeel PDF/",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                    ) {
                        items(imageUris.size) { index ->
                            val uri = imageUris[index]
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                shape = RoundedCornerShape(Dimens.RadiusMedium),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = "Page ${index + 1}",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Text(
                                        text = "Page ${index + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                            .padding(4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                    ) {
                        OutlinedButton(
                            onClick = { ShareHelper.shareMultipleImages(context, imageUris) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_share), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.s_share_all))
                        }

                        OutlinedButton(
                            onClick = { ShareHelper.openFolder(context, imageUris.first()) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_folder_open), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.s_open_folder))
                        }
                    }

                    PrimaryButton(
                        text = stringResource(R.string.pdf_to_word_done),
                        onClick = onHomeClick
                    )
                }
            }
        }

        is PdfToImagesUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = stringResource(R.string.tool_pdf_to_images_name), onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = stringResource(R.string.s_conversion_failed),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.cancelJob() }
                    )
                }
            }
        }
    }
}
