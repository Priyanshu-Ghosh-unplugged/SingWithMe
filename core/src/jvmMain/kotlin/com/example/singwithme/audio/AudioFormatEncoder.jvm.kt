package com.example.singwithme.audio

actual object AudioFormatEncoder {
    actual fun encodePcm(
        pcmSamples: ShortArray,
        format: String,
        sampleRate: Int,
        channels: Int
    ): ByteArray {
        // Universal standards-compliant canonical RIFF PCM WAV
        return WavExporter.createWavFileBytes(pcmSamples, sampleRate, channels)
    }

    actual fun getFileExtension(format: String): String {
        return when (format.uppercase()) {
            "MP3" -> "mp3"
            "FLAC" -> "flac"
            "AAC" -> "aac"
            "M4A" -> "m4a"
            else -> "wav"
        }
    }

    actual fun getMimeType(format: String): String {
        return when (format.uppercase()) {
            "MP3" -> "audio/mpeg"
            "FLAC" -> "audio/flac"
            "AAC" -> "audio/aac"
            "M4A" -> "audio/mp4"
            else -> "audio/wav"
        }
    }
}
