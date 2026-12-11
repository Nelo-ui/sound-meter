package com.vibe.soundmeter

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayQuantizerTest {

    @Test
    fun `value hovering on a boundary does not flicker`() {
        val quantizer = DisplayQuantizer()
        assertEquals(9, quantizer.quantize(9.4))
        assertEquals(9, quantizer.quantize(9.6))
        assertEquals(9, quantizer.quantize(9.9))
        assertEquals(10, quantizer.quantize(10.1))
        assertEquals(10, quantizer.quantize(9.9))
    }

    @Test
    fun `large changes update immediately`() {
        val quantizer = DisplayQuantizer()
        assertEquals(9, quantizer.quantize(9.4))
        assertEquals(45, quantizer.quantize(45.2))
    }

    @Test
    fun `reset clears the held value`() {
        val quantizer = DisplayQuantizer()
        assertEquals(9, quantizer.quantize(9.4))
        quantizer.reset()
        assertEquals(10, quantizer.quantize(9.7))
    }
}
