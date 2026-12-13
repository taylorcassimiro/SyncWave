package com.example.auth

import android.content.Context
import android.util.Base64
import android.util.Patterns
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.p2p.AppNetworkConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val Context.authDataStore by preferencesDataStore(name = "syncwave_auth_prefs")

data class UserProfile(
    val uid: String,
    val username: String,
    val avatarColor: String,
    val email: String = "",
    val isAnonymous: Boolean = false
)

object NeonAvatarPalette {
    val colors: List<String> = listOf(
        "#00E5FF", // Ciano Neon
        "#00E676", // Esmeralda
        "#FF2E93", // Magenta
        "#B388FF", // Violeta
        "#FFB300", // Âmbar
        "#FF5252", // Coral
        "#C6FF00", // Lima
        "#448AFF"  // Azul Elétrico
    )

    const val DEFAULT_COLOR = "#00E5FF"
}

/**
 * Manages persistent user authentication and profile synchronization at Firebase RTDB `users/{uid}`.
 * Uses Firebase Auth natively when google-services.json is configured, and seamlessly falls back to
 * salted PBKDF2-HMAC-SHA256 account records on Firebase RTDB + DataStore persistence so users stay
 * logged in across app restarts with a single stable UID.
 */
class SyncWaveAuthManager(private val context: Context) {

    private object PrefKeys {
        val UID = stringPreferencesKey("auth_uid")
        val USERNAME = stringPreferencesKey("auth_username")
        val AVATAR_COLOR = stringPreferencesKey("auth_avatar_color")
        val EMAIL = stringPreferencesKey("auth_email")
        val IS_ANONYMOUS = booleanPreferencesKey("auth_is_anonymous")
    }

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val secureRandom = SecureRandom()

    suspend fun restoreSession(): UserProfile? = withContext(Dispatchers.IO) {
        val prefs = context.authDataStore.data.first()
        val storedUid = prefs[PrefKeys.UID]?.trim().orEmpty()
        val storedName = prefs[PrefKeys.USERNAME]?.trim().orEmpty()
        val storedColor = prefs[PrefKeys.AVATAR_COLOR]?.takeIf { it.startsWith("#") }
            ?: NeonAvatarPalette.DEFAULT_COLOR
        val storedEmail = prefs[PrefKeys.EMAIL].orEmpty()
        val storedAnon = prefs[PrefKeys.IS_ANONYMOUS] ?: false

        if (storedUid.isNotBlank() && storedName.isNotBlank()) {
            val remote = fetchUserProfile(storedUid)
            val resolved = if (remote != null && remote.username.isNotBlank()) {
                remote.copy(
                    email = remote.email.ifBlank { storedEmail },
                    isAnonymous = storedAnon
                )
            } else {
                UserProfile(
                    uid = storedUid,
                    username = storedName,
                    avatarColor = storedColor,
                    email = storedEmail,
                    isAnonymous = storedAnon
                )
            }
            saveLocalSession(resolved)
            return@withContext resolved
        }

        // Also check native FirebaseAuth currentUser if present
        val fbUser = SyncWaveFirebaseBootstrap.getFirebaseAuthIfAvailable(context)?.currentUser
        if (fbUser != null) {
            val remote = fetchUserProfile(fbUser.uid)
            if (remote != null && remote.username.isNotBlank()) {
                saveLocalSession(remote)
                return@withContext remote
            }
        }
        null
    }

    suspend fun signUpWithEmail(
        username: String,
        avatarColor: String,
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanName = username.trim()
        val cleanEmail = email.trim().lowercase(Locale.US)
        val cleanColor = avatarColor.takeIf { it in NeonAvatarPalette.colors }
            ?: NeonAvatarPalette.DEFAULT_COLOR

        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Escolha um nome de usuário com pelo menos 2 caracteres."))
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return@withContext Result.failure(IllegalArgumentException("Informe um endereço de e-mail válido."))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("A senha deve ter pelo menos 6 caracteres."))
        }

        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuthIfAvailable(context)
        if (firebaseAuth != null) {
            return@withContext runCatching {
                val authResult = suspendCancellableCoroutine { cont ->
                    firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password)
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resumeWithException(it) }
                }
                val uid = authResult.user?.uid
                    ?: throw IllegalStateException("Não foi possível criar a conta.")
                val profile = UserProfile(
                    uid = uid,
                    username = cleanName,
                    avatarColor = cleanColor,
                    email = cleanEmail,
                    isAnonymous = false
                )
                writeUserProfile(profile)
                saveLocalSession(profile)
                profile
            }
        }

        // Direct RTDB persistent account with salted PBKDF2-HMAC-SHA256 password hash
        runCatching {
            val emailHash = sha256Hex(cleanEmail)
            val existingAccount = fetchJson(AppNetworkConfig.userAccountUrl(emailHash))
            if (existingAccount != null && existingAccount.optString("uid").isNotBlank()) {
                throw IllegalArgumentException("Este e-mail já está cadastrado. Use a aba Entrar.")
            }

            val uid = "u_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
            val hash = pbkdf2Hash(password, salt)

            val accountJson = JSONObject().apply {
                put("uid", uid)
                put("email", cleanEmail)
                put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                put("passwordHash", Base64.encodeToString(hash, Base64.NO_WRAP))
                put("createdAtMs", System.currentTimeMillis())
            }
            putJsonOrThrow(AppNetworkConfig.userAccountUrl(emailHash), accountJson)

            val profile = UserProfile(
                uid = uid,
                username = cleanName,
                avatarColor = cleanColor,
                email = cleanEmail,
                isAnonymous = false
            )
            writeUserProfile(profile)
            saveLocalSession(profile)
            profile
        }
    }

    suspend fun signInWithEmail(
        email: String,
        password: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase(Locale.US)
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return@withContext Result.failure(IllegalArgumentException("Informe um endereço de e-mail válido."))
        }
        if (password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Digite sua senha."))
        }

        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuthIfAvailable(context)
        if (firebaseAuth != null) {
            return@withContext runCatching {
                val authResult = suspendCancellableCoroutine { cont ->
                    firebaseAuth.signInWithEmailAndPassword(cleanEmail, password)
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resumeWithException(it) }
                }
                val uid = authResult.user?.uid
                    ?: throw IllegalStateException("Não foi possível entrar na conta.")
                val remote = fetchUserProfile(uid)
                val profile = remote?.copy(email = cleanEmail, isAnonymous = false) ?: UserProfile(
                    uid = uid,
                    username = cleanEmail.substringBefore("@").take(20).ifBlank { "Usuário" },
                    avatarColor = NeonAvatarPalette.DEFAULT_COLOR,
                    email = cleanEmail,
                    isAnonymous = false
                )
                if (remote == null) writeUserProfile(profile)
                saveLocalSession(profile)
                profile
            }
        }

        runCatching {
            val emailHash = sha256Hex(cleanEmail)
            val account = fetchJson(AppNetworkConfig.userAccountUrl(emailHash))
                ?: throw IllegalArgumentException("Conta não encontrada. Crie uma conta primeiro.")

            val uid = account.optString("uid")
            val saltB64 = account.optString("salt")
            val expectedHashB64 = account.optString("passwordHash")
            if (uid.isBlank() || saltB64.isBlank() || expectedHashB64.isBlank()) {
                throw IllegalArgumentException("Credenciais inválidas.")
            }

            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(expectedHashB64, Base64.NO_WRAP)
            val actualHash = pbkdf2Hash(password, salt)
            if (!MessageDigest.isEqual(actualHash, expectedHash)) {
                throw IllegalArgumentException("E-mail ou senha incorretos.")
            }

            val remote = fetchUserProfile(uid)
            val profile = remote?.copy(email = cleanEmail, isAnonymous = false) ?: UserProfile(
                uid = uid,
                username = cleanEmail.substringBefore("@").take(20).ifBlank { "Usuário" },
                avatarColor = NeonAvatarPalette.DEFAULT_COLOR,
                email = cleanEmail,
                isAnonymous = false
            )
            saveLocalSession(profile)
            profile
        }
    }

    suspend fun signInAnonymously(
        username: String,
        avatarColor: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanName = username.trim()
        val cleanColor = avatarColor.takeIf { it in NeonAvatarPalette.colors }
            ?: NeonAvatarPalette.DEFAULT_COLOR

        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("Escolha um nome de usuário com pelo menos 2 caracteres."))
        }

        val firebaseAuth = SyncWaveFirebaseBootstrap.getFirebaseAuthIfAvailable(context)
        val uid = if (firebaseAuth != null) {
            runCatching {
                val res = suspendCancellableCoroutine { cont ->
                    firebaseAuth.signInAnonymously()
                        .addOnSuccessListener { cont.resume(it) }
                        .addOnFailureListener { cont.resumeWithException(it) }
                }
                res.user?.uid
            }.getOrNull()
        } else {
            null
        } ?: "u_${UUID.randomUUID().toString().replace("-", "").take(20)}"

        runCatching {
            val profile = UserProfile(
                uid = uid,
                username = cleanName,
                avatarColor = cleanColor,
                email = "",
                isAnonymous = true
            )
            runCatching { writeUserProfile(profile) }
            saveLocalSession(profile)
            profile
        }
    }

    suspend fun updateProfile(
        current: UserProfile,
        newUsername: String,
        newAvatarColor: String
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val cleanName = newUsername.trim()
        if (cleanName.length < 2) {
            return@withContext Result.failure(IllegalArgumentException("O nome deve ter pelo menos 2 caracteres."))
        }
        val cleanColor = newAvatarColor.takeIf { it in NeonAvatarPalette.colors }
            ?: current.avatarColor
        val updated = current.copy(username = cleanName, avatarColor = cleanColor)
        runCatching { writeUserProfile(updated) }
        saveLocalSession(updated)
        Result.success(updated)
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        runCatching { SyncWaveFirebaseBootstrap.getFirebaseAuthIfAvailable(context)?.signOut() }
        context.authDataStore.edit { it.clear() }
    }

    private suspend fun saveLocalSession(profile: UserProfile) {
        context.authDataStore.edit { prefs ->
            prefs[PrefKeys.UID] = profile.uid
            prefs[PrefKeys.USERNAME] = profile.username
            prefs[PrefKeys.AVATAR_COLOR] = profile.avatarColor
            prefs[PrefKeys.EMAIL] = profile.email
            prefs[PrefKeys.IS_ANONYMOUS] = profile.isAnonymous
        }
    }

    private fun writeUserProfile(profile: UserProfile) {
        val payload = JSONObject().apply {
            put("uid", profile.uid)
            put("username", profile.username)
            put("avatarColor", profile.avatarColor)
            if (profile.email.isNotBlank()) put("email", profile.email)
            put("isAnonymous", profile.isAnonymous)
            put("updatedAtMs", System.currentTimeMillis())
        }
        putJsonOrThrow(AppNetworkConfig.userProfileUrl(profile.uid), payload)
    }

    private fun fetchUserProfile(uid: String): UserProfile? {
        val obj = fetchJson(AppNetworkConfig.userProfileUrl(uid)) ?: return null
        val name = obj.optString("username").trim()
        if (name.isBlank()) return null
        val color = obj.optString("avatarColor", NeonAvatarPalette.DEFAULT_COLOR)
            .takeIf { it.startsWith("#") }
            ?: NeonAvatarPalette.DEFAULT_COLOR
        return UserProfile(
            uid = uid,
            username = name,
            avatarColor = color,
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

    private fun putJsonOrThrow(url: String, json: JSONObject) {
        val req = Request.Builder()
            .url(url)
            .put(json.toString().toRequestBody(jsonMediaType))
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Erro de conexão ao salvar sua conta. Tente novamente.")
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun pbkdf2Hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 100_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}
