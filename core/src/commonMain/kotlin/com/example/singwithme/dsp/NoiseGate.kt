package com.example.singwithme.dsp

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

/**
 * Real-time Software Noise Gate (Squelch) with hysteresis and smooth envelope following.
 * When the vocal signal drops below the configurable threshold, the gate smoothly attenuates
 * the signal to absolute zero, cutting off room reflections and eliminating howling feedback loops.
 */
class NoiseGate(
    private val sampleRate: Float = 48000.0f
) {
    // Configurable threshold in dBFS (e.g. -40dBFS)
    private var thresholdDb: Float = -40.0f
    private var thresholdLinear: Float = 10.0f.pow(-40.0f / 20.0f)

    // Attack and release coefficients for smooth gain transition (avoids clicks)
    // Attack: 1.5ms, Release: 60ms
    private val attackCoef: Float = exp(-1.0f / (0.0015f * sampleRate))
    private val releaseCoef: Float = exp(-1.0f / (0.060f * sampleRate))

    // Current internal gain smoothing envelope (0.0 = completely muted, 1.0 = fully open)
    private var currentGain: Float = 1.0f

    // Running RMS envelope follower
    private var envelope: Float = 0.0f
    private val envDecay: Float = exp(-1.0f / (0.020f * sampleRate))

    // Public state: whether the gate is actively silencing the input
    var isGateActive: Boolean = false
        private set

    fun setThresholdDb(db: Float) {
        thresholdDb = db.coerceIn(-80.0f, -10.0f)
        thresholdLinear = 10.0f.pow(thresholdDb / 20.0f)
    }

    /**
     * Process audio samples in-place.
     */
    fun process(buffer: FloatArray, offset: Int = 0, count: Int = buffer.size) {
        val end = offset + count
        val thresh = thresholdLinear

        for (i in offset until end) {
            val sampleAbs = abs(buffer[i])

            // Envelope follower for signal level
            if (sampleAbs > envelope) {
                envelope = sampleAbs
            } else {
                envelope = sampleAbs + envDecay * (envelope - sampleAbs)
            }

            // Determine target gain based on threshold
            val targetGain = if (envelope >= thresh) 1.0f else 0.0f

            // Smooth gain ramp
            if (targetGain > currentGain) {
                currentGain = targetGain + attackCoef * (currentGain - targetGain)
            } else {
                currentGain = targetGain + releaseCoef * (currentGain - targetGain)
            }

            buffer[i] = buffer[i] * currentGain
        }

        isGateActive = currentGain < 0.5f
    }

    fun reset() {
        currentGain = 1.0f
        envelope = 0.0f
        isGateActive = false
    }
}
