package com.example

import android.app.Application
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ActiveTimerController
import com.example.data.AppLanguage
import com.example.data.FirebaseSafety
import com.example.data.FloatingTimerSnapshot
import com.example.ui.components.PipMiniTimerCard
import com.example.data.LocalAppStrings
import com.example.data.LocalExtendedStrings
import com.example.data.LocalNewsStrings
import com.example.data.LocalSupportStrings
import com.example.data.LocalV2Strings
import com.example.data.LocalV3Strings
import com.example.data.LocalV4Strings
import com.example.data.LocalWalletStrings
import com.example.data.PreferencesRepository
import com.example.data.UserPrefs
import com.example.data.extendedStringsFor
import com.example.data.newsStringsFor
import com.example.data.stringsFor
import com.example.data.supportStringsFor
import com.example.data.v2StringsFor
import com.example.data.v3StringsFor
import com.example.data.v4StringsFor
import com.example.data.walletStringsFor
import com.example.ui.AppViewModel
import com.example.ui.MashyguuApp
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.PreAuthLanguageScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.MashyguuTheme
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val sharedReceiptUriState = mutableStateOf<Uri?>(null)
    private val isInPipModeState = mutableStateOf(false)

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            ActiveTimerController.handleAction(this@MainActivity, action)
            updatePipParamsIfSupported(ActiveTimerController.state.value)
        }
    }

    private fun extractSharedImageUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val type = intent.type.orEmpty()
        if (!type.startsWith("image/")) return null
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        // Validate content:// scheme only to prevent file:// or untrusted URI access
        return uri?.takeIf { it.scheme.equals("content", ignoreCase = true) }
    }

    fun enterTimerPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val snap = ActiveTimerController.state.value
            if (!snap.isActive) return
            runCatching {
                enterPictureInPictureMode(buildPipParams(snap))
            }
        }
    }

    private fun buildPipParams(snapshot: FloatingTimerSnapshot): PictureInPictureParams {
        val actions = ArrayList<RemoteAction>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val restartIntent = PendingIntent.getBroadcast(
                this,
                201,
                Intent(ActiveTimerController.ACTION_RESTART).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            actions.add(
                RemoteAction(
                    Icon.createWithResource(this, R.drawable.ic_timer_restart),
                    "Кайра",
                    "Кайра баштоо",
                    restartIntent
                )
            )
            val toggleIntent = PendingIntent.getBroadcast(
                this,
                202,
                Intent(ActiveTimerController.ACTION_TOGGLE).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            actions.add(
                RemoteAction(
                    Icon.createWithResource(
                        this,
                        if (snapshot.isRunning) R.drawable.ic_timer_pause else R.drawable.ic_timer_play
                    ),
                    if (snapshot.isRunning) "Пауза" else "Старт",
                    if (snapshot.isRunning) "Токтотуу" else "Улантуу",
                    toggleIntent
                )
            )
            val nextIntent = PendingIntent.getBroadcast(
                this,
                203,
                Intent(ActiveTimerController.ACTION_NEXT).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            actions.add(
                RemoteAction(
                    Icon.createWithResource(this, R.drawable.ic_timer_next),
                    "Алдыга",
                    "Кийинки кадам",
                    nextIntent
                )
            )
        }
        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 7))
            .setActions(actions)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setAutoEnterEnabled(snapshot.isActive && snapshot.isRunning)
                }
            }
            .build()
    }

    private fun updatePipParamsIfSupported(snapshot: FloatingTimerSnapshot) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            runCatching { setPictureInPictureParams(buildPipParams(snapshot)) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val snap = ActiveTimerController.state.value
        if (snap.isActive && snap.isRunning && !isInPipModeState.value) {
            enterTimerPip()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState.value = isInPictureInPictureMode
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedImageUri(intent)?.let { sharedReceiptUriState.value = it }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipActionReceiver) }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        runCatching { FirebaseSafety.ensureInitialized(applicationContext) }
        extractSharedImageUri(intent)?.let { sharedReceiptUriState.value = it }

        val filter = IntentFilter().apply {
            addAction(ActiveTimerController.ACTION_RESTART)
            addAction(ActiveTimerController.ACTION_TOGGLE)
            addAction(ActiveTimerController.ACTION_NEXT)
            addAction(ActiveTimerController.ACTION_CLOSE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(pipActionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(pipActionReceiver, filter)
        }

        setContent {
            val context = LocalContext.current
            val app = context.applicationContext as Application
            val prefsRepo = remember(app) { PreferencesRepository(app) }
            val localPrefs by prefsRepo.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
            val savedAccounts by prefsRepo.savedAccountsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) {
                runCatching { CredentialManager.create(context) }.getOrNull()
            }
            val firebaseAuth = remember(app) { FirebaseSafety.authOrNull(app) }
            var currentUser by remember(firebaseAuth) {
                mutableStateOf(runCatching { firebaseAuth?.currentUser }.getOrNull())
            }
            var skipAutoSignIn by remember { mutableStateOf(false) }
            val incomingSharedReceiptUri by sharedReceiptUriState
            val isInPipMode by isInPipModeState
            val floatingTimer by ActiveTimerController.state.collectAsStateWithLifecycle()

            LaunchedEffect(floatingTimer.isActive, floatingTimer.isRunning) {
                updatePipParamsIfSupported(floatingTimer)
            }

            if (isInPipMode && floatingTimer.isActive) {
                MashyguuTheme(themeMode = localPrefs.themeMode) {
                    PipMiniTimerCard(snapshot = floatingTimer)
                }
                return@setContent
            }

            DisposableEffect(firebaseAuth) {
                if (firebaseAuth == null) {
                    onDispose {}
                } else {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = runCatching { auth.currentUser }.getOrNull()
                    }
                    runCatching { firebaseAuth.addAuthStateListener(listener) }
                    onDispose {
                        runCatching { firebaseAuth.removeAuthStateListener(listener) }
                    }
                }
            }

            if (currentUser == null) {
                MashyguuTheme(themeMode = localPrefs.themeMode) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        CompositionLocalProvider(
                            LocalAppStrings provides stringsFor(localPrefs.language),
                            LocalExtendedStrings provides extendedStringsFor(localPrefs.language),
                            LocalWalletStrings provides walletStringsFor(localPrefs.language),
                            LocalSupportStrings provides supportStringsFor(localPrefs.language),
                            LocalNewsStrings provides newsStringsFor(localPrefs.language),
                            LocalV2Strings provides v2StringsFor(localPrefs.language),
                            LocalV3Strings provides v3StringsFor(localPrefs.language),
                            LocalV4Strings provides v4StringsFor(localPrefs.language)
                        ) {
                            if (!localPrefs.languageSelected) {
                                PreAuthLanguageScreen(
                                    selectedLanguage = localPrefs.language,
                                    onSelectLanguage = { lang: AppLanguage ->
                                        scope.launch { prefsRepo.setLanguage(lang, markSelected = false) }
                                    },
                                    onContinue = {
                                        scope.launch { prefsRepo.setLanguage(localPrefs.language, markSelected = true) }
                                    }
                                )
                            } else {
                                AuthScreen(
                                    selectedLanguage = localPrefs.language,
                                    onLanguageChange = { lang: AppLanguage ->
                                        scope.launch { prefsRepo.setLanguage(lang, markSelected = true) }
                                    },
                                    firebaseReady = firebaseAuth != null,
                                    savedAccounts = savedAccounts,
                                    skipAutoSignIn = skipAutoSignIn,
                                    onRemoveSavedAccount = { targetEmail ->
                                        scope.launch { prefsRepo.removeSavedAccount(targetEmail) }
                                    },
                                    onResetSavedAccountPassword = { targetEmail, newPassword ->
                                        scope.launch { prefsRepo.setAppPasswordForEmail(targetEmail, newPassword) }
                                    },
                                    onAuthSuccess = {
                                        skipAutoSignIn = false
                                        currentUser = runCatching { firebaseAuth?.currentUser }.getOrNull()
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                val user = currentUser!!
                val uid = user.uid
                val email = user.email.orEmpty()
                LaunchedEffect(uid, email, user.displayName) {
                    if (email.isNotBlank()) {
                        prefsRepo.upsertSavedAccount(
                            uid = uid,
                            email = email,
                            displayName = user.displayName.orEmpty()
                        )
                    }
                }
                val hasAppPassword = remember(savedAccounts, email) {
                    savedAccounts.any { it.email.equals(email, ignoreCase = true) && it.hasAppPassword }
                }
                key(uid) {
                    val vm: AppViewModel = viewModel(
                        key = uid,
                        factory = AppViewModel.Factory(app, uid, email)
                    )
                    val uiState by vm.uiState.collectAsStateWithLifecycle()
                    LaunchedEffect(uiState.prefs.displayName) {
                        val name = uiState.prefs.displayName.ifBlank { user.displayName.orEmpty() }
                        if (email.isNotBlank() && name.isNotBlank()) {
                            prefsRepo.upsertSavedAccount(uid = uid, email = email, displayName = name)
                        }
                    }
                    MashyguuTheme(themeMode = uiState.prefs.themeMode) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            CompositionLocalProvider(
                                LocalAppStrings provides stringsFor(uiState.prefs.language),
                                LocalExtendedStrings provides extendedStringsFor(uiState.prefs.language),
                                LocalWalletStrings provides walletStringsFor(uiState.prefs.language),
                                LocalSupportStrings provides supportStringsFor(uiState.prefs.language),
                                LocalNewsStrings provides newsStringsFor(uiState.prefs.language),
                                LocalV2Strings provides v2StringsFor(uiState.prefs.language),
                                LocalV3Strings provides v3StringsFor(uiState.prefs.language),
                                LocalV4Strings provides v4StringsFor(uiState.prefs.language)
                            ) {
                                MashyguuApp(
                                    viewModel = vm,
                                    userEmail = email,
                                    userDisplayName = user.displayName.orEmpty(),
                                    onSignOut = {
                                        skipAutoSignIn = true
                                        signOutUser(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onComplete = { currentUser = null }
                                        )
                                    },
                                    onSwitchAccount = {
                                        skipAutoSignIn = true
                                        signOutUser(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onComplete = { currentUser = null }
                                        )
                                    },
                                    hasAppPassword = hasAppPassword,
                                    onSetAppPassword = { newPass ->
                                        scope.launch { prefsRepo.setAppPasswordForEmail(email, newPass) }
                                    },
                                    onClearAppPassword = {
                                        scope.launch { prefsRepo.clearAppPasswordForEmail(email) }
                                    },
                                    onSetupOptionalAccountSecurity = { birthDate, optionalPass ->
                                        scope.launch {
                                            prefsRepo.upsertSavedAccount(
                                                uid = uid,
                                                email = email,
                                                displayName = user.displayName.orEmpty(),
                                                birthDate = birthDate
                                            )
                                            if (optionalPass.length >= 4) {
                                                prefsRepo.setAppPasswordForEmail(email, optionalPass)
                                            }
                                        }
                                    },
                                    incomingSharedReceiptUri = incomingSharedReceiptUri,
                                    onConsumeSharedReceiptUri = { sharedReceiptUriState.value = null },
                                    onRequestEnterPip = { enterTimerPip() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
