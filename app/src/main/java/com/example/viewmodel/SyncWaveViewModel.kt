package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.ExoPlayer
import com.example.audio.AudioRouteMonitor
import com.example.audio.AudioRouteState
import com.example.audio.PttTelemetryState
import com.example.audio.PushToTalkRecorder
import com.example.audio.RoomSoundEffects
import com.example.auth.SyncWaveAuthManager
import com.example.auth.SyncWaveFirebaseBootstrap
import com.example.auth.UserProfile
import com.example.service.ChatNotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.example.data.DetectedWebStream
import com.example.data.LocalRoomSyncRepository
import com.example.data.MediaSourceType
import com.example.data.ParticipantPermissionOverrides
import com.example.data.ParticipantRole
import com.example.data.PrivateChatMessage
import com.example.data.PublicRoomSummary
import com.example.data.RoomChatMessage
import com.example.data.RoomMediaSource
import com.example.data.RoomPermissions
import com.example.data.RoomState
import com.example.data.RoomSyncRepository
import com.example.data.PublicUserProfile
import com.example.data.SharedReactionEvent
import com.example.data.SocialRepository
import com.example.data.SocialRequest
import com.example.data.SocialSnapshot
import com.example.data.VideoResizeMode
import com.example.data.VoicePacketEnvelope
import com.example.data.buildPrivateChatId
import com.example.media.LocalMediaHttpServer
import com.example.media.LocalMediaServerState
import com.example.media.WebStreamProbe
import com.example.media.YouTubeUrlHelper
import com.example.p2p.AppNetworkConfig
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
import java.util.Collections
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

/**
 * Máquina de estados explícita e honesta de sincronização no topo da sala:
 * - NOT_SYNCED: sozinho na sala (<= 1 participante) -> Amarelo/Âmbar (#FFB35C)
 * - WAITING_MEDIA: 2+ pessoas sem mídia carregada -> Violeta suave (#C4A6FF)
 * - IN_SYNC: 2+ pessoas com mídia carregada/ativa -> Verde (#3DDC97)
 * - RECONNECTING: queda momentânea tentando reconectar -> Amarelo/Âmbar (#FFB35C)
 * - DISCONNECTED: perda persistente de rede / offline -> Vermelho alerta (#FF5D73)
 */
enum class RoomSyncBannerState {
    NOT_SYNCED,
    WAITING_MEDIA,
    IN_SYNC,
    RECONNECTING,
    DISCONNECTED
}

data class SyncWaveUiState(
    val isAuthChecking: Boolean = true,
    val currentUser: UserProfile? = null,
    val lastSavedEmail: String = "",
    val authLoading: Boolean = false,
    val authError: String? = null,
    val isSavingProfile: Boolean = false,
    val showOnboardingTutorial: Boolean = false,
    val pendingDeepLinkRoomCode: String? = null,
    val createRoomNameInput: String = "",
    val createRoomIsPublic: Boolean = false,
    val joinCodeInput: String = "",
    val publicRoomSearchQuery: String = "",
    val publicRooms: List<PublicRoomSummary> = emptyList(),
    val p2pSession: P2pSessionSnapshot = P2pSessionSnapshot(),
    val roomState: RoomState? = null,
    val playback: PlaybackSnapshot = PlaybackSnapshot(),
    val youtubeSeekCommandTick: Int = 0,
    val isNetworkConnected: Boolean = true,
    val isPersistentlyDisconnected: Boolean = false,
    val typingParticipantNames: List<String> = emptyList(),
    val localServer: LocalMediaServerState = LocalMediaServerState(),
    val pttTelemetry: PttTelemetryState = PttTelemetryState(),
    val audioRoute: AudioRouteState = AudioRouteState(),
    val lastVoicePacket: VoicePacketEnvelope? = null,
    val activeTab: RoomTab = RoomTab.PLAYER,
    val isFullscreen: Boolean = false,
    val videoResizeMode: VideoResizeMode = VideoResizeMode.FIT,
    val resizeBadgeTick: Int = 0,
    val floatingChatMessages: List<RoomChatMessage> = emptyList(),
    val sessionChatMessages: List<RoomChatMessage> = emptyList(),
    val chatDraft: String = "",
    val sharedReactions: List<SharedReactionEvent> = emptyList(),
    val daysTogetherCount: Int = 1,
    val social: SocialSnapshot = SocialSnapshot(),
    val isLoadingSocial: Boolean = false,
    val currentRoomSessionSeconds: Long = 0L,
    val privateChatThreads: Map<String, List<PrivateChatMessage>> = emptyMap(),
    val unreadPrivateCountsByChatId: Map<String, Int> = emptyMap(),
    val totalUnreadPrivateMessages: Int = 0,
    val activePrivateChatPartnerId: String? = null,
    val privateChatDraft: String = "",
    val browserCurrentUrl: String = "https://www.google.com",
    val detectedStreams: List<DetectedWebStream> = emptyList(),
    val snackbarMessage: String? = null
)

class SyncWaveViewModel(application: Application) : AndroidViewModel(application) {

    private val authManager = SyncWaveAuthManager(application)
    private val repository: RoomSyncRepository = LocalRoomSyncRepository()
    private val localHttpServer = LocalMediaHttpServer(application)
    private val webStreamProbe = WebStreamProbe()
    private val pttRecorder = PushToTalkRecorder(application)
    private val roomSoundEffects = RoomSoundEffects(application)
    private val chatNotifications = ChatNotificationHelper(application)
    private val audioRouteMonitor = AudioRouteMonitor(application)
    private val rtdbRoomClient = FirebaseRtdbRoomClient(application)
    private val socialRepository = SocialRepository(application)
    private val socialStatsPrefs = application.getSharedPreferences("syncwave_social_stats", Context.MODE_PRIVATE)
    private var roomSessionStartedAtMs: Long = 0L
    private var lastRoomTickAtMs: Long = 0L
    private var lastStatsSyncAtMs: Long = 0L
    private val p2pSessionManager = SyncWaveP2pSessionManager(application)
    private val onboardingPrefs = application.getSharedPreferences(
        "syncwave_onboarding_prefs",
        Context.MODE_PRIVATE
    )

    private var playbackService: SyncWavePlaybackService? = null
    private var playbackCollectJob: Job? = null
    private val remoteVoiceDecayJobs = ConcurrentHashMap<String, Job>()
    private val probedCandidateUrls = Collections.synchronizedSet(mutableSetOf<String>())
    private val readPrivateMessageIds = Collections.synchronizedSet(mutableSetOf<String>())
    private val notifiedRoomMessageIds = Collections.synchronizedSet(mutableSetOf<String>())
    private val notifiedPrivateMessageIds = Collections.synchronizedSet(mutableSetOf<String>())
    private val knownRoomParticipantIds = Collections.synchronizedSet(mutableSetOf<String>())
    private val pendingLeaveChimeJobs = ConcurrentHashMap<String, Job>()
    private var hasInitialParticipantsSnapshot = false
    private var lastAppliedRemoteUpdateAtMs: Long = 0L
    private var lastPublishedPublicCount: Int = -1
    private var sessionJoinedAtMs: Long = 0L
    private var isAppInForeground: Boolean = true
    private var persistentDisconnectJob: Job? = null
    private var typingClearJob: Job? = null
    private var authIdTokenListener: FirebaseAuth.IdTokenListener? = null
    private var lastObservedTokenUid: String? = null

    @Volatile
    private var lastSpeechSyncAtMs: Long = 0L

    private val _playerFlow = MutableStateFlow<ExoPlayer?>(null)
    val exoPlayer: StateFlow<ExoPlayer?> = _playerFlow.asStateFlow()

    private val _uiState = MutableStateFlow(SyncWaveUiState())
    val uiState: StateFlow<SyncWaveUiState> = _uiState.asStateFlow()

    init {
        audioRouteMonitor.start()
        rtdbRoomClient.startObservingPublicRooms()

        // Monitora .info/connected para estados Reconectando/Desconectado e re-registro automático após queda
        rtdbRoomClient.startConnectionMonitor {
            val activeRoom = _uiState.value.roomState
            if (activeRoom != null) {
                activeRoom.localParticipant?.let { self ->
                    rtdbRoomClient.registerParticipantPresence(activeRoom.roomCode, self)
                }
                rtdbRoomClient.refreshSseStream()
            }
        }

        // Renovação automática de token Firebase Auth sem derrubar a sessão da sala
        runCatching {
            val auth = SyncWaveFirebaseBootstrap.getFirebaseAuth(application)
            if (auth != null) {
                val listener = FirebaseAuth.IdTokenListener { fbAuth ->
                    val uid = fbAuth.currentUser?.uid
                    if (uid != null && lastObservedTokenUid == uid && _uiState.value.roomState != null) {
                        rtdbRoomClient.refreshSseStream()
                    }
                    lastObservedTokenUid = uid
                }
                authIdTokenListener = listener
                auth.addIdTokenListener(listener)
            }
        }

        viewModelScope.launch {
            rtdbRoomClient.isFirebaseConnected.collect { connected ->
                if (connected) {
                    persistentDisconnectJob?.cancel()
                    persistentDisconnectJob = null
                    _uiState.update {
                        it.copy(isNetworkConnected = true, isPersistentlyDisconnected = false)
                    }
                } else {
                    _uiState.update { it.copy(isNetworkConnected = false) }
                    persistentDisconnectJob?.cancel()
                    persistentDisconnectJob = viewModelScope.launch {
                        delay(15_000L)
                        if (!rtdbRoomClient.isFirebaseConnected.value) {
                            _uiState.update { it.copy(isPersistentlyDisconnected = true) }
                        }
                    }
                }
            }
        }

        val savedEmail = authManager.getLastSavedEmail()

        viewModelScope.launch {
            val restored = authManager.restoreSession()
            val shouldShowTutorial = restored != null && shouldShowFirstLaunchTutorial(restored.uid)
            _uiState.update {
                it.copy(
                    isAuthChecking = false,
                    currentUser = restored,
                    lastSavedEmail = savedEmail,
                    showOnboardingTutorial = shouldShowTutorial,
                    daysTogetherCount = computeDaysSinceDatingAccepted(restored)
                )
            }
            if (restored != null) {
                socialRepository.startPresenceTracking(restored.uid, restored.showOnlineStatus)
                refreshSocial()
                consumePendingDeepLinkIfReady()
            }
        }

        viewModelScope.launch {
            rtdbRoomClient.publicRooms.collect { rooms ->
                _uiState.update { it.copy(publicRooms = rooms) }
            }
        }

        viewModelScope.launch {
            repository.roomState.collect { room ->
                _uiState.update { it.copy(roomState = room) }
                if (room != null && room.isPublic && room.isLocalUserHost) {
                    val count = room.participants.size.coerceAtLeast(1)
                    if (count != lastPublishedPublicCount) {
                        lastPublishedPublicCount = count
                        rtdbRoomClient.updatePublicRoomParticipantCount(room.roomCode, count)
                    }
                }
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
        viewModelScope.launch {
            rtdbRoomClient.incomingChatMessages.collect { chatMsg ->
                enqueueFloatingChatMessage(chatMsg)
                maybeNotifyRoomChatMessage(chatMsg)
            }
        }
        viewModelScope.launch {
            rtdbRoomClient.sessionChatMessages.collect { history ->
                _uiState.update { state ->
                    val merged = (state.sessionChatMessages + history)
                        .associateBy { it.id }
                        .values
                        .sortedBy { it.timestamp }
                    state.copy(sessionChatMessages = merged)
                }
            }
        }
        viewModelScope.launch {
            rtdbRoomClient.privateChatThreads.collect { threads ->
                updatePrivateChatThreads(threads)
            }
        }
    }

    init {
        viewModelScope.launch {
            while (true) {
                delay(5_000L)
                tickRoomTime()
            }
        }
    }

    // ---- Social: amigos, namoro e tempo juntos ----

    fun refreshSocial() {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSocial = true) }
            val snapshot = socialRepository.load(user)
            // Reconcilia casal quando o outro lado aceitou e as regras não permitiram
            // escrever no nosso nó: pedido enviado aceito ou recebido aceito vira vínculo.
            val accepted = snapshot.outgoingDatingRequests.firstOrNull { it.status == "accepted" }
                ?: snapshot.incomingDatingRequests.firstOrNull { it.status == "accepted" }
            var current = _uiState.value.currentUser ?: user
            if (accepted != null && !current.isDating) {
                val partnerId = if (accepted.fromId == current.uid) accepted.toId else accepted.fromId
                val partnerName = if (accepted.fromId == current.uid) accepted.toName else accepted.fromName
                current = current.copy(
                    relationshipStatus = "dating",
                    partnerId = partnerId,
                    partnerName = partnerName,
                    relationshipSinceMs = accepted.updatedAtMs.takeIf { it > 0L } ?: accepted.createdAtMs
                )
                socialRepository.syncOwnRelationship(current)
            }
            _uiState.update {
                it.copy(
                    isLoadingSocial = false,
                    social = snapshot,
                    currentUser = current,
                    daysTogetherCount = computeDaysSinceDatingAccepted(current)
                )
            }
        }
    }

    fun sendFriendRequest(target: PublicUserProfile) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            socialRepository.sendFriendRequest(user, target)
                .onSuccess { showMessage("Pedido de amizade enviado para ${target.username}."); refreshSocial() }
                .onFailure { showMessage(it.localizedMessage ?: "Não foi possível enviar o pedido. Verifique as regras do Firebase.") }
        }
    }

    fun respondFriendRequest(request: SocialRequest, accept: Boolean) {
        val user = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            socialRepository.respondFriendRequest(user, request, accept)
                .onSuccess {
                    showMessage(if (accept) "Agora vocês são amigos!" else "Pedido recusado.")
                    refreshSocial()
                }
                .onFailure { showMessage(it.localizedMessage ?: "Não foi possível responder ao pedido.") }
        }
    }

    fun sendDatingRequest(target: PublicUserProfile) {
        val user = _uiState.value.currentUser ?: return
        if (target.uid !in _uiState.value.social.friendIds) {
            showMessage("Só dá para pedir em namoro quem já é seu amigo.")
            return
        }
        if (user.isDating) { showMessage("Você já está namorando ${user.partnerName}."); return }
        if (target.isDating) { showMessage("${target.username} já está namorando."); return }
        val duplicate = _uiState.value.social.outgoingDatingRequests.any { it.toId == target.uid && it.status == "pending" } ||
            _uiState.value.social.incomingDatingRequests.any { it.fromId == target.uid && it.status == "pending" }
        if (duplicate) { showMessage("Já existe um pedido de namoro pendente entre vocês."); return }
        viewModelScope.launch {
            socialRepository.sendDatingRequest(user, target)
                .onSuccess { showMessage("Pedido de namoro enviado para ${target.username} ♡"); refreshSocial() }
                .onFailure { showMessage(it.localizedMessage ?: "Não foi possível enviar o pedido de namoro.") }
        }
    }

    fun respondDatingRequest(request: SocialRequest, accept: Boolean) {
        val user = _uiState.value.currentUser ?: return
        if (accept && user.isDating) { showMessage("Você já está namorando ${user.partnerName}."); return }
        viewModelScope.launch {
            socialRepository.respondDatingRequest(user, request, accept)
                .onSuccess {
                    if (accept) {
                        val now = System.currentTimeMillis()
                        _uiState.update { state ->
                            val updatedUser = state.currentUser?.copy(
                                relationshipStatus = "dating",
                                partnerId = request.fromId,
                                partnerName = request.fromName,
                                relationshipSinceMs = now
                            )
                            state.copy(
                                currentUser = updatedUser,
                                daysTogetherCount = computeDaysSinceDatingAccepted(updatedUser)
                            )
                        }
                        showMessage("Agora vocês estão namorando ♡")
                    } else {
                        showMessage("Pedido de namoro recusado.")
                    }
                    refreshSocial()
                }
                .onFailure { showMessage(it.localizedMessage ?: "Não foi possível responder ao pedido de namoro.") }
        }
    }

    private fun tickRoomTime() {
        val state = _uiState.value
        val user = state.currentUser ?: return
        val room = state.roomState
        val now = System.currentTimeMillis()
        if (room == null) {
            if (roomSessionStartedAtMs > 0L) {
                val sessionSeconds = ((now - roomSessionStartedAtMs) / 1000L).coerceAtLeast(0L)
                val longest = maxOf(user.longestSessionSeconds, sessionSeconds)
                if (longest != user.longestSessionSeconds) {
                    _uiState.update { it.copy(currentUser = it.currentUser?.copy(longestSessionSeconds = longest), currentRoomSessionSeconds = 0L) }
                    persistStats(user.copy(longestSessionSeconds = longest))
                } else {
                    _uiState.update { it.copy(currentRoomSessionSeconds = 0L) }
                }
            }
            roomSessionStartedAtMs = 0L
            lastRoomTickAtMs = 0L
            return
        }
        if (roomSessionStartedAtMs == 0L) {
            roomSessionStartedAtMs = now
            lastRoomTickAtMs = now
            // Restaura totais persistidos deste usuário.
            val total = maxOf(user.totalRoomSeconds, socialStatsPrefs.getLong("total_${user.uid}", 0L))
            val longest = maxOf(user.longestSessionSeconds, socialStatsPrefs.getLong("longest_${user.uid}", 0L))
            val couple = maxOf(user.coupleTogetherSeconds, socialStatsPrefs.getLong("couple_${user.uid}", 0L))
            _uiState.update { it.copy(currentUser = it.currentUser?.copy(totalRoomSeconds = total, longestSessionSeconds = longest, coupleTogetherSeconds = couple)) }
            return
        }
        val elapsed = ((now - lastRoomTickAtMs) / 1000L).coerceIn(0L, 30L)
        if (elapsed <= 0L) return
        lastRoomTickAtMs = now
        val sessionSeconds = ((now - roomSessionStartedAtMs) / 1000L).coerceAtLeast(0L)
        val partnerPresent = user.isDating && room.participants.any { it.id == user.partnerId }
        val updated = user.copy(
            totalRoomSeconds = user.totalRoomSeconds + elapsed,
            longestSessionSeconds = maxOf(user.longestSessionSeconds, sessionSeconds),
            coupleTogetherSeconds = user.coupleTogetherSeconds + if (partnerPresent) elapsed else 0L
        )
        _uiState.update { it.copy(currentUser = updated, currentRoomSessionSeconds = sessionSeconds) }
        persistStats(updated)
        if (now - lastStatsSyncAtMs > 60_000L) {
            lastStatsSyncAtMs = now
            viewModelScope.launch {
                socialRepository.syncStats(updated.uid, updated.totalRoomSeconds, updated.longestSessionSeconds, updated.coupleTogetherSeconds)
            }
        }
    }

    private fun persistStats(user: UserProfile) {
        socialStatsPrefs.edit()
            .putLong("total_${user.uid}", user.totalRoomSeconds)
            .putLong("longest_${user.uid}", user.longestSessionSeconds)
            .putLong("couple_${user.uid}", user.coupleTogetherSeconds)
            .apply()
    }

    // ---- Deep Link Handling (syncwave://entrar?sala={roomCode}) ----

    fun handleIncomingDeepLink(rawCode: String?) {
        val code = rawCode?.filter { it.isDigit() }.orEmpty()
        if (code.length != 6) return

        val state = _uiState.value
        if (state.roomState?.roomCode == code) return

        _uiState.update {
            it.copy(
                pendingDeepLinkRoomCode = code,
                joinCodeInput = code
            )
        }
        if (!state.isAuthChecking && state.currentUser != null) {
            consumePendingDeepLinkIfReady()
        }
    }

    private fun consumePendingDeepLinkIfReady() {
        val state = _uiState.value
        val code = state.pendingDeepLinkRoomCode ?: return
        val user = state.currentUser ?: return
        _uiState.update { it.copy(pendingDeepLinkRoomCode = null) }
        if (state.roomState != null && state.roomState.roomCode != code) {
            leaveRoom()
        }
        val publicMatch = state.publicRooms.firstOrNull { it.roomCode == code }
        joinRoomWithProfile(
            user = user,
            code = code,
            knownRoomName = publicMatch?.roomName.orEmpty(),
            isPublic = publicMatch != null
        )
    }

    /**
     * Cálculo explícito de "dias desde o aceite do pedido":
     * - Retorna 0 se o usuário estiver solteiro ou sem `relationshipSinceMs` gravado.
     * - Quando namorando, conta Dia 1 no próprio dia do aceite e soma +1 a cada 24h (86.400.000 ms)
     *   decorridas entre `relationshipSinceMs` e o instante atual (`System.currentTimeMillis()`).
     */
    private fun computeDaysSinceDatingAccepted(user: UserProfile?): Int {
        if (user == null || !user.isDating || user.relationshipSinceMs <= 0L) return 0
        val elapsedMs = (System.currentTimeMillis() - user.relationshipSinceMs).coerceAtLeast(0L)
        return ((elapsedMs / 86_400_000L).toInt() + 1).coerceAtLeast(1)
    }

    // ---- Onboarding Tutorial ----

    fun dismissOnboardingTutorial() {
        val uid = _uiState.value.currentUser?.uid
        onboardingPrefs.edit().apply {
            putBoolean("has_seen_onboarding", true)
            putBoolean("tutorial_completed", true)
            if (!uid.isNullOrBlank()) {
                putBoolean("has_seen_onboarding_$uid", true)
            }
        }.apply()
        _uiState.update { it.copy(showOnboardingTutorial = false) }
    }

    fun replayOnboardingTutorial() {
        _uiState.update { it.copy(showOnboardingTutorial = true) }
    }

    private fun shouldShowFirstLaunchTutorial(uid: String? = _uiState.value.currentUser?.uid): Boolean {
        val seenGlobal = onboardingPrefs.getBoolean("has_seen_onboarding", false) ||
            onboardingPrefs.getBoolean("tutorial_completed", false)
        if (seenGlobal) return false
        if (!uid.isNullOrBlank() && onboardingPrefs.getBoolean("has_seen_onboarding_$uid", false)) {
            return false
        }
        return true
    }

    // ---- Authentication & Account Profile ----

    fun signUpWithEmail(username: String, avatarColor: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            authManager.signUpWithEmail(username, avatarColor, email, password)
                .onSuccess { profile ->
                    socialRepository.startPresenceTracking(profile.uid, profile.showOnlineStatus)
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            currentUser = profile,
                            lastSavedEmail = profile.email.ifBlank { it.lastSavedEmail },
                            daysTogetherCount = computeDaysSinceDatingAccepted(profile),
                            showOnboardingTutorial = shouldShowFirstLaunchTutorial(profile.uid),
                            snackbarMessage = "Bem-vindo, ${profile.username}!"
                        )
                    }
                    refreshSocial()
                    consumePendingDeepLinkIfReady()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = authManager.friendlyAuthError(err)
                        )
                    }
                }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            authManager.signInWithEmail(email, password)
                .onSuccess { profile ->
                    socialRepository.startPresenceTracking(profile.uid, profile.showOnlineStatus)
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            currentUser = profile,
                            lastSavedEmail = profile.email.ifBlank { it.lastSavedEmail },
                            daysTogetherCount = computeDaysSinceDatingAccepted(profile),
                            showOnboardingTutorial = shouldShowFirstLaunchTutorial(profile.uid),
                            snackbarMessage = "Bem-vindo de volta, ${profile.username}!"
                        )
                    }
                    refreshSocial()
                    consumePendingDeepLinkIfReady()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = authManager.friendlyAuthError(err)
                        )
                    }
                }
        }
    }

    fun sendPasswordResetEmail(email: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            authManager.sendPasswordResetEmail(email)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            snackbarMessage = "Enviamos um link de redefinição para o seu e-mail."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = err.localizedMessage ?: err.message
                                ?: "Não foi possível enviar o e-mail de redefinição."
                        )
                    }
                }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            authManager.signInWithGoogle(activityContext)
                .onSuccess { profile ->
                    socialRepository.startPresenceTracking(profile.uid, profile.showOnlineStatus)
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            currentUser = profile,
                            lastSavedEmail = profile.email.ifBlank { it.lastSavedEmail },
                            daysTogetherCount = computeDaysSinceDatingAccepted(profile),
                            showOnboardingTutorial = shouldShowFirstLaunchTutorial(profile.uid),
                            snackbarMessage = "Conectado como ${profile.username}!"
                        )
                    }
                    refreshSocial()
                    consumePendingDeepLinkIfReady()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = authManager.friendlyAuthError(err)
                        )
                    }
                }
        }
    }

    fun signInAnonymously(username: String, avatarColor: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            authManager.signInAnonymously(username, avatarColor)
                .onSuccess { profile ->
                    socialRepository.startPresenceTracking(profile.uid, profile.showOnlineStatus)
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = null,
                            currentUser = profile,
                            daysTogetherCount = computeDaysSinceDatingAccepted(profile),
                            showOnboardingTutorial = shouldShowFirstLaunchTutorial(profile.uid),
                            snackbarMessage = "Perfil criado! Olá, ${profile.username}."
                        )
                    }
                    refreshSocial()
                    consumePendingDeepLinkIfReady()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authLoading = false,
                            authError = authManager.friendlyAuthError(err)
                        )
                    }
                }
        }
    }

    fun updatePrivacySettings(
        showOnlineStatus: Boolean,
        discoverableInPeople: Boolean
    ) {
        val current = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            // Atualiza imediatamente no estado local e presença RTDB
            val optimistic = current.copy(
                showOnlineStatus = showOnlineStatus,
                discoverableInPeople = discoverableInPeople
            )
            _uiState.update { it.copy(currentUser = optimistic) }
            socialRepository.updatePresenceVisibility(current.uid, showOnlineStatus)

            authManager.updatePrivacySettings(
                current = current,
                showOnlineStatus = showOnlineStatus,
                discoverableInPeople = discoverableInPeople
            ).onFailure { err ->
                showMessage(err.localizedMessage ?: "Não foi possível salvar suas preferências de privacidade.")
            }
        }
    }

    fun updateUserProfile(
        newUsername: String,
        newBio: String,
        newAvatarColor: String,
        newPhotoBase64: String
    ) {
        val current = _uiState.value.currentUser ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true) }
            authManager.updateProfile(
                current = current,
                newUsername = newUsername,
                newBio = newBio,
                newAvatarColor = newAvatarColor,
                newPhotoBase64 = newPhotoBase64
            )
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            currentUser = updated,
                            snackbarMessage = "Perfil salvo com sucesso!"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isSavingProfile = false) }
                    showMessage(err.localizedMessage ?: err.message ?: "Erro ao atualizar perfil.")
                }
        }
    }

    fun signOut() {
        leaveRoom()
        socialRepository.stopPresenceTracking(markOfflineNow = true)
        viewModelScope.launch {
            authManager.signOut()
            _uiState.update {
                it.copy(
                    currentUser = null,
                    lastSavedEmail = authManager.getLastSavedEmail(),
                    authError = null,
                    showOnboardingTutorial = false,
                    createRoomNameInput = "",
                    joinCodeInput = "",
                    snackbarMessage = "Você saiu da conta."
                )
            }
        }
    }

    // ---- Playback Service Attachment ----

    fun attachPlaybackService(service: SyncWavePlaybackService) {
        playbackService = service
        _playerFlow.value = service.player

        playbackCollectJob?.cancel()
        playbackCollectJob = viewModelScope.launch {
            service.snapshot.collect { snap ->
                val activeSource = _uiState.value.roomState?.mediaSource
                // Não sobrescreve o estado de reprodução quando o vídeo ativo no palco é YouTube embarcado
                if (activeSource == null || !YouTubeUrlHelper.isYouTubeUrl(activeSource.url)) {
                    _uiState.update { it.copy(playback = snap) }
                }
            }
        }

        val currentMedia = _uiState.value.roomState?.mediaSource
        if (currentMedia != null &&
            currentMedia.url.isNotBlank() &&
            !YouTubeUrlHelper.isYouTubeUrl(currentMedia.url) &&
            service.snapshot.value.mediaUrl == null
        ) {
            service.loadMedia(
                url = currentMedia.url,
                title = currentMedia.title,
                playWhenReady = false,
                httpHeaders = currentMedia.headers,
                explicitMimeType = currentMedia.mimeType
            )
        }
    }

    fun detachPlaybackService() {
        playbackCollectJob?.cancel()
        playbackCollectJob = null
        playbackService = null
        _playerFlow.value = null
    }

    // ---- Lobby Inputs & Room Creation / Joining ----

    fun updateCreateRoomName(name: String) {
        _uiState.update { it.copy(createRoomNameInput = name.take(36)) }
    }

    fun updateCreateRoomIsPublic(isPublic: Boolean) {
        _uiState.update { it.copy(createRoomIsPublic = isPublic) }
    }

    fun updateJoinCode(code: String) {
        val filtered = code.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(joinCodeInput = filtered) }
    }

    fun updatePublicRoomSearchQuery(query: String) {
        _uiState.update { it.copy(publicRoomSearchQuery = query.take(40)) }
    }

    fun createRoom() {
        val user = _uiState.value.currentUser ?: return
        val roomName = _uiState.value.createRoomNameInput.trim()
        val isPublic = _uiState.value.createRoomIsPublic
        lastAppliedRemoteUpdateAtMs = 0L
        lastPublishedPublicCount = -1
        readPrivateMessageIds.clear()
        knownRoomParticipantIds.clear()
        knownRoomParticipantIds.add(user.uid)
        hasInitialParticipantsSnapshot = true

        repository.createRoom(user, roomName, isPublic)
            .onSuccess { room ->
                rtdbRoomClient.publishInitialRoom(room)
                room.localParticipant?.let { self ->
                    rtdbRoomClient.registerParticipantPresence(room.roomCode, self)
                }
                if (room.isPublic) {
                    lastPublishedPublicCount = 1
                    rtdbRoomClient.publishPublicRoom(
                        summary = PublicRoomSummary(
                            roomCode = room.roomCode,
                            roomName = room.displayRoomName,
                            hostId = user.uid,
                            hostName = user.username,
                            participantCount = 1
                        ),
                        attachHostOnDisconnect = true
                    )
                }
                p2pSessionManager.startSession(
                    roomCode = room.roomCode,
                    userId = room.localUserId,
                    userName = user.username,
                    isHost = true,
                    transport = rtdbRoomClient
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        isFullscreen = false,
                        floatingChatMessages = emptyList(),
                        sessionChatMessages = emptyList(),
                        activePrivateChatPartnerId = null,
                        privateChatDraft = "",
                        unreadPrivateCountsByChatId = emptyMap(),
                        totalUnreadPrivateMessages = 0,
                        snackbarMessage = "Sala \"${room.displayRoomName}\" criada! Código: ${room.roomCode}"
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Erro ao criar sala.")
            }
    }

    fun createQuickPrivateRoomAndGetInviteUrl(): String? {
        if (_uiState.value.roomState == null) {
            _uiState.update { it.copy(createRoomIsPublic = false) }
            createRoom()
        }
        val code = _uiState.value.roomState?.roomCode ?: return null
        return AppNetworkConfig.buildRoomHttpsLink(code)
    }

    /**
     * Abre ou entra automaticamente na sala privada fixa e exclusiva do casal (`couple_room_<coupleId>`),
     * limitada aos 2 parceiros, com Anfitrião dinâmico (quem entra primeiro vira Anfitrião) e
     * reidratação completa de mídia, tempo real de reprodução e mensagens da sessão ativa.
     */
    fun openCouplePrivateRoom() {
        val user = _uiState.value.currentUser ?: return
        if (!user.isDating || user.partnerId.isBlank()) {
            showMessage("Adicione um amigo e peça em namoro para abrir a sala do casal.")
            return
        }

        val sortedIds = listOf(user.uid.trim(), user.partnerId.trim()).sorted()
        val coupleId = sortedIds.joinToString("_") { it.replace(Regex("[^A-Za-z0-9_\\-]"), "") }
        val fixedRoomId = "couple_room_$coupleId"

        viewModelScope.launch {
            val existingSnapshot = rtdbRoomClient.fetchRoomSnapshot(fixedRoomId)
            val now = System.currentTimeMillis()
            val remoteDoc = existingSnapshot?.first
            val remoteMessages = existingSnapshot?.second.orEmpty()

            val activeOthers = remoteDoc?.participants
                ?.filter { it.id != user.uid && it.id == user.partnerId }
                .orEmpty()
            val withinGraceWindow = activeOthers.isEmpty() &&
                remoteDoc != null &&
                remoteDoc.emptySinceMs > 0L &&
                (now - remoteDoc.emptySinceMs) in 0L..15_000L
            val shouldRehydrate = remoteDoc != null && (activeOthers.isNotEmpty() || withinGraceWindow)

            // Se há parceiro ativo, ele mantém o Anfitrião; caso contrário, quem entrou agora vira Anfitrião
            val resolvedHostId = if (activeOthers.isNotEmpty()) {
                val activeHost = remoteDoc?.hostId?.takeIf { h -> activeOthers.any { it.id == h } }
                activeHost ?: activeOthers.minByOrNull { it.joinedAtMs }?.id ?: user.partnerId
            } else {
                user.uid
            }

            val rehydratedMedia = if (shouldRehydrate) remoteDoc?.mediaSource else null
            val rehydratedIsPlaying = if (shouldRehydrate) remoteDoc?.isPlaying == true else false
            val rehydratedPosMs = if (shouldRehydrate && remoteDoc != null) {
                computeLivePositionMs(
                    basePositionMs = remoteDoc.positionMs,
                    positionUpdatedAtMs = remoteDoc.positionUpdatedAtMs,
                    isPlaying = remoteDoc.isPlaying,
                    nowMs = now
                )
            } else 0L

            lastAppliedRemoteUpdateAtMs = if (shouldRehydrate) remoteDoc?.updatedAtMs ?: 0L else 0L
            lastPublishedPublicCount = -1
            readPrivateMessageIds.clear()
            notifiedRoomMessageIds.clear()
            notifiedPrivateMessageIds.clear()
            pendingLeaveChimeJobs.values.forEach { it.cancel() }
            pendingLeaveChimeJobs.clear()
            knownRoomParticipantIds.clear()
            knownRoomParticipantIds.add(user.uid)
            activeOthers.forEach { knownRoomParticipantIds.add(it.id) }
            hasInitialParticipantsSnapshot = true
            sessionJoinedAtMs = now

            // Marca mensagens históricas reidratadas como já vistas para não gerar notificações duplicadas
            remoteMessages.forEach { notifiedRoomMessageIds.add(it.id) }

            repository.openOrJoinCoupleRoom(
                userProfile = user,
                partnerId = user.partnerId,
                partnerName = user.partnerName,
                activeRemoteHostId = resolvedHostId,
                existingMediaSource = rehydratedMedia,
                existingIsPlaying = rehydratedIsPlaying,
                existingPositionMs = rehydratedPosMs,
                existingParticipants = activeOthers
            ).onSuccess { room ->
                if (!shouldRehydrate) {
                    // Sala vazia e expirada/nova: publica estrutura inicial limpa
                    rtdbRoomClient.publishInitialRoom(room)
                } else {
                    rtdbRoomClient.clearRoomEmptyTimestamp(room.roomCode)
                    if (activeOthers.isEmpty()) {
                        // Voltou dentro da janela de tolerância de 15s: retoma Anfitrião sem apagar mídia/chat
                        rtdbRoomClient.claimHostAtomic(room.roomCode, remoteDoc?.hostId.orEmpty(), user.uid)
                    }
                }
                room.localParticipant?.let { self ->
                    rtdbRoomClient.registerParticipantPresence(room.roomCode, self)
                }
                p2pSessionManager.startSession(
                    roomCode = room.roomCode,
                    userId = room.localUserId,
                    userName = user.username,
                    isHost = room.isLocalUserHost,
                    transport = rtdbRoomClient
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        isFullscreen = false,
                        floatingChatMessages = emptyList(),
                        sessionChatMessages = if (shouldRehydrate) remoteMessages.distinctBy { m -> m.id }.sortedBy { m -> m.timestamp } else emptyList(),
                        activePrivateChatPartnerId = null,
                        privateChatDraft = "",
                        unreadPrivateCountsByChatId = emptyMap(),
                        totalUnreadPrivateMessages = 0,
                        typingParticipantNames = emptyList()
                    )
                }

                // Reidrata player diretamente na posição atual real sem reiniciar para 00:00
                if (shouldRehydrate && rehydratedMedia != null && rehydratedMedia.url.isNotBlank()) {
                    hydrateLocalPlayer(
                        media = rehydratedMedia,
                        isPlaying = rehydratedIsPlaying,
                        positionMs = rehydratedPosMs
                    )
                }
            }.onFailure { err ->
                showMessage(err.message ?: "Não foi possível abrir a sala do casal.")
            }
        }
    }

    private fun computeLivePositionMs(
        basePositionMs: Long,
        positionUpdatedAtMs: Long,
        isPlaying: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Long {
        val safeBase = basePositionMs.coerceAtLeast(0L)
        if (!isPlaying || positionUpdatedAtMs <= 0L) return safeBase
        val elapsed = (nowMs - positionUpdatedAtMs).coerceIn(0L, 6 * 3_600_000L)
        return safeBase + elapsed
    }

    private fun hydrateLocalPlayer(
        media: RoomMediaSource,
        isPlaying: Boolean,
        positionMs: Long
    ) {
        if (YouTubeUrlHelper.isYouTubeUrl(media.url)) {
            playbackService?.clearMedia()
            _uiState.update {
                it.copy(
                    playback = PlaybackSnapshot(
                        mediaUrl = media.url,
                        mediaTitle = media.title,
                        isPlaying = isPlaying,
                        isBuffering = false,
                        currentPositionMs = positionMs.coerceAtLeast(0L)
                    ),
                    youtubeSeekCommandTick = it.youtubeSeekCommandTick + 1
                )
            }
        } else if (media.type != MediaSourceType.LOCAL_HTTP) {
            playbackService?.loadMedia(
                url = media.url,
                title = media.title,
                playWhenReady = isPlaying,
                startPositionMs = positionMs.coerceAtLeast(0L),
                httpHeaders = media.headers,
                explicitMimeType = media.mimeType
            )
        }
    }

    // ---- Ciclo de vida (Foreground / Background) e Notificações ----

    fun onAppForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (inForeground) {
            chatNotifications.cancelAllChatNotifications()
            val activeRoom = _uiState.value.roomState
            if (activeRoom != null) {
                activeRoom.localParticipant?.let { self ->
                    rtdbRoomClient.registerParticipantPresence(activeRoom.roomCode, self)
                }
            }
        }
    }

    fun handleNotificationOpen(roomCode: String?, privatePartnerId: String?) {
        chatNotifications.cancelAllChatNotifications()
        val activeRoom = _uiState.value.roomState
        if (activeRoom != null && (roomCode.isNullOrBlank() || activeRoom.roomCode == roomCode)) {
            if (!privatePartnerId.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PRIVATE_SPACE,
                        activePrivateChatPartnerId = privatePartnerId
                    )
                }
                markPrivateChatAsRead(privatePartnerId)
            } else {
                _uiState.update { it.copy(activeTab = RoomTab.PLAYER) }
            }
        } else if (!roomCode.isNullOrBlank()) {
            val user = _uiState.value.currentUser
            if (user != null) {
                if (roomCode.startsWith("couple_room_") && user.isDating) {
                    openCouplePrivateRoom()
                } else {
                    joinRoomWithProfile(user, roomCode, "", false)
                }
            }
        }
    }

    private fun maybeNotifyRoomChatMessage(message: RoomChatMessage) {
        val room = _uiState.value.roomState ?: return
        if (message.senderId == room.localUserId) return
        if (message.timestamp < sessionJoinedAtMs) return
        if (!notifiedRoomMessageIds.add(message.id)) return

        val isViewingRoomChat = isAppInForeground && _uiState.value.activeTab == RoomTab.PLAYER
        if (isViewingRoomChat) return

        chatNotifications.notifyRoomChatMessage(
            roomCode = room.roomCode,
            roomTitle = room.displayRoomName,
            senderName = message.senderName,
            messageText = message.text
        )
    }

    fun sendSharedReaction(emoji: String) {
        val sender = _uiState.value.currentUser?.username?.ifBlank { "Você" } ?: "Você"
        val event = SharedReactionEvent(
            id = "react_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}",
            emoji = emoji,
            senderName = sender
        )
        _uiState.update { state ->
            state.copy(sharedReactions = (listOf(event) + state.sharedReactions).take(12))
        }
        val room = _uiState.value.roomState
        if (room != null && room.canLocalUserChat) {
            sendChatMessage(overrideText = emoji)
        }
    }

    fun joinRoom() {
        val user = _uiState.value.currentUser ?: return
        val code = _uiState.value.joinCodeInput
        val publicMatch = _uiState.value.publicRooms.firstOrNull { it.roomCode == code }
        joinRoomWithProfile(
            user = user,
            code = code,
            knownRoomName = publicMatch?.roomName.orEmpty(),
            isPublic = publicMatch != null
        )
    }

    fun joinPublicRoom(room: PublicRoomSummary) {
        val user = _uiState.value.currentUser ?: return
        joinRoomWithProfile(
            user = user,
            code = room.roomCode,
            knownRoomName = room.roomName,
            isPublic = true
        )
    }

    private fun joinRoomWithProfile(
        user: UserProfile,
        code: String,
        knownRoomName: String,
        isPublic: Boolean
    ) {
        viewModelScope.launch {
            val existingSnapshot = rtdbRoomClient.fetchRoomSnapshot(code)
            val now = System.currentTimeMillis()
            val remoteDoc = existingSnapshot?.first
            val remoteMessages = existingSnapshot?.second.orEmpty()
            val activeOthers = remoteDoc?.participants?.filter { it.id != user.uid }.orEmpty()

            lastAppliedRemoteUpdateAtMs = remoteDoc?.updatedAtMs ?: 0L
            lastPublishedPublicCount = -1
            readPrivateMessageIds.clear()
            notifiedRoomMessageIds.clear()
            notifiedPrivateMessageIds.clear()
            pendingLeaveChimeJobs.values.forEach { it.cancel() }
            pendingLeaveChimeJobs.clear()
            knownRoomParticipantIds.clear()
            knownRoomParticipantIds.add(user.uid)
            activeOthers.forEach { knownRoomParticipantIds.add(it.id) }
            hasInitialParticipantsSnapshot = true
            sessionJoinedAtMs = now
            remoteMessages.forEach { notifiedRoomMessageIds.add(it.id) }

            repository.joinRoom(
                roomCode = code,
                userProfile = user,
                knownRoomName = remoteDoc?.roomName?.ifBlank { knownRoomName } ?: knownRoomName,
                isPublic = remoteDoc?.isPublic ?: isPublic
            ).onSuccess { room ->
                if (remoteDoc != null) {
                    val livePos = computeLivePositionMs(
                        basePositionMs = remoteDoc.positionMs,
                        positionUpdatedAtMs = remoteDoc.positionUpdatedAtMs,
                        isPlaying = remoteDoc.isPlaying,
                        nowMs = now
                    )
                    repository.applyRemoteRoomDocument(
                        remoteRoomName = remoteDoc.roomName,
                        remoteIsPublic = remoteDoc.isPublic,
                        remoteHostId = remoteDoc.hostId,
                        permissions = remoteDoc.permissions,
                        isPlaying = remoteDoc.isPlaying,
                        positionMs = livePos,
                        mediaSource = remoteDoc.mediaSource,
                        remoteParticipants = remoteDoc.participants,
                        remoteBannedUsers = remoteDoc.bannedUsers
                    )
                    rtdbRoomClient.clearRoomEmptyTimestamp(room.roomCode)
                    if (activeOthers.isEmpty()) {
                        rtdbRoomClient.claimHostAtomic(room.roomCode, remoteDoc.hostId, user.uid)
                        repository.updateHostId(user.uid)
                    }
                    remoteDoc.mediaSource?.takeIf { it.url.isNotBlank() }?.let { media ->
                        hydrateLocalPlayer(media, remoteDoc.isPlaying, livePos)
                    }
                }
                val currentRoom = repository.roomState.value ?: room
                currentRoom.localParticipant?.let { self ->
                    rtdbRoomClient.registerParticipantPresence(currentRoom.roomCode, self)
                }
                p2pSessionManager.startSession(
                    roomCode = currentRoom.roomCode,
                    userId = currentRoom.localUserId,
                    userName = user.username,
                    isHost = currentRoom.isLocalUserHost,
                    transport = rtdbRoomClient
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        isFullscreen = false,
                        floatingChatMessages = emptyList(),
                        sessionChatMessages = remoteMessages.distinctBy { m -> m.id }.sortedBy { m -> m.timestamp },
                        activePrivateChatPartnerId = null,
                        privateChatDraft = "",
                        unreadPrivateCountsByChatId = emptyMap(),
                        totalUnreadPrivateMessages = 0,
                        typingParticipantNames = emptyList()
                    )
                }
            }.onFailure { err ->
                showMessage(err.message ?: "Não foi possível entrar na sala.")
            }
        }
    }

    fun leaveRoom() {
        val room = _uiState.value.roomState
        stopPushToTalk()
        typingClearJob?.cancel()
        typingClearJob = null
        pendingLeaveChimeJobs.values.forEach { it.cancel() }
        pendingLeaveChimeJobs.clear()

        if (room != null) {
            val remainingOthers = room.participants
                .filter { it.id != room.localUserId }
                .sortedWith(compareBy<com.example.data.RoomParticipant> { it.joinedAtMs }.thenBy { it.id })

            // Transferência imediata de Anfitrião sem pausar/reiniciar vídeo se outro participante permanecer
            if (room.isLocalUserHost && remainingOthers.isNotEmpty()) {
                val nextHost = remainingOthers.first()
                rtdbRoomClient.patchHostId(room.roomCode, nextHost.id, room.localUserId)
            } else if (remainingOthers.isEmpty()) {
                // Marca timestamp de sala vazia para janela de tolerância de 15s
                rtdbRoomClient.markRoomEmptyTimestamp(room.roomCode, System.currentTimeMillis())
            }

            rtdbRoomClient.clearParticipantPresence(room.roomCode, room.localUserId)
            if (room.isPublic) {
                if (remainingOthers.isEmpty()) {
                    rtdbRoomClient.removePublicRoom(room.roomCode)
                } else {
                    rtdbRoomClient.updatePublicRoomParticipantCount(room.roomCode, remainingOthers.size)
                }
            }
        }
        p2pSessionManager.stopSession()
        playbackService?.clearMedia()
        localHttpServer.stop()
        repository.leaveRoom()
        remoteVoiceDecayJobs.values.forEach { it.cancel() }
        remoteVoiceDecayJobs.clear()
        probedCandidateUrls.clear()
        readPrivateMessageIds.clear()
        notifiedRoomMessageIds.clear()
        notifiedPrivateMessageIds.clear()
        knownRoomParticipantIds.clear()
        hasInitialParticipantsSnapshot = false
        lastPublishedPublicCount = -1
        _uiState.update {
            it.copy(
                isFullscreen = false,
                activeTab = RoomTab.PLAYER,
                detectedStreams = emptyList(),
                floatingChatMessages = emptyList(),
                sessionChatMessages = emptyList(),
                chatDraft = "",
                typingParticipantNames = emptyList(),
                privateChatThreads = emptyMap(),
                unreadPrivateCountsByChatId = emptyMap(),
                totalUnreadPrivateMessages = 0,
                activePrivateChatPartnerId = null,
                privateChatDraft = ""
            )
        }
    }

    // ---- Navigation & Player Visual State ----

    fun selectTab(tab: RoomTab) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == RoomTab.PRIVATE_SPACE) {
            val partnerId = _uiState.value.activePrivateChatPartnerId
            if (partnerId != null) {
                markPrivateChatAsRead(partnerId)
            }
        }
    }

    fun enterFullscreen() {
        _uiState.update { it.copy(isFullscreen = true) }
    }

    fun exitFullscreen() {
        _uiState.update { it.copy(isFullscreen = false) }
    }

    fun cycleVideoResizeMode() {
        _uiState.update {
            it.copy(
                videoResizeMode = it.videoResizeMode.next(),
                resizeBadgeTick = it.resizeBadgeTick + 1
            )
        }
    }

    // ---- Room Overlay Chat ----

    fun updateChatDraft(text: String) {
        val trimmed = text.take(240)
        _uiState.update { it.copy(chatDraft = trimmed) }
        val room = _uiState.value.roomState ?: return
        val name = room.localParticipant?.name ?: _uiState.value.currentUser?.username ?: "Você"
        typingClearJob?.cancel()
        if (trimmed.isNotBlank()) {
            rtdbRoomClient.setTypingState(room.roomCode, room.localUserId, name, true)
            typingClearJob = viewModelScope.launch {
                delay(3_500L)
                rtdbRoomClient.setTypingState(room.roomCode, room.localUserId, name, false)
            }
        } else {
            rtdbRoomClient.setTypingState(room.roomCode, room.localUserId, name, false)
        }
    }

    fun sendChatMessage(overrideText: String? = null) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserChat) {
            showMessage("Você não tem permissão para digitar no chat desta sala.")
            return
        }
        val rawText = (overrideText ?: _uiState.value.chatDraft).trim()
        if (rawText.isEmpty()) return

        val senderName = room.localParticipant?.name
            ?.takeIf { it.isNotBlank() }
            ?: _uiState.value.currentUser?.username
            ?: "Você"

        val message = RoomChatMessage(
            id = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            senderId = room.localUserId,
            senderName = senderName,
            text = rawText,
            timestamp = System.currentTimeMillis()
        )

        if (overrideText == null) {
            _uiState.update { it.copy(chatDraft = "") }
            typingClearJob?.cancel()
            rtdbRoomClient.setTypingState(room.roomCode, room.localUserId, senderName, false)
        }

        enqueueFloatingChatMessage(message)
        _uiState.update { state ->
            val merged = (state.sessionChatMessages + message)
                .associateBy { it.id }
                .values
                .sortedBy { it.timestamp }
            state.copy(sessionChatMessages = merged)
        }
        rtdbRoomClient.sendChatMessage(room.roomCode, message)
    }

    fun dismissFloatingChatMessage(messageId: String) {
        _uiState.update { state ->
            state.copy(
                floatingChatMessages = state.floatingChatMessages.filterNot { it.id == messageId }
            )
        }
    }

    private fun enqueueFloatingChatMessage(message: RoomChatMessage) {
        _uiState.update { state ->
            if (state.floatingChatMessages.any { it.id == message.id }) {
                state
            } else {
                state.copy(
                    floatingChatMessages = (state.floatingChatMessages + message).takeLast(3)
                )
            }
        }
    }

    // ---- 1-on-1 Private Chat (Privado Tab) ----

    fun openPrivateChat(partnerId: String) {
        _uiState.update {
            it.copy(
                activePrivateChatPartnerId = partnerId,
                privateChatDraft = ""
            )
        }
        markPrivateChatAsRead(partnerId)
    }

    fun closePrivateChat() {
        _uiState.update {
            it.copy(
                activePrivateChatPartnerId = null,
                privateChatDraft = ""
            )
        }
    }

    fun updatePrivateChatDraft(text: String) {
        _uiState.update { it.copy(privateChatDraft = text.take(320)) }
    }

    fun sendPrivateChatMessage() {
        val room = _uiState.value.roomState ?: return
        val partnerId = _uiState.value.activePrivateChatPartnerId ?: return
        val text = _uiState.value.privateChatDraft.trim()
        if (text.isEmpty()) return

        val chatId = buildPrivateChatId(room.localUserId, partnerId)
        val senderName = room.localParticipant?.name
            ?.takeIf { it.isNotBlank() }
            ?: _uiState.value.currentUser?.username
            ?: "Você"

        val msg = PrivateChatMessage(
            id = "dm_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            chatId = chatId,
            senderId = room.localUserId,
            senderName = senderName,
            text = text,
            timestamp = System.currentTimeMillis()
        )
        readPrivateMessageIds.add(msg.id)

        // Optimistic local append
        val updatedThreads = _uiState.value.privateChatThreads.toMutableMap()
        val existing = updatedThreads[chatId].orEmpty()
        updatedThreads[chatId] = (existing + msg).distinctBy { it.id }.sortedBy { it.timestamp }

        _uiState.update {
            it.copy(
                privateChatDraft = "",
                privateChatThreads = updatedThreads
            )
        }
        rtdbRoomClient.sendPrivateMessage(room.roomCode, msg)
    }

    fun sendPrivateImageMessage(imageBase64: String) {
        val room = _uiState.value.roomState ?: return
        val partnerId = _uiState.value.activePrivateChatPartnerId ?: return
        if (imageBase64.isBlank()) return

        val chatId = buildPrivateChatId(room.localUserId, partnerId)
        val senderName = room.localParticipant?.name
            ?.takeIf { it.isNotBlank() }
            ?: _uiState.value.currentUser?.username
            ?: "Você"

        val msg = PrivateChatMessage(
            id = "dm_img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
            chatId = chatId,
            senderId = room.localUserId,
            senderName = senderName,
            text = "",
            timestamp = System.currentTimeMillis(),
            type = PrivateChatMessage.TYPE_IMAGE,
            imageBase64 = imageBase64
        )
        readPrivateMessageIds.add(msg.id)

        val updatedThreads = _uiState.value.privateChatThreads.toMutableMap()
        val existing = updatedThreads[chatId].orEmpty()
        updatedThreads[chatId] = (existing + msg).distinctBy { it.id }.sortedBy { it.timestamp }

        _uiState.update {
            it.copy(privateChatThreads = updatedThreads)
        }
        rtdbRoomClient.sendPrivateMessage(room.roomCode, msg)
    }

    private fun markPrivateChatAsRead(partnerId: String) {
        val room = _uiState.value.roomState ?: return
        val chatId = buildPrivateChatId(room.localUserId, partnerId)
        val messages = _uiState.value.privateChatThreads[chatId].orEmpty()
        messages.forEach { readPrivateMessageIds.add(it.id) }
        recomputePrivateUnreadCounts(_uiState.value.privateChatThreads)
    }

    private fun updatePrivateChatThreads(threads: Map<String, List<PrivateChatMessage>>) {
        val state = _uiState.value
        val room = state.roomState
        if (room != null &&
            state.activeTab == RoomTab.PRIVATE_SPACE &&
            state.activePrivateChatPartnerId != null
        ) {
            val activeChatId = buildPrivateChatId(room.localUserId, state.activePrivateChatPartnerId)
            threads[activeChatId].orEmpty().forEach { readPrivateMessageIds.add(it.id) }
        }
        recomputePrivateUnreadCounts(threads)
    }

    private fun recomputePrivateUnreadCounts(threads: Map<String, List<PrivateChatMessage>>) {
        val localUid = _uiState.value.roomState?.localUserId.orEmpty()
        val activeRoom = _uiState.value.roomState
        val unreadMap = linkedMapOf<String, Int>()
        var total = 0
        threads.forEach { (chatId, messages) ->
            val count = messages.count { msg ->
                msg.senderId != localUid && msg.id !in readPrivateMessageIds
            }
            if (count > 0) {
                unreadMap[chatId] = count
                total += count
            }
            // Notifica mensagens privadas novas em segundo plano ou fora da conversa privada aberta
            val newest = messages.lastOrNull()
            if (activeRoom != null &&
                newest != null &&
                newest.senderId != localUid &&
                newest.timestamp >= sessionJoinedAtMs &&
                notifiedPrivateMessageIds.add(newest.id)
            ) {
                val viewingThisThread = isAppInForeground &&
                    _uiState.value.activeTab == RoomTab.PRIVATE_SPACE &&
                    _uiState.value.activePrivateChatPartnerId == newest.senderId
                if (!viewingThisThread) {
                    val preview = if (newest.type == PrivateChatMessage.TYPE_IMAGE) {
                        "Enviou uma foto"
                    } else {
                        newest.text
                    }
                    chatNotifications.notifyPrivateChatMessage(
                        roomCode = activeRoom.roomCode,
                        partnerId = newest.senderId,
                        senderName = newest.senderName,
                        messagePreview = preview
                    )
                }
            }
        }
        _uiState.update {
            it.copy(
                privateChatThreads = threads,
                unreadPrivateCountsByChatId = unreadMap,
                totalUnreadPrivateMessages = total
            )
        }
    }

    // ---- Media Sources & Playback Controls (Enforcing Granular Permissions) ----

    fun onLocalFilePicked(uri: Uri) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserAddMedia) {
            showMessage("Você não tem permissão para colocar vídeos ou mídias.")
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
            showMessage("Não foi possível carregar o arquivo selecionado.")
            return
        }

        val addedBy = room.localParticipant?.name ?: _uiState.value.currentUser?.username ?: "Você"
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
                playbackService?.loadMedia(
                    url = source.url,
                    title = source.title,
                    playWhenReady = true,
                    explicitMimeType = source.mimeType
                )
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
                        snackbarMessage = "Arquivo carregado na sala: ${serverInfo.fileName}"
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Sem permissão para colocar vídeos ou mídias.")
            }
    }

    fun loadDetectedWebStream(stream: DetectedWebStream) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserAddMedia) {
            showMessage("Você não tem permissão para colocar vídeos ou mídias.")
            return
        }
        applyValidatedWebStream(
            room = room,
            url = stream.url,
            title = stream.title.ifBlank { inferTitleFromUrl(stream.url) },
            mimeType = stream.mimeType ?: inferMimeType(stream.url),
            headers = stream.headers
        )
    }

    fun loadYouTubeWebUrl(rawUrl: String, pageTitle: String? = null) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserAddMedia) {
            showMessage("Você não tem permissão para colocar vídeos ou mídias.")
            return
        }
        val videoId = YouTubeUrlHelper.extractVideoId(rawUrl)
        if (videoId == null) {
            showMessage("Abra um vídeo específico no YouTube antes de tocar na sala.")
            return
        }
        val canonicalUrl = YouTubeUrlHelper.canonicalWatchUrl(videoId)
        val cleanTitle = pageTitle
            ?.replace(" - YouTube", "", ignoreCase = true)
            ?.trim()
            ?.takeIf { it.isNotBlank() && !it.equals("YouTube", ignoreCase = true) }
            ?: "Vídeo do YouTube"
        applyYouTubeMediaSource(
            room = room,
            canonicalUrl = canonicalUrl,
            title = cleanTitle
        )
    }

    private fun applyYouTubeMediaSource(
        room: RoomState,
        canonicalUrl: String,
        title: String
    ) {
        val addedBy = room.localParticipant?.name ?: _uiState.value.currentUser?.username ?: "Você"
        val source = RoomMediaSource(
            url = canonicalUrl,
            title = title,
            type = MediaSourceType.WEB_STREAM,
            mimeType = YouTubeUrlHelper.MIME_TYPE_YOUTUBE,
            addedByName = addedBy,
            headers = emptyMap()
        )
        repository.setMediaSource(source)
            .onSuccess {
                // Encerra mídia anterior do ExoPlayer para evitar áudio duplicado
                playbackService?.clearMedia()
                repository.updatePlayback(isPlaying = true, positionMs = 0L)
                rtdbRoomClient.patchMediaSource(
                    roomId = room.roomCode,
                    source = source,
                    isP2pLocal = false,
                    updatedBy = room.localUserId
                )
                p2pSessionManager.broadcastSyncCommand(
                    P2pProtocol.SyncCommand.ChangeMedia(
                        url = canonicalUrl,
                        title = title,
                        mimeType = YouTubeUrlHelper.MIME_TYPE_YOUTUBE,
                        fileSize = -1L,
                        isP2pLocal = false,
                        addedByName = addedBy,
                        senderId = room.localUserId,
                        headers = emptyMap()
                    )
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        playback = PlaybackSnapshot(
                            mediaUrl = canonicalUrl,
                            mediaTitle = title,
                            isPlaying = true,
                            isBuffering = false,
                            currentPositionMs = 0L,
                            durationMs = 0L
                        ),
                        youtubeSeekCommandTick = it.youtubeSeekCommandTick + 1
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Sem permissão para colocar vídeos ou mídias.")
            }
    }

    fun onYouTubePlaybackStateChanged(
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        fromUserInteraction: Boolean
    ) {
        val room = _uiState.value.roomState ?: return
        val media = room.mediaSource ?: return
        if (!YouTubeUrlHelper.isYouTubeUrl(media.url)) return

        val prev = _uiState.value.playback
        val clampedPos = positionMs.coerceAtLeast(0L)
        val clampedDur = durationMs.coerceAtLeast(prev.durationMs)
        _uiState.update {
            it.copy(
                playback = it.playback.copy(
                    mediaUrl = media.url,
                    mediaTitle = media.title,
                    isPlaying = isPlaying,
                    isBuffering = false,
                    currentPositionMs = clampedPos,
                    durationMs = clampedDur
                )
            )
        }
        if (fromUserInteraction && room.canLocalUserPauseVideo) {
            repository.updatePlayback(isPlaying = isPlaying, positionMs = clampedPos)
            rtdbRoomClient.patchPlayback(room.roomCode, isPlaying, clampedPos, room.localUserId)
            val now = System.currentTimeMillis()
            p2pSessionManager.broadcastSyncCommand(
                if (isPlaying) {
                    P2pProtocol.SyncCommand.Play(clampedPos, now, room.localUserId)
                } else {
                    P2pProtocol.SyncCommand.Pause(clampedPos, now, room.localUserId)
                }
            )
        }
    }

    fun loadDirectMediaUrl(rawUrl: String, customTitle: String? = null) {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserAddMedia) {
            showMessage("Você não tem permissão para colocar vídeos ou mídias.")
            return
        }

        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            showMessage("Informe um link válido começando com http:// ou https://")
            return
        }

        if (YouTubeUrlHelper.isYouTubeUrl(trimmed)) {
            loadYouTubeWebUrl(trimmed, customTitle)
            return
        }

        viewModelScope.launch {
            val probed = webStreamProbe.probe(
                url = trimmed,
                headers = emptyMap(),
                allowFallbackOnNetworkError = true
            )
            if (probed == null) {
                showMessage("Link não suportado diretamente. Abra o site na aba Web para encontrar o vídeo.")
                return@launch
            }
            val currentRoom = _uiState.value.roomState ?: return@launch
            val inferredTitle = customTitle?.takeIf { it.isNotBlank() }
                ?: inferTitleFromUrl(probed.resolvedUrl)
            applyValidatedWebStream(
                room = currentRoom,
                url = probed.resolvedUrl,
                title = inferredTitle,
                mimeType = probed.mimeType,
                headers = probed.headers
            )
        }
    }

    private fun applyValidatedWebStream(
        room: RoomState,
        url: String,
        title: String,
        mimeType: String,
        headers: Map<String, String>
    ) {
        val addedBy = room.localParticipant?.name ?: _uiState.value.currentUser?.username ?: "Você"
        val shareableHeaders = WebStreamProbe.shareableHeaders(headers)

        val source = RoomMediaSource(
            url = url,
            title = title,
            type = MediaSourceType.WEB_STREAM,
            mimeType = mimeType,
            addedByName = addedBy,
            headers = headers
        )

        repository.setMediaSource(source)
            .onSuccess {
                playbackService?.loadMedia(
                    url = source.url,
                    title = source.title,
                    playWhenReady = true,
                    httpHeaders = headers,
                    explicitMimeType = mimeType
                )
                rtdbRoomClient.patchMediaSource(
                    roomId = room.roomCode,
                    source = source.copy(headers = shareableHeaders),
                    isP2pLocal = false,
                    updatedBy = room.localUserId
                )
                p2pSessionManager.broadcastSyncCommand(
                    P2pProtocol.SyncCommand.ChangeMedia(
                        url = url,
                        title = title,
                        mimeType = mimeType,
                        fileSize = -1L,
                        isP2pLocal = false,
                        addedByName = addedBy,
                        senderId = room.localUserId,
                        headers = shareableHeaders
                    )
                )
                _uiState.update {
                    it.copy(
                        activeTab = RoomTab.PLAYER,
                        snackbarMessage = "Vídeo sincronizado na sala: $title"
                    )
                }
            }
            .onFailure { err ->
                showMessage(err.message ?: "Sem permissão para colocar vídeos ou mídias.")
            }
    }

    fun onWebStreamDetected(url: String, headers: Map<String, String>) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) return
        if (!probedCandidateUrls.add(cleanUrl)) return

        viewModelScope.launch {
            val probed = webStreamProbe.probe(
                url = cleanUrl,
                headers = headers,
                allowFallbackOnNetworkError = false
            ) ?: return@launch

            _uiState.update { state ->
                if (state.detectedStreams.any { it.url == probed.resolvedUrl }) {
                    state
                } else {
                    val detected = DetectedWebStream(
                        url = probed.resolvedUrl,
                        title = inferTitleFromUrl(probed.resolvedUrl),
                        extension = probed.badgeLabel,
                        mimeType = probed.mimeType,
                        headers = probed.headers
                    )
                    state.copy(
                        detectedStreams = (listOf(detected) + state.detectedStreams).take(12)
                    )
                }
            }
        }
    }

    fun updateBrowserUrl(url: String) {
        _uiState.update { it.copy(browserCurrentUrl = url) }
    }

    fun clearDetectedStreams() {
        probedCandidateUrls.clear()
        _uiState.update { it.copy(detectedStreams = emptyList()) }
    }

    fun togglePlayPause() {
        val room = _uiState.value.roomState ?: return
        if (!room.canLocalUserPauseVideo) {
            showMessage("Você não tem permissão para pausar ou controlar o vídeo.")
            return
        }

        val activeMedia = room.mediaSource
        if (activeMedia != null && YouTubeUrlHelper.isYouTubeUrl(activeMedia.url)) {
            val snap = _uiState.value.playback
            val targetPlaying = !snap.isPlaying
            val pos = snap.currentPositionMs
            val now = System.currentTimeMillis()
            _uiState.update { it.copy(playback = it.playback.copy(isPlaying = targetPlaying)) }
            repository.updatePlayback(isPlaying = targetPlaying, positionMs = pos)
            rtdbRoomClient.patchPlayback(room.roomCode, targetPlaying, pos, room.localUserId)
            p2pSessionManager.broadcastSyncCommand(
                if (targetPlaying) {
                    P2pProtocol.SyncCommand.Play(pos, now, room.localUserId)
                } else {
                    P2pProtocol.SyncCommand.Pause(pos, now, room.localUserId)
                }
            )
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
        if (!room.canLocalUserPauseVideo) {
            showMessage("Você não tem permissão para pausar ou controlar o vídeo.")
            return
        }
        val clamped = positionMs.coerceAtLeast(0L)
        val playing = _uiState.value.playback.isPlaying
        val activeMedia = room.mediaSource
        if (activeMedia != null && YouTubeUrlHelper.isYouTubeUrl(activeMedia.url)) {
            _uiState.update {
                it.copy(
                    playback = it.playback.copy(currentPositionMs = clamped),
                    youtubeSeekCommandTick = it.youtubeSeekCommandTick + 1
                )
            }
        } else {
            playbackService?.seekTo(clamped)
        }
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

    // ---- Room Permissions & Moderation ----

    fun updateRoomPermissions(permissions: RoomPermissions) {
        val room = _uiState.value.roomState ?: return
        repository.updateRoomPermissions(permissions)
            .onSuccess { updated ->
                rtdbRoomClient.patchRoomPermissions(room.roomCode, updated, room.localUserId)
            }
            .onFailure { err ->
                showMessage(err.message ?: "Sem permissão para alterar configurações.")
            }
    }

    fun updateParticipantOverrides(participantId: String, overrides: ParticipantPermissionOverrides) {
        val room = _uiState.value.roomState ?: return
        repository.updateParticipantOverrides(participantId, overrides)
            .onSuccess { updatedParticipant ->
                rtdbRoomClient.upsertParticipant(room.roomCode, updatedParticipant)
            }
            .onFailure { err ->
                showMessage(err.message ?: "Não foi possível alterar as permissões.")
            }
    }

    fun setParticipantAdmin(participantId: String, makeAdmin: Boolean) {
        val room = _uiState.value.roomState ?: return
        repository.setParticipantAdminRole(participantId, makeAdmin)
            .onSuccess { updatedParticipant ->
                rtdbRoomClient.upsertParticipant(room.roomCode, updatedParticipant)
                val label = if (makeAdmin) "${updatedParticipant.name} agora é Admin."
                else "${updatedParticipant.name} voltou para Convidado."
                showMessage(label)
            }
            .onFailure { err ->
                showMessage(err.message ?: "Apenas o anfitrião pode definir administradores.")
            }
    }

    fun banParticipant(participantId: String) {
        val room = _uiState.value.roomState ?: return
        repository.banParticipant(participantId)
            .onSuccess { bannedRecord ->
                rtdbRoomClient.putBannedUser(room.roomCode, bannedRecord)
                p2pSessionManager.broadcastSyncCommand(
                    P2pProtocol.SyncCommand.BanUser(
                        targetUserId = bannedRecord.id,
                        targetName = bannedRecord.name,
                        senderId = room.localUserId
                    )
                )
                p2pSessionManager.disconnectPeer(bannedRecord.id)
                showMessage("${bannedRecord.name} foi banido da sala.")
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

    // ---- Hold-to-Talk Voice ----

    @Volatile
    private var pttPressActive: Boolean = false

    fun hasRecordAudioPermission(): Boolean = pttRecorder.hasRecordPermission()

    fun startPushToTalk(): Boolean {
        val room = _uiState.value.roomState
        if (room != null && !room.canLocalUserSpeak) {
            showMessage("Você não tem permissão para falar no áudio desta sala.")
            return false
        }
        lastSpeechSyncAtMs = 0L
        pttPressActive = true
        val started = pttRecorder.startRecording { pcmBytes, level ->
            // Pacote obsoleto (soltou/cancelou/saiu da tela): nunca republica "falando".
            if (!pttPressActive) return@startRecording
            repository.publishVoicePacket(pcmBytes, level)
            p2pSessionManager.broadcastPttVoicePacket(pcmBytes)

            val activeRoom = _uiState.value.roomState
            val now = System.currentTimeMillis()
            if (activeRoom != null && now - lastSpeechSyncAtMs >= 100L) {
                lastSpeechSyncAtMs = now
                val normalizedLevel = level.coerceIn(0f, 1f)
                rtdbRoomClient.patchParticipantSpeech(
                    roomId = activeRoom.roomCode,
                    participantId = activeRoom.localUserId,
                    isSpeaking = true,
                    speechLevel = normalizedLevel
                )
                p2pSessionManager.broadcastSyncCommand(
                    P2pProtocol.SyncCommand.PttState(
                        senderId = activeRoom.localUserId,
                        senderName = activeRoom.localParticipant?.name
                            ?: _uiState.value.currentUser?.username
                            ?: "Você",
                        isSpeaking = true,
                        voiceLevel = normalizedLevel
                    )
                )
            }
        }
        if (!started) {
            pttPressActive = false
        }
        if (started && room != null) {
            lastSpeechSyncAtMs = System.currentTimeMillis()
            repository.setLocalSpeaking(isSpeaking = true, voiceLevel = 0.2f)
            rtdbRoomClient.patchParticipantSpeech(
                roomId = room.roomCode,
                participantId = room.localUserId,
                isSpeaking = true,
                speechLevel = 0.2f
            )
            p2pSessionManager.broadcastSyncCommand(
                P2pProtocol.SyncCommand.PttState(
                    senderId = room.localUserId,
                    senderName = room.localParticipant?.name ?: _uiState.value.currentUser?.username ?: "Você",
                    isSpeaking = true,
                    voiceLevel = 0.2f
                )
            )
        }
        return started
    }

    fun stopPushToTalk() {
        // Fecha o portão antes de tudo: callback em voo não republica "falando"
        // depois do patch de parada abaixo. Idempotente: soltar, cancelar gesto,
        // sair da tela ou perder foco podem chamar quantas vezes for.
        pttPressActive = false
        val room = _uiState.value.roomState
        lastSpeechSyncAtMs = 0L
        pttRecorder.stopRecording()
        repository.setLocalSpeaking(isSpeaking = false, voiceLevel = 0f)
        if (room != null) {
            rtdbRoomClient.patchParticipantSpeech(
                roomId = room.roomCode,
                participantId = room.localUserId,
                isSpeaking = false,
                speechLevel = 0f
            )
            p2pSessionManager.broadcastSyncCommand(
                P2pProtocol.SyncCommand.PttState(
                    senderId = room.localUserId,
                    senderName = room.localParticipant?.name ?: _uiState.value.currentUser?.username ?: "Você",
                    isSpeaking = false,
                    voiceLevel = 0f
                )
            )
        }
        audioRouteMonitor.refresh()
    }

    // ---- Sharing & Snackbars ----

    fun buildInviteShareText(): String {
        val room = _uiState.value.roomState ?: return ""
        val httpsLink = AppNetworkConfig.buildRoomHttpsLink(room.roomCode)
        val deepLink = AppNetworkConfig.buildRoomDeepLink(room.roomCode)
        val mediaHint = room.mediaSource?.let { "\nAssistindo agora: ${it.title}" } ?: ""
        return "Entre na sala \"${room.displayRoomName}\" no SyncWave!\n" +
            "Código: ${room.roomCode}\n" +
            "Link: $httpsLink\n" +
            "Abrir no app: $deepLink$mediaHint"
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    // ---- Remote Sync Handlers ----

    private fun handleRemoteRoomDocument(doc: RemoteRoomDocument) {
        val room = _uiState.value.roomState ?: return

        // Enforce ban immediately if local user appears in /rooms/{roomId}/banned
        if (doc.bannedUsers.any { it.id == room.localUserId }) {
            leaveRoom()
            showMessage("Você foi banido da sala.")
            return
        }

        // Detect newly joined & departed participants (with debounce for departure sound)
        val remoteIds = doc.participants.map { it.id }.toSet()
        if (!hasInitialParticipantsSnapshot) {
            knownRoomParticipantIds.addAll(remoteIds)
            knownRoomParticipantIds.add(room.localUserId)
            hasInitialParticipantsSnapshot = true
        } else {
            val newlyJoined = remoteIds.filter { id ->
                id != room.localUserId && id !in knownRoomParticipantIds
            }
            val departed = knownRoomParticipantIds.filter { id ->
                id != room.localUserId && id !in remoteIds
            }

            // Cancela eventual timer de saída se a pessoa voltou rapidamente (micro-oscilação)
            remoteIds.forEach { id ->
                pendingLeaveChimeJobs.remove(id)?.cancel()
            }

            knownRoomParticipantIds.retainAll(remoteIds + room.localUserId)
            knownRoomParticipantIds.addAll(remoteIds)

            if (newlyJoined.isNotEmpty()) {
                roomSoundEffects.playParticipantJoinChime()
            }
            departed.forEach { leftId ->
                if (!pendingLeaveChimeJobs.containsKey(leftId)) {
                    pendingLeaveChimeJobs[leftId] = viewModelScope.launch {
                        delay(2_200L)
                        pendingLeaveChimeJobs.remove(leftId)
                        val stillAbsent = _uiState.value.roomState?.participants?.none { it.id == leftId } == true
                        if (stillAbsent && _uiState.value.roomState != null) {
                            roomSoundEffects.playParticipantLeaveChime()
                        }
                    }
                }
            }
        }

        // Atualiza indicador leve de digitação excluindo o usuário local
        val typingOthers = doc.typingUsers
            .filterKeys { it != room.localUserId }
            .values
            .distinct()
        if (typingOthers != _uiState.value.typingParticipantNames) {
            _uiState.update { it.copy(typingParticipantNames = typingOthers) }
        }

        // Failover automático de Anfitrião: se o hostId sumiu da lista de ativos,
        // elege deterministicamente o participante ativo com menor joinedAtMs via transação atômica.
        val activeParticipantsWithSelf = buildList {
            addAll(doc.participants)
            if (none { it.id == room.localUserId }) {
                room.localParticipant?.let { add(it) }
            }
        }
        val hostStillActive = doc.hostId.isNotBlank() &&
            activeParticipantsWithSelf.any { it.id == doc.hostId }
        val resolvedHostId = if (hostStillActive) {
            doc.hostId
        } else {
            val elected = activeParticipantsWithSelf
                .sortedWith(compareBy<com.example.data.RoomParticipant> { it.joinedAtMs }.thenBy { it.id })
                .firstOrNull()
            if (elected != null && elected.id == room.localUserId) {
                rtdbRoomClient.claimHostAtomic(room.roomCode, doc.hostId, room.localUserId)
                room.localUserId
            } else {
                elected?.id ?: doc.hostId
            }
        }

        val livePositionMs = computeLivePositionMs(
            basePositionMs = doc.positionMs,
            positionUpdatedAtMs = doc.positionUpdatedAtMs,
            isPlaying = doc.isPlaying
        )

        repository.applyRemoteRoomDocument(
            remoteRoomName = doc.roomName,
            remoteIsPublic = doc.isPublic,
            remoteHostId = resolvedHostId,
            permissions = doc.permissions,
            isPlaying = doc.isPlaying,
            positionMs = livePositionMs,
            mediaSource = doc.mediaSource,
            remoteParticipants = doc.participants,
            remoteBannedUsers = doc.bannedUsers
        )

        // Immediately stop voice transmission if speak permission was revoked
        val updatedRoom = repository.roomState.value
        if (updatedRoom != null && _uiState.value.pttTelemetry.isTransmitting && !updatedRoom.canLocalUserSpeak) {
            stopPushToTalk()
            showMessage("Seu áudio na sala foi desativado.")
        }

        // Apply playback/media updates sent by another participant
        if (doc.updatedBy.isNotBlank() &&
            doc.updatedBy != room.localUserId &&
            doc.updatedAtMs > lastAppliedRemoteUpdateAtMs
        ) {
            lastAppliedRemoteUpdateAtMs = doc.updatedAtMs
            val remoteMedia = doc.mediaSource
            if (remoteMedia != null && YouTubeUrlHelper.isYouTubeUrl(remoteMedia.url)) {
                playbackService?.clearMedia()
                val currentPlayback = _uiState.value.playback
                val shouldSeek = remoteMedia.url != currentPlayback.mediaUrl ||
                    abs(currentPlayback.currentPositionMs - doc.positionMs) > 1_500L
                _uiState.update {
                    it.copy(
                        playback = it.playback.copy(
                            mediaUrl = remoteMedia.url,
                            mediaTitle = remoteMedia.title,
                            isPlaying = doc.isPlaying,
                            isBuffering = false,
                            currentPositionMs = if (shouldSeek) doc.positionMs else it.playback.currentPositionMs
                        ),
                        youtubeSeekCommandTick = if (shouldSeek) it.youtubeSeekCommandTick + 1 else it.youtubeSeekCommandTick
                    )
                }
                return
            }

            val service = playbackService ?: return
            val currentSnap = service.snapshot.value

            if (remoteMedia != null &&
                remoteMedia.type != MediaSourceType.LOCAL_HTTP &&
                remoteMedia.url.isNotBlank() &&
                remoteMedia.url != currentSnap.mediaUrl
            ) {
                service.loadMedia(
                    url = remoteMedia.url,
                    title = remoteMedia.title,
                    playWhenReady = doc.isPlaying,
                    startPositionMs = doc.positionMs,
                    httpHeaders = remoteMedia.headers,
                    explicitMimeType = remoteMedia.mimeType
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
                                    senderId = room.localUserId,
                                    headers = WebStreamProbe.shareableHeaders(media.headers)
                                )
                            )
                        }
                    }
                }
            }

            is P2pInboundEvent.PeerDisconnected -> {
                // Presence removal is handled authoritatively by Firebase onDisconnect()
            }

            is P2pInboundEvent.RemoteLocalFileReady -> {
                val effectiveMime = if (event.meta.fileName.lowercase(Locale.US).endsWith(".mkv")) {
                    "video/x-matroska"
                } else {
                    event.meta.mimeType
                }
                val source = RoomMediaSource(
                    url = event.localProxyUrl,
                    title = event.meta.fileName,
                    type = MediaSourceType.LOCAL_HTTP,
                    mimeType = effectiveMime,
                    addedByName = event.meta.addedByName
                )
                repository.applyRemoteMediaSource(source)
                playbackService?.loadMedia(
                    url = event.localProxyUrl,
                    title = event.meta.fileName,
                    playWhenReady = true,
                    explicitMimeType = effectiveMime
                )
                showMessage("Reproduzindo arquivo da sala: ${event.meta.fileName}")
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
        val sender = room.participants.firstOrNull { it.id == fromPeerId }
        val canSenderPause = fromPeerId == room.hostId ||
            !room.isLocalUserHost ||
            (sender != null && room.canParticipantPauseVideo(sender)) ||
            room.permissions.everyoneCanPause
        val canSenderAddMedia = fromPeerId == room.hostId ||
            !room.isLocalUserHost ||
            (sender != null && room.canParticipantAddMedia(sender)) ||
            room.permissions.everyoneCanAddMedia

        when (cmd) {
            is P2pProtocol.SyncCommand.PeerHello -> {
                repository.upsertRemoteParticipant(
                    id = cmd.userId,
                    name = cmd.userName,
                    role = if (cmd.isHost) ParticipantRole.HOST else ParticipantRole.GUEST
                )
            }

            is P2pProtocol.SyncCommand.Play -> {
                if (!canSenderPause) return
                val isYt = YouTubeUrlHelper.isYouTubeUrl(room.mediaSource?.url)
                if (isYt) {
                    _uiState.update {
                        it.copy(
                            playback = it.playback.copy(isPlaying = true, currentPositionMs = cmd.positionMs),
                            youtubeSeekCommandTick = it.youtubeSeekCommandTick + 1
                        )
                    }
                } else {
                    playbackService?.seekTo(cmd.positionMs)
                    playbackService?.play()
                }
                repository.applyRemotePlayback(isPlaying = true, positionMs = cmd.positionMs)
                if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
            }

            is P2pProtocol.SyncCommand.Pause -> {
                if (!canSenderPause) return
                val isYt = YouTubeUrlHelper.isYouTubeUrl(room.mediaSource?.url)
                if (isYt) {
                    _uiState.update {
                        it.copy(
                            playback = it.playback.copy(isPlaying = false, currentPositionMs = cmd.positionMs),
                            youtubeSeekCommandTick = it.youtubeSeekCommandTick + 1
                        )
                    }
                } else {
                    playbackService?.seekTo(cmd.positionMs)
                    playbackService?.pause()
                }
                repository.applyRemotePlayback(isPlaying = false, positionMs = cmd.positionMs)
                if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
            }

            is P2pProtocol.SyncCommand.Seek -> {
                if (!canSenderPause) return
                val isYt = YouTubeUrlHelper.isYouTubeUrl(room.mediaSource?.url)
                if (isYt) {
                    _uiState.update {
                        it.copy(
                            playback = it.playback.copy(currentPositionMs = cmd.positionMs),
                            youtubeSeekCommandTick = it.youtubeSeekCommandTick + 1
                        )
                    }
                } else {
                    playbackService?.seekTo(cmd.positionMs)
                }
                repository.applyRemotePlayback(
                    isPlaying = _uiState.value.playback.isPlaying,
                    positionMs = cmd.positionMs
                )
                if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
            }

            is P2pProtocol.SyncCommand.ChangeMedia -> {
                if (!canSenderAddMedia) return
                if (!cmd.isP2pLocal && cmd.url.isNotBlank()) {
                    val source = RoomMediaSource(
                        url = cmd.url,
                        title = cmd.title,
                        type = MediaSourceType.WEB_STREAM,
                        mimeType = cmd.mimeType,
                        addedByName = cmd.addedByName,
                        headers = cmd.headers
                    )
                    repository.applyRemoteMediaSource(source)
                    if (YouTubeUrlHelper.isYouTubeUrl(cmd.url)) {
                        playbackService?.clearMedia()
                        _uiState.update {
                            it.copy(
                                playback = PlaybackSnapshot(
                                    mediaUrl = cmd.url,
                                    mediaTitle = cmd.title,
                                    isPlaying = true,
                                    currentPositionMs = 0L
                                ),
                                youtubeSeekCommandTick = it.youtubeSeekCommandTick + 1
                            )
                        }
                    } else {
                        playbackService?.loadMedia(
                            url = cmd.url,
                            title = cmd.title,
                            playWhenReady = true,
                            httpHeaders = cmd.headers,
                            explicitMimeType = cmd.mimeType
                        )
                    }
                    if (room.isLocalUserHost) p2pSessionManager.broadcastSyncCommand(cmd)
                }
            }

            is P2pProtocol.SyncCommand.GuestControlPolicy -> {
                // Granular permissions are synced authoritatively via RTDB rooms/{code}/state/permissions
            }

            is P2pProtocol.SyncCommand.BanUser -> {
                if (cmd.targetUserId == room.localUserId) {
                    leaveRoom()
                    showMessage("Você foi banido da sala.")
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
                // Segurança: se o aviso de parada se perder, o "falando" expira sozinho.
                remoteVoiceDecayJobs.remove(cmd.senderId)?.cancel()
                if (cmd.isSpeaking) {
                    remoteVoiceDecayJobs[cmd.senderId] = viewModelScope.launch {
                        delay(3000L)
                        repository.applyRemoteSpeakingState(cmd.senderId, cmd.senderName, isSpeaking = false, voiceLevel = 0f)
                        remoteVoiceDecayJobs.remove(cmd.senderId)
                    }
                }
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

    private fun inferTitleFromUrl(url: String): String {
        val segment = runCatching {
            Uri.parse(url).lastPathSegment
        }.getOrNull()
        return segment
            ?.substringBefore('?')
            ?.takeIf { it.isNotBlank() && it.length <= 64 }
            ?: "Vídeo Web"
    }

    private fun inferMimeType(url: String): String {
        val lower = url.lowercase(Locale.US)
        return when {
            lower.contains(".m3u8") -> "application/x-mpegURL"
            lower.contains(".mpd") -> "application/dash+xml"
            lower.contains(".mp3") -> "audio/mpeg"
            lower.contains(".webm") -> "video/webm"
            lower.contains(".mkv") -> "video/x-matroska"
            else -> "video/mp4"
        }
    }

    override fun onCleared() {
        authIdTokenListener?.let { listener ->
            runCatching {
                SyncWaveFirebaseBootstrap.getFirebaseAuth(getApplication())?.removeIdTokenListener(listener)
            }
        }
        authIdTokenListener = null
        rtdbRoomClient.stopConnectionMonitor()
        socialRepository.stopPresenceTracking(markOfflineNow = true)
        val room = _uiState.value.roomState
        if (room != null) {
            val remainingOthers = room.participants
                .filter { it.id != room.localUserId }
                .sortedWith(compareBy<com.example.data.RoomParticipant> { it.joinedAtMs }.thenBy { it.id })
            if (room.isLocalUserHost && remainingOthers.isNotEmpty()) {
                rtdbRoomClient.patchHostId(room.roomCode, remainingOthers.first().id, room.localUserId)
            } else if (remainingOthers.isEmpty()) {
                rtdbRoomClient.markRoomEmptyTimestamp(room.roomCode, System.currentTimeMillis())
            }
            rtdbRoomClient.clearParticipantPresence(room.roomCode, room.localUserId)
            if (room.isPublic && remainingOthers.isEmpty()) {
                rtdbRoomClient.removePublicRoom(room.roomCode)
            }
        }
        pttRecorder.stopRecording()
        audioRouteMonitor.stop()
        localHttpServer.stop()
        rtdbRoomClient.stopObservingPublicRooms()
        rtdbRoomClient.disconnect()
        p2pSessionManager.release()
        super.onCleared()
    }
}
