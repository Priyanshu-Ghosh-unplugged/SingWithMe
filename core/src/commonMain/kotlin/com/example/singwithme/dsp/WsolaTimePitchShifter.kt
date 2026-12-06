package com.example.singwithme.dsp

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * SingWithMe — WSOLA Time-Scale Modification & Pitch Shifter
 *
 * Implements the industry-standard SoundTouch / WSOLA (Waveform Similarity Based Overlap-Add) algorithm:
 * 1. Time-Scale Modification (Tempo Shifter without changing pitch):
 *    - Adjusts playback speed (0.5x to 1.5x) while maintaining exact pitch and formant position.
 *    - Finds optimal crossfade points using normalized cross-correlation / waveform similarity.
 *
 * 2. Key Transposition / Pitch Shifting (Semitones change without changing tempo):
 *    - Resamples audio by pitch ratio = 2^(semitones / 12)
 *    - Compensates duration using WSOLA time-stretch to preserve original song speed!
 */
class WsolaTimePitchShifter(
    val sampleRate: Int = 48000
) {
    // Standard window sizes for WSOLA
    private val windowSize = (sampleRate * 0.025f).roundToInt() // 25ms (~1200 samples at 48kHz)
    private val maxSearch = (sampleRate * 0.015f).roundToInt()   // 15ms search radius

    /**
     * Pitch shifts audio by semitones (-6 to +6) and scales tempo (0.5x to 1.5x)
     * using WSOLA time-stretch and resampling.
     */
    fun process(
        input: ShortArray,
        semitones: Int = 0,
        tempoMultiplier: Float = 1.0f
    ): ShortArray {
        if (input.isEmpty()) return input
        if (semitones == 0 && absDiff(tempoMultiplier, 1.0f) < 0.02f) {
            return input
        }

        // Calculate pitch ratio = 2^(semitones / 12)
        val pitchRatio = 2.0.pow(semitones.toDouble() / 12.0).toFloat()

        // 1. Resample to change pitch
        val pitchShifted = if (semitones != 0) {
            resampleByRatio(input, pitchRatio)
        } else {
            input
        }

        // 2. Compute effective time-stretch needed to maintain duration and apply tempo
        // If pitch was shifted up (ratio > 1), audio is shorter by factor 1/pitchRatio.
        // To restore original duration, we need to stretch by pitchRatio.
        // Multiplied by 1 / tempoMultiplier.
        val effectiveTimeStretch = pitchRatio / tempoMultiplier.coerceIn(0.5f, 1.5f)

        return if (absDiff(effectiveTimeStretch, 1.0f) > 0.02f) {
            timeStretchWsola(pitchShifted, effectiveTimeStretch)
        } else {
            pitchShifted
        }
    }

    /**
     * WSOLA Time-Stretch implementation
     */
    private fun timeStretchWsola(input: ShortArray, stretchFactor: Float): ShortArray {
        if (input.size < windowSize * 2) return input

        val outputLen = (input.size * stretchFactor).roundToInt()
        val output = ShortArray(outputLen)

        var inPos = 0.0
        var outPos = 0

        val hopOut = windowSize / 2
        val hopIn = hopOut / stretchFactor

        // Copy first window directly
        val initialCopy = min(windowSize, min(input.size, output.size))
        input.copyInto(output, destinationOffset = 0, startIndex = 0, endIndex = initialCopy)
        outPos += hopOut
        inPos += hopIn

        val halfWin = windowSize / 2
        val winWeight = FloatArray(halfWin) { i -> (i.toFloat() / halfWin) }

        while (outPos + windowSize < outputLen && (inPos.toInt() + windowSize + maxSearch) < input.size) {
            val nominalIn = inPos.toInt()

            // Find best matching offset in search range via waveform cross-correlation
            val bestOffset = findBestSimilarityOffset(
                source = output,
                sourceStart = outPos - hopOut,
                target = input,
                nominalTargetStart = nominalIn,
                windowLen = halfWin,
                searchRadius = maxSearch
            )

            val alignedIn = (nominalIn + bestOffset).coerceIn(0, input.size - windowSize)

            // Overlap-add with linear crossfade
            for (i in 0 until halfWin) {
                val w = winWeight[i]
                val prevSample = output[outPos + i].toFloat()
                val nextSample = input[alignedIn + i].toFloat()
                val blended = (prevSample * (1.0f - w) + nextSample * w).toInt()
                output[outPos + i] = blended.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            // Copy non-overlapped part of the window
            val copyLen = windowSize - halfWin
            input.copyInto(output, destinationOffset = outPos + halfWin, startIndex = alignedIn + halfWin, endIndex = alignedIn + halfWin + copyLen)

            outPos += hopOut
            inPos += hopIn
        }

        return output
    }

    /**
     * Computes similarity between previous output tail and candidate input frames
     * using normalized cross-correlation / minimal sum of absolute differences.
     */
    private fun findBestSimilarityOffset(
        source: ShortArray,
        sourceStart: Int,
        target: ShortArray,
        nominalTargetStart: Int,
        windowLen: Int,
        searchRadius: Int
    ): Int {
        var minDiff = Long.MAX_VALUE
        var bestOffset = 0

        val maxK = min(searchRadius, target.size - nominalTargetStart - windowLen)
        val minK = max(-searchRadius, -nominalTargetStart)

        var k = minK
        while (k <= maxK) {
            var diff = 0L
            val targetStart = nominalTargetStart + k
            for (i in 0 until windowLen step 2) { // Step 2 for CPU speed
                val s = source[sourceStart + i].toLong()
                val t = target[targetStart + i].toLong()
                diff += kotlin.math.abs(s - t)
                if (diff >= minDiff) break
            }
            if (diff < minDiff) {
                minDiff = diff
                bestOffset = k
            }
            k += 2
        }

        return bestOffset
    }

    private fun resampleByRatio(input: ShortArray, ratio: Float): ShortArray {
        if (input.isEmpty() || absDiff(ratio, 1.0f) < 0.001f) return input
        val outLen = (input.size / ratio).roundToInt().coerceAtLeast(1)
        val output = ShortArray(outLen)

        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val srcIdx = srcPos.toInt()
            val frac = srcPos - srcIdx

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

    private fun absDiff(a: Float, b: Float): Float = kotlin.math.abs(a - b)
}
