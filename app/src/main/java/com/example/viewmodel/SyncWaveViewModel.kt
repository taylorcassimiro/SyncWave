package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.ExoPlayer
import com.example.audio.AudioRouteMonitor
import com.example.audio.AudioRouteState
import com.example.audio.PttTelemetryState
import com.example.audio.PushToTalkRecorder
import com.example.data.BannedUser
import com.example.data.DetectedWebStream
import com.example.data.LocalRoomSyncRepository
import com.example.data.MediaSourceType
import com.example.data.ParticipantRole
import com.example.data.PrivateNote
import com.example.data.RoomMediaSource
import com.example.data.RoomState
import com.example.data.RoomSyncRepository
import com.example.data.VoicePacketEnvelope
import com.example.media.LocalMediaHttpServer
import com.example.media.LocalMediaServerState
import com.example.p2p.FirebaseRtdbRoomClient
import com.example.p2p.P2pInboundEvent
import com.example.p2p.P2pProtocol
import com.example.p2p.P2pSessionSnapshot
import com.example.p2p.RemoteRoomDocument
import com.example.p2p.SyncWaveP2pSessionManager
import com.example.service.PlaybackSnapshot
import com.example.service.SyncWavePlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

enum class RoomTab {
    PLAYER,
    BROWSER,
    PRIVATE_SPACE,
    ROOM_SETTINGS
}

data class SyncWaveUiState(
    val userNickname: String = "Você",
    val joinCodeInput: String = "",
    val p2pSession: P2pSessionSnapshot = P2pSessionSnapshot(),
    val roomState: RoomState? = null,
    val playback: PlaybackSnapshot = PlaybackSnapshot(),
    val localServer: LocalMediaServerState = LocalMediaServerState(),
    val pttTelemetry: PttTelemetryState = PttTelemetryState(),
    val audioRoute: AudioRouteState = AudioRouteState(),
    val lastVoicePacket: VoicePacketEnvelope? = null,
    val activeTab: RoomTab = RoomTab.PLAYER,
    val isFullscreen: Boolean = false,
    val isVideoZoomFill: Boolean = true,
    val browserCurrentUrl: String = "https://www.google.com",
    val detectedStreams: List<DetectedWebStream> = emptyList(),
    val privateNotes: List<PrivateNote> = emptyList(),
    val privateNoteDraft: String = "",
    val snackbarMessage: String? = null
)

class SyncWaveViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RoomSyncRepository = LocalRoomSyncRepository()
    private val localHttpServer = LocalMediaHttpServer(application)
    private val pttRecorder = PushToTalkRecorder(application)
    private val audioRouteMonitor = AudioRouteMonitor(application)
    private val rtdbRoomClient = FirebaseRtdbRoomClient()
    private val p2pSessionManager = SyncWaveP2pSessionManager(application)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private var playbackService: SyncWavePlaybackService? = null
    private var playbackCollectJob: Job? = null
    private val remoteVoiceDecayJobs = ConcurrentHashMap<String, Job>()
    private var lastAppliedRemoteUpdateAtMs: Long = 0L

    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val exoPlayer: StateFlow<ExoPlayer?> = _playerFlow.asStateFlow()

    private val _uiState = MutableStateFlow(SyncWaveUiState())
    val uiState: StateFlow<SyncWaveUiState> = _uiState.asStateFlow()

    init {
        audioRouteMonitor.start()

        viewModelScope.launch {
            repository.roomState.collect { room ->
                _uiState.update { it.copy(roomState = room) }
            }
        }
        viewModelScope.launch {
            repository.lastVoicePacket.collect { packet ->
                _uiState.update { it.copy(lastVoicePacket = packet) }
            }
        }
        viewModelScope.launch {
            localHttpServer.state.collect { server ->
                _uiState.update { it.copy(localServer = server) }
            }
        }
        viewModelScope.launch {
            pttRecorder.telemetry.collect { ptt ->
                _uiState.update { it.copy(pttTelemetry = ptt) }
            }
        }
        viewModelScope.launch {
            audioRouteMonitor.routeState.collect { route ->
                _uiState.update { it.copy(audioRoute = route) }
            }
        }
        viewModelScope.launch {
            p2pSessionManager.snapshot.collect { snap ->
                _uiState.update { it.copy(p2pSession = snap) }
            }
        }
        viewModelScope.launch {
            p2pSessionManager.events.collect { event ->
                handleP2pInboundEvent(event)
            }
        }
        viewModelScope.launch {
            rtdbRoomClient.remoteRoomUpdates.collect { doc ->
                handleRemoteRoomDocument(doc)
            }
        }
    }

    fun attachPlaybackService(service: SyncWavePlaybackService) {
        playbackService = service
        _playerFlow.value = service.player

        playbackCollectJob?.cancel()
        playbackCollectJob = viewModelScope.launch {
            service.snapshot.collect { snap ->
                _uiState.update { it.copy(playback = snap) }
            }
        }

        val currentMedia = _uiState.value.roomState?.mediaSource
        if (currentMedia != null && currentMedia.url.isNotBlank() && service.snapshot.value.mediaUrl == null) {
            service.loadMedia(currentMedia.url, currentMedia.title, playWhenReady = false)
        }
    }

    fun detachPlaybackService() {
        playbackCollectJob?.cancel()
        playbackCollectJob = null
        playbackService = null
        _playerFlow.value = null
    }

    fun updateNickname(name: String) {
        _uiState.update { it.copy(userNickname = name.take(24)) }
    }

    fun updateJoinCode(code: String) {
        val filtered = code.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(joinCodeInput = filtered) }
    }

    fun createRoom() {
        val name = _uiState.value.userNickname.ifBlank { "Anfitrião" }
        lastAppliedRemoteUpdateAtMs = 0L
        repository.createRoom(name)
            .onSuccess { room ->
                rtdbRoomClient.publishInitialRoom(room)
                p2pSessionManager.startSession(
                    roomCode = room.roomCode,
                    userId = room.localUserId,
                    userName = name,
                    isHost = true,
                    transport = rtdbRoomClient
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        isFullscreen = false,
                        snackbarMessage = "Sala ${room.roomCode} criada! Compartilhe o código."
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Erro ao criar sala.")
            }
    }

    fun joinRoom() {
        val code = _uiState.value.joinCodeInput
        val name = _uiState.value.userNickname.ifBlank { "Convidado" }
        lastAppliedRemoteUpdateAtMs = 0L
        repository.joinRoom(code, name)
            .onSuccess { room ->
                room.localParticipant?.let { self ->
                    rtdbRoomClient.upsertParticipant(room.roomCode, self)
                }
                p2pSessionManager.startSession(
                    roomCode = room.roomCode,
                    userId = room.localUserId,
                    userName = name,
                    isHost = false,
                    transport = rtdbRoomClient
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        isFullscreen = false,
                        snackbarMessage = "Conectado à sala ${room.roomCode} como Convidado."
                    )
                }
                room.mediaSource?.takeIf { it.url.isNotBlank() }?.let { media ->
                    playbackService?.loadMedia(
                        url = media.url,
                        title = media.title,
                        playWhenReady = room.isPlaying,
                        startPositionMs = room.positionMs
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Não foi possível entrar na sala.")
            }
    }

    fun leaveRoom() {
        val room = _uiState.value.roomState
        stopPushToTalk()
        if (room != null) {
            rtdbRoomClient.removeParticipant(room.roomCode, room.localUserId)
        }
        p2pSessionManager.stopSession()
        playbackService?.clearMedia()
        localHttpServer.stop()
        repository.leaveRoom()
        remoteVoiceDecayJobs.values.forEach { it.cancel() }
        remoteVoiceDecayJobs.clear()
        _uiState.update {
            it.copy(
                isFullscreen = false,
                activeTab = RoomTab.PLAYER,
                detectedStreams = emptyList()
            )
        }
    }

    fun selectTab(tab: RoomTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun enterFullscreen() {
        _uiState.update { it.copy(isFullscreen = true) }
    }

    fun exitFullscreen(goToPrivateTab: Boolean = false) {
        _uiState.update {
            it.copy(
                isFullscreen = false,
                activeTab = if (goToPrivateTab) RoomTab.PRIVATE_SPACE else it.activeTab
            )
        }
    }

    fun toggleVideoResizeMode() {
        _uiState.update { it.copy(isVideoZoomFill = !it.isVideoZoomFill) }
    }

    fun onLocalFilePicked(uri: Uri) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserControlMedia) {
            showMessage("Controles bloqueados pelo anfitrião.")
            return
        }

        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        val serverInfo = localHttpServer.serveFile(uri)
        if (!serverInfo.isRunning || serverInfo.loopbackUrl.isBlank()) {
            showMessage("Não foi possível iniciar o servidor local.")
            return
        }

        val addedBy = room.localParticipant?.name ?: _uiState.value.userNickname
        val source = RoomMediaSource(
            url = serverInfo.loopbackUrl,
            lanShareUrl = serverInfo.lanUrl,
            title = serverInfo.fileName,
            type = MediaSourceType.LOCAL_HTTP,
            mimeType = serverInfo.mimeType,
            addedByName = addedBy
        )

        repository.setMediaSource(source)
            .onSuccess {
                playbackService?.loadMedia(source.url, source.title, playWhenReady = true)
                rtdbRoomClient.patchMediaSource(
                    roomId = room.roomCode,
                    source = source,
                    isP2pLocal = true,
                    updatedBy = room.localUserId
                )
                p2pSessionManager.publishLocalFileForP2p(
                    uri = uri,
                    fileName = serverInfo.fileName,
                    mimeType = serverInfo.mimeType,
                    fileSize = serverInfo.fileSizeBytes,
                    addedByName = addedBy
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        snackbarMessage = "Transmitindo arquivo local em sincronia P2P"
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Sem permissão para trocar a mídia.")
            }
    }

    fun loadDirectMediaUrl(rawUrl: String, customTitle: String? = null) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserControlMedia) {
            showMessage("Controles bloqueados pelo anfitrião.")
            return
        }

        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            showMessage("Informe um link válido começando com http:// ou https://")
            return
        }

        val inferredTitle = customTitle?.takeIf { it.isNotBlank() }
            ?: inferTitleFromUrl(trimmed)
        val mime = inferMimeType(trimmed)
        val addedBy = room.localParticipant?.name ?: _uiState.value.userNickname

        val source = RoomMediaSource(
            url = trimmed,
            title = inferredTitle,
            type = MediaSourceType.WEB_STREAM,
            mimeType = mime,
            addedByName = addedBy
        )

        repository.setMediaSource(source)
            .onSuccess {
                playbackService?.loadMedia(source.url, source.title, playWhenReady = true)
                rtdbRoomClient.patchMediaSource(
                    roomId = room.roomCode,
                    source = source,
                    isP2pLocal = false,
                    updatedBy = room.localUserId
                )
                p2pSessionManager.broadcastSyncCommand(
                    P2pProtocol.SyncCommand.ChangeMedia(
                        url = trimmed,
                        title = inferredTitle,
                        mimeType = mime,
                        fileSize = -1L,
                        isP2pLocal = false,
                        addedByName = addedBy,
                        senderId = room.localUserId
                    )
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        snackbarMessage = "Stream sincronizado na sala: $inferredTitle"
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Sem permissão para trocar a mídia.")
            }
    }

    fun onWebStreamDetected(url: String) {
        val cleanUrl = url.trim()
        val ext = extractMediaExtension(cleanUrl) ?: return
        _uiState.update { state ->
            if (state.detectedStreams.any { it.url == cleanUrl }) {
                state
            } else {
                val detected = DetectedWebStream(
                    url = cleanUrl,
                    title = inferTitleFromUrl(cleanUrl),
                    extension = ext.uppercase(Locale.US)
                )
                state.copy(
                    detectedStreams = (listOf(detected) + state.detectedStreams).take(12)
                )
            }
        }
    }

    fun updateBrowserUrl(url: String) {
        _uiState.update { it.copy(browserCurrentUrl = url) }
    }

    fun clearDetectedStreams() {
        _uiState.update { it.copy(detectedStreams = emptyList()) }
    }

    fun togglePlayPause() {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserControlMedia) {
            showMessage("Controles bloqueados pelo anfitrião.")
            return
        }

        val service = playbackService ?: return
        val snap = service.snapshot.value
        if (snap.mediaUrl == null) {
            showMessage("Escolha um arquivo local ou link de mídia primeiro.")
            return
        }

        val now = System.currentTimeMillis()
        if (snap.isPlaying) {
            service.pause()
            repository.updatePlayback(isPlaying = false, positionMs = snap.currentPositionMs)
            rtdbRoomClient.patchPlayback(room.roomCode, false, snap.currentPositionMs, room.localUserId)
            p2pSessionManager.broadcastSyncCommand(
                P2pProtocol.SyncCommand.Pause(
                    positionMs = snap.currentPositionMs,
                    timestampMs = now,
                    senderId = room.localUserId
                )
            )
        } else {
            service.play()
            repository.updatePlayback(isPlaying = true, positionMs = snap.currentPositionMs)
            rtdbRoomClient.patchPlayback(room.roomCode, true, snap.currentPositionMs, room.localUserId)
            p2pSessionManager.broadcastSyncCommand(
                P2pProtocol.SyncCommand.Play(
                    positionMs = snap.currentPositionMs,
                    timestampMs = now,
                    senderId = room.localUserId
                )
            )
        }
    }

    fun seekTo(positionMs: Long) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserControlMedia) {
            showMessage("Controles bloqueados pelo anfitrião.")
            return
        }
        val clamped = positionMs.coerceAtLeast(0L)
        val playing = _uiState.value.playback.isPlaying
        playbackService?.seekTo(clamped)
        repository.updatePlayback(isPlaying = playing, positionMs = clamped)
        rtdbRoomClient.patchPlayback(room.roomCode, playing, clamped, room.localUserId)
        p2pSessionManager.broadcastSyncCommand(
            P2pProtocol.SyncCommand.Seek(
                positionMs = clamped,
                timestampMs = System.currentTimeMillis(),
                senderId = room.localUserId
            )
        )
    }

    fun seekRelative(deltaMs: Long) {
        val current = _uiState.value.playback.currentPositionMs
        val duration = _uiState.value.playback.durationMs
        val target = if (duration > 0L) {
            (current + deltaMs).coerceIn(0L, duration)
        } else {
            (current + deltaMs).coerceAtLeast(0L)
        }
        seekTo(target)
    }

    fun setAllowGuestMediaControl(allowed: Boolean) {
        val room = _uiState.value.roomState ?: return
        repository.setAllowGuestMediaControl(allowed)
            .onSuccess {
                rtdbRoomClient.patchGuestMediaControl(room.roomCode, allowed, room.localUserId)
                p2pSessionManager.broadcastSyncCommand(
                    P2pProtocol.SyncCommand.GuestControlPolicy(
                        allowed = allowed,
                        senderId = room.localUserId
                    )
                )
            }
            .onFailure { err ->
                showMessage(err.message ?: "Apenas o anfitrião pode mudar esta opção.")
            }
    }

    fun addGuestParticipant(name: String) {
        val room = _uiState.value.roomState ?: return
        repository.addParticipant(name, ParticipantRole.GUEST)
            .onSuccess { added ->
                rtdbRoomClient.upsertParticipant(room.roomCode, added)
                showMessage("${added.name} adicionado à sala.")
            }
            .onFailure { err ->
                showMessage(err.message ?: "Erro ao adicionar participante.")
            }
    }

    fun banParticipant(participantId: String) {
        val room = _uiState.value.roomState ?: return
        val targetName = room.participants.firstOrNull { it.id == participantId }?.name ?: "Convidado"
        repository.banParticipant(participantId)
            .onSuccess {
                rtdbRoomClient.putBannedUser(
                    room.roomCode,
                    BannedUser(id = participantId, name = targetName)
                )
                p2pSessionManager.broadcastSyncCommand(
                    P2pProtocol.SyncCommand.BanUser(
                        targetUserId = participantId,
                        targetName = targetName,
                        senderId = room.localUserId
                    )
                )
                p2pSessionManager.disconnectPeer(participantId)
                showMessage("Participante banido e desconectado imediatamente.")
            }
            .onFailure { err ->
                showMessage(err.message ?: "Não foi possível banir o participante.")
            }
    }

    fun unbanParticipant(participantId: String) {
        val room = _uiState.value.roomState ?: return
        repository.unbanParticipant(participantId)
            .onSuccess {
                rtdbRoomClient.removeBannedUser(room.roomCode, participantId)
                showMessage("Usuário removido da lista de banidos.")
            }
            .onFailure { err ->
                showMessage(err.message ?: "Erro ao desbanir usuário.")
            }
    }

    fun toggleParticipantSpeakingForTest(participantId: String) {
        repository.toggleParticipantSpeaking(participantId)
    }

    fun hasRecordAudioPermission(): Boolean = pttRecorder.hasRecordPermission()

    fun startPushToTalk(): Boolean {
        val room = _uiState.value.roomState
        val started = pttRecorder.startRecording { pcmBytes, level ->
            repository.publishVoicePacket(pcmBytes, level)
            p2pSessionManager.broadcastPttVoicePacket(pcmBytes)
        }
        if (started && room != null) {
            repository.setLocalSpeaking(isSpeaking = true, voiceLevel = 0.25f)
            room.localParticipant?.let { self ->
                rtdbRoomClient.upsertParticipant(room.roomCode, self.copy(isSpeaking = true, voiceLevel = 0.5f))
            }
            p2pSessionManager.broadcastSyncCommand(
                P2pProtocol.SyncCommand.PttState(
                    senderId = room.localUserId,
                    senderName = room.localParticipant?.name ?: _uiState.value.userNickname,
                    isSpeaking = true,
                    voiceLevel = 0.5f
                )
            )
        }
        return started
    }

    fun stopPushToTalk() {
        val room = _uiState.value.roomState
        pttRecorder.stopRecording()
        repository.setLocalSpeaking(isSpeaking = false, voiceLevel = 0f)
        if (room != null) {
            room.localParticipant?.let { self ->
                rtdbRoomClient.upsertParticipant(room.roomCode, self.copy(isSpeaking = false, voiceLevel = 0f))
            }
            p2pSessionManager.broadcastSyncCommand(
                P2pProtocol.SyncCommand.PttState(
                    senderId = room.localUserId,
                    senderName = room.localParticipant?.name ?: _uiState.value.userNickname,
                    isSpeaking = false,
                    voiceLevel = 0f
                )
            )
        }
        audioRouteMonitor.refresh()
    }

    fun updatePrivateNoteDraft(text: String) {
        _uiState.update { it.copy(privateNoteDraft = text) }
    }

    fun savePrivateNote() {
        val draft = _uiState.value.privateNoteDraft.trim()
        if (draft.isEmpty()) return
        val note = PrivateNote(
            id = UUID.randomUUID().toString().take(8),
            text = draft,
            timestampLabel = timeFormat.format(Date())
        )
        _uiState.update {
            it.copy(
                privateNotes = listOf(note) + it.privateNotes,
                privateNoteDraft = ""
            )
        }
    }

    fun deletePrivateNote(noteId: String) {
        _uiState.update { state ->
            state.copy(privateNotes = state.privateNotes.filterNot { it.id == noteId })
        }
    }

    fun buildInviteShareText(): String {
        val room = _uiState.value.roomState ?: return ""
        val mediaHint = room.mediaSource?.let { "\nAssistindo agora: ${it.title}" } ?: ""
        return "Entre na minha sala no SyncWave!\nCódigo da sala: ${room.roomCode}$mediaHint\nÁudio Hi-Fi Bluetooth A2DP + Streaming P2P."
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun handleRemoteRoomDocument(doc: RemoteRoomDocument) {
        val room = _uiState.value.roomState ?: return

        // Enforce ban immediately if local user appears in /rooms/{roomId}/banned
        if (doc.bannedUsers.any { it.id == room.localUserId }) {
            leaveRoom()
            showMessage("Você foi banido da sala pelo anfitrião.")
            return
        }

        repository.applyRemoteRoomDocument(
            remoteHostId = doc.hostId,
            allowGuestMediaControl = doc.allowGuestMediaControl,
            isPlaying = doc.isPlaying,
            positionMs = doc.positionMs,
            mediaSource = doc.mediaSource,
            remoteParticipants = doc.participants,
            remoteBannedUsers = doc.bannedUsers
        )

        // Apply playback/media updates sent by another participant via /rooms/{roomId}.json
        if (doc.updatedBy.isNotBlank() &&
            doc.updatedBy != room.localUserId &&
            doc.updatedAtMs > lastAppliedRemoteUpdateAtMs
        ) {
            lastAppliedRemoteUpdateAtMs = doc.updatedAtMs
            val service = playbackService ?: return
            val currentSnap = service.snapshot.value

            val remoteMedia = doc.mediaSource
            if (remoteMedia != null &&
                remoteMedia.type != MediaSourceType.LOCAL_HTTP &&
                remoteMedia.url.isNotBlank() &&
                remoteMedia.url != currentSnap.mediaUrl
            ) {
                service.loadMedia(
                    url = remoteMedia.url,
                    title = remoteMedia.title,
                    playWhenReady = doc.isPlaying,
                    startPositionMs = doc.positionMs
                )
            } else if (currentSnap.mediaUrl != null) {
                if (abs(currentSnap.currentPositionMs - doc.positionMs) > 1_200L) {
                    service.seekTo(doc.positionMs)
                }
                if (doc.isPlaying && !currentSnap.isPlaying) {
                    service.play()
                } else if (!doc.isPlaying && currentSnap.isPlaying) {
                    service.pause()
                }
            }
        }
    }

    private fun handleP2pInboundEvent(event: P2pInboundEvent) {
        val room = _uiState.value.roomState ?: return

        when (event) {
            is P2pInboundEvent.PeerConnected -> {
                val role = if (room.isLocalUserHost) ParticipantRole.GUEST else ParticipantRole.HOST
                repository.upsertRemoteParticipant(event.peerId, event.peerName, role)
                if (room.isLocalUserHost) {
                    p2pSessionManager.broadcastSyncCommand(
                        P2pProtocol.SyncCommand.GuestControlPolicy(
                            allowed = room.allowGuestMediaControl,
                            senderId = room.localUserId
                        )
                    )
                    room.mediaSource?.let { media ->
                        if (media.type != MediaSourceType.LOCAL_HTTP) {
                            p2pSessionManager.broadcastSyncCommand(
                                P2pProtocol.SyncCommand.ChangeMedia(
                                    url = media.url,
                                    title = media.title,
                                    mimeType = media.mimeType,
                                    fileSize = -1L,
                                    isP2pLocal = false,
                                    addedByName = media.addedByName,
                                    senderId = room.localUserId
                                )
                            )
                        }
                    }
                }
            }

            is P2pInboundEvent.PeerDisconnected -> {
                repository.removeRemoteParticipant(event.peerId)
            }

            is P2pInboundEvent.RemoteLocalFileReady -> {
                val source = RoomMediaSource(
                    url = event.localProxyUrl,
                    title = event.meta.fileName,
                    type = MediaSourceType.LOCAL_HTTP,
                    mimeType = event.meta.mimeType,
                    addedByName = event.meta.addedByName
                )
                repository.applyRemoteMediaSource(source)
                playbackService?.loadMedia(
                    url = event.localProxyUrl,
                    title = event.meta.fileName,
                    playWhenReady = true
                )
                showMessage("Streaming P2P iniciado: ${event.meta.fileName}")
            }

            is P2pInboundEvent.RemoteVoiceActivity -> {
                markRemoteParticipantSpeakingBriefly(event.senderId, event.senderName)
            }

            is P2pInboundEvent.RemoteCommand -> {
                handleRemoteSyncCommand(room, event.fromPeerId, event.command)
            }
        }
    }

    private fun handleRemoteSyncCommand(
        room: RoomState,
        fromPeerId: String,
        cmd: P2pProtocol.SyncCommand
    ) {
        val isFromHost = fromPeerId == room.hostId || !room.isLocalUserHost
        val isMediaCommandAllowed = isFromHost || room.allowGuestMediaControl

        when (cmd) {
            is P2pProtocol.SyncCommand.PeerHello -> {
                repository.upsertRemoteParticipant(
                    id = cmd.userId,
                    name = cmd.userName,
                    role = if (cmd.isHost) ParticipantRole.HOST else ParticipantRole.GUEST
                )
            }

            is P2pProtocol.SyncCommand.Play -> {
                if (!isMediaCommandAllowed) return
                playbackService?.seekTo(cmd.positionMs)
                playbackService?.play()
                repository.applyRemotePlayback(isPlaying = true, positionMs = cmd.positionMs)
                if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
            }

            is P2pProtocol.SyncCommand.Pause -> {
                if (!isMediaCommandAllowed) return
                playbackService?.seekTo(cmd.positionMs)
                playbackService?.pause()
                repository.applyRemotePlayback(isPlaying = false, positionMs = cmd.positionMs)
                if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
            }

            is P2pProtocol.SyncCommand.Seek -> {
                if (!isMediaCommandAllowed) return
                playbackService?.seekTo(cmd.positionMs)
                repository.applyRemotePlayback(
                    isPlaying = _uiState.value.playback.isPlaying,
                    positionMs = cmd.positionMs
                )
                if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
            }

            is P2pProtocol.SyncCommand.ChangeMedia -> {
                if (!isMediaCommandAllowed) return
                if (!cmd.isP2pLocal && cmd.url.isNotBlank()) {
                    val source = RoomMediaSource(
                        url = cmd.url,
                        title = cmd.title,
                        type = MediaSourceType.WEB_STREAM,
                        mimeType = cmd.mimeType,
                        addedByName = cmd.addedByName
                    )
                    repository.applyRemoteMediaSource(source)
                    playbackService?.loadMedia(cmd.url, cmd.title, playWhenReady = true)
                    if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
                }
            }

            is P2pProtocol.SyncCommand.GuestControlPolicy -> {
                if (!room.isLocalUserHost) {
                    repository.applyRemoteGuestControlPolicy(cmd.allowed)
                }
            }

            is P2pProtocol.SyncCommand.BanUser -> {
                if (cmd.targetUserId == room.localUserId) {
                    leaveRoom()
                    showMessage("Você foi banido da sala pelo anfitrião.")
                } else {
                    repository.removeRemoteParticipant(cmd.targetUserId)
                }
            }

            is P2pProtocol.SyncCommand.PttState -> {
                repository.applyRemoteSpeakingState(
                    participantId = cmd.senderId,
                    name = cmd.senderName,
                    isSpeaking = cmd.isSpeaking,
                    voiceLevel = cmd.voiceLevel
                )
            }
        }
    }

    private fun markRemoteParticipantSpeakingBriefly(senderId: String, senderName: String) {
        repository.applyRemoteSpeakingState(senderId, senderName, isSpeaking = true, voiceLevel = 0.7f)
        remoteVoiceDecayJobs.remove(senderId)?.cancel()
        remoteVoiceDecayJobs[senderId] = viewModelScope.launch {
            delay(500L)
            repository.applyRemoteSpeakingState(senderId, senderName, isSpeaking = false, voiceLevel = 0f)
            remoteVoiceDecayJobs.remove(senderId)
        }
    }

    private fun extractMediaExtension(url: String): String? {
        val clean = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        val extensions = listOf(".m3u8", ".mp4", ".mp3", ".webm", ".mkv", ".m4a", ".aac", ".ogg")
        val matched = extensions.firstOrNull { clean.endsWith(it) }
        if (matched != null) return matched.removePrefix(".")
        val lowerFull = url.lowercase(Locale.US)
        return when {
            lowerFull.contains(".m3u8") -> "m3u8"
            lowerFull.contains(".mp4") -> "mp4"
            lowerFull.contains(".mp3") -> "mp3"
            lowerFull.contains(".webm") -> "webm"
            else -> null
        }
    }

    private fun inferTitleFromUrl(url: String): String {
        val segment = runCatching {
            Uri.parse(url).lastPathSegment
        }.getOrNull()
        return segment
            ?.substringBefore('?')
            ?.takeIf { it.isNotBlank() && it.length <= 64 }
            ?: "Stream Web"
    }

    private fun inferMimeType(url: String): String {
        val lower = url.lowercase(Locale.US)
        return when {
            lower.contains(".m3u8") -> "application/x-mpegURL"
            lower.contains(".mp3") -> "audio/mpeg"
            lower.contains(".webm") -> "video/webm"
            lower.contains(".mkv") -> "video/x-matroska"
            else -> "video/mp4"
        }
    }

    override fun onCleared() {
        pttRecorder.stopRecording()
        audioRouteMonitor.stop()
        localHttpServer.stop()
        rtdbRoomClient.disconnect()
        p2pSessionManager.release()
        super.onCleared()
    }
}
