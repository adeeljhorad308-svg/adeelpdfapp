package com.adeelit.pdf.data.repository

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.adeelit.pdf.domain.model.UserProfile
import com.adeelit.pdf.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val allowedDomainsProvider: AllowedDomainsProvider
) : AuthRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs = context.getSharedPreferences("adeel_auth_prefs", Context.MODE_PRIVATE)

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    init {
        val cachedUid = prefs.getString("uid", null)
        val cachedEmail = prefs.getString("email", null)
        if (!cachedUid.isNullOrEmpty() && !cachedEmail.isNullOrEmpty()) {
            _currentUser.value = UserProfile(
                uid = cachedUid,
                displayName = prefs.getString("display_name", "University Student") ?: "University Student",
                email = cachedEmail,
                photoUrl = prefs.getString("photo_url", null),
                isGuest = false,
                provider = prefs.getString("provider", "password")
            )
        }

        val firebaseUser = auth.currentUser
        if (firebaseUser != null && !firebaseUser.isAnonymous) {
            val email = firebaseUser.email
            if (email != null && allowedDomainsProvider.isEmailAllowedSync(email)) {
                val realProvider = getRealProvider(firebaseUser)
                val profile = UserProfile(
                    uid = firebaseUser.uid,
                    displayName = firebaseUser.displayName ?: "University Student",
                    email = email,
                    photoUrl = firebaseUser.photoUrl?.toString(),
                    isGuest = false,
                    provider = realProvider
                )
                _currentUser.value = profile
            }
        }

        updateUserProfile(auth.currentUser)
        auth.addAuthStateListener { firebaseAuth ->
            scope.launch {
                updateUserProfile(firebaseAuth.currentUser)
            }
        }
    }

    private fun updateUserProfile(firebaseUser: FirebaseUser?) {
        if (firebaseUser != null && !firebaseUser.isAnonymous) {
            val email = firebaseUser.email
            scope.launch {
                val allowed = email != null && allowedDomainsProvider.isEmailAllowed(email)
                if (allowed) {
                    val realProvider = getRealProvider(firebaseUser)
                    val profile = UserProfile(
                        uid = firebaseUser.uid,
                        displayName = firebaseUser.displayName ?: "University Student",
                        email = email,
                        photoUrl = firebaseUser.photoUrl?.toString(),
                        isGuest = false,
                        provider = realProvider
                    )
                    _currentUser.value = profile
                    prefs.edit().apply {
                        putString("uid", firebaseUser.uid)
                        putString("email", email)
                        putString("display_name", profile.displayName)
                        putString("photo_url", profile.photoUrl)
                        putString("provider", realProvider)
                        apply()
                    }
                } else {
                    try {
                        prefs.edit().clear().apply()
                        auth.signOut()
                        signInAnonymously()
                    } catch (_: Exception) {}
                }
            }
        } else {
            val cachedUid = prefs.getString("uid", null)
            if (cachedUid.isNullOrEmpty()) {
                _currentUser.value = UserProfile(
                    uid = "GUEST",
                    displayName = "Guest User",
                    email = null,
                    photoUrl = null,
                    isGuest = true,
                    provider = null
                )
            }
        }
    }

    private suspend fun validateAndSyncUser(user: FirebaseUser?, fallbackName: String? = null, fallbackPhoto: String? = null): Result<UserProfile> {
        if (user == null) return Result.failure(Exception("User is null"))
        val email = user.email
        if (email == null || !allowedDomainsProvider.isEmailAllowed(email)) {
            try {
                auth.signOut()
                signInAnonymously()
            } catch (_: Exception) {}
            return Result.failure(Exception("Use your university email (…@student.uol.edu.pk)"))
        }

        val uid = user.uid
        val displayName = user.displayName ?: fallbackName ?: "University Student"
        val photoUrl = user.photoUrl?.toString() ?: fallbackPhoto ?: ""
        val realProvider = getRealProvider(user)

        try {
            val userRef = FirebaseFirestore.getInstance().collection("users").document(uid)
            val userData = hashMapOf(
                "uid" to uid,
                "displayName" to displayName,
                "email" to email,
                "photoUrl" to photoUrl,
                "provider" to realProvider,
                "isAnonymous" to false,
                "lastLogin" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                "lastActiveAt" to System.currentTimeMillis()
            )
            userRef.set(userData, SetOptions.merge()).await()
        } catch (e: Exception) {
            Timber.w(e, "Failed to sync user profile to Firestore")
        }

        val profile = UserProfile(
            uid = uid,
            displayName = displayName,
            email = email,
            photoUrl = photoUrl.ifEmpty { null },
            isGuest = false,
            provider = realProvider
        )
        _currentUser.value = profile
        return Result.success(profile)
    }

    override suspend fun signInAnonymously(): Result<UserProfile> {
        return try {
            val user = auth.currentUser
            if (user != null && user.isAnonymous) {
                val profile = UserProfile(
                    uid = user.uid,
                    displayName = "Guest User",
                    email = null,
                    photoUrl = null,
                    isGuest = true,
                    provider = null
                )
                _currentUser.value = profile
                return Result.success(profile)
            }
            val result = auth.signInAnonymously().await()
            val newUser = result.user ?: throw Exception("Anonymous sign in returned null")
            val profile = UserProfile(
                uid = newUser.uid,
                displayName = "Guest User",
                email = null,
                photoUrl = null,
                isGuest = true,
                provider = null
            )
            _currentUser.value = profile
            Result.success(profile)
        } catch (e: Exception) {
            Timber.e(e, "Anonymous sign in failed")
            Result.failure(e)
        }
    }

    override suspend fun signInWithGoogleCredential(idToken: String): Result<UserProfile> {
        return Result.failure(Exception("Use credential-based sign in"))
    }

    suspend fun signInWithGoogleCredential(credential: GoogleIdTokenCredential): Result<UserProfile> {
        val email = credential.id
        if (email.isBlank() || !allowedDomainsProvider.isEmailAllowed(email)) {
            return Result.failure(Exception("Use your university email (…@student.uol.edu.pk)"))
        }

        return try {
            val fbCredential = GoogleAuthProvider.getCredential(credential.idToken, null)
            val activeUser = auth.currentUser

            val user = if (activeUser != null && activeUser.isAnonymous) {
                try {
                    val linkResult = activeUser.linkWithCredential(fbCredential).await()
                    linkResult.user
                } catch (e: FirebaseAuthUserCollisionException) {
                    val signResult = auth.signInWithCredential(fbCredential).await()
                    signResult.user
                }
            } else {
                val signResult = auth.signInWithCredential(fbCredential).await()
                signResult.user
            }

            if (user != null) {
                val displayName = credential.displayName ?: "University Student"
                val photoUri = credential.profilePictureUri
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(displayName)
                    .setPhotoUri(photoUri)
                    .build()
                try {
                    user.updateProfile(profileUpdate).await()
                } catch (e: Exception) {
                    Timber.w(e, "Failed to update Firebase profile")
                }
                return validateAndSyncUser(user, displayName, photoUri?.toString())
            } else {
                Result.failure(Exception("Google Sign-In returned null user"))
            }
        } catch (e: FirebaseAuthInvalidUserException) {
            Timber.e(e, "Account disabled")
            auth.signOut()
            signInAnonymously()
            Result.failure(Exception("Your account was disabled. Contact support."))
        } catch (e: Exception) {
            Timber.e(e, "Google Sign-In failed")
            Result.failure(e)
        }
    }

    override suspend fun signUpWithEmail(
        name: String,
        email: String,
        pass: String
    ): Result<UserProfile> {
        if (!allowedDomainsProvider.isEmailAllowed(email)) {
            return Result.failure(Exception("Use your university email (…@student.uol.edu.pk)"))
        }
        return try {
            val credential = EmailAuthProvider.getCredential(email, pass)
            val activeUser = auth.currentUser

            val user = if (activeUser != null && activeUser.isAnonymous) {
                try {
                    val linkResult = activeUser.linkWithCredential(credential).await()
                    linkResult.user
                } catch (e: FirebaseAuthUserCollisionException) {
                    val createResult = auth.createUserWithEmailAndPassword(email, pass).await()
                    createResult.user
                }
            } else {
                val createResult = auth.createUserWithEmailAndPassword(email, pass).await()
                createResult.user
            }

            if (user != null) {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()
                user.updateProfile(profileUpdate).await()
                user.sendEmailVerification().await()
                return Result.success(
                    UserProfile(
                        uid = user.uid,
                        displayName = name,
                        email = email,
                        photoUrl = null,
                        isGuest = false,
                        provider = "password"
                    )
                )
            } else {
                Result.failure(Exception("Email sign up returned null"))
            }
        } catch (e: FirebaseAuthInvalidUserException) {
            Timber.e(e, "Account disabled")
            auth.signOut()
            signInAnonymously()
            Result.failure(Exception("Your account was disabled. Contact support."))
        } catch (e: Exception) {
            Timber.e(e, "Email sign up failed")
            Result.failure(e)
        }
    }

    override suspend fun signInWithEmail(email: String, pass: String): Result<UserProfile> {
        if (!allowedDomainsProvider.isEmailAllowed(email)) {
            return Result.failure(Exception("Use your university email (…@student.uol.edu.pk)"))
        }
        return try {
            val result = auth.signInWithEmailAndPassword(email, pass).await()
            val user = result.user ?: return Result.failure(Exception("Sign in returned null user"))
            if (!user.isEmailVerified) {
                try { user.sendEmailVerification().await() } catch (_: Exception) {}
                return Result.failure(Exception("EMAIL_NOT_VERIFIED"))
            }
            return validateAndSyncUser(user)
        } catch (e: FirebaseAuthInvalidUserException) {
            Timber.e(e, "Account disabled")
            auth.signOut()
            signInAnonymously()
            Result.failure(Exception("Your account was disabled. Contact support."))
        } catch (e: Exception) {
            Timber.e(e, "Email sign in failed")
            Result.failure(e)
        }
    }

    suspend fun checkEmailVerified(): Result<UserProfile> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("No user logged in"))
            user.reload().await()
            if (user.isEmailVerified) {
                validateAndSyncUser(user)
            } else {
                Result.failure(Exception("Email not verified yet. Please check your inbox or tap Resend."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resendVerificationEmail(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("No user logged in"))
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        if (!allowedDomainsProvider.isEmailAllowed(email)) {
            return Result.failure(Exception("Use your university email (…@student.uol.edu.pk)"))
        }
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Send password reset email failed")
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(Exception("No user logged in"))
            val uid = user.uid

            try {
                val firestore = FirebaseFirestore.getInstance()
                val userRef = firestore.collection("users").document(uid)
                
                val batch = firestore.batch()
                val devicesSnapshot = userRef.collection("devices").get().await()
                for (doc in devicesSnapshot.documents) {
                    batch.delete(doc.reference)
                }
                val historySnapshot = userRef.collection("history").get().await()
                for (doc in historySnapshot.documents) {
                    batch.delete(doc.reference)
                }
                batch.delete(userRef)
                batch.commit().await()
            } catch (e: Exception) {
                Timber.w(e, "Could not delete Firestore subcollections on account delete")
            }

            user.delete().await()
            signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Account deletion failed")
            Result.failure(e)
        }
    }

    override suspend fun signOut() {
        try {
            val credentialManager = CredentialManager.create(context)
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Timber.w(e, "Failed to clear credential state on sign out")
        }
        try {
            prefs.edit().clear().apply()
            auth.signOut()
            signInAnonymously()
        } catch (e: Exception) {
            Timber.e(e, "Sign-Out failed")
        }
    }

    companion object {
        fun getRealProvider(user: FirebaseUser): String {
            if (user.isAnonymous) return "anonymous"
            for (info in user.providerData) {
                val pid = info.providerId
                if (pid == "google.com" || pid == "password") {
                    return pid
                }
            }
            val mainPid = user.providerId
            return when {
                mainPid == "google.com" || mainPid == "password" -> mainPid
                else -> "password"
            }
        }
    }
}
