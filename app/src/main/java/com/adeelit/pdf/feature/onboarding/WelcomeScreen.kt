package com.adeelit.pdf.feature.onboarding
import androidx.annotation.DrawableRes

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun WelcomeScreen(
    onContinueWithGoogle: () -> Unit,
    onEmailAuthClick: () -> Unit,
    onContinueAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.SpaceXl)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
            ) {
                Spacer(modifier = Modifier.height(Dimens.SpaceXl))
                Icon(
                    painter = painterResource(id = R.drawable.ic_adeel_mark),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.IconContainerHero)
                )
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.s_fast_private_on_device_pdf_toolkit_for_e),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Benefits List
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Dimens.SpaceXl),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
            ) {
                BenefitItem(
                    icon = com.adeelit.pdf.R.drawable.ic_sym_shield,
                    title = stringResource(R.string.s_on_device_pdf_toolkit),
                    subtitle = stringResource(R.string.s_all_pdf_operations_are_processed_locally)
                )
                BenefitItem(
                    icon = com.adeelit.pdf.R.drawable.ic_sym_photo_camera,
                    title = stringResource(R.string.s_fast_document_scanner),
                    subtitle = stringResource(R.string.s_scan_multi_page_documents_instantly_with)
                )
                BenefitItem(
                    icon = com.adeelit.pdf.R.drawable.ic_sym_storage,
                    title = stringResource(R.string.s_complete_feature_suite),
                    subtitle = stringResource(R.string.s_merge_split_compress_protect_ocr_edit_pd)
                )
            }

            // Buttons Block
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PrimaryButton(
                    text = stringResource(R.string.s_continue_with_google),
                    onClick = onContinueWithGoogle,
                    minHeight = Dimens.ButtonHeightHero
                )
                SecondaryButton(
                    text = stringResource(R.string.s_sign_up_log_in_with_email),
                    onClick = onEmailAuthClick
                )
                TextButton(onClick = onContinueAsGuest) {
                    Text(
                        text = stringResource(R.string.s_continue_as_guest),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun BenefitItem(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(Dimens.RadiusMedium),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(Dimens.IconContainerTool)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.IconStandard)
                )
            }
        }
        Spacer(modifier = Modifier.width(Dimens.SpaceLg))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
