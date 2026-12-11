package com.vibe.soundmeter

import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/** Pure acoustic math shared by the engine and unit tests. */
object Acoustics {

    fun timeAlpha(frameMs: Double, tauMs: Double): Double = 1.0 - exp(-frameMs / tauMs)

    fun energyMean(levels: List<Double>): Double {
        if (levels.isEmpty()) return 0.0
        val sum = levels.sumOf { 10.0.pow(it / 10.0) }
        return 10.0 * log10(sum / levels.size)
    }

    fun rmsToDb(rms: Double, calibrationOffset: Double): Double =
        if (rms > 0.0) 20.0 * log10(rms) + calibrationOffset else 30.0
}

/** Exponential level weighting (IEC Fast/Slow time weighting). */
class LevelWeighting {

    private var value: Double = Double.NaN

    fun apply(sample: Double, alpha: Double): Double {
        value = if (value.isNaN()) sample else value + alpha * (sample - value)
        return value
    }

    fun reset() {
        value = Double.NaN
    }
}
