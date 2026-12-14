package com.example.data

import com.example.auth.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom

interface RoomSyncRepository {
    val roomState: StateFlow<RoomState?>
    val lastVoicePacket: StateFlow<VoicePacketEnvelope?>

    fun createRoom(
        hostProfile: UserProfile,
        roomName: String,
        isPublic: Boolean
    ): Result<RoomState>

    fun joinRoom(
        roomCode: String,
        userProfile: UserProfile,
        knownRoomName: String = "",
        isPublic: Boolean = false
    ): Result<RoomState>

    fun openOrJoinCoupleRoom(
        userProfile: UserProfile,
        partnerId: String,
        partnerName: String,
        activeRemoteHostId: String? = null,
        existingMediaSource: RoomMediaSource? = null,
        existingIsPlaying: Boolean = false,
        existingPositionMs: Long = 0L,
        existingParticipants: List<RoomParticipant> = emptyList()
    ): Result<RoomState>

    fun updateHostId(newHostId: String)

    fun leaveRoom()

    fun setMediaSource(source: RoomMediaSource): Result<Unit>
    fun updatePlayback(isPlaying: Boolean, positionMs: Long): Result<Unit>

    fun updateRoomPermissions(permissions: RoomPermissions): Result<RoomPermissions>
    fun updateParticipantOverrides(
        participantId: String,
        overrides: ParticipantPermissionOverrides
    ): Result<RoomParticipant>

    fun setParticipantAdminRole(participantId: String, makeAdmin: Boolean): Result<RoomParticipant>
    fun banParticipant(participantId: String): Result<BannedUser>
    fun unbanParticipant(participantId: String): Result<Unit>

    fun setLocalSpeaking(isSpeaking: Boolean, voiceLevel: Float)
    fun publishVoicePacket(pcmBytes: ByteArray, level: Float)

    fun upsertRemoteParticipant(
        id: String,
        name: String,
        role: ParticipantRole,
        avatarColor: String = "#00E5FF"
    )

    fun removeRemoteParticipant(id: String)
    fun applyRemoteMediaSource(source: RoomMediaSource)
    fun applyRemotePlayback(isPlaying: Boolean, positionMs: Long)
    fun applyRemotePermissions(permissions: RoomPermissions)
    fun applyRemoteSpeakingState(participantId: String, name: String, isSpeaking: Boolean, voiceLevel: Float)
    fun applyRemoteRoomDocument(
        remoteRoomName: String,
        remoteIsPublic: Boolean,
        remoteHostId: String,
        permissions: RoomPermissions,
        isPlaying: Boolean,
        positionMs: Long,
        mediaSource: RoomMediaSource?,
        remoteParticipants: List<RoomParticipant>,
        remoteBannedUsers: List<BannedUser>
    )
}

class LocalRoomSyncRepository : RoomSyncRepository {

    private val random = SecureRandom()
    private val roomRegistry = mutableMapOf<String, RoomState>()

    private val _roomState = MutableStateFlow<RoomState?>(null)
    override val roomState: StateFlow<RoomState?> = _roomState.asStateFlow()

    private val _lastVoicePacket = MutableStateFlow<VoicePacketEnvelope?>(null)
    override val lastVoicePacket: StateFlow<VoicePacketEnvelope?> = _lastVoicePacket.asStateFlow()

    override fun createRoom(
        hostProfile: UserProfile,
        roomName: String,
        isPublic: Boolean
    ): Result<RoomState> {
        val cleanUserName = hostProfile.username.trim().ifBlank { "Anfitrião" }
        val cleanRoomName = roomName.trim().take(40).ifBlank { "Sala de $cleanUserName" }
        val code = generateSixDigitCode()
        val hostId = hostProfile.uid

        val host = RoomParticipant(
            id = hostId,
            name = cleanUserName,
            avatarColor = hostProfile.avatarColor,
            photoBase64 = hostProfile.photoBase64,
            role = ParticipantRole.HOST,
            isLocalUser = true
        )

        val state = RoomState(
            roomCode = code,
            roomName = cleanRoomName,
            isPublic = isPublic,
            hostId = hostId,
            localUserId = hostId,
            permissions = RoomPermissions(
                everyoneCanPause = !isPublic,
                everyoneCanAddMedia = !isPublic,
                everyoneCanChat = true,
                everyoneCanSpeak = true
            ),
            participants = listOf(host)
        )

        roomRegistry[code] = state
        _roomState.value = state
        return Result.success(state)
    }

    override fun joinRoom(
        roomCode: String,
        userProfile: UserProfile,
        knownRoomName: String,
        isPublic: Boolean
    ): Result<RoomState> {
        val sanitizedCode = roomCode.filter { it.isDigit() }
        if (sanitizedCode.length != 6) {
            return Result.failure(IllegalArgumentException("Digite um código válido de 6 dígitos."))
        }

        val cleanName = userProfile.username.trim().ifBlank { "Convidado" }
        val uid = userProfile.uid

        val existing = roomRegistry[sanitizedCode]
        if (existing != null) {
            if (uid in existing.bannedUserIds) {
                return Result.failure(SecurityException("Você foi banido desta sala."))
            }

            val isReturningHost = existing.hostId == uid
            val existingSelf = existing.participants.firstOrNull { it.id == uid }
            val selfRole = when {
                isReturningHost -> ParticipantRole.HOST
                existingSelf != null -> existingSelf.role
                else -> ParticipantRole.GUEST
            }

            val selfEntry = RoomParticipant(
                id = uid,
                name = cleanName,
                avatarColor = userProfile.avatarColor,
                photoBase64 = userProfile.photoBase64,
                role = selfRole,
                permissions = existingSelf?.permissions ?: ParticipantPermissionOverrides(),
                isLocalUser = true
            )

            val deduplicated = (existing.participants
                .map { it.copy(isLocalUser = false) }
                .filterNot { it.id == uid } + selfEntry)
                .distinctBy { it.id }
                .sortedBy { roleSortOrder(it.role) }

            val joinedState = existing.copy(
                localUserId = uid,
                participants = deduplicated
            )
            roomRegistry[sanitizedCode] = joinedState
            _roomState.value = joinedState
            return Result.success(joinedState)
        }

        val self = RoomParticipant(
            id = uid,
            name = cleanName,
            avatarColor = userProfile.avatarColor,
            photoBase64 = userProfile.photoBase64,
            role = ParticipantRole.GUEST,
            isLocalUser = true
        )

        val state = RoomState(
            roomCode = sanitizedCode,
            roomName = knownRoomName.trim().ifBlank { "Sala #$sanitizedCode" },
            isPublic = isPublic,
            hostId = "",
            localUserId = uid,
            permissions = RoomPermissions(),
            participants = listOf(self)
        )
        roomRegistry[sanitizedCode] = state
        _roomState.value = state
        return Result.success(state)
    }

    /**
     * Abre ou entra na sala fixa e exclusiva do casal (`couple_room_<coupleId>`),
     * limitada aos 2 parceiros, com Anfitrião dinâmico (quem entra primeiro vira Anfitrião;
     * o segundo ou quem retornar enquanto a sessão estiver ativa entra como Co-anfitrião sem zerar a mídia).
     */
    override fun openOrJoinCoupleRoom(
        userProfile: UserProfile,
        partnerId: String,
        partnerName: String,
        activeRemoteHostId: String?,
        existingMediaSource: RoomMediaSource?,
        existingIsPlaying: Boolean,
        existingPositionMs: Long,
        existingParticipants: List<RoomParticipant>
    ): Result<RoomState> {
        val myUid = userProfile.uid.trim()
        val otherUid = partnerId.trim()
        if (myUid.isBlank() || otherUid.isBlank()) {
            return Result.failure(IllegalStateException("Vincule um par primeiro para abrir a sala do casal."))
        }

        val sortedIds = listOf(myUid, otherUid).sorted()
        val coupleId = sortedIds.joinToString("_") { it.replace(Regex("[^A-Za-z0-9_\\-]"), "") }
        val fixedRoomId = "couple_room_$coupleId"

        val myName = userProfile.username.trim().ifBlank { "Você" }
        val otherName = partnerName.trim().ifBlank { "Amor" }
        val titlePair = if (myUid == sortedIds.first()) {
            "$myName & $otherName"
        } else {
            "$otherName & $myName"
        }
        val coupleRoomTitle = "Sala de $titlePair"
        val allowed = setOf(myUid, otherUid)

        // Anfitrião dinâmico: se já existe anfitrião ativo na sala, entra como Co-anfitrião (ADMIN);
        // se for o primeiro a entrar, assume Anfitrião (HOST).
        val resolvedHostId = activeRemoteHostId?.takeIf { it.isNotBlank() && it in allowed } ?: myUid
        val selfRole = if (myUid == resolvedHostId) ParticipantRole.HOST else ParticipantRole.ADMIN
        val self = RoomParticipant(
            id = myUid,
            name = myName,
            avatarColor = userProfile.avatarColor,
            photoBase64 = userProfile.photoBase64,
            role = selfRole,
            isLocalUser = true,
            joinedAtMs = System.currentTimeMillis()
        )

        val remoteAllowed = existingParticipants
            .filter { it.id in allowed && it.id != myUid }
            .map { p ->
                p.copy(
                    role = if (p.id == resolvedHostId) ParticipantRole.HOST else ParticipantRole.ADMIN,
                    isLocalUser = false
                )
            }
        val mergedParticipants = (remoteAllowed + self)
            .distinctBy { it.id }
            .take(2)
            .sortedBy { roleSortOrder(it.role) }

        val state = RoomState(
            roomCode = fixedRoomId,
            roomName = coupleRoomTitle,
            isPublic = false,
            isCoupleRoom = true,
            allowedUserIds = allowed,
            hostId = resolvedHostId,
            localUserId = myUid,
            permissions = RoomPermissions(
                everyoneCanPause = true,
                everyoneCanAddMedia = true,
                everyoneCanChat = true,
                everyoneCanSpeak = true
            ),
            mediaSource = existingMediaSource,
            isPlaying = existingIsPlaying,
            positionMs = existingPositionMs.coerceAtLeast(0L),
            participants = mergedParticipants
        )

        roomRegistry[fixedRoomId] = state
        _roomState.value = state
        return Result.success(state)
    }

    override fun updateHostId(newHostId: String) {
        val current = _roomState.value ?: return
        if (newHostId.isBlank()) return
        val updatedParticipants = current.participants.map { p ->
            when {
                p.id == newHostId -> p.copy(role = ParticipantRole.HOST)
                p.role == ParticipantRole.HOST -> p.copy(role = ParticipantRole.ADMIN)
                else -> p
            }
        }.sortedWith(compareBy<RoomParticipant> { roleSortOrder(it.role) }.thenBy { it.joinedAtMs })
        commit(current.copy(hostId = newHostId, participants = updatedParticipants))
    }

    override fun leaveRoom() {
        val current = _roomState.value ?: return
        val remaining = current.participants.filterNot { it.id == current.localUserId }
        if (remaining.isNotEmpty()) {
            roomRegistry[current.roomCode] = current.copy(participants = remaining)
        } else {
            roomRegistry.remove(current.roomCode)
        }
        _roomState.value = null
        _lastVoicePacket.value = null
    }

    override fun setMediaSource(source: RoomMediaSource): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.canLocalUserAddMedia) {
            return Result.failure(SecurityException("Você não tem permissão para colocar vídeos ou mídias."))
        }

        val updated = current.copy(
            mediaSource = source,
            isPlaying = true,
            positionMs = 0L,
            lastSyncTimestampMs = System.currentTimeMillis()
        )
        commit(updated)
        return Result.success(Unit)
    }

    override fun updatePlayback(isPlaying: Boolean, positionMs: Long): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.canLocalUserPauseVideo) {
            return Result.failure(SecurityException("Você não tem permissão para pausar ou controlar o vídeo."))
        }

        val updated = current.copy(
            isPlaying = isPlaying,
            positionMs = positionMs.coerceAtLeast(0L),
            lastSyncTimestampMs = System.currentTimeMillis()
        )
        commit(updated)
        return Result.success(Unit)
    }

    override fun updateRoomPermissions(permissions: RoomPermissions): Result<RoomPermissions> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.canLocalUserModerate) {
            return Result.failure(SecurityException("Apenas o anfitrião ou admins podem alterar as permissões."))
        }

        commit(current.copy(permissions = permissions))
        return Result.success(permissions)
    }

    override fun updateParticipantOverrides(
        participantId: String,
        overrides: ParticipantPermissionOverrides
    ): Result<RoomParticipant> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))
        val target = current.participants.firstOrNull { it.id == participantId }
            ?: return Result.failure(IllegalArgumentException("Participante não encontrado."))

        if (!current.canLocalUserModerateTarget(target)) {
            return Result.failure(SecurityException("Você não pode modificar este participante."))
        }

        val updatedParticipant = target.copy(permissions = overrides)
        val updatedList = current.participants.map {
            if (it.id == participantId) updatedParticipant else it
        }
        commit(current.copy(participants = updatedList))
        return Result.success(updatedParticipant)
    }

    override fun setParticipantAdminRole(
        participantId: String,
        makeAdmin: Boolean
    ): Result<RoomParticipant> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.isLocalUserHost) {
            return Result.failure(SecurityException("Apenas o anfitrião pode definir administradores."))
        }
        val target = current.participants.firstOrNull { it.id == participantId }
            ?: return Result.failure(IllegalArgumentException("Participante não encontrado."))
        if (target.id == current.hostId || target.role == ParticipantRole.HOST) {
            return Result.failure(IllegalArgumentException("Não é possível alterar o cargo do anfitrião."))
        }

        val updatedParticipant = target.copy(
            role = if (makeAdmin) ParticipantRole.ADMIN else ParticipantRole.GUEST
        )
        val updatedList = current.participants
            .map { if (it.id == participantId) updatedParticipant else it }
            .sortedBy { roleSortOrder(it.role) }
        commit(current.copy(participants = updatedList))
        return Result.success(updatedParticipant)
    }

    override fun banParticipant(participantId: String): Result<BannedUser> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))
        val target = current.participants.firstOrNull { it.id == participantId }
            ?: return Result.failure(IllegalArgumentException("Participante não encontrado."))

        if (!current.canLocalUserModerateTarget(target)) {
            return Result.failure(SecurityException("Você não pode banir este participante."))
        }

        val bannedRecord = BannedUser(id = target.id, name = target.name)
        val updated = current.copy(
            participants = current.participants.filterNot { it.id == participantId },
            bannedUserIds = current.bannedUserIds + target.id,
            bannedUsers = current.bannedUsers.filterNot { it.id == target.id } + bannedRecord
        )
        commit(updated)
        return Result.success(bannedRecord)
    }

    override fun unbanParticipant(participantId: String): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.canLocalUserModerate) {
            return Result.failure(SecurityException("Apenas o anfitrião ou admins podem desbanir."))
        }

        val updated = current.copy(
            bannedUserIds = current.bannedUserIds - participantId,
            bannedUsers = current.bannedUsers.filterNot { it.id == participantId }
        )
        commit(updated)
        return Result.success(Unit)
    }

    override fun setLocalSpeaking(isSpeaking: Boolean, voiceLevel: Float) {
        val current = _roomState.value ?: return
        val updated = current.copy(
            participants = current.participants.map { participant ->
                if (participant.id == current.localUserId) {
                    participant.copy(
                        isSpeaking = isSpeaking,
                        voiceLevel = if (isSpeaking) voiceLevel else 0f
                    )
                } else {
                    participant
                }
            }
        )
        commit(updated)
    }

    override fun publishVoicePacket(pcmBytes: ByteArray, level: Float) {
        val current = _roomState.value ?: return
        val sender = current.localParticipant ?: return
        _lastVoicePacket.value = VoicePacketEnvelope(
            senderId = sender.id,
            senderName = sender.name,
            byteCount = pcmBytes.size,
            rmsLevel = level
        )
        val updated = current.copy(
            participants = current.participants.map { p ->
                if (p.id == sender.id) p.copy(isSpeaking = true, voiceLevel = level) else p
            }
        )
        _roomState.value = updated
    }

    override fun upsertRemoteParticipant(
        id: String,
        name: String,
        role: ParticipantRole,
        avatarColor: String
    ) {
        val current = _roomState.value ?: return
        if (id == current.localUserId || id in current.bannedUserIds) return

        val existing = current.participants.firstOrNull { it.id == id }
        val resolvedRole = when {
            id == current.hostId || role == ParticipantRole.HOST -> ParticipantRole.HOST
            existing != null -> existing.role
            else -> role
        }

        val remote = RoomParticipant(
            id = id,
            name = name.ifBlank { existing?.name ?: "Participante" },
            avatarColor = existing?.avatarColor ?: avatarColor,
            role = resolvedRole,
            permissions = existing?.permissions ?: ParticipantPermissionOverrides(),
            isSpeaking = existing?.isSpeaking ?: false,
            voiceLevel = existing?.voiceLevel ?: 0f,
            isLocalUser = false,
            joinedAtMs = existing?.joinedAtMs ?: System.currentTimeMillis()
        )

        val newHostId = if (resolvedRole == ParticipantRole.HOST && !current.isLocalUserHost) id else current.hostId
        val updatedList = (current.participants.filterNot { it.id == id } + remote)
            .distinctBy { it.id }
            .sortedBy { roleSortOrder(it.role) }

        commit(current.copy(hostId = newHostId, participants = updatedList))
    }

    override fun removeRemoteParticipant(id: String) {
        val current = _roomState.value ?: return
        if (id == current.localUserId) return
        commit(current.copy(participants = current.participants.filterNot { it.id == id }))
    }

    override fun applyRemoteMediaSource(source: RoomMediaSource) {
        val current = _roomState.value ?: return
        commit(
            current.copy(
                mediaSource = source,
                isPlaying = true,
                positionMs = 0L,
                lastSyncTimestampMs = System.currentTimeMillis()
            )
        )
    }

    override fun applyRemotePlayback(isPlaying: Boolean, positionMs: Long) {
        val current = _roomState.value ?: return
        commit(
            current.copy(
                isPlaying = isPlaying,
                positionMs = positionMs.coerceAtLeast(0L),
                lastSyncTimestampMs = System.currentTimeMillis()
            )
        )
    }

    override fun applyRemotePermissions(permissions: RoomPermissions) {
        val current = _roomState.value ?: return
        commit(current.copy(permissions = permissions))
    }

    override fun applyRemoteSpeakingState(
        participantId: String,
        name: String,
        isSpeaking: Boolean,
        voiceLevel: Float
    ) {
        val current = _roomState.value ?: return
        val exists = current.participants.any { it.id == participantId }
        val updatedList = if (exists) {
            current.participants.map { p ->
                if (p.id == participantId) {
                    p.copy(isSpeaking = isSpeaking, voiceLevel = if (isSpeaking) voiceLevel else 0f)
                } else {
                    p
                }
            }
        } else {
            current.participants
        }
        _roomState.value = current.copy(participants = updatedList)
    }

    override fun applyRemoteRoomDocument(
        remoteRoomName: String,
        remoteIsPublic: Boolean,
        remoteHostId: String,
        permissions: RoomPermissions,
        isPlaying: Boolean,
        positionMs: Long,
        mediaSource: RoomMediaSource?,
        remoteParticipants: List<RoomParticipant>,
        remoteBannedUsers: List<BannedUser>
    ) {
        val current = _roomState.value ?: return
        val resolvedHostId = remoteHostId.ifBlank { current.hostId }
        val localSelf = current.localParticipant

        val byId = linkedMapOf<String, RoomParticipant>()
        remoteParticipants.forEach { p ->
            // Na sala exclusiva do casal, aceita somente os 2 parceiros permitidos
            if (current.isCoupleRoom && current.allowedUserIds.isNotEmpty() && p.id !in current.allowedUserIds) {
                return@forEach
            }
            val fixedRole = if (p.id == resolvedHostId) ParticipantRole.HOST else p.role
            byId[p.id] = p.copy(
                role = fixedRole,
                isLocalUser = p.id == current.localUserId
            )
        }
        if (localSelf != null && current.localUserId !in byId) {
            val fixedLocalRole = if (current.localUserId == resolvedHostId) ParticipantRole.HOST else localSelf.role
            byId[current.localUserId] = localSelf.copy(role = fixedLocalRole, isLocalUser = true)
        }

        val mergedParticipants = byId.values
            .sortedWith(compareBy<RoomParticipant> { roleSortOrder(it.role) }.thenBy { it.joinedAtMs })
            .let { list -> if (current.isCoupleRoom) list.take(2) else list }

        val resolvedMedia = when {
            mediaSource == null -> current.mediaSource
            mediaSource.type == MediaSourceType.LOCAL_HTTP && mediaSource.url.isBlank() -> current.mediaSource
            else -> mediaSource
        }

        commit(
            current.copy(
                roomName = remoteRoomName.ifBlank { current.roomName },
                isPublic = remoteIsPublic,
                hostId = resolvedHostId,
                permissions = permissions,
                isPlaying = isPlaying,
                positionMs = positionMs.coerceAtLeast(0L),
                mediaSource = resolvedMedia,
                participants = mergedParticipants,
                bannedUserIds = remoteBannedUsers.map { it.id }.toSet(),
                bannedUsers = remoteBannedUsers,
                lastSyncTimestampMs = System.currentTimeMillis()
            )
        )
    }

    private fun commit(state: RoomState) {
        roomRegistry[state.roomCode] = state
        _roomState.value = state
    }

    private fun roleSortOrder(role: ParticipantRole): Int = when (role) {
        ParticipantRole.HOST -> 0
        ParticipantRole.ADMIN -> 1
        ParticipantRole.GUEST -> 2
    }

    private fun generateSixDigitCode(): String {
        repeat(20) {
            val candidate = (100_000 + random.nextInt(900_000)).toString()
            if (candidate !in roomRegistry) return candidate
        }
        return (100_000 + random.nextInt(900_000)).toString()
    }
}
