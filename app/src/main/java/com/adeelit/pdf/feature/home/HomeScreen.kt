package com.adeelit.pdf.feature.home

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.formatMiddleEllipsis
import com.adeelit.pdf.core.designsystem.component.AccountAvatar
import com.adeelit.pdf.core.designsystem.component.AdeelBottomSheet
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.SearchField
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.component.SectionHeader
import com.adeelit.pdf.core.designsystem.theme.AdeelMotion
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.PdfThumbnailHelper
import com.adeelit.pdf.domain.model.ToolCatalog
import com.adeelit.pdf.domain.model.ToolItem
import com.adeelit.pdf.domain.model.hintResId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onToolClick: (ToolItem) -> Unit,
    onOpenPdfClick: () -> Unit,
    onScanClick: () -> Unit,
    onAboutClick: () -> Unit = {},
    onSignInClick: () -> Unit = {},
    onOpenFile: (Uri) -> Unit = {},
    onToolWithUriSelected: (ToolItem, Uri) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // A file may have been deleted or moved while the app was in the background: check again on return.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        viewModel.refreshRecents()
        onPauseOrDispose { }
    }
    var showAccountBottomSheet by remember { mutableStateOf(false) }
    var actionFile by remember { mutableStateOf<RecentFile?>(null) }
    val haptic = LocalHapticFeedback.current
    val isSearching = uiState.searchQuery.isNotBlank()

    if (uiState.showSignOutDialog) {
        AdeelDialog(
            title = stringResource(R.string.s_sign_out),
            message = stringResource(R.string.s_your_files_stay_on_this_phone),
            onDismissRequest = viewModel::dismissSignOutDialog,
            confirmText = stringResource(R.string.s_sign_out_2),
            onConfirm = viewModel::signOut
        )
    }

    if (uiState.showDeleteAccountDialog) {
        AdeelDialog(
            title = stringResource(R.string.s_delete_account),
            message = stringResource(R.string.s_this_will_permanently_delete_your_univer),
            onDismissRequest = viewModel::dismissDeleteAccountDialog,
            confirmText = stringResource(R.string.s_delete_account_2),
            onConfirm = viewModel::deleteAccount,
            isDestructive = true
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                windowInsets = TopAppBarDefaults.windowInsets,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_adeel_mark),
                            contentDescription = stringResource(R.string.s_logo),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(Dimens.IconHero)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAccountBottomSheet = true }) {
                        AccountAvatar(
                            userProfile = uiState.userProfile,
                            size = 40.dp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            SearchField(
                query = uiState.searchQuery,
                onQueryChange = viewModel::onSearchQueryChanged,
                onClearQuery = viewModel::clearSearch,
                placeholderText = "Search tools",
                modifier = Modifier.padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                modifier = Modifier.fillMaxSize()
            ) {
                if (!isSearching) {
                    item(key = "hero", span = { GridItemSpan(2) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
                        ) {
                            HeroActionCard(
                                title = stringResource(R.string.s_scan_document),
                                subtitle = stringResource(R.string.s_camera_to_pdf),
                                iconRes = R.drawable.ic_sym_document_scanner,
                                isPrimary = true,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onScanClick()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            HeroActionCard(
                                title = stringResource(R.string.quick_action_open),
                                subtitle = stringResource(R.string.s_pick_file_to_view),
                                iconRes = R.drawable.ic_sym_folder_open,
                                isPrimary = false,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenPdfClick()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item(key = "recent_header", span = { GridItemSpan(2) }) {
                        SectionHeader(title = stringResource(id = R.string.home_recent_files))
                    }
                    item(key = "recent_row", span = { GridItemSpan(2) }) {
                        if (uiState.recentFiles.isEmpty()) {
                            RecentEmptyCard(onOpenPdfClick = onOpenPdfClick)
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                                contentPadding = PaddingValues(end = Dimens.SpaceLg)
                            ) {
                                items(uiState.recentFiles, key = { it.id }, contentType = { "recent" }) { file ->
                                    RecentFileCard(
                                        file = file,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            actionFile = file
                                        }
                                    )
                                }
                            }
                        }
                    }

                    ToolCatalog.HOME_GROUPS.forEach { (titleRes, tools) ->
                        item(key = "header_$titleRes", span = { GridItemSpan(2) }) {
                            SectionHeader(title = stringResource(id = titleRes), icon = groupIcon(titleRes))
                        }
                        items(tools, key = { it.id }, contentType = { "tool_tile" }) { tool ->
                            CompactToolCard(
                                name = stringResource(id = tool.nameResId),
                                hint = stringResource(id = tool.hintResId),
                                icon = tool.icon,
                                onClick = { onToolClick(tool) }
                            )
                        }
                    }
                } else if (uiState.filteredTools.isEmpty()) {
                    item(key = "no_results", span = { GridItemSpan(2) }) {
                        Text(
                            text = stringResource(id = R.string.search_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = Dimens.SpaceLg)
                        )
                    }
                } else {
                    items(uiState.filteredTools, key = { it.id }, contentType = { "tool_tile" }) { tool ->
                        CompactToolCard(
                            name = stringResource(id = tool.nameResId),
                            hint = stringResource(id = tool.hintResId),
                            icon = tool.icon,
                            onClick = { onToolClick(tool) }
                        )
                    }
                }
            }
        }
    }

    actionFile?.let { file ->
        FileActionsSheet(
            file = file,
            onDismiss = { actionFile = null },
            onOpen = {
                actionFile = null
                onOpenFile(Uri.parse(file.uri))
            },
            onTool = { tool ->
                actionFile = null
                onToolWithUriSelected(tool, Uri.parse(file.uri))
            }
        )
    }

    if (showAccountBottomSheet) {
        AdeelBottomSheet(
            onDismissRequest = { showAccountBottomSheet = false }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AccountAvatar(
                    userProfile = uiState.userProfile,
                    size = 88.dp
                )

                Text(
                    text = uiState.userProfile.displayName ?: "University Student",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val userEmail = uiState.userProfile.email
                val statusText = if (userEmail.isNullOrEmpty()) {
                    "You're using Adeel PDF as a guest. Files stay on this phone."
                } else {
                    userEmail
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!userEmail.isNullOrEmpty()) {
                    Text(
                        text = stringResource(R.string.s_backed_up_just_now),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceSm))

                if (userEmail.isNullOrEmpty()) {
                    PrimaryButton(
                        text = stringResource(R.string.s_sign_in),
                        onClick = {
                            showAccountBottomSheet = false
                            onSignInClick()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    SecondaryButton(
                        text = stringResource(R.string.s_sign_out_3),
                        icon = R.drawable.ic_sym_logout,
                        onClick = {
                            showAccountBottomSheet = false
                            viewModel.showSignOutDialog()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextButton(
                        onClick = {
                            showAccountBottomSheet = false
                            viewModel.showDeleteAccountDialog()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sym_delete_forever),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                        Text(
                            text = stringResource(R.string.s_delete_account_3),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                TextButton(
                    onClick = { showAccountBottomSheet = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.s_close),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroActionCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container = if (isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val content = if (isPrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
    val iconTint = if (isPrimary) Color.White else MaterialTheme.colorScheme.primary
    val iconBackground = if (isPrimary) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)

    Card(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 104.dp),
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        colors = CardDefaults.cardColors(containerColor = container),
        border = if (isPrimary) null else BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.SpaceMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.IconContainerList)
                    .clip(CircleShape)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(Dimens.IconStandard)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecentEmptyCard(onOpenPdfClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.SpaceMd, vertical = Dimens.SpaceSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_sym_history),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(Dimens.SpaceMd))
            Text(
                text = stringResource(id = R.string.home_recent_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpenPdfClick) {
                Text(text = stringResource(R.string.quick_action_open), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun RecentFileCard(
    file: RecentFile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val initial = remember(file.uri) { PdfThumbnailHelper.getMemoryCached(file.uri, 0, 80) }
    val thumbnail by produceState(initialValue = initial, key1 = file.uri) {
        if (value == null) value = PdfThumbnailHelper.getThumbnail(context, file.uri, pageIndex = 0, targetWidthDp = 80)
    }

    Column(
        modifier = modifier
            .width(96.dp)
            .clip(RoundedCornerShape(Dimens.RadiusMedium))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)
    ) {
        Box(
            modifier = Modifier
                .size(width = 96.dp, height = 124.dp)
                .clip(RoundedCornerShape(Dimens.RadiusMedium))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(Dimens.RadiusMedium)),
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
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        Text(
            text = formatMiddleEllipsis(file.displayName, 15),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        val dateText = remember(file.timestamp) {
            java.text.SimpleDateFormat("d MMM", java.util.Locale.ENGLISH).format(java.util.Date(file.timestamp))
        }
        Text(
            text = (if (file.pageCount == 1) "1 page" else "${file.pageCount} pages") + " · " + dateText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FileActionsSheet(
    file: RecentFile,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onTool: (ToolItem) -> Unit
) {
    var showMore by remember { mutableStateOf(false) }
    val mainTools = listOf(
        ToolCatalog.ROTATE, ToolCatalog.COMPRESS, ToolCatalog.MERGE,
        ToolCatalog.SPLIT, ToolCatalog.SIGN, ToolCatalog.PROTECT
    )
    val moreTools = listOf(
        ToolCatalog.ORGANIZE, ToolCatalog.UNLOCK, ToolCatalog.WATERMARK,
        ToolCatalog.PAGE_NUMBERS, ToolCatalog.OCR, ToolCatalog.PDF_TO_IMAGES
    )

    AdeelBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = Dimens.SpaceLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
        ) {
            Text(
                text = stringResource(id = R.string.file_actions_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = file.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 3,
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
            ) {
                ActionButton(
                    label = stringResource(R.string.s_open),
                    iconRes = R.drawable.ic_sym_folder_open,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f)
                )
                (mainTools + if (showMore) moreTools else emptyList()).forEach { tool ->
                    ActionButton(
                        label = stringResource(id = tool.nameResId).removeSuffix(" PDF"),
                        iconRes = tool.icon,
                        onClick = { onTool(tool) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!showMore) {
                    ActionButton(
                        label = stringResource(R.string.s_more),
                        iconRes = R.drawable.ic_sym_more_horiz,
                        onClick = { showMore = true },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    // Keep the last row aligned: 1 (Open) + 6 + 6 = 13 items, pad to a full row of 3.
                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 88.dp),
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.SpaceMd, horizontal = Dimens.SpaceXs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Filter chip also used by the Files screen. */
@Composable
fun CategoryChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val baseModifier = modifier
        .clip(RoundedCornerShape(Dimens.RadiusPill))
        .background(containerColor)
    val cardModifier = if (isSelected) {
        baseModifier
    } else {
        baseModifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(Dimens.RadiusPill))
    }

    Box(
        modifier = cardModifier
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.SpaceMd, vertical = Dimens.SpaceSm)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
        )
    }
}

/** Icon shown in front of each group title on Home, so the groups are easy to tell apart. */
private fun groupIcon(titleRes: Int): Int = when (titleRes) {
    R.string.group_edit_pages -> R.drawable.ic_sym_edit
    R.string.group_convert -> R.drawable.ic_sym_swap_horiz
    R.string.group_protect_sign -> R.drawable.ic_sym_shield
    else -> R.drawable.ic_sym_tune
}

/** One tool on Home: icon, name and one short line saying what it does. */
@Composable
fun CompactToolCard(
    name: String,
    icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val animate = remember { AdeelMotion.isAnimationEnabled(context) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && animate) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "tilePress"
    )
    Card(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = if (hint != null) 112.dp else 64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.SpaceMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.IconContainerList)
                    .clip(RoundedCornerShape(Dimens.RadiusMedium))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.IconStandard)
                )
            }
            Column {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (hint != null) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}