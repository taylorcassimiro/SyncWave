package com.example.p2p

import com.example.data.BannedUser
import com.example.data.MediaSourceType
import com.example.data.ParticipantRole
import com.example.data.RoomMediaSource
import com.example.data.RoomParticipant
import com.example.data.RoomState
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
    val hostId: String = "",
    val allowGuestMediaControl: Boolean = false,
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
 * Unified OkHttp REST + Server-Sent Events (SSE) client for Firebase Realtime Database
 * using /rooms/{roomId}.json directly — requires NO google-services.json.
 * Synchronizes both Room State (playback, media, permissions, participants, bans)
 * and WebRTC signaling messages over a single persistent SSE stream.
 */
class FirebaseRtdbRoomClient : SignalingTransport {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val sseClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS) // Required for persistent SSE streaming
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
    private val treeLock = Any()

    private var cachedRoomTree = JSONObject()
    private var streamJob: Job? = null
    private var activeRoomId: String = ""
    private var activePeerId: String = ""
    private var connectedAtMs: Long = 0L

    private val _connectionState = MutableStateFlow(SignalingConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<SignalingConnectionState> = _connectionState.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<SignalingMessage>(extraBufferCapacity = 128)
    override val incomingMessages: SharedFlow<SignalingMessage> = _incomingMessages.asSharedFlow()

    private val _remoteRoomUpdates = MutableSharedFlow<RemoteRoomDocument>(extraBufferCapacity = 64)
    val remoteRoomUpdates: SharedFlow<RemoteRoomDocument> = _remoteRoomUpdates.asSharedFlow()

    override fun connect(roomCode: String, localPeerId: String) {
        if (activeRoomId == roomCode && activePeerId == localPeerId && streamJob?.isActive == true) {
            return
        }
        disconnect()

        activeRoomId = roomCode
        activePeerId = localPeerId
        connectedAtMs = System.currentTimeMillis() - 15_000L
        seenSignalKeys.clear()
        synchronized(treeLock) {
            cachedRoomTree = JSONObject()
        }
        _connectionState.value = SignalingConnectionState.CONNECTING

        val sseUrl = AppNetworkConfig.roomRootUrl(roomCode)
        streamJob = scope.launch {
            while (isActive) {
                try {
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
        activeRoomId = ""
        activePeerId = ""
        synchronized(treeLock) {
            cachedRoomTree = JSONObject()
        }
        _connectionState.value = SignalingConnectionState.DISCONNECTED
    }

    // ---- Room State REST Synchronization (/rooms/{roomId}.json) ----

    fun publishInitialRoom(room: RoomState) {
        val stateJson = JSONObject().apply {
            put("hostId", room.hostId)
            put("allowGuestMediaControl", room.allowGuestMediaControl)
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

    fun patchGuestMediaControl(roomId: String, allowed: Boolean, updatedBy: String) {
        val patch = JSONObject().apply {
            put("allowGuestMediaControl", allowed)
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

            synchronized(treeLock) {
                applyPathUpdateLocked(eventType, path, data)

                // Collect any new WebRTC signaling entries under /signals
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

                // Parse room state snapshot whenever non-signal nodes change
                if (!path.startsWith("/signals")) {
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

            parsedDoc?.let { doc ->
                if (doc.hostId.isNotBlank() || doc.participants.isNotEmpty() || doc.bannedUsers.isNotEmpty()) {
                    _remoteRoomUpdates.tryEmit(doc)
                }
            }
        }
    }

    private fun applyPathUpdateLocked(eventType: String, path: String, data: Any?) {
        if (path == "/" || path.isBlank()) {
            if (eventType == "put") {
                cachedRoomTree = (data as? JSONObject) ?: JSONObject()
            } else if (eventType == "patch" && data is JSONObject) {
                mergeJsonObject(cachedRoomTree, data)
            }
            return
        }

        val segments = path.trim('/').split('/').filter { it.isNotBlank() }
        if (segments.isEmpty()) return

        var parent = cachedRoomTree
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

    private fun parseRoomDocumentLocked(): RemoteRoomDocument {
        val stateObj = cachedRoomTree.optJSONObject("state")
        val hostId = stateObj?.optString("hostId").orEmpty()
        val allowGuest = stateObj?.optBoolean("allowGuestMediaControl", false) ?: false
        val isPlaying = stateObj?.optBoolean("isPlaying", false) ?: false
        val positionMs = stateObj?.optLong("positionMs", 0L) ?: 0L
        val updatedBy = stateObj?.optString("updatedBy").orEmpty()
        val updatedAtMs = stateObj?.optLong("updatedAtMs", 0L) ?: 0L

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
                RoomMediaSource(
                    url = url,
                    title = title.ifBlank { "Mídia Sincronizada" },
                    type = type,
                    mimeType = m.optString("mimeType", "video/mp4"),
                    addedByName = m.optString("addedByName", "Anfitrião")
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
                val role = runCatching { ParticipantRole.valueOf(roleStr) }
                    .getOrDefault(if (id == hostId) ParticipantRole.HOST else ParticipantRole.GUEST)
                participants += RoomParticipant(
                    id = pObj.optString("id", id),
                    name = pObj.optString("name", "Participante"),
                    role = role,
                    isSpeaking = pObj.optBoolean("isSpeaking", false),
                    voiceLevel = pObj.optDouble("voiceLevel", 0.0).toFloat(),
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
            hostId = hostId,
            allowGuestMediaControl = allowGuest,
            isPlaying = isPlaying,
            positionMs = positionMs,
            updatedBy = updatedBy,
            updatedAtMs = updatedAtMs,
            mediaSource = mediaSource,
            participants = participants.sortedBy { if (it.role == ParticipantRole.HOST) 0 else 1 },
            bannedUsers = bannedUsers
        )
    }

    private fun participantToJson(p: RoomParticipant): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("role", p.role.name)
        put("isSpeaking", p.isSpeaking)
        put("voiceLevel", p.voiceLevel.toDouble())
        put("joinedAtMs", p.joinedAtMs)
    }

    private fun putJson(url: String, json: JSONObject) {
        scope.launch {
            runCatching {
                val body = json.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder().url(url).put(body).build()
                restClient.newCall(req).execute().close()
            }
        }
    }

    private fun patchJson(url: String, json: JSONObject) {
        scope.launch {
            runCatching {
                val body = json.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder().url(url).patch(body).build()
                restClient.newCall(req).execute().close()
            }
        }
    }

    private fun postJson(url: String, json: JSONObject) {
        scope.launch {
            runCatching {
                val body = json.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder().url(url).post(body).build()
                restClient.newCall(req).execute().close()
            }
        }
    }

    private fun deleteUrl(url: String) {
        scope.launch {
            runCatching {
                val req = Request.Builder().url(url).delete().build()
                restClient.newCall(req).execute().close()
            }
        }
    }
}
