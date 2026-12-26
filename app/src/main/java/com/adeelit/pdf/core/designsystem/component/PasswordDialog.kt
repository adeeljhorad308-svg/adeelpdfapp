package com.adeelit.pdf.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.PasswordPrompt

/** Shows the password dialog while [prompt] is not null (used by tools that open a PDF). */
@Composable
fun PasswordPromptDialog(
    prompt: PasswordPrompt?,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (prompt != null) {
        PasswordDialog(
            onDismissRequest = onDismiss,
            onConfirmPassword = onSubmit,
            errorMessage = prompt.error
        )
    }
}

@Composable
fun PasswordDialog(
    onDismissRequest: () -> Unit,
    onConfirmPassword: (String) -> Unit,
    errorMessage: String? = null
) {
    var passwordText by remember { mutableStateOf("") }

    AdeelDialog(
        title = stringResource(R.string.s_enter_password),
        onDismissRequest = onDismissRequest,
        onConfirm = { onConfirmPassword(passwordText) },
        confirmText = stringResource(id = R.string.action_confirm),
        dismissText = stringResource(id = R.string.action_cancel),
        confirmEnabled = passwordText.isNotBlank(),
        content = {
            SecureWindowEffect()
            Column(modifier = Modifier.fillMaxWidth()) {
                PasswordField(
                    value = passwordText,
                    onValueChange = { passwordText = it },
                    label = stringResource(R.string.s_password),
                    isError = errorMessage != null,
                    errorMessage = errorMessage,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (passwordText.isNotBlank()) {
                            onConfirmPassword(passwordText)
                        }
                    })
                )
            }
        }
    )
}
