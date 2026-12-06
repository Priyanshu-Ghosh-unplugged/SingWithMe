package com.example.singwithme.audio

import java.io.ByteArrayInputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem

actual object AudioFileDecoder {

    actual fun decodeAudioBytes(bytes: ByteArray, fileName: String, targetSampleRate: Int): LoadedAudio? {
        if (bytes.isEmpty()) return null
        // 1. Try native JavaSound (WAV/AIFF/AU)
        try {
            val bais = ByteArrayInputStream(bytes)
            val audioStream = AudioSystem.getAudioInputStream(bais)
            val decoded = decodeFromAudioStream(audioStream, fileName, targetSampleRate)
            if (decoded != null) return decoded
        } catch (_: Exception) {}

        // 2. Fallback to FFmpeg (for M4A, MP3, OGG, FLAC, WebM on Desktop)
        return tryDecodeWithFfmpegBytes(bytes, fileName, targetSampleRate)
    }

    actual fun decodeAudioFile(filePath: String, targetSampleRate: Int): LoadedAudio? {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) return null
        try {
            val audioStream = AudioSystem.getAudioInputStream(file)
            val decoded = decodeFromAudioStream(audioStream, file.name, targetSampleRate)
            if (decoded != null) return decoded
        } catch (_: Exception) {}

        return tryDecodeWithFfmpegFile(file, targetSampleRate)
    }

    private fun decodeFromAudioStream(audioStream: AudioInputStream, name: String, targetSampleRate: Int): LoadedAudio? {
        val baseChannels = audioStream.format.channels.coerceAtLeast(1)
        val outChannels = if (baseChannels >= 2) 2 else 1

        val decodedFormat = AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            targetSampleRate.toFloat(),
            16,
            outChannels,
            outChannels * 2,
            targetSampleRate.toFloat(),
            false
        )

        val convertedStream = AudioSystem.getAudioInputStream(decodedFormat, audioStream)
        val rawBytes = convertedStream.readAllBytes()
        if (rawBytes.isEmpty()) return null

        return pcmBytesToLoadedAudio(rawBytes, name, targetSampleRate, outChannels)
    }

    private fun tryDecodeWithFfmpegBytes(bytes: ByteArray, fileName: String, targetSampleRate: Int): LoadedAudio? {
        val tempFile = File.createTempFile("singwithme_", "_${fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")}")
        return try {
            tempFile.writeBytes(bytes)
            tryDecodeWithFfmpegFile(tempFile, targetSampleRate)
        } finally {
            try { tempFile.delete() } catch (_: Exception) {}
        }
    }

    private fun tryDecodeWithFfmpegFile(file: File, targetSampleRate: Int): LoadedAudio? {
        return try {
            val proc = ProcessBuilder(
                "ffmpeg", "-v", "error", "-i", file.absolutePath,
                "-f", "s16le", "-acodec", "pcm_s16le",
                "-ac", "2", "-ar", targetSampleRate.toString(),
                "pipe:1"
            ).redirectErrorStream(false).start()

            val rawBytes = proc.inputStream.readAllBytes()
            val exitCode = proc.waitFor()
            if (exitCode != 0 || rawBytes.isEmpty()) return null

            pcmBytesToLoadedAudio(rawBytes, file.name, targetSampleRate, 2)
        } catch (_: Exception) {
            null
        }
    }

    private fun pcmBytesToLoadedAudio(rawBytes: ByteArray, name: String, targetSampleRate: Int, channels: Int): LoadedAudio? {
        val numShorts = rawBytes.size / 2
        if (numShorts == 0) return null
        val interleaved = ShortArray(numShorts)
        ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(interleaved)

        val mono: ShortArray
        var left: ShortArray? = null
        var right: ShortArray? = null

        if (channels >= 2) {
            val frames = numShorts / channels
            mono = ShortArray(frames)
            val lArr = ShortArray(frames)
            val rArr = ShortArray(frames)
            for (i in 0 until frames) {
                val base = i * channels
                val l = interleaved[base]
                val r = interleaved[base + 1]
                lArr[i] = l
                rArr[i] = r
                mono[i] = ((l.toInt() + r.toInt()) / 2).toShort()
            }
            left = lArr
            right = rArr
        } else {
            mono = interleaved
        }

        val durationSec = (mono.size / targetSampleRate).coerceAtLeast(1)
        val peaks = KaraokeAudioProcessor.computeWaveformPeaks(mono, 64)

        return LoadedAudio(
            fileName = name,
            durationSec = durationSec,
            sampleRate = targetSampleRate,
            channels = if (left != null) 2 else 1,
            pcm = mono,
            waveformPeaks = peaks,
            leftPcm = left,
            rightPcm = right
        )
    }
}
