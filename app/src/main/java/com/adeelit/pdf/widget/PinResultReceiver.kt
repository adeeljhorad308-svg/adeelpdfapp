package com.adeelit.pdf.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.adeelit.pdf.R

/** Receives the launcher's "it was added" answer after the user confirms the pin dialog and tells them. */
class PinResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val message = when (intent.getStringExtra(EXTRA_KIND)) {
            KIND_WIDGET -> R.string.pin_widget_added
            KIND_SHORTCUT -> R.string.pin_shortcut_added
            else -> return
        }
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
    }

    companion object {
        const val EXTRA_KIND = "kind"
        const val KIND_WIDGET = "widget"
        const val KIND_SHORTCUT = "shortcut"
    }
}