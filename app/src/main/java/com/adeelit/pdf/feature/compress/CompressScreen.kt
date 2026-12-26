package com.adeelit.pdf.feature.compress

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import androidx.compose.foundation.layout.size
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.ResultScreen
import com.adeelit.pdf.core.designsystem.component.SectionHeader
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.pdf.params.CompressionLevel

@Composable
fun CompressScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onShareOutput: (Uri) -> Unit,
    onOpenOutput: (Uri) -> Unit,
    onHomeClick: () -> Unit,
    viewModel: CompressViewModel = hiltViewModel(),
    initialUri: Uri? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        if (initialUri != null && uiState is CompressUiState.Empty) {
            viewModel.loadPdf(initialUri)
        }
    }

    LaunchedEffect(viewModel.uiEvent) {
        viewModel.uiEvent.collect { event ->
            when (event) {
                is CompressUiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    when (val state = uiState) {
        is CompressUiState.Empty -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_compress_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(R.string.s_select_a_pdf_to_compress),
                        description = "Choose a PDF file from your device to reduce file size.",
                        actionButton = {
                            PrimaryButton(
                                text = stringResource(id = R.string.files_action_select),
                                onClick = onSelectFileClick
                            )
                        }
                    )
                }
            }
        }

        is CompressUiState.LoadingFile -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_compress_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        is CompressUiState.Ready -> {
            if (state.isPasswordRequired) {
                PasswordDialog(
                    onDismissRequest = { viewModel.clearSelectedFile() },
                    onConfirmPassword = { password -> viewModel.submitPassword(password) },
                    errorMessage = state.passwordError
                )
            }

            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_compress_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .imePadding()
                        .navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(Dimens.SpaceLg),
                        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
                    ) {
                        FileCard(
                            fileName = state.documentInfo.fileName,
                            pageCount = state.documentInfo.pageCount,
                            fileSizeText = state.documentInfo.formattedFileSize,
                            fileUri = state.documentInfo.uri.toString(),
                            isEncrypted = state.documentInfo.isEncrypted,
                            onClick = onSelectFileClick
                        )

                        val analysis = state.analysis
                        val original = state.documentInfo.fileSize
                        fun sizeText(level: CompressionLevel): String {
                            if (analysis == null) return if (state.analysisFailed) "Size is known after compressing" else "Measuring..."
                            val est = analysis.estimatedSize[level] ?: return "Measuring..."
                            if (original <= 0L || est >= original * 0.97) return "No real saving for this file"
                            val saved = (((original - est) * 100) / original).toInt()
                            return "About ${com.adeelit.pdf.core.common.formatFileSize(est)} (${saved}% smaller)"
                        }
                        val estText = when {
                            original in 1..(50 * 1024L) -> "This file is already small (${state.documentInfo.formattedFileSize})"
                            analysis == null -> if (state.analysisFailed) "Compress to see the new size." else "Measuring how much this file can shrink..."
                            original > 0 && CompressionLevel.values().all { (analysis.estimatedSize[it] ?: original) >= original * 0.97 } -> "This PDF is already as small as it can reasonably get. Compressing it will save almost nothing."
                            analysis.mostlyText -> "This PDF is mostly text, so it is already compact. Compression will save very little."
                            else -> "Choose how small to make it. Sizes below are measured on your file."
                        }

                        Text(
                            text = estText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )

                        SectionHeader(title = stringResource(R.string.s_compression_level))

                        val levels = listOf(
                            CompressionOption(
                                level = CompressionLevel.RECOMMENDED,
                                title = stringResource(R.string.s_recommended),
                                description = sizeText(CompressionLevel.RECOMMENDED)
                            ),
                            CompressionOption(
                                level = CompressionLevel.LIGHT,
                                title = stringResource(R.string.s_light_compression),
                                description = sizeText(CompressionLevel.LIGHT)
                            ),
                            CompressionOption(
                                level = CompressionLevel.STRONG,
                                title = stringResource(R.string.s_strong_compression),
                                description = sizeText(CompressionLevel.STRONG)
                            )
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
                            levels.forEach { option ->
                                val isSelected = state.level == option.level
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setLevel(option.level) },
                                    shape = RoundedCornerShape(Dimens.RadiusMedium),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(Dimens.SpaceMd),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { viewModel.setLevel(option.level) },
                                            colors = RadioButtonDefaults.colors(
                                                selectedColor = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                                        androidx.compose.material3.Icon(
                                            painter = androidx.compose.ui.res.painterResource(
                                                id = when (option.level) {
                                                    CompressionLevel.LIGHT -> R.drawable.ic_sym_high_quality
                                                    CompressionLevel.RECOMMENDED -> R.drawable.ic_sym_balance
                                                    else -> R.drawable.ic_sym_speed
                                                }
                                            ),
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(Dimens.SpaceMd))
                                        Column {
                                            Text(
                                                text = option.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = option.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceMd)
                    ) {
                        PrimaryButton(
                            text = stringResource(id = R.string.tool_compress_name),
                            onClick = { viewModel.startCompression() }
                        )
                    }
                }
            }
        }

        is CompressUiState.Processing -> {
            ProcessingScreen(
                title = stringResource(id = R.string.tool_compress_name),
                icon = com.adeelit.pdf.R.drawable.ic_sym_compress,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is CompressUiState.Success -> {
            ResultScreen(
                jobOutput = state.jobOutput,
                onShareClick = { onShareOutput(state.jobOutput.outputUri) },
                onOpenClick = { onOpenOutput(state.jobOutput.outputUri) },
                onHomeClick = onHomeClick,
                title = stringResource(id = R.string.tool_compress_name)
            )
        }

        is CompressUiState.Error -> {
            Scaffold(
                topBar = {
                    AdeelTopBar(
                        title = stringResource(id = R.string.tool_compress_name),
                        onBackClick = onBackClick
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = stringResource(R.string.s_compression_failed),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.retryAfterError() }
                    )
                }
            }
        }
    }
}

private data class CompressionOption(
    val level: CompressionLevel,
    val title: String,
    val description: String
)
