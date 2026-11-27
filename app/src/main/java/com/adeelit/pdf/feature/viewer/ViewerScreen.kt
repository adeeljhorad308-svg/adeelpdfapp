package com.adeelit.pdf.feature.viewer

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelBottomSheet
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.ToolTile
import com.adeelit.pdf.core.designsystem.theme.Dimens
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
                    AdeelTopBar(title = "Loading PDF...", onBackClick = onBackClick)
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
            Scaffold(
                topBar = {
                    AnimatedVisibility(
                        visible = state.barsVisible,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column {
                            AdeelTopBar(
                                title = state.documentInfo.fileName,
                                onBackClick = onBackClick,
                                actions = {
                                    IconButton(onClick = viewModel::toggleNightMode) {
                                        Icon(
                                            imageVector = Icons.Default.DarkMode,
                                            contentDescription = "Toggle Night Mode",
                                            tint = if (state.isNightMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(onClick = viewModel::toggleSearch) {
                                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                                    }
                                    var menuExpanded by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(onClick = { menuExpanded = true }) {
                                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More options")
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Jump to page") },
                                                onClick = {
                                                    menuExpanded = false
                                                    viewModel.showJumpToPageDialog(true)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("File info") },
                                                onClick = {
                                                    menuExpanded = false
                                                    viewModel.showFileInfoDialog(true)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Share") },
                                                onClick = {
                                                    menuExpanded = false
                                                    com.adeelit.pdf.core.files.ShareHelper.shareUri(context, initialUri)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Tools") },
                                                onClick = {
                                                    menuExpanded = false
                                                    viewModel.showToolsSheet(true)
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
                                                onValueChange = viewModel::onSearchQueryChanged,
                                                placeholder = { Text("Search text in PDF...") },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = { viewModel.previousSearchResult() }) {
                                                Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Previous match")
                                            }
                                            Text(
                                                text = if (state.searchResults.isNotEmpty()) {
                                                    "${state.currentMatchIndex + 1}/${state.searchResults.size}"
                                                } else "0/0",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            IconButton(onClick = { viewModel.nextSearchResult() }) {
                                                Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Next match")
                                            }
                                            IconButton(onClick = { viewModel.toggleSearch() }) {
                                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Close search")
                                            }
                                        }

                                        if (state.isScannedPdf) {
                                            Text(
                                                text = "Scanned PDF detected. Use Extract Text (OCR) tool to search text.",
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
                            viewModel.toggleBarsVisibility()
                        }
                ) {
                    val configuration = LocalConfiguration.current
                    val density = LocalDensity.current
                    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }

                    val getPageBitmapLambda: suspend (Int, Int) -> Bitmap? = remember(state.isNightMode) {
                        { idx, width -> viewModel.getPageBitmap(idx, width, state.isNightMode) }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = Dimens.SpaceMd)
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

                    // Floating Page Pill Indicator
                    AnimatedVisibility(
                        visible = state.barsVisible,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = Dimens.SpaceXl)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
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
                }
            }

            // Jump to page dialog
            if (state.showJumpToPageDialog) {
                var pageInput by remember { mutableStateOf("${state.currentPageIndex + 1}") }
                AdeelDialog(
                    title = "Jump to Page",
                    onDismissRequest = { viewModel.showJumpToPageDialog(false) },
                    onConfirm = {
                        pageInput.toIntOrNull()?.let { targetPage ->
                            viewModel.jumpToPage(targetPage)
                        }
                    },
                    confirmText = "Go",
                    dismissText = stringResource(id = R.string.action_cancel),
                    content = {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { pageInput = it },
                            label = { Text("Page number (1 - ${state.totalPages})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }

            // File Info Dialog
            if (state.showFileInfoDialog) {
                AdeelDialog(
                    title = "File Information",
                    onDismissRequest = { viewModel.showFileInfoDialog(false) },
                    onConfirm = { viewModel.showFileInfoDialog(false) },
                    confirmText = "OK",
                    dismissText = null,
                    content = {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
                            Text("File Name: ${state.documentInfo.fileName}", style = MaterialTheme.typography.bodyMedium)
                            Text("File Size: ${state.documentInfo.formattedFileSize}", style = MaterialTheme.typography.bodyMedium)
                            Text("Total Pages: ${state.totalPages}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                )
            }

            // Bottom Tools Sheet
            if (state.showToolsSheet) {
                AdeelBottomSheet(
                    onDismissRequest = { viewModel.showToolsSheet(false) },
                    title = "Tools for this document"
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
                    ) {
                        val quickTools = listOf(
                            ToolCatalog.ROTATE,
                            ToolCatalog.COMPRESS,
                            ToolCatalog.SPLIT,
                            ToolCatalog.PROTECT,
                            ToolCatalog.OCR
                        )

                        quickTools.forEach { tool ->
                            ToolTile(
                                name = stringResource(id = tool.nameResId),
                                description = stringResource(id = tool.descriptionResId),
                                icon = tool.icon,
                                isAvailable = tool.isAvailable,
                                onClick = {
                                    viewModel.showToolsSheet(false)
                                    onToolSelected(tool, state.documentInfo.uri)
                                }
                            )
                        }
                    }
                }
            }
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
                        title = "Cannot open PDF",
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = onBackClick
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPageItem(
    pageIndex: Int,
    screenWidthPx: Int,
    isNightMode: Boolean,
    getPageBitmap: suspend (pageIndex: Int, widthPx: Int) -> Bitmap?
) {
    val bitmapState = produceState<Bitmap?>(initialValue = null, key1 = pageIndex, key2 = screenWidthPx, key3 = isNightMode) {
        value = getPageBitmap(pageIndex, screenWidthPx)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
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
                    CircularProgressIndicator(modifier = Modifier.size(Dimens.IconLarge))
                }
            }
        }
    }
}
