package com.vibe.soundmeter

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Display quantizer with hysteresis: keeps the shown integer until the value
 * moves a full step away, preventing flicker on a rounding boundary (9 ↔ 10).
 */
class DisplayQuantizer(private val step: Double = 1.0) {

    private var shown: Double = Double.NaN

    var lastValue: Double = Double.NaN
        private set

    fun quantize(value: Double): Int {
        if (shown.isNaN() || abs(value - shown) >= step) {
            shown = value.roundToInt().toDouble()
        }
        lastValue = value
        return shown.toInt()
    }

    fun reset() {
        shown = Double.NaN
    }
}
