package com.example.singwithme.dsp

import com.example.singwithme.model.MusicalKey
import com.example.singwithme.model.MusicalScale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Complete Real-Time Audio DSP Pipeline.
 *
 * Signal Flow:
 * 1. 16-bit PCM to Normalized Float conversion ([-1.0, 1.0])
 * 2. Digital Input Gain Staging
 * 3. Software Noise Gate (Squelch)
 * 4. AutoTune & Pitch Correction Engine (Scale quantization, Retune speed)
 * 5. 12-Band Studio Equalizer (Full graphical channel control)
 * 6. Studio Vocal Dynamics Compressor (with live gain reduction metering)
 * 7. Creative Voice Effects Engine (Formant Shifter, Vocoder/Robot, Megaphone, Distortion)
 * 8. Vocal Doubler & Pitch Harmonizer (Double tracking & Diatonic harmonies)
 * 9. Studio Delay / Echo Node
 * 10. Algorithmic Reverb Node
 * 11. Soft-knee Limiter / Anti-clipping stage
 * 12. Live Metering (RMS level, Peak dB, Clipping indicator, Compressor GR)
 * 13. Normalized Float back to 16-bit PCM output
 */
class AudioDspPipeline(
    val sampleRate: Float = 48000.0f
) {
    // DSP Modules
    val noiseGate = NoiseGate(sampleRate)
    val autoTuneEngine = AutoTuneEngine(sampleRate)
    val equalizerEngine = EqualizerEngine(sampleRate)
    val compressorEngine = CompressorEngine(sampleRate)
    val voiceEffectsEngine = VoiceEffectsEngine(sampleRate)
    val harmonizerEngine = HarmonizerEngine(sampleRate)
    val delayEngine = DelayEngine(sampleRate)
    val reverbEngine = ReverbEngine(sampleRate)
    val softLimiter = SoftLimiter()

    // Legacy biquad filters for backward compatibility
    val bassFilter = BiquadFilter(sampleRate)
    val midFilter = BiquadFilter(sampleRate)
    val trebleFilter = BiquadFilter(sampleRate)

    // Pre-allocated internal processing buffer to guarantee zero allocation
    private var floatBuffer = FloatArray(2048)

    // Gain parameters
    var inputGainLinear: Float = 1.0f
        private set
    var inputGainDb: Float = 0.0f
        private set

    // Live Metering outputs (read by audio controller / UI)
    var currentRms: Float = 0.0f
        private set
    var currentPeakDb: Float = -100.0f
        private set
    var isClipping: Boolean = false
        private set

    val currentGainReductionDb: Float
        get() = compressorEngine.liveGainReductionDb

    // Clipping threshold: -0.5 dBFS
    // 10^(-0.5 / 20) ≈ 0.944f
    private val clippingThresholdLinear = 0.944f

    init {
        // Initialize EQ filters to flat (0dB)
        updateEq(0.0f, 0.0f, 0.0f)
    }

    fun setInputGainDb(db: Float) {
        inputGainDb = db.coerceIn(-24.0f, 12.0f)
        inputGainLinear = 10.0f.pow(inputGainDb / 20.0f)
    }

    fun updateAutoTune(
        enabled: Boolean,
        key: MusicalKey,
        scale: MusicalScale,
        amount: Float,
        speed: Float
    ) {
        autoTuneEngine.updateParameters(enabled, key, scale, amount, speed)
    }

    fun updateFullEq(gainsDb: FloatArray, enabled: Boolean = true) {
        equalizerEngine.updateAllGains(gainsDb, enabled)
    }

    fun updateCompressor(
        enabled: Boolean,
        thresholdDb: Float,
        ratio: Float,
        attackMs: Float,
        releaseMs: Float,
        makeupGainDb: Float
    ) {
        compressorEngine.updateParameters(enabled, thresholdDb, ratio, attackMs, releaseMs, makeupGainDb)
    }

    fun updateHarmonizer(
        enabled: Boolean,
        doublerMix: Float,
        harmonyMix: Float,
        mode: HarmonyMode
    ) {
        harmonizerEngine.updateParameters(enabled, doublerMix, harmonyMix, mode)
    }

    fun updateVoiceEffects(
        effect: VoiceEffectType,
        intensity: Float,
        parameter: Float
    ) {
        voiceEffectsEngine.updateParameters(effect, intensity, parameter)
    }

    fun updateEq(bassDb: Float, midDb: Float, trebleDb: Float) {
        bassFilter.configure(
            BiquadFilter.FilterType.LOW_SHELF,
            centerFreqHz = 250.0f,
            gainDb = bassDb.coerceIn(-12.0f, 12.0f),
            q = 0.707f
        )
        midFilter.configure(
            BiquadFilter.FilterType.PEAKING,
            centerFreqHz = 1000.0f,
            gainDb = midDb.coerceIn(-12.0f, 12.0f),
            q = 1.0f
        )
        trebleFilter.configure(
            BiquadFilter.FilterType.HIGH_SHELF,
            centerFreqHz = 6000.0f,
            gainDb = trebleDb.coerceIn(-12.0f, 12.0f),
            q = 0.707f
        )

        // Sync to 12-band graphic equalizer
        equalizerEngine.setBandGainDb(0, bassDb)
        equalizerEngine.setBandGainDb(1, bassDb)
        equalizerEngine.setBandGainDb(2, bassDb)
        equalizerEngine.setBandGainDb(3, bassDb * 0.6f)
        equalizerEngine.setBandGainDb(4, midDb * 0.6f)
        equalizerEngine.setBandGainDb(5, midDb)
        equalizerEngine.setBandGainDb(6, midDb)
        equalizerEngine.setBandGainDb(7, midDb)
        equalizerEngine.setBandGainDb(8, trebleDb * 0.6f)
        equalizerEngine.setBandGainDb(9, trebleDb)
        equalizerEngine.setBandGainDb(10, trebleDb)
        equalizerEngine.setBandGainDb(11, trebleDb)
    }

    fun updateNoiseGate(thresholdDb: Float) {
        noiseGate.setThresholdDb(thresholdDb)
    }

    fun updateReverb(decaySec: Float, wetRatio: Float, enabled: Boolean) {
        reverbEngine.updateParameters(decaySec, wetRatio, enabled)
    }

    fun updateDelay(timeMs: Float, feedback: Float, wetRatio: Float, enabled: Boolean) {
        delayEngine.updateParameters(timeMs, feedback, wetRatio, enabled)
    }

    /**
     * Process 16-bit PCM short array in-place or from inBuffer to outBuffer.
     * Guaranteed zero garbage collection allocations.
     */
    fun processPcm(
        inputSamples: ShortArray,
        outputSamples: ShortArray,
        offset: Int = 0,
        length: Int = inputSamples.size
    ) {
        if (floatBuffer.size < length) {
            floatBuffer = FloatArray(length + 512)
        }

        val gain = inputGainLinear
        var sumSquares = 0.0f
        var peak = 0.0f

        // 1. Convert to Float [-1.0, 1.0] and apply Input Gain Staging
        for (i in 0 until length) {
            val sample = (inputSamples[offset + i] / 32768.0f) * gain
            floatBuffer[i] = sample

            val absSample = abs(sample)
            if (absSample > peak) peak = absSample
            sumSquares += sample * sample
        }

        // Live Metering calculation
        val rms = sqrt(sumSquares / max(1, length))
        currentRms = rms.coerceIn(0.0f, 1.0f)
        currentPeakDb = if (peak > 1e-5f) 20.0f * log10(peak) else -100.0f
        isClipping = peak >= clippingThresholdLinear

        // 2. Software Noise Gate (Squelch)
        noiseGate.process(floatBuffer, 0, length)

        // 3. Real-Time AutoTune & Pitch Correction
        autoTuneEngine.process(floatBuffer, 0, length)

        // 4. 12-Band Studio Graphic Equalizer
        equalizerEngine.process(floatBuffer, 0, length)

        // 5. Studio Vocal Dynamics Compressor
        compressorEngine.process(floatBuffer, 0, length)

        // 6. Creative Voice Effects (Formant Shifter, Vocoder, Megaphone, Distortion)
        voiceEffectsEngine.process(floatBuffer, 0, length)

        // 7. Vocal Doubler & Pitch Harmonizer
        harmonizerEngine.process(floatBuffer, 0, length)

        // 8. Studio Delay / Echo
        delayEngine.process(floatBuffer, 0, length)

        // 9. Studio Reverb
        reverbEngine.process(floatBuffer, 0, length)

        // 10. Soft-Knee Limiter / Protection
        softLimiter.process(floatBuffer, 0, length)

        // 11. Convert back to 16-bit PCM output
        for (i in 0 until length) {
            val out = floatBuffer[i].coerceIn(-1.0f, 1.0f)
            outputSamples[offset + i] = (out * 32767.0f).toInt().toShort()
        }
    }

    fun reset() {
        noiseGate.reset()
        autoTuneEngine.reset()
        equalizerEngine.reset()
        compressorEngine.reset()
        voiceEffectsEngine.reset()
        harmonizerEngine.reset()
        bassFilter.reset()
        midFilter.reset()
        trebleFilter.reset()
        delayEngine.reset()
        reverbEngine.reset()
        softLimiter.reset()
        currentRms = 0.0f
        currentPeakDb = -100.0f
        isClipping = false
    }
}
