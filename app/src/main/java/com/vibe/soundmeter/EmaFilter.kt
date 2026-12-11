package com.vibe.soundmeter

/** Exponential moving average filter for signal smoothing. */
class EmaFilter(private val alpha: Double) {

    private var value: Double = Double.NaN

    fun apply(sample: Double): Double {
        value = if (value.isNaN()) sample else alpha * sample + (1 - alpha) * value
        return value
    }
}
