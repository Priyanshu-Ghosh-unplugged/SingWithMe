package com.example.singwithme.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh

enum class VoiceEffectType(val displayName: String, val icon: String) {
    NONE("Clean", "✨"),
    FORMANT("Formant Shift", "🗣️"),
    VOCODER("Robot / Vocoder", "🤖"),
    MEGAPHONE("Megaphone / Lo-Fi", "📢"),
    DISTORTION("Overdrive / Saturation", "🔥")
}

/**
 * Creative Vocal Effects Engine.
 *
 * Implements real-time vocal modulations:
 * 1. Formant Shifter (Vocal tract length / Throat resonance from deep monster to bright anime/chipmunk).
 * 2. Vocoder / Robotizer (Carrier wave envelope modulation).
 * 3. Megaphone / Lo-Fi (Resonant bandpass telephone filter with subtle grit).
 * 4. Distortion / Saturation (Warm harmonic overdrive with cubic soft clipping).
 */
class VoiceEffectsEngine(
    val sampleRate: Float = 48000.0f
) {
    var activeEffect: VoiceEffectType = VoiceEffectType.NONE
        private set
    var intensity: Float = 0.8f // 0.0 to 1.0
        private set
    var parameter: Float = 0.5f // Effect-specific parameter (0.0 to 1.0)
        private set

    // --- Formant Filter Bank ---
    private val formantFilter1 = BiquadFilter(sampleRate)
    private val formantFilter2 = BiquadFilter(sampleRate)
    private val formantFilter3 = BiquadFilter(sampleRate)

    // --- Megaphone Filters ---
    private val megaphoneHpf = BiquadFilter(sampleRate)
    private val megaphoneLpf = BiquadFilter(sampleRate)
    private val megaphonePeak = BiquadFilter(sampleRate)

    // --- Vocoder Carrier Oscillator ---
    private var vocoderPhase = 0.0f
    private var vocoderEnvelope = 0.0f

    init {
        // Initialize Megaphone filters
        megaphoneHpf.configure(BiquadFilter.FilterType.HIGH_PASS, 450.0f, q = 0.707f)
        megaphoneLpf.configure(BiquadFilter.FilterType.LOW_PASS, 3400.0f, q = 0.707f)
        megaphonePeak.configure(BiquadFilter.FilterType.PEAKING, 1800.0f, gainDb = 8.0f, q = 2.0f)

        updateParameters(activeEffect, intensity, parameter)
    }

    fun updateParameters(
        effect: VoiceEffectType,
        effectIntensity: Float,
        param: Float
    ) {
        activeEffect = effect
        intensity = effectIntensity.coerceIn(0.0f, 1.0f)
        parameter = param.coerceIn(0.0f, 1.0f)

        if (activeEffect == VoiceEffectType.FORMANT) {
            // parameter: 0.0 = Deep Monster / Chest, 0.5 = Neutral, 1.0 = Bright / Chipmunk
            val shiftRatio = 0.65f + parameter * 0.90f // 0.65 to 1.55
            formantFilter1.configure(
                BiquadFilter.FilterType.PEAKING,
                centerFreqHz = (600.0f * shiftRatio).coerceIn(150.0f, 4000.0f),
                gainDb = 7.0f,
                q = 2.5f
            )
            formantFilter2.configure(
                BiquadFilter.FilterType.PEAKING,
                centerFreqHz = (1600.0f * shiftRatio).coerceIn(300.0f, 8000.0f),
                gainDb = 6.0f,
                q = 3.0f
            )
            formantFilter3.configure(
                BiquadFilter.FilterType.PEAKING,
                centerFreqHz = (2800.0f * shiftRatio).coerceIn(600.0f, 12000.0f),
                gainDb = 5.0f,
                q = 3.5f
            )
        }
    }

    fun process(buffer: FloatArray, offset: Int = 0, length: Int = buffer.size) {
        if (activeEffect == VoiceEffectType.NONE || intensity <= 0.01f) {
            return
        }

        val mix = intensity

        when (activeEffect) {
            VoiceEffectType.FORMANT -> {
                // Apply 3-stage formant filter bank with dry/wet crossfade
                for (i in offset until (offset + length)) {
                    val dry = buffer[i]
                    var wet = dry
                    wet = formantFilter1.processSample(wet)
                    wet = formantFilter2.processSample(wet)
                    wet = formantFilter3.processSample(wet)
                    buffer[i] = dry * (1.0f - mix) + wet * mix
                }
            }

            VoiceEffectType.VOCODER -> {
                // Carrier wave frequency: 90Hz to 240Hz robot tone
                val carrierFreq = 90.0f + parameter * 150.0f
                val phaseInc = (2.0 * PI * carrierFreq / sampleRate).toFloat()

                for (i in offset until (offset + length)) {
                    val dry = buffer[i]
                    val absDry = abs(dry)

                    // Fast envelope follower
                    vocoderEnvelope = 0.95f * vocoderEnvelope + 0.05f * absDry

                    // Sawtooth carrier wave with harmonic rich edges
                    vocoderPhase += phaseInc
                    if (vocoderPhase > 2.0f * PI) vocoderPhase -= 2.0f * PI.toFloat()
                    val carrier = (vocoderPhase / PI.toFloat()) - 1.0f

                    // Ring modulated + envelope multiplied robot signal
                    val wet = carrier * vocoderEnvelope * 1.8f + (dry * carrier * 0.4f)
                    buffer[i] = dry * (1.0f - mix) + wet * mix
                }
            }

            VoiceEffectType.MEGAPHONE -> {
                for (i in offset until (offset + length)) {
                    val dry = buffer[i]
                    var wet = dry
                    wet = megaphoneHpf.processSample(wet)
                    wet = megaphonePeak.processSample(wet)
                    wet = megaphoneLpf.processSample(wet)

                    // Asymmetric soft distortion for megaphone horn driver saturation
                    val drive = 1.8f + parameter * 3.5f
                    wet = tanh(wet * drive) * 0.85f

                    buffer[i] = dry * (1.0f - mix) + wet * mix
                }
            }

            VoiceEffectType.DISTORTION -> {
                val drive = 1.5f + parameter * 6.5f // 1.5 to 8.0 drive

                for (i in offset until (offset + length)) {
                    val dry = buffer[i]
                    val x = dry * drive
                    // Cubic polynomial soft clipper: f(x) = x - x^3 / 3
                    val clipped = if (x > 1.2f) {
                        0.75f
                    } else if (x < -1.2f) {
                        -0.75f
                    } else {
                        x - (x * x * x) / 3.0f
                    }
                    val wet = clipped * 0.70f
                    buffer[i] = dry * (1.0f - mix) + wet * mix
                }
            }

            VoiceEffectType.NONE -> {}
        }
    }

    fun reset() {
        formantFilter1.reset()
        formantFilter2.reset()
        formantFilter3.reset()
        megaphoneHpf.reset()
        megaphoneLpf.reset()
        megaphonePeak.reset()
        vocoderPhase = 0.0f
        vocoderEnvelope = 0.0f
    }
}
