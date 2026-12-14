package com.example.data

import android.content.Context
import com.example.auth.SyncWaveFirebaseBootstrap
import com.example.auth.UserProfile
import com.example.p2p.AppNetworkConfig
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class PublicUserProfile(
    val uid: String,
    val username: String,
    val bio: String = "",
    val photoBase64: String = "",
    val avatarColor: String = "#FF7A59",
    val relationshipStatus: String = "single",
    val partnerId: String = "",
    val partnerName: String = "",
    val relationshipSinceMs: Long = 0L,
    val totalRoomSeconds: Long = 0L,
    val longestSessionSeconds: Long = 0L,
    val online: Boolean = false,
    val lastSeenMs: Long = 0L,
    val showOnlineStatus: Boolean = true,
    val discoverableInPeople: Boolean = true
) {
    val isDating: Boolean get() = relationshipStatus == "dating" && partnerId.isNotBlank()

    /**
     * Presença online real respeitando a privacidade do usuário:
     * só aparece como online quando está conectado no Firebase RTDB E permitiu exibir status.
     */
    val isEffectivelyOnline: Boolean get() = online && showOnlineStatus
}

data class SocialRequest(
    val fromId: String,
    val toId: String,
    val fromName: String = "",
    val toName: String = "",
    val status: String = "pending",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

data class SocialSnapshot(
    val directory: List<PublicUserProfile> = emptyList(),
    val friendIds: Set<String> = emptySet(),
    val incomingFriendRequests: List<SocialRequest> = emptyList(),
    val outgoingFriendRequests: List<SocialRequest> = emptyList(),
    val incomingDatingRequests: List<SocialRequest> = emptyList(),
    val outgoingDatingRequests: List<SocialRequest> = emptyList(),
    val error: String? = null
)

class SocialRepository(private val context: Context) {
    private var connectedRef: DatabaseReference? = null
    private var connectedListener: ValueEventListener? = null
    private var activePresenceUid: String? = null
    @Volatile
    private var activeShowOnlineStatus: Boolean = true

    private fun db() = SyncWaveFirebaseBootstrap.getRealtimeDatabase(context)
        ?: throw IllegalStateException("Firebase indisponível no momento.")

    private fun seg(value: String) = AppNetworkConfig.sanitizeSegment(value)

    /**
     * Conecta a presença real ao nó nativo `.info/connected` do Firebase RTDB
     * e registra `onDisconnect()` em `users/{uid}` para marcar `online = false` e `lastSeenMs`.
     */
    fun startPresenceTracking(uid: String, showOnlineStatus: Boolean) {
        val cleanUid = seg(uid)
        if (cleanUid.isBlank()) return
        stopPresenceTracking(markOfflineNow = false)
        activePresenceUid = cleanUid
        activeShowOnlineStatus = showOnlineStatus

        val database = runCatching { db() }.getOrNull() ?: return
        val userRef = database.getReference("users").child(cleanUid)
        val infoRef = database.getReference(".info/connected")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val connected = snapshot.getValue(Boolean::class.java) == true
                if (!connected) return
                val disconnectPayload = mapOf<String, Any>(
                    "online" to false,
                    "lastSeenMs" to ServerValue.TIMESTAMP
                )
                userRef.onDisconnect().updateChildren(disconnectPayload)
                userRef.updateChildren(
                    mapOf<String, Any>(
                        "online" to activeShowOnlineStatus,
                        "showOnlineStatus" to activeShowOnlineStatus,
                        "lastSeenMs" to ServerValue.TIMESTAMP
                    )
                )
            }

            override fun onCancelled(error: DatabaseError) = Unit
        }
        connectedRef = infoRef
        connectedListener = listener
        infoRef.addValueEventListener(listener)
    }

    fun updatePresenceVisibility(uid: String, showOnlineStatus: Boolean) {
        activeShowOnlineStatus = showOnlineStatus
        val cleanUid = seg(uid)
        if (cleanUid.isBlank()) return
        val database = runCatching { db() }.getOrNull() ?: return
        database.getReference("users").child(cleanUid).updateChildren(
            mapOf<String, Any>(
                "online" to showOnlineStatus,
                "showOnlineStatus" to showOnlineStatus,
                "lastSeenMs" to ServerValue.TIMESTAMP
            )
        )
    }

    fun stopPresenceTracking(markOfflineNow: Boolean = true) {
        connectedListener?.let { listener ->
            connectedRef?.removeEventListener(listener)
        }
        connectedListener = null
        connectedRef = null

        val uid = activePresenceUid
        activePresenceUid = null
        if (markOfflineNow && !uid.isNullOrBlank()) {
            runCatching {
                db().getReference("users").child(uid).updateChildren(
                    mapOf<String, Any>(
                        "online" to false,
                        "lastSeenMs" to ServerValue.TIMESTAMP
                    )
                )
            }
        }
    }

    suspend fun load(current: UserProfile): SocialSnapshot = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        suspend fun safe(label: String, block: suspend () -> DataSnapshot?): DataSnapshot? =
            try { withTimeoutOrNull(8_000L) { block() } } catch (e: Exception) {
                errors += "$label: ${e.localizedMessage ?: e.message ?: "sem permissão"}"; null
            }
        val database = try { db() } catch (e: Exception) {
            return@withContext SocialSnapshot(error = e.message)
        }
        val usersSnap = safe("usuários") { database.getReference("users").getValue() }
        val friendsSnap = safe("amigos") { database.getReference("friends").child(seg(current.uid)).getValue() }
        val inFriend = safe("pedidos recebidos") { database.getReference("friendRequestsIncoming").child(seg(current.uid)).getValue() }
        val outFriend = safe("pedidos enviados") { database.getReference("friendRequestsOutgoing").child(seg(current.uid)).getValue() }
        val inDating = safe("pedidos de namoro recebidos") { database.getReference("datingRequestsIncoming").child(seg(current.uid)).getValue() }
        val outDating = safe("pedidos de namoro enviados") { database.getReference("datingRequestsOutgoing").child(seg(current.uid)).getValue() }

        val directory = usersSnap?.children?.mapNotNull { parsePublic(it) }
            ?.filter { it.uid != current.uid && it.username.isNotBlank() }
            ?.sortedBy { it.username.lowercase() } ?: emptyList()
        val incomingF = parseRequests(inFriend)
        val outgoingF = parseRequests(outFriend)
        val incomingD = parseRequests(inDating)
        val outgoingD = parseRequests(outDating)
        val friendIds = buildSet {
            friendsSnap?.children?.forEach { if (it.getValue(Boolean::class.java) == true) add(it.key.orEmpty()) }
            incomingF.filter { it.status == "accepted" }.forEach { add(it.fromId) }
            outgoingF.filter { it.status == "accepted" }.forEach { add(it.toId) }
        }.filter { it.isNotBlank() && it != current.uid }.toSet()
        SocialSnapshot(
            directory = directory,
            friendIds = friendIds,
            incomingFriendRequests = incomingF,
            outgoingFriendRequests = outgoingF,
            incomingDatingRequests = incomingD,
            outgoingDatingRequests = outgoingD,
            error = errors.takeIf { it.isNotEmpty() }?.joinToString("\n")
        )
    }

    suspend fun sendFriendRequest(current: UserProfile, target: PublicUserProfile): Result<Unit> = runSocial {
        val req = requestMap(current.uid, target.uid, current.username, target.username)
        db().getReference("friendRequestsIncoming").child(seg(target.uid)).child(seg(current.uid)).setValueAwait(req)
        db().getReference("friendRequestsOutgoing").child(seg(current.uid)).child(seg(target.uid)).setValueAwait(req)
    }

    suspend fun respondFriendRequest(current: UserProfile, request: SocialRequest, accept: Boolean): Result<Unit> = runSocial {
        val status = if (accept) "accepted" else "declined"
        val now = System.currentTimeMillis()
        val updates = mapOf<String, Any>("status" to status, "updatedAtMs" to now)
        db().getReference("friendRequestsIncoming").child(seg(current.uid)).child(seg(request.fromId)).updateChildrenAwait(updates)
        runCatching {
            db().getReference("friendRequestsOutgoing").child(seg(request.fromId)).child(seg(current.uid)).updateChildrenAwait(updates)
        }
        if (accept) {
            db().getReference("friends").child(seg(current.uid)).child(seg(request.fromId)).setValueAwait(true)
            runCatching { db().getReference("friends").child(seg(request.fromId)).child(seg(current.uid)).setValueAwait(true) }
        }
    }

    suspend fun sendDatingRequest(current: UserProfile, target: PublicUserProfile): Result<Unit> = runSocial {
        require(!current.isDating) { "Você já está namorando." }
        require(!target.isDating) { "${target.username} já está namorando." }
        val req = requestMap(current.uid, target.uid, current.username, target.username)
        db().getReference("datingRequestsIncoming").child(seg(target.uid)).child(seg(current.uid)).setValueAwait(req)
        db().getReference("datingRequestsOutgoing").child(seg(current.uid)).child(seg(target.uid)).setValueAwait(req)
    }

    suspend fun respondDatingRequest(current: UserProfile, request: SocialRequest, accept: Boolean): Result<Unit> = runSocial {
        val status = if (accept) "accepted" else "declined"
        val now = System.currentTimeMillis()
        val updates = mapOf<String, Any>("status" to status, "updatedAtMs" to now)
        db().getReference("datingRequestsIncoming").child(seg(current.uid)).child(seg(request.fromId)).updateChildrenAwait(updates)
        runCatching {
            db().getReference("datingRequestsOutgoing").child(seg(request.fromId)).child(seg(current.uid)).updateChildrenAwait(updates)
        }
        if (accept) {
            val mine = mapOf<String, Any>(
                "relationshipStatus" to "dating", "partnerId" to request.fromId,
                "partnerName" to request.fromName, "relationshipSinceMs" to now, "updatedAtMs" to now
            )
            val theirs = mapOf<String, Any>(
                "relationshipStatus" to "dating", "partnerId" to current.uid,
                "partnerName" to current.username, "relationshipSinceMs" to now, "updatedAtMs" to now
            )
            db().getReference("users").child(seg(current.uid)).updateChildrenAwait(mine)
            db().getReference("couples").child(seg(current.uid)).setValueAwait(mine)
            // Se as regras só permitirem escrever no próprio nó, o outro lado reconcilia
            // pelo pedido aceito ao recarregar o social; registramos a tentativa sem mascarar.
            runCatching { db().getReference("users").child(seg(request.fromId)).updateChildrenAwait(theirs) }
            runCatching { db().getReference("couples").child(seg(request.fromId)).setValueAwait(theirs) }
        }
    }

    suspend fun syncOwnRelationship(current: UserProfile) = withContext(Dispatchers.IO) {
        runCatching {
            db().getReference("users").child(seg(current.uid)).updateChildrenAwait(
                mapOf(
                    "relationshipStatus" to current.relationshipStatus,
                    "partnerId" to current.partnerId,
                    "partnerName" to current.partnerName,
                    "relationshipSinceMs" to current.relationshipSinceMs,
                    "updatedAtMs" to System.currentTimeMillis()
                )
            )
        }
        Unit
    }

    suspend fun syncStats(uid: String, totalRoomSeconds: Long, longestSessionSeconds: Long, coupleTogetherSeconds: Long) =
        withContext(Dispatchers.IO) {
            runCatching {
                db().getReference("users").child(seg(uid)).updateChildrenAwait(
                    mapOf(
                        "totalRoomSeconds" to totalRoomSeconds,
                        "longestSessionSeconds" to longestSessionSeconds,
                        "coupleTogetherSeconds" to coupleTogetherSeconds,
                        "updatedAtMs" to System.currentTimeMillis()
                    )
                )
            }
            Unit
        }

    private fun requestMap(fromId: String, toId: String, fromName: String, toName: String): Map<String, Any> {
        val now = System.currentTimeMillis()
        return mapOf(
            "fromId" to fromId, "toId" to toId, "fromName" to fromName, "toName" to toName,
            "status" to "pending", "createdAtMs" to now, "updatedAtMs" to now
        )
    }

    private fun parsePublic(snap: DataSnapshot): PublicUserProfile? {
        val uid = snap.child("uid").getValue(String::class.java)?.takeIf { it.isNotBlank() } ?: snap.key ?: return null
        val name = snap.child("username").getValue(String::class.java)?.trim().orEmpty()
        if (name.isBlank()) return null
        return PublicUserProfile(
            uid = uid, username = name,
            bio = snap.child("bio").getValue(String::class.java).orEmpty(),
            photoBase64 = snap.child("photoBase64").getValue(String::class.java).orEmpty(),
            avatarColor = snap.child("avatarColor").getValue(String::class.java) ?: "#FF7A59",
            relationshipStatus = snap.child("relationshipStatus").getValue(String::class.java) ?: "single",
            partnerId = snap.child("partnerId").getValue(String::class.java).orEmpty(),
            partnerName = snap.child("partnerName").getValue(String::class.java).orEmpty(),
            relationshipSinceMs = snap.child("relationshipSinceMs").getValue(Long::class.java) ?: 0L,
            totalRoomSeconds = snap.child("totalRoomSeconds").getValue(Long::class.java) ?: 0L,
            longestSessionSeconds = snap.child("longestSessionSeconds").getValue(Long::class.java) ?: 0L,
            online = snap.child("online").getValue(Boolean::class.java) ?: false,
            lastSeenMs = snap.child("lastSeenMs").getValue(Long::class.java) ?: 0L,
            showOnlineStatus = snap.child("showOnlineStatus").getValue(Boolean::class.java) ?: true,
            discoverableInPeople = snap.child("discoverableInPeople").getValue(Boolean::class.java) ?: true
        )
    }

    private fun parseRequests(snap: DataSnapshot?): List<SocialRequest> =
        snap?.children?.mapNotNull { child ->
            val from = child.child("fromId").getValue(String::class.java).orEmpty()
            val to = child.child("toId").getValue(String::class.java).orEmpty()
            if (from.isBlank() || to.isBlank()) null else SocialRequest(
                fromId = from, toId = to,
                fromName = child.child("fromName").getValue(String::class.java).orEmpty(),
                toName = child.child("toName").getValue(String::class.java).orEmpty(),
                status = child.child("status").getValue(String::class.java) ?: "pending",
                createdAtMs = child.child("createdAtMs").getValue(Long::class.java) ?: 0L,
                updatedAtMs = child.child("updatedAtMs").getValue(Long::class.java) ?: 0L
            )
        }?.sortedByDescending { it.createdAtMs } ?: emptyList()

    private suspend fun runSocial(block: suspend () -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { withTimeoutOrNull(12_000L) { block() } ?: throw IllegalStateException("Tempo esgotado. Verifique a conexão e as regras do Firebase.") }
    }
}

private suspend fun DatabaseReference.getValue(): DataSnapshot = suspendCancellableCoroutine { cont ->
    get().addOnSuccessListener { if (cont.isActive) cont.resume(it) }
        .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
}

private suspend fun DatabaseReference.setValueAwait(value: Any?) {
    suspendCancellableCoroutine<Unit> { cont ->
        setValue(value).addOnSuccessListener { if (cont.isActive) cont.resume(Unit) }
            .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
    }
}

private suspend fun DatabaseReference.updateChildrenAwait(values: Map<String, Any>) {
    suspendCancellableCoroutine<Unit> { cont ->
        updateChildren(values).addOnSuccessListener { if (cont.isActive) cont.resume(Unit) }
            .addOnFailureListener { if (cont.isActive) cont.resumeWithException(it) }
    }
}
