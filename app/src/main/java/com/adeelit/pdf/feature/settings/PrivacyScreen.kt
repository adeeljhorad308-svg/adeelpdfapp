package com.adeelit.pdf.feature.settings

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.SettingsGroup
import com.adeelit.pdf.core.designsystem.component.SettingsRow
import com.adeelit.pdf.core.designsystem.theme.Dimens

/** Privacy hub: a plain-language summary plus links to the full legal documents. */
@Composable
fun PrivacyScreen(
    onBackClick: () -> Unit,
    onOpenDocument: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = { AdeelTopBar(title = stringResource(R.string.s_privacy_legal), onBackClick = onBackClick) },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Dimens.SpaceLg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
        ) {
            Spacer(modifier = Modifier.height(Dimens.SpaceSm))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(Dimens.RadiusLarge),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.SpaceLg),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_sym_shield),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                    Column {
                        Text(
                            text = stringResource(R.string.s_your_files_stay_on_your_phone),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = stringResource(R.string.s_every_tool_works_offline_your_documents),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.s_at_a_glance),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            GlanceItem("Documents", "Processed on your device only. Nothing is sent to our servers.")
            GlanceItem(
                "Optional account",
                "If you sign in with your university account, only your file list (names, page counts, sizes, dates) " +
                    "and basic account details are backed up. Never the files."
            )
            GlanceItem(
                "Diagnostics",
                "Anonymous crash reports and usage statistics help us fix problems. They never include your documents."
            )
            GlanceItem("No ads, no selling data", "We do not show ads or sell your information.")

            Spacer(modifier = Modifier.height(Dimens.SpaceXs))

            SettingsGroup {
                SettingsRow(
                    icon = R.drawable.ic_sym_policy,
                    title = stringResource(R.string.settings_privacy_policy),
                    subtitle = stringResource(R.string.s_what_we_collect_and_why),
                    onClick = { onOpenDocument(LegalContent.PRIVACY) },
                    showChevron = true
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SettingsRow(
                    icon = R.drawable.ic_sym_gavel,
                    title = stringResource(R.string.s_terms_of_service),
                    subtitle = stringResource(R.string.s_rules_for_using_the_app),
                    onClick = { onOpenDocument(LegalContent.TERMS) },
                    showChevron = true
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SettingsRow(
                    icon = R.drawable.ic_sym_lock_open,
                    title = stringResource(R.string.s_app_permissions),
                    subtitle = stringResource(R.string.s_what_the_app_can_access_and_why),
                    onClick = { onOpenDocument(LegalContent.PERMISSIONS) },
                    showChevron = true
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SettingsRow(
                    icon = R.drawable.ic_sym_description,
                    title = stringResource(R.string.settings_licenses),
                    subtitle = stringResource(R.string.s_software_this_app_is_built_with),
                    onClick = { onOpenDocument(LegalContent.LICENSES) },
                    showChevron = true
                )
            }

            Spacer(modifier = Modifier.height(Dimens.SpaceLg))
        }
    }
}

@Composable
private fun GlanceItem(title: String, body: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Full-text legal document (Privacy Policy, Terms of Service, permissions). */
@Composable
fun LegalDocumentScreen(
    documentId: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val document = LegalContent.byId(documentId)
    Scaffold(
        topBar = { AdeelTopBar(title = document.title, onBackClick = onBackClick) },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Dimens.SpaceLg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
        ) {
            Spacer(modifier = Modifier.height(Dimens.SpaceSm))
            Text(
                text = document.updated,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = document.intro,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            document.sections.forEach { section ->
                Spacer(modifier = Modifier.height(Dimens.SpaceSm))
                Text(
                    text = section.heading,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                section.paragraphs.forEach { paragraph ->
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                section.bullets.forEach { bullet ->
                    Row {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(16.dp)
                        )
                        Text(
                            text = bullet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(Dimens.SpaceXl))
        }
    }
}
