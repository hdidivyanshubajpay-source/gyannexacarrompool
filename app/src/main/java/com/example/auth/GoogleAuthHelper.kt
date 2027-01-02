@file:Suppress("DEPRECATION")

package com.example.auth

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val GOOGLE_WEB_CLIENT_ID =
    "30384869641-t790i6fm0bnqecmva67bgpennfc5rgh7.apps.googleusercontent.com"

/**
 * Unwraps ContextWrapper (such as Compose AlertDialog / ModalBottomSheet ContextThemeWrapper)
 * to retrieve the hosting Activity without risking ClassCastException.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Creates a classic GoogleSignInClient configured with the project's hardcoded Web OAuth Client ID.
 */
fun createGoogleSignInClient(context: Context): GoogleSignInClient {
    val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(GOOGLE_WEB_CLIENT_ID)
        .requestEmail()
        .build()
    return GoogleSignIn.getClient(context, gso)
}

/**
 * Displays a dismissible Android AlertDialog with the full exception class name,
 * exact numeric status code (when available), and complete untruncated error message.
 */
fun showGoogleAuthErrorDialog(
    context: Context,
    title: String,
    exceptionClass: String,
    statusCode: String,
    fullMessage: String,
) {
    val details = buildString {
        appendLine("Exception Class:")
        appendLine(exceptionClass)
        appendLine()
        appendLine("Status / Error Code:")
        appendLine(statusCode)
        appendLine()
        appendLine("Message:")
        append(fullMessage)
    }
    Log.e("Auth", "$title\n$details")
    val activity = context.findActivity() ?: return
    Handler(Looper.getMainLooper()).post {
        try {
            if (activity.isFinishing || activity.isDestroyed) return@post
            val textView = TextView(activity).apply {
                text = details
                setPadding(48, 32, 48, 24)
                setTextIsSelectable(true)
            }
            val scrollView = ScrollView(activity).apply {
                addView(textView)
            }
            AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(scrollView)
                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                .setCancelable(true)
                .show()
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}

private fun formatThrowableDetails(e: Throwable): Triple<String, String, String> {
    val className = e::class.java.name
    val code = when (e) {
        is ApiException -> e.statusCode.toString()
        is FirebaseAuthException -> e.errorCode
        else -> "N/A"
    }
    val message = buildString {
        append(e.message ?: e.toString())
        val cause = e.cause
        if (cause != null) {
            append("\nCause: ${cause::class.java.name}: ${cause.message ?: cause.toString()}")
        }
    }
    return Triple(className, code, message)
}

/**
 * Handles the ActivityResult from GoogleSignInClient.signInIntent and signs into Firebase Auth.
 */
fun handleGoogleSignInResult(
    context: Context,
    resultCode: Int,
    data: Intent?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {},
) {
    try {
        if (data == null && resultCode != Activity.RESULT_OK) {
            val statusCode = if (resultCode == Activity.RESULT_CANCELED) "12501" else resultCode.toString()
            val msg = "Google Sign-In was cancelled or returned no intent data (resultCode=$resultCode)."
            showGoogleAuthErrorDialog(
                context = context,
                title = "Google Sign-In Cancelled",
                exceptionClass = "android.app.Activity.RESULT_CANCELED",
                statusCode = statusCode,
                fullMessage = msg,
            )
            onAuthCancelled()
            return
        }

        val task = GoogleSignIn.getSignedInAccountFromIntent(data)
        val account = task.getResult(ApiException::class.java)
        val idToken = account?.idToken

        if (idToken.isNullOrBlank()) {
            val msg = "GoogleSignInAccount.idToken was null or blank. email=${account?.email}, resultCode=$resultCode"
            showGoogleAuthErrorDialog(
                context = context,
                title = "Google Sign-In Failed",
                exceptionClass = "java.lang.IllegalStateException",
                statusCode = "NULL_ID_TOKEN",
                fullMessage = msg,
            )
            onAuthError(msg)
            return
        }

        val credential = GoogleAuthProvider.getCredential(idToken, null)
        FirebaseAuth.getInstance().signInWithCredential(credential)
            .addOnCompleteListener { authTask ->
                if (authTask.isSuccessful) {
                    val firebaseUser = try {
                        FirebaseAuth.getInstance().currentUser
                    } catch (_: Throwable) {
                        null
                    }
                    if (firebaseUser != null) {
                        onAuthSuccess()
                    } else {
                        val msg = "FirebaseAuth.getInstance().currentUser was null after signInWithCredential succeeded."
                        showGoogleAuthErrorDialog(
                            context = context,
                            title = "Firebase Auth Failed",
                            exceptionClass = "java.lang.IllegalStateException",
                            statusCode = "NULL_FIREBASE_USER",
                            fullMessage = msg,
                        )
                        onAuthError(msg)
                    }
                } else {
                    val ex = authTask.exception ?: IllegalStateException("Firebase signInWithCredential failed with null exception")
                    val (className, code, message) = formatThrowableDetails(ex)
                    showGoogleAuthErrorDialog(
                        context = context,
                        title = "Firebase Auth Failed",
                        exceptionClass = className,
                        statusCode = code,
                        fullMessage = message,
                    )
                    onAuthError("$className [$code]: $message")
                }
            }
    } catch (e: ApiException) {
        val (className, code, message) = formatThrowableDetails(e)
        val title = if (e.statusCode == 12501) "Google Sign-In Cancelled" else "Google Sign-In Failed"
        showGoogleAuthErrorDialog(
            context = context,
            title = title,
            exceptionClass = className,
            statusCode = code,
            fullMessage = message,
        )
        if (e.statusCode == 12501) {
            onAuthCancelled()
        } else {
            onAuthError("$className [$code]: $message")
        }
    } catch (e: Throwable) {
        val (className, code, message) = formatThrowableDetails(e)
        showGoogleAuthErrorDialog(
            context = context,
            title = "Google Sign-In Failed",
            exceptionClass = className,
            statusCode = code,
            fullMessage = message,
        )
        onAuthError("$className [$code]: $message")
    }
}

/**
 * Returns a launch callback backed by ActivityResultContracts.StartActivityForResult
 * and classic GoogleSignIn.getClient.
 */
@Composable
fun rememberGoogleSignInLauncher(
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {},
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        handleGoogleSignInResult(
            context = context,
            resultCode = result.resultCode,
            data = result.data,
            onAuthSuccess = onAuthSuccess,
            onAuthError = onAuthError,
            onAuthCancelled = onAuthCancelled,
        )
    }
    return {
        try {
            val client = createGoogleSignInClient(context)
            launcher.launch(client.signInIntent)
        } catch (e: Throwable) {
            val (className, code, message) = formatThrowableDetails(e)
            showGoogleAuthErrorDialog(
                context = context,
                title = "Google Sign-In Failed",
                exceptionClass = className,
                statusCode = code,
                fullMessage = message,
            )
            onAuthError("$className [$code]: $message")
        }
    }
}

/**
 * Signs out of both GoogleSignInClient and FirebaseAuth safely inside NonCancellable.
 */
fun signOutGoogle(
    context: Context,
    scope: CoroutineScope,
    onBeforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {},
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                onBeforeSignOut()
            } catch (e: Throwable) {
                Log.w("Auth", "Pre-sign-out cleanup failed: ${e.message}")
            }
            try {
                createGoogleSignInClient(context).signOut()
            } catch (e: Throwable) {
                Log.w("Auth", "GoogleSignInClient signOut failed: ${e.message}")
            }
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (e: Throwable) {
                e.printStackTrace()
            }
            onSignOutComplete()
        }
    }
}
