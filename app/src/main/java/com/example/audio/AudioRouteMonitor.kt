package com.example.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioRouteState(
    val outputLabel: String = "Alto-falante (A2DP / Hi-Fi Pronto)",
    val isBluetoothA2dp: Boolean = false,
    val isHfpBlocked: Boolean = true,
    val audioModeName: String = "MODE_NORMAL",
    val sampleRateLabel: String = "48 kHz Estéreo"
)

/**
 * Monitors active audio output routing in read-only mode.
 * Intentionally NEVER changes AudioManager.mode to MODE_IN_COMMUNICATION,
 * preserving high-fidelity Bluetooth A2DP stereo output at all times.
 */
class AudioRouteMonitor(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _routeState = MutableStateFlow(readCurrentRoute())
    val routeState: StateFlow<AudioRouteState> = _routeState.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }
    }

    fun start() {
        refresh()
        audioManager.registerAudioDeviceCallback(deviceCallback, Handler(Looper.getMainLooper()))
    }

    fun stop() {
        runCatching {
            audioManager.unregisterAudioDeviceCallback(deviceCallback)
        }
    }

    fun refresh() {
        _routeState.value = readCurrentRoute()
    }

    private fun readCurrentRoute(): AudioRouteState {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val a2dpDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
        }
        val wiredDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE
        }

        val currentMode = audioManager.mode
        val modeLabel = when (currentMode) {
            AudioManager.MODE_NORMAL -> "MODE_NORMAL"
            AudioManager.MODE_RINGTONE -> "MODE_RINGTONE"
            AudioManager.MODE_IN_CALL -> "MODE_IN_CALL"
            AudioManager.MODE_IN_COMMUNICATION -> "MODE_IN_COMMUNICATION"
            else -> "MODE_NORMAL"
        }

        val outputLabel = when {
            a2dpDevice != null -> "${a2dpDevice.productName} (Bluetooth A2DP)"
            wiredDevice != null -> "${wiredDevice.productName} (Cabo Hi-Fi)"
            else -> "Alto-falante Estéreo"
        }

        val sampleRate = (a2dpDevice ?: wiredDevice)?.sampleRates?.maxOrNull()?.let { hz ->
            "${hz / 1000} kHz Estéreo"
        } ?: "48 kHz Estéreo"

        return AudioRouteState(
            outputLabel = outputLabel,
            isBluetoothA2dp = a2dpDevice != null,
            isHfpBlocked = currentMode != AudioManager.MODE_IN_COMMUNICATION,
            audioModeName = modeLabel,
            sampleRateLabel = sampleRate
        )
    }
}
