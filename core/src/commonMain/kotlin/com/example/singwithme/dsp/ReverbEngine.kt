package com.example.singwithme.dsp

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/**
 * Algorithmic Schroeder/Freeverb Reverb Engine.
 * Utilizes 8 parallel Low-pass Feedback Comb Filters (LBFC) and 4 cascaded All-pass Filters
 * to produce rich, lush studio vocal reverb with low computational cost and zero allocations.
 */
class ReverbEngine(
    private val sampleRate: Float = 48000.0f
) {
    // Tuned prime delay line lengths for 8 parallel comb filters (scaled to sample rate)
    private val combTunings = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
    // Tuned allpass delay line lengths
    private val allpassTunings = intArrayOf(556, 441, 341, 225)

    private val rateScale = sampleRate / 44100.0f

    // Comb filter components
    private class CombFilter(bufferSize: Int) {
        val buffer = FloatArray(bufferSize)
        var bufferIndex = 0
        var filterStore = 0.0f
        var feedback = 0.8f
        var damp = 0.2f

        inline fun process(input: Float): Float {
            val output = buffer[bufferIndex]
            filterStore = (output * (1.0f - damp)) + (filterStore * damp)
            buffer[bufferIndex] = input + (filterStore * feedback)
            if (++bufferIndex >= buffer.size) {
                bufferIndex = 0
            }
            return output
        }

        fun reset() {
            buffer.fill(0.0f)
            bufferIndex = 0
            filterStore = 0.0f
        }
    }

    // Allpass filter components
    private class AllpassFilter(bufferSize: Int) {
        val buffer = FloatArray(bufferSize)
        var bufferIndex = 0
        var feedback = 0.5f

        inline fun process(input: Float): Float {
            val bufOut = buffer[bufferIndex]
            val output = -input + bufOut
            buffer[bufferIndex] = input + (bufOut * feedback)
            if (++bufferIndex >= buffer.size) {
                bufferIndex = 0
            }
            return output
        }

        fun reset() {
            buffer.fill(0.0f)
            bufferIndex = 0
        }
    }

    private val combs: Array<CombFilter>
    private val allpasses: Array<AllpassFilter>

    var isEnabled: Boolean = true
    private var roomDecaySec: Float = 1.8f
    private var wetMix: Float = 0.25f
    private var dryMix: Float = 0.75f

    init {
        combs = Array(combTunings.size) { i ->
            val size = (combTunings[i] * rateScale).toInt().coerceAtLeast(16)
            CombFilter(size)
        }
        allpasses = Array(allpassTunings.size) { i ->
            val size = (allpassTunings[i] * rateScale).toInt().coerceAtLeast(16)
            AllpassFilter(size)
        }
        updateParameters(roomDecaySec, wetMix, isEnabled)
    }

    fun updateParameters(decayTimeSec: Float, wetRatio: Float, enabled: Boolean) {
        isEnabled = enabled
        roomDecaySec = decayTimeSec.coerceIn(0.1f, 5.0f)
        wetMix = wetRatio.coerceIn(0.0f, 1.0f)
        dryMix = 1.0f - (wetMix * 0.5f) // Subtle gain preservation

        // Calculate comb feedback from decay time (T60)
        // Feedback = 10^(-3 * delayTime / T60)
        for (i in combs.indices) {
            val delaySec = combs[i].buffer.size / sampleRate
            val fb = exp((-3.0f * ln(10.0f) * delaySec) / roomDecaySec)
            combs[i].feedback = fb.coerceIn(0.1f, 0.96f)
            combs[i].damp = 0.25f // Warm high-frequency damping
        }
    }

    /**
     * Process an array of mono audio samples in-place.
     */
    fun process(buffer: FloatArray, offset: Int = 0, count: Int = buffer.size) {
        if (!isEnabled || wetMix <= 0.001f) return

        val end = offset + count
        val wet = wetMix * 0.28f // Scale for comb accumulation
        val dry = dryMix

        for (i in offset until end) {
            val input = buffer[i]
            var combSum = 0.0f

            // 8 Parallel Comb Filters
            for (c in combs.indices) {
                combSum += combs[c].process(input)
            }

            // 4 Series Allpass Filters for Diffusion
            var allpassOut = combSum
            for (a in allpasses.indices) {
                allpassOut = allpasses[a].process(allpassOut)
            }

            buffer[i] = (input * dry) + (allpassOut * wet)
        }
    }

    fun reset() {
        for (comb in combs) comb.reset()
        for (ap in allpasses) ap.reset()
    }
}
