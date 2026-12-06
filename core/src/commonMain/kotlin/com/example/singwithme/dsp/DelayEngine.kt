package com.example.singwithme.dsp

/**
 * High-performance circular Delay/Echo engine with linear interpolation
 * and feedback damping.
 */
class DelayEngine(
    private val sampleRate: Float = 48000.0f,
    maxDelaySeconds: Float = 1.5f
) {
    private val maxBufferSamples = (maxDelaySeconds * sampleRate).toInt() + 4
    private val delayBuffer = FloatArray(maxBufferSamples)
    private var writeIndex = 0

    var isEnabled: Boolean = false
    private var delayTimeSamples: Float = 250.0f * (sampleRate / 1000.0f)
    private var feedback: Float = 0.35f
    private var wetMix: Float = 0.30f
    private var dryMix: Float = 1.0f

    // Low-pass filter in feedback path for warm analog-style repeats
    private var feedbackLpf = 0.0f
    private val lpfDamp = 0.30f

    fun updateParameters(timeMs: Float, feedbackRatio: Float, wetRatio: Float, enabled: Boolean) {
        isEnabled = enabled
        val clampedTime = timeMs.coerceIn(10.0f, 1000.0f)
        delayTimeSamples = (clampedTime * 0.001f * sampleRate).coerceIn(1.0f, (maxBufferSamples - 2).toFloat())
        feedback = feedbackRatio.coerceIn(0.0f, 0.90f)
        wetMix = wetRatio.coerceIn(0.0f, 1.0f)
        dryMix = 1.0f
    }

    /**
     * Process audio samples in-place.
     */
    fun process(buffer: FloatArray, offset: Int = 0, count: Int = buffer.size) {
        if (!isEnabled || wetMix <= 0.001f) return

        val end = offset + count
        val bufSize = maxBufferSamples
        val delaySamples = delayTimeSamples
        val fb = feedback
        val wet = wetMix
        val dry = dryMix

        for (i in offset until end) {
            val input = buffer[i]

            // Calculate fractional read position
            var readPos = writeIndex - delaySamples
            while (readPos < 0.0f) {
                readPos += bufSize
            }
            while (readPos >= bufSize) {
                readPos -= bufSize
            }

            val readIndex0 = readPos.toInt()
            val frac = readPos - readIndex0
            var readIndex1 = readIndex0 + 1
            if (readIndex1 >= bufSize) {
                readIndex1 = 0
            }

            // Linear interpolation between consecutive samples
            val sample0 = delayBuffer[readIndex0]
            val sample1 = delayBuffer[readIndex1]
            val delayedSample = sample0 + frac * (sample1 - sample0)

            // Lowpass damp feedback loop
            feedbackLpf = (delayedSample * (1.0f - lpfDamp)) + (feedbackLpf * lpfDamp)

            // Write back input + feedback into circular buffer
            delayBuffer[writeIndex] = input + (feedbackLpf * fb)

            if (++writeIndex >= bufSize) {
                writeIndex = 0
            }

            // Mix dry and wet
            buffer[i] = (input * dry) + (delayedSample * wet)
        }
    }

    fun reset() {
        delayBuffer.fill(0.0f)
        writeIndex = 0
        feedbackLpf = 0.0f
    }
}
