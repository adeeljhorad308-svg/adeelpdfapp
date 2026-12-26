package com.adeelit.pdf.feature.organize

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.cleanDisplayName
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.PdfPageThumbnail
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun OrganizeScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    viewModel: OrganizeViewModel = hiltViewModel(),
    initialUri: Uri? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        if (initialUri != null && uiState is OrganizeUiState.Empty) {
            viewModel.loadPdf(initialUri)
        }
    }

    when (val state = uiState) {
        is OrganizeUiState.Empty -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_organize_name),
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
                        title = stringResource(R.string.s_select_a_pdf_to_organize),
                        description = "Choose a PDF file from your device to reorder or rotate pages.",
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

        is OrganizeUiState.LoadingFile -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_organize_name),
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

        is OrganizeUiState.Ready -> {
            if (state.isPasswordRequired) {
                PasswordDialog(
                    onDismissRequest = { viewModel.clearSelectedFile() },
                    onConfirmPassword = { password -> viewModel.submitPassword(password) },
                    errorMessage = state.passwordError
                )
            }

            val haptic = LocalHapticFeedback.current
            val total = state.pageOrder.size
            val changed = OrganizeOps.hasChanges(state.pageOrder, state.rotations, state.documentInfo.pageCount)
            val selectedCount = state.selected.size
            val onlyOne = state.selected.singleOrNull()
            val position = if (onlyOne != null) state.pageOrder.indexOf(onlyOne) else -1

            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_organize_name),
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cleanDisplayName(state.documentInfo.fileName),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    selectedCount > 0 -> "$selectedCount selected"
                                    else -> "Tap pages to select them"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedCount > 0) {
                            TextButton(onClick = viewModel::clearSelection) {
                                Text(text = stringResource(R.string.s_deselect), style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            TextButton(onClick = onSelectFileClick) {
                                Text(text = stringResource(R.string.s_change_file), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(
                            items = state.pageOrder,
                            key = { _, pageId -> pageId },
                            contentType = { _, _ -> "page" }
                        ) { index, pageId ->
                            PdfPageThumbnail(
                                uriString = state.documentInfo.uri.toString(),
                                pageIndex = pageId,
                                isSelected = pageId in state.selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleSelected(pageId)
                                },
                                rotationDegrees = state.rotations[pageId] ?: 0,
                                label = index + 1
                            )
                        }
                    }

                    if (selectedCount > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = Dimens.SpaceMd),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ActionIcon(R.drawable.ic_sym_rotate_right, "Rotate", true, viewModel::rotateSelected)
                            ActionIcon(R.drawable.ic_sym_chevron_left, "Move earlier", onlyOne != null && position > 0, viewModel::moveSelectedEarlier)
                            ActionIcon(R.drawable.ic_sym_chevron_right, "Move later", onlyOne != null && position in 0 until total - 1, viewModel::moveSelectedLater)
                            ActionIcon(R.drawable.ic_sym_delete, "Delete", selectedCount < total, viewModel::deleteSelected)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    ) {
                        PrimaryButton(
                            text = if (total == 1) "Save 1 page" else "Save $total pages",
                            enabled = changed,
                            onClick = { viewModel.startOrganize() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        is OrganizeUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(id = R.string.tool_organize_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_reorder,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is OrganizeUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick
            )
        }

        is OrganizeUiState.Error -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_organize_name),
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
                        title = stringResource(R.string.s_organization_failed),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.retryAfterError() }
                    )
                }
            }
        }
    }
}

/** One action of the bar shown while pages are selected: icon with its word underneath. */
@Composable
private fun ActionIcon(
    iconRes: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(vertical = Dimens.SpaceXs)
    ) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        )
    }
}
