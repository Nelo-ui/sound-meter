package com.vibe.soundmeter

import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

/** IEC 61672 A-frequency-weighting correction in dB for a given frequency. */
object AWeighting {

    private const val F1_SQ = 20.6 * 20.6
    private const val F2_SQ = 107.7 * 107.7
    private const val F3_SQ = 737.9 * 737.9
    private const val F4_SQ = 12194.0 * 12194.0
    private const val NORMALIZATION_DB = 2.0

    fun correction(freqHz: Double): Double {
        val f2 = freqHz * freqHz
        val ra = (F4_SQ * f2 * f2) /
            ((f2 + F1_SQ) * sqrt((f2 + F2_SQ) * (f2 + F3_SQ)) * (f2 + F4_SQ))
        return 20.0 * log10(ra) + NORMALIZATION_DB
    }

    fun linear(freqHz: Double): Double = 10.0.pow(correction(freqHz) / 10.0)
}
