package com.adeelit.pdf.core.designsystem.component
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.R
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme
import com.adeelit.pdf.core.designsystem.theme.AttentionLime
import com.adeelit.pdf.core.designsystem.theme.Dimens

@Composable
fun ToolTile(
    name: String,
    description: String,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAvailable: Boolean = true
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 80.dp)
            .pressScale(isAvailable)
            .clickable(enabled = isAvailable, onClick = onClick),
        shape = RoundedCornerShape(Dimens.RadiusLarge),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(Dimens.SpaceLg),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(Dimens.IconContainerTool)
                    .clip(RoundedCornerShape(Dimens.RadiusMedium))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(Dimens.IconStandard)
                )
            }

            Spacer(modifier = Modifier.width(Dimens.SpaceLg))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!isAvailable) {
                        Spacer(modifier = Modifier.width(Dimens.SpaceSm))
                        Surface(
                            shape = RoundedCornerShape(Dimens.RadiusSmall),
                            color = AttentionLime
                        ) {
                            Text(
                                text = stringResource(id = R.string.badge_soon),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = Dimens.SpaceXs, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(Dimens.SpaceXs))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(name = "Light Mode")
@Composable
private fun ToolTilePreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        ToolTile(
            name = stringResource(R.string.tool_rotate_name),
            description = "Rotate PDF pages left, right or upside down",
            icon = com.adeelit.pdf.R.drawable.ic_sym_rotate_right,
            onClick = {}
        )
    }
}
