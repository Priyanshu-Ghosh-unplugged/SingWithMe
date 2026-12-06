package com.example.singwithme.audio

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

actual object AudioFormatEncoder {
    actual fun encodePcm(
        pcmSamples: ShortArray,
        format: String,
        sampleRate: Int,
        channels: Int
    ): ByteArray {
        val fmt = format.uppercase()
        return when (fmt) {
            "AAC", "M4A" -> {
                encodeWithCodec(pcmSamples, "audio/mp4a-latm", sampleRate, channels, 256000, isAac = true)
                    ?: WavExporter.createWavFileBytes(pcmSamples, sampleRate, channels)
            }
            "FLAC" -> {
                encodeWithCodec(pcmSamples, "audio/flac", sampleRate, channels, 0, isAac = false)
                    ?: WavExporter.createWavFileBytes(pcmSamples, sampleRate, channels)
            }
            "MP3" -> {
                encodeWithCodec(pcmSamples, "audio/mpeg", sampleRate, channels, 320000, isAac = false)
                    ?: WavExporter.createWavFileBytes(pcmSamples, sampleRate, channels)
            }
            else -> WavExporter.createWavFileBytes(pcmSamples, sampleRate, channels)
        }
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

    private fun encodeWithCodec(
        pcmSamples: ShortArray,
        mimeType: String,
        sampleRate: Int,
        channels: Int,
        bitRate: Int,
        isAac: Boolean
    ): ByteArray? {
        return try {
            val format = MediaFormat.createAudioFormat(mimeType, sampleRate, channels).apply {
                if (bitRate > 0) {
                    setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                }
                if (isAac) {
                    setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                }
            }

            val codec = MediaCodec.createEncoderByType(mimeType)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val byteBuf = ByteBuffer.allocate(pcmSamples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcmSamples) {
                byteBuf.putShort(s)
            }
            val pcmBytes = byteBuf.array()

            val outputStream = ByteArrayOutputStream()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputOffset = 0
            val chunkSize = 4096
            var isInputDone = false

            while (true) {
                if (!isInputDone) {
                    val inputBufIdx = codec.dequeueInputBuffer(10000)
                    if (inputBufIdx >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputBufIdx)
                        inputBuffer?.clear()
                        if (inputOffset < pcmBytes.size) {
                            val bytesToWrite = minOf(chunkSize, pcmBytes.size - inputOffset)
                            inputBuffer?.put(pcmBytes, inputOffset, bytesToWrite)
                            inputOffset += bytesToWrite
                            val flags = if (inputOffset >= pcmBytes.size) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                            codec.queueInputBuffer(inputBufIdx, 0, bytesToWrite, 0, flags)
                            if (flags == MediaCodec.BUFFER_FLAG_END_OF_STREAM) {
                                isInputDone = true
                            }
                        } else {
                            codec.queueInputBuffer(inputBufIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputDone = true
                        }
                    }
                }

                val outputBufIdx = codec.dequeueOutputBuffer(bufferInfo, 10000)
                if (outputBufIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outputBufIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)

                        if (isAac) {
                            val adts = ByteArray(7)
                            addAdtsHeader(adts, bufferInfo.size + 7, sampleRate, channels)
                            outputStream.write(adts)
                        }

                        val chunk = ByteArray(bufferInfo.size)
                        outBuf.get(chunk)
                        outputStream.write(chunk)
                    }
                    codec.releaseOutputBuffer(outputBufIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                } else if (outputBufIdx == MediaCodec.INFO_TRY_AGAIN_LATER && isInputDone) {
                    break
                }
            }

            codec.stop()
            codec.release()
            val result = outputStream.toByteArray()
            if (result.isNotEmpty()) result else null
        } catch (_: Exception) {
            null
        }
    }

    private fun addAdtsHeader(packet: ByteArray, packetLen: Int, sampleRate: Int, channels: Int) {
        val profile = 2 // AAC LC
        val freqIdx = when (sampleRate) {
            96000 -> 0; 88200 -> 1; 64000 -> 2; 48000 -> 3
            44100 -> 4; 32000 -> 5; 24000 -> 6; 22050 -> 7
            16000 -> 8; 12000 -> 9; 11025 -> 10; 8000 -> 11
            else -> 3
        }
        val chanCfg = channels.coerceIn(1, 2)

        packet[0] = 0xFF.toByte()
        packet[1] = 0xF9.toByte()
        packet[2] = (((profile - 1) shl 6) + (freqIdx shl 2) + (chanCfg shr 2)).toByte()
        packet[3] = (((chanCfg and 3) shl 6) + (packetLen shr 11)).toByte()
        packet[4] = ((packetLen and 0x7FF) shr 3).toByte()
        packet[5] = (((packetLen and 7) shl 5) + 0x1F).toByte()
        packet[6] = 0xFC.toByte()
    }
}
