package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private const val PREFS_AUTH_NAME = "rch_auth_prefs"
private const val KEY_REMEMBER_ME = "remember_me"

/**
 * Stores only the non-sensitive Remember Me UI preference (never credentials, tokens, or passwords).
 */
object AuthPreferences {
    fun isRememberMeEnabled(context: Context): Boolean =
        context.applicationContext
            .getSharedPreferences(PREFS_AUTH_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REMEMBER_ME, true)

    fun setRememberMeEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_AUTH_NAME, Context.MODE_PRIVATE)
            .edit {
                putBoolean(KEY_REMEMBER_ME, enabled)
            }
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Reads the installed APK's active signing certificate SHA-1 fingerprint at runtime.
 * Useful for diagnosing real-device Google Sign-In SHA-1 mismatches (error 28444 / DEVELOPER_ERROR).
 */
fun getRuntimeSigningSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val pkg = context.packageName
        val sigBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            val sig = when {
                signingInfo == null -> null
                signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners.firstOrNull()
                else -> signingInfo.signingCertificateHistory.firstOrNull()
            }
            sig?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        }
        sigBytes?.let { bytes ->
            MessageDigest.getInstance("SHA-1")
                .digest(bytes)
                .joinToString(":") { "%02X".format(it) }
        }
    } catch (e: Exception) {
        Log.w("Auth", "Unable to inspect runtime signing SHA-1: ${e.message}")
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    if (!AuthPreferences.isRememberMeEnabled(context)) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Auth", "Silent auto sign-in skipped: ${e.javaClass.simpleName}: ${e.message}")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (e: Exception) {
        Log.e("Auth", "Missing default_web_client_id string resource", e)
        onAuthError("Google Sign-In config missing (default_web_client_id). Verify app/google-services.json matches package ${context.packageName}.")
        return
    }
    if (clientId.isBlank()) {
        onAuthError("Google Sign-In Web Client ID is empty. Re-download app/google-services.json from Firebase Console.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = try {
                credentialManager.getCredential(activity, request).credential
            } catch (primaryErr: GetCredentialCancellationException) {
                val combined = "${primaryErr.errorMessage?.toString().orEmpty()} ${primaryErr.message.orEmpty()}".trim()
                if (isDeveloperOrAuthConfigError(combined)) {
                    throw primaryErr
                }
                Log.w("Auth", "Google Sign-In cancelled by user: $combined", primaryErr)
                onAuthCancelled()
                return@launch
            } catch (primaryErr: NoCredentialException) {
                Log.w("Auth", "NoCredentialException on GetSignInWithGoogleOption, trying GetGoogleIdOption fallback", primaryErr)
                val fallbackOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(fallbackOption)
                    .build()
                credentialManager.getCredential(activity, fallbackRequest).credential
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val token = googleCred.idToken
                if (token.isBlank()) {
                    onAuthError("Google returned an empty ID token. Verify OAuth Web Client ID configuration.")
                    return@launch
                }
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned: ${cred.type}")
            }
        } catch (e: GetCredentialCancellationException) {
            val raw = "${e.errorMessage?.toString().orEmpty()} ${e.message.orEmpty()}".trim()
            Log.e("Auth", "Google Sign-In cancellation/config failure [${e.type}]: $raw", e)
            when {
                isDeveloperOrAuthConfigError(raw) -> onAuthError(buildShaMismatchMessage(context, raw))
                raw.contains("reauth", ignoreCase = true) ->
                    onAuthError("Google account re-authentication failed. Check internet, device date/time, and Google Play Services.")
                else -> onAuthCancelled()
            }
        } catch (e: FirebaseAuthException) {
            val code = e.errorCode
            val detail = e.localizedMessage ?: e.message.orEmpty()
            Log.e("Auth", "FirebaseAuthException [$code]: $detail", e)
            val msg = when (code) {
                "ERROR_APP_NOT_AUTHORIZED", "ERROR_INVALID_API_KEY" ->
                    buildShaMismatchMessage(context, "$code: $detail")
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Firebase Google provider is disabled ($code). Enable Google Sign-In in Firebase Console -> Authentication."
                "ERROR_USER_DISABLED" ->
                    "This account has been disabled ($code). Contact support."
                "ERROR_NETWORK_REQUEST_FAILED" ->
                    "Network error while contacting Firebase Auth ($code). Check your internet connection."
                else -> "Firebase Auth error [$code]: $detail"
            }
            onAuthError(msg)
        } catch (e: NoCredentialException) {
            val raw = "${e.errorMessage?.toString().orEmpty()} ${e.message.orEmpty()}".trim()
            Log.e("Auth", "NoCredentialException after fallback [${e.type}]: $raw", e)
            onAuthError(
                "No Google account available for sign-in (${e.type}). " +
                    "Confirm a Google account is added on this phone, Google Play Services is updated, " +
                    "and if OAuth Consent Screen is in Testing mode, add your email as a Test User.\nDetail: $raw"
            )
        } catch (e: GetCredentialException) {
            val raw = "${e.errorMessage?.toString().orEmpty()} ${e.message.orEmpty()}".trim()
            Log.e("Auth", "GetCredentialException [${e.type}]: $raw", e)
            val msg = if (isDeveloperOrAuthConfigError(raw)) {
                buildShaMismatchMessage(context, "[${e.type}] $raw")
            } else {
                "Google Sign-In failed [${e.type}]: ${raw.ifBlank { e.javaClass.simpleName }}"
            }
            onAuthError(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val detail = e.localizedMessage ?: e.message ?: e.javaClass.simpleName
            Log.e("Auth", "Unexpected Google Sign-In failure: $detail", e)
            val msg = if (isDeveloperOrAuthConfigError(detail)) {
                buildShaMismatchMessage(context, detail)
            } else {
                "Sign-in failed (${e.javaClass.simpleName}): $detail"
            }
            onAuthError(msg)
        }
    }
}

private fun isDeveloperOrAuthConfigError(raw: String): Boolean {
    return raw.contains("28444") ||
        raw.contains("DEVELOPER_ERROR", ignoreCase = true) ||
        raw.contains("developer console", ignoreCase = true) ||
        raw.contains("not set up correctly", ignoreCase = true) ||
        raw.contains("ApiException: 10", ignoreCase = true) ||
        raw.contains("12500") ||
        raw.contains("package name", ignoreCase = true)
}

private fun buildShaMismatchMessage(context: Context, detail: String): String {
    val pkg = context.packageName
    val sha1 = getRuntimeSigningSha1(context)
    return buildString {
        append("Google OAuth / SHA-1 mismatch detected.\n")
        append("Error: ").append(detail.take(180)).append("\n")
        append("Package: ").append(pkg)
        if (!sha1.isNullOrBlank()) {
            append("\nThis phone APK SHA-1:\n").append(sha1)
        }
        append("\nAdd this SHA-1 in Firebase Console -> Project Settings -> Android app, then update app/google-services.json.")
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    clearCredentialState: Boolean = true,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                if (clearCredentialState) {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                }
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
