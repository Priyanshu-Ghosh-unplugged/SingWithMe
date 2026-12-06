package com.example.singwithme.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

enum class HarmonyMode(val displayName: String, val semitonesA: Float, val semitonesB: Float) {
    OFF("Off", 0.0f, 0.0f),
    HIGH_THIRD("High 3rd (+4st)", 4.0f, 0.0f),
    HIGH_FIFTH("High 5th (+7st)", 7.0f, 0.0f),
    OCTAVE_DOWN("Octave Down (-12st)", -12.0f, 0.0f),
    OCTAVE_UP("Octave Up (+12st)", 12.0f, 0.0f),
    DUET("Duet (+4st & -12st)", 4.0f, -12.0f)
}

/**
 * Real-time Vocal Doubler & Pitch Harmonizer.
 *
 * Provides:
 * 1. Studio Doubler: Modulated delay line (18-25ms) with subtle LFO micro-detuning.
 * 2. Pitch Harmonizer: Granular overlap-add pitch shifter generating diatonic/interval harmony voices.
 */
class HarmonizerEngine(
    val sampleRate: Float = 48000.0f
) {
    var isEnabled: Boolean = false
        private set
    var doublerMix: Float = 0.0f // 0.0 to 1.0
        private set
    var harmonyMix: Float = 0.0f // 0.0 to 1.0
        private set
    var harmonyMode: HarmonyMode = HarmonyMode.HIGH_THIRD
        private set

    // Doubler Delay Buffer (100ms max)
    private val doublerBufferSize = (sampleRate * 0.1f).toInt()
    private val doublerBuffer = FloatArray(doublerBufferSize)
    private var doublerWriteIndex = 0
    private var doublerLfoPhase = 0.0f
    private val doublerLfoInc = (2.0 * PI * 0.4 / sampleRate).toFloat() // 0.4 Hz subtle modulation

    // Granular Pitch Shifter for Harmonies
    private val grainWindowSize = 1024 // ~21.3ms at 48kHz
    private val grainBuffer = FloatArray(2048)
    private var grainWritePos = 0

    private var readPhaseA = 0.0f
    private var readPhaseB = 0.0f

    init {
        updateParameters(isEnabled, doublerMix, harmonyMix, harmonyMode)
    }

    fun updateParameters(
        enabled: Boolean,
        doubler: Float,
        harmony: Float,
        mode: HarmonyMode
    ) {
        isEnabled = enabled
        doublerMix = doubler.coerceIn(0.0f, 1.0f)
        harmonyMix = harmony.coerceIn(0.0f, 1.0f)
        harmonyMode = mode
    }

    fun process(buffer: FloatArray, offset: Int = 0, length: Int = buffer.size) {
        if (!isEnabled || (doublerMix <= 0.01f && (harmonyMix <= 0.01f || harmonyMode == HarmonyMode.OFF))) {
            return
        }

        val dMix = doublerMix
        val hMix = harmonyMix
        val mode = harmonyMode
        val pitchRatioA = 2.0f.pow(mode.semitonesA / 12.0f)
        val pitchRatioB = if (mode.semitonesB != 0.0f) 2.0f.pow(mode.semitonesB / 12.0f) else 1.0f
        val hasVoiceB = mode.semitonesB != 0.0f

        val dBuf = doublerBuffer
        val dSize = doublerBufferSize
        val gBuf = grainBuffer
        val gSize = grainBuffer.size
        val wSize = grainWindowSize

        for (i in offset until (offset + length)) {
            val dry = buffer[i]

            // 1. Write to buffers
            dBuf[doublerWriteIndex] = dry
            gBuf[grainWritePos] = dry

            // 2. Compute Doubler Sample with LFO-modulated delay (18ms to 26ms)
            doublerLfoPhase += doublerLfoInc
            if (doublerLfoPhase > 2.0f * PI) doublerLfoPhase -= (2.0f * PI.toFloat())
            val lfo = sin(doublerLfoPhase)
            val currentDelaySamples = (0.022f + lfo * 0.004f) * sampleRate // ~18ms to 26ms
            var dReadPos = doublerWriteIndex - currentDelaySamples
            if (dReadPos < 0) dReadPos += dSize
            val dReadIdx0 = dReadPos.toInt() % dSize
            val dReadIdx1 = (dReadIdx0 + 1) % dSize
            val dFrac = dReadPos - dReadPos.toInt()
            val doublerSample = dBuf[dReadIdx0] * (1.0f - dFrac) + dBuf[dReadIdx1] * dFrac

            doublerWriteIndex = (doublerWriteIndex + 1) % dSize

            // 3. Compute Granular Harmony Sample(s)
            var harmonySample = 0.0f
            if (hMix > 0.01f && mode != HarmonyMode.OFF) {
                // Voice A
                readPhaseA += pitchRatioA
                if (readPhaseA >= wSize) readPhaseA -= wSize
                val readPosA1 = (grainWritePos - wSize + readPhaseA.toInt() + gSize) % gSize
                val readPosA2 = (grainWritePos - wSize + ((readPhaseA.toInt() + wSize / 2) % wSize) + gSize) % gSize

                // Overlapping crossfade windows (Hann window)
                val winA1 = 0.5f * (1.0f - cos(2.0f * PI.toFloat() * (readPhaseA / wSize)))
                val winA2 = 0.5f * (1.0f - cos(2.0f * PI.toFloat() * (((readPhaseA + wSize / 2f) % wSize) / wSize)))
                val voiceA = gBuf[readPosA1] * winA1 + gBuf[readPosA2] * winA2

                if (hasVoiceB) {
                    readPhaseB += pitchRatioB
                    if (readPhaseB >= wSize) readPhaseB -= wSize
                    val readPosB1 = (grainWritePos - wSize + readPhaseB.toInt() + gSize) % gSize
                    val readPosB2 = (grainWritePos - wSize + ((readPhaseB.toInt() + wSize / 2) % wSize) + gSize) % gSize
                    val winB1 = 0.5f * (1.0f - cos(2.0f * PI.toFloat() * (readPhaseB / wSize)))
                    val winB2 = 0.5f * (1.0f - cos(2.0f * PI.toFloat() * (((readPhaseB + wSize / 2f) % wSize) / wSize)))
                    val voiceB = gBuf[readPosB1] * winB1 + gBuf[readPosB2] * winB2
                    harmonySample = (voiceA + voiceB) * 0.5f
                } else {
                    harmonySample = voiceA
                }
            }

            grainWritePos = (grainWritePos + 1) % gSize

            // 4. Combine Dry + Doubler + Harmony
            val out = dry + (doublerSample * dMix * 0.65f) + (harmonySample * hMix * 0.70f)
            buffer[i] = out
        }
    }

    fun reset() {
        doublerBuffer.fill(0.0f)
        grainBuffer.fill(0.0f)
        doublerWriteIndex = 0
        grainWritePos = 0
        readPhaseA = 0.0f
        readPhaseB = 0.0f
    }
}
