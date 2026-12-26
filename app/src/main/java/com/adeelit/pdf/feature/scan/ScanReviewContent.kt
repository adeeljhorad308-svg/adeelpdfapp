package com.adeelit.pdf.feature.scan

import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelDialog
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.scan.ScanFilter
import com.adeelit.pdf.core.scan.ScanPage

/**
 * After a scan: check the page, pick a look, crop / rotate / adjust, retake, add more pages or save.
 * Hold "Compare" to see the untouched photo.
 */
@Composable
internal fun ScanReviewContent(
    session: ScanSessionViewModel,
    state: ScanSessionState,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pages = state.pages
    if (pages.isEmpty()) return
    val pagerState = rememberPagerState(initialPage = state.reviewIndex.coerceIn(0, pages.lastIndex)) { pages.size }

    LaunchedEffect(state.reviewIndex, pages.size) {
        val target = state.reviewIndex.coerceIn(0, pages.lastIndex)
        if (pagerState.currentPage != target) pagerState.scrollToPage(target)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { session.setReviewIndex(it) }
    }

    val currentIndex = pagerState.currentPage.coerceIn(0, pages.lastIndex)
    val current = pages[currentIndex]
    var showAdjust by remember { mutableStateOf(false) }
    var comparing by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }

    if (renaming) {
        RenameDialog(
            initial = state.title,
            onDismiss = { renaming = false },
            onConfirm = { session.setTitle(it); renaming = false }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            AdeelTopBar(
                title = state.title,
                onBackClick = { session.backToCamera() },
                actions = {
                    IconButton(onClick = { renaming = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sym_edit),
                            contentDescription = stringResource(R.string.s_rename_file),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { session.deletePage(current.id) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sym_delete),
                            contentDescription = stringResource(R.string.s_delete_this_page),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = Dimens.ScreenPaddingHorizontal)
                    .padding(top = Dimens.SpaceXs, bottom = Dimens.SpaceMd)
            ) {
                PrimaryButton(
                    text = if (pages.size == 1) "Save PDF" else "Save PDF (${pages.size} pages)",
                    onClick = onSave,
                    icon = R.drawable.ic_sym_check
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (current.looksBlurry) {
                BlurWarning(onRetake = { session.retake(current.id) })
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                pageSpacing = Dimens.SpaceMd,
                contentPadding = PaddingValues(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceSm)
            ) { index ->
                val page = pages[index]
                PagePreview(
                    session = session,
                    page = if (comparing) page.copy(filter = ScanFilter.ORIGINAL, brightness = 0, contrast = 0) else page
                )
            }

            PageCounterRow(
                index = currentIndex,
                count = pages.size,
                onCompare = { comparing = it }
            )

            if (showAdjust) {
                AdjustPanel(
                    brightness = current.brightness,
                    contrast = current.contrast,
                    onChange = { b, c -> session.setAdjust(current.id, b, c) }
                )
            }

            FilterCarousel(
                session = session,
                page = current,
                onSelect = { session.setFilter(current.id, it) }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.SpaceXs),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ToolAction("Retake", R.drawable.ic_sym_photo_camera) { session.retake(current.id) }
                ToolAction("Rotate", R.drawable.ic_sym_rotate_right) { session.rotate(current.id) }
                ToolAction("Crop", R.drawable.ic_sym_crop) { session.openCrop(current.id) }
                ToolAction("Adjust", R.drawable.ic_sym_tune) { showAdjust = !showAdjust }
                ToolAction("Add page", R.drawable.ic_sym_add) { session.backToCamera() }
            }
        }
    }
}

@Composable
private fun PageCounterRow(index: Int, count: Int, onCompare: (Boolean) -> Unit) {
    val compareDesc = stringResource(R.string.a11y_compare_original)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPaddingHorizontal)
            .height(Dimens.MinTouchTarget)
    ) {
        Text(
            text = "${index + 1} / $count",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.Center)
        )
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .clip(RoundedCornerShape(Dimens.RadiusPill))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(Dimens.RadiusPill))
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        onCompare(true)
                        tryAwaitRelease()
                        onCompare(false)
                    })
                }
                .padding(horizontal = Dimens.SpaceMd, vertical = Dimens.SpaceSm)
                .semantics { contentDescription = compareDesc },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_sym_flip),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(Dimens.IconInline)
            )
            Spacer(Modifier.width(Dimens.SpaceXs))
            Text(stringResource(R.string.s_hold_to_compare), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun FilterCarousel(session: ScanSessionViewModel, page: ScanPage, onSelect: (ScanFilter) -> Unit) {
    LazyRow(
        modifier = Modifier.padding(vertical = Dimens.SpaceXs),
        contentPadding = PaddingValues(horizontal = Dimens.ScreenPaddingHorizontal),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
    ) {
        items(ScanFilter.entries.toList()) { filter ->
            FilterThumb(session = session, page = page, filter = filter, selected = filter == page.filter) { onSelect(filter) }
        }
    }
}

/** A small live preview of the page with [filter], so the choice can be seen before tapping. */
@Composable
private fun FilterThumb(session: ScanSessionViewModel, page: ScanPage, filter: ScanFilter, selected: Boolean, onClick: () -> Unit) {
    val thumb by produceState<Bitmap?>(initialValue = null, page.id, page.quad, page.rotation, filter) {
        value = runCatching { session.renderThumbnail(page.copy(filter = filter, brightness = 0, contrast = 0)) }.getOrNull()
    }
    val shape = RoundedCornerShape(Dimens.RadiusSmall)
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "${filter.label} filter" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(width = 72.dp, height = 92.dp)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            val bitmap = thumb
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Text(
            text = filter.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = Dimens.SpaceXs)
        )
    }
}

@Composable
private fun PagePreview(session: ScanSessionViewModel, page: ScanPage) {
    val bitmap by produceState<Bitmap?>(initialValue = null, page) {
        value = runCatching { session.renderPreview(page) }.getOrNull()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(Dimens.RadiusMedium))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(Dimens.RadiusMedium)),
        contentAlignment = Alignment.Center
    ) {
        val shown = bitmap
        if (shown != null) {
            Image(
                bitmap = shown.asImageBitmap(),
                contentDescription = stringResource(R.string.s_scanned_page),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(Dimens.SpaceSm)
            )
        } else {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun BlurWarning(onRetake: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPaddingHorizontal, vertical = Dimens.SpaceXs)
            .clip(RoundedCornerShape(Dimens.RadiusMedium))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(start = Dimens.SpaceMd),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.s_this_photo_looks_a_little_blurry),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onRetake) { Text(stringResource(R.string.s_retake)) }
    }
}

@Composable
private fun RenameDialog(initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AdeelDialog(
        title = stringResource(R.string.s_file_name_2),
        onDismissRequest = onDismiss,
        confirmText = stringResource(R.string.pdf_to_word_done),
        onConfirm = { onConfirm(text) },
        confirmEnabled = text.isNotBlank()
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(80) },
            singleLine = true,
            keyboardOptions = KeyboardOptions.Default,
            suffix = { Text(".pdf") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ToolAction(label: String, iconRes: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(Dimens.RadiusMedium))
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.SpaceMd, vertical = Dimens.SpaceSm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(Dimens.IconStandard)
        )
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AdjustPanel(brightness: Int, contrast: Int, onChange: (Int, Int) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.ScreenPaddingHorizontal)
    ) {
        AdjustSlider("Brightness", brightness) { onChange(it, contrast) }
        AdjustSlider("Contrast", contrast) { onChange(brightness, it) }
    }
}

@Composable
private fun AdjustSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(92.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = -50f..50f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = "$label ${if (value > 0) "+$value" else value}" }
        )
        Text(
            text = if (value > 0) "+$value" else value.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(40.dp)
        )
    }
}
