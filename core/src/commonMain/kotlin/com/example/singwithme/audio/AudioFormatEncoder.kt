package com.example.singwithme.audio

/**
 * Multiplatform audio format encoder.
 * Encodes raw 16-bit PCM audio samples into the requested file format (WAV, MP3, FLAC, AAC/M4A).
 */
expect object AudioFormatEncoder {
    /** Encodes 16-bit [pcmSamples] into the target container/codec [format]. */
    fun encodePcm(
        pcmSamples: ShortArray,
        format: String,
        sampleRate: Int = 48000,
        channels: Int = 1
    ): ByteArray

    /** Returns the lowercase file extension (without dot) for [format]. */
    fun getFileExtension(format: String): String

    /** Returns the IANA MIME type string for [format]. */
    fun getMimeType(format: String): String
}
