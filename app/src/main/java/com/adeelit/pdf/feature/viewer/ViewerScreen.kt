package com.adeelit.pdf.feature.viewer
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelBottomSheet
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.ConfirmDialog
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.ToolTile
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.files.PrintHelper
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.domain.model.ToolCatalog
import com.adeelit.pdf.domain.model.ToolItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    onBackClick: () -> Unit,
    onToolSelected: (ToolItem, Uri) -> Unit,
    initialUri: Uri,
    modifier: Modifier = Modifier,
    viewModel: ViewerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(initialUri) {
        viewModel.loadPdf(initialUri)
    }

    when (val state = uiState) {
        is ViewerUiState.Loading -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(title = stringResource(R.string.s_loading_pdf), onBackClick = onBackClick)
                },
                modifier = modifier.fillMaxSize()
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

        is ViewerUiState.PasswordRequired -> {
            PasswordDialog(
                onDismissRequest = onBackClick,
                onConfirmPassword = { password -> viewModel.submitPassword(password) },
                errorMessage = state.errorMessage
            )
        }

        is ViewerUiState.Ready -> {
            ViewerReadyContent(
                state = state,
                onBackClick = onBackClick,
                onToolSelected = onToolSelected,
                onSetBarsVisibility = viewModel::setBarsVisibility,
                onToggleNightMode = viewModel::toggleNightMode,
                onToggleSearch = viewModel::toggleSearch,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onPreviousSearchResult = viewModel::previousSearchResult,
                onNextSearchResult = viewModel::nextSearchResult,
                onShowJumpToPageDialog = viewModel::showJumpToPageDialog,
                onJumpToPage = viewModel::jumpToPage,
                onShowFileInfoDialog = viewModel::showFileInfoDialog,
                onShowToolsSheet = viewModel::showToolsSheet,
                onRenamePdf = viewModel::renamePdf,
                onDeleteToTrash = { onDeleted -> viewModel.deleteToTrash(onDeleted) },
                onToggleBarsVisibility = viewModel::toggleBarsVisibility,
                getPageBitmap = { idx, width -> viewModel.getPageBitmap(idx, width, state.isNightMode) },
                modifier = modifier,
                listState = listState,
                onPageChanged = viewModel::onPageChanged
            )
        }

        is ViewerUiState.Error -> {
            Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = stringResource(R.string.s_cannot_open_pdf),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = onBackClick
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ViewerReadyContent(
    state: ViewerUiState.Ready,
    onBackClick: () -> Unit,
    onToolSelected: (ToolItem, Uri) -> Unit,
    onSetBarsVisibility: (Boolean) -> Unit,
    onToggleNightMode: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onPreviousSearchResult: () -> Unit,
    onNextSearchResult: () -> Unit,
    onShowJumpToPageDialog: (Boolean) -> Unit,
    onJumpToPage: (Int) -> Unit,
    onShowFileInfoDialog: (Boolean) -> Unit,
    onShowToolsSheet: (Boolean) -> Unit,
    onRenamePdf: (String) -> Unit,
    onDeleteToTrash: (() -> Unit) -> Unit,
    onToggleBarsVisibility: () -> Unit,
    getPageBitmap: (suspend (pageIndex: Int, widthPx: Int) -> Bitmap?)? = null,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onPageChanged: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val scrollScope = androidx.compose.runtime.rememberCoroutineScope()

    // Going to the next or previous search match scrolls to the page it is on.
    LaunchedEffect(state.currentMatchIndex, state.searchResults) {
        if (state.searchResults.isNotEmpty()) listState.scrollToItem(state.currentPageIndex)
    }

    // Keep the "1 / N" pill in step with the page being read.
    LaunchedEffect(listState) {
        // The page under the middle of the screen counts as "current"; at the very end of the
        // list it is always the last page (the last pages can never reach the middle).
        androidx.compose.runtime.snapshotFlow {
            val info = listState.layoutInfo
            val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
            val atMiddle = info.visibleItemsInfo.firstOrNull { item ->
                middle >= item.offset && middle < item.offset + item.size
            }?.index
            val last = info.visibleItemsInfo.lastOrNull()
            // The last page is fully on screen (nothing left to scroll): it is the current page.
            val lastPageFullyShown = last != null && last.index == info.totalItemsCount - 1 &&
                last.offset + last.size <= info.viewportEndOffset + info.afterContentPadding
            when {
                lastPageFullyShown || (info.totalItemsCount > 0 && !listState.canScrollForward) ->
                    info.totalItemsCount - 1
                else -> atMiddle ?: listState.firstVisibleItemIndex
            }
        }.collect { onPageChanged(it) }
    }

    // Handle scroll to hide/show action bar
    var previousIndex by remember { mutableIntStateOf(0) }
    var previousScrollOffset by remember { mutableIntStateOf(0) }

    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        val currentIndex = listState.firstVisibleItemIndex
        val currentOffset = listState.firstVisibleItemScrollOffset
        if (state.isSearchActive) {
            // Keep the search bar and match counter on screen while jumping between matches.
            onSetBarsVisibility(true)
        } else if (currentIndex > previousIndex || (currentIndex == previousIndex && currentOffset > previousScrollOffset + 15)) {
            onSetBarsVisibility(false)
        } else if (currentIndex < previousIndex || (currentIndex == previousIndex && currentOffset < previousScrollOffset - 15)) {
            onSetBarsVisibility(true)
        }
        previousIndex = currentIndex
        previousScrollOffset = currentOffset
    }

    Scaffold(
        topBar = {
            AnimatedVisibility(
                visible = state.barsVisible,
                enter = slideInVertically(initialOffsetY = { -it }),
                exit = slideOutVertically(targetOffsetY = { -it })
            ) {
                Column {
                    AdeelTopBar(
                        title = com.adeelit.pdf.core.common.cleanDisplayName(state.documentInfo.fileName),
                        onBackClick = onBackClick,
                        actions = {
                            IconButton(onClick = onToggleNightMode) {
                                Icon(
                                    painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_dark_mode),
                                    contentDescription = stringResource(R.string.s_toggle_night_mode),
                                    tint = if (state.isNightMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = onToggleSearch) {
                                Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_search), contentDescription = stringResource(R.string.s_search))
                            }
                            var menuExpanded by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_more_vert), contentDescription = stringResource(R.string.s_more_options))
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.s_all_pages)) },
                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_format_list_numbered), contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            onShowJumpToPageDialog(true)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.s_file_info)) },
                                        leadingIcon = { Icon(painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_info), contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            onShowFileInfoDialog(true)
                                        }
                                    )
                                }
                            }
                        }
                    )

                    if (state.isSearchActive) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(Dimens.SpaceSm)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = state.searchQuery,
                                        onValueChange = onSearchQueryChanged,
                                        placeholder = { Text(stringResource(R.string.s_search_text_in_pdf)) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { onNextSearchResult() }),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = onPreviousSearchResult) {
                                        Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_chevron_left), contentDescription = stringResource(R.string.s_previous_match))
                                    }
                                    Text(
                                        text = if (state.searchResults.isNotEmpty()) {
                                            "${state.currentMatchIndex + 1}/${state.searchResults.size}"
                                        } else "0/0",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    IconButton(onClick = onNextSearchResult) {
                                        Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_chevron_right), contentDescription = stringResource(R.string.s_next_match))
                                    }
                                    IconButton(onClick = onToggleSearch) {
                                        Icon(painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_close), contentDescription = stringResource(R.string.s_close_search))
                                    }
                                }

                                if (state.isScannedPdf) {
                                    Text(
                                        text = stringResource(R.string.s_scanned_pdf_detected_use_extract_text_oc),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = Dimens.SpaceXs, start = Dimens.SpaceSm)
                                            .clickable {
                                                onToolSelected(ToolCatalog.OCR, state.documentInfo.uri)
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onToggleBarsVisibility()
                }
        ) {
            val configuration = LocalConfiguration.current
            val density = LocalDensity.current
            val screenWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }

            val getPageBitmapLambda: (suspend (Int, Int) -> Bitmap?)? = remember(state.isNightMode, getPageBitmap) {
                if (getPageBitmap != null) {
                    { idx, width -> getPageBitmap(idx, width) }
                } else null
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = Dimens.SpaceMd,
                    bottom = 72.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                )
            ) {
                items(state.totalPages, key = { pageIndex -> pageIndex }, contentType = { "pdf_page" }) { pageIndex ->
                    PdfPageItem(
                        pageIndex = pageIndex,
                        screenWidthPx = screenWidthPx,
                        isNightMode = state.isNightMode,
                        getPageBitmap = getPageBitmapLambda
                    )
                }
            }

            // Page Pill Indicator
            AnimatedVisibility(
                visible = state.barsVisible,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 68.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = state.pagePillText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm)
                    )
                }
            }

            // Bottom Action Bar (56 dp, icon + label: Compress, Split, Rotate, Share, More)
            AnimatedVisibility(
                visible = state.barsVisible,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp
                ) {
                    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp + bottomPadding)
                            .padding(bottom = bottomPadding)
                            .padding(horizontal = Dimens.SpaceSm),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViewerBottomBarItem(
                            icon = com.adeelit.pdf.R.drawable.ic_sym_compress,
                            label = stringResource(R.string.s_compress),
                            onClick = { onToolSelected(ToolCatalog.COMPRESS, state.documentInfo.uri) }
                        )
                        ViewerBottomBarItem(
                            icon = com.adeelit.pdf.R.drawable.ic_sym_call_split,
                            label = stringResource(R.string.s_split),
                            onClick = { onToolSelected(ToolCatalog.SPLIT, state.documentInfo.uri) }
                        )
                        ViewerBottomBarItem(
                            icon = com.adeelit.pdf.R.drawable.ic_sym_rotate_right,
                            label = stringResource(R.string.s_rotate),
                            onClick = { onToolSelected(ToolCatalog.ROTATE, state.documentInfo.uri) }
                        )
                        ViewerBottomBarItem(
                            icon = com.adeelit.pdf.R.drawable.ic_sym_share,
                            label = stringResource(R.string.pdf_to_word_share),
                            onClick = { ShareHelper.shareUri(context, state.documentInfo.uri) }
                        )
                        ViewerBottomBarItem(
                            icon = com.adeelit.pdf.R.drawable.ic_sym_more_horiz,
                            label = stringResource(R.string.s_more),
                            onClick = { onShowToolsSheet(true) }
                        )
                    }
                }
            }
        }
    }

    // Page grid: tap a page to jump straight to it
    if (state.showJumpToPageDialog) {
        AdeelBottomSheet(
            onDismissRequest = { onShowJumpToPageDialog(false) },
            title = stringResource(R.string.s_go_to_page)
        ) {
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
                contentPadding = PaddingValues(Dimens.SpaceMd),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceMd),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
            ) {
                items(state.totalPages, key = { it }) { pageIndex ->
                    val thumb by produceState<Bitmap?>(initialValue = null, key1 = pageIndex) {
                        value = getPageBitmap?.invoke(pageIndex, 240)
                    }
                    val isCurrent = pageIndex == state.currentPageIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            onJumpToPage(pageIndex + 1)
                            scrollScope.launch { listState.scrollToItem(pageIndex) }
                        }
                    ) {
                        Card(
                            shape = RoundedCornerShape(Dimens.RadiusSmall),
                            border = androidx.compose.foundation.BorderStroke(
                                if (isCurrent) 2.dp else 1.dp,
                                if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                        ) {
                            val bmp = thumb
                            if (bmp != null && !bmp.isRecycled) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Page ${pageIndex + 1}",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Text(
                            text = "${pageIndex + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = Dimens.SpaceXs)
                        )
                    }
                }
            }
        }
    }

    // File Info Dialog
    if (state.showFileInfoDialog) {
        val totalPagesStr = pluralStringResource(R.plurals.page_count_plural, state.totalPages, state.totalPages)
        AdeelDialog(
            title = stringResource(R.string.s_file_information),
            onDismissRequest = { onShowFileInfoDialog(false) },
            onConfirm = { onShowFileInfoDialog(false) },
            confirmText = stringResource(R.string.action_ok),
            dismissText = null,
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
                    Text("File Name: ${state.documentInfo.fileName}", style = MaterialTheme.typography.bodyMedium)
                    Text("File Size: ${state.documentInfo.formattedFileSize}", style = MaterialTheme.typography.bodyMedium)
                    Text("Total Pages: $totalPagesStr", style = MaterialTheme.typography.bodyMedium)
                }
            }
        )
    }

    // Rename Dialog
    if (showRenameDialog) {
        var newName by remember { mutableStateOf(state.documentInfo.fileName.substringBeforeLast('.')) }
        val doRename = {
            if (newName.isNotBlank()) {
                val fullNewName = if (newName.endsWith(".pdf", ignoreCase = true)) newName else "$newName.pdf"
                onRenamePdf(fullNewName)
                showRenameDialog = false
            }
        }
        AdeelDialog(
            title = stringResource(R.string.s_rename_file_2),
            onDismissRequest = { showRenameDialog = false },
            onConfirm = { doRename() },
            confirmText = stringResource(R.string.s_rename),
            dismissText = stringResource(id = R.string.action_cancel),
            content = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.s_file_name)) },
                    suffix = { Text(".pdf") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { doRename() }),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    // Delete Dialog
    if (showDeleteDialog) {
        ConfirmDialog(
            title = stringResource(R.string.s_move_to_recently_deleted),
            message = "\"${state.documentInfo.fileName}\" will be moved to Recently Deleted. You can restore it within 30 days.",
            confirmText = stringResource(R.string.s_move_to_trash),
            onConfirm = {
                showDeleteDialog = false
                onDeleteToTrash { onBackClick() }
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    // Bottom Tools Sheet (ALL tools that accept this file)
    if (state.showToolsSheet) {
        AdeelBottomSheet(
            onDismissRequest = { onShowToolsSheet(false) },
            title = stringResource(R.string.s_tools_for_this_document)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
            ) {
                val allDocumentTools = listOf(
                    ToolCatalog.ORGANIZE,
                    ToolCatalog.PROTECT,
                    ToolCatalog.UNLOCK,
                    ToolCatalog.OCR,
                    ToolCatalog.PDF_TO_IMAGES,
                    ToolCatalog.PAGE_NUMBERS,
                    ToolCatalog.WATERMARK,
                    ToolCatalog.SIGN,
                    ToolCatalog.MERGE
                )

                allDocumentTools.forEach { tool ->
                    ToolTile(
                        name = if (tool.id == "merge") "Merge with other files" else stringResource(id = tool.nameResId),
                        description = stringResource(id = tool.descriptionResId),
                        icon = tool.icon,
                        isAvailable = tool.isAvailable,
                        onClick = {
                            onShowToolsSheet(false)
                            onToolSelected(tool, state.documentInfo.uri)
                        }
                    )
                }

                ToolTile(
                    name = stringResource(R.string.s_print_document),
                    description = "Send file to printer or save as PDF",
                    icon = com.adeelit.pdf.R.drawable.ic_sym_print,
                    isAvailable = true,
                    onClick = {
                        onShowToolsSheet(false)
                        PrintHelper.printPdf(context, state.documentInfo.uri, state.documentInfo.fileName)
                    }
                )

                ToolTile(
                    name = stringResource(R.string.s_rename_file_2),
                    description = "Change the document file name",
                    icon = com.adeelit.pdf.R.drawable.ic_sym_edit,
                    isAvailable = true,
                    onClick = {
                        onShowToolsSheet(false)
                        showRenameDialog = true
                    }
                )

                ToolTile(
                    name = stringResource(R.string.s_delete_file_2),
                    description = "Move file to Recently Deleted",
                    icon = com.adeelit.pdf.R.drawable.ic_sym_delete,
                    isAvailable = true,
                    onClick = {
                        onShowToolsSheet(false)
                        showDeleteDialog = true
                    }
                )

                Spacer(modifier = Modifier.height(Dimens.SpaceLg))
            }
        }
    }
}

@Composable
private fun ViewerBottomBarItem(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.SpaceSm, vertical = Dimens.SpaceXs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PdfPageItem(
    pageIndex: Int,
    screenWidthPx: Int,
    isNightMode: Boolean,
    getPageBitmap: (suspend (pageIndex: Int, widthPx: Int) -> Bitmap?)? = null
) {
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = pageIndex, key2 = screenWidthPx, key3 = isNightMode) {
        if (getPageBitmap != null) {
            value = getPageBitmap(pageIndex, screenWidthPx)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(350.dp)
            .padding(horizontal = Dimens.SpaceMd, vertical = Dimens.SpaceXs),
        shape = RoundedCornerShape(Dimens.RadiusSmall),
        colors = CardDefaults.cardColors(
            containerColor = if (isNightMode) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            val bitmap = bitmapState.value
            if (bitmap != null && !bitmap.isRecycled) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1}",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(if (isNightMode) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Page ${pageIndex + 1}", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
