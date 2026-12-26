package com.adeelit.pdf.core.designsystem.component

import com.adeelit.pdf.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = Dimens.ButtonHeightStandard,
    @androidx.annotation.DrawableRes icon: Int? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = minHeight)
            .pressScale(enabled),
        enabled = enabled,
        shape = RoundedCornerShape(Dimens.RadiusPill),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            androidx.compose.material3.Icon(
                painter = androidx.compose.ui.res.painterResource(id = icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(name = "Light Mode")
@Composable
private fun PrimaryButtonPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        PrimaryButton(text = stringResource(R.string.s_merge_pdfs), onClick = {})
    }
}

@Preview(name = "Dark Mode")
@Composable
private fun PrimaryButtonPreviewDark() {
    AdeelPdfTheme(darkTheme = true) {
        PrimaryButton(text = stringResource(R.string.s_merge_pdfs), onClick = {})
    }
}
