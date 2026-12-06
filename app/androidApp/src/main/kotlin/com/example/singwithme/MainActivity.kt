package com.example.singwithme

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.example.singwithme.audio.SingWithMeContext

/**
 * Android application entry activity for SingWithMe.
 *
 * Responsibilities:
 * - Initializes [SingWithMeContext] with the application context for low-latency audio routing.
 * - Enables edge-to-edge rendering and hosts the shared Compose Multiplatform [App].
 * - Monitors wired headset, USB-C DAC, and Bluetooth ACL connection broadcasts for instant hardware detection.
 * - Requests runtime `RECORD_AUDIO` and Android 12+ `BLUETOOTH_CONNECT` permissions.
 */
class MainActivity : ComponentActivity() {

    private var hasMicPermission by mutableStateOf(false)

    private val audioDeviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            SingWithMeContext.refreshAudioDevices()
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val micGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        hasMicPermission = micGranted
        if (micGranted) {
            SingWithMeContext.refreshAudioDevices()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Initialize Android Audio Context
        SingWithMeContext.initialize(applicationContext)

        checkPermissions()

        // Register broadcast receiver for immediate audio jack and bluetooth plug/unplug events
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_HEADSET_PLUG)
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        try {
            ContextCompat.registerReceiver(
                this,
                audioDeviceReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (_: Exception) {}

        setContent {
            App(
                onRequestMicrophonePermission = { requestRequiredPermissions() },
                hasMicrophonePermission = hasMicPermission
            )
        }
    }

    override fun onResume() {
        super.onResume()
        checkPermissions()
        SingWithMeContext.refreshAudioDevices()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(audioDeviceReceiver)
        } catch (_: Exception) {}
    }

    private fun checkPermissions() {
        val micGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        hasMicPermission = micGranted
    }

    private fun requestRequiredPermissions() {
        val permissionsToRequest = mutableListOf(Manifest.permission.RECORD_AUDIO)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }

        permissionLauncher.launch(permissionsToRequest.toTypedArray())
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
