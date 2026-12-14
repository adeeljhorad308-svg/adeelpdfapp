package com.adeelit.pdf.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun PrivacyScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            AdeelTopBar(
                title = "Privacy",
                onBackClick = onBackClick
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.SpaceLg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
        ) {
            Text(
                text = "Strictly On-Device Processing",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "All PDF operations—including merging, splitting, compression, scanning, OCR, signing, and editing—occur entirely on your local device. Your sensitive files and documents never leave your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceSm))

            Text(
                text = "University Account Sync",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "If you sign in with your university account (@student.uol.edu.pk), your app settings and file history list are synced securely to your cloud account to maintain your workflow across devices. PDF files themselves are never uploaded.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceSm))

            Text(
                text = "Secure File Management",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "All temporary processing cache files are automatically purged after use. Files are managed securely on your device storage.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceSm))

            val context = androidx.compose.ui.platform.LocalContext.current
            fun openLink(url: String) {
                try {
                    context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                } catch (_: android.content.ActivityNotFoundException) {}
            }
            OutlinedButton(
                onClick = { openLink("https://adeelit.com/privacy-policy") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Read the Privacy Policy") }
            OutlinedButton(
                onClick = { openLink("https://adeelit.com/terms") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Read the Terms of Service") }
        }
    }
}
