package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import com.example.ui.components.SyncWaveTopSnackbarHost
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.p2p.AppNetworkConfig
import com.example.service.ChatNotificationHelper
import com.example.service.SyncWavePlaybackService
import com.example.ui.components.CinemaAmbientBackdrop
import com.example.ui.components.SyncWaveOfficialLogoMark
import com.example.ui.components.SyncWaveIntroOverlay
import com.example.ui.components.SyncWaveWordmark
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FullscreenPlayerOverlay
import com.example.ui.screens.HomeShellScreen
import com.example.ui.screens.OnboardingTutorialOverlay
import com.example.ui.screens.RoomShellScreen
import com.example.ui.theme.CinemaCoral
import com.example.ui.theme.CinemaPlumBase
import com.example.ui.theme.CinemaTextSecondary
import com.example.ui.theme.SyncWaveTheme
import com.example.viewmodel.SyncWaveViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SyncWaveViewModel by viewModels()
    private var isServiceBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? SyncWavePlaybackService.LocalBinder ?: return
            isServiceBound = true
            viewModel.attachPlaybackService(binder.getService())
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isServiceBound = false
            viewModel.detachPlaybackService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        extractDeepLinkRoomCode(intent)?.let { roomCode ->
            viewModel.handleIncomingDeepLink(roomCode)
        }
        handleNotificationIntentIfPresent(intent)

        val serviceIntent = SyncWavePlaybackService.startServiceIntent(this)
        startService(serviceIntent)
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)

        setContent {
            SyncWaveTheme {
                SyncWaveAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegroundChanged(true)
    }

    override fun onStop() {
        viewModel.onAppForegroundChanged(false)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLinkRoomCode(intent)?.let { roomCode ->
            viewModel.handleIncomingDeepLink(roomCode)
        }
        handleNotificationIntentIfPresent(intent)
    }

    private fun handleNotificationIntentIfPresent(intent: Intent?) {
        val roomCode = intent?.getStringExtra(ChatNotificationHelper.EXTRA_OPEN_ROOM_CODE)
        val partnerId = intent?.getStringExtra(ChatNotificationHelper.EXTRA_OPEN_PRIVATE_PARTNER_ID)
        if (!roomCode.isNullOrBlank() || !partnerId.isNullOrBlank()) {
            viewModel.handleNotificationOpen(roomCode, partnerId)
        }
    }

    override fun onDestroy() {
        if (isServiceBound) {
            runCatching { unbindService(serviceConnection) }
            isServiceBound = false
            viewModel.detachPlaybackService()
        }
        super.onDestroy()
    }

    private fun extractDeepLinkRoomCode(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val isCustomScheme = data.scheme.equals("syncwave", ignoreCase = true) &&
            data.host.equals("entrar", ignoreCase = true)
        val isHttpsInvite = data.scheme.equals("https", ignoreCase = true) &&
            data.host.equals(AppNetworkConfig.DEEP_LINK_HTTPS_HOST, ignoreCase = true) &&
            (data.path?.startsWith("/entrar", ignoreCase = true) == true)

        if (!isCustomScheme && !isHttpsInvite) return null
        val salaParam = data.getQueryParameter("sala")
            ?: data.lastPathSegment
            ?: return null
        return salaParam.filter { it.isDigit() }.takeIf { it.length == 6 }
    }
}

@Composable
private fun SyncWaveAppRoot(viewModel: SyncWaveViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exoPlayer by viewModel.exoPlayer.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showIntro by remember { mutableStateOf(true) }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onLocalFilePicked(uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.showMessage("Microfone liberado! Segure para falar com quem está na sala.")
        } else {
            viewModel.showMessage("Permissão de microfone negada. Voz indisponível por enquanto.")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    fun handleVoicePressStart() {
        val activeRoom = uiState.roomState
        if (activeRoom != null && !activeRoom.canLocalUserSpeak) {
            viewModel.showMessage("O anfitrião desativou a voz para você nesta sala.")
            return
        }
        if (!viewModel.hasRecordAudioPermission()) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        viewModel.startPushToTalk()
    }

    fun handleShareInvite() {
        val text = viewModel.buildInviteShareText()
        if (text.isBlank()) return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Convite SyncWave")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar link da sala"))
    }

    fun handleCopyRoomCode(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Código SyncWave", code))
        viewModel.showMessage("Código $code copiado!")
    }

    fun handleQuickCopyInviteLink() {
        val inviteUrl = viewModel.createQuickPrivateRoomAndGetInviteUrl()
        if (!inviteUrl.isNullOrBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Convite SyncWave", inviteUrl))
            viewModel.showMessage("Sala privada aberta e link de convite copiado!")
        }
    }

    val currentUser = uiState.currentUser
    val activeRoom = uiState.roomState

    when {
        uiState.isAuthChecking -> {
            CinemaAmbientBackdrop(contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SyncWaveOfficialLogoMark(size = 92.dp, cornerRadius = 26.dp)
                    Spacer(modifier = Modifier.height(18.dp))
                    SyncWaveWordmark(fontSize = 32.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Assistir junto, sentir perto",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinemaTextSecondary
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    CircularProgressIndicator(
                        color = CinemaCoral,
                        strokeWidth = 2.8.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        currentUser == null -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = CinemaPlumBase,
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    AuthScreen(
                        isLoading = uiState.authLoading,
                        errorMessage = uiState.authError,
                        pendingRoomCode = uiState.pendingDeepLinkRoomCode,
                        initialSavedEmail = uiState.lastSavedEmail,
                        onSignUp = viewModel::signUpWithEmail,
                        onSignIn = viewModel::signInWithEmail,
                        onResetPassword = viewModel::sendPasswordResetEmail,
                        onGoogleSignIn = { viewModel.signInWithGoogle(context) },
                        onQuickGuestSignIn = viewModel::signInAnonymously,
                        contentPadding = innerPadding
                    )
                }
                SyncWaveTopSnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                )
            }
        }

        activeRoom == null -> {
            HomeShellScreen(
                currentUser = currentUser,
                isSavingProfile = uiState.isSavingProfile,
                daysTogetherCount = uiState.daysTogetherCount,
                sharedReactions = uiState.sharedReactions,
                social = uiState.social,
                isLoadingSocial = uiState.isLoadingSocial,
                roomNameInput = uiState.createRoomNameInput,
                isPublicRoom = uiState.createRoomIsPublic,
                joinCode = uiState.joinCodeInput,
                publicRoomSearchQuery = uiState.publicRoomSearchQuery,
                publicRooms = uiState.publicRooms,
                snackbarHostState = snackbarHostState,
                onRoomNameChange = viewModel::updateCreateRoomName,
                onIsPublicRoomChange = viewModel::updateCreateRoomIsPublic,
                onJoinCodeChange = viewModel::updateJoinCode,
                onPublicRoomSearchChange = viewModel::updatePublicRoomSearchQuery,
                onCreateRoom = viewModel::createRoom,
                onOpenCouplePrivateRoom = viewModel::openCouplePrivateRoom,
                onJoinRoom = viewModel::joinRoom,
                onJoinPublicRoom = viewModel::joinPublicRoom,
                onQuickCopyInviteLink = ::handleQuickCopyInviteLink,
                onSendSharedReaction = viewModel::sendSharedReaction,
                onRefreshSocial = viewModel::refreshSocial,
                onSendFriendRequest = viewModel::sendFriendRequest,
                onRespondFriendRequest = viewModel::respondFriendRequest,
                onSendDatingRequest = viewModel::sendDatingRequest,
                onRespondDatingRequest = viewModel::respondDatingRequest,
                onSaveProfile = viewModel::updateUserProfile,
                onUpdatePrivacySettings = viewModel::updatePrivacySettings,
                onOpenTutorial = viewModel::replayOnboardingTutorial,
                onSignOut = viewModel::signOut
            )

            if (uiState.showOnboardingTutorial) {
                OnboardingTutorialOverlay(
                    onFinish = viewModel::dismissOnboardingTutorial
                )
            }
        }

        uiState.isFullscreen -> {
            FullscreenPlayerOverlay(
                exoPlayer = exoPlayer,
                isPlaying = uiState.playback.isPlaying,
                participants = activeRoom.participants,
                pttTelemetry = uiState.pttTelemetry,
                canPauseVideo = activeRoom.canLocalUserPauseVideo,
                canChat = activeRoom.canLocalUserChat,
                canSpeak = activeRoom.canLocalUserSpeak,
                videoResizeMode = uiState.videoResizeMode,
                resizeBadgeTick = uiState.resizeBadgeTick,
                floatingChatMessages = uiState.floatingChatMessages,
                chatDraft = uiState.chatDraft,
                onTogglePlayPause = viewModel::togglePlayPause,
                onCycleResizeMode = viewModel::cycleVideoResizeMode,
                onChatDraftChange = viewModel::updateChatDraft,
                onSendChatMessage = { viewModel.sendChatMessage() },
                onDismissChatMessage = viewModel::dismissFloatingChatMessage,
                onPttStart = ::handleVoicePressStart,
                onPttEnd = viewModel::stopPushToTalk,
                onExitFullscreen = viewModel::exitFullscreen
            )
        }

        else -> {
            RoomShellScreen(
                uiState = uiState,
                roomState = activeRoom,
                exoPlayer = exoPlayer,
                snackbarHostState = snackbarHostState,
                onSelectTab = viewModel::selectTab,
                onLeaveRoom = viewModel::leaveRoom,
                onCopyCode = { handleCopyRoomCode(activeRoom.roomCode) },
                onShareInvite = ::handleShareInvite,
                onPickLocalFile = {
                    openDocumentLauncher.launch(arrayOf("*/*"))
                },
                onLoadDirectUrl = viewModel::loadDirectMediaUrl,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onSeekRelative = viewModel::seekRelative,
                onYouTubePlaybackStateChanged = viewModel::onYouTubePlaybackStateChanged,
                onCycleResizeMode = viewModel::cycleVideoResizeMode,
                onEnterFullscreen = viewModel::enterFullscreen,
                onChatDraftChange = viewModel::updateChatDraft,
                onSendChatMessage = { viewModel.sendChatMessage() },
                onDismissChatMessage = viewModel::dismissFloatingChatMessage,
                onSendSharedReaction = viewModel::sendSharedReaction,
                onBrowserUrlChanged = viewModel::updateBrowserUrl,
                onWebStreamDetected = viewModel::onWebStreamDetected,
                onSendDetectedStream = viewModel::loadDetectedWebStream,
                onSendYouTubeUrl = viewModel::loadYouTubeWebUrl,
                onClearDetectedStreams = viewModel::clearDetectedStreams,
                onOpenPrivateChat = viewModel::openPrivateChat,
                onClosePrivateChat = viewModel::closePrivateChat,
                onPrivateChatDraftChange = viewModel::updatePrivateChatDraft,
                onSendPrivateChatMessage = viewModel::sendPrivateChatMessage,
                onSendPrivateImageMessage = viewModel::sendPrivateImageMessage,
                onUpdateRoomPermissions = viewModel::updateRoomPermissions,
                onUpdateParticipantOverrides = viewModel::updateParticipantOverrides,
                onSetParticipantAdmin = viewModel::setParticipantAdmin,
                onBanParticipant = viewModel::banParticipant,
                onUnbanParticipant = viewModel::unbanParticipant,
                onSaveProfile = viewModel::updateUserProfile,
                onPttStart = ::handleVoicePressStart,
                onPttEnd = viewModel::stopPushToTalk
            )
        }
    }

    if (showIntro) {
        SyncWaveIntroOverlay(onFinished = { showIntro = false })
    }
}
