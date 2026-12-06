package com.example.singwithme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

private class JvmLrcFilePickerLauncher(
    private val launcher: () -> Unit
) : LrcFilePickerLauncher {
    override fun launchLrcPicker() {
        launcher()
    }
}

@Composable
actual fun rememberLrcFilePickerLauncher(
    onLrcFilePicked: (fileName: String, lrcContent: String) -> Unit
): LrcFilePickerLauncher {
    return remember {
        JvmLrcFilePickerLauncher {
            Thread {
                try {
                    val dialog = FileDialog(null as Frame?, "Select .LRC or Text Lyric File", FileDialog.LOAD)
                    dialog.setFilenameFilter { _, name ->
                        val lower = name.lowercase()
                        lower.endsWith(".lrc") || lower.endsWith(".txt")
                    }
                    dialog.isVisible = true
                    val dir = dialog.directory
                    val file = dialog.file
                    if (dir != null && file != null) {
                        val selected = File(dir, file)
                        if (selected.exists()) {
                            val text = selected.readText()
                            if (text.isNotBlank()) {
                                onLrcFilePicked(selected.name, text)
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
