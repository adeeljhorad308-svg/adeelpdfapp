package com.adeelit.pdf.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = stringResource(id = R.string.action_confirm),
    dismissText: String = stringResource(id = R.string.action_cancel),
    isDestructive: Boolean = false
) {
    AdeelDialog(
        title = title,
        message = message,
        onConfirm = onConfirm,
        onDismissRequest = onDismiss,
        confirmText = confirmText,
        dismissText = dismissText,
        isDestructive = isDestructive
    )
}

@Preview(name = "Light Mode")
@Composable
private fun ConfirmDialogPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        ConfirmDialog(
            title = stringResource(R.string.s_clear_cache),
            message = stringResource(R.string.s_this_will_free_up_space_used_by_temporar),
            onConfirm = {},
            onDismiss = {}
        )
    }
}
