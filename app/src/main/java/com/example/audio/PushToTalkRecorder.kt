package com.example.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sqrt

data class PttTelemetryState(
    val isTransmitting: Boolean = false,
    val voiceLevel: Float = 0f,
    val spectrumBars: List<Float> = List(8) { 0.08f },
    val packetsSent: Int = 0,
    val totalBytesSent: Long = 0L,
    val lastError: String? = null
)

/**
 * Push-to-Talk microphone capture using MediaRecorder.AudioSource.MIC.
 * Avoids VOICE_COMMUNICATION and NEVER switches AudioManager to MODE_IN_COMMUNICATION,
 * keeping Bluetooth headphones locked in A2DP high-fidelity stereo mode.
 */
class PushToTalkRecorder(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null
    private val sessionGate = PttSessionGate()

    private val _telemetry = MutableStateFlow(PttTelemetryState())
    val telemetry: StateFlow<PttTelemetryState> = _telemetry.asStateFlow()

    @Volatile
    private var activeAudioRecord: AudioRecord? = null

    fun hasRecordPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun startRecording(onPacketReady: (pcmBytes: ByteArray, level: Float) -> Unit): Boolean {
        if (!hasRecordPermission()) {
            _telemetry.value = _telemetry.value.copy(
                isTransmitting = false,
                lastError = "Permissão de microfone necessária"
            )
            return false
        }

        if (captureJob?.isActive == true) return true

        val sampleRate = 16_000
        val channelConfig = AudioFormat.CHANNEL_IN_MONO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        val bufferSize = maxOf(minBuf * 2, 2048)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize
            )
        } catch (e: SecurityException) {
            _telemetry.value = _telemetry.value.copy(
                isTransmitting = false,
                lastError = "Microfone bloqueado: ${e.message}"
            )
            return false
        } catch (e: IllegalArgumentException) {
            _telemetry.value = _telemetry.value.copy(
                isTransmitting = false,
                lastError = "Falha ao abrir microfone"
            )
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            _telemetry.value = _telemetry.value.copy(
                isTransmitting = false,
                lastError = "Hardware de microfone indisponível"
            )
            return false
        }

        activeAudioRecord = recorder
        val sessionGen = sessionGate.begin()
        _telemetry.value = PttTelemetryState(isTransmitting = true)

        captureJob = scope.launch {
            val shortBuffer = ShortArray(bufferSize / 2)
            var packets = 0
            var totalBytes = 0L

            try {
                recorder.startRecording()
                while (isActive && sessionGate.isCurrent(sessionGen)) {
                    val readCount = recorder.read(shortBuffer, 0, shortBuffer.size)
                    // Se soltou/cancelou durante o read, este pacote é obsoleto:
                    // não ressuscita telemetria nem publica "falando" depois do stop.
                    if (readCount > 0 && sessionGate.isCurrent(sessionGen)) {
                        val level = computeRmsLevel(shortBuffer, readCount)
                        val bars = computeSpectrumBars(shortBuffer, readCount)
                        val pcmBytes = shortsToLittleEndianBytes(shortBuffer, readCount)

                        packets++
                        totalBytes += pcmBytes.size

                        _telemetry.value = PttTelemetryState(
                            isTransmitting = true,
                            voiceLevel = level,
                            spectrumBars = bars,
                            packetsSent = packets,
                            totalBytesSent = totalBytes,
                            lastError = null
                        )
                        onPacketReady(pcmBytes, level)
                    }
                }
            } catch (_: Exception) {
                // Gracefully exit when stopped or released
            } finally {
                releaseRecorder(recorder)
                if (activeAudioRecord === recorder) {
                    activeAudioRecord = null
                }
                // Só limpa a telemetria se nenhuma sessão nova começou no meio.
                if (!sessionGate.isActive) {
                    _telemetry.value = _telemetry.value.copy(
                        isTransmitting = false,
                        voiceLevel = 0f,
                        spectrumBars = List(8) { 0.08f }
                    )
                }
            }
        }
        return true
    }

    fun stopRecording() {
        // Invalida a geração PRIMEIRO: qualquer pacote em voo da thread de
        // captura vira obsoleto e não publica nada depois deste stop.
        sessionGate.end()
        val jobToCancel = captureJob
        captureJob = null
        val recorder = activeAudioRecord
        activeAudioRecord = null

        // Immediately release hardware mic on release
        if (recorder != null) {
            releaseRecorder(recorder)
        }
        jobToCancel?.cancel()
        _telemetry.value = _telemetry.value.copy(
            isTransmitting = false,
            voiceLevel = 0f,
            spectrumBars = List(8) { 0.08f }
        )
    }

    suspend fun release() {
        stopRecording()
        captureJob?.cancelAndJoin()
    }

    private fun releaseRecorder(recorder: AudioRecord) {
        runCatching {
            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                recorder.stop()
            }
        }
        runCatching {
            recorder.release()
        }
    }

    private fun computeRmsLevel(samples: ShortArray, count: Int): Float {
        if (count <= 0) return 0f
        var sumSquares = 0.0
        for (i in 0 until count) {
            val normalized = samples[i] / 32768.0
            sumSquares += normalized * normalized
        }
        val rms = sqrt(sumSquares / count)
        // Boost perceptual speech loudness gently
        return (rms * 4.2).toFloat().coerceIn(0f, 1f)
    }

    private fun computeSpectrumBars(samples: ShortArray, count: Int): List<Float> {
        val barCount = 8
        val chunkSize = maxOf(1, count / barCount)
        return List(barCount) { idx ->
            val start = idx * chunkSize
            val end = minOf(count, start + chunkSize)
            var peak = 0
            for (i in start until end) {
                val amp = abs(samples[i].toInt())
                if (amp > peak) peak = amp
            }
            ((peak / 32768f) * 2.8f).coerceIn(0.10f, 1f)
        }
    }

    private fun shortsToLittleEndianBytes(samples: ShortArray, count: Int): ByteArray {
        val out = ByteArray(count * 2)
        for (i in 0 until count) {
            val s = samples[i].toInt()
            out[i * 2] = (s and 0xFF).toByte()
            out[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
        }
        return out
    }
}
