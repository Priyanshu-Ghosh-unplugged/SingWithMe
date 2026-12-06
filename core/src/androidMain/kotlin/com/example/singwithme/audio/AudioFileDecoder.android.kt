package com.example.singwithme.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

actual object AudioFileDecoder {

    actual fun decodeAudioBytes(bytes: ByteArray, fileName: String, targetSampleRate: Int): LoadedAudio? {
        if (bytes.isEmpty()) return null

        // Try direct WAV parse first if it is a WAV container
        val wavResult = tryDecodeWav(bytes, fileName, targetSampleRate)
        if (wavResult != null) return wavResult

        // For MP3, M4A, AAC, OGG, WebM etc., use Android MediaExtractor/MediaCodec via temp file
        return try {
            val ctx = SingWithMeContext.context
            val cacheDir = ctx?.cacheDir ?: File(System.getProperty("java.io.tmpdir") ?: ".")
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").takeLast(48)
            val tempFile = File(cacheDir, "temp_import_${System.currentTimeMillis()}_$safeName")
            tempFile.writeBytes(bytes)
            val result = decodeAudioFile(tempFile.absolutePath, targetSampleRate)
            try { tempFile.delete() } catch (_: Exception) {}
            result
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    actual fun decodeAudioFile(filePath: String, targetSampleRate: Int): LoadedAudio? {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) return null

        // Check if WAV first
        try {
            if (file.name.endsWith(".wav", ignoreCase = true)) {
                val bytes = file.readBytes()
                val wavRes = tryDecodeWav(bytes, file.name, targetSampleRate)
                if (wavRes != null) return wavRes
            }
        } catch (_: Exception) {}

        // Use Android MediaExtractor & MediaCodec to decode any format (MP3, M4A, FLAC, OGG, AAC)
        var extractor: MediaExtractor? = null
        var decoder: MediaCodec? = null
        return try {
            extractor = MediaExtractor()
            extractor.setDataSource(filePath)

            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }

            if (audioTrackIndex == -1 || format == null) {
                return null
            }

            extractor.selectTrack(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(format, null, null, 0)
            decoder.start()

            val info = MediaCodec.BufferInfo()
            val monoChunks = ArrayList<ShortArray>()
            val leftChunks = ArrayList<ShortArray>()
            val rightChunks = ArrayList<ShortArray>()
            var isEOS = false
            var inputDone = false

            val inTimeout = 5000L
            val outTimeout = 5000L

            var sourceSampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else targetSampleRate

            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 1

            while (!isEOS) {
                if (!inputDone) {
                    val inIndex = decoder.dequeueInputBuffer(inTimeout)
                    if (inIndex >= 0) {
                        val buffer = decoder.getInputBuffer(inIndex)
                        if (buffer != null) {
                            val sampleSize = extractor.readSampleData(buffer, 0)
                            if (sampleSize < 0) {
                                decoder.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIndex, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = decoder.dequeueOutputBuffer(info, outTimeout)
                if (outIndex >= 0) {
                    val outBuf = decoder.getOutputBuffer(outIndex)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)

                        val shorts = ShortArray(info.size / 2)
                        outBuf.asShortBuffer().get(shorts)

                        if (channelCount >= 2) {
                            val frameCount = shorts.size / channelCount
                            val mono = ShortArray(frameCount)
                            val left = ShortArray(frameCount)
                            val right = ShortArray(frameCount)
                            for (m in 0 until frameCount) {
                                val base = m * channelCount
                                val l = shorts[base]
                                val r = shorts[base + 1]
                                left[m] = l
                                right[m] = r
                                mono[m] = ((l.toInt() + r.toInt()) / 2).toShort()
                            }
                            monoChunks.add(mono)
                            leftChunks.add(left)
                            rightChunks.add(right)
                        } else {
                            monoChunks.add(shorts)
                        }
                    }
                    decoder.releaseOutputBuffer(outIndex, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        isEOS = true
                    }
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val newFmt = decoder.outputFormat
                    if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sourceSampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channelCount = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                }
            }

            val totalShorts = monoChunks.sumOf { it.size }
            if (totalShorts == 0) return null

            val flatMono = flattenChunks(monoChunks, totalShorts)
            val finalMono = if (sourceSampleRate != targetSampleRate) {
                resampleLinear(flatMono, sourceSampleRate, targetSampleRate)
            } else flatMono

            val hasStereo = leftChunks.isNotEmpty() && leftChunks.sumOf { it.size } == totalShorts
            val finalLeft = if (hasStereo) {
                val flatL = flattenChunks(leftChunks, totalShorts)
                if (sourceSampleRate != targetSampleRate) resampleLinear(flatL, sourceSampleRate, targetSampleRate) else flatL
            } else null
            val finalRight = if (hasStereo) {
                val flatR = flattenChunks(rightChunks, totalShorts)
                if (sourceSampleRate != targetSampleRate) resampleLinear(flatR, sourceSampleRate, targetSampleRate) else flatR
            } else null

            val durationSec = (finalMono.size / targetSampleRate).coerceAtLeast(1)
            val peaks = KaraokeAudioProcessor.computeWaveformPeaks(finalMono, 64)

            LoadedAudio(
                fileName = file.name,
                durationSec = durationSec,
                sampleRate = targetSampleRate,
                channels = if (finalLeft != null) 2 else 1,
                pcm = finalMono,
                waveformPeaks = peaks,
                leftPcm = finalLeft,
                rightPcm = finalRight
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            try { decoder?.stop() } catch (_: Exception) {}
            try { decoder?.release() } catch (_: Exception) {}
            try { extractor?.release() } catch (_: Exception) {}
        }
    }

    private fun flattenChunks(chunks: List<ShortArray>, total: Int): ShortArray {
        val flat = ShortArray(total)
        var offset = 0
        for (chunk in chunks) {
            System.arraycopy(chunk, 0, flat, offset, chunk.size)
            offset += chunk.size
        }
        return flat
    }

    private fun tryDecodeWav(bytes: ByteArray, fileName: String, targetSampleRate: Int): LoadedAudio? {
        if (bytes.size < 44) return null
        if (bytes[0] != 'R'.code.toByte() || bytes[1] != 'I'.code.toByte() ||
            bytes[2] != 'F'.code.toByte() || bytes[3] != 'F'.code.toByte()) {
            return null
        }

        return try {
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val channels = buffer.getShort(22).toInt().coerceAtLeast(1)
            val sampleRate = buffer.getInt(24)
            val bitsPerSample = buffer.getShort(34).toInt()
            if (bitsPerSample != 16) return null

            var dataOffset = 12
            var dataSize = 0
            while (dataOffset <= bytes.size - 8) {
                val chunkId = String(bytes, dataOffset, 4, Charsets.US_ASCII)
                val chunkSize = buffer.getInt(dataOffset + 4)
                if (chunkId == "data") {
                    dataOffset += 8
                    dataSize = chunkSize.coerceAtLeast(0).coerceAtMost(bytes.size - dataOffset)
                    break
                }
                if (chunkSize < 0) break
                dataOffset += 8 + chunkSize
            }

            if (dataSize <= 0) return null

            val numSamples = dataSize / 2
            buffer.position(dataOffset)
            val rawShorts = ShortArray(numSamples)
            buffer.asShortBuffer().get(rawShorts)

            val pcmMono: ShortArray
            var leftRaw: ShortArray? = null
            var rightRaw: ShortArray? = null

            if (channels >= 2) {
                val frameCount = rawShorts.size / channels
                pcmMono = ShortArray(frameCount)
                val lArr = ShortArray(frameCount)
                val rArr = ShortArray(frameCount)
                for (i in 0 until frameCount) {
                    val base = i * channels
                    val l = rawShorts[base]
                    val r = rawShorts[base + 1]
                    lArr[i] = l
                    rArr[i] = r
                    pcmMono[i] = ((l.toInt() + r.toInt()) / 2).toShort()
                }
                leftRaw = lArr
                rightRaw = rArr
            } else {
                pcmMono = rawShorts
            }

            val finalMono = if (sampleRate != targetSampleRate && pcmMono.isNotEmpty()) {
                resampleLinear(pcmMono, sampleRate, targetSampleRate)
            } else pcmMono

            val finalLeft = if (leftRaw != null && sampleRate != targetSampleRate) {
                resampleLinear(leftRaw, sampleRate, targetSampleRate)
            } else leftRaw

            val finalRight = if (rightRaw != null && sampleRate != targetSampleRate) {
                resampleLinear(rightRaw, sampleRate, targetSampleRate)
            } else rightRaw

            val durationSec = (finalMono.size / targetSampleRate).coerceAtLeast(1)
            val peaks = KaraokeAudioProcessor.computeWaveformPeaks(finalMono, 64)

            LoadedAudio(
                fileName = fileName,
                durationSec = durationSec,
                sampleRate = targetSampleRate,
                channels = if (finalLeft != null) 2 else 1,
                pcm = finalMono,
                waveformPeaks = peaks,
                leftPcm = finalLeft,
                rightPcm = finalRight
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun resampleLinear(input: ShortArray, fromRate: Int, toRate: Int): ShortArray {
        if (input.isEmpty() || fromRate <= 0 || fromRate == toRate) return input
        val ratio = toRate.toDouble() / fromRate.toDouble()
        val outLen = (input.size * ratio).toInt().coerceAtLeast(1)
        val output = ShortArray(outLen)

        for (i in 0 until outLen) {
            val srcPos = i / ratio
            val srcIdx = srcPos.toInt()
            val frac = (srcPos - srcIdx).toFloat()

            if (srcIdx + 1 < input.size) {
                val s0 = input[srcIdx].toFloat()
                val s1 = input[srcIdx + 1].toFloat()
                output[i] = (s0 + frac * (s1 - s0)).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            } else if (srcIdx < input.size) {
                output[i] = input[srcIdx]
            }
        }
        return output
    }
}
