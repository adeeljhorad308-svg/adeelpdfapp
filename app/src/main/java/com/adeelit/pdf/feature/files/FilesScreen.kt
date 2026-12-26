package com.adeelit.pdf.feature.files
import androidx.compose.ui.res.painterResource

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.cleanDisplayName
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
import android.widget.Toast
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
    onTrashClick: () -> Unit = {},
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
    val selectedItemIds by viewModel.selectedItemIds.collectAsStateWithLifecycle()

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var renamingItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var detailsItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var itemToDeleteToTrash by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var itemToRemoveFromList by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var missingFileItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var relocatingItem by remember { mutableStateOf<PdfHistoryEntity?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showMultiTrashConfirm by remember { mutableStateOf(false) }

    val isMultiSelectActive = selectedItemIds.isNotEmpty()

    val importPdfsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importPdfs(context, uris) { count ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.msg_imported_count, count))
                }
            }
        }
    }

    val locateFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val item = relocatingItem
        if (uri != null && item != null) {
            viewModel.relocateFile(item, uri, context) { success, errorMsg ->
                coroutineScope.launch {
                    if (success) {
                        snackbarHostState.showSnackbar(context.getString(R.string.msg_file_located))
                    } else {
                        snackbarHostState.showSnackbar(errorMsg ?: context.getString(R.string.msg_locate_failed))
                    }
                }
            }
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
                            Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_close), contentDescription = stringResource(R.string.s_clear_selection))
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            viewModel.selectAll(historyUiList.map { it.entity })
                        }) {
                            Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_select_all), contentDescription = stringResource(R.string.s_select_all))
                        }
                        IconButton(onClick = { showMultiTrashConfirm = true }) {
                            Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_delete), contentDescription = stringResource(R.string.s_move_selected_to_trash), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
            } else {
                AdeelTopBar(
                    title = stringResource(id = R.string.files_title),
                    actions = {
                        IconButton(onClick = { importPdfsLauncher.launch(arrayOf("application/pdf")) }) {
                            Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_draft), contentDescription = stringResource(R.string.s_import_pdfs))
                        }

                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_sort), contentDescription = stringResource(R.string.s_sort_files))
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(option.titleRes)) },
                                        onClick = {
                                            showSortMenu = false
                                            viewModel.onSortChanged(option)
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(onClick = onTrashClick) {
                            Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_delete), contentDescription = stringResource(R.string.s_recently_deleted), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (isMultiSelectActive) {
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
                                Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_share), contentDescription = stringResource(R.string.pdf_to_word_share))
                                Text(stringResource(R.string.pdf_to_word_share), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        IconButton(onClick = {
                            if (selectedUris.isNotEmpty()) {
                                onToolSelected(ToolCatalog.MERGE, selectedUris.first())
                            }
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_merge), contentDescription = stringResource(R.string.s_merge))
                                Text(stringResource(R.string.s_merge), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        IconButton(onClick = {
                            if (selectedUris.isNotEmpty()) {
                                onToolSelected(ToolCatalog.COMPRESS, selectedUris.first())
                            }
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_compress), contentDescription = stringResource(R.string.s_compress))
                                Text(stringResource(R.string.s_compress), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        IconButton(onClick = { showMultiTrashConfirm = true }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_delete), contentDescription = stringResource(R.string.s_trash), tint = MaterialTheme.colorScheme.error)
                                Text(stringResource(R.string.s_trash), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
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
                placeholderText = "Search saved PDFs...",
                modifier = Modifier.padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm)
            )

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
                            text = stringResource(filter.titleRes),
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

            val missingItems = historyUiList.filter { it.isMissingOnPhone }
            val visibleList = historyUiList.filter { !it.isMissingOnPhone }

            if (missingItems.isNotEmpty() && searchQuery.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusMedium),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceXs)
                ) {
                    Row(
                        modifier = Modifier.padding(start = Dimens.SpaceMd, top = Dimens.SpaceXs, bottom = Dimens.SpaceXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (missingItems.size == 1) "1 file is not on this phone" else "${missingItems.size} files are not on this phone",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.TextButton(onClick = {
                            viewModel.removeHistoryItems(missingItems.map { it.entity.id })
                            coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.msg_cleaned_up)) }
                        }) {
                            Text(stringResource(R.string.s_clean_up))
                        }
                    }
                }
            }

            if (visibleList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Dimens.SpaceLg),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = if (searchQuery.isNotEmpty()) stringResource(id = R.string.search_empty) else stringResource(id = R.string.files_empty_title),
                        description = if (searchQuery.isNotEmpty()) searchQuery else stringResource(id = R.string.files_empty_subtitle),
                        icon = if (searchQuery.isNotEmpty()) com.adeelit.pdf.R.drawable.ic_sym_search else com.adeelit.pdf.R.drawable.ic_sym_draft,
                        actionButton = {
                            if (searchQuery.isEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                                ) {
                                    PrimaryButton(
                                        text = stringResource(R.string.s_import_pdf),
                                        onClick = { importPdfsLauncher.launch(arrayOf("application/pdf")) }
                                    )
                                }
                            }
                        }
                    )
                }
            } else {
                val grouped = visibleList.groupBy { it.dateGroup }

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
                                        } else if (item.fileName.endsWith(".docx", ignoreCase = true)) {
                                            if (!ShareHelper.openDocx(context, uri)) {
                                                Toast.makeText(context, context.getString(R.string.msg_no_word_app), Toast.LENGTH_LONG).show()
                                            }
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
                                                Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_more_vert), contentDescription = stringResource(R.string.s_more_options))
                                            }

                                            DropdownMenu(
                                                expanded = menuExpanded,
                                                onDismissRequest = { menuExpanded = false }
                                            ) {
                                                if (uiItem.isMissingOnPhone) {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_locate_file)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_find_in_page), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            relocatingItem = item
                                                            locateFileLauncher.launch(arrayOf("application/pdf"))
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_remove_from_list)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_delete), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            itemToRemoveFromList = item
                                                        }
                                                    )
                                                } else {
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.pdf_to_word_share)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_share), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            ShareHelper.shareUri(context, uri)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_compress)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_compress), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            onToolSelected(ToolCatalog.COMPRESS, uri)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_split)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_call_split), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            onToolSelected(ToolCatalog.SPLIT, uri)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_rotate)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_rotate_right), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            onToolSelected(ToolCatalog.ROTATE, uri)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.tool_organize_name)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_call_split), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            onToolSelected(ToolCatalog.ORGANIZE, uri)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.tool_protect_name)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_lock), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            onToolSelected(ToolCatalog.PROTECT, uri)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.tool_ocr_name)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_text_snippet), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            onToolSelected(ToolCatalog.OCR, uri)
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_rename)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_edit), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            renamingItem = item
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_file_details)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_info), contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            detailsItem = item
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text(stringResource(R.string.s_move_to_trash)) },
                                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_delete), contentDescription = null) },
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

    missingFileItem?.let { item ->
        AdeelDialog(
            title = stringResource(R.string.s_not_on_this_phone),
            message = "\"${item.fileName}\" is in your cloud backup history but not saved on this device.",
            onDismissRequest = {
                val target = missingFileItem
                missingFileItem = null
                itemToRemoveFromList = target
            },
            confirmText = stringResource(R.string.s_locate_file),
            dismissText = stringResource(R.string.s_remove_from_list),
            onConfirm = {
                relocatingItem = item
                missingFileItem = null
                locateFileLauncher.launch(arrayOf("application/pdf"))
            }
        )
    }

    itemToRemoveFromList?.let { item ->
        AdeelDialog(
            title = stringResource(R.string.s_remove_from_list_2),
            message = stringResource(R.string.s_this_only_removes_the_entry_no_file_on_y),
            onDismissRequest = { itemToRemoveFromList = null },
            confirmText = stringResource(R.string.s_remove),
            dismissText = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                val target = itemToRemoveFromList
                itemToRemoveFromList = null
                if (target != null) {
                    viewModel.removeHistoryItem(target.id)
                    coroutineScope.launch {
                        val result = snackbarHostState.showSnackbar(
                            message = context.getString(R.string.msg_removed_from_list),
                            actionLabel = "Undo",
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.restoreHistoryItem(target)
                        }
                    }
                }
            }
        )
    }

    itemToDeleteToTrash?.let { item ->
        ConfirmDialog(
            title = stringResource(R.string.s_move_to_recently_deleted),
            message = "\"${item.fileName}\" will be moved to Recently Deleted. You can restore it anytime within 30 days.",
            confirmText = stringResource(R.string.s_move_to_trash),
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

    if (showMultiTrashConfirm) {
        AdeelDialog(
            title = stringResource(R.string.s_move_to_recently_deleted),
            message = "Move ${selectedItemIds.size} selected file(s) to Recently Deleted? You can restore them anytime within 30 days.",
            onDismissRequest = { showMultiTrashConfirm = false },
            dismissText = stringResource(R.string.action_cancel),
            confirmText = stringResource(R.string.s_move_to_trash),
            isDestructive = true,
            onConfirm = {
                showMultiTrashConfirm = false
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
            }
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
    val isText = fileName.endsWith(".txt", ignoreCase = true) || fileName.endsWith(".docx", ignoreCase = true) || toolLabel.contains("ocr", ignoreCase = true)
    val isImage = fileName.endsWith(".jpg", ignoreCase = true) || fileName.endsWith(".png", ignoreCase = true) || fileName.endsWith(".jpeg", ignoreCase = true) || toolLabel.contains("pdf to image", ignoreCase = true) || toolLabel.contains("exported", ignoreCase = true) || fileName.contains("pages)", ignoreCase = true)

    val initialBitmap = remember(fileUri) {
        if (!isText && !isImage) {
            PdfThumbnailHelper.getMemoryCached(fileUri, 0, 40)
        } else null
    }

    val thumbnailBitmap by produceState<android.graphics.Bitmap?>(initialValue = initialBitmap, key1 = fileUri) {
        if (value == null && !isText && !isImage) {
            value = PdfThumbnailHelper.getThumbnail(context, fileUri, pageIndex = 0, targetWidthDp = 40)
        }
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
                if (isImage) {
                    AsyncImage(
                        model = fileUri,
                        contentDescription = fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isText) {
                    Icon(
                        painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_description),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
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
                            painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_draft),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(Dimens.SpaceMd))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatMiddleEllipsis(cleanDisplayName(fileName), 28),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.weight(weight = 1f, fill = false)
                    )
                    if (isBackedUp) {
                        Spacer(modifier = Modifier.width(Dimens.SpaceXs))
                        Icon(
                            painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_cloud_done),
                            contentDescription = stringResource(R.string.s_backed_up),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (isMissingOnPhone) {
                        Spacer(modifier = Modifier.width(Dimens.SpaceXs))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = stringResource(R.string.s_not_on_phone),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val pagesStr = pluralStringResource(R.plurals.page_count_plural, pageCount, pageCount)
                    val detailsStr = when {
                        isText -> "$toolLabel · $fileSizeText · $formattedDate"
                        isImage -> "Image · $fileSizeText · $formattedDate"
                        pageCount > 0 -> "$toolLabel · $pagesStr · $fileSizeText · $formattedDate"
                        else -> "$toolLabel · $fileSizeText · $formattedDate"
                    }
                    Text(
                        text = detailsStr,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            actions()
        }
    }
}

@Composable
fun RenameFileDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName.substringBeforeLast(".pdf")) }
    AdeelDialog(
        title = stringResource(R.string.s_rename_pdf),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.s_rename),
        onConfirm = { onConfirm(name) }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileInfoBottomSheet(
    fileName: String,
    filePath: String,
    fileSizeText: String,
    pageCount: Int,
    timestamp: Long,
    onDismiss: () -> Unit
) {
    AdeelBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.SpaceLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
        ) {
            Text(text = stringResource(R.string.s_file_details), style = MaterialTheme.typography.titleLarge)
            Text(text = "Name: $fileName", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Path: $filePath", style = MaterialTheme.typography.bodySmall)
            Text(text = "Size: $fileSizeText", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Pages: $pageCount", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Created: ${SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.US).format(Date(timestamp))}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun formatSize(bytes: Long): String {
    return com.adeelit.pdf.core.common.formatFileSize(bytes)
}

@Composable
fun SkeletonFileRow(
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp),
        shape = RoundedCornerShape(Dimens.RadiusMedium),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.SpaceMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 52.dp)
                    .clip(RoundedCornerShape(Dimens.RadiusSmall))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            )
            Spacer(modifier = Modifier.width(Dimens.SpaceMd))
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                )
            }
        }
    }
}
