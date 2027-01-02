package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Unwraps ContextWrapper (such as Compose AlertDialog / ModalBottomSheet ContextThemeWrapper)
 * to retrieve the hosting Activity without risking ClassCastException.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val HARDCODED_WEB_CLIENT_ID =
    "30384869641-t790i6fm0bnqecmva67bgpennfc5rgh7.apps.googleusercontent.com"

/**
 * Returns the hardcoded Web OAuth Client ID (client_type: 3) from app/google-services.json
 * so Google Sign-In works reliably even when generated resources are absent.
 */
private fun resolveDefaultWebClientId(context: Context): String = HARDCODED_WEB_CLIENT_ID

private fun showAuthToast(context: Context, message: String) {
    try {
        val appCtx = context.applicationContext ?: context
        Handler(Looper.getMainLooper()).post {
            try {
                Toast.makeText(appCtx, message, Toast.LENGTH_LONG).show()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    } catch (e: Throwable) {
        e.printStackTrace()
    }
}

private fun formatAuthError(e: Throwable): String = when (e) {
    is GetCredentialException -> "Google Sign-In failed [${e.type}]: ${e.errorMessage ?: e.message ?: e.toString()}"
    is FirebaseAuthException -> "Google Sign-In failed [${e.errorCode}]: ${e.message ?: e.toString()}"
    else -> "Google Sign-In failed [${e::class.java.simpleName}]: ${e.localizedMessage ?: e.message ?: e.toString()}"
}

/**
 * Silent auto sign-in using GetGoogleIdOption (one credential option per request).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    val alreadySignedIn = try {
        Firebase.auth.currentUser != null
    } catch (e: Throwable) {
        e.printStackTrace()
        onUnauthenticated()
        return
    }
    if (alreadySignedIn) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context)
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
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive Google Sign-In flow using GetSignInWithGoogleOption (one option per request).
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        val msg = "Google Sign-In failed: Unable to launch without an Activity context"
        showAuthToast(context, msg)
        onAuthError(msg)
        return
    }
    val clientId = resolveDefaultWebClientId(context)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                val msg = "Google Sign-In failed: Unexpected credential type (${cred.type})"
                showAuthToast(context, msg)
                onAuthError(msg)
            }
        } catch (e: GetCredentialCancellationException) {
            val msg = "Google Sign-In cancelled [${e.type}]: ${e.errorMessage ?: e.message ?: "Dismissed"}"
            Log.w("Auth", msg, e)
            showAuthToast(context, msg)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            val msg = formatAuthError(e)
            Log.e("Auth", msg, e)
            showAuthToast(context, msg)
            onAuthError(msg)
        }
    }
}

/**
 * Clears Credential Manager state and signs out safely inside NonCancellable.
 */
fun signOutGoogle(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Exception) {
                Log.w("Auth", "Pre-sign-out cleanup failed: ${e.message}")
            }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
                onSignOutComplete()
            }
        }
    }
}
