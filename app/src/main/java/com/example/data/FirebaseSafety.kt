package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

/**
 * Defensive helpers for Firebase initialization and Auth access.
 *
 * When a build is compiled without `app/google-services.json` (for example in CI),
 * FirebaseInitProvider does not register a default FirebaseApp. Using these helpers
 * prevents uncaught IllegalStateException crashes at app startup.
 */
object FirebaseSafety {
    private const val TAG = "FirebaseSafety"

    fun ensureInitialized(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        return try {
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                true
            } else {
                FirebaseApp.initializeApp(appContext) != null
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Firebase initialization unavailable: ${e.message}")
            false
        }
    }

    fun authOrNull(context: Context): FirebaseAuth? {
        if (!ensureInitialized(context)) return null
        return try {
            Firebase.auth
        } catch (e: Throwable) {
            Log.w(TAG, "FirebaseAuth unavailable: ${e.message}")
            null
        }
    }
}
