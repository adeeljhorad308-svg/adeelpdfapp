package com.adeelit.pdf.feature.auth
import com.adeelit.pdf.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.adeelit.pdf.core.designsystem.component.AdeelBottomSheet
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoftSignInPromptSheet(
    onDismiss: () -> Unit,
    onSignInClick: () -> Unit
) {
    AdeelBottomSheet(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
        ) {
            Icon(
                painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_cloud_sync),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(Dimens.IconContainerHero)
            )
            Text(
                text = stringResource(R.string.s_back_up_your_document_history),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.s_sign_in_with_google_or_email_to_automati),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(Dimens.SpaceMd))
            PrimaryButton(
                text = stringResource(R.string.s_sign_in_now),
                onClick = {
                    onDismiss()
                    onSignInClick()
                }
            )
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.s_maybe_later),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
