package com.example.singwithme.audio

import java.io.File

actual object AudioStorageManager {
    actual fun getDefaultStorageDirectory(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val musicDir = File(userHome, "Music")
        val targetDir = if (musicDir.exists()) File(musicDir, "SingWithMe") else File(userHome, "SingWithMe")
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }
        return targetDir.absolutePath
    }

    actual fun getInternalStorageDirectory(): String {
        val userHome = System.getProperty("user.home") ?: "."
        val dir = File(userHome, ".singwithme")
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
        return try {
            val cleanDir = if (directoryPath.isBlank()) getDefaultStorageDirectory() else directoryPath
            val dir = File(cleanDir)
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, fileName)
            file.writeBytes(audioBytes)
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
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
            if (file.exists()) file.delete() else false
        } catch (_: Exception) {
            false
        }
    }

    actual fun saveString(fileName: String, content: String): Boolean {
        return try {
            val file = File(getInternalStorageDirectory(), fileName)
            file.writeText(content)
            true
        } catch (_: Exception) {
            false
        }
    }

    actual fun readString(fileName: String): String? {
        return try {
            val file = File(getInternalStorageDirectory(), fileName)
            if (file.exists() && file.isFile) file.readText() else null
        } catch (_: Exception) {
            null
        }
    }
}
