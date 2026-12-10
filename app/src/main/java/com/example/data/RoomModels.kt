package com.example.data

enum class ParticipantRole {
    HOST,
    GUEST
}

data class RoomParticipant(
    val id: String,
    val name: String,
    val role: ParticipantRole,
    val isSpeaking: Boolean = false,
    val voiceLevel: Float = 0f,
    val isLocalUser: Boolean = false,
    val joinedAtMs: Long = System.currentTimeMillis()
)

data class BannedUser(
    val id: String,
    val name: String,
    val bannedAtMs: Long = System.currentTimeMillis()
)

enum class MediaSourceType {
    LOCAL_HTTP,
    WEB_STREAM,
    DIRECT_URL
}

data class RoomMediaSource(
    val url: String,
    val lanShareUrl: String? = null,
    val title: String,
    val type: MediaSourceType,
    val mimeType: String = "video/mp4",
    val addedByName: String
)

data class DetectedWebStream(
    val url: String,
    val title: String,
    val extension: String,
    val detectedAtMs: Long = System.currentTimeMillis()
)

data class VoicePacketEnvelope(
    val senderId: String,
    val senderName: String,
    val byteCount: Int,
    val rmsLevel: Float,
    val timestampMs: Long = System.currentTimeMillis()
)

data class RoomSyncEvent(
    val id: String,
    val message: String,
    val timestampLabel: String
)

data class PrivateNote(
    val id: String,
    val text: String,
    val timestampLabel: String
)

data class RoomState(
    val roomCode: String,
    val hostId: String,
    val localUserId: String,
    val allowGuestMediaControl: Boolean = false,
    val mediaSource: RoomMediaSource? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val lastSyncTimestampMs: Long = System.currentTimeMillis(),
    val participants: List<RoomParticipant> = emptyList(),
    val bannedUserIds: Set<String> = emptySet(),
    val bannedUsers: List<BannedUser> = emptyList(),
    val syncEvents: List<RoomSyncEvent> = emptyList()
) {
    val isLocalUserHost: Boolean
        get() = localUserId == hostId

    val canLocalUserControlMedia: Boolean
        get() = isLocalUserHost || allowGuestMediaControl

    val localParticipant: RoomParticipant?
        get() = participants.firstOrNull { it.id == localUserId }
}
