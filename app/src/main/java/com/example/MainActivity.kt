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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.SyncWavePlaybackService
import com.example.ui.screens.FullscreenPlayerOverlay
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.RoomShellScreen
import com.example.ui.theme.ObsidianBackground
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

        val serviceIntent = SyncWavePlaybackService.startServiceIntent(this)
        startService(serviceIntent)
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)

        setContent {
            SyncWaveTheme {
                SyncWaveAppRoot(viewModel = viewModel)
            }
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
}

@Composable
private fun SyncWaveAppRoot(viewModel: SyncWaveViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exoPlayer by viewModel.exoPlayer.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // SAF zero-permission OpenDocument picker for local video/* and audio/* files
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onLocalFilePicked(uri)
        }
    }

    // Runtime permission launcher for Push-to-Talk microphone
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.showMessage("Microfone liberado! Segure o botão PTT para falar.")
        } else {
            viewModel.showMessage("Permissão de microfone negada. Push-to-Talk indisponível.")
        }
    }

    // Android 13+ notification permission for ForegroundService media notification
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Optional notification visibility; playback continues either way */ }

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

    fun handlePttStart() {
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
        context.startActivity(Intent.createChooser(shareIntent, "Compartilhar convite da sala"))
    }

    fun handleCopyRoomCode(code: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Código SyncWave", code))
        viewModel.showMessage("Código $code copiado!")
    }

    val activeRoom = uiState.roomState
    when {
        activeRoom == null -> {
            Scaffold(
                containerColor = ObsidianBackground,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                LobbyScreen(
                    nickname = uiState.userNickname,
                    joinCode = uiState.joinCodeInput,
                    audioRoute = uiState.audioRoute,
                    onNicknameChange = viewModel::updateNickname,
                    onJoinCodeChange = viewModel::updateJoinCode,
                    onCreateRoom = viewModel::createRoom,
                    onJoinRoom = viewModel::joinRoom,
                    contentPadding = innerPadding
                )
            }
        }

        uiState.isFullscreen -> {
            FullscreenPlayerOverlay(
                exoPlayer = exoPlayer,
                participants = activeRoom.participants,
                pttTelemetry = uiState.pttTelemetry,
                isZoomFill = uiState.isVideoZoomFill,
                onPttStart = ::handlePttStart,
                onPttEnd = viewModel::stopPushToTalk,
                onExitFullscreen = { viewModel.exitFullscreen(goToPrivateTab = false) }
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
                    openDocumentLauncher.launch(arrayOf("video/*", "audio/*"))
                },
                onLoadDirectUrl = viewModel::loadDirectMediaUrl,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onSeekRelative = viewModel::seekRelative,
                onEnterFullscreen = viewModel::enterFullscreen,
                onBrowserUrlChanged = viewModel::updateBrowserUrl,
                onWebStreamDetected = viewModel::onWebStreamDetected,
                onClearDetectedStreams = viewModel::clearDetectedStreams,
                onPrivateDraftChange = viewModel::updatePrivateNoteDraft,
                onSavePrivateNote = viewModel::savePrivateNote,
                onDeletePrivateNote = viewModel::deletePrivateNote,
                onAllowGuestControlChanged = viewModel::setAllowGuestMediaControl,
                onAddGuestParticipant = viewModel::addGuestParticipant,
                onBanParticipant = viewModel::banParticipant,
                onUnbanParticipant = viewModel::unbanParticipant,
                onToggleParticipantSpeaking = viewModel::toggleParticipantSpeakingForTest,
                onPttStart = ::handlePttStart,
                onPttEnd = viewModel::stopPushToTalk
            )
        }
    }
}
