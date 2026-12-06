package com.example.singwithme.audio

/**
 * Multiplatform storage manager for saving and querying recorded vocal audio takes,
 * persistent manifests, and imported karaoke tracks.
 */
expect object AudioStorageManager {
    /** Returns the user-visible default music/recordings directory for the current platform. */
    fun getDefaultStorageDirectory(): String

    /** Returns the app-private internal storage directory used for manifests and cache files. */
    fun getInternalStorageDirectory(): String

    /** Writes canonical WAV bytes to [directoryPath]/[fileName] and returns the saved path or `null`. */
    fun saveWavFile(directoryPath: String, fileName: String, wavBytes: ByteArray): String?

    /** Writes encoded audio bytes to [directoryPath]/[fileName] and returns the saved path or `null`. */
    fun saveAudioFile(directoryPath: String, fileName: String, audioBytes: ByteArray): String?

    /** Reads raw bytes from [filePath], or returns `null` if unavailable. */
    fun readAudioFile(filePath: String): ByteArray?

    /** Returns `true` if a file exists at [filePath]. */
    fun fileExists(filePath: String): Boolean

    /** Deletes the file at [filePath] and returns `true` on success. */
    fun deleteFile(filePath: String): Boolean

    /** Saves a UTF-8 string manifest/preference payload to internal storage. */
    fun saveString(fileName: String, content: String): Boolean

    /** Reads a UTF-8 string manifest/preference payload from internal storage, or `null` if missing. */
    fun readString(fileName: String): String?
}
