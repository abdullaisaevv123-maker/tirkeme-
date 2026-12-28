package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import java.security.MessageDigest
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FirebaseSafety
import com.example.data.LocalAppStrings
import com.example.data.LocalNewsStrings
import com.example.data.SavedAccountEntry
import com.example.data.SavedAccountsCodec
import com.example.ui.components.PillBadge
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Suppress("DEPRECATION")
private fun getAppSigningSha1(context: Context): String? = runCatching {
    val pm = context.packageManager
    val sigBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val si = info.signingInfo ?: return@runCatching null
        val cert = if (si.hasMultipleSigners()) si.apkContentsSigners.firstOrNull()
        else si.signingCertificateHistory.firstOrNull()
        cert?.toByteArray()
    } else {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
    }
    val digest = MessageDigest.getInstance("SHA-1").digest(sigBytes ?: return@runCatching null)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrNull()

@SuppressLint("DiscouragedApi")
private fun resolveDefaultWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (resId == 0) return null
    return try {
        context.getString(resId).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val auth = FirebaseSafety.authOrNull(context) ?: run {
        onUnauthenticated()
        return
    }
    if (runCatching { auth.currentUser }.getOrNull() != null) {
        onAuthSuccess()
        return
    }
    if (credentialManager == null) {
        onUnauthenticated()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = runCatching {
        GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
    }.getOrNull() ?: run {
        onUnauthenticated()
        return
    }
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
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

private fun isGenuineUserCancellation(message: String): Boolean {
    val msg = message.trim()
    return msg.isBlank() ||
        msg.contains("cancelled by the user", ignoreCase = true) ||
        msg.contains("canceled by the user", ignoreCase = true) ||
        msg.contains("user canceled", ignoreCase = true) ||
        msg.contains("user cancelled", ignoreCase = true) ||
        msg.contains("canceled by user", ignoreCase = true) ||
        msg.contains("cancelled by user", ignoreCase = true) ||
        msg.contains("web operation was canceled", ignoreCase = true)
}

private suspend fun signInWithGoogleWebFallback(
    auth: FirebaseAuth,
    activity: Activity
) {
    val provider = OAuthProvider.newBuilder("google.com")
        .addCustomParameter("prompt", "select_account")
        .build()
    auth.startActivityForSignInWithProvider(activity, provider).await()
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val auth = FirebaseSafety.authOrNull(context) ?: run {
        onAuthError("Firebase is not configured (missing app/google-services.json)")
        return
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = resolveDefaultWebClientId(context)

    scope.launch {
        // If CredentialManager or default_web_client_id is unavailable, use official Firebase Google OAuth directly
        if (credentialManager == null || clientId == null) {
            try {
                signInWithGoogleWebFallback(auth, activity)
                onAuthSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: e.message.orEmpty()
                if (isGenuineUserCancellation(msg)) onAuthCancelled()
                else onAuthError(msg.ifBlank { "Sign in failed" })
            }
            return@launch
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                // Unexpected credential type — fall back to Firebase Google OAuth
                signInWithGoogleWebFallback(auth, activity)
                onAuthSuccess()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            val msg = e.message.orEmpty()
            Log.w("Auth", "Credential Manager cancelled/rejected: $msg", e)
            if (isGenuineUserCancellation(msg)) {
                onAuthCancelled()
            } else {
                // E.g. "[16] Account reauth failed." or SHA-1 mismatch — fall back to official Firebase Google OAuth
                try {
                    Log.i("Auth", "Falling back to Firebase Google OAuth web flow after: $msg")
                    signInWithGoogleWebFallback(auth, activity)
                    onAuthSuccess()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (fe: Exception) {
                    val fMsg = fe.localizedMessage ?: fe.message.orEmpty()
                    if (isGenuineUserCancellation(fMsg)) onAuthCancelled()
                    else onAuthError(fMsg.ifBlank { msg.ifBlank { "Sign in failed" } })
                }
            }
        } catch (e: GetCredentialException) {
            val msg = e.message.orEmpty()
            Log.w("Auth", "Credential Manager error ($msg) — trying Firebase Google OAuth fallback", e)
            try {
                signInWithGoogleWebFallback(auth, activity)
                onAuthSuccess()
            } catch (ce: CancellationException) {
                throw ce
            } catch (fe: Exception) {
                val fMsg = fe.localizedMessage ?: fe.message.orEmpty()
                if (isGenuineUserCancellation(fMsg)) onAuthCancelled()
                else onAuthError(fMsg.ifBlank { msg.ifBlank { "Sign in failed" } })
            }
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutUser(
    context: Context? = null,
    credentialManager: CredentialManager?,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager?.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                if (context != null) {
                    runCatching { FirebaseSafety.authOrNull(context)?.signOut() }
                }
                onComplete()
            }
        }
    }
}

@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    firebaseReady: Boolean = true,
    savedAccounts: List<SavedAccountEntry> = emptyList(),
    skipAutoSignIn: Boolean = false,
    onRemoveSavedAccount: (String) -> Unit = {},
    onResetSavedAccountPassword: (String, String) -> Unit = { _, _ -> },
    onAuthSuccess: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val firebaseMissingMessage = when (selectedLanguage) {
        AppLanguage.KY -> "Firebase туташкан эмес: app/google-services.json файлы бул APK курулушунда жок."
        AppLanguage.RU -> "Firebase не подключён: файл app/google-services.json отсутствует в этой сборке APK."
        AppLanguage.UZ -> "Firebase ulanmagan: bu APK yig‘ishda app/google-services.json fayli mavjud emas."
    }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(firebaseReady, selectedLanguage) {
        mutableStateOf(if (!firebaseReady) firebaseMissingMessage else null)
    }
    var pendingPasswordAccount by remember { mutableStateOf<SavedAccountEntry?>(null) }
    var resetPasswordAccount by remember { mutableStateOf<SavedAccountEntry?>(null) }
    var unlockPasswordInput by remember { mutableStateOf("") }
    var unlockPasswordVisible by remember { mutableStateOf(false) }
    var unlockPasswordError by remember { mutableStateOf<String?>(null) }

    val startGoogleSignIn: (onVerified: (() -> Unit)?) -> Unit = { onVerified ->
        errorMessage = null
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                if (onVerified != null) onVerified() else onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg.ifBlank { s.authErrorGeneric }
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
                errorMessage = s.authCancelled
            }
        )
    }

    LaunchedEffect(firebaseReady, skipAutoSignIn) {
        if (firebaseReady) {
            val pending = runCatching { FirebaseSafety.authOrNull(context)?.pendingAuthResult }.getOrNull()
            if (pending != null) {
                isLoading = true
                try {
                    val result = pending.await()
                    if (result.user != null) {
                        onAuthSuccess()
                        return@LaunchedEffect
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = e.localizedMessage ?: e.message.orEmpty()
                    if (!isGenuineUserCancellation(msg)) errorMessage = msg
                } finally {
                    isLoading = false
                }
            }
            if (!skipAutoSignIn && savedAccounts.isEmpty()) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = onAuthSuccess,
                    onUnauthenticated = {},
                    scope = scope
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))

            // Hero artwork card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_calm),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF0E3D35).copy(alpha = 0.2f),
                                    Color(0xFF0B2E28).copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    PillBadge(
                        text = "18+",
                        containerColor = Color.White.copy(alpha = 0.22f),
                        contentColor = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = s.appSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = s.authWelcomeTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = s.authWelcomeBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            if (savedAccounts.isNotEmpty()) {
                val savedTitle = when (selectedLanguage) {
                    AppLanguage.KY -> "Сакталган аккаунттар"
                    AppLanguage.RU -> "Сохранённые аккаунты"
                    AppLanguage.UZ -> "Saqlangan akkauntlar"
                }
                val quickEnterLabel = when (selectedLanguage) {
                    AppLanguage.KY -> "Кирүү"
                    AppLanguage.RU -> "Войти"
                    AppLanguage.UZ -> "Kirish"
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = savedTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    savedAccounts.forEach { acc ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLoading) {
                                    if (acc.hasAppPassword) {
                                        unlockPasswordInput = ""
                                        unlockPasswordError = null
                                        pendingPasswordAccount = acc
                                    } else {
                                        startGoogleSignIn(null)
                                    }
                                }
                                .testTag("saved_account_${acc.email}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = acc.avatarInitial,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acc.displayName.ifBlank { acc.email.substringBefore('@') },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = acc.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (acc.hasAppPassword) {
                                            Icon(
                                                Icons.Outlined.Lock,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                PillBadge(
                                    text = quickEnterLabel,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                                IconButton(
                                    onClick = { onRemoveSavedAccount(acc.email) },
                                    modifier = Modifier.testTag("remove_saved_account_${acc.email}")
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = "Remove",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Primary Google Sign-In button
            Button(
                onClick = { startGoogleSignIn(null) },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(s.authLoading, fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Outlined.AccountCircle, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (savedAccounts.isNotEmpty()) {
                            when (selectedLanguage) {
                                AppLanguage.KY -> "Башка Google аккаунт менен кирүү"
                                AppLanguage.RU -> "Войти через другой Google аккаунт"
                                AppLanguage.UZ -> "Boshqa Google akkaunt bilan kirish"
                            }
                        } else s.authGoogleButton,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (errorMessage != null) {
                val ns = LocalNewsStrings.current
                val errText = errorMessage.orEmpty()
                val isCertError = listOf("certificate", "hash", "сертификат", "кеш", "reauth", "28444", "16:", "developer console")
                    .any { errText.contains(it, ignoreCase = true) }
                val liveSha1 = remember(context, isCertError) {
                    if (isCertError) getAppSigningSha1(context) else null
                }
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errText,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                        if (isCertError && !liveSha1.isNullOrBlank()) {
                            Text(
                                text = ns.authCertHint,
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = liveSha1,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("SHA-1", liveSha1))
                                        Toast.makeText(context, ns.authShaCopiedToast, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("auth_copy_sha1_button")
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(ns.authCopyShaBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Account verification & private PDF notice
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = s.authNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = s.authPrivacyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Optional App Password unlock dialog for saved accounts
    pendingPasswordAccount?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingPasswordAccount = null },
            icon = { Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = {
                Text(
                    when (selectedLanguage) {
                        AppLanguage.KY -> "Сырсөз менен кирүү"
                        AppLanguage.RU -> "Вход по паролю"
                        AppLanguage.UZ -> "Parol bilan kirish"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = acc.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = unlockPasswordInput,
                        onValueChange = { unlockPasswordInput = it.take(32); unlockPasswordError = null },
                        label = {
                            Text(
                                when (selectedLanguage) {
                                    AppLanguage.KY -> "Сырсөз"
                                    AppLanguage.RU -> "Пароль"
                                    AppLanguage.UZ -> "Parol"
                                }
                            )
                        },
                        singleLine = true,
                        isError = unlockPasswordError != null,
                        supportingText = unlockPasswordError?.let { msg -> { Text(msg) } },
                        visualTransformation = if (unlockPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { unlockPasswordVisible = !unlockPasswordVisible }) {
                                Icon(
                                    if (unlockPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("auth_unlock_password_input")
                    )
                    TextButton(
                        onClick = {
                            val target = acc
                            pendingPasswordAccount = null
                            startGoogleSignIn {
                                val signedEmail = runCatching {
                                    FirebaseSafety.authOrNull(context)?.currentUser?.email
                                }.getOrNull().orEmpty()
                                if (signedEmail.equals(target.email, ignoreCase = true)) {
                                    resetPasswordAccount = target
                                } else {
                                    onAuthSuccess()
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.End).testTag("auth_forgot_password_btn")
                    ) {
                        Text(
                            when (selectedLanguage) {
                                AppLanguage.KY -> "Сырсөздү унуттуңузбу?"
                                AppLanguage.RU -> "Забыли пароль?"
                                AppLanguage.UZ -> "Parolni unutdingizmi?"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (SavedAccountsCodec.verifyPassword(unlockPasswordInput, acc.passwordSaltB64, acc.passwordHashB64)) {
                            pendingPasswordAccount = null
                            startGoogleSignIn(null)
                        } else {
                            unlockPasswordError = when (selectedLanguage) {
                                AppLanguage.KY -> "Сырсөз туура эмес"
                                AppLanguage.RU -> "Неверный пароль"
                                AppLanguage.UZ -> "Parol noto‘g‘ri"
                            }
                        }
                    },
                    modifier = Modifier.testTag("auth_unlock_confirm_btn")
                ) {
                    Text(
                        when (selectedLanguage) {
                            AppLanguage.KY -> "Кирүү"
                            AppLanguage.RU -> "Войти"
                            AppLanguage.UZ -> "Kirish"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPasswordAccount = null }) {
                    Text(s.cancel)
                }
            }
        )
    }

    // Reset App Password dialog after Google identity re-verification
    resetPasswordAccount?.let { acc ->
        var newPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }
        var resetErr by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = {
                resetPasswordAccount = null
                onAuthSuccess()
            },
            icon = { Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = {
                Text(
                    when (selectedLanguage) {
                        AppLanguage.KY -> "Жаңы сырсөз коюу"
                        AppLanguage.RU -> "Новый пароль"
                        AppLanguage.UZ -> "Yangi parol qo‘yish"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = acc.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it.take(32); resetErr = null },
                        label = { Text(if (selectedLanguage == AppLanguage.RU) "Новый пароль (мин. 4)" else "Жаңы сырсөз (кеминде 4)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPass,
                        onValueChange = { confirmPass = it.take(32); resetErr = null },
                        label = { Text(if (selectedLanguage == AppLanguage.RU) "Повторите пароль" else "Сырсөздү кайталаңыз") },
                        singleLine = true,
                        isError = resetErr != null,
                        supportingText = resetErr?.let { msg -> { Text(msg) } },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            newPass.length < 4 -> resetErr = if (selectedLanguage == AppLanguage.RU) "Минимум 4 символа" else "Кеминде 4 белги болушу керек"
                            newPass != confirmPass -> resetErr = if (selectedLanguage == AppLanguage.RU) "Пароли не совпадают" else "Сырсөздөр дал келбейт"
                            else -> {
                                onResetSavedAccountPassword(acc.email, newPass)
                                resetPasswordAccount = null
                                onAuthSuccess()
                            }
                        }
                    }
                ) {
                    Text(s.save)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        resetPasswordAccount = null
                        onAuthSuccess()
                    }
                ) {
                    Text(s.cancel)
                }
            }
        )
    }
}
