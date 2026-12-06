package com.example.singwithme.audio

actual object AudioStorageManager {
    actual fun getDefaultStorageDirectory(): String = "Downloads/SingWithMe"
    actual fun getInternalStorageDirectory(): String = "Downloads/SingWithMe"
    actual fun saveWavFile(directoryPath: String, fileName: String, wavBytes: ByteArray): String? = "$directoryPath/$fileName"
    actual fun saveAudioFile(directoryPath: String, fileName: String, audioBytes: ByteArray): String? = "$directoryPath/$fileName"
    actual fun readAudioFile(filePath: String): ByteArray? = null
    actual fun fileExists(filePath: String): Boolean = false
    actual fun deleteFile(filePath: String): Boolean = true
    actual fun saveString(fileName: String, content: String): Boolean = true
    actual fun readString(fileName: String): String? = null
}
