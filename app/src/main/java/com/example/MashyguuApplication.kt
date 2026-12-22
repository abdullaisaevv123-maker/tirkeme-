package com.example

import android.app.Application
import android.util.Log
import com.example.data.FirebaseSafety

/**
 * Custom Application class that safely initializes Firebase inside try-catch so
 * builds without google-services.json or missing configuration keys never crash on launch.
 */
class MashyguuApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            val initialized = FirebaseSafety.ensureInitialized(this)
            if (!initialized) {
                Log.w("MashyguuApp", "Firebase was not initialized (check app/google-services.json).")
            }
        } catch (e: Throwable) {
            Log.e("MashyguuApp", "Non-fatal startup error during Firebase initialization", e)
        }
    }
}
