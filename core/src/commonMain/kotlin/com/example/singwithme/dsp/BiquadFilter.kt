package com.example.singwithme.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Standard second-order IIR Biquad Filter implemented in Direct Form II Transposed.
 * Based on the Robert Bristow-Johnson Audio EQ Cookbook equations.
 * Designed for zero heap allocations inside the audio processing loop.
 */
class BiquadFilter(
    private val sampleRate: Float = 48000.0f
) {
    enum class FilterType {
        LOW_SHELF,
        PEAKING,
        HIGH_SHELF,
        LOW_PASS,
        HIGH_PASS,
        BYPASS
    }

    private var b0 = 1.0f
    private var b1 = 0.0f
    private var b2 = 0.0f
    private var a1 = 0.0f
    private var a2 = 0.0f

    // Direct Form II Transposed internal delay state
    private var z1 = 0.0f
    private var z2 = 0.0f

    private var currentType = FilterType.BYPASS
    private var currentFreq = 1000.0f
    private var currentGainDb = 0.0f
    private var currentQ = 1.0f

    fun configure(type: FilterType, centerFreqHz: Float, gainDb: Float = 0.0f, q: Float = 1.0f) {
        currentType = type
        currentFreq = centerFreqHz
        currentGainDb = gainDb
        currentQ = q.coerceAtLeast(0.1f)

        if (type == FilterType.BYPASS || (type != FilterType.LOW_PASS && type != FilterType.HIGH_PASS && kotlin.math.abs(gainDb) < 0.05f)) {
            b0 = 1.0f
            b1 = 0.0f
            b2 = 0.0f
            a1 = 0.0f
            a2 = 0.0f
            return
        }

        val a = 10.0f.pow(gainDb / 40.0f) // sqrt(10^(gainDb/20))
        val omega = (2.0 * PI * (centerFreqHz / sampleRate).toDouble()).toFloat()
        val sinOmega = sin(omega.toDouble()).toFloat()
        val cosOmega = cos(omega.toDouble()).toFloat()
        val alpha = sinOmega / (2.0f * currentQ)

        var rawA0 = 1.0f
        var rawA1 = 0.0f
        var rawA2 = 0.0f
        var rawB0 = 1.0f
        var rawB1 = 0.0f
        var rawB2 = 0.0f

        when (type) {
            FilterType.LOW_SHELF -> {
                val sqrtA = sqrt(a.toDouble()).toFloat()
                val twoSqrtAAlpha = 2.0f * sqrtA * alpha

                rawB0 = a * ((a + 1.0f) - (a - 1.0f) * cosOmega + twoSqrtAAlpha)
                rawB1 = 2.0f * a * ((a - 1.0f) - (a + 1.0f) * cosOmega)
                rawB2 = a * ((a + 1.0f) - (a - 1.0f) * cosOmega - twoSqrtAAlpha)
                rawA0 = (a + 1.0f) + (a - 1.0f) * cosOmega + twoSqrtAAlpha
                rawA1 = -2.0f * ((a - 1.0f) + (a + 1.0f) * cosOmega)
                rawA2 = (a + 1.0f) + (a - 1.0f) * cosOmega - twoSqrtAAlpha
            }

            FilterType.PEAKING -> {
                rawB0 = 1.0f + alpha * a
                rawB1 = -2.0f * cosOmega
                rawB2 = 1.0f - alpha * a
                rawA0 = 1.0f + alpha / a
                rawA1 = -2.0f * cosOmega
                rawA2 = 1.0f - alpha / a
            }

            FilterType.HIGH_SHELF -> {
                val sqrtA = sqrt(a.toDouble()).toFloat()
                val twoSqrtAAlpha = 2.0f * sqrtA * alpha

                rawB0 = a * ((a + 1.0f) + (a - 1.0f) * cosOmega + twoSqrtAAlpha)
                rawB1 = -2.0f * a * ((a - 1.0f) + (a + 1.0f) * cosOmega)
                rawB2 = a * ((a + 1.0f) - (a - 1.0f) * cosOmega - twoSqrtAAlpha)
                rawA0 = (a + 1.0f) - (a - 1.0f) * cosOmega + twoSqrtAAlpha
                rawA1 = 2.0f * ((a - 1.0f) - (a + 1.0f) * cosOmega)
                rawA2 = (a + 1.0f) - (a - 1.0f) * cosOmega - twoSqrtAAlpha
            }

            FilterType.LOW_PASS -> {
                rawB0 = (1.0f - cosOmega) / 2.0f
                rawB1 = 1.0f - cosOmega
                rawB2 = (1.0f - cosOmega) / 2.0f
                rawA0 = 1.0f + alpha
                rawA1 = -2.0f * cosOmega
                rawA2 = 1.0f - alpha
            }

            FilterType.HIGH_PASS -> {
                rawB0 = (1.0f + cosOmega) / 2.0f
                rawB1 = -(1.0f + cosOmega)
                rawB2 = (1.0f + cosOmega) / 2.0f
                rawA0 = 1.0f + alpha
                rawA1 = -2.0f * cosOmega
                rawA2 = 1.0f - alpha
            }

            FilterType.BYPASS -> {
                rawB0 = 1.0f
                rawA0 = 1.0f
            }
        }

        // Normalize by a0
        val invA0 = 1.0f / rawA0
        b0 = rawB0 * invA0
        b1 = rawB1 * invA0
        b2 = rawB2 * invA0
        a1 = rawA1 * invA0
        a2 = rawA2 * invA0
    }

    /**
     * Process a single audio sample through the filter.
     * Uses Direct Form II Transposed for numerical precision.
     */
    fun process(input: Float): Float {
        val output = b0 * input + z1
        z1 = b1 * input - a1 * output + z2
        z2 = b2 * input - a2 * output
        return output
    }

    /**
     * Alias for process(input) for clarity in filter banks.
     */
    fun processSample(input: Float): Float = process(input)

    /**
     * Process an array of samples in place.
     */
    fun processBuffer(buffer: FloatArray, offset: Int = 0, count: Int = buffer.size) {
        val end = offset + count
        for (i in offset until end) {
            buffer[i] = process(buffer[i])
        }
    }

    fun reset() {
        z1 = 0.0f
        z2 = 0.0f
    }
}
