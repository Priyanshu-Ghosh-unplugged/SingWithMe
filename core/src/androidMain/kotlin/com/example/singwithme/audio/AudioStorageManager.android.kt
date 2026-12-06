package com.example.singwithme.audio

import android.media.MediaScannerConnection
import android.os.Environment
import java.io.File

actual object AudioStorageManager {
    actual fun getDefaultStorageDirectory(): String {
        return try {
            val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            val appDir = File(musicDir, "SingWithMe")
            if (!appDir.exists()) {
                appDir.mkdirs()
            }
            appDir.absolutePath
        } catch (_: Exception) {
            val ctx = SingWithMeContext.context
            val fallback = ctx?.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: ctx?.filesDir
            val appDir = File(fallback ?: File("/sdcard"), "SingWithMe")
            if (!appDir.exists()) {
                appDir.mkdirs()
            }
            appDir.absolutePath
        }
    }

    actual fun getInternalStorageDirectory(): String {
        val ctx = SingWithMeContext.context
        val dir = File(ctx?.filesDir ?: File("."), "SingWithMe")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir.absolutePath
    }

    actual fun saveWavFile(directoryPath: String, fileName: String, wavBytes: ByteArray): String? {
        val validName = if (fileName.endsWith(".wav", ignoreCase = true)) fileName else "$fileName.wav"
        return saveAudioFile(directoryPath, validName, wavBytes)
    }

    actual fun saveAudioFile(directoryPath: String, fileName: String, audioBytes: ByteArray): String? {
        val targetPath = if (directoryPath.isNotBlank()) directoryPath.trim() else getDefaultStorageDirectory()

        // 1. Try saving to targetPath
        val primaryResult = trySaveToFile(File(targetPath), fileName, audioBytes)
        if (primaryResult != null) {
            return primaryResult
        }

        // 2. Fallback to app's default public Music directory
        val fallbackDir = File(getDefaultStorageDirectory())
        val fallbackResult = trySaveToFile(fallbackDir, fileName, audioBytes)
        if (fallbackResult != null) {
            return fallbackResult
        }

        // 3. Fallback to app external or internal files directory
        val appInternalDir = File(getInternalStorageDirectory())
        return trySaveToFile(appInternalDir, fileName, audioBytes)
    }

    private fun trySaveToFile(dir: File, fileName: String, bytes: ByteArray): String? {
        return try {
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, fileName)
            file.writeBytes(bytes)

            // Index in system media store so it appears in music players
            val mimeType = when {
                fileName.endsWith(".mp3", ignoreCase = true) -> "audio/mpeg"
                fileName.endsWith(".flac", ignoreCase = true) -> "audio/flac"
                fileName.endsWith(".m4a", ignoreCase = true) || fileName.endsWith(".aac", ignoreCase = true) -> "audio/mp4"
                else -> "audio/x-wav"
            }

            SingWithMeContext.context?.let { ctx ->
                try {
                    MediaScannerConnection.scanFile(
                        ctx,
                        arrayOf(file.absolutePath),
                        arrayOf(mimeType, "audio/*"),
                        null
                    )
                } catch (_: Exception) {}
            }

            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    actual fun readAudioFile(filePath: String): ByteArray? {
        return try {
            val file = File(filePath)
            if (file.exists() && file.isFile) file.readBytes() else null
        } catch (_: Exception) {
            null
        }
    }

    actual fun fileExists(filePath: String): Boolean {
        return try {
            File(filePath).exists()
        } catch (_: Exception) {
            false
        }
    }

    actual fun deleteFile(filePath: String): Boolean {
        return try {
            val file = File(filePath)
            if (file.exists()) {
                val deleted = file.delete()
                SingWithMeContext.context?.let { ctx ->
                    try {
                        MediaScannerConnection.scanFile(ctx, arrayOf(file.absolutePath), null, null)
                    } catch (_: Exception) {}
                }
                deleted
            } else false
        } catch (_: Exception) {
            false
        }
    }

    actual fun saveString(fileName: String, content: String): Boolean {
        return try {
            val ctx = SingWithMeContext.context
            val baseDir = ctx?.filesDir ?: File(".")
            val file = File(baseDir, fileName)
            file.writeText(content)
            true
        } catch (_: Exception) {
            false
        }
    }

    actual fun readString(fileName: String): String? {
        return try {
            val ctx = SingWithMeContext.context
            val baseDir = ctx?.filesDir ?: File(".")
            val file = File(baseDir, fileName)
            if (file.exists() && file.isFile) file.readText() else null
        } catch (_: Exception) {
            null
        }
    }
}
