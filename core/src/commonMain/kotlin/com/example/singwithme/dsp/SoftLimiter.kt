package com.example.singwithme.dsp

import kotlin.math.abs
import kotlin.math.sign

/**
 * High-speed soft-knee audio limiter and saturation stage.
 * Uses cubic soft-saturation curve for signals approaching 0 dBFS.
 * Guarantees output strictly within [-1.0, 1.0] without hard wrap-around
 * clipping, protecting Bluetooth PA systems and listeners' ears from acoustic feedback spikes.
 */
class SoftLimiter {
    var isLimiterEngaged: Boolean = false
        private set

    // Soft knee threshold at -1.5 dBFS (~0.84)
    private val threshold = 0.841f
    private val thresholdInv = 1.0f / (1.0f - threshold)

    /**
     * Process audio samples in-place.
     */
    fun process(buffer: FloatArray, offset: Int = 0, count: Int = buffer.size) {
        val end = offset + count
        var engaged = false

        for (i in offset until end) {
            val sample = buffer[i]
            val absSample = abs(sample)

            if (absSample <= threshold) {
                // Linear region, completely unaltered
                buffer[i] = sample
            } else {
                engaged = true
                // Smooth polynomial soft-knee curve
                val excess = (absSample - threshold) * thresholdInv
                // Rational soft saturation: 1 - 1 / (1 + excess)
                val compressed = threshold + (1.0f - threshold) * (excess / (1.0f + excess))
                buffer[i] = sign(sample) * compressed.coerceAtMost(0.999f)
            }
        }

        isLimiterEngaged = engaged
    }

    fun reset() {
        isLimiterEngaged = false
    }
}
