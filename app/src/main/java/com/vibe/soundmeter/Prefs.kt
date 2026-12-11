package com.vibe.soundmeter

import android.content.Context

/** Persisted user settings (calibration offset, time weighting). */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("sound_meter", Context.MODE_PRIVATE)

    var calibrationDb: Double
        get() = Double.fromBits(sp.getLong(KEY_CALIBRATION, 0.0.toRawBits()))
        set(value) = sp.edit().putLong(KEY_CALIBRATION, value.toRawBits()).apply()

    var timeWeightingName: String
        get() = sp.getString(KEY_WEIGHTING, MeterEngine.TimeWeighting.FAST.name)
            ?: MeterEngine.TimeWeighting.FAST.name
        set(value) = sp.edit().putString(KEY_WEIGHTING, value).apply()

    private companion object {
        const val KEY_CALIBRATION = "calibration_db"
        const val KEY_WEIGHTING = "time_weighting"
    }
}
