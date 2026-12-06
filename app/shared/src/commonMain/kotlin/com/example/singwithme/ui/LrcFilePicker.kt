package com.example.singwithme.ui

import androidx.compose.runtime.Composable

/**
 * Multiplatform launcher for picking .LRC lyric files from the device.
 */
interface LrcFilePickerLauncher {
    fun launchLrcPicker()
}

@Composable
expect fun rememberLrcFilePickerLauncher(
    onLrcFilePicked: (fileName: String, lrcContent: String) -> Unit
): LrcFilePickerLauncher
