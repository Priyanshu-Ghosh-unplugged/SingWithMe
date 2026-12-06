package com.example.singwithme.audio

/**
 * Result of loading and decoding an audio file into 16-bit PCM for real-time karaoke.
 * Preserves optional stereo channels (leftPcm/rightPcm) for Mid-Side vocal isolation.
 */
data class LoadedAudio(
    val fileName: String,
    val durationSec: Int,
    val sampleRate: Int,
    val channels: Int,
    val pcm: ShortArray,
    val waveformPeaks: List<Float>,
    val leftPcm: ShortArray? = null,
    val rightPcm: ShortArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LoadedAudio) return false
        if (fileName != other.fileName) return false
        if (durationSec != other.durationSec) return false
        if (sampleRate != other.sampleRate) return false
        if (channels != other.channels) return false
        if (!pcm.contentEquals(other.pcm)) return false
        if (waveformPeaks != other.waveformPeaks) return false
        if (!leftPcm.contentEquals(other.leftPcm)) return false
        if (!rightPcm.contentEquals(other.rightPcm)) return false
        return true
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + durationSec
        result = 31 * result + sampleRate
        result = 31 * result + channels
        result = 31 * result + pcm.contentHashCode()
        result = 31 * result + waveformPeaks.hashCode()
        result = 31 * result + (leftPcm?.contentHashCode() ?: 0)
        result = 31 * result + (rightPcm?.contentHashCode() ?: 0)
        return result
    }
}

/**
 * Multiplatform interface for picking and decoding audio files (WAV, MP3, M4A, OGG) from device storage.
 */
expect object AudioFileDecoder {
    /**
     * Reads audio bytes (e.g. from File or Uri stream) and decodes them to 16-bit PCM at target sample rate.
     */
    fun decodeAudioBytes(bytes: ByteArray, fileName: String, targetSampleRate: Int = 48000): LoadedAudio?

    /**
     * Reads audio from a local file path.
     */
    fun decodeAudioFile(filePath: String, targetSampleRate: Int = 48000): LoadedAudio?
}
