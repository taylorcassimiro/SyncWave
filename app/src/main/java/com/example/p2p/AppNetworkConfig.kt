package com.example.p2p

import org.webrtc.PeerConnection

/**
 * Embedded network configuration for SyncWave room synchronization, public rooms,
 * user profiles, private chats, and WebRTC signaling.
 */
object AppNetworkConfig {

    const val FIREBASE_RTDB_URL = "https://syncwave-app-5d072-default-rtdb.firebaseio.com"
    const val GOOGLE_WEB_CLIENT_ID = "608769337141-hu0bceukd8ihnidmm51ubchpgsoa1ffd.apps.googleusercontent.com"
    const val DEEP_LINK_SCHEME = "syncwave"
    const val DEEP_LINK_HOST = "entrar"
    const val DEEP_LINK_HTTPS_HOST = "syncwave-app-5d072.web.app"

    private val STUN_SERVERS = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302"
    )

    fun buildRoomDeepLink(roomCode: String): String =
        "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST?sala=${sanitizeSegment(roomCode)}"

    fun buildRoomHttpsLink(roomCode: String): String =
        "https://$DEEP_LINK_HTTPS_HOST/$DEEP_LINK_HOST?sala=${sanitizeSegment(roomCode)}"

    fun userProfileUrl(uid: String): String =
        "$FIREBASE_RTDB_URL/users/${sanitizeSegment(uid)}.json"

    fun userAccountUrl(emailHash: String): String =
        "$FIREBASE_RTDB_URL/userAccounts/${sanitizeSegment(emailHash)}.json"

    fun publicRoomsUrl(): String =
        "$FIREBASE_RTDB_URL/publicRooms.json"

    fun publicRoomUrl(roomCode: String): String =
        "$FIREBASE_RTDB_URL/publicRooms/${sanitizeSegment(roomCode)}.json"

    fun roomRootUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}.json"

    fun roomStateUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/state.json"

    fun roomPermissionsUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/state/permissions.json"

    fun roomParticipantUrl(roomId: String, participantId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/participants/${sanitizeSegment(participantId)}.json"

    fun roomBannedUrl(roomId: String, participantId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/banned/${sanitizeSegment(participantId)}.json"

    fun roomSignalsUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/signals.json"

    fun roomMessagesUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/messages.json"

    fun roomMessageUrl(roomId: String, messageId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/messages/${sanitizeSegment(messageId)}.json"

    fun roomPrivateChatMessageUrl(roomId: String, chatId: String, messageId: String): String =
        "$FIREBASE_RTDB_URL/rooms/${sanitizeSegment(roomId)}/privateChats/${sanitizeSegment(chatId)}/messages/${sanitizeSegment(messageId)}.json"

    fun sanitizeSegment(raw: String): String {
        return raw.replace(Regex("[^A-Za-z0-9_\\-]"), "")
    }

    fun buildIceServers(): List<PeerConnection.IceServer> {
        return STUN_SERVERS.map { stun ->
            PeerConnection.IceServer.builder(stun).createIceServer()
        }
    }
}
