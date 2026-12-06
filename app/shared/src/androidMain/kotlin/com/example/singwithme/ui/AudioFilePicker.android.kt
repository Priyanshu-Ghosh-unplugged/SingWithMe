package com.example.singwithme.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class AndroidAudioFilePickerLauncher(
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    var fileName = "imported_audio.wav"
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0 && cursor.moveToFirst()) {
                            val name = cursor.getString(nameIdx)
                            if (!name.isNullOrBlank()) {
                                fileName = name
                            }
                        }
                    }

                    val inputStream = context.contentResolver.openInputStream(uri)
                    val bytes = inputStream?.use { it.readBytes() } ?: ByteArray(0)
                    if (bytes.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            onAudioFilePicked(fileName, bytes)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    return remember(pickerLauncher) {
        AndroidAudioFilePickerLauncher {
            pickerLauncher.launch("audio/*")
        }
    }
}
