package com.adeelit.pdf.core.designsystem.component
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    title: String? = null,
    summaryText: String? = null,
    actionButtonText: String = "Done"
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    val topBarTitle = title ?: jobOutput.toolType.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }

    val isTextOutput = jobOutput.toolType == com.adeelit.pdf.domain.model.ToolType.OCR || jobOutput.outputFileName.endsWith(".txt", ignoreCase = true)
    val isImageOutput = jobOutput.toolType == com.adeelit.pdf.domain.model.ToolType.PDF_TO_IMAGES || jobOutput.outputFileName.endsWith(".jpg", ignoreCase = true) || jobOutput.outputFileName.endsWith(".png", ignoreCase = true)
    val isCompressTool = jobOutput.toolType == com.adeelit.pdf.domain.model.ToolType.COMPRESS
    val isAlreadyOptimized = jobOutput.originalFileSize > 0 && jobOutput.fileSize >= jobOutput.originalFileSize

    val primaryBtnText = when {
        isTextOutput -> "Open Text"
        isImageOutput -> "View Images"
        else -> "Open PDF"
    }

    Scaffold(
        topBar = {
            AdeelTopBar(
                title = topBarTitle,
                onBackClick = onHomeClick
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
        ) {
            ResultCard(
                fileName = jobOutput.outputFileName,
                fileSizeText = jobOutput.formattedFileSize,
                pageCount = jobOutput.pageCount,
                fileUri = jobOutput.outputUri.toString(),
                onClickPreview = onOpenClick,
                summaryText = summaryText ?: jobOutput.summaryText,
                isAlreadyOptimized = isAlreadyOptimized
            )

            PrimaryButton(
                text = primaryBtnText,
                onClick = onOpenClick,
                icon = com.adeelit.pdf.R.drawable.ic_sym_open_in_new
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
            ) {
                ResultActionButton(
                    text = stringResource(R.string.pdf_to_word_share),
                    icon = com.adeelit.pdf.R.drawable.ic_sym_share,
                    onClick = onShareClick,
                    modifier = Modifier.weight(1f)
                )

                if (!isTextOutput && !isImageOutput && !isCompressTool) {
                    ResultActionButton(
                        text = stringResource(R.string.s_compress),
                        icon = com.adeelit.pdf.R.drawable.ic_sym_compress,
                        onClick = {
                            if (onCompressClick != null) {
                                onCompressClick()
                            } else {
                                onShareClick()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                ResultActionButton(
                    text = stringResource(R.string.s_rename),
                    icon = com.adeelit.pdf.R.drawable.ic_sym_edit,
                    onClick = { showRenameDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }

            TextButton(
                onClick = onHomeClick,
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = actionButtonText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    if (showRenameDialog) {
        var newNameInput by remember { mutableStateOf(jobOutput.outputFileName.substringBeforeLast('.')) }
        val doRename = {
            if (newNameInput.isNotBlank()) {
                val fullNewName = if (newNameInput.endsWith(".pdf", ignoreCase = true)) newNameInput else "$newNameInput.pdf"
                if (onRenameConfirm != null) {
                    onRenameConfirm(fullNewName)
                }
                showRenameDialog = false
            }
        }
        AdeelDialog(
            title = stringResource(R.string.s_rename_pdf),
            onDismissRequest = { showRenameDialog = false },
            onConfirm = { doRename() },
            confirmText = stringResource(R.string.s_rename),
            dismissText = stringResource(id = R.string.action_cancel),
            content = {
                OutlinedTextField(
                    value = newNameInput,
                    onValueChange = { newNameInput = it },
                    label = { Text(stringResource(R.string.s_file_name)) },
                    singleLine = true,
                    suffix = { Text(".pdf") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { doRename() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }
}

@Composable
private fun ResultActionButton(
    text: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible
            )
        }
    }
}
