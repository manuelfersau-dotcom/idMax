package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.legal.LegalConsentStore
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

enum class PasswordStrength {
    WEAK, FAIR, STRONG
}

object AuthValidation {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.length <= 160 && EMAIL_REGEX.matches(trimmed)
    }

    fun isStrongEnough(password: String): Boolean {
        if (password.length < 8) return false
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        return hasLetter && hasDigit
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.length < 8) return PasswordStrength.WEAK
        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }
        val score = listOf(hasUpper, hasLower, hasDigit, hasSymbol).count { it }
        return when {
            password.length >= 10 && score >= 3 -> PasswordStrength.STRONG
            score >= 2 -> PasswordStrength.FAIR
            else -> PasswordStrength.WEAK
        }
    }
}

object AuthProviderInfo {
    fun isGoogleUser(user: FirebaseUser?): Boolean =
        user?.providerData?.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } == true

    fun hasPasswordProvider(user: FirebaseUser?): Boolean =
        user?.providerData?.any { it.providerId == EmailAuthProvider.PROVIDER_ID } == true

    fun photoUrlString(user: FirebaseUser?): String? =
        user?.photoUrl?.toString()?.takeIf { it.isNotBlank() }
}

private fun mapFirebaseAuthError(e: Exception, isSpanish: Boolean = true, operationNotAllowedMsg: String? = null): String {
    return when (e) {
        is FirebaseAuthUserCollisionException -> if (isSpanish) {
            "Este correo ya está registrado. Intenta iniciar sesión o recuperar tu contraseña."
        } else {
            "This email is already registered. Try signing in or recovering your password."
        }
        is FirebaseAuthWeakPasswordException -> if (isSpanish) {
            "La contraseña es muy débil. Usa al menos 8 caracteres con letras y números."
        } else {
            "Password is too weak. Use at least 8 characters with letters and numbers."
        }
        is FirebaseAuthInvalidUserException -> if (isSpanish) {
            "No existe una cuenta registrada con este correo electrónico."
        } else {
            "No account was found with this email address."
        }
        is FirebaseAuthInvalidCredentialsException -> if (isSpanish) {
            "Correo o contraseña incorrectos. Verifica tus datos."
        } else {
            "Incorrect email or password. Please check your credentials."
        }
        is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" -> operationNotAllowedMsg ?: if (isSpanish) {
                "El inicio con correo y contraseña aún no está habilitado en la consola de Firebase. Habilita 'Email/Password' en Authentication o continúa con Google."
            } else {
                "Email/password sign-in is not yet enabled in Firebase Console. Enable 'Email/Password' in Authentication or continue with Google."
            }
            "ERROR_TOO_MANY_REQUESTS" -> if (isSpanish) {
                "Demasiados intentos. Espera un momento antes de volver a intentarlo."
            } else {
                "Too many attempts. Please wait a moment before trying again."
            }
            "ERROR_NETWORK_REQUEST_FAILED" -> if (isSpanish) {
                "Sin conexión a internet. Verifica tu red e intenta de nuevo."
            } else {
                "No internet connection. Check your network and try again."
            }
            else -> e.localizedMessage ?: if (isSpanish) "Error de autenticación." else "Authentication error."
        }
        else -> e.localizedMessage ?: if (isSpanish) "Error de autenticación." else "Authentication error."
    }
}

suspend fun registerWithEmail(
    fullName: String,
    email: String,
    password: String,
    isSpanish: Boolean = true,
    operationNotAllowedMsg: String? = null
): Result<Unit> {
    return try {
        val result = Firebase.auth
            .createUserWithEmailAndPassword(email.trim(), password)
            .await()
        val cleanName = fullName.trim()
        if (cleanName.isNotEmpty()) {
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
            runCatching { result.user?.updateProfile(profileUpdates)?.await() }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email registration failed: ${e.message}", e)
        Result.failure(Exception(mapFirebaseAuthError(e, isSpanish, operationNotAllowedMsg), e))
    }
}

suspend fun signInWithEmail(
    email: String,
    password: String,
    isSpanish: Boolean = true,
    operationNotAllowedMsg: String? = null
): Result<Unit> {
    return try {
        Firebase.auth
            .signInWithEmailAndPassword(email.trim(), password)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email sign-in failed: ${e.message}", e)
        Result.failure(Exception(mapFirebaseAuthError(e, isSpanish, operationNotAllowedMsg), e))
    }
}

suspend fun sendPasswordResetEmailSafe(
    email: String,
    isSpanish: Boolean = true
): Result<Unit> {
    return try {
        Firebase.auth.setLanguageCode(if (isSpanish) "es" else "en")
        Firebase.auth.sendPasswordResetEmail(email.trim()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Password reset failed: ${e.message}", e)
        Result.failure(Exception(mapFirebaseAuthError(e, isSpanish), e))
    }
}

suspend fun changeUserPassword(
    currentPassword: String,
    newPassword: String,
    isSpanish: Boolean = true
): Result<Unit> {
    val user = Firebase.auth.currentUser ?: return Result.failure(
        Exception(if (isSpanish) "No hay una sesión activa." else "No active session.")
    )
    val email = user.email.orEmpty()
    if (email.isBlank()) {
        return Result.failure(
            Exception(if (isSpanish) "La cuenta no tiene un correo asociado." else "No email associated with account.")
        )
    }
    return try {
        val credential = EmailAuthProvider.getCredential(email, currentPassword)
        user.reauthenticate(credential).await()
        user.updatePassword(newPassword).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Password change failed: ${e.message}", e)
        Result.failure(Exception(mapFirebaseAuthError(e, isSpanish), e))
    }
}

suspend fun verifyAccountPassword(password: String): Result<Boolean> {
    val user = Firebase.auth.currentUser ?: return Result.success(false)
    val email = user.email.orEmpty()
    if (email.isBlank()) return Result.success(false)
    return try {
        val credential = EmailAuthProvider.getCredential(email, password)
        user.reauthenticate(credential).await()
        Result.success(true)
    } catch (e: CancellationException) {
        throw e
    } catch (_: FirebaseAuthInvalidCredentialsException) {
        Result.success(false)
    } catch (e: Exception) {
        Result.failure(e)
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
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            .takeIf { it != 0 }?.let { context.getString(it) }.orEmpty()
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
 * Distinguishes a genuine user dismissal of the Google account sheet from
 * Play Services / SHA-1 / OAuth configuration failures wrapped in
 * GetCredentialCancellationException.
 */
fun isLikelyConfigErrorInCancellation(rawMessage: String?): Boolean {
    if (rawMessage.isNullOrBlank()) return false
    val m = rawMessage.lowercase()
    return m.contains("28444") ||
        m.contains("developer console") ||
        m.contains("developer_error") ||
        m.contains("12500") ||
        m.contains("not set up") ||
        m.contains("misconfig") ||
        m.contains("cannot find a matching credential") ||
        m.contains("sha-1") ||
        m.contains("sha1") ||
        m.contains("client id") ||
        m.contains("unauthorized")
}

fun mapGoogleCredentialError(
    e: Throwable,
    isSpanish: Boolean = true
): String {
    val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
    return when (e) {
        is NoCredentialException -> if (isSpanish) {
            "No hay cuentas de Google disponibles en este dispositivo. Agrega una cuenta en Ajustes del teléfono o inicia sesión con correo y contraseña."
        } else {
            "No Google accounts are available on this device. Add an account in Settings or sign in with email and password."
        }
        is GetCredentialProviderConfigurationException,
        is GetCredentialUnsupportedException -> if (isSpanish) {
            "Google Sign-In no está disponible en este dispositivo (verifica Google Play Services) o usa correo y contraseña."
        } else {
            "Google Sign-In is unavailable on this device (check Google Play Services) or use email and password."
        }
        is TimeoutCancellationException -> if (isSpanish) {
            "Tiempo de espera agotado al conectar con Google y Firebase. Verifica tu conexión e intenta de nuevo."
        } else {
            "Timed out connecting to Google and Firebase. Check your connection and try again."
        }
        is GetCredentialCancellationException -> if (isSpanish) {
            "No se pudo completar el inicio con Google (${detail ?: "configuración o sesión cancelada"}). Si instalaste una versión release, registra su SHA-1 en Firebase."
        } else {
            "Could not complete Google Sign-In (${detail ?: "configuration or session cancelled"}). If using a release build, register its SHA-1 in Firebase."
        }
        is FirebaseAuthException -> mapFirebaseAuthError(e, isSpanish)
        is GetCredentialCustomException -> if (isSpanish) {
            "Error del proveedor de Google: ${detail ?: e.type}."
        } else {
            "Google provider error: ${detail ?: e.type}."
        }
        is GetCredentialException -> if (isSpanish) {
            "No se pudo iniciar Google Sign-In: ${detail ?: e.type}."
        } else {
            "Could not start Google Sign-In: ${detail ?: e.type}."
        }
        else -> detail ?: if (isSpanish) "Error al iniciar sesión con Google." else "Error signing in with Google."
    }
}

private suspend fun exchangeGoogleIdToken(
    context: Context,
    credential: androidx.credentials.Credential,
    isSpanish: Boolean
): Result<Unit> {
    if (credential !is CustomCredential || credential.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        return Result.failure(
            Exception(
                if (isSpanish) "Tipo de credencial de Google inesperado." else "Unexpected Google credential type."
            )
        )
    }
    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
    val authResult = withTimeout(20_000L) {
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }
    withContext(NonCancellable) {
        LegalConsentStore.recordAcceptance(context, authResult.user?.uid ?: Firebase.auth.currentUser?.uid)
    }
    return Result.success(Unit)
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
    isSpanish: Boolean = true
) {
    val activity = context.findActivity() ?: run {
        onAuthError(
            if (isSpanish) "No se pudo iniciar Google Sign-In sin contexto de Activity."
            else "Unable to launch Google Sign-In without an Activity context."
        )
        return
    }
    val clientId = try {
        context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            .takeIf { it != 0 }?.let { context.getString(it) }.orEmpty()
    } catch (_: Exception) {
        onAuthError(
            if (isSpanish) "Configuración de Google Sign-In incompleta (default_web_client_id)."
            else "Google Sign-In configuration missing (default_web_client_id)."
        )
        return
    }
    if (clientId.isBlank()) {
        onAuthError(
            if (isSpanish) "El ID de cliente de Google está vacío."
            else "Google client ID is blank."
        )
        return
    }

    // One credential option per request for Android 14–16 Credential Manager reliability
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId = clientId).build())
        .build()

    scope.launch {
        try {
            val response = try {
                credentialManager.getCredential(activity, primaryRequest)
            } catch (primaryErr: NoCredentialException) {
                Log.w("Auth", "GetSignInWithGoogleOption returned NoCredentialException; retrying with GetGoogleIdOption", primaryErr)
                // Separate single-option fallback request for devices/emulators that expose accounts via GoogleIdOption
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(
                        GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(clientId)
                            .setAutoSelectEnabled(false)
                            .build()
                    )
                    .build()
                credentialManager.getCredential(activity, fallbackRequest)
            }
            val exchange = exchangeGoogleIdToken(context, response.credential, isSpanish)
            exchange.onSuccess {
                onAuthSuccess()
            }.onFailure { err ->
                Log.e("Auth", "Firebase credential exchange failed", err)
                onAuthError(mapGoogleCredentialError(err, isSpanish))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            if (isLikelyConfigErrorInCancellation(e.message)) {
                onAuthError(mapGoogleCredentialError(e, isSpanish))
            } else {
                onAuthCancelled()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e("Auth", "Google Sign-In timed out contacting Firebase", e)
            onAuthError(mapGoogleCredentialError(e, isSpanish))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed: ${e.javaClass.simpleName}: ${e.message}", e)
            onAuthError(mapGoogleCredentialError(e, isSpanish))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
