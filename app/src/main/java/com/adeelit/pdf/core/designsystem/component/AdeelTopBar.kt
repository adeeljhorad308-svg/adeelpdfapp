package com.adeelit.pdf.core.designsystem.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdeelTopBar(
    title: String,
    modifier: Modifier = Modifier,
    showLogo: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        modifier = modifier,
        windowInsets = TopAppBarDefaults.windowInsets,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_arrow_back),
                        contentDescription = stringResource(R.string.s_back)
                    )
                }
            } else if (showLogo) {
                IconButton(onClick = {}, enabled = false) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_adeel_mark),
                        contentDescription = stringResource(id = R.string.cd_logo),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Preview(name = "Light Mode")
@Composable
private fun AdeelTopBarPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        AdeelTopBar(title = stringResource(R.string.app_name), showLogo = true)
    }
}

@Preview(name = "Dark Mode")
@Composable
private fun AdeelTopBarPreviewDark() {
    AdeelPdfTheme(darkTheme = true) {
        AdeelTopBar(title = stringResource(R.string.app_name), showLogo = true, onBackClick = {})
    }
}
