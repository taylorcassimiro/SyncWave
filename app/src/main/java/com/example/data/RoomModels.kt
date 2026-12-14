package com.example.data

enum class ParticipantRole {
    HOST,
    ADMIN,
    GUEST;

    val displayBadge: String
        get() = when (this) {
            HOST -> "Anfitrião"
            ADMIN -> "Co-anfitrião"
            GUEST -> "Convidado"
        }
}

data class RoomPermissions(
    val everyoneCanPause: Boolean = true,
    val everyoneCanAddMedia: Boolean = true,
    val everyoneCanChat: Boolean = true,
    val everyoneCanSpeak: Boolean = true
)

/**
 * Individual per-participant permission overrides.
 * A null field inherits the room's general permission (or true for Admins).
 */
data class ParticipantPermissionOverrides(
    val canSpeak: Boolean? = null,
    val canChat: Boolean? = null,
    val canAddMedia: Boolean? = null,
    val canPauseVideo: Boolean? = null
)

data class RoomParticipant(
    val id: String,
    val name: String,
    val avatarColor: String = "#00E5FF",
    val photoBase64: String = "",
    val role: ParticipantRole = ParticipantRole.GUEST,
    val permissions: ParticipantPermissionOverrides = ParticipantPermissionOverrides(),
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

data class PublicRoomSummary(
    val roomCode: String,
    val roomName: String,
    val hostId: String,
    val hostName: String,
    val participantCount: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis()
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
    val addedByName: String,
    val headers: Map<String, String> = emptyMap()
)

data class DetectedWebStream(
    val url: String,
    val title: String,
    val extension: String,
    val mimeType: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val detectedAtMs: Long = System.currentTimeMillis()
)

data class VoicePacketEnvelope(
    val senderId: String,
    val senderName: String,
    val byteCount: Int,
    val rmsLevel: Float,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class VideoResizeMode(val label: String) {
    FIT("Mostrar inteiro"),
    ZOOM("Preencher tela"),
    FILL("Esticar");

    fun next(): VideoResizeMode = when (this) {
        FIT -> ZOOM
        ZOOM -> FILL
        FILL -> FIT
    }
}

data class SharedReactionEvent(
    val id: String,
    val emoji: String,
    val senderName: String,
    val timestampMs: Long = System.currentTimeMillis()
)

fun formatCleanMediaTitle(rawTitle: String?, fallback: String = "Vídeo da sessão"): String {
    val raw = rawTitle?.trim().orEmpty()
    if (raw.isBlank()) return fallback
    var cleaned = raw
    if (cleaned.startsWith("content://", ignoreCase = true) ||
        cleaned.startsWith("http://", ignoreCase = true) ||
        cleaned.startsWith("https://", ignoreCase = true)
    ) {
        cleaned = cleaned.substringBefore("?").substringAfterLast("/")
    }
    cleaned = runCatching { java.net.URLDecoder.decode(cleaned, "UTF-8") }.getOrDefault(cleaned)
    cleaned = cleaned.replace(
        Regex("\\.(mp4|mkv|webm|mov|avi|m3u8|mpd|ts|flv|m4v)$", RegexOption.IGNORE_CASE),
        ""
    )
    val systemName = cleaned.lowercase()
    if (systemName.startsWith("screenrecorder") || systemName.startsWith("screen_recorder") ||
        systemName.startsWith("vid_") || systemName.startsWith("vid-") ||
        systemName.startsWith("mov_") || systemName.startsWith("pxl_") ||
        Regex("^(19|20)\\d{6}[_\\- ]\\d{6}").containsMatchIn(systemName)
    ) {
        return fallback
    }
    cleaned = cleaned.replace(Regex("[_\\.]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (cleaned.isBlank() || cleaned.all { it.isDigit() } || cleaned.length <= 1) {
        return fallback
    }
    return cleaned.take(64)
}

data class RoomChatMessage(
    val id: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestamp: Long
)

data class PrivateChatMessage(
    val id: String,
    val chatId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val timestamp: Long,
    val type: String = TYPE_TEXT,
    val imageBase64: String = ""
) {
    companion object {
        const val TYPE_TEXT = "TEXT"
        const val TYPE_IMAGE = "IMAGE"
    }
}

fun buildPrivateChatId(uid1: String, uid2: String): String {
    return listOf(uid1, uid2).sorted().joinToString("_")
}

data class RoomState(
    val roomCode: String,
    val roomName: String = "",
    val isPublic: Boolean = false,
    val isCoupleRoom: Boolean = false,
    val allowedUserIds: Set<String> = emptySet(),
    val hostId: String,
    val localUserId: String,
    val permissions: RoomPermissions = RoomPermissions(),
    val mediaSource: RoomMediaSource? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val lastSyncTimestampMs: Long = System.currentTimeMillis(),
    val participants: List<RoomParticipant> = emptyList(),
    val bannedUserIds: Set<String> = emptySet(),
    val bannedUsers: List<BannedUser> = emptyList()
) {
    val displayRoomName: String
        get() = roomName.ifBlank { "Sala #$roomCode" }

    val localParticipant: RoomParticipant?
        get() = participants.firstOrNull { it.id == localUserId }

    val isLocalUserHost: Boolean
        get() = localUserId == hostId || localParticipant?.role == ParticipantRole.HOST

    val isLocalUserAdmin: Boolean
        get() = localParticipant?.role == ParticipantRole.ADMIN

    val canLocalUserModerate: Boolean
        get() = isLocalUserHost || isLocalUserAdmin

    fun canParticipantPauseVideo(participant: RoomParticipant): Boolean {
        if (participant.role == ParticipantRole.HOST || participant.id == hostId) return true
        return participant.permissions.canPauseVideo
            ?: (participant.role == ParticipantRole.ADMIN || permissions.everyoneCanPause)
    }

    fun canParticipantAddMedia(participant: RoomParticipant): Boolean {
        if (participant.role == ParticipantRole.HOST || participant.id == hostId) return true
        return participant.permissions.canAddMedia
            ?: (participant.role == ParticipantRole.ADMIN || permissions.everyoneCanAddMedia)
    }

    fun canParticipantChat(participant: RoomParticipant): Boolean {
        if (participant.role == ParticipantRole.HOST || participant.id == hostId) return true
        return participant.permissions.canChat
            ?: (participant.role == ParticipantRole.ADMIN || permissions.everyoneCanChat)
    }

    fun canParticipantSpeak(participant: RoomParticipant): Boolean {
        if (participant.role == ParticipantRole.HOST || participant.id == hostId) return true
        return participant.permissions.canSpeak
            ?: (participant.role == ParticipantRole.ADMIN || permissions.everyoneCanSpeak)
    }

    val canLocalUserPauseVideo: Boolean
        get() = localParticipant?.let { canParticipantPauseVideo(it) } ?: isLocalUserHost

    val canLocalUserAddMedia: Boolean
        get() = localParticipant?.let { canParticipantAddMedia(it) } ?: isLocalUserHost

    val canLocalUserChat: Boolean
        get() = localParticipant?.let { canParticipantChat(it) } ?: permissions.everyoneCanChat

    val canLocalUserSpeak: Boolean
        get() = localParticipant?.let { canParticipantSpeak(it) } ?: permissions.everyoneCanSpeak

    fun canLocalUserModerateTarget(target: RoomParticipant): Boolean {
        if (target.id == hostId || target.role == ParticipantRole.HOST) return false
        if (target.id == localUserId) return false
        if (isLocalUserHost) return true
        if (isLocalUserAdmin && target.role == ParticipantRole.GUEST) return true
        return false
    }
}
