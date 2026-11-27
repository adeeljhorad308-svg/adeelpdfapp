package com.adeelit.pdf.feature.files

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdBannerView
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.ConfirmDialog
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.SearchField
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.feature.home.CategoryChip
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesScreen(
    onSelectFileClick: () -> Unit,
    onOpenFile: (Uri) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilesViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val historyUiList by viewModel.historyUiList.collectAsStateWithLifecycle()
    val trashList by viewModel.trashList.collectAsStateWithLifecycle()

    var renamingItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var detailsItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var itemToDeleteToTrash by remember { mutableStateOf<PdfHistoryEntity?>(null) }

    Scaffold(
        topBar = {
            AdeelTopBar(title = stringResource(id = R.string.files_title))
        },
        bottomBar = {
            AdBannerView()
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Field
            SearchField(
                query = searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged,
                onClearQuery = { viewModel.onSearchQueryChanged("") },
                placeholderText = "Search saved PDFs...",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FileCategoryFilter.entries.forEach { filter ->
                    CategoryChip(
                        text = filter.title,
                        isSelected = selectedFilter == filter,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onFilterChanged(filter)
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (selectedFilter == FileCategoryFilter.TRASH) {
                // Recently Deleted View
                if (trashList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = "Trash is Empty",
                            description = "Deleted files will appear here for 30 days before permanent deletion.",
                            icon = Icons.Default.Delete
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(trashList, key = { it.id }, contentType = { "trash_item" }) { trashItem ->
                            FileCard(
                                fileName = trashItem.displayName,
                                pageCount = 1,
                                fileSizeText = formatSize(trashItem.sizeBytes),
                                onClick = {},
                                actions = {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.restoreFromTrash(trashItem)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Restore File",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.permanentlyDeleteTrash(trashItem.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Delete Permanently",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                // History List View
                if (historyUiList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = if (searchQuery.isNotEmpty()) stringResource(id = R.string.search_empty) else stringResource(id = R.string.files_empty_title),
                            description = if (searchQuery.isNotEmpty()) searchQuery else stringResource(id = R.string.files_empty_subtitle),
                            icon = if (searchQuery.isNotEmpty()) Icons.Default.Search else Icons.Default.InsertDriveFile,
                            actionButton = {
                                if (searchQuery.isEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PrimaryButton(
                                            text = "Import PDF",
                                            onClick = onSelectFileClick
                                        )
                                    }
                                }
                            }
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(historyUiList, key = { it.entity.id }, contentType = { "file_item" }) { uiItem ->
                            val item = uiItem.entity
                            val uri = uiItem.parsedUri
                            var menuExpanded by remember { mutableStateOf(false) }

                            FileCard(
                                fileName = item.fileName,
                                pageCount = item.pageCount,
                                fileSizeText = uiItem.fileSizeText,
                                badgeText = if (item.syncStatus == "SYNCED") "Backed up" else "On this device",
                                onClick = { onOpenFile(uri) },
                                actions = {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            ShareHelper.shareUri(context, uri)
                                        }
                                    ) {
                                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share")
                                    }

                                    Box {
                                        IconButton(onClick = { menuExpanded = true }) {
                                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More")
                                        }

                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Rename") },
                                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    renamingItem = item
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("File Details") },
                                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    detailsItem = item
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Move to Trash") },
                                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                                onClick = {
                                                    menuExpanded = false
                                                    itemToDeleteToTrash = item
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Rename Dialog
    renamingItem?.let { item ->
        RenameFileDialog(
            initialName = item.fileName,
            onConfirm = { newName ->
                viewModel.renameFile(item, newName)
                renamingItem = null
            },
            onDismiss = { renamingItem = null }
        )
    }

    // File Details Sheet
    detailsItem?.let { item ->
        FileInfoBottomSheet(
            fileName = item.fileName,
            filePath = item.filePath,
            fileSizeText = formatSize(item.fileSize),
            pageCount = item.pageCount,
            timestamp = item.timestamp,
            onDismiss = { detailsItem = null }
        )
    }

    // Move to Trash Confirmation with Undo Snackbar
    itemToDeleteToTrash?.let { item ->
        ConfirmDialog(
            title = "Move to Recently Deleted?",
            message = "\"${item.fileName}\" will be moved to Recently Deleted. You can restore it anytime within 30 days.",
            confirmText = "Move to Trash",
            onConfirm = {
                itemToDeleteToTrash = null
                viewModel.deleteToTrash(item) { trashEntity ->
                    coroutineScope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = "Moved \"${item.fileName}\" to Trash",
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreFromTrash(trashEntity)
                        }
                    }
                }
            },
            onDismiss = { itemToDeleteToTrash = null }
        )
    }
}

@Composable
private fun RenameFileDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by remember { mutableStateOf(initialName.substringBeforeLast('.')) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Rename File",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter a new name for this PDF:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    singleLine = true,
                    label = { Text("File Name") },
                    suffix = { Text(".pdf") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (textValue.isNotBlank()) {
                        onConfirm("$textValue.pdf")
                    }
                }
            ) {
                Text(text = "Rename", color = MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileInfoBottomSheet(
    fileName: String,
    filePath: String,
    fileSizeText: String,
    pageCount: Int,
    timestamp: Long,
    onDismiss: () -> Unit
) {
    val formattedDate = remember(timestamp) {
        SimpleDateFormat("MMM dd, yyyy - hh:mm a", Locale.getDefault()).format(Date(timestamp))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "File Details",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            )

            DetailRow(label = "File Name", value = fileName)
            DetailRow(label = "File Path", value = filePath)
            DetailRow(label = "File Size", value = fileSizeText)
            DetailRow(label = "Total Pages", value = "$pageCount Pages")
            DetailRow(label = "Created Date", value = formattedDate)

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}
