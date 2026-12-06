package com.example.singwithme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private class DummyAudioFilePickerLauncher : AudioFilePickerLauncher {
    override fun launchAudioPicker() {}
}

@Composable
actual fun rememberAudioFilePickerLauncher(
    onAudioFilePicked: (fileName: String, bytes: ByteArray) -> Unit
): AudioFilePickerLauncher {
    return remember { DummyAudioFilePickerLauncher() }
}
