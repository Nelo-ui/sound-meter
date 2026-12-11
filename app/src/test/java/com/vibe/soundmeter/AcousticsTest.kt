package com.vibe.soundmeter

import org.junit.Assert.assertEquals
import org.junit.Test

class AcousticsTest {

    @Test
    fun `leq is the energy average not the arithmetic mean`() {
        val leq = Acoustics.energyMean(listOf(100.0, 90.0))
        assertEquals(97.41, leq, 0.05)
    }

    @Test
    fun `time weighting alpha matches iec time constants`() {
        assertEquals(0.31, Acoustics.timeAlpha(46.4, 125.0), 0.02)
        assertEquals(0.09, Acoustics.timeAlpha(92.9, 1000.0), 0.02)
    }

    @Test
    fun `level weighting converges to the sample`() {
        val weighting = LevelWeighting()
        var value = 0.0
        repeat(50) {
            value = weighting.apply(90.0, 0.3)
        }
        assertEquals(90.0, value, 0.01)
    }
}
