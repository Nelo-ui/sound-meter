package com.vibe.soundmeter

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

class FftTest {

    @Test
    fun `sine at bin frequency produces peak in the correct bin`() {
        val n = 2048
        val amplitude = 0.5
        val bin = 43
        val fft = Fft(n)
        val re = DoubleArray(n) { amplitude * cos(2.0 * PI * bin * it / n) }
        val im = DoubleArray(n)

        fft.transform(re, im)

        val magnitudes = DoubleArray(n) { kotlin.math.sqrt(re[it] * re[it] + im[it] * im[it]) }
        var maxIndex = 1
        for (i in 2 until n / 2) {
            if (magnitudes[i] > magnitudes[maxIndex]) maxIndex = i
        }
        assertEquals(bin, maxIndex)
        assertEquals(amplitude * n / 2.0, magnitudes[bin], amplitude * n * 0.01)
    }
}
