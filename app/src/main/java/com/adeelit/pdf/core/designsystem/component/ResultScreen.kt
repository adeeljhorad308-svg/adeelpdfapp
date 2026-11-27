package com.adeelit.pdf.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.adeelit.pdf.core.designsystem.theme.Dimens
import com.adeelit.pdf.domain.model.JobOutput

@Composable
fun ResultScreen(
    jobOutput: JobOutput,
    onShareClick: () -> Unit,
    onOpenClick: () -> Unit,
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Result",
    summaryText: String? = null
) {
    Scaffold(
        topBar = {
            AdeelTopBar(
                title = title,
                onBackClick = onHomeClick
            )
        },
        bottomBar = {
            AdBannerView()
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(Dimens.SpaceLg)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Dimens.GapCards)
        ) {
            ResultCard(
                title = "File Processed Successfully!",
                fileName = jobOutput.outputFileName,
                fileSizeText = jobOutput.formattedFileSize,
                pageCount = jobOutput.pageCount,
                summaryText = summaryText
            )

            Spacer(modifier = Modifier.height(Dimens.SpaceSm))

            PrimaryButton(
                text = "Open PDF",
                onClick = onOpenClick
            )

            SecondaryButton(
                text = "Share PDF",
                onClick = onShareClick
            )

            SecondaryButton(
                text = "Back to Home",
                onClick = onHomeClick
            )
        }
    }
}
