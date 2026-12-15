package com.adeelit.pdf.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.adeelit.pdf.MainActivity
import com.adeelit.pdf.R

/**
 * Asks Android to put the one-tap scan widget or shortcut on the home screen. The user confirms in a
 * system dialog; when the launcher reports success, [PinResultReceiver] shows an "added" message.
 */
object ScanPinHelper {

    fun requestWidget(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        return manager.requestPinAppWidget(
            ComponentName(context, ScanWidgetProvider::class.java),
            null,
            resultCallback(context, PinResultReceiver.KIND_WIDGET, 11)
        )
    }

    fun requestShortcut(context: Context): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_SCAN)
        val info = ShortcutInfoCompat.Builder(context, "scan_document_pinned")
            .setShortLabel(context.getString(R.string.shortcut_scan_short))
            .setLongLabel(context.getString(R.string.shortcut_scan_long))
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_scan))
            .setIntent(intent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(
            context,
            info,
            resultCallback(context, PinResultReceiver.KIND_SHORTCUT, 12).intentSender
        )
    }

    private fun resultCallback(context: Context, kind: String, code: Int): PendingIntent {
        val intent = Intent(context, PinResultReceiver::class.java).putExtra(PinResultReceiver.EXTRA_KIND, kind)
        // Mutable: the launcher adds extras (such as the new widget id) to the intent.
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
    }
}
