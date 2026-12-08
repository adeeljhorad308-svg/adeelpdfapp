package com.adeelit.pdf.core.common

import android.app.Activity
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.flow.first
import timber.log.Timber

val Context.reviewDataStore by preferencesDataStore(name = "in_app_review_prefs")

object InAppReviewHelper {
    private val SUCCESS_COUNT_KEY = intPreferencesKey("tool_success_count")
    private val LAST_REVIEW_TIME_KEY = longPreferencesKey("last_review_time")
    private const val DAYS_30_MS = 30L * 24 * 60 * 60 * 1000L

    suspend fun recordSuccessfulToolUse(context: Context, activity: Activity?) {
        try {
            val prefs = context.reviewDataStore.data.first()
            val count = (prefs[SUCCESS_COUNT_KEY] ?: 0) + 1
            val lastTime = prefs[LAST_REVIEW_TIME_KEY] ?: 0L
            val now = System.currentTimeMillis()

            context.reviewDataStore.edit {
                it[SUCCESS_COUNT_KEY] = count
            }

            if (count >= 3 && (now - lastTime > DAYS_30_MS)) {
                if (activity != null) {
                    val manager = ReviewManagerFactory.create(context)
                    val request = manager.requestReviewFlow()
                    request.addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val reviewInfo = task.result
                            val flow = manager.launchReviewFlow(activity, reviewInfo)
                            flow.addOnCompleteListener {
                                Timber.i("In-app review flow completed")
                            }
                        }
                    }
                    context.reviewDataStore.edit {
                        it[LAST_REVIEW_TIME_KEY] = now
                        it[SUCCESS_COUNT_KEY] = 0
                    }
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error triggering in-app review")
        }
    }
}
