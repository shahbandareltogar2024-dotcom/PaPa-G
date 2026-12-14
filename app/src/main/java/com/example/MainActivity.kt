package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.core.AppLang
import com.example.core.LanguagePreferences
import com.example.core.LocalAppLang
import com.example.core.LocalAppStrings
import com.example.core.stringsFor
import com.example.data.ErpRepository
import com.example.ui.ErpViewModel
import com.example.ui.MainErpShell
import com.example.ui.theme.ShahbandarTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShahbandarTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val activeLang by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLang.AR)
    val layoutDir = if (activeLang.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = remember(activeLang) { stringsFor(activeLang) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDir,
        LocalAppLang provides activeLang,
        LocalAppStrings provides strings
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onToggleLanguage = { nextLang ->
                    scope.launch { languagePrefs.setLanguage(nextLang) }
                },
                onAuthSuccess = {}
            )
        } else {
            val uid = user.uid
            key(uid) {
                val erpViewModel: ErpViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            ErpViewModel(
                                repository = ErpRepository(db, Firebase.auth),
                                languagePrefs = LanguagePreferences(app),
                                currentUserId = uid,
                                displayName = user.displayName ?: "Shahbandar Ops",
                                email = user.email
                            )
                        }
                    }
                )
                MainErpShell(
                    viewModel = erpViewModel,
                    onSignedOut = {}
                )
            }
        }
    }
}
