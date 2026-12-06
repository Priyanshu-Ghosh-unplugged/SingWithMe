package com.example.singwithme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private class DummyLrcFilePickerLauncher : LrcFilePickerLauncher {
    override fun launchLrcPicker() {}
}

@Composable
actual fun rememberLrcFilePickerLauncher(
    onLrcFilePicked: (fileName: String, lrcContent: String) -> Unit
): LrcFilePickerLauncher = remember { DummyLrcFilePickerLauncher() }
