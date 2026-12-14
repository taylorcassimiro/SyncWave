package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes lightweight in-app sound effects via AudioTrack PCM using USAGE_MEDIA so no
 * external audio files are needed and Bluetooth A2DP stereo routing remains unaffected.
 * Respects system silent/media volume and debounces rapid triggers.
 */
class RoomSoundEffects(private val context: Context? = null) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 44_100
    private val joinChimePcm: ShortArray by lazy { synthesizeAscendingJoinChime() }
    private val leaveChimePcm: ShortArray by lazy { synthesizeDescendingLeaveChime() }

    @Volatile
    private var lastJoinPlayMs: Long = 0L

    @Volatile
    private var lastLeavePlayMs: Long = 0L

    fun playParticipantJoinChime() {
        val now = System.currentTimeMillis()
        if (now - lastJoinPlayMs < 1_000L) return
        lastJoinPlayMs = now
        playPcm(joinChimePcm)
    }

    /**
     * Som curto e distinto (tom descendente suave G5 -> D5) quando outro participante sai da sala.
     */
    fun playParticipantLeaveChime() {
        val now = System.currentTimeMillis()
        if (now - lastLeavePlayMs < 1_200L) return
        lastLeavePlayMs = now
        playPcm(leaveChimePcm)
    }

    private fun shouldPlayAudio(): Boolean {
        val ctx = context ?: return true
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        if (am.ringerMode == AudioManager.RINGER_MODE_SILENT) return false
        return am.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
    }

    private fun playPcm(pcm: ShortArray) {
        if (!shouldPlayAudio()) return
        scope.launch {
            runCatching {
                val bufferBytes = pcm.size * 2
                val audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val audioFormat = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                val track = AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                try {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val durationMs = (pcm.size * 1000L) / sampleRate
                    Thread.sleep(durationMs + 60L)
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    /**
     * Two-tone ascending chime (C5 -> G5) for participant join.
     */
    private fun synthesizeAscendingJoinChime(): ShortArray {
        val note1Samples = (sampleRate * 0.145).toInt()
        val gapSamples = (sampleRate * 0.015).toInt()
        val note2Samples = (sampleRate * 0.220).toInt()
        val totalSamples = note1Samples + gapSamples + note2Samples
        val output = ShortArray(totalSamples)

        writeBellTone(
            buffer = output,
            offset = 0,
            length = note1Samples,
            freqHz = 523.25, // C5
            peakAmplitude = 0.26
        )
        writeBellTone(
            buffer = output,
            offset = note1Samples + gapSamples,
            length = note2Samples,
            freqHz = 783.99, // G5
            peakAmplitude = 0.30
        )
        return output
    }

    /**
     * Soft two-tone descending chime (G5 -> D5) for participant departure.
     */
    private fun synthesizeDescendingLeaveChime(): ShortArray {
        val note1Samples = (sampleRate * 0.130).toInt()
        val gapSamples = (sampleRate * 0.020).toInt()
        val note2Samples = (sampleRate * 0.230).toInt()
        val totalSamples = note1Samples + gapSamples + note2Samples
        val output = ShortArray(totalSamples)

        writeBellTone(
            buffer = output,
            offset = 0,
            length = note1Samples,
            freqHz = 659.25, // E5
            peakAmplitude = 0.22
        )
        writeBellTone(
            buffer = output,
            offset = note1Samples + gapSamples,
            length = note2Samples,
            freqHz = 440.00, // A4
            peakAmplitude = 0.24
        )
        return output
    }

    private fun writeBellTone(
        buffer: ShortArray,
        offset: Int,
        length: Int,
        freqHz: Double,
        peakAmplitude: Double
    ) {
        val attackSamples = (sampleRate * 0.012).toInt().coerceAtLeast(1)
        val releaseStart = (length * 0.72).toInt()
        for (i in 0 until length) {
            val t = i.toDouble() / sampleRate.toDouble()
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val decay = exp(-6.5 * t)
            val tailFade = if (i > releaseStart) {
                (1.0 - (i - releaseStart).toDouble() / (length - releaseStart).coerceAtLeast(1))
            } else {
                1.0
            }
            val fundamental = sin(2.0 * PI * freqHz * t)
            val harmonic = 0.22 * sin(2.0 * PI * (freqHz * 2.0) * t)
            val sample = (fundamental + harmonic) * peakAmplitude * attack * decay * tailFade
            buffer[offset + i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
