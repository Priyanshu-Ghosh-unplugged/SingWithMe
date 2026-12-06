package com.example.singwithme.audio

import com.example.singwithme.model.TargetNoteBlock
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Kotlin Multiplatform synthesizer for Indian classical Sargam reference tones.
 * Generates CD-quality 16-bit 48kHz PCM audio with exact musical pitch accuracy
 * and an acoustic harmonium/flute warm timbre focused on the true fundamental note.
 */
object SargamAudioSynthesizer {

    private const val DEFAULT_SAMPLE_RATE = 48000

    /**
     * Synthesizes a single musical note into 16-bit mono PCM.
     * The synthesized tone gives out the EXACT target frequency with 82% fundamental energy,
     * ensuring that singers hear and match the exact pitch expected by the exercise.
     */
    fun synthesizeTone(
        frequencyHz: Float,
        durationSec: Float = 0.90f,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        volume: Float = 0.82f
    ): ShortArray {
        if (frequencyHz <= 20f || durationSec <= 0f) return ShortArray(0)
        val numSamples = (durationSec * sampleRate).toInt().coerceAtLeast(1)
        val pcm = ShortArray(numSamples)

        val attackSamples = (0.025f * sampleRate).toInt().coerceAtMost(numSamples / 4)
        val releaseSamples = (0.040f * sampleRate).toInt().coerceAtMost(numSamples / 4)

        val twoPi = (2.0 * PI).toFloat()
        val phaseIncrement = twoPi * frequencyHz / sampleRate

        var phase = 0f
        val maxAmp = 32767f * volume

        for (i in 0 until numSamples) {
            // Pure acoustic harmonic overtone spectrum focused on the exact fundamental note
            // 82% fundamental, 12% 2nd harmonic (octave warmth), 6% 3rd harmonic (natural air)
            val s1 = 0.82f * sin(phase)
            val s2 = 0.12f * sin(phase * 2.0f)
            val s3 = 0.06f * sin(phase * 3.0f)
            val combined = s1 + s2 + s3

            // Smooth linear ADSR Envelope to prevent any clicks or pops
            val env = when {
                i < attackSamples -> i.toFloat() / attackSamples
                i > numSamples - releaseSamples -> (numSamples - i).toFloat() / releaseSamples
                else -> 1.0f
            }

            val sampleVal = (combined * env * maxAmp).coerceIn(-32767f, 32767f)
            pcm[i] = sampleVal.toInt().toShort()

            phase += phaseIncrement
            if (phase >= twoPi) phase -= twoPi
        }

        return pcm
    }

    /**
     * Synthesizes an entire Sargam exercise routine matching the exact target note blocks.
     * Each note is synthesized with its exact target frequency and timing, with zero extraneous
     * drone frequencies, so that the audio feedback sounds out only the exact note expected.
     */
    fun synthesizeExercise(
        targetBlocks: List<TargetNoteBlock>,
        totalDurationSec: Float,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        volume: Float = 0.82f
    ): ShortArray {
        if (targetBlocks.isEmpty() || totalDurationSec <= 0f) return ShortArray(0)
        val totalSamples = (totalDurationSec * sampleRate).toInt().coerceAtLeast(sampleRate)
        val mixBuffer = FloatArray(totalSamples)

        val twoPi = (2.0 * PI).toFloat()

        // Synthesize each target note block at its exact time and frequency
        for (block in targetBlocks) {
            val startSample = (block.startTimeSec * sampleRate).toInt().coerceIn(0, totalSamples - 1)
            val blockLength = (block.durationSec * sampleRate).toInt().coerceAtLeast(1)
            val endSample = min(totalSamples, startSample + blockLength)
            val actualSamples = endSample - startSample
            if (actualSamples <= 0 || block.frequencyHz <= 20f) continue

            // 20ms attack and 35ms release within the note block for natural note transitions
            val attackSamples = (0.020f * sampleRate).toInt().coerceAtMost(actualSamples / 4)
            val releaseSamples = (0.035f * sampleRate).toInt().coerceAtMost(actualSamples / 4)

            val phaseInc = twoPi * block.frequencyHz / sampleRate
            var phase = 0f

            for (i in 0 until actualSamples) {
                // Exact note frequency with natural acoustic timbre
                val s1 = 0.82f * sin(phase)
                val s2 = 0.12f * sin(phase * 2.0f)
                val s3 = 0.06f * sin(phase * 3.0f)
                val noteSignal = s1 + s2 + s3

                val env = when {
                    i < attackSamples -> i.toFloat() / attackSamples
                    i > actualSamples - releaseSamples -> (actualSamples - i).toFloat() / releaseSamples
                    else -> 1.0f
                }

                mixBuffer[startSample + i] += noteSignal * env
                phase += phaseInc
                if (phase >= twoPi) phase -= twoPi
            }
        }

        // Convert float mix buffer to 16-bit PCM ShortArray
        val pcm = ShortArray(totalSamples)
        val maxAmp = 32767f * volume

        for (i in 0 until totalSamples) {
            val sample = (mixBuffer[i] * maxAmp).coerceIn(-32767f, 32767f)
            pcm[i] = sample.toInt().toShort()
        }

        return pcm
    }
}
