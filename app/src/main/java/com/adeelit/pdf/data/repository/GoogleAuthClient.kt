package com.adeelit.pdf.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoogleAuthClient @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val credentialManager = CredentialManager.create(context)

    suspend fun signIn(serverClientId: String, isRetry: Boolean = false): GoogleIdTokenCredential {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = connectivityManager?.activeNetwork
        val caps = connectivityManager?.getNetworkCapabilities(activeNetwork)
        val isOnline = caps != null && (
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        )

        if (!isOnline) {
            throw IOException("No internet connection. Check your Wi-Fi or mobile data.")
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(serverClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        try {
            val result = credentialManager.getCredential(context, request)
            return parseCredential(result)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: e.message ?: ""
            val isTimeoutOrProviderError = msg.contains("timed out", ignoreCase = true) ||
                    msg.contains("remote provider", ignoreCase = true) ||
                    msg.contains("NoCredentialsProviderException", ignoreCase = true) ||
                    e is GetCredentialCancellationException ||
                    e is GetCredentialInterruptedException ||
                    e is GetCredentialUnknownException ||
                    e is GetCredentialProviderConfigurationException ||
                    e is GetCredentialException

            if (isTimeoutOrProviderError && !isRetry) {
                Timber.w(e, "Credential Manager provider response timed out or cancelled. Retrying once automatically...")
                return signIn(serverClientId, isRetry = true)
            }

            if (isTimeoutOrProviderError) {
                throw IOException("Couldn't reach Google. Try again.", e)
            }

            throw e
        }
    }

    private fun parseCredential(response: GetCredentialResponse): GoogleIdTokenCredential {
        val credential = response.credential
        return GoogleIdTokenCredential.createFrom(credential.data)
    }
}
