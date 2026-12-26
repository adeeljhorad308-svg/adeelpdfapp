package com.adeelit.pdf.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.designsystem.theme.Dimens

/**
 * Progress while a tool works: a ring with the tool's icon and the percentage, one short line saying what is
 * happening, and a Cancel button. No card or border, so the screen stays calm.
 */
@Composable
fun ProgressCard(
    progressPercent: Int,
    statusText: String,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null
) {
    var showCancelDialog by remember { mutableStateOf(false) }
    val percent = progressPercent.coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = percent / 100f,
        animationSpec = tween(durationMillis = 300, easing = LinearEasing),
        label = "progress"
    )
    val shortStatus = statusText.trim().trimEnd('.', '…', ' ')

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "$shortStatus, $percent percent"
                progressBarRangeInfo = ProgressBarRangeInfo(animatedProgress, 0f..1f)
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(176.dp)) {
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.size(176.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer,
                strokeWidth = 10.dp,
                strokeCap = StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (icon != null) {
                    Icon(
                        painter = painterResource(id = icon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(Dimens.IconLarge)
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceXs))
                }
                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimens.SpaceXl))

        Text(
            text = shortStatus,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(Dimens.SpaceLg))

        TextButton(onClick = { showCancelDialog = true }) {
            Text(
                text = stringResource(id = R.string.action_cancel),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    if (showCancelDialog) {
        AdeelDialog(
            title = stringResource(R.string.s_stop_processing),
            message = stringResource(R.string.s_are_you_sure_you_want_to_stop_processing),
            onDismissRequest = { showCancelDialog = false },
            dismissText = stringResource(R.string.s_continue),
            confirmText = stringResource(R.string.s_stop),
            isDestructive = true,
            onConfirm = {
                showCancelDialog = false
                onCancelClick()
            }
        )
    }
}

@Preview(name = "Light Mode")
@Composable
private fun ProgressCardPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        ProgressCard(
            progressPercent = 45,
            statusText = "Rotating pages 5 of 12...",
            onCancelClick = {},
            icon = R.drawable.ic_sym_rotate_right
        )
    }
}

@Preview(name = "Dark Mode")
@Composable
private fun ProgressCardPreviewDark() {
    AdeelPdfTheme(darkTheme = true) {
        ProgressCard(
            progressPercent = 45,
            statusText = "Rotating pages 5 of 12...",
            onCancelClick = {},
            icon = R.drawable.ic_sym_rotate_right
        )
    }
}
