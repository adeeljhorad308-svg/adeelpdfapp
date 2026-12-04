package com.adeelit.pdf.core.designsystem.component

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.domain.model.JobOutput

@Composable
fun ResultScreen(
    jobOutput: JobOutput,
    onShareClick: () -> Unit,
    onOpenClick: () -> Unit,
    onHomeClick: () -> Unit,
    onCompressClick: (() -> Unit)? = null,
    onRenameConfirm: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier,
    title: String = "Document saved",
    summaryText: String? = null,
    actionButtonText: String = "Done"
) {
    var showRenameDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AdeelTopBar(
                title = title,
                onBackClick = onHomeClick
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.SpaceLg)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
        ) {
            ResultCard(
                title = title,
                fileName = jobOutput.outputFileName,
                fileSizeText = jobOutput.formattedFileSize,
                pageCount = jobOutput.pageCount,
                fileUri = jobOutput.outputUri.toString(),
                onClickPreview = onOpenClick,
                summaryText = summaryText ?: jobOutput.summaryText
            )

            PrimaryButton(
                text = "Open PDF",
                onClick = onOpenClick
            )

            // Row of 3 icon+label actions: Share, Compress, Rename
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                SecondaryButton(
                    text = "Share",
                    onClick = onShareClick,
                    modifier = Modifier.weight(1f)
                )

                if (onCompressClick != null) {
                    Spacer(modifier = Modifier.height(0.dp))
                    SecondaryButton(
                        text = "Compress",
                        onClick = onCompressClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (onRenameConfirm != null) {
                    SecondaryButton(
                        text = "Rename",
                        onClick = { showRenameDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            TextButton(onClick = onHomeClick) {
                androidx.compose.material3.Text(
                    text = actionButtonText,
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    color = androidx.compose.material3.MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (showRenameDialog && onRenameConfirm != null) {
        var newNameInput by remember { mutableStateOf(jobOutput.outputFileName.substringBeforeLast('.')) }
        AdeelDialog(
            title = "Rename PDF",
            onDismissRequest = { showRenameDialog = false },
            onConfirm = {
                if (newNameInput.isNotBlank()) {
                    val fullNewName = if (newNameInput.endsWith(".pdf", ignoreCase = true)) newNameInput else "$newNameInput.pdf"
                    onRenameConfirm(fullNewName)
                    showRenameDialog = false
                }
            },
            confirmText = "Rename",
            dismissText = stringResource(id = R.string.action_cancel),
            content = {
                OutlinedTextField(
                    value = newNameInput,
                    onValueChange = { newNameInput = it },
                    label = { androidx.compose.material3.Text("File Name") },
                    singleLine = true,
                    suffix = { androidx.compose.material3.Text(".pdf") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}
