package com.example.singwithme.dsp

/**
 * 12-Channel Studio Vocal Equalizer.
 *
 * Covers the entire vocal & audible spectrum:
 * Band 0:  32 Hz (Sub Rumble Cut) - Low Shelf
 * Band 1:  62 Hz (Sub Bass / Kick Punch) - Peaking
 * Band 2:  115 Hz (Bass Warmth) - Peaking
 * Band 3:  250 Hz (Vocal Body / Low-Mid) - Peaking
 * Band 4:  450 Hz (Boxiness / Mud Control) - Peaking
 * Band 5:  630 Hz (Vocal Clarity) - Peaking
 * Band 6:  1.25 kHz (Core Articulation) - Peaking
 * Band 7:  2.70 kHz (Presence & Projection) - Peaking
 * Band 8:  5.30 kHz (Consonants / High-Mid Bite) - Peaking
 * Band 9:  7.50 kHz (Sibilance Control) - Peaking
 * Band 10: 13.00 kHz (Brilliance & Sheen) - Peaking
 * Band 11: 16.00 kHz (Silky Studio Air) - High Shelf
 */
class EqualizerEngine(
    val sampleRate: Float = 48000.0f
) {
    companion object {
        const val NUM_BANDS = 12
        val BAND_FREQUENCIES_HZ = floatArrayOf(
            32.0f,
            62.0f,
            115.0f,
            250.0f,
            450.0f,
            630.0f,
            1250.0f,
            2700.0f,
            5300.0f,
            7500.0f,
            13000.0f,
            16000.0f
        )
        val BAND_LABELS = arrayOf(
            "32 Hz",
            "62 Hz",
            "115 Hz",
            "250 Hz",
            "450 Hz",
            "630 Hz",
            "1.25 kHz",
            "2.70 kHz",
            "5.30 kHz",
            "7.50 kHz",
            "13.00 kHz",
            "16.00 kHz"
        )
        val BAND_DESCRIPTIONS = arrayOf(
            "Sub Bass",
            "Bass Punch",
            "Warmth",
            "Body",
            "De-Mud",
            "Clarity",
            "Core",
            "Presence",
            "Bite",
            "Crisp",
            "Brilliance",
            "Air"
        )
    }

    private val filters = Array(NUM_BANDS) { BiquadFilter(sampleRate) }
    private val gainsDb = FloatArray(NUM_BANDS) { 0.0f }
    var isEnabled: Boolean = true
        private set

    init {
        updateAllGains(FloatArray(NUM_BANDS) { 0.0f })
    }

    fun setBandGainDb(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0 until NUM_BANDS) return
        val clamped = gainDb.coerceIn(-12.0f, 12.0f)
        gainsDb[bandIndex] = clamped
        configureFilter(bandIndex)
    }

    fun getBandGainDb(bandIndex: Int): Float {
        return if (bandIndex in 0 until NUM_BANDS) gainsDb[bandIndex] else 0.0f
    }

    fun getAllGainsDb(): FloatArray {
        return gainsDb.copyOf()
    }

    fun updateAllGains(newGains: FloatArray, enabled: Boolean = true) {
        isEnabled = enabled
        for (i in 0 until NUM_BANDS) {
            val g = if (i < newGains.size) newGains[i] else 0.0f
            gainsDb[i] = g.coerceIn(-12.0f, 12.0f)
            configureFilter(i)
        }
    }

    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
    }

    private fun configureFilter(index: Int) {
        val freq = BAND_FREQUENCIES_HZ[index]
        val gain = gainsDb[index]
        when (index) {
            0 -> filters[index].configure(
                BiquadFilter.FilterType.LOW_SHELF,
                centerFreqHz = freq,
                gainDb = gain,
                q = 0.707f
            )
            NUM_BANDS - 1 -> filters[index].configure(
                BiquadFilter.FilterType.HIGH_SHELF,
                centerFreqHz = freq,
                gainDb = gain,
                q = 0.707f
            )
            else -> filters[index].configure(
                BiquadFilter.FilterType.PEAKING,
                centerFreqHz = freq,
                gainDb = gain,
                q = 1.2f
            )
        }
    }

    fun process(buffer: FloatArray, offset: Int = 0, length: Int = buffer.size) {
        if (!isEnabled) return

        for (i in 0 until NUM_BANDS) {
            // Optimization: Skip filter processing if gain is essentially flat 0dB
            if (kotlin.math.abs(gainsDb[i]) > 0.05f) {
                filters[i].processBuffer(buffer, offset, length)
            }
        }
    }

    fun reset() {
        for (f in filters) {
            f.reset()
        }
    }
}
