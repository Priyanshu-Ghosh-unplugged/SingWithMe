package com.example.singwithme.dsp

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow

/**
 * Real-time Studio Vocal Dynamics Compressor.
 *
 * Implements smooth peak-sensing compression with independent attack/release envelopes,
 * logarithmic gain calculation, variable ratio, and makeup gain.
 */
class CompressorEngine(
    val sampleRate: Float = 48000.0f
) {
    var isEnabled: Boolean = true
        private set
    var thresholdDb: Float = -20.0f
        private set
    var ratio: Float = 4.0f
        private set
    var attackMs: Float = 15.0f
        private set
    var releaseMs: Float = 100.0f
        private set
    var makeupGainDb: Float = 4.0f
        private set

    // Internal state
    private var attackAlpha: Float = 0.0f
    private var releaseAlpha: Float = 0.0f
    private var makeupGainLinear: Float = 1.0f
    private var envelopeDb: Float = -100.0f
    private var currentGainReductionDb: Float = 0.0f

    // Live Metering output for UI Gain Reduction bar (always <= 0.0 dB)
    var liveGainReductionDb: Float = 0.0f
        private set

    init {
        updateParameters(isEnabled, thresholdDb, ratio, attackMs, releaseMs, makeupGainDb)
    }

    fun updateParameters(
        enabled: Boolean,
        threshold: Float,
        compRatio: Float,
        attackTimeMs: Float,
        releaseTimeMs: Float,
        makeupDb: Float
    ) {
        isEnabled = enabled
        thresholdDb = threshold.coerceIn(-40.0f, 0.0f)
        ratio = compRatio.coerceIn(1.0f, 12.0f)
        attackMs = attackTimeMs.coerceIn(1.0f, 50.0f)
        releaseMs = releaseTimeMs.coerceIn(20.0f, 500.0f)
        makeupGainDb = makeupDb.coerceIn(0.0f, 18.0f)

        val attackSec = attackMs / 1000.0f
        val releaseSec = releaseMs / 1000.0f
        attackAlpha = exp(-1.0f / (sampleRate * attackSec))
        releaseAlpha = exp(-1.0f / (sampleRate * releaseSec))
        makeupGainLinear = 10.0f.pow(makeupGainDb / 20.0f)
    }

    /**
     * Process audio samples in-place. Zero allocations in audio thread.
     */
    fun process(buffer: FloatArray, offset: Int = 0, length: Int = buffer.size) {
        if (!isEnabled) {
            liveGainReductionDb = 0.0f
            return
        }

        val thresh = thresholdDb
        val rat = ratio
        val att = attackAlpha
        val rel = releaseAlpha
        val makeup = makeupGainLinear
        var gr = currentGainReductionDb
        var env = envelopeDb

        var maxGrInChunk = 0.0f

        for (i in offset until (offset + length)) {
            val sample = buffer[i]
            val absSample = abs(sample)
            val sampleDb = if (absSample > 1e-6f) 20.0f * log10(absSample) else -120.0f

            // Envelope detection
            env = if (sampleDb > env) {
                att * env + (1.0f - att) * sampleDb
            } else {
                rel * env + (1.0f - rel) * sampleDb
            }

            // Gain computer
            val overshoot = env - thresh
            val targetGrDb = if (overshoot > 0.0f) {
                -overshoot * (1.0f - 1.0f / rat)
            } else {
                0.0f
            }

            // Attack / Release smoothing of gain reduction
            gr = if (targetGrDb < gr) {
                att * gr + (1.0f - att) * targetGrDb
            } else {
                rel * gr + (1.0f - rel) * targetGrDb
            }

            if (gr < maxGrInChunk) {
                maxGrInChunk = gr
            }

            val gainLinear = 10.0f.pow(gr / 20.0f) * makeup
            buffer[i] = sample * gainLinear
        }

        currentGainReductionDb = gr
        envelopeDb = env
        liveGainReductionDb = maxGrInChunk
    }

    fun reset() {
        envelopeDb = -100.0f
        currentGainReductionDb = 0.0f
        liveGainReductionDb = 0.0f
    }
}
