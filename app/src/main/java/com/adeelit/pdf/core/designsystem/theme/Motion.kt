package com.adeelit.pdf.core.designsystem.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween

object AdeelMotion {
    const val DurationShort = 150
    const val DurationMedium = 200
    const val DurationLong = 250

    fun <T> tweenSpec(durationMillis: Int = DurationMedium, context: Context): FiniteAnimationSpec<T> {
        val scale = try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (_: Exception) {
            1f
        }
        val effectiveDuration = if (scale == 0f) 0 else (durationMillis * scale).toInt()
        return tween(durationMillis = effectiveDuration, easing = FastOutSlowInEasing)
    }

    fun isAnimationEnabled(context: Context): Boolean {
        val scale = try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        } catch (_: Exception) {
            1f
        }
        return scale > 0f
    }
}
