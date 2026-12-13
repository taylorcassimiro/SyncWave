package com.example.auth

import android.content.Context
import com.example.p2p.AppNetworkConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Bootstraps FirebaseApp, FirebaseAuth, and FirebaseDatabase for SyncWave using the bundled
 * google-services.json configuration and Realtime Database URL.
 */
object SyncWaveFirebaseBootstrap {

    private val initLock = Any()

    fun ensureInitialized(context: Context): FirebaseApp? {
        val appCtx = context.applicationContext
        synchronized(initLock) {
            val existing = runCatching { FirebaseApp.getApps(appCtx) }.getOrDefault(emptyList())
            if (existing.isNotEmpty()) {
                return existing.first()
            }
            // Prefer native google-services.json auto-initialization first
            val defaultInit = runCatching { FirebaseApp.initializeApp(appCtx) }.getOrNull()
            if (defaultInit != null) {
                return defaultInit
            }
            return runCatching {
                val options = FirebaseOptions.Builder()
                    .setDatabaseUrl(AppNetworkConfig.FIREBASE_RTDB_URL)
                    .setProjectId("syncwave-app-5d072")
                    .setApplicationId("1:608769337141:android:8398decf5f717fd4794e7c")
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

    fun getFirebaseAuth(context: Context): FirebaseAuth? {
        val app = ensureInitialized(context) ?: return null
        return runCatching { FirebaseAuth.getInstance(app) }.getOrNull()
    }

    suspend fun getCurrentIdToken(context: Context): String? {
        val user = getFirebaseAuth(context)?.currentUser ?: return null
        return runCatching {
            suspendCancellableCoroutine<String?> { cont ->
                user.getIdToken(false)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.token)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }.getOrNull()
    }

    fun appendAuthToken(url: String, token: String?): String {
        if (token.isNullOrBlank()) return url
        val separator = if ('?' in url) '&' else '?'
        return "$url${separator}auth=$token"
    }
}
