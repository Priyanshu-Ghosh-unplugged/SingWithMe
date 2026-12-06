package com.example.singwithme.ui

import androidx.compose.runtime.Composable

/**
 * Multiplatform launcher for picking audio files (WAV, MP3, M4A, etc.) from the device.
 */
interface AudioFilePickerLauncher {
    fun launchAudioPicker()
}

@Composable
expect fun rememberAudioFilePickerLauncher(
    onAudioFilePicked: (fileName: String, bytes: ByteArray) -> Unit
): AudioFilePickerLauncher
