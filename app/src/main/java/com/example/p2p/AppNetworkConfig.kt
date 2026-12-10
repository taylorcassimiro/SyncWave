package com.example.p2p

import org.webrtc.PeerConnection

/**
 * Embedded network configuration for SyncWave room synchronization and WebRTC signaling.
 * Connects directly to Firebase Realtime Database via OkHttp REST & SSE endpoints
 * without requiring google-services.json or user-facing server settings.
 */
object AppNetworkConfig {

    const val FIREBASE_RTDB_URL = "https://syncwave-app-5d072-default-rtdb.firebaseio.com"

    private val STUN_SERVERS = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302"
    )

    fun roomRootUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/$roomId.json"

    fun roomStateUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/$roomId/state.json"

    fun roomParticipantUrl(roomId: String, participantId: String): String =
        "$FIREBASE_RTDB_URL/rooms/$roomId/participants/$participantId.json"

    fun roomBannedUrl(roomId: String, participantId: String): String =
        "$FIREBASE_RTDB_URL/rooms/$roomId/banned/$participantId.json"

    fun roomSignalsUrl(roomId: String): String =
        "$FIREBASE_RTDB_URL/rooms/$roomId/signals.json"

    fun buildIceServers(): List<PeerConnection.IceServer> {
        return STUN_SERVERS.map { stun ->
            PeerConnection.IceServer.builder(stun).createIceServer()
        }
    }
}
