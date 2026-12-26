package com.adeelit.pdf.feature.pdftoword

import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.formatMiddleEllipsis
import com.adeelit.pdf.core.designsystem.component.AdeelTopBar
import com.adeelit.pdf.core.designsystem.component.EmptyState
import com.adeelit.pdf.core.designsystem.component.ErrorState
import com.adeelit.pdf.core.designsystem.component.FileCard
import com.adeelit.pdf.core.designsystem.component.PasswordDialog
import com.adeelit.pdf.core.designsystem.component.PrimaryButton
import com.adeelit.pdf.core.designsystem.component.ProcessingScreen
import com.adeelit.pdf.core.designsystem.component.SecondaryButton
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.core.designsystem.theme.StatusSuccess
import com.adeelit.pdf.core.files.ShareHelper

@Composable
fun PdfToWordScreen(
    onBackClick: () -> Unit,
    onSelectFileClick: () -> Unit,
    onHomeClick: () -> Unit,
    viewModel: PdfToWordViewModel = hiltViewModel(),
    initialUri: Uri? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialUri) {
        if (initialUri != null && uiState is PdfToWordUiState.Empty) {
            viewModel.loadPdf(initialUri)
        }
    }

    val title = stringResource(id = R.string.tool_pdf_to_word_name)

    when (val state = uiState) {
        is PdfToWordUiState.Empty -> {
            Scaffold(
                topBar = { AdeelTopBar(title = title, onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(id = R.string.pdf_to_word_empty_title),
                        description = stringResource(id = R.string.pdf_to_word_empty_desc),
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

        is PdfToWordUiState.LoadingFile -> {
            Scaffold(
                topBar = { AdeelTopBar(title = title, onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        is PdfToWordUiState.Ready -> {
            if (state.isPasswordRequired) {
                PasswordDialog(
                    onDismissRequest = { viewModel.clearSelectedFile() },
                    onConfirmPassword = { password -> viewModel.submitPassword(password) },
                    errorMessage = state.passwordError
                )
            }

            Scaffold(
                topBar = { AdeelTopBar(title = title, onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(Dimens.SpaceLg)
                        .verticalScroll(rememberScrollState()),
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

                    Text(
                        text = stringResource(id = R.string.pdf_to_word_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PrimaryButton(
                        text = stringResource(id = R.string.pdf_to_word_action),
                        onClick = { viewModel.startConversion() }
                    )
                }
            }
        }

        is PdfToWordUiState.Processing -> {
            ProcessingScreen(
                title = title,
                icon = com.adeelit.pdf.R.drawable.ic_sym_description,
                progressPercent = state.progressPercent,
                statusText = state.statusMessage,
                onCancelClick = { viewModel.cancelJob() }
            )
        }

        is PdfToWordUiState.Success -> {
            val noAppMessage = stringResource(id = R.string.pdf_to_word_no_app)
            val popScale = remember { Animatable(0.6f) }
            LaunchedEffect(Unit) {
                popScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
            }
            Scaffold(
                topBar = { AdeelTopBar(title = title, onBackClick = onHomeClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = Dimens.SpaceLg, vertical = Dimens.SpaceXl)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg)
                ) {
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .graphicsLayer {
                                scaleX = popScale.value
                                scaleY = popScale.value
                            }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sym_check_circle),
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.pdf_to_word_done_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.RadiusLarge),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Dimens.SpaceLg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(Dimens.IconContainerTool)
                                    .clip(RoundedCornerShape(Dimens.RadiusMedium))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_sym_description),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(Dimens.IconStandard)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatMiddleEllipsis(state.jobOutput.outputFileName, 34),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.s_word_document) + state.jobOutput.formattedFileSize,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(id = R.string.pdf_to_word_saved_in),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    PrimaryButton(
                        text = stringResource(id = R.string.pdf_to_word_open),
                        icon = R.drawable.ic_sym_open_in_new,
                        onClick = {
                            if (!ShareHelper.openDocx(context, state.jobOutput.outputUri)) {
                                Toast.makeText(context, noAppMessage, Toast.LENGTH_LONG).show()
                            }
                        }
                    )

                    SecondaryButton(
                        text = stringResource(id = R.string.pdf_to_word_share),
                        icon = R.drawable.ic_sym_share,
                        onClick = { ShareHelper.shareDocx(context, state.jobOutput.outputUri) }
                    )

                    TextButton(onClick = onHomeClick) {
                        Text(
                            text = stringResource(id = R.string.pdf_to_word_done),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        is PdfToWordUiState.Error -> {
            Scaffold(
                topBar = { AdeelTopBar(title = title, onBackClick = onBackClick) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorState(
                        title = stringResource(id = R.string.pdf_to_word_error_title),
                        message = state.appError.getFriendlyMessage(context),
                        onRetryClick = { viewModel.retryAfterError() }
                    )
                }
            }
        }
    }
}
