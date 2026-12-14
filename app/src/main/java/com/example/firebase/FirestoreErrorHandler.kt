package com.example.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()

    val providerIds = currentUser?.providerData
        ?.mapNotNull { it.providerId.takeIf { id -> id.isNotBlank() && id != "firebase" } }
        ?.distinct()
        ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("isSignedIn", currentUser != null)
        put("emailVerified", currentUser?.isEmailVerified ?: false)
        put("providerIds", JSONArray(providerIds))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

object FirebaseErrorMapper {

    fun mapAuthErrorMessage(error: Throwable, isRegistration: Boolean = false): String {
        val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
        val msg = error.message.orEmpty()

        return when {
            error is FirebaseNetworkException ||
                code == "ERROR_NETWORK_REQUEST_FAILED" ||
                msg.contains("network", ignoreCase = true) ->
                "Network error. Please check your internet connection and try again."

            error is FirebaseAuthUserCollisionException ||
                code == "ERROR_EMAIL_ALREADY_IN_USE" ->
                "An account with this email already exists. Try signing in instead."

            error is FirebaseAuthWeakPasswordException ||
                code == "ERROR_WEAK_PASSWORD" ->
                "Please choose a stronger password with at least 8 characters."

            code == "ERROR_USER_DISABLED" ->
                "This account has been disabled. Contact support for assistance."

            error is FirebaseAuthRecentLoginRequiredException ||
                code == "ERROR_REQUIRES_RECENT_LOGIN" ->
                "For your security, please verify your credentials again before continuing."

            error is FirebaseTooManyRequestsException ||
                code == "ERROR_TOO_MANY_REQUESTS" ->
                "Too many attempts right now. Please wait a moment and try again."

            code == "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/password sign-in is not enabled yet for this Firebase project."

            error is FirebaseAuthInvalidUserException ||
                error is FirebaseAuthInvalidCredentialsException ||
                code == "ERROR_INVALID_CREDENTIAL" ||
                code == "ERROR_WRONG_PASSWORD" ||
                code == "ERROR_USER_NOT_FOUND" ||
                code == "ERROR_INVALID_EMAIL" ->
                if (isRegistration) {
                    "Please enter a valid email address and password."
                } else {
                    "Incorrect email or password. Please check your details and try again."
                }

            else -> error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Authentication failed. Please try again."
        }
    }

    fun mapFirestoreMessage(error: Throwable): String {
        val causes = generateSequence(error) { it.cause }
        val firestoreError = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        return when (firestoreError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Permission denied. Please sign in again to access your cloud profile."
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Cloud database is temporarily unreachable. Changes may sync once you're back online."
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Cloud quota exceeded. Please try again later."
            else -> firestoreError?.localizedMessage
                ?: error.localizedMessage
                ?: "Failed to synchronize with Cloud Firestore."
        }
    }
}
