package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Clean reactive synchronization contract ready to be backed by Firebase Realtime DB,
 * Firestore, WebRTC DataChannel, or a custom WebSocket signaling server.
 */
interface RoomSyncRepository {
    val roomState: StateFlow<RoomState?>
    val lastVoicePacket: StateFlow<VoicePacketEnvelope?>

    fun createRoom(hostName: String): Result<RoomState>
    fun joinRoom(roomCode: String, userName: String, customUserId: String? = null): Result<RoomState>
    fun leaveRoom()

    fun setMediaSource(source: RoomMediaSource): Result<Unit>
    fun updatePlayback(isPlaying: Boolean, positionMs: Long): Result<Unit>

    fun setAllowGuestMediaControl(allowed: Boolean): Result<Unit>
    fun addParticipant(name: String, role: ParticipantRole = ParticipantRole.GUEST): Result<RoomParticipant>
    fun banParticipant(participantId: String): Result<Unit>
    fun unbanParticipant(participantId: String): Result<Unit>

    fun setLocalSpeaking(isSpeaking: Boolean, voiceLevel: Float)
    fun toggleParticipantSpeaking(participantId: String)
    fun publishVoicePacket(pcmBytes: ByteArray, level: Float)

    // Remote P2P sync state mutators invoked when WebRTC DataChannel commands arrive
    fun upsertRemoteParticipant(id: String, name: String, role: ParticipantRole)
    fun removeRemoteParticipant(id: String)
    fun applyRemoteMediaSource(source: RoomMediaSource)
    fun applyRemotePlayback(isPlaying: Boolean, positionMs: Long)
    fun applyRemoteGuestControlPolicy(allowed: Boolean)
    fun applyRemoteSpeakingState(participantId: String, name: String, isSpeaking: Boolean, voiceLevel: Float)
    fun applyRemoteRoomDocument(
        remoteHostId: String,
        allowGuestMediaControl: Boolean,
        isPlaying: Boolean,
        positionMs: Long,
        mediaSource: RoomMediaSource?,
        remoteParticipants: List<RoomParticipant>,
        remoteBannedUsers: List<BannedUser>
    )
}

/**
 * Fully functional reactive implementation of [RoomSyncRepository] that works both locally
 * and synchronized across remote devices via WebRTC DataChannels.
 */
class LocalRoomSyncRepository : RoomSyncRepository {

    private val random = SecureRandom()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val roomRegistry = mutableMapOf<String, RoomState>()

    private val _roomState = MutableStateFlow<RoomState?>(null)
    override val roomState: StateFlow<RoomState?> = _roomState.asStateFlow()

    private val _lastVoicePacket = MutableStateFlow<VoicePacketEnvelope?>(null)
    override val lastVoicePacket: StateFlow<VoicePacketEnvelope?> = _lastVoicePacket.asStateFlow()

    override fun createRoom(hostName: String): Result<RoomState> {
        val cleanName = hostName.trim().ifBlank { "Anfitrião" }
        val code = generateSixDigitCode()
        val hostId = "user_${UUID.randomUUID().toString().take(8)}"

        val host = RoomParticipant(
            id = hostId,
            name = cleanName,
            role = ParticipantRole.HOST,
            isLocalUser = true
        )

        val state = RoomState(
            roomCode = code,
            hostId = hostId,
            localUserId = hostId,
            allowGuestMediaControl = false,
            participants = listOf(host),
            syncEvents = listOf(
                newEvent("Sala $code criada por $cleanName (A2DP Hi-Fi + WebRTC P2P)")
            )
        )

        roomRegistry[code] = state
        _roomState.value = state
        return Result.success(state)
    }

    override fun joinRoom(
        roomCode: String,
        userName: String,
        customUserId: String?
    ): Result<RoomState> {
        val sanitizedCode = roomCode.filter { it.isDigit() }
        if (sanitizedCode.length != 6) {
            return Result.failure(IllegalArgumentException("Digite um código válido de 6 dígitos."))
        }

        val cleanName = userName.trim().ifBlank { "Convidado" }
        val guestId = customUserId ?: "guest_${UUID.randomUUID().toString().take(8)}"

        val existing = roomRegistry[sanitizedCode]
        if (existing != null) {
            if (guestId in existing.bannedUserIds) {
                return Result.failure(SecurityException("Você foi banido desta sala pelo anfitrião."))
            }

            val updatedParticipants = existing.participants
                .map { it.copy(isLocalUser = false) }
                .filterNot { it.id == guestId } +
                RoomParticipant(
                    id = guestId,
                    name = cleanName,
                    role = ParticipantRole.GUEST,
                    isLocalUser = true
                )

            val joinedState = existing.copy(
                localUserId = guestId,
                participants = updatedParticipants,
                syncEvents = (listOf(newEvent("$cleanName entrou na sala")) + existing.syncEvents).take(25)
            )
            roomRegistry[sanitizedCode] = joinedState
            _roomState.value = joinedState
            return Result.success(joinedState)
        }

        val remoteHostId = "host_$sanitizedCode"
        val host = RoomParticipant(
            id = remoteHostId,
            name = "Anfitrião #$sanitizedCode",
            role = ParticipantRole.HOST,
            isLocalUser = false
        )
        val guest = RoomParticipant(
            id = guestId,
            name = cleanName,
            role = ParticipantRole.GUEST,
            isLocalUser = true
        )

        val state = RoomState(
            roomCode = sanitizedCode,
            hostId = remoteHostId,
            localUserId = guestId,
            allowGuestMediaControl = false,
            participants = listOf(host, guest),
            syncEvents = listOf(
                newEvent("$cleanName conectou à sala $sanitizedCode como Convidado")
            )
        )
        roomRegistry[sanitizedCode] = state
        _roomState.value = state
        return Result.success(state)
    }

    override fun leaveRoom() {
        val current = _roomState.value ?: return
        val remaining = current.participants.filterNot { it.id == current.localUserId }
        if (remaining.isNotEmpty()) {
            roomRegistry[current.roomCode] = current.copy(participants = remaining)
        }
        _roomState.value = null
        _lastVoicePacket.value = null
    }

    override fun setMediaSource(source: RoomMediaSource): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.canLocalUserControlMedia) {
            return Result.failure(SecurityException("Controles bloqueados pelo anfitrião."))
        }

        val updated = current.copy(
            mediaSource = source,
            isPlaying = true,
            positionMs = 0L,
            lastSyncTimestampMs = System.currentTimeMillis(),
            syncEvents = (listOf(newEvent("${source.addedByName} carregou: ${source.title}")) + current.syncEvents).take(25)
        )
        commit(updated)
        return Result.success(Unit)
    }

    override fun updatePlayback(isPlaying: Boolean, positionMs: Long): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.canLocalUserControlMedia) {
            return Result.failure(SecurityException("Controles bloqueados pelo anfitrião."))
        }

        val updated = current.copy(
            isPlaying = isPlaying,
            positionMs = positionMs.coerceAtLeast(0L),
            lastSyncTimestampMs = System.currentTimeMillis()
        )
        commit(updated)
        return Result.success(Unit)
    }

    override fun setAllowGuestMediaControl(allowed: Boolean): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.isLocalUserHost) {
            return Result.failure(SecurityException("Apenas o anfitrião pode alterar permissões."))
        }

        val eventMsg = if (allowed) {
            "Convidados agora podem pausar e trocar a mídia"
        } else {
            "Controles de mídia restritos ao anfitrião"
        }
        val updated = current.copy(
            allowGuestMediaControl = allowed,
            syncEvents = (listOf(newEvent(eventMsg)) + current.syncEvents).take(25)
        )
        commit(updated)
        return Result.success(Unit)
    }

    override fun addParticipant(name: String, role: ParticipantRole): Result<RoomParticipant> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Informe o nome do participante."))
        }

        val id = "member_${UUID.randomUUID().toString().take(8)}"
        if (id in current.bannedUserIds) {
            return Result.failure(SecurityException("Usuário está na lista de banidos."))
        }

        val participant = RoomParticipant(
            id = id,
            name = cleanName,
            role = role,
            isLocalUser = false
        )
        val updated = current.copy(
            participants = current.participants + participant,
            syncEvents = (listOf(newEvent("$cleanName entrou na sala")) + current.syncEvents).take(25)
        )
        commit(updated)
        return Result.success(participant)
    }

    override fun banParticipant(participantId: String): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.isLocalUserHost) {
            return Result.failure(SecurityException("Apenas o anfitrião pode banir participantes."))
        }
        if (participantId == current.hostId) {
            return Result.failure(IllegalArgumentException("Não é possível banir o anfitrião."))
        }

        val target = current.participants.firstOrNull { it.id == participantId }
            ?: return Result.failure(IllegalArgumentException("Participante não encontrado."))

        val bannedRecord = BannedUser(id = target.id, name = target.name)
        val updated = current.copy(
            participants = current.participants.filterNot { it.id == participantId },
            bannedUserIds = current.bannedUserIds + target.id,
            bannedUsers = current.bannedUsers.filterNot { it.id == target.id } + bannedRecord,
            syncEvents = (listOf(newEvent("${target.name} foi banido e removido da sala")) + current.syncEvents).take(25)
        )
        commit(updated)
        return Result.success(Unit)
    }

    override fun unbanParticipant(participantId: String): Result<Unit> {
        val current = _roomState.value
            ?: return Result.failure(IllegalStateException("Nenhuma sala ativa."))

        if (!current.isLocalUserHost) {
            return Result.failure(SecurityException("Apenas o anfitrião pode desbanir."))
        }

        val target = current.bannedUsers.firstOrNull { it.id == participantId }
        val updated = current.copy(
            bannedUserIds = current.bannedUserIds - participantId,
            bannedUsers = current.bannedUsers.filterNot { it.id == participantId },
            syncEvents = if (target != null) {
                (listOf(newEvent("${target.name} foi removido da lista de banidos")) + current.syncEvents).take(25)
            } else {
                current.syncEvents
            }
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

    override fun toggleParticipantSpeaking(participantId: String) {
        val current = _roomState.value ?: return
        val updated = current.copy(
            participants = current.participants.map { participant ->
                if (participant.id == participantId) {
                    val nextSpeaking = !participant.isSpeaking
                    participant.copy(
                        isSpeaking = nextSpeaking,
                        voiceLevel = if (nextSpeaking) 0.72f else 0f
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

    override fun upsertRemoteParticipant(id: String, name: String, role: ParticipantRole) {
        val current = _roomState.value ?: return
        if (id == current.localUserId || id in current.bannedUserIds) return

        val filtered = if (role == ParticipantRole.HOST) {
            // Replace synthetic placeholder host once real remote Host says hello
            current.participants.filterNot { it.id == "host_${current.roomCode}" || it.id == id }
        } else {
            current.participants.filterNot { it.id == id }
        }

        val remote = RoomParticipant(
            id = id,
            name = name.ifBlank { if (role == ParticipantRole.HOST) "Anfitrião" else "Convidado" },
            role = role,
            isLocalUser = false
        )

        val newHostId = if (role == ParticipantRole.HOST && !current.isLocalUserHost) id else current.hostId
        val wasPresent = current.participants.any { it.id == id }
        val events = if (wasPresent) {
            current.syncEvents
        } else {
            (listOf(newEvent("${remote.name} conectado via WebRTC P2P")) + current.syncEvents).take(25)
        }

        commit(
            current.copy(
                hostId = newHostId,
                participants = if (role == ParticipantRole.HOST) listOf(remote) + filtered else filtered + remote,
                syncEvents = events
            )
        )
    }

    override fun removeRemoteParticipant(id: String) {
        val current = _roomState.value ?: return
        val target = current.participants.firstOrNull { it.id == id && !it.isLocalUser } ?: return
        commit(
            current.copy(
                participants = current.participants.filterNot { it.id == id },
                syncEvents = (listOf(newEvent("${target.name} desconectou")) + current.syncEvents).take(25)
            )
        )
    }

    override fun applyRemoteMediaSource(source: RoomMediaSource) {
        val current = _roomState.value ?: return
        commit(
            current.copy(
                mediaSource = source,
                isPlaying = true,
                positionMs = 0L,
                lastSyncTimestampMs = System.currentTimeMillis(),
                syncEvents = (listOf(newEvent("P2P: ${source.addedByName} iniciou ${source.title}")) + current.syncEvents).take(25)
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

    override fun applyRemoteGuestControlPolicy(allowed: Boolean) {
        val current = _roomState.value ?: return
        val msg = if (allowed) {
            "Anfitrião liberou controles para convidados"
        } else {
            "Anfitrião bloqueou controles para convidados"
        }
        commit(
            current.copy(
                allowGuestMediaControl = allowed,
                syncEvents = (listOf(newEvent(msg)) + current.syncEvents).take(25)
            )
        )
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
            current.participants + RoomParticipant(
                id = participantId,
                name = name,
                role = ParticipantRole.GUEST,
                isSpeaking = isSpeaking,
                voiceLevel = if (isSpeaking) voiceLevel else 0f
            )
        }
        _roomState.value = current.copy(participants = updatedList)
    }

    override fun applyRemoteRoomDocument(
        remoteHostId: String,
        allowGuestMediaControl: Boolean,
        isPlaying: Boolean,
        positionMs: Long,
        mediaSource: RoomMediaSource?,
        remoteParticipants: List<RoomParticipant>,
        remoteBannedUsers: List<BannedUser>
    ) {
        val current = _roomState.value ?: return
        val resolvedHostId = remoteHostId.ifBlank { current.hostId }
        val localSelf = current.localParticipant
        val mergedParticipants = if (remoteParticipants.isNotEmpty()) {
            val withLocalFlag = remoteParticipants.map { p ->
                p.copy(isLocalUser = p.id == current.localUserId)
            }
            if (localSelf != null && withLocalFlag.none { it.id == current.localUserId }) {
                withLocalFlag + localSelf
            } else {
                withLocalFlag
            }
        } else {
            current.participants
        }

        val resolvedMedia = when {
            mediaSource == null -> current.mediaSource
            mediaSource.type == MediaSourceType.LOCAL_HTTP && mediaSource.url.isBlank() -> current.mediaSource
            else -> mediaSource
        }

        commit(
            current.copy(
                hostId = resolvedHostId,
                allowGuestMediaControl = allowGuestMediaControl,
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

    private fun generateSixDigitCode(): String {
        repeat(20) {
            val candidate = (100_000 + random.nextInt(900_000)).toString()
            if (candidate !in roomRegistry) return candidate
        }
        return (100_000 + random.nextInt(900_000)).toString()
    }

    private fun newEvent(message: String): RoomSyncEvent {
        return RoomSyncEvent(
            id = UUID.randomUUID().toString().take(8),
            message = message,
            timestampLabel = timeFormat.format(Date())
        )
    }
}
