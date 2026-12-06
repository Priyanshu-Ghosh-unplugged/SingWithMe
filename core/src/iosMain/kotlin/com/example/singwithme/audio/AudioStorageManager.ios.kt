package com.example.singwithme.audio

import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual object AudioStorageManager {
    actual fun getDefaultStorageDirectory(): String {
        val paths = NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask)
        val docDir = paths.firstOrNull()?.toString() ?: "/Documents"
        return "$docDir/SingWithMe"
    }

    actual fun getInternalStorageDirectory(): String = getDefaultStorageDirectory()

    actual fun saveWavFile(directoryPath: String, fileName: String, wavBytes: ByteArray): String? {
        return "$directoryPath/$fileName"
    }

    actual fun saveAudioFile(directoryPath: String, fileName: String, audioBytes: ByteArray): String? {
        return "$directoryPath/$fileName"
    }

    actual fun readAudioFile(filePath: String): ByteArray? = null

    actual fun fileExists(filePath: String): Boolean = false

    actual fun deleteFile(filePath: String): Boolean = true

    actual fun saveString(fileName: String, content: String): Boolean = true

    actual fun readString(fileName: String): String? = null
}
