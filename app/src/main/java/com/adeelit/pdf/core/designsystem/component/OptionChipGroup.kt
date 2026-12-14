package com.adeelit.pdf.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.adeelit.pdf.core.designsystem.theme.AdeelPdfTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> OptionChipGroup(
    options: List<Pair<T, String>>,
    selectedOption: T,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    iconFor: (T) -> Int? = { null }
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selectedOption
            FilterChip(
                selected = isSelected,
                onClick = { onOptionSelected(value) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = iconFor(value)?.let { iconRes ->
                    {
                        androidx.compose.material3.Icon(
                            painter = androidx.compose.ui.res.painterResource(id = iconRes),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                colors = adeelFilterChipColors()
            )
        }
    }
}

/** Brand chip colours (mint when selected). Use for every standalone FilterChip so none turns lavender. */
@Composable
fun adeelFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurface
)

@Preview(name = "Light Mode")
@Composable
private fun OptionChipGroupPreviewLight() {
    AdeelPdfTheme(darkTheme = false) {
        OptionChipGroup(
            options = listOf(
                "LIGHT" to "Light",
                "RECOMMENDED" to "Recommended",
                "STRONG" to "Strong"
            ),
            selectedOption = "RECOMMENDED",
            onOptionSelected = {}
        )
    }
}
