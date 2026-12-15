package com.adeelit.pdf.core.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.adeelit.pdf.MainActivity
import com.adeelit.pdf.R
import com.adeelit.pdf.core.common.AppForegroundState
import com.adeelit.pdf.data.repository.UserPreferencesRepository
import com.adeelit.pdf.domain.model.JobOutput
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts a "your file is ready" notification when a task finishes while the user is outside the app.
 * Respects the in-app toggle and the Android notification permission. The notification only shows
 * the generic message and the output file name already visible in the user's own Files list.
 */
@Singleton
class JobNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: UserPreferencesRepository
) {

    suspend fun notifyCompleted(output: JobOutput) {
        try {
            if (AppForegroundState.isForeground) return
            if (!preferences.notifyOnComplete.first()) return
            if (!canPostNotifications()) return

            ensureChannel()

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (output.outputFileName.endsWith(".pdf", ignoreCase = true)) {
                    action = Intent.ACTION_VIEW
                    setDataAndType(output.outputUri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                output.jobId.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_adeel_mark)
                .setContentTitle(context.getString(R.string.notification_done_title))
                .setContentText(output.outputFileName)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            NotificationManagerCompat.from(context).notify(output.jobId.hashCode(), notification)
        } catch (e: SecurityException) {
            Timber.w(e, "Notification permission revoked")
        } catch (e: Exception) {
            Timber.w(e, "Could not post completion notification")
        }
    }

    private fun canPostNotifications(): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_done),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_done_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "task_done_channel"
    }
}
