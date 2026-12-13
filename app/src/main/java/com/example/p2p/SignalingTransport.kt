package com.example.p2p

import android.content.Context
import com.example.auth.SyncWaveFirebaseBootstrap
import com.example.data.BannedUser
import com.example.data.MediaSourceType
import com.example.data.ParticipantPermissionOverrides
import com.example.data.ParticipantRole
import com.example.data.PrivateChatMessage
import com.example.data.PublicRoomSummary
import com.example.data.RoomChatMessage
import com.example.data.RoomMediaSource
import com.example.data.RoomParticipant
import com.example.data.RoomPermissions
import com.example.data.RoomState
import com.google.firebase.database.DatabaseReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Collections
import java.util.concurrent.TimeUnit

data class SignalingMessage(
    val type: String, // "JOIN", "OFFER", "ANSWER", "ICE", "LEAVE"
    val roomCode: String,
    val fromPeerId: String,
    val fromPeerName: String,
    val toPeerId: String? = null,
    val sdp: String? = null,
    val iceCandidate: String? = null,
    val iceSdpMid: String? = null,
    val iceSdpMLineIndex: Int? = null,
    val timestampMs: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("type", type)
        put("roomCode", roomCode)
        put("fromPeerId", fromPeerId)
        put("fromPeerName", fromPeerName)
        if (toPeerId != null) put("toPeerId", toPeerId)
        if (sdp != null) put("sdp", sdp)
        if (iceCandidate != null) put("iceCandidate", iceCandidate)
        if (iceSdpMid != null) put("iceSdpMid", iceSdpMid)
        if (iceSdpMLineIndex != null) put("iceSdpMLineIndex", iceSdpMLineIndex)
        put("timestampMs", timestampMs)
    }

    companion object {
        fun fromJson(obj: JSONObject): SignalingMessage? {
            return runCatching {
                val type = obj.optString("type")
                val roomCode = obj.optString("roomCode")
                val fromPeerId = obj.optString("fromPeerId")
                if (type.isBlank() || fromPeerId.isBlank()) return null
                SignalingMessage(
                    type = type,
                    roomCode = roomCode,
                    fromPeerId = fromPeerId,
                    fromPeerName = obj.optString("fromPeerName", "Participante"),
                    toPeerId = obj.optString("toPeerId").takeIf { it.isNotBlank() && it != "null" },
                    sdp = obj.optString("sdp").takeIf { it.isNotBlank() && it != "null" },
                    iceCandidate = obj.optString("iceCandidate").takeIf { it.isNotBlank() && it != "null" },
                    iceSdpMid = obj.optString("iceSdpMid").takeIf { it.isNotBlank() && it != "null" },
                    iceSdpMLineIndex = if (obj.has("iceSdpMLineIndex") && !obj.isNull("iceSdpMLineIndex")) {
                        obj.optInt("iceSdpMLineIndex")
                    } else {
                        null
                    },
                    timestampMs = obj.optLong("timestampMs", System.currentTimeMillis())
                )
            }.getOrNull()
        }
    }
}

data class RemoteRoomDocument(
    val roomName: String = "",
    val isPublic: Boolean = false,
    val hostId: String = "",
    val permissions: RoomPermissions = RoomPermissions(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L,
    val mediaSource: RoomMediaSource? = null,
    val participants: List<RoomParticipant> = emptyList(),
    val bannedUsers: List<BannedUser> = emptyList()
)

enum class SignalingConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

interface SignalingTransport {
    val connectionState: StateFlow<SignalingConnectionState>
    val incomingMessages: SharedFlow<SignalingMessage>

    fun connect(roomCode: String, localPeerId: String)
    fun send(message: SignalingMessage)
    fun disconnect()
}

/**
 * Unified Firebase Realtime Database client using:
 * - OkHttp REST + SSE on /rooms/{roomCode}.json and /publicRooms.json for instant room state,
 *   granular permissions, chat, 1-on-1 private chats, public rooms discovery, and signaling.
 * - Firebase Realtime Database SDK `onDisconnect().removeValue()` for rooms/{roomCode}/participants/{uid}
 *   and publicRooms/{roomCode} so ghost duplicates never remain when a user closes the app.
 */
class FirebaseRtdbRoomClient(private val context: Context) : SignalingTransport {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val sseClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val restClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val seenSignalKeys = Collections.synchronizedSet(mutableSetOf<String>())
    private val seenMessageIds = Collections.synchronizedSet(mutableSetOf<String>())
    private val treeLock = Any()
    private val publicRoomsLock = Any()

    private var cachedRoomTree = JSONObject()
    private var cachedPublicRoomsTree = JSONObject()
    private var streamJob: Job? = null
    private var publicRoomsJob: Job? = null
    private var activeRoomId: String = ""
    private var activePeerId: String = ""
    private var connectedAtMs: Long = 0L
    private var messageCutoffAtMs: Long = 0L

    private var activeParticipantPresenceRef: DatabaseReference? = null
    private var activePublicRoomPresenceRef: DatabaseReference? = null

    private val _connectionState = MutableStateFlow(SignalingConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<SignalingConnectionState> = _connectionState.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<SignalingMessage>(extraBufferCapacity = 128)
    override val incomingMessages: SharedFlow<SignalingMessage> = _incomingMessages.asSharedFlow()

    private val _remoteRoomUpdates = MutableSharedFlow<RemoteRoomDocument>(extraBufferCapacity = 64)
    val remoteRoomUpdates: SharedFlow<RemoteRoomDocument> = _remoteRoomUpdates.asSharedFlow()

    private val _incomingChatMessages = MutableSharedFlow<RoomChatMessage>(extraBufferCapacity = 64)
    val incomingChatMessages: SharedFlow<RoomChatMessage> = _incomingChatMessages.asSharedFlow()

    private val _sessionChatMessages = MutableStateFlow<List<RoomChatMessage>>(emptyList())
    val sessionChatMessages: StateFlow<List<RoomChatMessage>> = _sessionChatMessages.asStateFlow()

    private val _privateChatThreads = MutableStateFlow<Map<String, List<PrivateChatMessage>>>(emptyMap())
    val privateChatThreads: StateFlow<Map<String, List<PrivateChatMessage>>> = _privateChatThreads.asStateFlow()

    private val _publicRooms = MutableStateFlow<List<PublicRoomSummary>>(emptyList())
    val publicRooms: StateFlow<List<PublicRoomSummary>> = _publicRooms.asStateFlow()

    // ---- Real-Time Public Rooms Observer (/publicRooms.json) ----

    fun startObservingPublicRooms() {
        if (publicRoomsJob?.isActive == true) return
        val baseUrl = AppNetworkConfig.publicRoomsUrl()
        publicRoomsJob = scope.launch {
            while (isActive) {
                try {
                    val token = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
                    val url = SyncWaveFirebaseBootstrap.appendAuthToken(baseUrl, token)
                    val req = Request.Builder()
                        .url(url)
                        .header("Accept", "text/event-stream")
                        .build()
                    sseClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            delay(3_000L)
                            return@use
                        }
                        val body = resp.body ?: return@use
                        val reader = BufferedReader(InputStreamReader(body.byteStream()))
                        var currentEvent = ""
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            when {
                                line.startsWith("event:") -> {
                                    currentEvent = line.substringAfter("event:").trim()
                                }
                                line.startsWith("data:") -> {
                                    val payload = line.substringAfter("data:").trim()
                                    if (payload.isNotEmpty() && payload != "null" &&
                                        (currentEvent == "put" || currentEvent == "patch")
                                    ) {
                                        handlePublicRoomsSsePayload(currentEvent, payload)
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    if (isActive) delay(2_500L)
                }
            }
        }
    }

    fun stopObservingPublicRooms() {
        publicRoomsJob?.cancel()
        publicRoomsJob = null
    }

    private fun handlePublicRoomsSsePayload(eventType: String, payload: String) {
        runCatching {
            val envelope = JSONObject(payload)
            val path = envelope.optString("path", "/")
            val data = envelope.opt("data")
            val parsedList = mutableListOf<PublicRoomSummary>()
            synchronized(publicRoomsLock) {
                if (path == "/" || path.isBlank()) {
                    if (eventType == "put") {
                        cachedPublicRoomsTree = (data as? JSONObject) ?: JSONObject()
                    } else if (eventType == "patch" && data is JSONObject) {
                        mergeJsonObject(cachedPublicRoomsTree, data)
                    }
                } else {
                    applyPathUpdateToTree(cachedPublicRoomsTree, eventType, path, data)
                }

                val keys = cachedPublicRoomsTree.keys()
                while (keys.hasNext()) {
                    val code = keys.next()
                    val obj = cachedPublicRoomsTree.optJSONObject(code) ?: continue
                    val roomCode = obj.optString("roomCode", code).filter { it.isDigit() }
                    if (roomCode.length != 6) continue
                    val count = obj.optInt("participantCount", 1)
                    if (count <= 0) continue
                    parsedList += PublicRoomSummary(
                        roomCode = roomCode,
                        roomName = obj.optString("roomName").ifBlank { "Sala #$roomCode" },
                        hostId = obj.optString("hostId"),
                        hostName = obj.optString("hostName", "Anfitrião"),
                        participantCount = count,
                        createdAtMs = obj.optLong("createdAtMs", 0L)
                    )
                }
            }
            _publicRooms.value = parsedList.sortedByDescending { it.createdAtMs }
        }
    }

    fun publishPublicRoom(summary: PublicRoomSummary, attachHostOnDisconnect: Boolean) {
        val json = JSONObject().apply {
            put("roomCode", summary.roomCode)
            put("roomName", summary.roomName)
            put("hostId", summary.hostId)
            put("hostName", summary.hostName)
            put("participantCount", summary.participantCount.coerceAtLeast(1))
            put("createdAtMs", summary.createdAtMs)
        }
        putJson(AppNetworkConfig.publicRoomUrl(summary.roomCode), json)

        if (attachHostOnDisconnect) {
            runCatching {
                val db = SyncWaveFirebaseBootstrap.getRealtimeDatabase(context) ?: return@runCatching
                val ref = db.getReference("publicRooms").child(AppNetworkConfig.sanitizeSegment(summary.roomCode))
                activePublicRoomPresenceRef = ref
                ref.onDisconnect().removeValue()
            }
        }
    }

    fun updatePublicRoomParticipantCount(roomCode: String, count: Int) {
        val cleanCode = AppNetworkConfig.sanitizeSegment(roomCode)
        if (cleanCode.length != 6) return
        if (count <= 0) {
            deleteUrl(AppNetworkConfig.publicRoomUrl(cleanCode))
        } else {
            val patch = JSONObject().put("participantCount", count)
            patchJson(AppNetworkConfig.publicRoomUrl(cleanCode), patch)
        }
    }

    fun removePublicRoom(roomCode: String) {
        runCatching { activePublicRoomPresenceRef?.onDisconnect()?.cancel() }
        activePublicRoomPresenceRef = null
        deleteUrl(AppNetworkConfig.publicRoomUrl(roomCode))
    }

    // ---- Room SSE Stream (/rooms/{roomCode}.json) ----

    override fun connect(roomCode: String, localPeerId: String) {
        if (activeRoomId == roomCode && activePeerId == localPeerId && streamJob?.isActive == true) {
            return
        }
        disconnect()

        activeRoomId = roomCode
        activePeerId = localPeerId
        val now = System.currentTimeMillis()
        connectedAtMs = now - 15_000L
        messageCutoffAtMs = now - 10_000L
        seenSignalKeys.clear()
        seenMessageIds.clear()
        synchronized(treeLock) {
            cachedRoomTree = JSONObject()
        }
        _sessionChatMessages.value = emptyList()
        _privateChatThreads.value = emptyMap()
        _connectionState.value = SignalingConnectionState.CONNECTING

        val baseSseUrl = AppNetworkConfig.roomRootUrl(roomCode)
        streamJob = scope.launch {
            while (isActive) {
                try {
                    val token = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
                    val sseUrl = SyncWaveFirebaseBootstrap.appendAuthToken(baseSseUrl, token)
                    val request = Request.Builder()
                        .url(sseUrl)
                        .header("Accept", "text/event-stream")
                        .build()

                    sseClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            _connectionState.value = SignalingConnectionState.ERROR
                            delay(2_500L)
                            return@use
                        }

                        _connectionState.value = SignalingConnectionState.CONNECTED
                        val body = response.body ?: return@use
                        val reader = BufferedReader(InputStreamReader(body.byteStream()))

                        var currentEvent = ""
                        while (isActive) {
                            val line = reader.readLine() ?: break
                            when {
                                line.startsWith("event:") -> {
                                    currentEvent = line.substringAfter("event:").trim()
                                }
                                line.startsWith("data:") -> {
                                    val payload = line.substringAfter("data:").trim()
                                    if (payload.isNotEmpty() && payload != "null" &&
                                        (currentEvent == "put" || currentEvent == "patch")
                                    ) {
                                        handleSsePayload(currentEvent, payload)
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    if (isActive) {
                        _connectionState.value = SignalingConnectionState.CONNECTING
                        delay(2_000L)
                    }
                }
            }
        }
    }

    override fun send(message: SignalingMessage) {
        val roomId = activeRoomId.ifBlank { message.roomCode }
        if (roomId.isBlank()) return
        postJson(AppNetworkConfig.roomSignalsUrl(roomId), message.toJson())
    }

    override fun disconnect() {
        streamJob?.cancel()
        streamJob = null
        seenSignalKeys.clear()
        seenMessageIds.clear()
        activeRoomId = ""
        activePeerId = ""
        synchronized(treeLock) {
            cachedRoomTree = JSONObject()
        }
        _sessionChatMessages.value = emptyList()
        _privateChatThreads.value = emptyMap()
        _connectionState.value = SignalingConnectionState.DISCONNECTED
    }

    // ---- Presence & Firebase onDisconnect().removeValue() ----

    fun registerParticipantPresence(roomId: String, participant: RoomParticipant) {
        val cleanRoom = AppNetworkConfig.sanitizeSegment(roomId)
        val cleanUid = AppNetworkConfig.sanitizeSegment(participant.id)
        if (cleanRoom.isBlank() || cleanUid.isBlank()) return

        // Write via REST immediately
        upsertParticipant(cleanRoom, participant)

        // Attach Firebase Realtime Database onDisconnect().removeValue() to guarantee no ghost duplicates
        runCatching {
            val db = SyncWaveFirebaseBootstrap.getRealtimeDatabase(context) ?: return@runCatching
            val participantRef = db.getReference("rooms")
                .child(cleanRoom)
                .child("participants")
                .child(cleanUid)
            activeParticipantPresenceRef = participantRef
            participantRef.onDisconnect().removeValue()
            participantRef.setValue(participantToMap(participant))
        }
    }

    fun clearParticipantPresence(roomId: String, participantId: String) {
        runCatching { activeParticipantPresenceRef?.onDisconnect()?.cancel() }
        runCatching { activeParticipantPresenceRef?.removeValue() }
        activeParticipantPresenceRef = null
        removeParticipant(roomId, participantId)
    }

    // ---- Room Chat & 1-on-1 Private Chat ----

    fun sendChatMessage(roomId: String, message: RoomChatMessage) {
        seenMessageIds.add(message.id)
        val json = JSONObject().apply {
            put("id", message.id)
            put("senderId", message.senderId)
            put("senderName", message.senderName)
            put("text", message.text)
            put("timestamp", message.timestamp)
        }
        putJson(AppNetworkConfig.roomMessageUrl(roomId, message.id), json)
    }

    fun sendPrivateMessage(roomId: String, message: PrivateChatMessage) {
        val json = JSONObject().apply {
            put("id", message.id)
            put("chatId", message.chatId)
            put("senderId", message.senderId)
            put("senderName", message.senderName)
            put("text", message.text)
            put("type", message.type)
            if (message.imageBase64.isNotBlank()) {
                put("imageBase64", message.imageBase64)
            }
            put("timestamp", message.timestamp)
        }
        putJson(AppNetworkConfig.roomPrivateChatMessageUrl(roomId, message.chatId, message.id), json)
    }

    // ---- Room State REST Synchronization (/rooms/{roomId}.json) ----

    fun publishInitialRoom(room: RoomState) {
        val stateJson = JSONObject().apply {
            put("roomName", room.roomName)
            put("isPublic", room.isPublic)
            put("hostId", room.hostId)
            put("permissions", permissionsToJson(room.permissions))
            put("isPlaying", room.isPlaying)
            put("positionMs", room.positionMs)
            put("updatedBy", room.localUserId)
            put("updatedAtMs", System.currentTimeMillis())
        }
        val participantsJson = JSONObject()
        room.participants.forEach { p ->
            participantsJson.put(p.id, participantToJson(p))
        }
        val rootJson = JSONObject().apply {
            put("state", stateJson)
            put("participants", participantsJson)
        }
        putJson(AppNetworkConfig.roomRootUrl(room.roomCode), rootJson)
    }

    fun upsertParticipant(roomId: String, participant: RoomParticipant) {
        putJson(
            AppNetworkConfig.roomParticipantUrl(roomId, participant.id),
            participantToJson(participant)
        )
    }

    fun removeParticipant(roomId: String, participantId: String) {
        deleteUrl(AppNetworkConfig.roomParticipantUrl(roomId, participantId))
    }

    fun patchParticipantSpeech(
        roomId: String,
        participantId: String,
        isSpeaking: Boolean,
        speechLevel: Float
    ) {
        val clamped = if (isSpeaking) speechLevel.coerceIn(0f, 1f) else 0f
        val patch = JSONObject().apply {
            put("isSpeaking", isSpeaking)
            put("speechLevel", clamped.toDouble())
            put("voiceLevel", clamped.toDouble())
        }
        patchJson(AppNetworkConfig.roomParticipantUrl(roomId, participantId), patch)
    }

    fun patchPlayback(
        roomId: String,
        isPlaying: Boolean,
        positionMs: Long,
        updatedBy: String
    ) {
        val patch = JSONObject().apply {
            put("isPlaying", isPlaying)
            put("positionMs", positionMs.coerceAtLeast(0L))
            put("updatedBy", updatedBy)
            put("updatedAtMs", System.currentTimeMillis())
        }
        patchJson(AppNetworkConfig.roomStateUrl(roomId), patch)
    }

    fun patchMediaSource(
        roomId: String,
        source: RoomMediaSource,
        isP2pLocal: Boolean,
        updatedBy: String
    ) {
        val mediaJson = JSONObject().apply {
            put("url", if (isP2pLocal) "" else source.url)
            put("title", source.title)
            put("type", source.type.name)
            put("mimeType", source.mimeType)
            put("addedByName", source.addedByName)
            put("isP2pLocal", isP2pLocal)
            val safeHeaders = com.example.media.WebStreamProbe.shareableHeaders(source.headers)
            if (!isP2pLocal && safeHeaders.isNotEmpty()) {
                val headersObj = JSONObject()
                safeHeaders.forEach { (k, v) -> headersObj.put(k, v) }
                put("headers", headersObj)
            }
        }
        val patch = JSONObject().apply {
            put("mediaSource", mediaJson)
            put("isPlaying", true)
            put("positionMs", 0L)
            put("updatedBy", updatedBy)
            put("updatedAtMs", System.currentTimeMillis())
        }
        patchJson(AppNetworkConfig.roomStateUrl(roomId), patch)
    }

    fun patchRoomPermissions(roomId: String, permissions: RoomPermissions, updatedBy: String) {
        val patch = JSONObject().apply {
            put("permissions", permissionsToJson(permissions))
            put("updatedBy", updatedBy)
            put("updatedAtMs", System.currentTimeMillis())
        }
        patchJson(AppNetworkConfig.roomStateUrl(roomId), patch)
    }

    fun putBannedUser(roomId: String, bannedUser: BannedUser) {
        val json = JSONObject().apply {
            put("id", bannedUser.id)
            put("name", bannedUser.name)
            put("bannedAtMs", bannedUser.bannedAtMs)
        }
        putJson(AppNetworkConfig.roomBannedUrl(roomId, bannedUser.id), json)
        deleteUrl(AppNetworkConfig.roomParticipantUrl(roomId, bannedUser.id))
    }

    fun removeBannedUser(roomId: String, participantId: String) {
        deleteUrl(AppNetworkConfig.roomBannedUrl(roomId, participantId))
    }

    // ---- SSE Tree Application & Parsing ----

    private fun handleSsePayload(eventType: String, payload: String) {
        runCatching {
            val envelope = JSONObject(payload)
            val path = envelope.optString("path", "/")
            val data = envelope.opt("data")

            var parsedDoc: RemoteRoomDocument? = null
            val emittedSignals = mutableListOf<Pair<String, JSONObject>>()
            val emittedChatMessages = mutableListOf<RoomChatMessage>()
            var parsedSessionMessages: List<RoomChatMessage>? = null
            var parsedPrivateChats: Map<String, List<PrivateChatMessage>>? = null

            synchronized(treeLock) {
                if (path == "/" || path.isBlank()) {
                    if (eventType == "put") {
                        cachedRoomTree = (data as? JSONObject) ?: JSONObject()
                    } else if (eventType == "patch" && data is JSONObject) {
                        mergeJsonObject(cachedRoomTree, data)
                    }
                } else {
                    applyPathUpdateToTree(cachedRoomTree, eventType, path, data)
                }

                // 1) WebRTC signaling entries under /signals
                val signalsObj = cachedRoomTree.optJSONObject("signals")
                if (signalsObj != null) {
                    val keys = signalsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val item = signalsObj.optJSONObject(key) ?: continue
                        if (seenSignalKeys.add(key)) {
                            emittedSignals += key to item
                        }
                    }
                }

                // 2) Room chat messages under /messages (both persistent session history & floating pills)
                if (path == "/" || path.startsWith("/messages")) {
                    val allMessages = mutableListOf<RoomChatMessage>()
                    val messagesObj = cachedRoomTree.optJSONObject("messages")
                    if (messagesObj != null) {
                        val keys = messagesObj.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val item = messagesObj.optJSONObject(key) ?: continue
                            val msgId = item.optString("id", key)
                            val ts = item.optLong("timestamp", 0L)
                            val text = item.optString("text").trim()
                            if (msgId.isNotBlank() && text.isNotEmpty()) {
                                val parsed = RoomChatMessage(
                                    id = msgId,
                                    senderId = item.optString("senderId"),
                                    senderName = item.optString("senderName", "Participante"),
                                    text = text,
                                    timestamp = ts
                                )
                                allMessages += parsed
                                if (ts >= messageCutoffAtMs && seenMessageIds.add(msgId)) {
                                    emittedChatMessages += parsed
                                }
                            }
                        }
                    }
                    parsedSessionMessages = allMessages.sortedBy { it.timestamp }
                }

                // 3) 1-on-1 private chat threads under /privateChats/{sortedUid1_uid2}/messages
                if (path == "/" || path.startsWith("/privateChats")) {
                    parsedPrivateChats = parsePrivateChatsLocked()
                }

                // 4) Room state, permissions, participants, bans
                if (!path.startsWith("/signals") &&
                    !path.startsWith("/messages") &&
                    !path.startsWith("/privateChats")
                ) {
                    parsedDoc = parseRoomDocumentLocked()
                }
            }

            emittedSignals.forEach { (_, signalJson) ->
                val msg = SignalingMessage.fromJson(signalJson) ?: return@forEach
                if (msg.fromPeerId == activePeerId) return@forEach
                if (msg.toPeerId != null && msg.toPeerId != activePeerId) return@forEach
                if (msg.timestampMs < connectedAtMs) return@forEach
                _incomingMessages.tryEmit(msg)
            }

            parsedSessionMessages?.let { history ->
                _sessionChatMessages.value = history
            }

            emittedChatMessages
                .sortedBy { it.timestamp }
                .forEach { chatMsg ->
                    _incomingChatMessages.tryEmit(chatMsg)
                }

            parsedPrivateChats?.let { threads ->
                _privateChatThreads.value = threads
            }

            parsedDoc?.let { doc ->
                if (doc.hostId.isNotBlank() || doc.participants.isNotEmpty() || doc.bannedUsers.isNotEmpty()) {
                    _remoteRoomUpdates.tryEmit(doc)
                }
            }
        }
    }

    private fun applyPathUpdateToTree(root: JSONObject, eventType: String, path: String, data: Any?) {
        val segments = path.trim('/').split('/').filter { it.isNotBlank() }
        if (segments.isEmpty()) return

        var parent = root
        for (i in 0 until segments.size - 1) {
            val seg = segments[i]
            val next = parent.optJSONObject(seg) ?: JSONObject().also { parent.put(seg, it) }
            parent = next
        }

        val leaf = segments.last()
        if (data == null || data === JSONObject.NULL) {
            parent.remove(leaf)
        } else if (eventType == "patch" && data is JSONObject) {
            val existing = parent.optJSONObject(leaf) ?: JSONObject().also { parent.put(leaf, it) }
            mergeJsonObject(existing, data)
        } else {
            parent.put(leaf, data)
        }
    }

    private fun mergeJsonObject(target: JSONObject, patch: JSONObject) {
        val keys = patch.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = patch.opt(k)
            if (v == null || v === JSONObject.NULL) {
                target.remove(k)
            } else {
                target.put(k, v)
            }
        }
    }

    private fun parsePrivateChatsLocked(): Map<String, List<PrivateChatMessage>> {
        val privateChatsObj = cachedRoomTree.optJSONObject("privateChats") ?: return emptyMap()
        val result = linkedMapOf<String, List<PrivateChatMessage>>()
        val chatKeys = privateChatsObj.keys()
        while (chatKeys.hasNext()) {
            val chatId = chatKeys.next()
            // Only load threads that include the local user
            if (activePeerId.isNotBlank() &&
                !(chatId.startsWith("${activePeerId}_") || chatId.endsWith("_${activePeerId}"))
            ) {
                continue
            }
            val chatObj = privateChatsObj.optJSONObject(chatId) ?: continue
            val msgsObj = chatObj.optJSONObject("messages") ?: continue
            val messages = mutableListOf<PrivateChatMessage>()
            val msgKeys = msgsObj.keys()
            while (msgKeys.hasNext()) {
                val msgKey = msgKeys.next()
                val m = msgsObj.optJSONObject(msgKey) ?: continue
                val msgType = m.optString("type", PrivateChatMessage.TYPE_TEXT)
                    .ifBlank { PrivateChatMessage.TYPE_TEXT }
                val text = m.optString("text").trim()
                val imageBase64 = m.optString("imageBase64").trim()
                if (msgType == PrivateChatMessage.TYPE_IMAGE && imageBase64.isEmpty()) continue
                if (msgType != PrivateChatMessage.TYPE_IMAGE && text.isEmpty()) continue
                messages += PrivateChatMessage(
                    id = m.optString("id", msgKey),
                    chatId = m.optString("chatId", chatId),
                    senderId = m.optString("senderId"),
                    senderName = m.optString("senderName", "Participante"),
                    text = text,
                    timestamp = m.optLong("timestamp", 0L),
                    type = msgType,
                    imageBase64 = imageBase64
                )
            }
            result[chatId] = messages.sortedBy { it.timestamp }
        }
        return result
    }

    private fun parseRoomDocumentLocked(): RemoteRoomDocument {
        val stateObj = cachedRoomTree.optJSONObject("state")
        val roomName = stateObj?.optString("roomName").orEmpty()
        val isPublic = stateObj?.optBoolean("isPublic", false) ?: false
        val hostId = stateObj?.optString("hostId").orEmpty()
        val isPlaying = stateObj?.optBoolean("isPlaying", false) ?: false
        val positionMs = stateObj?.optLong("positionMs", 0L) ?: 0L
        val updatedBy = stateObj?.optString("updatedBy").orEmpty()
        val updatedAtMs = stateObj?.optLong("updatedAtMs", 0L) ?: 0L

        val permObj = stateObj?.optJSONObject("permissions")
        val legacyAllowGuest = stateObj?.optBoolean("allowGuestMediaControl", false) ?: false
        val permissions = if (permObj != null) {
            RoomPermissions(
                everyoneCanPause = permObj.optBoolean("everyoneCanPause", false),
                everyoneCanAddMedia = permObj.optBoolean("everyoneCanAddMedia", false),
                everyoneCanChat = permObj.optBoolean("everyoneCanChat", true),
                everyoneCanSpeak = permObj.optBoolean("everyoneCanSpeak", true)
            )
        } else {
            RoomPermissions(
                everyoneCanPause = legacyAllowGuest,
                everyoneCanAddMedia = legacyAllowGuest,
                everyoneCanChat = true,
                everyoneCanSpeak = true
            )
        }

        val mediaObj = stateObj?.optJSONObject("mediaSource")
        val mediaSource = mediaObj?.let { m ->
            val url = m.optString("url")
            val isP2pLocal = m.optBoolean("isP2pLocal", false)
            val title = m.optString("title")
            if (title.isBlank() && url.isBlank()) {
                null
            } else {
                val type = runCatching {
                    MediaSourceType.valueOf(m.optString("type", MediaSourceType.WEB_STREAM.name))
                }.getOrDefault(if (isP2pLocal) MediaSourceType.LOCAL_HTTP else MediaSourceType.WEB_STREAM)
                val headersMap = mutableMapOf<String, String>()
                val headersObj = m.optJSONObject("headers")
                if (headersObj != null) {
                    val hKeys = headersObj.keys()
                    while (hKeys.hasNext()) {
                        val hk = hKeys.next()
                        val hv = headersObj.optString(hk)
                        if (hv.isNotBlank()) headersMap[hk] = hv
                    }
                }
                RoomMediaSource(
                    url = url,
                    title = title.ifBlank { "Mídia Sincronizada" },
                    type = type,
                    mimeType = m.optString("mimeType", "video/mp4"),
                    addedByName = m.optString("addedByName", "Anfitrião"),
                    headers = headersMap
                )
            }
        }

        val participants = mutableListOf<RoomParticipant>()
        val participantsObj = cachedRoomTree.optJSONObject("participants")
        if (participantsObj != null) {
            val keys = participantsObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val pObj = participantsObj.optJSONObject(id) ?: continue
                val roleStr = pObj.optString("role", ParticipantRole.GUEST.name)
                val parsedRole = runCatching { ParticipantRole.valueOf(roleStr) }
                    .getOrDefault(if (id == hostId) ParticipantRole.HOST else ParticipantRole.GUEST)
                val finalRole = if (id == hostId) ParticipantRole.HOST else parsedRole

                val pPermObj = pObj.optJSONObject("permissions")
                val overrides = if (pPermObj != null) {
                    ParticipantPermissionOverrides(
                        canSpeak = optNullableBoolean(pPermObj, "canSpeak"),
                        canChat = optNullableBoolean(pPermObj, "canChat"),
                        canAddMedia = optNullableBoolean(pPermObj, "canAddMedia"),
                        canPauseVideo = optNullableBoolean(pPermObj, "canPauseVideo")
                    )
                } else {
                    ParticipantPermissionOverrides()
                }

                val speechLvl = if (pObj.has("speechLevel")) {
                    pObj.optDouble("speechLevel", 0.0).toFloat()
                } else {
                    pObj.optDouble("voiceLevel", 0.0).toFloat()
                }

                participants += RoomParticipant(
                    id = pObj.optString("id", id),
                    name = pObj.optString("name", "Participante"),
                    avatarColor = pObj.optString("avatarColor", "#00E5FF")
                        .takeIf { it.startsWith("#") } ?: "#00E5FF",
                    photoBase64 = pObj.optString("photoBase64"),
                    role = finalRole,
                    permissions = overrides,
                    isSpeaking = pObj.optBoolean("isSpeaking", false),
                    voiceLevel = speechLvl.coerceIn(0f, 1f),
                    isLocalUser = id == activePeerId,
                    joinedAtMs = pObj.optLong("joinedAtMs", System.currentTimeMillis())
                )
            }
        }

        val bannedUsers = mutableListOf<BannedUser>()
        val bannedObj = cachedRoomTree.optJSONObject("banned")
        if (bannedObj != null) {
            val keys = bannedObj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val bObj = bannedObj.optJSONObject(id)
                if (bObj != null) {
                    bannedUsers += BannedUser(
                        id = bObj.optString("id", id),
                        name = bObj.optString("name", "Usuário"),
                        bannedAtMs = bObj.optLong("bannedAtMs", System.currentTimeMillis())
                    )
                }
            }
        }

        return RemoteRoomDocument(
            roomName = roomName,
            isPublic = isPublic,
            hostId = hostId,
            permissions = permissions,
            isPlaying = isPlaying,
            positionMs = positionMs,
            updatedBy = updatedBy,
            updatedAtMs = updatedAtMs,
            mediaSource = mediaSource,
            participants = participants.sortedWith(
                compareBy<RoomParticipant> {
                    when (it.role) {
                        ParticipantRole.HOST -> 0
                        ParticipantRole.ADMIN -> 1
                        ParticipantRole.GUEST -> 2
                    }
                }.thenBy { it.joinedAtMs }
            ),
            bannedUsers = bannedUsers
        )
    }

    private fun optNullableBoolean(obj: JSONObject, key: String): Boolean? {
        return if (obj.has(key) && !obj.isNull(key)) obj.optBoolean(key) else null
    }

    private fun permissionsToJson(p: RoomPermissions): JSONObject = JSONObject().apply {
        put("everyoneCanPause", p.everyoneCanPause)
        put("everyoneCanAddMedia", p.everyoneCanAddMedia)
        put("everyoneCanChat", p.everyoneCanChat)
        put("everyoneCanSpeak", p.everyoneCanSpeak)
    }

    private fun participantToJson(p: RoomParticipant): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("avatarColor", p.avatarColor)
        if (p.photoBase64.isNotBlank()) {
            put("photoBase64", p.photoBase64)
        }
        put("role", p.role.name)
        put("isSpeaking", p.isSpeaking)
        put("speechLevel", p.voiceLevel.toDouble())
        put("voiceLevel", p.voiceLevel.toDouble())
        put("joinedAtMs", p.joinedAtMs)
        val permObj = JSONObject()
        p.permissions.canSpeak?.let { permObj.put("canSpeak", it) }
        p.permissions.canChat?.let { permObj.put("canChat", it) }
        p.permissions.canAddMedia?.let { permObj.put("canAddMedia", it) }
        p.permissions.canPauseVideo?.let { permObj.put("canPauseVideo", it) }
        if (permObj.length() > 0) {
            put("permissions", permObj)
        }
    }

    private fun participantToMap(p: RoomParticipant): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "id" to p.id,
            "name" to p.name,
            "avatarColor" to p.avatarColor,
            "role" to p.role.name,
            "isSpeaking" to p.isSpeaking,
            "speechLevel" to p.voiceLevel.toDouble(),
            "voiceLevel" to p.voiceLevel.toDouble(),
            "joinedAtMs" to p.joinedAtMs
        )
        if (p.photoBase64.isNotBlank()) {
            map["photoBase64"] = p.photoBase64
        }
        val permMap = mutableMapOf<String, Any>()
        p.permissions.canSpeak?.let { permMap["canSpeak"] = it }
        p.permissions.canChat?.let { permMap["canChat"] = it }
        p.permissions.canAddMedia?.let { permMap["canAddMedia"] = it }
        p.permissions.canPauseVideo?.let { permMap["canPauseVideo"] = it }
        if (permMap.isNotEmpty()) {
            map["permissions"] = permMap
        }
        return map
    }

    private fun putJson(url: String, json: JSONObject) {
        scope.launch {
            runCatching {
                val token = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
                val authedUrl = SyncWaveFirebaseBootstrap.appendAuthToken(url, token)
                val body = json.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder().url(authedUrl).put(body).build()
                restClient.newCall(req).execute().close()
            }
        }
    }

    private fun patchJson(url: String, json: JSONObject) {
        scope.launch {
            runCatching {
                val token = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
                val authedUrl = SyncWaveFirebaseBootstrap.appendAuthToken(url, token)
                val body = json.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder().url(authedUrl).patch(body).build()
                restClient.newCall(req).execute().close()
            }
        }
    }

    private fun postJson(url: String, json: JSONObject) {
        scope.launch {
            runCatching {
                val token = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
                val authedUrl = SyncWaveFirebaseBootstrap.appendAuthToken(url, token)
                val body = json.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder().url(authedUrl).post(body).build()
                restClient.newCall(req).execute().close()
            }
        }
    }

    private fun deleteUrl(url: String) {
        scope.launch {
            runCatching {
                val token = SyncWaveFirebaseBootstrap.getCurrentIdToken(context)
                val authedUrl = SyncWaveFirebaseBootstrap.appendAuthToken(url, token)
                val req = Request.Builder().url(authedUrl).delete().build()
                restClient.newCall(req).execute().close()
            }
        }
    }
}
