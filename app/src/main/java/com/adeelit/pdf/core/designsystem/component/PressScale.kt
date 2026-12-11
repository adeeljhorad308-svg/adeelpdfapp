package com.adeelit.pdf.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import com.adeelit.pdf.core.designsystem.theme.AdeelMotion

fun Modifier.pressScale(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animEnabled = AdeelMotion.isAnimationEnabled(context)
    val targetScale = if (isPressed && animEnabled) 0.97f else 1f
    val scale by animateFloatAsState(targetValue = targetScale, label = "pressScale")
    this.scale(scale)
}
