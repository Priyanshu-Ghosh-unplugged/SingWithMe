package com.example.singwithme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

private class JvmAudioFilePickerLauncher(
    private val launcher: () -> Unit
) : AudioFilePickerLauncher {
    override fun launchAudioPicker() {
        launcher()
    }
}

@Composable
actual fun rememberAudioFilePickerLauncher(
    onAudioFilePicked: (fileName: String, bytes: ByteArray) -> Unit
): AudioFilePickerLauncher {
    return remember {
        JvmAudioFilePickerLauncher {
            Thread {
                try {
                    val dialog = FileDialog(null as Frame?, "Select Audio File for Karaoke", FileDialog.LOAD)
                    dialog.setFilenameFilter { _, name ->
                        val lower = name.lowercase()
                        lower.endsWith(".wav") || lower.endsWith(".mp3") || lower.endsWith(".m4a") ||
                            lower.endsWith(".ogg") || lower.endsWith(".flac") || lower.endsWith(".aac")
                    }
                    dialog.isVisible = true
                    val dir = dialog.directory
                    val file = dialog.file
                    if (dir != null && file != null) {
                        val selected = File(dir, file)
                        if (selected.exists()) {
                            val bytes = selected.readBytes()
                            if (bytes.isNotEmpty()) {
                                onAudioFilePicked(selected.name, bytes)
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }.start()
        }
    }
}
