package com.adeelit.pdf.feature.files

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.core.common.formatMiddleEllipsis
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper
import com.adeelit.pdf.data.local.entity.TrashEntity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    onBackClick: () -> Unit,
    onOpenFile: (Uri) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilesViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val trashList by viewModel.trashList.collectAsStateWithLifecycle()
    val selectedItemIds by viewModel.selectedItemIds.collectAsStateWithLifecycle()

    var showMenu by remember { mutableStateOf(false) }
    var itemToDeleteForever by remember { mutableStateOf<TrashEntity?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showMultiDeleteConfirm by remember { mutableStateOf(false) }

    val isMultiSelectActive = selectedItemIds.isNotEmpty()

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
                            viewModel.selectAll(trashList.map {
                                com.adeelit.pdf.data.local.entity.PdfHistoryEntity(
                                    id = it.uuid.ifEmpty { it.id.toString() },
                                    fileName = it.displayName,
                                    filePath = it.originalPath,
                                    fileUri = it.fileUri,
                                    toolTypeCode = "trash",
                                    pageCount = it.pageCount,
                                    fileSize = it.sizeBytes
                                )
                            })
                        }) {
                            Icon(Icons.Default.SelectAll, contentDescription = "Select All")
                        }
                        IconButton(onClick = {
                            val selected = trashList.filter { selectedItemIds.contains(it.uuid.ifEmpty { it.id.toString() }) || selectedItemIds.contains(it.id.toString()) }
                            selected.forEach { viewModel.restoreFromTrash(it) }
                            viewModel.clearSelection()
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Restored ${selected.size} file(s)")
                            }
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Restore Selected")
                        }
                        IconButton(onClick = { showMultiDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Selected Forever", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )
            } else {
                AdeelTopBar(
                    title = "Recently Deleted",
                    onBackClick = onBackClick,
                    actions = {
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "More Options")
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Select") },
                                    onClick = {
                                        showMenu = false
                                        if (trashList.isNotEmpty()) {
                                            viewModel.selectAll(trashList.map {
                                                com.adeelit.pdf.data.local.entity.PdfHistoryEntity(
                                                    id = it.uuid.ifEmpty { it.id.toString() },
                                                    fileName = it.displayName,
                                                    filePath = it.originalPath,
                                                    fileUri = it.fileUri,
                                                    toolTypeCode = "trash",
                                                    pageCount = it.pageCount,
                                                    fileSize = it.sizeBytes
                                                )
                                            })
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Empty trash", color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        if (trashList.isNotEmpty()) {
                                            showEmptyTrashConfirm = true
                                        }
                                    }
                                )
                            }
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
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            val selected = trashList.filter { selectedItemIds.contains(it.uuid.ifEmpty { it.id.toString() }) || selectedItemIds.contains(it.id.toString()) }
                            selected.forEach { viewModel.restoreFromTrash(it) }
                            viewModel.clearSelection()
                            coroutineScope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Restored ${selected.size} file(s)",
                                    actionLabel = "View",
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed && selected.isNotEmpty()) {
                                    onOpenFile(Uri.parse(selected.first().fileUri.ifEmpty { selected.first().originalPath }))
                                }
                            }
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Refresh, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
                                Text("Restore", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        IconButton(onClick = { showMultiDeleteConfirm = true }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete forever", tint = MaterialTheme.colorScheme.error)
                                Text("Delete forever", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Text(
                    text = "Files are deleted forever after 30 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm)
                )
            }

            if (trashList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Dimens.SpaceLg),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = "Trash is Empty",
                        description = "Deleted files stay here for 30 days.",
                        icon = Icons.Default.Delete
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Dimens.SpaceLg),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                ) {
                    items(trashList, key = { it.id }, contentType = { "trash_item" }) { trashItem ->
                        val itemId = trashItem.uuid.ifEmpty { trashItem.id.toString() }
                        val isSelected = selectedItemIds.contains(itemId)

                        TrashItemRow(
                            trashItem = trashItem,
                            isSelected = isSelected,
                            isMultiSelectActive = isMultiSelectActive,
                            onClick = {
                                if (isMultiSelectActive) {
                                    viewModel.toggleItemSelection(itemId)
                                } else {
                                    onOpenFile(Uri.parse(trashItem.fileUri.ifEmpty { trashItem.originalPath }))
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (!isMultiSelectActive) {
                                    viewModel.toggleItemSelection(itemId)
                                }
                            },
                            onRestore = {
                                viewModel.restoreFromTrash(trashItem)
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Restored",
                                        actionLabel = "View",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        onOpenFile(Uri.parse(trashItem.fileUri.ifEmpty { trashItem.originalPath }))
                                    }
                                }
                            },
                            onDeleteForever = {
                                itemToDeleteForever = trashItem
                            }
                        )
                    }
                }
            }
        }
    }

    itemToDeleteForever?.let { item ->
        AdeelDialog(
            title = "Delete forever?",
            message = "\"${item.displayName}\" will be deleted permanently. This can't be undone.",
            onDismissRequest = { itemToDeleteForever = null },
            confirmText = "Delete forever",
            isDestructive = true,
            onConfirm = {
                itemToDeleteForever = null
                viewModel.permanentlyDeleteTrash(
                    context = context,
                    trashEntity = item,
                    onSuccess = {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Deleted forever")
                        }
                    },
                    onError = { msg ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                )
            }
        )
    }

    if (showEmptyTrashConfirm) {
        AdeelDialog(
            title = "Empty trash?",
            message = "Delete all ${trashList.size} files forever? This can't be undone.",
            onDismissRequest = { showEmptyTrashConfirm = false },
            confirmText = "Empty trash",
            isDestructive = true,
            onConfirm = {
                showEmptyTrashConfirm = false
                viewModel.emptyTrash(
                    context = context,
                    onSuccess = { count ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Emptied trash ($count files deleted)")
                        }
                    },
                    onError = { msg ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                )
            }
        )
    }

    if (showMultiDeleteConfirm) {
        val selectedCount = selectedItemIds.size
        AdeelDialog(
            title = "Delete forever?",
            message = "Delete all $selectedCount selected files forever? This can't be undone.",
            onDismissRequest = { showMultiDeleteConfirm = false },
            confirmText = "Delete forever",
            isDestructive = true,
            onConfirm = {
                showMultiDeleteConfirm = false
                val selected = trashList.filter { selectedItemIds.contains(it.uuid.ifEmpty { it.id.toString() }) || selectedItemIds.contains(it.id.toString()) }
                viewModel.permanentlyDeleteSelectedTrash(
                    context = context,
                    items = selected,
                    onSuccess = { count ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Deleted $count file(s) forever")
                        }
                    },
                    onError = { msg ->
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                )
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TrashItemRow(
    trashItem: TrashEntity,
    isSelected: Boolean,
    isMultiSelectActive: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val context = LocalContext.current
    val thumbnailBitmap by produceState<Bitmap?>(initialValue = null, key1 = trashItem.originalPath) {
        value = PdfThumbnailHelper.getThumbnail(context, trashItem.originalPath, pageIndex = 0, targetWidthDp = 40)
    }

    var showRowMenu by remember { mutableStateOf(false) }

    val daysLeft = maxOf(0L, (trashItem.expiresAt - System.currentTimeMillis()) / (24L * 60L * 60L * 1000L))
    val deletedDateStr = SimpleDateFormat("d MMM", Locale.US).format(Date(trashItem.deletedAt))
    val subtitleText = "Deleted $deletedDateStr · $daysLeft days left · ${formatSize(trashItem.sizeBytes)}"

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
                        contentDescription = trashItem.displayName,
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
                Text(
                    text = formatMiddleEllipsis(trashItem.displayName, 28),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Box {
                IconButton(onClick = { showRowMenu = true }) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Actions", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(
                    expanded = showRowMenu,
                    onDismissRequest = { showRowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Restore") },
                        onClick = {
                            showRowMenu = false
                            onRestore()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete forever", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showRowMenu = false
                            onDeleteForever()
                        }
                    )
                }
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}
