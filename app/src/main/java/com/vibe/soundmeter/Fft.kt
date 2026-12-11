package com.vibe.soundmeter

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Iterative radix-2 Cooley-Tukey FFT for power-of-two sizes. */
class Fft(private val size: Int) {

    init {
        require(size and (size - 1) == 0 && size > 1) { "FFT size must be a power of two" }
    }

    private val cosTable = DoubleArray(size / 2) { cos(2.0 * PI * it / size) }
    private val sinTable = DoubleArray(size / 2) { -sin(2.0 * PI * it / size) }

    fun transform(re: DoubleArray, im: DoubleArray) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j or bit
            if (i < j) {
                val tmpRe = re[i]; re[i] = re[j]; re[j] = tmpRe
                val tmpIm = im[i]; im[i] = im[j]; im[j] = tmpIm
            }
        }
        var len = 2
        while (len <= n) {
            val step = len / 2
            var i = 0
            while (i < n) {
                var curRe = 1.0
                var curIm = 0.0
                for (k in 0 until step) {
                    val wRe = cosTable[k * size / len]
                    val wIm = sinTable[k * size / len]
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + step] * curRe - im[i + k + step] * curIm
                    val vIm = re[i + k + step] * curIm + im[i + k + step] * curRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + step] = uRe - vRe
                    im[i + k + step] = uIm - vIm
                    val nextRe = curRe * wRe - curIm * wIm
                    curIm = curRe * wIm + curIm * wRe
                    curRe = nextRe
                }
                i += len
            }
            len = len shl 1
        }
    }
}
