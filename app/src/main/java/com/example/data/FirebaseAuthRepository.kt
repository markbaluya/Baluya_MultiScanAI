package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class AuthSessionUser(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String?,
    val providers: Set<String>
) {
    val providerLabel: String
        get() = providers.filter { it != "firebase" && it.isNotBlank() }
            .ifEmpty { setOf("password") }
            .joinToString(",")

    val hasPasswordProvider: Boolean
        get() = EmailAuthProvider.PROVIDER_ID in providers

    val hasGoogleProvider: Boolean
        get() = GoogleAuthProvider.PROVIDER_ID in providers
}

interface AuthGateway {
    val authStateFlow: Flow<AuthSessionUser?>
    val currentUser: AuthSessionUser?
    suspend fun registerWithEmail(fullName: String, email: String, password: String): Result<AuthSessionUser>
    suspend fun signInWithEmail(email: String, password: String): Result<AuthSessionUser>
    suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthSessionUser>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun updatePassword(currentPassword: String, newPassword: String): Result<Unit>
    suspend fun updateProfile(
        uid: String,
        fullName: String,
        username: String,
        bio: String,
        photoUri: String?
    ): Result<String?>
    fun observeUserProfile(user: AuthSessionUser): Flow<Result<UserProfile?>>
    suspend fun ensureUserProfileExists(user: AuthSessionUser): Result<Unit>
    suspend fun deleteAccountWithPassword(password: String): Result<Unit>
    suspend fun deleteAccountWithGoogleIdToken(idToken: String): Result<Unit>
    suspend fun signOut()
}

class FirebaseAuthRepository(
    context: Context,
    private val firestoreRepository: FirestoreUserAndScanRepository,
    private val auth: FirebaseAuth = Firebase.auth
) : AuthGateway {

    private val appContext = context.applicationContext

    companion object {
        private const val TAG = "FirebaseAuthRepo"
    }

    private fun FirebaseUser.toSessionUser(): AuthSessionUser {
        val providerSet = providerData
            .map { it.providerId }
            .filter { it != "firebase" && it.isNotBlank() }
            .toSet()
        return AuthSessionUser(
            uid = uid,
            email = email.orEmpty(),
            displayName = displayName.orEmpty(),
            photoUrl = photoUrl?.toString(),
            providers = providerSet
        )
    }

    override val currentUser: AuthSessionUser?
        get() = auth.currentUser?.toSessionUser()

    override val authStateFlow: Flow<AuthSessionUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.toSessionUser())
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.toSessionUser())
        awaitClose {
            auth.removeAuthStateListener(listener)
        }
    }

    override suspend fun registerWithEmail(
        fullName: String,
        email: String,
        password: String
    ): Result<AuthSessionUser> {
        return try {
            val cleanName = fullName.trim()
            val cleanEmail = email.trim().lowercase()
            val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = authResult.user ?: throw IllegalStateException("Account creation failed.")

            val profileRequest = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
            runCatching { user.updateProfile(profileRequest).await() }
                .onFailure { Log.w(TAG, "Failed to set Firebase displayName", it) }

            val cloudResult = firestoreRepository.createUserProfileOnRegistration(
                user = user,
                fullName = cleanName,
                provider = EmailAuthProvider.PROVIDER_ID
            )
            if (cloudResult.isFailure) {
                Log.w(
                    TAG,
                    "Firestore initial profile creation failed/deferred: ${cloudResult.exceptionOrNull()?.message}"
                )
            }
            Result.success(user.toSessionUser().copy(displayName = cleanName))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Email registration failed", e)
            Result.failure(e)
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthSessionUser> {
        return try {
            val cleanEmail = email.trim().lowercase()
            val authResult = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = authResult.user ?: throw IllegalStateException("Sign-in failed.")

            val syncResult = firestoreRepository.syncUserProfileOnLogin(user)
            if (syncResult.isFailure) {
                Log.w(
                    TAG,
                    "Firestore login sync failed/deferred: ${syncResult.exceptionOrNull()?.message}"
                )
            }
            Result.success(user.toSessionUser())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Email sign-in failed", e)
            Result.failure(e)
        }
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthSessionUser> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = auth.signInWithCredential(credential).await()
            val user = authResult.user ?: throw IllegalStateException("Google Sign-In failed.")

            val syncResult = firestoreRepository.syncUserProfileOnLogin(user)
            if (syncResult.isFailure) {
                Log.w(
                    TAG,
                    "Firestore Google login sync failed/deferred: ${syncResult.exceptionOrNull()?.message}"
                )
            }
            Result.success(user.toSessionUser())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Google credential exchange failed", e)
            Result.failure(e)
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim().lowercase()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Password reset email failed", e)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        uid: String,
        fullName: String,
        username: String,
        bio: String,
        photoUri: String?
    ): Result<String?> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        if (user.uid != uid) {
            return Result.failure(IllegalStateException("Authenticated user mismatch."))
        }
        val persistedResult = firestoreRepository.updateUserProfile(
            uid = uid,
            fullName = fullName,
            username = username,
            bio = bio,
            photoUri = photoUri
        )
        if (persistedResult.isSuccess) {
            val builder = UserProfileChangeRequest.Builder()
                .setDisplayName(fullName.trim())
            val persistedPhoto = persistedResult.getOrNull()
            if (!persistedPhoto.isNullOrBlank() &&
                (persistedPhoto.startsWith("http://") || persistedPhoto.startsWith("https://"))
            ) {
                builder.setPhotoUri(Uri.parse(persistedPhoto))
            }
            runCatching { user.updateProfile(builder.build()).await() }
                .onFailure { Log.w(TAG, "FirebaseAuth displayName update warning", it) }
        }
        return persistedResult
    }

    override fun observeUserProfile(user: AuthSessionUser): Flow<Result<UserProfile?>> {
        val firebaseUser = auth.currentUser
        if (firebaseUser == null || firebaseUser.uid != user.uid) {
            return flowOf(Result.success(null))
        }
        return firestoreRepository.observeUserProfile(firebaseUser)
    }

    override suspend fun ensureUserProfileExists(user: AuthSessionUser): Result<Unit> {
        val firebaseUser = auth.currentUser
        if (firebaseUser == null || firebaseUser.uid != user.uid) {
            return Result.failure(IllegalStateException("User not signed in."))
        }
        return firestoreRepository.syncUserProfileOnLogin(firebaseUser)
    }

    override suspend fun updatePassword(
        currentPassword: String,
        newPassword: String
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val session = user.toSessionUser()
        if (!session.hasPasswordProvider) {
            return Result.failure(
                IllegalStateException("This account uses Google Sign-In. Manage your password in Google Account settings.")
            )
        }
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Account email is unavailable."))

        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Password update failed", e)
            Result.failure(e)
        }
    }

    override suspend fun deleteAccountWithPassword(password: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Account email is unavailable."))

        return try {
            val credential = EmailAuthProvider.getCredential(email, password)
            user.reauthenticate(credential).await()
            deleteUserRecordsAndAuthUser(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Account deletion (password) failed", e)
            Result.failure(e)
        }
    }

    override suspend fun deleteAccountWithGoogleIdToken(idToken: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            user.reauthenticate(credential).await()
            deleteUserRecordsAndAuthUser(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Account deletion (Google) failed", e)
            Result.failure(e)
        }
    }

    private suspend fun deleteUserRecordsAndAuthUser(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val cloudDelete = firestoreRepository.deleteUserCloudData(uid)
        if (cloudDelete.isFailure) {
            val err = cloudDelete.exceptionOrNull()
                ?: IllegalStateException("Failed to delete cloud account data.")
            handleFirestoreError(err, OperationType.DELETE, "users/$uid")
            return Result.failure(err)
        }
        user.delete().await()
        withContext(NonCancellable) {
            GoogleAuthCredentialHelper.clearCredentialState(appContext)
        }
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        withContext(NonCancellable) {
            GoogleAuthCredentialHelper.clearCredentialState(appContext)
            auth.signOut()
        }
    }
}
