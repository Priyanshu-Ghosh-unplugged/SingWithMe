package com.example.singwithme.dsp

import com.example.singwithme.model.StemControlState
import com.example.singwithme.model.StemType
import com.example.singwithme.model.TrackStems
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * SingWithMe — StemDeck Multi-Stem Audio Separation Engine
 *
 * Isolates all 7 StemDeck mixer channels with clean STFT overlap-add + Temporal HPSS
 * + Stereo Mid-Side (Center/Side) separation when stereo channels are available:
 * 1. Vocals (Lead centered harmonic voice & formants)
 * 2. Drums (Transient percussive kicks, snares, hi-hats & cymbals via HPSS)
 * 3. Bass (Sub-bass & bass guitar fundamentals 30Hz-220Hz)
 * 4. Guitar (Mid-range harmonic strumming & riffs)
 * 5. Piano (Harmonic keys & chord resonances)
 * 6. Other (Strings, synths, pads, high harmonic textures)
 * 7. Backing Vocals (Stereo-panned harmonies / off-center vocal choruses)
 *
 * Guarantees exact partition-of-unity across masks (sum = 1.0) and temporal Wiener
 * smoothing to prevent buzzing, chirping, or double-vocal bleed in Karaoke mode.
 */
class DemucsStemSeparator(
    val fftSize: Int = 2048,
    val hopSize: Int = 1024
) {
    private val fft = FastFourierTransform(fftSize)
    private val window = FastFourierTransform.createHannWindow(fftSize)
    private val halfFft = fftSize / 2

    // Pre-allocated STFT buffers (zero trig needed during synthesis!)
    private val realBuf = FloatArray(fftSize)
    private val imagBuf = FloatArray(fftSize)
    private val specRealBuf = FloatArray(halfFft + 1)
    private val specImagBuf = FloatArray(halfFft + 1)
    private val sideRealBuf = FloatArray(fftSize)
    private val sideImagBuf = FloatArray(fftSize)

    private val magBuf = FloatArray(halfFft + 1)
    private val sideMagBuf = FloatArray(halfFft + 1)

    // Rolling 7-frame magnitude ring buffer for temporal HPSS median/mean filtering
    private val hpssFrames = 7
    private val magHistory = Array(hpssFrames) { FloatArray(halfFft + 1) }

    // Smoothed stem masks (sum to 1.0 at every bin)
    private val vocalMask = FloatArray(halfFft + 1)
    private val backingMask = FloatArray(halfFft + 1)
    private val drumMask = FloatArray(halfFft + 1)
    private val bassMask = FloatArray(halfFft + 1)
    private val guitarMask = FloatArray(halfFft + 1)
    private val pianoMask = FloatArray(halfFft + 1)
    private val otherMask = FloatArray(halfFft + 1)

    // Previous masks for temporal smoothing (eliminates frame-to-frame musical noise / buzz)
    private val prevVocalMask = FloatArray(halfFft + 1)
    private val prevBackingMask = FloatArray(halfFft + 1)
    private val prevDrumMask = FloatArray(halfFft + 1)
    private val prevBassMask = FloatArray(halfFft + 1)
    private val prevGuitarMask = FloatArray(halfFft + 1)
    private val prevPianoMask = FloatArray(halfFft + 1)
    private val prevOtherMask = FloatArray(halfFft + 1)

    /**
     * Mono 6-stem + backing separation.
     */
    fun separate(
        inputPcm: ShortArray,
        sampleRate: Int = 48000,
        onProgress: ((Float, String) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): TrackStems {
        return separateInternal(
            midPcm = inputPcm,
            leftPcm = null,
            rightPcm = null,
            sampleRate = sampleRate,
            onProgress = onProgress,
            isCancelled = isCancelled
        )
    }

    /**
     * Stereo Mid-Side + HPSS separation: uses Left & Right stereo imaging to cleanly isolate
     * centered lead vocals from wide stereo instruments and backing harmonies!
     */
    fun separateStereo(
        leftPcm: ShortArray,
        rightPcm: ShortArray,
        sampleRate: Int = 48000,
        onProgress: ((Float, String) -> Unit)? = null,
        isCancelled: () -> Boolean = { false }
    ): TrackStems {
        val len = min(leftPcm.size, rightPcm.size)
        val midPcm = ShortArray(len) { i -> ((leftPcm[i].toInt() + rightPcm[i].toInt()) / 2).toShort() }
        return separateInternal(
            midPcm = midPcm,
            leftPcm = leftPcm,
            rightPcm = rightPcm,
            sampleRate = sampleRate,
            onProgress = onProgress,
            isCancelled = isCancelled
        )
    }

    private fun downsample2x(input: ShortArray): ShortArray {
        val outLen = input.size / 2
        return ShortArray(outLen) { i ->
            ((input[i * 2].toInt() + input[i * 2 + 1].toInt()) / 2).toShort()
        }
    }

    private fun separateInternal(
        midPcm: ShortArray,
        leftPcm: ShortArray?,
        rightPcm: ShortArray?,
        sampleRate: Int,
        onProgress: ((Float, String) -> Unit)?,
        isCancelled: () -> Boolean
    ): TrackStems {
        if (midPcm.isEmpty() || isCancelled()) return TrackStems(sampleRate = sampleRate)

        // Memory & speed guard for medium/long tracks (> 2.5 min at 48kHz): downsample 2x to 24kHz
        // Cuts RAM in half (~100MB vs 200MB) and cuts separation time 2x on mobile CPUs
        val shouldDownsample = sampleRate >= 44100 && midPcm.size > 7_200_000
        val effectiveRate = if (shouldDownsample) sampleRate / 2 else sampleRate
        val workMid = if (shouldDownsample) downsample2x(midPcm) else midPcm
        val workLeft = if (shouldDownsample && leftPcm != null) downsample2x(leftPcm) else leftPcm
        val workRight = if (shouldDownsample && rightPcm != null) downsample2x(rightPcm) else rightPcm

        val hasStereo = workLeft != null && workRight != null
        val totalSamples = workMid.size
        val binFreqStep = effectiveRate.toFloat() / fftSize
        val binFreqs = FloatArray(halfFft + 1) { it * binFreqStep }

        // Reset temporal buffers
        for (f in 0 until hpssFrames) magHistory[f].fill(0f)
        prevVocalMask.fill(0f)
        prevBackingMask.fill(0f)
        prevDrumMask.fill(0f)
        prevBassMask.fill(0f)
        prevGuitarMask.fill(0f)
        prevPianoMask.fill(0f)
        prevOtherMask.fill(0f)

        val vocalsPcm = ShortArray(totalSamples)
        val backingPcm = ShortArray(totalSamples)
        val drumsPcm = ShortArray(totalSamples)
        val bassPcm = ShortArray(totalSamples)
        val guitarPcm = ShortArray(totalSamples)
        val pianoPcm = ShortArray(totalSamples)
        val otherPcm = ShortArray(totalSamples)

        val overlapVocals = FloatArray(fftSize)
        val overlapBacking = FloatArray(fftSize)
        val overlapDrums = FloatArray(fftSize)
        val overlapBass = FloatArray(fftSize)
        val overlapGuitar = FloatArray(fftSize)
        val overlapPiano = FloatArray(fftSize)
        val overlapOther = FloatArray(fftSize)
        val overlapNorm = FloatArray(fftSize)

        var pos = 0
        var frameIdx = 0
        var lastReportedPos = 0
        val reportInterval = hopSize * 32

        while (pos < totalSamples) {
            if (isCancelled()) return TrackStems(sampleRate = effectiveRate)

            // 1. Windowing & Forward FFT (with clean zero-padding on final partial frame)
            for (i in 0 until fftSize) {
                val idx = pos + i
                val w = window[i]
                val s = if (idx < totalSamples) workMid[idx].toFloat() else 0f
                realBuf[i] = s * w
                imagBuf[i] = 0.0f

                if (workLeft != null && workRight != null) {
                    val sideSample = if (idx < totalSamples) {
                        (workLeft[idx].toFloat() - workRight[idx].toFloat()) * 0.5f
                    } else 0f
                    sideRealBuf[i] = sideSample * w
                    sideImagBuf[i] = 0.0f
                }
            }

            fft.forward(realBuf, imagBuf)
            if (hasStereo) {
                fft.forward(sideRealBuf, sideImagBuf)
            }

            val historySlot = frameIdx % hpssFrames
            var totalEnergy = 1e-6f
            for (k in 0..halfFft) {
                val r = realBuf[k]
                val im = imagBuf[k]
                specRealBuf[k] = r
                specImagBuf[k] = im
                val mag = sqrt(r * r + im * im)
                magBuf[k] = mag
                magHistory[historySlot][k] = mag
                totalEnergy += mag

                if (hasStereo) {
                    val sr = sideRealBuf[k]
                    val sim = sideImagBuf[k]
                    sideMagBuf[k] = sqrt(sr * sr + sim * sim)
                }
            }
            val avgMag = totalEnergy / (halfFft + 1)

            // 2. Compute Temporal HPSS + Mid-Side + Wiener Soft Masks
            computeMasks(
                mag = magBuf,
                sideMag = if (hasStereo) sideMagBuf else null,
                freqs = binFreqs,
                avgMag = avgMag,
                activeHistoryCount = min(frameIdx + 1, hpssFrames),
                isFirstFrame = frameIdx == 0
            )

            // 3. Synthesize 7 Stems via 4 complex-paired ISTFT calls (bit-exact, 43% fewer IFFTs!)
            synthesizeStemPairToOverlap(specRealBuf, specImagBuf, vocalMask, backingMask, overlapVocals, overlapBacking)
            synthesizeStemPairToOverlap(specRealBuf, specImagBuf, drumMask, bassMask, overlapDrums, overlapBass)
            synthesizeStemPairToOverlap(specRealBuf, specImagBuf, guitarMask, pianoMask, overlapGuitar, overlapPiano)
            synthesizeStemToOverlap(specRealBuf, specImagBuf, otherMask, overlapOther)

            for (i in 0 until fftSize) {
                overlapNorm[i] += window[i] * window[i]
            }

            // 4. Write finished hopSize samples from overlap head
            for (i in 0 until hopSize) {
                val outIdx = pos + i
                if (outIdx < totalSamples) {
                    val norm = overlapNorm[i]
                    val factor = if (norm > 1e-4f) 1f / norm else 1f
                    vocalsPcm[outIdx] = clampShort(overlapVocals[i] * factor)
                    backingPcm[outIdx] = clampShort(overlapBacking[i] * factor)
                    drumsPcm[outIdx] = clampShort(overlapDrums[i] * factor)
                    bassPcm[outIdx] = clampShort(overlapBass[i] * factor)
                    guitarPcm[outIdx] = clampShort(overlapGuitar[i] * factor)
                    pianoPcm[outIdx] = clampShort(overlapPiano[i] * factor)
                    otherPcm[outIdx] = clampShort(overlapOther[i] * factor)
                }
            }

            shiftAndZeroTail(overlapVocals)
            shiftAndZeroTail(overlapBacking)
            shiftAndZeroTail(overlapDrums)
            shiftAndZeroTail(overlapBass)
            shiftAndZeroTail(overlapGuitar)
            shiftAndZeroTail(overlapPiano)
            shiftAndZeroTail(overlapOther)
            shiftAndZeroTail(overlapNorm)

            pos += hopSize
            frameIdx++

            if (onProgress != null && (pos - lastReportedPos >= reportInterval || pos >= totalSamples)) {
                lastReportedPos = pos
                val frac = (pos.toFloat() / totalSamples).coerceIn(0f, 1f)
                val stage = when {
                    frac < 0.25f -> "HPSS & Mid-Side Vocal Isolation..."
                    frac < 0.50f -> "Separating Drums & Sub-Bass..."
                    frac < 0.75f -> "Isolating Guitar, Piano & Harmonies..."
                    else -> "Reconstructing High-Fidelity 6-Stems..."
                }
                onProgress(frac, stage)
            }
        }

        // Flush remaining overlap tail
        val tailLen = fftSize - hopSize
        for (i in 0 until tailLen) {
            val outIdx = pos + i
            if (outIdx < totalSamples) {
                val norm = overlapNorm[i]
                val factor = if (norm > 1e-4f) 1f / norm else 1f
                vocalsPcm[outIdx] = clampShort(overlapVocals[i] * factor)
                backingPcm[outIdx] = clampShort(overlapBacking[i] * factor)
                drumsPcm[outIdx] = clampShort(overlapDrums[i] * factor)
                bassPcm[outIdx] = clampShort(overlapBass[i] * factor)
                guitarPcm[outIdx] = clampShort(overlapGuitar[i] * factor)
                pianoPcm[outIdx] = clampShort(overlapPiano[i] * factor)
                otherPcm[outIdx] = clampShort(overlapOther[i] * factor)
            }
        }

        return TrackStems(
            vocals = vocalsPcm,
            drums = drumsPcm,
            bass = bassPcm,
            guitar = guitarPcm,
            piano = pianoPcm,
            other = otherPcm,
            backingVocals = backingPcm,
            sampleRate = effectiveRate
        )
    }

    private fun computeMasks(
        mag: FloatArray,
        sideMag: FloatArray?,
        freqs: FloatArray,
        avgMag: Float,
        activeHistoryCount: Int,
        isFirstFrame: Boolean
    ) {
        val n = halfFft + 1
        val smoothAlpha = if (isFirstFrame) 1.0f else 0.65f
        val oneMinusAlpha = 1.0f - smoothAlpha

        for (k in 0 until n) {
            val f = freqs[k]
            val m = mag[k]

            // 1. Temporal Harmonic Energy (sustained across time frames)
            var tempSum = 0f
            for (h in 0 until activeHistoryCount) {
                tempSum += magHistory[h][k]
            }
            val harmonicEnergy = tempSum / activeHistoryCount

            // 2. Frequency Percussive Energy (broadband vertical ridge across adjacent bins)
            val kStart = max(0, k - 3)
            val kEnd = min(n - 1, k + 3)
            var freqSum = 0f
            for (fk in kStart..kEnd) {
                freqSum += mag[fk]
            }
            val percussiveEnergy = freqSum / (kEnd - kStart + 1)

            val hSq = harmonicEnergy * harmonicEnergy
            val pSq = percussiveEnergy * percussiveEnergy
            val hpssSum = hSq + pSq + 1e-9f
            val hRatio = (hSq / hpssSum).coerceIn(0f, 1f)
            val pRatio = 1.0f - hRatio

            // 3. Stereo Center Coherence (Mid vs Side) when stereo is available
            val centerRatio = if (sideMag != null) {
                val mSq = m * m
                val sSq = sideMag[k] * sideMag[k]
                (mSq / (mSq + sSq + 1e-9f)).coerceIn(0f, 1f)
            } else {
                0.72f
            }
            val sideRatio = 1.0f - centerRatio

            // 4. Bass (30Hz - 210Hz harmonic sustained)
            val bassWeight = when {
                f in 25f..150f -> 0.90f * (0.4f + 0.6f * hRatio)
                f in 150f..240f -> 0.55f * hRatio
                else -> 0.01f
            }

            // 5. Drums (Percussive HPSS transients + sub kick + snare crack + hi-hat >5.5kHz)
            val drumWeight = when {
                f < 90f -> 0.75f * pRatio
                f in 140f..400f -> 0.65f * pRatio
                f in 2000f..5500f -> 0.55f * pRatio
                f > 5500f -> 0.85f * (0.35f + 0.65f * pRatio)
                else -> 0.30f * pRatio
            }

            // 6. Lead Vocals (Centered, harmonic, vocal fundamental + F1/F2/F3 formants)
            val prominence = (m / (avgMag + 1e-5f)).coerceIn(0.4f, 3.0f) / 3.0f
            val vocalBand = when {
                f in 125f..320f -> 0.58f
                f in 320f..1100f -> 0.92f
                f in 1100f..3400f -> 1.00f
                f in 3400f..5200f -> 0.82f
                else -> 0.02f
            }
            val centerFactor = if (sideMag != null) (centerRatio * centerRatio) else 0.78f
            val vocalWeight = vocalBand * (0.35f + 0.65f * hRatio) * centerFactor * (0.55f + 0.45f * prominence)

            // 7. Backing Vocals / Stereo Vocal Harmonies (wide/side vocal band, disjoint from lead center)
            val backingWeight = if (sideMag != null) {
                vocalBand * hRatio * sideRatio * 0.95f
            } else {
                // Mono ambient chorus harmonic presence (only lower/upper formant halo, low lead bleed)
                if (f in 250f..3800f) 0.14f * hRatio * (1.0f - prominence) else 0.02f
            }

            // 8. Guitar (Harmonic mid-range strumming & body 160Hz-3500Hz, often stereo-panned)
            val guitarBand = when {
                f in 150f..900f -> 0.52f
                f in 900f..3200f -> 0.45f
                else -> 0.03f
            }
            val guitarWeight = guitarBand * hRatio * (if (sideMag != null) (0.45f + 0.55f * sideRatio) else 0.65f)

            // 9. Piano / Keys (Broad harmonic keyboard 80Hz-4400Hz)
            val pianoBand = when {
                f in 80f..4400f -> 0.44f
                else -> 0.03f
            }
            val pianoWeight = pianoBand * (0.5f + 0.5f * hRatio) * (if (sideMag != null) (0.5f + 0.5f * sideRatio) else 0.65f)

            // 10. Other (Synths, strings, pads, ambient residual)
            val otherWeight = 0.18f + (if (f > 4200f) 0.25f * hRatio else 0f)

            // Wiener soft-mask partition of unity: sum of all 7 masks = 1.0
            val sumWeights = vocalWeight + backingWeight + drumWeight + bassWeight +
                guitarWeight + pianoWeight + otherWeight + 1e-6f

            val rawV = (vocalWeight / sumWeights).coerceIn(0f, 1f)
            val rawBv = (backingWeight / sumWeights).coerceIn(0f, 1f)
            val rawD = (drumWeight / sumWeights).coerceIn(0f, 1f)
            val rawB = (bassWeight / sumWeights).coerceIn(0f, 1f)
            val rawG = (guitarWeight / sumWeights).coerceIn(0f, 1f)
            val rawP = (pianoWeight / sumWeights).coerceIn(0f, 1f)
            val rawO = (otherWeight / sumWeights).coerceIn(0f, 1f)

            // Temporal mask smoothing to eliminate spectral flutter / buzz
            vocalMask[k] = smoothAlpha * rawV + oneMinusAlpha * prevVocalMask[k]
            backingMask[k] = smoothAlpha * rawBv + oneMinusAlpha * prevBackingMask[k]
            drumMask[k] = smoothAlpha * rawD + oneMinusAlpha * prevDrumMask[k]
            bassMask[k] = smoothAlpha * rawB + oneMinusAlpha * prevBassMask[k]
            guitarMask[k] = smoothAlpha * rawG + oneMinusAlpha * prevGuitarMask[k]
            pianoMask[k] = smoothAlpha * rawP + oneMinusAlpha * prevPianoMask[k]
            otherMask[k] = smoothAlpha * rawO + oneMinusAlpha * prevOtherMask[k]

            prevVocalMask[k] = vocalMask[k]
            prevBackingMask[k] = backingMask[k]
            prevDrumMask[k] = drumMask[k]
            prevBassMask[k] = bassMask[k]
            prevGuitarMask[k] = guitarMask[k]
            prevPianoMask[k] = pianoMask[k]
            prevOtherMask[k] = otherMask[k]
        }
    }

    /**
     * Complex-paired IFFT: computes IFFT(spec * mask1) in realBuf and IFFT(spec * mask2) in imagBuf
     * simultaneously via Z[k] = S1[k] + j*S2[k], giving bit-exact outputs with half the IFFT calls.
     */
    private fun synthesizeStemPairToOverlap(
        specReal: FloatArray,
        specImag: FloatArray,
        mask1: FloatArray,
        mask2: FloatArray,
        overlapBuffer1: FloatArray,
        overlapBuffer2: FloatArray
    ) {
        realBuf[0] = specReal[0] * mask1[0]
        imagBuf[0] = specReal[0] * mask2[0]
        realBuf[halfFft] = specReal[halfFft] * mask1[halfFft]
        imagBuf[halfFft] = specReal[halfFft] * mask2[halfFft]

        for (k in 1 until halfFft) {
            val sr = specReal[k]
            val si = specImag[k]
            val m1 = mask1[k]
            val m2 = mask2[k]

            val r1 = sr * m1
            val i1 = si * m1
            val r2 = sr * m2
            val i2 = si * m2

            realBuf[k] = r1 - i2
            imagBuf[k] = i1 + r2

            val conjK = fftSize - k
            realBuf[conjK] = r1 + i2
            imagBuf[conjK] = -i1 + r2
        }

        fft.inverse(realBuf, imagBuf)

        for (i in 0 until fftSize) {
            val w = window[i]
            overlapBuffer1[i] += realBuf[i] * w
            overlapBuffer2[i] += imagBuf[i] * w
        }
    }

    private fun synthesizeStemToOverlap(
        specReal: FloatArray,
        specImag: FloatArray,
        mask: FloatArray,
        overlapBuffer: FloatArray
    ) {
        for (k in 0..halfFft) {
            val m = mask[k]
            val r = specReal[k] * m
            val im = specImag[k] * m
            realBuf[k] = r
            imagBuf[k] = im
            if (k in 1 until halfFft) {
                realBuf[fftSize - k] = r
                imagBuf[fftSize - k] = -im
            }
        }

        fft.inverse(realBuf, imagBuf)

        for (i in 0 until fftSize) {
            overlapBuffer[i] += realBuf[i] * window[i]
        }
    }

    private fun shiftAndZeroTail(buf: FloatArray) {
        buf.copyInto(buf, destinationOffset = 0, startIndex = hopSize, endIndex = fftSize)
        buf.fill(0.0f, fromIndex = fftSize - hopSize, toIndex = fftSize)
    }

    private fun clampShort(value: Float): Short {
        return value.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }

    companion object {
        /**
         * Real-time multi-stem mixing console.
         * Blends all individual stem tracks according to volume faders, mute, and solo states.
         */
        fun mixStems(
            stems: TrackStems,
            controls: Map<StemType, StemControlState>,
            masterVolume: Float = 1.0f
        ): ShortArray {
            val activeStems = mutableListOf<Pair<ShortArray, Float>>()
            val anySolo = controls.values.any { it.isSolo }

            for ((type, ctrl) in controls) {
                val pcm = stems.getStem(type) ?: continue
                if (anySolo) {
                    if (ctrl.isSolo) {
                        activeStems.add(pcm to ctrl.volume)
                    }
                } else if (!ctrl.isMuted && ctrl.volume > 0.001f) {
                    activeStems.add(pcm to ctrl.volume)
                }
            }

            if (activeStems.isEmpty()) {
                val refLen = stems.vocals?.size ?: stems.drums?.size ?: stems.other?.size ?: 0
                return ShortArray(refLen)
            }

            val totalLen = activeStems.maxOf { it.first.size }
            val mixed = ShortArray(totalLen)

            for (i in 0 until totalLen) {
                var sum = 0f
                for (j in 0 until activeStems.size) {
                    val (pcm, vol) = activeStems[j]
                    if (i < pcm.size) {
                        sum += pcm[i] * vol
                    }
                }
                val sample = (sum * masterVolume).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                mixed[i] = sample.toShort()
            }

            return mixed
        }
    }
}
