package com.example.singwithme.audio

import kotlin.math.PI
import kotlin.math.sin

/**
 * Lossless WAV file encoder and melodic audio synthesis utility.
 * Generates standards-compliant 16-bit 48kHz PCM WAV file byte arrays.
 */
object WavExporter {

    /**
     * Converts raw 16-bit PCM samples into a valid canonical RIFF WAV file byte array.
     */
    fun createWavFileBytes(pcmSamples: ShortArray, sampleRate: Int = 48000, channels: Int = 1): ByteArray {
        val subChunk2Size = pcmSamples.size * 2
        val chunkSize = 36 + subChunk2Size
        val byteRate = sampleRate * channels * 2
        val blockAlign = channels * 2

        val bytes = ByteArray(44 + subChunk2Size)
        // RIFF header
        bytes[0] = 'R'.code.toByte()
        bytes[1] = 'I'.code.toByte()
        bytes[2] = 'F'.code.toByte()
        bytes[3] = 'F'.code.toByte()
        writeInt(bytes, 4, chunkSize)
        bytes[8] = 'W'.code.toByte()
        bytes[9] = 'A'.code.toByte()
        bytes[10] = 'V'.code.toByte()
        bytes[11] = 'E'.code.toByte()

        // fmt subchunk
        bytes[12] = 'f'.code.toByte()
        bytes[13] = 'm'.code.toByte()
        bytes[14] = 't'.code.toByte()
        bytes[15] = ' '.code.toByte()
        writeInt(bytes, 16, 16) // SubChunk1Size (16 for PCM)
        writeShort(bytes, 20, 1.toShort()) // AudioFormat (1 = PCM)
        writeShort(bytes, 22, channels.toShort())
        writeInt(bytes, 24, sampleRate)
        writeInt(bytes, 28, byteRate)
        writeShort(bytes, 32, blockAlign.toShort())
        writeShort(bytes, 34, 16.toShort()) // BitsPerSample

        // data subchunk
        bytes[36] = 'd'.code.toByte()
        bytes[37] = 'a'.code.toByte()
        bytes[38] = 't'.code.toByte()
        bytes[39] = 'a'.code.toByte()
        writeInt(bytes, 40, subChunk2Size)

        // PCM sample data (16-bit signed, little-endian)
        var offset = 44
        for (sample in pcmSamples) {
            bytes[offset++] = (sample.toInt() and 0xFF).toByte()
            bytes[offset++] = ((sample.toInt() shr 8) and 0xFF).toByte()
        }
        return bytes
    }

    /**
     * Synthesizes a vocal melody in C Major with vibrato and harmonic overtones
     * for demo takes that don't yet have recorded live mic samples.
     */
    fun generateDemoMelodyPcm(durationSec: Int, sampleRate: Int = 48000): ShortArray {
        val totalSamples = durationSec * sampleRate
        val pcm = ShortArray(totalSamples)
        // C Major singing arpeggio: C4, E4, G4, A4, C5, A4, G4, E4
        val notes = floatArrayOf(261.63f, 329.63f, 392.00f, 440.00f, 523.25f, 440.00f, 392.00f, 329.63f)
        val samplesPerNote = sampleRate / 2 // 0.5s per note
        var currentPhase = 0.0

        for (i in 0 until totalSamples) {
            val noteIdx = (i / samplesPerNote) % notes.size
            val freq = notes[noteIdx]
            currentPhase += (2.0 * PI * freq) / sampleRate

            // Smooth vocal vibrato (5.5 Hz modulation)
            val vibrato = sin(2.0 * PI * 5.5 * i / sampleRate) * 0.018
            val harmonicPhase = currentPhase * (1.0 + vibrato)

            // Fundamental + 2nd & 3rd vocal formant harmonics
            val s1 = sin(harmonicPhase)
            val s2 = 0.35 * sin(harmonicPhase * 2.0)
            val s3 = 0.15 * sin(harmonicPhase * 3.0)

            // Soft envelope attack & decay per note
            val posInNote = (i % samplesPerNote).toFloat() / samplesPerNote
            val env = if (posInNote < 0.1f) posInNote / 0.1f
            else if (posInNote > 0.85f) (1.0f - posInNote) / 0.15f
            else 1.0f

            val sample = ((s1 + s2 + s3) / 1.5) * env * 0.45
            pcm[i] = (sample * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return pcm
    }

    private fun writeInt(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = (value and 0xFF).toByte()
        bytes[offset + 1] = ((value shr 8) and 0xFF).toByte()
        bytes[offset + 2] = ((value shr 16) and 0xFF).toByte()
        bytes[offset + 3] = ((value shr 24) and 0xFF).toByte()
    }

    private fun writeShort(bytes: ByteArray, offset: Int, value: Short) {
        bytes[offset] = (value.toInt() and 0xFF).toByte()
        bytes[offset + 1] = ((value.toInt() shr 8) and 0xFF).toByte()
    }
}
