package com.adeelit.pdf.core.designsystem.component
import com.adeelit.pdf.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.adeelit.pdf.domain.model.UserProfile

@Composable
fun AccountAvatar(
    userProfile: UserProfile,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val photoUrl = userProfile.photoUrl
    val displayName = userProfile.displayName
    val isGuest = userProfile.isGuest || userProfile.email.isNullOrEmpty()

    if (isGuest) {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = com.adeelit.pdf.R.drawable.ic_sym_account_circle),
                contentDescription = stringResource(R.string.s_account),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(size)
            )
        }
    } else if (!photoUrl.isNullOrEmpty()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = stringResource(R.string.s_profile_photo),
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
    } else {
        val initials = remember(displayName) {
            val parts = displayName?.trim()?.split("\\s+".toRegex()) ?: emptyList()
            when {
                parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
                parts.size == 1 && parts[0].isNotEmpty() -> parts[0].take(2).uppercase()
                else -> "US"
            }
        }
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
