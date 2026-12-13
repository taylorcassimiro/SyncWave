package com.example.auth

import android.content.Context
import com.example.p2p.AppNetworkConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

/**
 * Safely bootstraps FirebaseApp and FirebaseDatabase for SyncWave's Realtime Database URL.
 * Uses native google-services.json when bundled; falls back to programmatic FirebaseOptions
 * so Firebase Realtime Database presence & onDisconnect().removeValue() always work cleanly.
 */
object SyncWaveFirebaseBootstrap {

    private val initLock = Any()

    @Volatile
    private var nativeConfigDetected: Boolean? = null

    fun hasNativeGoogleServicesConfig(context: Context): Boolean {
        nativeConfigDetected?.let { return it }
        val appCtx = context.applicationContext
        val apiKeyResId = appCtx.resources.getIdentifier(
            "google_api_key",
            "string",
            appCtx.packageName
        )
        val detected = apiKeyResId != 0 && runCatching {
            appCtx.getString(apiKeyResId).isNotBlank()
        }.getOrDefault(false)
        nativeConfigDetected = detected
        return detected
    }

    fun ensureInitialized(context: Context): FirebaseApp? {
        val appCtx = context.applicationContext
        synchronized(initLock) {
            val existing = runCatching { FirebaseApp.getApps(appCtx) }.getOrDefault(emptyList())
            if (existing.isNotEmpty()) {
                return existing.first()
            }
            return runCatching {
                val options = FirebaseOptions.Builder()
                    .setDatabaseUrl(AppNetworkConfig.FIREBASE_RTDB_URL)
                    .setProjectId("syncwave-app-5d072")
                    .setApplicationId("1:000000000000:android:syncwave")
                    .setApiKey("syncwave-rtdb-presence")
                    .build()
                FirebaseApp.initializeApp(appCtx, options)
            }.getOrNull()
        }
    }

    fun getRealtimeDatabase(context: Context): FirebaseDatabase? {
        val app = ensureInitialized(context) ?: return null
        return runCatching {
            FirebaseDatabase.getInstance(app, AppNetworkConfig.FIREBASE_RTDB_URL)
        }.getOrNull()
    }

    fun getFirebaseAuthIfAvailable(context: Context): FirebaseAuth? {
        if (!hasNativeGoogleServicesConfig(context)) return null
        val app = ensureInitialized(context) ?: return null
        return runCatching { FirebaseAuth.getInstance(app) }.getOrNull()
    }
}
