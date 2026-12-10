package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackSnapshot(
    val mediaUrl: String? = null,
    val mediaTitle: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val playbackState: Int = Player.STATE_IDLE,
    val errorMessage: String? = null
)

/**
 * Foreground mediaPlayback service hosting ExoPlayer + MediaSession.
 * Uses C.USAGE_MEDIA + C.AUDIO_CONTENT_TYPE_MOVIE so Bluetooth headphones remain in A2DP stereo.
 * Keeps playback alive while the host exits fullscreen or uses the Private Mode tabs.
 */
class SyncWavePlaybackService : LifecycleService() {

    companion object {
        const val CHANNEL_ID = "syncwave_playback_channel"
        const val NOTIFICATION_ID = 4107
        const val ACTION_TOGGLE_PLAY = "com.example.syncwave.ACTION_TOGGLE_PLAY"
        const val ACTION_STOP_SERVICE = "com.example.syncwave.ACTION_STOP_SERVICE"

        fun startServiceIntent(context: Context): Intent {
            return Intent(context, SyncWavePlaybackService::class.java)
        }
    }

    inner class LocalBinder : Binder() {
        fun getService(): SyncWavePlaybackService = this@SyncWavePlaybackService
    }

    private val binder = LocalBinder()
    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private var currentTitle: String = ""
    private var currentUrl: String? = null
    private var isForegroundActive = false

    val player: ExoPlayer
        get() = exoPlayer ?: createPlayer().also { exoPlayer = it }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val createdPlayer = createPlayer()
        exoPlayer = createdPlayer
        mediaSession = MediaSession.Builder(this, createdPlayer)
            .setId("syncwave_media_session")
            .build()

        lifecycleScope.launch {
            while (isActive) {
                publishSnapshot()
                delay(250L)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_TOGGLE_PLAY -> {
                val p = player
                if (p.isPlaying) p.pause() else p.play()
                publishSnapshot()
                updateNotification()
            }
            ACTION_STOP_SERVICE -> {
                stopPlaybackAndForeground()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    fun loadMedia(url: String, title: String, playWhenReady: Boolean = true, startPositionMs: Long = 0L) {
        currentUrl = url
        currentTitle = title
        val p = player
        val mediaItem = MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist("SyncWave Hi-Fi Room")
                    .build()
            )
            .build()

        p.setMediaItem(mediaItem, startPositionMs.coerceAtLeast(0L))
        p.prepare()
        p.playWhenReady = playWhenReady

        promoteToForeground()
        publishSnapshot()
        updateNotification()
    }

    fun play() {
        player.play()
        promoteToForeground()
        publishSnapshot()
        updateNotification()
    }

    fun pause() {
        player.pause()
        publishSnapshot()
        updateNotification()
    }

    fun seekTo(positionMs: Long) {
        player.seekTo(positionMs.coerceAtLeast(0L))
        publishSnapshot()
    }

    fun clearMedia() {
        currentUrl = null
        currentTitle = ""
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        _snapshot.value = PlaybackSnapshot()
        if (isForegroundActive) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            isForegroundActive = false
        }
    }

    private fun stopPlaybackAndForeground() {
        clearMedia()
        stopSelf()
    }

    private fun createPlayer(): ExoPlayer {
        val hiFiAudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(this)
            .setAudioAttributes(hiFiAudioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        publishSnapshot()
                        if (isForegroundActive) updateNotification()
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        publishSnapshot()
                        if (isForegroundActive) updateNotification()
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        _snapshot.value = _snapshot.value.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Erro ao reproduzir mídia: ${error.errorCodeName}"
                        )
                    }
                })
            }
    }

    private fun publishSnapshot() {
        val p = exoPlayer ?: return
        val duration = p.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        _snapshot.value = PlaybackSnapshot(
            mediaUrl = currentUrl,
            mediaTitle = currentTitle,
            isPlaying = p.isPlaying,
            isBuffering = p.playbackState == Player.STATE_BUFFERING,
            currentPositionMs = p.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
            bufferedPositionMs = p.bufferedPosition.coerceAtLeast(0L),
            playbackState = p.playbackState,
            errorMessage = if (p.playerError != null) _snapshot.value.errorMessage else null
        )
    }

    private fun promoteToForeground() {
        val notification = buildNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundActive = true
        }
    }

    private fun updateNotification() {
        if (!isForegroundActive) return
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val togglePlayIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SyncWavePlaybackService::class.java).apply { action = ACTION_TOGGLE_PLAY },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val isPlaying = exoPlayer?.isPlaying == true
        val title = currentTitle.ifBlank { getString(R.string.notification_playing_title) }
        val actionLabel = if (isPlaying) "Pausar" else "Reproduzir"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(getString(R.string.notification_private_subtitle))
            .setContentIntent(openAppIntent)
            .setOngoing(isPlaying)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                actionLabel,
                togglePlayIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        exoPlayer?.release()
        exoPlayer = null
        super.onDestroy()
    }
}
