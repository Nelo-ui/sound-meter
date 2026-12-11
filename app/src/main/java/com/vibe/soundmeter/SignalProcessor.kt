package com.vibe.soundmeter

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Converts a PCM frame into Z-weighted dB (time domain RMS), A-weighted dB and
 * 1/1-octave band levels (FFT + IEC A-weighting).
 */
class SignalProcessor(
    private val sampleRate: Int,
    private val frameSize: Int = DEFAULT_FRAME_SIZE
) {

    data class Spectrum(val zDb: Double, val aDb: Double, val bandsDb: FloatArray)

    val bandCenters = doubleArrayOf(
        31.25, 62.5, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0
    )

    private val fft = Fft(frameSize)
    private val window = DoubleArray(frameSize) { 0.5 - 0.5 * cos(2.0 * PI * it / frameSize) }
    private val coherentGain = window.sum() / frameSize
    private val re = DoubleArray(frameSize)
    private val im = DoubleArray(frameSize)

    fun process(samples: ShortArray, length: Int): Spectrum {
        var sumSquares = 0.0
        for (i in 0 until length) {
            val s = samples[i] / 32768.0
            sumSquares += s * s
        }
        val zDb = Acoustics.rmsToDb(sqrt(sumSquares / length), CAL_BASE_DB)

        for (i in 0 until frameSize) {
            re[i] = (samples[i] / 32768.0) * window[i]
            im[i] = 0.0
        }
        fft.transform(re, im)

        val binHz = sampleRate.toDouble() / frameSize
        val amplitudeScale = 2.0 / (frameSize * coherentGain)
        val bandEnergy = DoubleArray(bandCenters.size)
        var weightedEnergy = 0.0
        for (k in 1 until frameSize / 2) {
            val magnitude = sqrt(re[k] * re[k] + im[k] * im[k]) * amplitudeScale
            if (magnitude <= 0.0) continue
            val freq = k * binHz
            val rmsBin = magnitude / sqrt(2.0)
            weightedEnergy += rmsBin * rmsBin * AWeighting.linear(freq)
            val band = bandIndex(freq)
            if (band >= 0) bandEnergy[band] += rmsBin * rmsBin
        }
        val aDb = if (weightedEnergy > 0.0) 10.0 * log10(weightedEnergy) + CAL_BASE_DB else MIN_DB
        val bands = FloatArray(bandEnergy.size) {
            if (bandEnergy[it] > 0.0) (10.0 * log10(bandEnergy[it]) + CAL_BASE_DB).toFloat() else MIN_DB.toFloat()
        }
        return Spectrum(zDb, aDb, bands)
    }

    private fun bandIndex(freqHz: Double): Int {
        for (i in bandCenters.indices) {
            val center = bandCenters[i]
            if (freqHz >= center / sqrt(2.0) && freqHz < center * sqrt(2.0)) return i
        }
        return -1
    }

    private companion object {
        const val DEFAULT_FRAME_SIZE = 2048
        const val CAL_BASE_DB = 100.0
        const val MIN_DB = 30.0
    }
}
