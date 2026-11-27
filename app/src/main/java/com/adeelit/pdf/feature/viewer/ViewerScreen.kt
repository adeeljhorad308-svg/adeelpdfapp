package com.adeelit.pdf.feature.viewer

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.ToolTile
import com.adeelit.pdf.core.files.ShareHelper
import com.adeelit.pdf.domain.model.ToolCatalog
import com.adeelit.pdf.domain.model.ToolItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    onBackClick: () -> Unit,
    onToolSelected: (ToolItem, Uri) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ViewerViewModel = hiltViewModel(),
    initialUri: Uri? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        if (initialUri != null && initialUri != Uri.EMPTY) {
            viewModel.loadPdf(initialUri)
        }
    }

    when (val state = uiState) {
        is ViewerUiState.Loading -> {
            Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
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
            var showMenu by remember { mutableStateOf(false) }
            val listState = rememberLazyListState()

            // Observe active page from scroll position
            LaunchedEffect(listState) {
                snapshotFlow { listState.firstVisibleItemIndex }.collect { index ->
                    viewModel.onPageChanged(index)
                }
            }

            Scaffold(
                topBar = {
                    AnimatedVisibility(
                        visible = state.barsVisible,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column {
                            TopAppBar(
                                title = {
                                    Text(
                                        text = state.documentInfo.fileName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                navigationIcon = {
                                    IconButton(onClick = onBackClick) {
                                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                                    }
                                },
                                actions = {
                                    IconButton(onClick = { viewModel.toggleSearch() }) {
                                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                                    }
                                    IconButton(onClick = { viewModel.toggleNightMode() }) {
                                        Icon(imageVector = Icons.Default.DarkMode, contentDescription = "Night Mode")
                                    }
                                    IconButton(onClick = {
                                        state.documentInfo.localCachePath?.let { path ->
                                            ShareHelper.sharePdf(context, java.io.File(path))
                                        }
                                    }) {
                                        Icon(imageVector = Icons.Default.Share, contentDescription = "Share")
                                    }
                                    IconButton(onClick = { showMenu = !showMenu }) {
                                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Menu")
                                    }

                                    DropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Jump to page") },
                                            onClick = {
                                                showMenu = false
                                                viewModel.showJumpToPageDialog(true)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("File info") },
                                            onClick = {
                                                showMenu = false
                                                viewModel.showFileInfoDialog(true)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Tools for this file") },
                                            onClick = {
                                                showMenu = false
                                                viewModel.showToolsSheet(true)
                                            }
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            )

                            if (state.isSearchActive) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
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
                                                    .padding(top = 4.dp, start = 8.dp)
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
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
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
                            .padding(bottom = 24.dp)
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
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Jump to page dialog
            if (state.showJumpToPageDialog) {
                var pageInput by remember { mutableStateOf("${state.currentPageIndex + 1}") }
                AlertDialog(
                    onDismissRequest = { viewModel.showJumpToPageDialog(false) },
                    title = { Text("Jump to Page") },
                    text = {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { pageInput = it },
                            label = { Text("Page number (1 - ${state.totalPages})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                pageInput.toIntOrNull()?.let { targetPage ->
                                    viewModel.jumpToPage(targetPage)
                                }
                            }
                        ) {
                            Text("Go")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.showJumpToPageDialog(false) }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // File Info Dialog
            if (state.showFileInfoDialog) {
                AlertDialog(
                    onDismissRequest = { viewModel.showFileInfoDialog(false) },
                    title = { Text("File Information") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("File Name: ${state.documentInfo.fileName}", style = MaterialTheme.typography.bodyMedium)
                            Text("File Size: ${state.documentInfo.formattedFileSize}", style = MaterialTheme.typography.bodyMedium)
                            Text("Total Pages: ${state.totalPages}", style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.showFileInfoDialog(false) }) {
                            Text("Close")
                        }
                    }
                )
            }

            // Bottom Tools Sheet
            if (state.showToolsSheet) {
                ModalBottomSheet(
                    onDismissRequest = { viewModel.showToolsSheet(false) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Tools for this document",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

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
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(8.dp),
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
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}
