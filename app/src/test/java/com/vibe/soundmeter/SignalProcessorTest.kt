package com.vibe.soundmeter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sqrt

class SignalProcessorTest {

    private val sampleRate = 44_100
    private val frameSize = 2048
    private val bin = 43
    private val amplitude = 0.5

    private fun sineFrame(): ShortArray =
        ShortArray(frameSize) {
            (amplitude * Short.MAX_VALUE * cos(2.0 * PI * bin * it / frameSize)).toInt().toShort()
        }

    @Test
    fun `z weighted level matches time domain rms`() {
        val processor = SignalProcessor(sampleRate, frameSize)
        val expected = 20.0 * log10(amplitude / sqrt(2.0)) + 100.0
        val spectrum = processor.process(sineFrame(), frameSize)
        assertEquals(expected, spectrum.zDb, 0.1)
    }

    @Test
    fun `a weighted level is close to z weighted near 1 kHz`() {
        val processor = SignalProcessor(sampleRate, frameSize)
        val spectrum = processor.process(sineFrame(), frameSize)
        assertTrue(
            "expected A-weighted within 1 dB of Z-weighted, got A=${spectrum.aDb} Z=${spectrum.zDb}",
            abs(spectrum.aDb - spectrum.zDb) < 1.0
        )
    }

    @Test
    fun `sine energy lands in the 1 kHz octave band`() {
        val processor = SignalProcessor(sampleRate, frameSize)
        val spectrum = processor.process(sineFrame(), frameSize)
        val oneKhzBand = spectrum.bandsDb[5]
        assertTrue(
            "expected ~90.9 dB in the 1 kHz band, got $oneKhzBand",
            abs(oneKhzBand - spectrum.zDb) < 1.0
        )
    }
}
