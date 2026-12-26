package com.adeelit.pdf.core.designsystem.component
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun AdeelDialog(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    @DrawableRes icon: Int? = null,
    confirmText: String? = stringResource(id = R.string.action_confirm),
    onConfirm: (() -> Unit)? = null,
    dismissText: String? = stringResource(id = R.string.action_cancel),
    isDestructive: Boolean = false,
    confirmEnabled: Boolean = true,
    content: (@Composable () -> Unit)? = null
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .imePadding(),
            shape = RoundedCornerShape(Dimens.RadiusSheet),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(Dimens.SpaceXl)
                    .verticalScroll(rememberScrollState())
            ) {
                if (icon != null) {
                    Icon(
                        painter = painterResource(id = icon),
                        contentDescription = null,
                        tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(32.dp)
                            .align(Alignment.Start)
                    )
                    Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (message != null && message.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(Dimens.SpaceSm))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (content != null) {
                    Spacer(modifier = Modifier.height(Dimens.SpaceMd))
                    content()
                }

                Spacer(modifier = Modifier.height(Dimens.SpaceXl))

                // Right-aligned buttons: [Cancel (TextButton)] [Confirm (FilledButton)]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (dismissText != null) {
                        TextButton(onClick = onDismissRequest) {
                            Text(
                                text = dismissText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (confirmText != null && onConfirm != null) {
                        if (dismissText != null) {
                            Spacer(modifier = Modifier.size(Dimens.SpaceSm))
                        }
                        Button(
                            onClick = onConfirm,
                            enabled = confirmEnabled,
                            shape = RoundedCornerShape(Dimens.RadiusPill),
                            colors = if (isDestructive) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        ) {
                            Text(
                                text = confirmText,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}



@Preview(name = "Light Mode")
@Composable
private fun AdeelDialogPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        AdeelDialog(
            title = stringResource(R.string.s_delete_file),
            message = stringResource(R.string.s_this_file_will_be_permanently_removed_fr),
            onDismissRequest = {},
            onConfirm = {},
            confirmText = stringResource(R.string.s_delete),
            isDestructive = true
        )
    }
}

@Preview(name = "Dark Mode")
@Composable
private fun AdeelDialogPreviewDark() {
    AdeelPdfTheme(darkTheme = true) {
        AdeelDialog(
            title = stringResource(R.string.s_clear_cache),
            message = stringResource(R.string.s_this_will_free_up_space_used_by_temporar),
            onDismissRequest = {},
            onConfirm = {},
            confirmText = stringResource(R.string.s_clear)
        )
    }
}
