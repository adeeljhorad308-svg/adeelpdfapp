package com.adeelit.pdf.core.common

import java.util.concurrent.atomic.AtomicInteger

/**
 * Tracks whether any Activity of the app is visible, so completion notifications are only
 * shown when the user has left the app while a task was running.
 */
object AppForegroundState {
    private val startedActivities = AtomicInteger(0)

    val isForeground: Boolean
        get() = startedActivities.get() > 0

    fun onActivityStarted() {
        startedActivities.incrementAndGet()
    }

    fun onActivityStopped() {
        startedActivities.updateAndGet { if (it > 0) it - 1 else 0 }
    }
}
