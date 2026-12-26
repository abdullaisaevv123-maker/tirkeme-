package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import com.example.data.AppLanguage
import com.example.data.FirebaseSafety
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        runCatching { FirebaseSafety.ensureInitialized(applicationContext) }

        setContent {
            val context = LocalContext.current
            val app = context.applicationContext as Application
            val prefsRepo = remember(app) { PreferencesRepository(app) }
            val localPrefs by prefsRepo.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) {
                runCatching { CredentialManager.create(context) }.getOrNull()
            }
            val firebaseAuth = remember(app) { FirebaseSafety.authOrNull(app) }
            var currentUser by remember(firebaseAuth) {
                mutableStateOf(runCatching { firebaseAuth?.currentUser }.getOrNull())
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
                                    onAuthSuccess = {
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
                key(uid) {
                    val vm: AppViewModel = viewModel(
                        key = uid,
                        factory = AppViewModel.Factory(app, uid, email)
                    )
                    val uiState by vm.uiState.collectAsStateWithLifecycle()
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
                                        signOutUser(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onComplete = { currentUser = null }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
