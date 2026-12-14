package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Low-latency PTT voice receiver player backed by AudioTrack with AudioAttributes.USAGE_MEDIA.
 * Intentionally avoids USAGE_VOICE_COMMUNICATION and MODE_IN_COMMUNICATION so Bluetooth headphones
 * stay locked in high-fidelity A2DP stereo mode while receiving friends' Push-to-Talk audio.
 */
class PttAudioTrackPlayer {

    companion object {
        private const val SAMPLE_RATE_HZ = 16_000
        private const val IDLE_PAUSE_MS = 1_500L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val packetQueue = Channel<ByteArray>(
        capacity = 48,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null

    fun start() {
        if (playbackJob?.isActive == true) return
        playbackJob = scope.launch {
            val track = createHiFiMediaAudioTrack() ?: return@launch
            audioTrack = track

            try {
                while (true) {
                    val firstChunk = packetQueue.receiveCatching().getOrNull() ?: break
                    if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                        track.play()
                    }
                    track.write(firstChunk, 0, firstChunk.size, AudioTrack.WRITE_BLOCKING)

                    // Drain subsequent packets smoothly until brief silence
                    while (true) {
                        val next = withTimeoutOrNull(IDLE_PAUSE_MS) {
                            packetQueue.receiveCatching().getOrNull()
                        }
                        if (next == null) {
                            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                                track.pause()
                                track.flush()
                            }
                            break
                        }
                        track.write(next, 0, next.size, AudioTrack.WRITE_BLOCKING)
                    }
                }
            } catch (_: Exception) {
                // Clean exit on stop/release
            } finally {
                releaseTrack(track)
                if (audioTrack === track) {
                    audioTrack = null
                }
            }
        }
    }

    fun enqueuePcmAudio(pcmBytes: ByteArray) {
        if (pcmBytes.isEmpty()) return
        if (playbackJob?.isActive != true) {
            start()
        }
        packetQueue.trySend(pcmBytes)
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        audioTrack?.let { releaseTrack(it) }
        audioTrack = null
        while (packetQueue.tryReceive().isSuccess) {
            // Drain stale frames
        }
    }

    private fun createHiFiMediaAudioTrack(): AudioTrack? {
        return runCatching {
            val minBuffer = AudioTrack.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBuffer * 2, 4096)

            // CRITICAL: USAGE_MEDIA preserves Bluetooth A2DP stereo without triggering HFP downgrade
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE_HZ)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        }.getOrNull()
    }

    private fun releaseTrack(track: AudioTrack) {
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
        }
        runCatching {
            track.release()
        }
    }
}
