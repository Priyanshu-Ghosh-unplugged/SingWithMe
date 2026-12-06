package com.example.singwithme.dsp

import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time, ultra-low latency, zero-allocation Pitch Correction & AutoTune DSP Engine.
 *
 * Capabilities:
 * - Sub-harmonic robust pitch detection via downsampled YIN / Autocorrelation with parabolic interpolation.
 * - Musical scale quantization (Chromatic, Major, Natural Minor, Pentatonic Major/Minor) across all 12 keys.
 * - Retune Speed control: from instantaneous / hard autotune (T-Pain / Cher effect) to smooth natural correction.
 * - Correction Amount (Dry/Wet strength).
 * - Ultra-low latency (~3ms lookback) pitch-synchronous dual-delay line crossfading with raised-cosine (Hann) window.
 * - Voicing detection: automatically bypasses unvoiced consonants ('s', 't', 'k') and breaths to prevent artifacts.
 */
class AutoTuneEngine(
    val sampleRate: Float = 48000.0f
) {
    var isEnabled: Boolean = true
    var currentKey: MusicalKey = MusicalKey.C
        private set
    var currentScale: MusicalScale = MusicalScale.CHROMATIC
        private set
    var correctionAmount: Float = 0.85f // 0.0 to 1.0
        private set
    var retuneSpeed: Float = 0.15f      // 0.0 = Instant / Hard Tune, 1.0 = Slow / Natural
        private set

    // Live state queried by audio controller / UI
    var detectedPitchHz: Float = 0.0f
        private set
    var targetPitchHz: Float = 0.0f
        private set
    var detectedNoteName: String = "--"
        private set
    var targetNoteName: String = "--"
        private set
    var isPitchDetected: Boolean = false
        private set

    // Vocal pitch boundaries (C2 ~65Hz to C6 ~1046Hz)
    private val minPitchHz = 65.0f
    private val maxPitchHz = 1050.0f

    // Pitch detection downsampling factor (downsampled from 48kHz to 12kHz for extreme efficiency)
    private val downsampleFactor = 4
    private val downsampledRate = sampleRate / downsampleFactor
    private val minLag = max(8, (downsampledRate / maxPitchHz).toInt()) // ~11 at 12kHz
    private val maxLag = min(250, (downsampledRate / minPitchHz).toInt()) // ~184 at 12kHz

    // Rolling audio history for pitch detection (2048 samples at full rate)
    private val historySize = 2048
    private val inputHistory = FloatArray(historySize)
    private var historyWritePos = 0

    // Downsampled buffer for fast YIN
    private val downsampleBufferSize = historySize / downsampleFactor // 512
    private val downsampleBuffer = FloatArray(downsampleBufferSize)
    private val yinBuffer = FloatArray(maxLag + 1)

    // Allowed pitch classes (0..11) for fast note snapping
    private var allowedPitchClasses = BooleanArray(12) { true }

    // Pitch Shifter Circular Buffer & Dual Read Heads
    private val pitchBufferSize = 4096
    private val pitchBufferMask = pitchBufferSize - 1
    private val pitchBuffer = FloatArray(pitchBufferSize)
    private var pitchWriteIndex = 0

    // Ultra-low latency grain size (~6ms = 288 samples at 48kHz)
    private val grainSize = (sampleRate * 0.006f).toInt().coerceIn(192, 384)
    private val nominalDelay = grainSize * 0.5f // ~3ms lookback
    private var head1Phase = 0.0f
    private var smoothedRatio = 1.0f

    init {
        updateScale(MusicalKey.C, MusicalScale.CHROMATIC)
    }

    fun updateParameters(
        enabled: Boolean,
        key: MusicalKey,
        scale: MusicalScale,
        amount: Float,
        speed: Float
    ) {
        this.isEnabled = enabled
        this.correctionAmount = amount.coerceIn(0.0f, 1.0f)
        this.retuneSpeed = speed.coerceIn(0.0f, 1.0f)
        if (this.currentKey != key || this.currentScale != scale) {
            updateScale(key, scale)
        }
    }

    private fun updateScale(key: MusicalKey, scale: MusicalScale) {
        currentKey = key
        currentScale = scale
        allowedPitchClasses.fill(false)
        for (interval in scale.intervals) {
            val noteClass = (key.semitone + interval) % 12
            allowedPitchClasses[noteClass] = true
        }
    }

    /**
     * Process float audio buffer in-place.
     * Zero memory allocations during processing.
     */
    fun process(buffer: FloatArray, offset: Int = 0, length: Int = buffer.size) {
        // 1. Append incoming samples to circular history buffer for pitch detection
        for (i in 0 until length) {
            val sample = buffer[offset + i]
            inputHistory[historyWritePos] = sample
            historyWritePos = (historyWritePos + 1) % historySize
        }

        // 2. Perform Real-Time Pitch Detection (Always runs so pitch checker, trainer & visualizers work)
        val detected = detectPitchYin()
        val targetRatio: Float

        if (detected > 0.0f) {
            detectedPitchHz = detected
            val midiNote = hzToMidi(detected)
            val closestMidi = findClosestScaleNote(midiNote)
            val targetHz = midiToHz(closestMidi.toFloat())
            targetPitchHz = targetHz

            detectedNoteName = midiToNoteName(midiNote.roundToInt())
            targetNoteName = midiToNoteName(closestMidi)
            isPitchDetected = true

            // Target pitch shift ratio: r = target / current
            val rawRatio = (targetHz / detected).coerceIn(0.707f, 1.414f) // +/- 6 semitones max per note
            targetRatio = 1.0f + correctionAmount * (rawRatio - 1.0f)
        } else {
            isPitchDetected = false
            detectedPitchHz = 0.0f
            targetPitchHz = 0.0f
            detectedNoteName = "--"
            targetNoteName = "--"
            targetRatio = 1.0f
        }

        // If AutoTune pitch correction is not active, leave the audio buffer unmodified
        if (!isEnabled || correctionAmount <= 0.001f) {
            return
        }

        // 3. Smooth the pitch ratio according to retune speed
        val alpha = 0.05f + 0.90f * retuneSpeed

        // 4. Ultra-Low Latency Time-Domain Dual Delay-Line Crossfade Pitch Shifting
        for (i in 0 until length) {
            val inSample = buffer[offset + i]

            // Update smoothed ratio per sample
            smoothedRatio = smoothedRatio * alpha + targetRatio * (1.0f - alpha)

            // Write into pitch buffer
            pitchBuffer[pitchWriteIndex] = inSample

            if (abs(smoothedRatio - 1.0f) < 0.002f) {
                // If pitch ratio is virtually 1.0, maintain fixed lookback delay to avoid phase jump
                buffer[offset + i] = readInterpolated(pitchWriteIndex - nominalDelay)
                pitchWriteIndex = (pitchWriteIndex + 1) and pitchBufferMask
                continue
            }

            // Head 1 and Head 2 (offset by 180 degrees in the grain window)
            val p1 = (head1Phase % grainSize) / grainSize
            val p2 = ((head1Phase + grainSize * 0.5f) % grainSize) / grainSize

            // Raised-cosine (Hann) window weights: w1 + w2 = 1.0
            val w1 = 0.5f * (1.0f - cos((2.0 * PI * p1).toFloat()))
            val w2 = 0.5f * (1.0f - cos((2.0 * PI * p2).toFloat()))

            val delay1 = nominalDelay + (p1 * grainSize * 0.5f * (1.0f - smoothedRatio))
            val delay2 = nominalDelay + (p2 * grainSize * 0.5f * (1.0f - smoothedRatio))

            val s1 = readInterpolated(pitchWriteIndex - delay1)
            val s2 = readInterpolated(pitchWriteIndex - delay2)

            buffer[offset + i] = (w1 * s1 + w2 * s2).coerceIn(-1.0f, 1.0f)

            head1Phase += smoothedRatio
            if (head1Phase >= grainSize * 1000.0f) {
                head1Phase %= grainSize
            }

            pitchWriteIndex = (pitchWriteIndex + 1) and pitchBufferMask
        }
    }

    private fun readInterpolated(readPos: Float): Float {
        var pos = readPos
        while (pos < 0) pos += pitchBufferSize
        val index0 = pos.toInt() and pitchBufferMask
        val index1 = (index0 + 1) and pitchBufferMask
        val frac = pos - pos.toInt()
        return pitchBuffer[index0] * (1.0f - frac) + pitchBuffer[index1] * frac
    }

    /**
     * Pitch detection using downsampled YIN with parabolic interpolation.
     * Returns detected fundamental frequency in Hz, or 0.0f if unvoiced / silent.
     */
    private fun detectPitchYin(): Float {
        var readStart = (historyWritePos - historySize + historySize) % historySize
        var sumSquares = 0.0f

        // Downsample input to downsampleBuffer
        for (i in 0 until downsampleBufferSize) {
            val s = inputHistory[(readStart + i * downsampleFactor) % historySize]
            downsampleBuffer[i] = s
            sumSquares += s * s
        }

        // Silence / Noise floor check: RMS < -45 dBFS is unvoiced
        val rms = sqrt(sumSquares / downsampleBufferSize)
        if (rms < 0.005f) {
            return 0.0f
        }

        // YIN Step 1: Difference Function
        val windowSize = downsampleBufferSize - maxLag - 1
        yinBuffer[0] = 0.0f

        for (tau in 1..maxLag) {
            var diffSum = 0.0f
            for (j in 0 until windowSize) {
                val delta = downsampleBuffer[j] - downsampleBuffer[j + tau]
                diffSum += delta * delta
            }
            yinBuffer[tau] = diffSum
        }

        // YIN Step 2: Cumulative Mean Normalized Difference Function
        yinBuffer[0] = 1.0f
        var runningSum = 0.0f
        for (tau in 1..maxLag) {
            runningSum += yinBuffer[tau]
            yinBuffer[tau] = if (runningSum > 1e-8f) (yinBuffer[tau] * tau) / runningSum else 1.0f
        }

        // YIN Step 3: Absolute Thresholding (0.18 threshold for vocal voicing)
        val threshold = 0.18f
        var bestTau = -1

        for (tau in minLag..maxLag) {
            if (yinBuffer[tau] < threshold) {
                var localMin = tau
                while (localMin + 1 <= maxLag && yinBuffer[localMin + 1] < yinBuffer[localMin]) {
                    localMin++
                }
                bestTau = localMin
                break
            }
        }

        // Fallback: If not below threshold, find global minimum if confidence is reasonable (<0.32)
        if (bestTau == -1) {
            var minVal = 1.0f
            var minIdx = -1
            for (tau in minLag..maxLag) {
                if (yinBuffer[tau] < minVal) {
                    minVal = yinBuffer[tau]
                    minIdx = tau
                }
            }
            if (minIdx != -1 && minVal < 0.32f) {
                bestTau = minIdx
            }
        }

        if (bestTau == -1 || bestTau < minLag || bestTau >= maxLag) {
            return 0.0f // Unvoiced
        }

        // YIN Step 4: Parabolic Interpolation for Sub-Sample Accuracy
        val s0 = yinBuffer[bestTau - 1]
        val s1 = yinBuffer[bestTau]
        val s2 = yinBuffer[bestTau + 1]
        val denominator = 2.0f * (2.0f * s1 - s0 - s2)
        val delta = if (abs(denominator) > 1e-6f) (s2 - s0) / denominator else 0.0f
        val fineTau = (bestTau.toFloat() + delta) * downsampleFactor

        val pitch = sampleRate / fineTau
        return if (pitch in minPitchHz..maxPitchHz) pitch else 0.0f
    }

    /**
     * Converts frequency in Hz to fractional MIDI note (A4 = 440Hz -> 69).
     */
    private fun hzToMidi(hz: Float): Float {
        return 69.0f + 12.0f * log2(hz / 440.0f)
    }

    /**
     * Converts MIDI note number to frequency in Hz.
     */
    private fun midiToHz(midi: Float): Float {
        return 440.0f * 2.0f.pow((midi - 69.0f) / 12.0f)
    }

    /**
     * Finds the closest note in the active musical key and scale.
     */
    fun findClosestScaleNote(midiNote: Float): Int {
        val rounded = midiNote.roundToInt().coerceIn(24, 108)

        val pitchClass = (rounded % 12 + 12) % 12
        if (allowedPitchClasses[pitchClass]) {
            return rounded
        }

        for (offset in 1..6) {
            val down = rounded - offset
            val downClass = (down % 12 + 12) % 12
            val up = rounded + offset
            val upClass = (up % 12 + 12) % 12

            val downValid = allowedPitchClasses[downClass]
            val upValid = allowedPitchClasses[upClass]

            if (downValid && upValid) {
                return if ((midiNote - down) <= (up - midiNote)) down else up
            }
            if (downValid) return down
            if (upValid) return up
        }

        return rounded
    }

    /**
     * Formats MIDI note to standard name (e.g., 69 -> "A4", 60 -> "C4").
     */
    fun midiToNoteName(midi: Int): String {
        val names = arrayOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
        val note = (midi % 12 + 12) % 12
        val octave = (midi / 12) - 1
        return "${names[note]}$octave"
    }

    fun reset() {
        inputHistory.fill(0.0f)
        historyWritePos = 0
        pitchBuffer.fill(0.0f)
        pitchWriteIndex = 0
        head1Phase = 0.0f
        smoothedRatio = 1.0f
        detectedPitchHz = 0.0f
        targetPitchHz = 0.0f
        detectedNoteName = "--"
        targetNoteName = "--"
        isPitchDetected = false
    }
}
