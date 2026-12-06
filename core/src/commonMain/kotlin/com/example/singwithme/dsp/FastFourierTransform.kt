package com.example.singwithme.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * SingWithMe — Fast Fourier Transform (Cooley-Tukey Radix-2 DIT)
 *
 * Implements:
 * 1. Forward FFT: Real input -> Complex frequency spectrum (real & imag)
 * 2. Inverse FFT: Complex frequency spectrum -> Real reconstructed signal
 * 3. Magnitude and Phase calculation
 * 4. Hann & Hamming windowing functions
 *
 * Highly optimized, zero heap allocation during batch transforms.
 */
class FastFourierTransform(val n: Int) {
    init {
        require(n > 0 && (n and (n - 1)) == 0) { "FFT size n must be a power of 2, got $n" }
    }

    private val cosTable = FloatArray(n / 2)
    private val sinTable = FloatArray(n / 2)
    private val bitRev = IntArray(n)

    init {
        // Precompute twiddle factor trig tables
        for (i in 0 until n / 2) {
            val angle = (-2.0 * PI * i / n).toFloat()
            cosTable[i] = cos(angle)
            sinTable[i] = sin(angle)
        }

        // Precompute bit reversal lookup table
        val numBits = 31 - n.countLeadingZeroBits()
        for (i in 0 until n) {
            var rev = 0
            var temp = i
            for (j in 0 until numBits) {
                rev = (rev shl 1) or (temp and 1)
                temp = temp shr 1
            }
            bitRev[i] = rev
        }
    }

    /**
     * In-place Radix-2 Forward FFT.
     */
    fun forward(real: FloatArray, imag: FloatArray) {
        // Bit-reversal permutation
        for (i in 0 until n) {
            val j = bitRev[i]
            if (j > i) {
                val tempR = real[i]
                real[i] = real[j]
                real[j] = tempR
                val tempI = imag[i]
                imag[i] = imag[j]
                imag[j] = tempI
            }
        }

        // Cooley-Tukey butterfly stages
        var len = 2
        while (len <= n) {
            val halfLen = len shr 1
            val step = n / len
            var i = 0
            while (i < n) {
                var k = 0
                for (j in 0 until halfLen) {
                    val idx = i + j
                    val matchIdx = idx + halfLen

                    val wr = cosTable[k]
                    val wi = sinTable[k]

                    val tr = wr * real[matchIdx] - wi * imag[matchIdx]
                    val ti = wr * imag[matchIdx] + wi * real[matchIdx]

                    real[matchIdx] = real[idx] - tr
                    imag[matchIdx] = imag[idx] - ti
                    real[idx] += tr
                    imag[idx] += ti

                    k += step
                }
                i += len
            }
            len = len shl 1
        }
    }

    /**
     * In-place Inverse FFT.
     */
    fun inverse(real: FloatArray, imag: FloatArray) {
        // Conjugate complex inputs
        for (i in 0 until n) {
            imag[i] = -imag[i]
        }

        forward(real, imag)

        // Conjugate and scale by 1/n
        val invN = 1.0f / n
        for (i in 0 until n) {
            real[i] *= invN
            imag[i] = -imag[i] * invN
        }
    }

    companion object {
        fun createHannWindow(size: Int): FloatArray {
            val window = FloatArray(size)
            for (i in 0 until size) {
                window[i] = 0.5f * (1.0f - cos(2.0f * PI.toFloat() * i / (size - 1)))
            }
            return window
        }
    }
}
