package com.vibe.soundmeter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AWeightingTest {

    @Test
    fun `correction at 1 kHz is zero`() {
        assertEquals(0.0, AWeighting.correction(1000.0), 0.1)
    }

    @Test
    fun `low frequencies are strongly attenuated`() {
        val at63Hz = AWeighting.correction(63.0)
        assertTrue("expected about -26 dB at 63 Hz, got $at63Hz", at63Hz in -27.0..-25.0)
    }

    @Test
    fun `high frequencies roll off`() {
        val at16k = AWeighting.correction(16000.0)
        assertTrue("expected about -6.6 dB at 16 kHz, got $at16k", at16k in -7.5..-5.5)
    }
}
