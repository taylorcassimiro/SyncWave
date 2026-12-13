package com.example.auth

import android.content.Context
import android.util.Patterns
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.p2p.AppNetworkConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class UserProfile(
    val uid: String,
    val username: String,
    val avatarColor: String,
    val bio: String = "",
    val photoBase64: String = "",
    val email: String = "",
    val isAnonymous: Boolean = false
)

object NeonAvatarPalette {
    val colors: List<String> = listOf(
        "#FF7A59", // Coral
        "#9B6BFF", // Violeta
        "#FBBF24", // Âmbar
        "#38BDF8", // Ciano
        "#34D399"  // Mint
    )

    const val DEFAULT_COLOR = "#FF7A59"
}

/**
 * Manages persistent Firebase Authentication (Email/Password, Google Sign-In via Credential Manager,
 * and Anonymous quick sign-in), Realtime Database `users/{uid}` profile sync, and SharedPreferences
 * local session caching so users remain logged in across app launches until explicit sign-out.
 */
class SyncWaveAuthManager(private val context: Context) {

    private companion object {
        const val PREFS_NAME = "syncwave_profile_cache"
        const val KEY_UID = "auth_uid"
        const val KEY_USERNAME = "auth_username"
        const val KEY_AVATAR_COLOR = "auth_avatar_color"
        const val KEY_BIO = "auth_bio"
        const val KEY_PHOTO_BASE64 = "auth_photo_base64"
        const val KEY_EMAIL = "auth_email"
        const val KEY_IS_ANONYMOUS = "auth_is_anonymous"
        const val MAX_USERNAME_LENGTH = 30
        const val MAX_EMAIL_LENGTH = 254
    }

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun restoreSession(): UserProfile? = withContext(Dispatchers.IO) {
        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuth(context)
        val fbUser = firebaseAuth?.currentUser
        val cached = readLocalCache()

        if (fbUser != null) {
            val idToken = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
            val remote = withTimeoutOrNull(4_500L) {
                fetchUserProfile(fbUser.uid, idToken)
            }

            val fallbackName = cached?.takeIf { it.uid == fbUser.uid }?.username
                ?.takeIf { it.isNotBlank() }
                ?: fbUser.displayName?.trim()?.take(MAX_USERNAME_LENGTH)?.takeIf { it.isNotBlank() }
                ?: fbUser.email?.substringBefore("@")?.take(MAX_USERNAME_LENGTH)?.takeIf { it.isNotBlank() }
                ?: "Usuário"

            val resolved = if (remote != null && remote.username.isNotBlank()) {
                remote.copy(
                    email = remote.email.ifBlank { fbUser.email.orEmpty() },
                    isAnonymous = fbUser.isAnonymous
                )
            } else if (cached != null && cached.uid == fbUser.uid && cached.username.isNotBlank()) {
                cached.copy(
                    email = cached.email.ifBlank { fbUser.email.orEmpty() },
                    isAnonymous = fbUser.isAnonymous
                )
            } else {
                UserProfile(
                    uid = fbUser.uid,
                    username = fallbackName,
                    avatarColor = NeonAvatarPalette.DEFAULT_COLOR,
                    bio = "",
                    photoBase64 = "",
                    email = fbUser.email.orEmpty(),
                    isAnonymous = fbUser.isAnonymous
                )
            }

            saveLocalCache(resolved)
            if (remote == null) {
                runCatching { writeUserProfile(resolved, idToken) }
            }
            return@withContext resolved
        }

        // If FirebaseAuth has no active user, do not auto-restore stale sessions
        null
    }

    suspend fun signUpWithEmail(
        username: String,
        avatarColor: String,
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanName = username.trim().take(MAX_USERNAME_LENGTH)
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanColor = avatarColor.takeIf { it in NeonAvatarPalette.colors }
            ?: NeonAvatarPalette.DEFAULT_COLOR

        if (cleanName.length < 2) {
            return@withContext Result.failure(
                IllegalArgumentException("Escolha um nome de usuário com pelo menos 2 caracteres.")
            )
        }
        if (cleanEmail.length > MAX_EMAIL_LENGTH || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return@withContext Result.failure(
                IllegalArgumentException("Informe um endereço de e-mail válido.")
            )
        }
        if (password.length < 6) {
            return@withContext Result.failure(
                IllegalArgumentException("A senha deve ter pelo menos 6 caracteres.")
            )
        }

        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuth(context)
            ?: return@withContext Result.failure(
                IllegalStateException("Serviço de autenticação indisponível no momento.")
            )

        runCatching {
            val authResult = suspendCancellableCoroutine { cont ->
                firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                    .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
            }
            val fbUser = authResult.user
                ?: throw IllegalStateException("Não foi possível concluir o cadastro.")

            runCatching {
                val updates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                fbUser.updateProfile(updates)
            }

            val profile = UserProfile(
                uid = fbUser.uid,
                username = cleanName,
                avatarColor = cleanColor,
                bio = "",
                photoBase64 = "",
                email = cleanEmail,
                isAnonymous = false
            )
            val idToken = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
            writeUserProfile(profile, idToken)
            saveLocalCache(profile)
            profile
        }
    }

    suspend fun signInWithEmail(
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.length > MAX_EMAIL_LENGTH || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return@withContext Result.failure(
                IllegalArgumentException("Informe um endereço de e-mail válido.")
            )
        }
        if (password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Digite sua senha."))
        }

        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuth(context)
            ?: return@withContext Result.failure(
                IllegalStateException("Serviço de autenticação indisponível no momento.")
            )

        runCatching {
            val authResult = suspendCancellableCoroutine { cont ->
                firebaseAuth.signInWithEmailAndPassword(cleanEmail, password)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                    .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
            }
            val fbUser = authResult.user
                ?: throw IllegalStateException("Não foi possível entrar na conta.")

            val idToken = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
            val remote = fetchUserProfile(fbUser.uid, idToken)
            val profile = if (remote != null && remote.username.isNotBlank()) {
                remote.copy(email = cleanEmail, isAnonymous = false)
            } else {
                val fallbackName = fbUser.displayName?.trim()?.take(MAX_USERNAME_LENGTH)?.takeIf { it.isNotBlank() }
                    ?: cleanEmail.substringBefore("@").take(MAX_USERNAME_LENGTH).ifBlank { "Usuário" }
                UserProfile(
                    uid = fbUser.uid,
                    username = fallbackName,
                    avatarColor = NeonAvatarPalette.DEFAULT_COLOR,
                    bio = "",
                    photoBase64 = "",
                    email = cleanEmail,
                    isAnonymous = false
                ).also { writeUserProfile(it, idToken) }
            }

            saveLocalCache(profile)
            profile
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (cleanEmail.length > MAX_EMAIL_LENGTH || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return@withContext Result.failure(
                IllegalArgumentException("Digite um e-mail válido para enviarmos o link de redefinição.")
            )
        }
        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuth(context)
            ?: return@withContext Result.failure(
                IllegalStateException("Serviço de autenticação indisponível no momento.")
            )
        runCatching {
            suspendCancellableCoroutine<Unit> { cont ->
                firebaseAuth.sendPasswordResetEmail(cleanEmail)
                    .addOnSuccessListener { if (cont.isActive) cont.resume(Unit) }
                    .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
            }
        }
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<UserProfile> {
        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuth(context)
            ?: return Result.failure(
                IllegalStateException("Serviço de autenticação indisponível no momento.")
            )

        val credentialManager = CredentialManager.create(activityContext)

        val idTokenCredential = try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(AppNetworkConfig.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(false)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val response = try {
                credentialManager.getCredential(activityContext, request)
            } catch (_: NoCredentialException) {
                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(
                    AppNetworkConfig.GOOGLE_WEB_CLIENT_ID
                ).build()
                val fallbackRequest = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()
                credentialManager.getCredential(activityContext, fallbackRequest)
            }
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleIdTokenCredential.createFrom(credential.data)
            } else {
                return Result.failure(IllegalStateException("Tipo de credencial Google não suportado."))
            }
        } catch (_: GetCredentialCancellationException) {
            return Result.failure(IllegalStateException("Login com Google cancelado."))
        } catch (e: Exception) {
            return Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Não foi possível conectar com sua conta Google."
                )
            )
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val firebaseCred = GoogleAuthProvider.getCredential(idTokenCredential.idToken, null)
                val authResult = suspendCancellableCoroutine { cont ->
                    firebaseAuth.signInWithCredential(firebaseCred)
                        .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                        .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
                }
                val fbUser = authResult.user
                    ?: throw IllegalStateException("Não foi possível autenticar com o Google.")

                val idToken = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
                val existing = fetchUserProfile(fbUser.uid, idToken)
                val profile = if (existing != null && existing.username.isNotBlank()) {
                    existing.copy(
                        email = existing.email.ifBlank { fbUser.email.orEmpty() },
                        isAnonymous = false
                    )
                } else {
                    val googleDisplayName = idTokenCredential.displayName
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: fbUser.displayName?.trim()?.takeIf { it.isNotBlank() }
                        ?: fbUser.email?.substringBefore("@")?.take(MAX_USERNAME_LENGTH)?.takeIf { it.isNotBlank() }
                        ?: "Usuário"
                    val initialProfile = UserProfile(
                        uid = fbUser.uid,
                        username = googleDisplayName.take(MAX_USERNAME_LENGTH),
                        avatarColor = NeonAvatarPalette.DEFAULT_COLOR,
                        bio = "",
                        photoBase64 = "",
                        email = fbUser.email.orEmpty(),
                        isAnonymous = false
                    )
                    writeUserProfile(initialProfile, idToken)
                    initialProfile
                }

                saveLocalCache(profile)
                profile
            }
        }
    }

    suspend fun signInAnonymously(
        username: String,
        avatarColor: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanName = username.trim().take(MAX_USERNAME_LENGTH)
        val cleanColor = avatarColor.takeIf { it in NeonAvatarPalette.colors }
            ?: NeonAvatarPalette.DEFAULT_COLOR

        if (cleanName.length < 2) {
            return@withContext Result.failure(
                IllegalArgumentException("Escolha um nome de usuário com pelo menos 2 caracteres.")
            )
        }

        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuth(context)
            ?: return@withContext Result.failure(
                IllegalStateException("Serviço de autenticação indisponível no momento.")
            )

        runCatching {
            val res = suspendCancellableCoroutine { cont ->
                firebaseAuth.signInAnonymously()
                    .addOnSuccessListener { if (cont.isActive) cont.resume(it) }
                    .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
            }
            val uid = res.user?.uid
                ?: throw IllegalStateException("Não foi possível iniciar sua sessão.")
            val profile = UserProfile(
                uid = uid,
                username = cleanName,
                avatarColor = cleanColor,
                bio = "",
                photoBase64 = "",
                email = "",
                isAnonymous = true
            )
            val idToken = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
            writeUserProfile(profile, idToken)
            saveLocalCache(profile)
            profile
        }
    }

    suspend fun updateProfile(
        current: UserProfile,
        newUsername: String,
        newBio: String,
        newAvatarColor: String,
        newPhotoBase64: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanName = newUsername.trim().take(MAX_USERNAME_LENGTH)
        if (cleanName.length < 2) {
            return@withContext Result.failure(
                IllegalArgumentException("O nome de usuário deve ter pelo menos 2 caracteres.")
            )
        }
        val cleanBio = newBio.trim().take(180)
        val cleanColor = newAvatarColor.takeIf { it in NeonAvatarPalette.colors }
            ?: current.avatarColor

        val updated = current.copy(
            username = cleanName,
            bio = cleanBio,
            avatarColor = cleanColor,
            photoBase64 = newPhotoBase64
        )

        runCatching {
            val idToken = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
            writeUserProfile(updated, idToken)
            saveLocalCache(updated)
            updated
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        runCatching { SyncWaveFirebaseBootstrap.getFirebaseAuth(context)?.signOut() }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
        prefs.edit().clear().apply()
    }

    private fun readLocalCache(): UserProfile? {
        val uid = prefs.getString(KEY_UID, null)?.trim().orEmpty()
        val username = prefs.getString(KEY_USERNAME, null)?.trim().orEmpty()
        if (uid.isBlank() || username.isBlank()) return null
        val color = prefs.getString(KEY_AVATAR_COLOR, NeonAvatarPalette.DEFAULT_COLOR)
            ?.takeIf { it.startsWith("#") }
            ?: NeonAvatarPalette.DEFAULT_COLOR
        return UserProfile(
            uid = uid,
            username = username,
            avatarColor = color,
            bio = prefs.getString(KEY_BIO, "").orEmpty(),
            photoBase64 = prefs.getString(KEY_PHOTO_BASE64, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            isAnonymous = prefs.getBoolean(KEY_IS_ANONYMOUS, false)
        )
    }

    private fun saveLocalCache(profile: UserProfile) {
        prefs.edit()
            .putString(KEY_UID, profile.uid)
            .putString(KEY_USERNAME, profile.username)
            .putString(KEY_AVATAR_COLOR, profile.avatarColor)
            .putString(KEY_BIO, profile.bio)
            .putString(KEY_PHOTO_BASE64, profile.photoBase64)
            .putString(KEY_EMAIL, profile.email)
            .putBoolean(KEY_IS_ANONYMOUS, profile.isAnonymous)
            .apply()
    }

    private suspend fun writeUserProfile(profile: UserProfile, idToken: String?) {
        val map = hashMapOf<String, Any>(
            "uid" to profile.uid,
            "username" to profile.username,
            "avatarColor" to profile.avatarColor,
            "bio" to profile.bio,
            "photoBase64" to profile.photoBase64,
            "email" to profile.email,
            "isAnonymous" to profile.isAnonymous,
            "updatedAtMs" to System.currentTimeMillis()
        )

        // Primary: write via authenticated Firebase Realtime Database SDK
        val db = SyncWaveFirebaseBootstrap.getRealtimeDatabase(context)
        if (db != null) {
            val sdkResult = withTimeoutOrNull(8_000L) {
                runCatching {
                    suspendCancellableCoroutine<Unit> { cont ->
                        db.getReference("users")
                            .child(AppNetworkConfig.sanitizeSegment(profile.uid))
                            .setValue(map)
                            .addOnSuccessListener { if (cont.isActive) cont.resume(Unit) }
                            .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
                    }
                }
            }
            if (sdkResult?.isSuccess == true) {
                return
            }
        }

        // Fallback: authenticated REST PUT to /users/{uid}.json?auth=<token>
        val payload = JSONObject().apply {
            put("uid", profile.uid)
            put("username", profile.username)
            put("avatarColor", profile.avatarColor)
            put("bio", profile.bio)
            put("photoBase64", profile.photoBase64)
            put("email", profile.email)
            put("isAnonymous", profile.isAnonymous)
            put("updatedAtMs", System.currentTimeMillis())
        }
        val url = SyncWaveFirebaseBootstrap.appendAuthToken(
            AppNetworkConfig.userProfileUrl(profile.uid),
            idToken
        )
        val req = Request.Builder()
            .url(url)
            .put(payload.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string()?.take(200).orEmpty()
                throw IllegalStateException(
                    errBody.ifBlank { "Erro HTTP ${resp.code} ao salvar perfil." }
                )
            }
        }
    }

    private suspend fun fetchUserProfile(uid: String, idToken: String?): UserProfile? {
        val db = SyncWaveFirebaseBootstrap.getRealtimeDatabase(context)
        if (db != null) {
            val snapshotProfile = withTimeoutOrNull(4_500L) {
                runCatching {
                    suspendCancellableCoroutine<UserProfile?> { cont ->
                        db.getReference("users")
                            .child(AppNetworkConfig.sanitizeSegment(uid))
                            .get()
                            .addOnSuccessListener { snap ->
                                if (!cont.isActive) return@addOnSuccessListener
                                val name = snap.child("username").getValue(String::class.java)?.trim().orEmpty()
                                if (name.isBlank()) {
                                    cont.resume(null)
                                    return@addOnSuccessListener
                                }
                                val color = snap.child("avatarColor").getValue(String::class.java)
                                    ?.takeIf { it.startsWith("#") }
                                    ?: NeonAvatarPalette.DEFAULT_COLOR
                                cont.resume(
                                    UserProfile(
                                        uid = uid,
                                        username = name,
                                        avatarColor = color,
                                        bio = snap.child("bio").getValue(String::class.java).orEmpty(),
                                        photoBase64 = snap.child("photoBase64").getValue(String::class.java).orEmpty(),
                                        email = snap.child("email").getValue(String::class.java).orEmpty(),
                                        isAnonymous = snap.child("isAnonymous").getValue(Boolean::class.java) ?: false
                                    )
                                )
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
                }.getOrNull()
            }
            if (snapshotProfile != null) return snapshotProfile
        }

        val url = SyncWaveFirebaseBootstrap.appendAuthToken(
            AppNetworkConfig.userProfileUrl(uid),
            idToken
        )
        val obj = fetchJson(url) ?: return null
        val name = obj.optString("username").trim()
        if (name.isBlank()) return null
        val color = obj.optString("avatarColor", NeonAvatarPalette.DEFAULT_COLOR)
            .takeIf { it.startsWith("#") }
            ?: NeonAvatarPalette.DEFAULT_COLOR
        return UserProfile(
            uid = uid,
            username = name,
            avatarColor = color,
            bio = obj.optString("bio"),
            photoBase64 = obj.optString("photoBase64"),
            email = obj.optString("email"),
            isAnonymous = obj.optBoolean("isAnonymous", false)
        )
    }

    private fun fetchJson(url: String): JSONObject? {
        return runCatching {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string()?.trim()
                if (body.isNullOrBlank() || body == "null") return null
                JSONObject(body)
            }
        }.getOrNull()
    }
}
