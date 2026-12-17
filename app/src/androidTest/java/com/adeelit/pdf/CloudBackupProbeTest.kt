package com.adeelit.pdf

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/**
 * Developer probe, read only. Prints what the cloud backup of the account signed in on THIS phone really
 * contains, so the backup can be checked without the Firebase console. It prints counts and the names of test
 * files that start with TEST_ only. Run with:
 *   adb shell am instrument -w -e class com.adeelit.pdf.CloudBackupProbeTest <test package>/androidx.test.runner.AndroidJUnitRunner
 * and read the CloudProbe lines in logcat.
 */
@RunWith(AndroidJUnit4::class)
class CloudBackupProbeTest {

    @Test
    fun printBackupState() {
        val user = FirebaseAuth.getInstance().currentUser
        Log.i(TAG, "signedIn=${user != null} anonymous=${user?.isAnonymous}")
        if (user == null || user.isAnonymous) return

        val tokenResult = Tasks.await(user.getIdToken(true), 30, TimeUnit.SECONDS)
        val claims = tokenResult.claims
        Log.i(TAG, "emailVerifiedClaim=${claims["email_verified"]} domainMatches=${(claims["email"] as? String)?.endsWith("@student.uol.edu.pk")} provider=${tokenResult.signInProvider}")

        val userRef = FirebaseFirestore.getInstance().collection("users").document(user.uid)
        val profile = Tasks.await(userRef.get(), 30, TimeUnit.SECONDS)
        Log.i(TAG, "profileKeys=${profile.data?.keys?.sorted()}")
        Log.i(TAG, "settings=${profile.get("settings")}")

        val docs = Tasks.await(userRef.collection("history").get(), 60, TimeUnit.SECONDS).documents
        val deleted = docs.count { it.getBoolean("deleted") == true }
        Log.i(TAG, "historyDocs=${docs.size} deleted=$deleted active=${docs.size - deleted}")
        docs.filter { it.getString("fileName")?.startsWith("TEST_") == true }.forEach {
            Log.i(TAG, "test ${it.getString("fileName")} deleted=${it.getBoolean("deleted")} pages=${it.getLong("pageCount")} size=${it.getLong("sizeBytes")}")
        }

        // Field names that appear in cloud entries but are not allowed by the rules (a merge keeps them).
        val allowed = setOf("fileName", "toolType", "pageCount", "sizeBytes", "createdAt", "updatedAt", "deleted")
        val odd = docs.filter { (it.data?.keys ?: emptySet()) .any { k -> k !in allowed } }
        Log.i(TAG, "entriesWithExtraFields=${odd.size} extraKeys=${odd.flatMap { it.data?.keys.orEmpty() }.filter { it !in allowed }.toSet()}")

        val devices = Tasks.await(userRef.collection("devices").get(), 30, TimeUnit.SECONDS)
        Log.i(TAG, "devices=${devices.size()}")
    }

    private companion object {
        const val TAG = "CloudProbe"
    }
}
