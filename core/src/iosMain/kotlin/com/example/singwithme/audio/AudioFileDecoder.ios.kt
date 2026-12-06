package com.example.singwithme.audio

actual object AudioFileDecoder {
    actual fun decodeAudioBytes(bytes: ByteArray, fileName: String, targetSampleRate: Int): LoadedAudio? = null
    actual fun decodeAudioFile(filePath: String, targetSampleRate: Int): LoadedAudio? = null
}
