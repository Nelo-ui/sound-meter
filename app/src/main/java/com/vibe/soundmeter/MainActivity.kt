package com.vibe.soundmeter

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButtonToggleGroup
import com.vibe.soundmeter.data.ReadingEntity
import com.vibe.soundmeter.data.SessionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity(), MeterEngine.Listener {

    private companion object {
        const val PERMISSION_REQUEST = 1001
        const val NOTIFICATION_PERMISSION_REQUEST = 1002
        const val RENDER_INTERVAL_MS = 250L
        const val CALIBRATION_STEP_DB = 0.5
        const val CALIBRATION_MAX_DB = 20.0
    }

    private lateinit var dbValue: TextView
    private lateinit var dbLabel: TextView
    private lateinit var noiseBar: NoiseBarView
    private lateinit var spectrum: SpectrumView
    private lateinit var statsView: TextView
    private lateinit var weightingToggle: MaterialButtonToggleGroup
    private lateinit var calibrationMinus: Button
    private lateinit var calibrationPlus: Button
    private lateinit var calibrationReset: Button
    private lateinit var calibrationValue: TextView
    private lateinit var backgroundButton: Button
    private lateinit var historyButton: Button
    private lateinit var snapshotButton: Button

    private val prefs by lazy { Prefs(this) }
    private val repository by lazy { SessionRepository(this) }
    private val displayQuantizer = DisplayQuantizer()
    private val minQuantizer = DisplayQuantizer()
    private val leqQuantizer = DisplayQuantizer()
    private val maxQuantizer = DisplayQuantizer()

    private var lastFrame: MeterEngine.MeterFrame? = null
    private var lastRenderAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        dbValue = findViewById(R.id.db_value)
        dbLabel = findViewById(R.id.db_label)
        noiseBar = findViewById(R.id.noise_bar)
        spectrum = findViewById(R.id.spectrum)
        statsView = findViewById(R.id.stats_view)
        weightingToggle = findViewById(R.id.weighting_toggle)
        calibrationMinus = findViewById(R.id.calibration_minus)
        calibrationPlus = findViewById(R.id.calibration_plus)
        calibrationReset = findViewById(R.id.calibration_reset)
        calibrationValue = findViewById(R.id.calibration_value)
        backgroundButton = findViewById(R.id.background_button)
        historyButton = findViewById(R.id.history_button)
        snapshotButton = findViewById(R.id.snapshot_button)

        MeterEngine.calibrationOffset = prefs.calibrationDb
        MeterEngine.timeWeighting = runCatching {
            MeterEngine.TimeWeighting.valueOf(prefs.timeWeightingName)
        }.getOrDefault(MeterEngine.TimeWeighting.FAST)

        weightingToggle.check(
            if (MeterEngine.timeWeighting == MeterEngine.TimeWeighting.FAST)
                R.id.button_fast else R.id.button_slow
        )
        weightingToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            MeterEngine.timeWeighting = if (checkedId == R.id.button_fast)
                MeterEngine.TimeWeighting.FAST else MeterEngine.TimeWeighting.SLOW
            prefs.timeWeightingName = MeterEngine.timeWeighting.name
        }

        calibrationValue.text = formatCalibration(MeterEngine.calibrationOffset)
        calibrationMinus.setOnClickListener { adjustCalibration(-CALIBRATION_STEP_DB) }
        calibrationPlus.setOnClickListener { adjustCalibration(CALIBRATION_STEP_DB) }
        calibrationReset.setOnClickListener { setCalibration(0.0) }

        historyButton.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        backgroundButton.setOnClickListener { toggleBackground() }
        snapshotButton.setOnClickListener { saveReading() }
    }

    override fun onStart() {
        super.onStart()
        if (hasPermission(Manifest.permission.RECORD_AUDIO)) attach() else requestMic()
    }

    override fun onResume() {
        super.onResume()
        refreshBackgroundButton()
    }

    override fun onStop() {
        if (!MeterService.isRunning) {
            MeterEngine.removeListener(this)
            MeterEngine.release()
        }
        super.onStop()
    }

    override fun onFrame(frame: MeterEngine.MeterFrame) {
        runOnUiThread {
            lastFrame = frame
            val now = System.currentTimeMillis()
            if (now - lastRenderAt >= RENDER_INTERVAL_MS) {
                lastRenderAt = now
                render(frame)
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            PERMISSION_REQUEST ->
                if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) attach()
                else dbLabel.text = getString(R.string.permission_denied)
            NOTIFICATION_PERMISSION_REQUEST -> if (!MeterService.isRunning) {
                startBackgroundService()
            }
        }
    }

    private fun render(frame: MeterEngine.MeterFrame) {
        val db = frame.aDb
        dbValue.text = getString(R.string.db_number, displayQuantizer.quantize(db))
        dbLabel.text = classification(displayQuantizer.lastValue)
        noiseBar.setLevel(
            ((db - MeterEngine.MIN_DISPLAY_DB) /
                (MeterEngine.MAX_DISPLAY_DB - MeterEngine.MIN_DISPLAY_DB)).toFloat()
        )
        spectrum.setBands(frame.bandsDb)
        statsView.text = getString(
            R.string.stats,
            minQuantizer.quantize(frame.minDb),
            leqQuantizer.quantize(frame.leqDb),
            maxQuantizer.quantize(frame.maxDb)
        )
    }

    private fun classification(db: Double): String = when {
        db < 40 -> getString(R.string.level_quiet)
        db < 60 -> getString(R.string.level_normal)
        db < 75 -> getString(R.string.level_moderate)
        db < 90 -> getString(R.string.level_loud)
        else -> getString(R.string.level_dangerous)
    }

    private fun saveReading() {
        val frame = lastFrame ?: run {
            Toast.makeText(this, R.string.nothing_to_save, Toast.LENGTH_SHORT).show()
            return
        }
        val reading = ReadingEntity(
            timestamp = System.currentTimeMillis(),
            aDb = frame.aDb,
            leqDb = frame.leqDb,
            minDb = frame.minDb,
            maxDb = frame.maxDb
        )
        lifecycleScope.launch(Dispatchers.IO) {
            repository.insertReading(reading)
        }
        Toast.makeText(this, R.string.reading_saved, Toast.LENGTH_SHORT).show()
    }

    private fun attach() {
        MeterEngine.addListener(this)
        MeterEngine.acquire()
    }

    private fun requestMic() {
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), PERMISSION_REQUEST)
    }

    private fun toggleBackground() {
        if (MeterService.isRunning) {
            stopService(Intent(this, MeterService::class.java))
            refreshBackgroundButton()
            return
        }
        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
            requestMic()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            !hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_REQUEST
            )
            return
        }
        startBackgroundService()
    }

    private fun startBackgroundService() {
        ContextCompat.startForegroundService(this, Intent(this, MeterService::class.java))
        refreshBackgroundButton()
    }

    private fun refreshBackgroundButton() {
        backgroundButton.setText(
            if (MeterService.isRunning) R.string.background_stop else R.string.background_start
        )
    }

    private fun adjustCalibration(delta: Double) {
        val newOffset = (MeterEngine.calibrationOffset + delta)
            .coerceIn(-CALIBRATION_MAX_DB, CALIBRATION_MAX_DB)
        setCalibration(newOffset)
    }

    private fun setCalibration(offset: Double) {
        val clamped = (offset * 10).roundToInt() / 10.0
        MeterEngine.calibrationOffset = clamped
        prefs.calibrationDb = clamped
        calibrationValue.text = formatCalibration(clamped)
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun formatCalibration(offset: Double): String =
        (if (offset >= 0) "+" else "") + "%.1f dB".format(offset)
}
