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

private class AndroidLrcFilePickerLauncher(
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    var fileName = "lyrics.lrc"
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
                    val content = inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                    if (content.isNotBlank()) {
                        withContext(Dispatchers.Main) {
                            onLrcFilePicked(fileName, content)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    return remember(pickerLauncher) {
        AndroidLrcFilePickerLauncher {
            pickerLauncher.launch("*/*")
        }
    }
}
