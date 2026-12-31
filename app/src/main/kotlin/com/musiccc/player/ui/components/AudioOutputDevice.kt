package com.musiccc.player.ui.components

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext

data class AudioOutputDevice(
    val label: String,
    val icon: ImageVector,
    val isExternal: Boolean,
)

fun resolveAudioOutputDevice(audioManager: AudioManager): AudioOutputDevice {
    val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val modelName = Build.MODEL.orEmpty().trim()

    val bluetoothTypes = buildSet {
        add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
        add(AudioDeviceInfo.TYPE_HEARING_AID)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(AudioDeviceInfo.TYPE_BLE_HEADSET)
            add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(AudioDeviceInfo.TYPE_BLE_BROADCAST)
        }
    }
    outputs.firstOrNull { it.type in bluetoothTypes }?.let { bt ->
        val rawName = bt.productName?.toString()?.trim().orEmpty()
        val label = if (rawName.isNotBlank() && !rawName.equals(modelName, ignoreCase = true)) {
            rawName
        } else {
            "Bluetooth earphones"
        }
        return AudioOutputDevice(
            label = label,
            icon = Icons.Rounded.BluetoothAudio,
            isExternal = true,
        )
    }

    val wiredTypes = setOf(
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_ACCESSORY,
    )
    outputs.firstOrNull { it.type in wiredTypes }?.let { wired ->
        val rawName = wired.productName?.toString()?.trim().orEmpty()
        val isUsb = wired.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            wired.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
            wired.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        val label = if (isUsb && rawName.isNotBlank() && !rawName.equals(modelName, ignoreCase = true)) {
            rawName
        } else {
            "Wired headphones"
        }
        return AudioOutputDevice(
            label = label,
            icon = Icons.Rounded.Headphones,
            isExternal = true,
        )
    }

    return AudioOutputDevice(
        label = "Phone speaker",
        icon = SpotifyIcons.ConnectSpeaker,
        isExternal = false,
    )
}

@Composable
fun rememberAudioOutputDevice(): AudioOutputDevice {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    var device by remember(audioManager) { mutableStateOf(resolveAudioOutputDevice(audioManager)) }

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                device = resolveAudioOutputDevice(audioManager)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                device = resolveAudioOutputDevice(audioManager)
            }
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        device = resolveAudioOutputDevice(audioManager)
        onDispose {
            audioManager.unregisterAudioDeviceCallback(callback)
        }
    }

    return device
}

fun openAudioOutputPanel(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_VOLUME)
    } else {
        Intent(Settings.ACTION_SOUND_SETTINGS)
    }
    runCatching { context.startActivity(intent) }
}
