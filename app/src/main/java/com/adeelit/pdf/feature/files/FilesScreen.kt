package com.adeelit.pdf.feature.files

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.formatMiddleEllipsis
import com.adeelit.pdf.core.designsystem.component.AdeelBottomSheet
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.ConfirmDialog
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.SearchField
import com.adeelit.pdf.core.designsystem.component.SectionHeader
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper
import com.adeelit.pdf.data.local.entity.PdfHistoryEntity
import com.adeelit.pdf.domain.model.ToolCatalog
import com.adeelit.pdf.domain.model.ToolItem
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
    onToolSelected: (ToolItem, Uri) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: FilesViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val historyUiList by viewModel.historyUiList.collectAsStateWithLifecycle()
    val trashList by viewModel.trashList.collectAsStateWithLifecycle()
    val isTrashActive by viewModel.isTrashViewActive.collectAsStateWithLifecycle()
    val selectedItemIds by viewModel.selectedItemIds.collectAsStateWithLifecycle()

    var renamingItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var detailsItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var itemToDeleteToTrash by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var missingFileItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var relocatingItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }

    val isMultiSelectActive = selectedItemIds.isNotEmpty()

    val importPdfsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPdfs(context, uris) { count ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Imported $count PDF(s)")
                }
            }
        }
    }

    val locateFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val item = relocatingItem
        if (uri != null && item != null) {
            viewModel.relocateFile(item, uri, context)
            relocatingItem = null
            missingFileItem = null
        }
    }

    Scaffold(
        topBar = {
            if (isMultiSelectActive) {
                TopAppBar(
                    title = { Text("Selected (${selectedItemIds.size})", style = MaterialTheme.typography.titleMedium) },
                    navigationIcon = {
                        IconButton(onClick = viewModel::clearSelection) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear Selection")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            viewModel.selectAll(historyUiList.map { it.entity })
                        }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select All")
                        }
                        IconButton(onClick = {
                            val selectedEntities = historyUiList.filter { selectedItemIds.contains(it.entity.id) }.map { it.entity }
                            viewModel.deleteSelectedToTrash(selectedEntities) { createdTrashEntities ->
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Moved ${selectedEntities.size} file(s) to Trash",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        createdTrashEntities.forEach { viewModel.restoreFromTrash(it) }
                                    }
                                }
                            }
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Move Selected to Trash", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
            } else {
                AdeelTopBar(
                    title = if (isTrashActive) "Recently Deleted" else stringResource(id = R.string.files_title),
                    onBackClick = if (isTrashActive) { { viewModel.setTrashViewActive(false) } } else null,
                    actions = {
                        if (!isTrashActive) {
                            IconButton(onClick = { importPdfsLauncher.launch(arrayOf("application/pdf")) }) {
                                Icon(Icons.Default.InsertDriveFile, contentDescription = "Import PDFs")
                            }

                            Box {
                                IconButton(onClick = { showSortMenu = true }) {
                                    Icon(Icons.Default.Sort, contentDescription = "Sort Files")
                                }
                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    SortOption.entries.forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option.title) },
                                            onClick = {
                                                showSortMenu = false
                                                viewModel.onSortChanged(option)
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = { viewModel.setTrashViewActive(true) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Recently Deleted", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (isMultiSelectActive && !isTrashActive) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceMd, vertical = Dimens.SpaceSm),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val selectedItems = historyUiList.filter { selectedItemIds.contains(it.entity.id) }
                        val selectedUris = selectedItems.map { it.parsedUri }

                        IconButton(onClick = {
                            if (selectedUris.isNotEmpty()) {
                                ShareHelper.shareMultipleUris(context, selectedUris)
                            }
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Share, contentDescription = "Share")
                                Text("Share", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        IconButton(onClick = {
                            if (selectedUris.isNotEmpty()) {
                                onToolSelected(ToolCatalog.MERGE, selectedUris.first())
                            }
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.MergeType, contentDescription = "Merge")
                                Text("Merge", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        IconButton(onClick = {
                            if (selectedUris.isNotEmpty()) {
                                onToolSelected(ToolCatalog.COMPRESS, selectedUris.first())
                            }
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Compress, contentDescription = "Compress")
                                Text("Compress", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        IconButton(onClick = {
                            val entities = selectedItems.map { it.entity }
                            viewModel.deleteSelectedToTrash(entities) { createdTrashEntities ->
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Moved ${entities.size} file(s) to Trash",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        createdTrashEntities.forEach { viewModel.restoreFromTrash(it) }
                                    }
                                }
                            }
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Delete, contentDescription = "Trash", tint = MaterialTheme.colorScheme.error)
                                Text("Trash", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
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
                .imePadding()
        ) {
            SearchField(
                query = searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged,
                onClearQuery = { viewModel.onSearchQueryChanged("") },
                placeholderText = if (isTrashActive) "Search deleted PDFs..." else "Search saved PDFs...",
                modifier = Modifier.padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm)
            )

            if (!isTrashActive) {
                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = Dimens.SpaceLg, end = Dimens.SpaceXl, top = Dimens.SpaceXs, bottom = Dimens.SpaceXs),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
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

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(Dimens.SpaceXl)
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceXs))
            }

            if (isTrashActive) {
                if (trashList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Dimens.SpaceLg),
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
                        contentPadding = PaddingValues(Dimens.SpaceLg),
                        verticalArrangement = Arrangement.spacedBy(Dimens.GapCards)
                    ) {
                        items(trashList, key = { it.id }, contentType = { "trash_item" }) { trashItem ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp),
                                shape = RoundedCornerShape(Dimens.RadiusMedium),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = Dimens.SpaceMd),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatMiddleEllipsis(trashItem.displayName, 28),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Deleted · ${formatSize(trashItem.sizeBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.restoreFromTrash(trashItem)
                                        }
                                    ) {
                                        Icon(imageVector = Icons.Default.Refresh, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                                    }

                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.permanentlyDeleteTrash(trashItem)
                                        }
                                    ) {
                                        Icon(imageVector = Icons.Default.Clear, contentDescription = "Delete Permanently", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (historyUiList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Dimens.SpaceLg),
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
                                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                                    ) {
                                        PrimaryButton(
                                            text = "Import PDF",
                                            onClick = { importPdfsLauncher.launch(arrayOf("application/pdf")) }
                                        )
                                    }
                                }
                            }
                        )
                    }
                } else {
                    val grouped = historyUiList.groupBy { it.dateGroup }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                    ) {
                        DateGroup.entries.forEach { group ->
                            val groupItems = grouped[group]
                            if (!groupItems.isNullOrEmpty()) {
                                item(key = "header_${group.name}") {
                                    SectionHeader(title = group.title)
                                }

                                items(groupItems, key = { it.entity.id }, contentType = { "file_row" }) { uiItem ->
                                    val item = uiItem.entity
                                    val uri = uiItem.parsedUri
                                    val isSelected = selectedItemIds.contains(item.id)
                                    var menuExpanded by remember { mutableStateOf(false) }

                                    CompactFileRow(
                                        fileName = item.fileName,
                                        toolLabel = uiItem.toolLabel,
                                        pageCount = item.pageCount,
                                        fileSizeText = uiItem.fileSizeText,
                                        formattedDate = uiItem.formattedDate,
                                        isBackedUp = item.syncStatus == "SYNCED",
                                        isMissingOnPhone = uiItem.isMissingOnPhone,
                                        fileUri = item.fileUri,
                                        isSelected = isSelected,
                                        isMultiSelectActive = isMultiSelectActive,
                                        onClick = {
                                            if (isMultiSelectActive) {
                                                viewModel.toggleItemSelection(item.id)
                                            } else if (uiItem.isMissingOnPhone) {
                                                missingFileItem = item
                                            } else {
                                                onOpenFile(uri)
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.toggleItemSelection(item.id)
                                        },
                                        actions = {
                                            Box {
                                                IconButton(onClick = { menuExpanded = true }) {
                                                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More options")
                                                }

                                                DropdownMenu(
                                                    expanded = menuExpanded,
                                                    onDismissRequest = { menuExpanded = false }
                                                ) {
                                                    if (uiItem.isMissingOnPhone) {
                                                        DropdownMenuItem(
                                                            text = { Text("Locate File") },
                                                            leadingIcon = { Icon(Icons.Default.FindInPage, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                relocatingItem = item
                                                                locateFileLauncher.launch(arrayOf("application/pdf"))
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Remove from List") },
                                                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                viewModel.removeHistoryItem(item.id)
                                                            }
                                                        )
                                                    } else {
                                                        DropdownMenuItem(
                                                            text = { Text("Share") },
                                                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                ShareHelper.shareUri(context, uri)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Compress") },
                                                            leadingIcon = { Icon(Icons.Default.Compress, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                onToolSelected(ToolCatalog.COMPRESS, uri)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Split") },
                                                            leadingIcon = { Icon(Icons.Default.Crop, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                onToolSelected(ToolCatalog.SPLIT, uri)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Rotate") },
                                                            leadingIcon = { Icon(Icons.Default.RotateRight, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                onToolSelected(ToolCatalog.ROTATE, uri)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Organize Pages") },
                                                            leadingIcon = { Icon(Icons.Default.Crop, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                onToolSelected(ToolCatalog.ORGANIZE, uri)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Protect PDF") },
                                                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                onToolSelected(ToolCatalog.PROTECT, uri)
                                                            }
                                                        )
                                                        DropdownMenuItem(
                                                            text = { Text("Extract Text (OCR)") },
                                                            leadingIcon = { Icon(Icons.Default.ShortText, contentDescription = null) },
                                                            onClick = {
                                                                menuExpanded = false
                                                                onToolSelected(ToolCatalog.OCR, uri)
                                                            }
                                                        )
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
                                        }
                                    )
                                }
                            }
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
                viewModel.renameFile(context, item, newName)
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

    // Missing File Dialog ("Not on this phone")
    missingFileItem?.let { item ->
        AdeelDialog(
            title = "Not on this phone",
            message = "\"${item.fileName}\" is in your cloud backup history but not saved on this device.",
            onDismissRequest = { missingFileItem = null },
            confirmText = "Locate File",
            dismissText = "Remove from List",
            onConfirm = {
                relocatingItem = item
                locateFileLauncher.launch(arrayOf("application/pdf"))
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactFileRow(
    fileName: String,
    toolLabel: String,
    pageCount: Int,
    fileSizeText: String,
    formattedDate: String,
    isBackedUp: Boolean,
    isMissingOnPhone: Boolean,
    fileUri: String,
    isSelected: Boolean,
    isMultiSelectActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    actions: @Composable () -> Unit
) {
    val context = LocalContext.current
    val thumbnailBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = fileUri) {
        value = PdfThumbnailHelper.getThumbnail(context, fileUri, pageIndex = 0, targetWidthDp = 40)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelectActive) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.padding(end = Dimens.SpaceSm)
                )
            }

            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 52.dp)
                    .clip(RoundedCornerShape(Dimens.RadiusSmall))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val bitmap = thumbnailBitmap
                if (bitmap != null && !bitmap.isRecycled) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(Dimens.SpaceMd))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatMiddleEllipsis(fileName, 24),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (isBackedUp) {
                        Spacer(modifier = Modifier.width(Dimens.SpaceXs))
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = "Backed up",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (isMissingOnPhone) {
                        Spacer(modifier = Modifier.width(Dimens.SpaceXs))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "Not on this phone",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                val pagesText = pluralStringResource(R.plurals.page_count_plural, pageCount, pageCount)
                Text(
                    text = "$toolLabel · $pagesText · $fileSizeText · $formattedDate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isMultiSelectActive) {
                actions()
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RenameFileDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by remember { mutableStateOf(initialName.substringBeforeLast('.')) }
    val renameRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    val doConfirm = {
        if (textValue.isNotBlank()) {
            val newFullName = if (textValue.endsWith(".pdf", ignoreCase = true)) {
                textValue
            } else {
                "$textValue.pdf"
            }
            onConfirm(newFullName)
        }
    }

    AdeelDialog(
        title = "Rename File",
        onDismissRequest = onDismiss,
        onConfirm = doConfirm,
        confirmText = "Rename",
        dismissText = stringResource(id = R.string.action_cancel),
        confirmEnabled = textValue.isNotBlank(),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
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
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { doConfirm() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewRequester(renameRequester)
                        .onFocusChanged { if (it.isFocused) coroutineScope.launch { renameRequester.bringIntoView() } }
                )
            }
        }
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

    val pagesStr = pluralStringResource(R.plurals.page_count_plural, pageCount, pageCount)

    AdeelBottomSheet(
        onDismissRequest = onDismiss,
        title = "File Details"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
        ) {
            DetailRow(label = "File Name", value = fileName)
            DetailRow(label = "File Path", value = filePath)
            DetailRow(label = "File Size", value = fileSizeText)
            DetailRow(label = "Total Pages", value = pagesStr)
            DetailRow(label = "Created Date", value = formattedDate)

            Spacer(modifier = Modifier.height(Dimens.SpaceLg))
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
