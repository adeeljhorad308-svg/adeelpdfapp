package com.adeelit.pdf.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = Dimens.ButtonHeightStandard
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.RadiusPill),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Preview(name = "Light Mode")
@Composable
private fun SecondaryButtonPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        SecondaryButton(text = "Cancel", onClick = {})
    }
}

@Preview(name = "Dark Mode")
@Composable
private fun SecondaryButtonPreviewDark() {
    AdeelPdfTheme(darkTheme = true) {
        SecondaryButton(text = "Cancel", onClick = {})
    }
}
