package com.vibe.soundmeter

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import com.vibe.soundmeter.data.SessionEntity
import com.vibe.soundmeter.data.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.math.log10
import kotlin.math.pow

/**
 * Measurement engine shared by the foreground activity and the background service.
 * The microphone loop runs while at least one client holds the engine (reference counted).
 */
object MeterEngine {

    const val SAMPLE_RATE = 44_100
    const val FRAME_SIZE = 2048
    const val MIN_DISPLAY_DB = 30.0
    const val MAX_DISPLAY_DB = 130.0

    enum class TimeWeighting(val tauMs: Double) { FAST(125.0), SLOW(1000.0) }

    interface Listener {
        fun onFrame(frame: MeterFrame)
    }

    data class MeterFrame(
        val aDb: Double,
        val zDb: Double,
        val bandsDb: FloatArray,
        val leqDb: Double,
        val minDb: Double,
        val maxDb: Double
    )

    private lateinit var appContext: Context
    private val listeners = CopyOnWriteArrayList<Listener>()
    private val repository by lazy { SessionRepository(appContext) }
    private val processor by lazy { SignalProcessor(SAMPLE_RATE, FRAME_SIZE) }
    private val weighting = LevelWeighting()

    private var clients = 0

    @Volatile private var running = false
    private var recordThread: Thread? = null

    @Volatile var calibrationOffset: Double = 0.0
    @Volatile var timeWeighting: TimeWeighting = TimeWeighting.FAST

    private var sessionStartedAt = 0L
    private var energySum = 0.0
    private var frameCount = 0L
    private var minDb = Double.MAX_VALUE
    private var maxDb = -Double.MAX_VALUE

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    @Synchronized
    fun acquire() {
        clients++
        if (clients == 1) startRecording()
    }

    @Synchronized
    fun release() {
        if (clients == 0) return
        clients--
        if (clients == 0) stopRecording()
    }

    @SuppressLint("MissingPermission")
    private fun startRecording() {
        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) return
        val record = AudioRecord(
            MediaRecorder.AudioSource.MIC, SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuffer * 4
        )
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            return
        }
        running = true
        weighting.reset()
        energySum = 0.0
        frameCount = 0L
        minDb = Double.MAX_VALUE
        maxDb = -Double.MAX_VALUE
        sessionStartedAt = SystemClock.elapsedRealtime()
        record.startRecording()
        recordThread = thread(name = "MeterEngine") { loop(record, minBuffer / 2) }
    }

    private fun loop(record: AudioRecord, chunkSize: Int) {
        val chunk = ShortArray(chunkSize)
        val frame = ShortArray(FRAME_SIZE)
        var fill = 0
        while (running) {
            val read = record.read(chunk, 0, chunkSize)
            if (read <= 0) continue
            var offset = 0
            while (offset < read) {
                val n = minOf(FRAME_SIZE - fill, read - offset)
                System.arraycopy(chunk, offset, frame, fill, n)
                fill += n
                offset += n
                if (fill == FRAME_SIZE) {
                    emitFrame(frame)
                    fill = 0
                }
            }
        }
        record.stop()
        record.release()
    }

    private fun emitFrame(frame: ShortArray) {
        val spectrum = processor.process(frame, FRAME_SIZE)
        val frameMs = FRAME_SIZE * 1000.0 / SAMPLE_RATE
        val alpha = Acoustics.timeAlpha(frameMs, timeWeighting.tauMs)
        val aDb = weighting.apply(spectrum.aDb, alpha) + calibrationOffset
        if (aDb < minDb) minDb = aDb
        if (aDb > maxDb) maxDb = aDb
        energySum += 10.0.pow(aDb / 10.0)
        frameCount++
        val leq = 10.0 * log10(energySum / frameCount)
        val bands = FloatArray(spectrum.bandsDb.size) {
            spectrum.bandsDb[it] + calibrationOffset.toFloat()
        }
        val out = MeterFrame(aDb, spectrum.zDb + calibrationOffset, bands, leq, minDb, maxDb)
        listeners.forEach { it.onFrame(out) }
    }

    private fun stopRecording() {
        running = false
        recordThread?.join(2_000)
        recordThread = null
        saveSession()
    }

    private fun saveSession() {
        if (frameCount == 0L) return
        val durationMs = SystemClock.elapsedRealtime() - sessionStartedAt
        if (durationMs < 5_000) return
        val leq = 10.0 * log10(energySum / frameCount)
        val session = SessionEntity(
            startedAt = System.currentTimeMillis(),
            durationMs = durationMs,
            minDb = minDb,
            leqDb = leq,
            maxDb = maxDb
        )
        CoroutineScope(Dispatchers.IO).launch { repository.insert(session) }
    }
}
