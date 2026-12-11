package com.vibe.soundmeter

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread
import kotlin.math.log10
import kotlin.math.sqrt

class MainActivity : AppCompatActivity() {

    private companion object {
        const val SAMPLE_RATE = 44_100
        const val CHANNEL_MASK = AudioFormat.CHANNEL_IN_MONO
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        const val PERMISSION_REQUEST = 1001

        // Reference: 0 dBFS PCM amplitude mapped to ~100 dB SPL on a typical phone mic.
        // Adjust CALIBRATION_OFFSET to match a physical SPL meter if precision is required.
        const val CALIBRATION_OFFSET = 100.0
        const val MIN_DISPLAY_DB = 30.0
        const val MAX_DISPLAY_DB = 130.0
    }

    private lateinit var dbValue: TextView
    private lateinit var dbLabel: TextView
    private lateinit var noiseBar: NoiseBarView
    private lateinit var statsView: TextView

    @Volatile private var recording = false
    private var meterThread: Thread? = null

    private var minDb = Double.MAX_VALUE
    private var maxDb = Double.MIN_VALUE
    private var sumDb = 0.0
    private var sampleCount = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        dbValue = findViewById(R.id.db_value)
        dbLabel = findViewById(R.id.db_label)
        noiseBar = findViewById(R.id.noise_bar)
        statsView = findViewById(R.id.stats_view)
    }

    override fun onStart() {
        super.onStart()
        if (hasPermission()) startMeter() else requestPermissions(
            arrayOf(android.Manifest.permission.RECORD_AUDIO), PERMISSION_REQUEST
        )
    }

    override fun onStop() {
        stopMeter()
        super.onStop()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            startMeter()
        } else {
            dbLabel.text = getString(R.string.permission_denied)
        }
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun startMeter() {
        if (recording) return
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_MASK, ENCODING)
        if (minBuffer <= 0) {
            dbLabel.text = getString(R.string.mic_unavailable)
            return
        }
        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC, SAMPLE_RATE, CHANNEL_MASK, ENCODING,
            minBuffer * 2
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            dbLabel.text = getString(R.string.mic_unavailable)
            return
        }
        recording = true
        resetStats()
        record.startRecording()
        meterThread = thread(name = "SoundMeterLoop") { meterLoop(record) }
    }

    private fun meterLoop(record: AudioRecord) {
        val bufferSize = record.bufferSizeInBytes / 2
        val buffer = ShortArray(bufferSize)
        val smoothing = EmaFilter(alpha = 0.25)
        while (recording) {
            val read = record.read(buffer, 0, bufferSize)
            if (read <= 0) continue
            var sumSquares = 0.0
            for (i in 0 until read) {
                val normalized = buffer[i] / Short.MAX_VALUE.toDouble()
                sumSquares += normalized * normalized
            }
            val rms = sqrt(sumSquares / read)
            val db = if (rms > 0.0) {
                (20.0 * log10(rms) + CALIBRATION_OFFSET).coerceIn(MIN_DISPLAY_DB, MAX_DISPLAY_DB)
            } else MIN_DISPLAY_DB
            val smoothed = smoothing.apply(db)
            updateStats(smoothed)
            runOnUiThread { render(smoothed) }
        }
        record.stop()
        record.release()
    }

    private fun updateStats(db: Double) {
        if (db < minDb) minDb = db
        if (db > maxDb) maxDb = db
        sumDb += db
        sampleCount++
    }

    private fun resetStats() {
        minDb = Double.MAX_VALUE
        maxDb = Double.MIN_VALUE
        sumDb = 0.0
        sampleCount = 0L
    }

    private fun render(db: Double) {
        dbValue.text = getString(R.string.db_value, db.toInt())
        dbLabel.text = classification(db)
        noiseBar.setLevel(((db - MIN_DISPLAY_DB) / (MAX_DISPLAY_DB - MIN_DISPLAY_DB)).toFloat())
        statsView.text = if (sampleCount > 0) {
            getString(
                R.string.stats,
                minDb.toInt(), (sumDb / sampleCount).toInt(), maxDb.toInt()
            )
        } else ""
    }

    private fun classification(db: Double): String = when {
        db < 40 -> getString(R.string.level_quiet)
        db < 60 -> getString(R.string.level_normal)
        db < 75 -> getString(R.string.level_moderate)
        db < 90 -> getString(R.string.level_loud)
        else -> getString(R.string.level_dangerous)
    }

    private fun stopMeter() {
        recording = false
        meterThread?.join(1_000)
        meterThread = null
    }
}
