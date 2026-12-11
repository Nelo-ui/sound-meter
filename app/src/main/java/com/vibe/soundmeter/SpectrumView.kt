package com.vibe.soundmeter

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** Real-time 1/1-octave band spectrum (10 bars, 31 Hz to 16 kHz). */
class SpectrumView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val labels = arrayOf("31", "63", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    private var levels: FloatArray? = null

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF4FC3F7.toInt() }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF9AA3AB.toInt()
        textSize = resources.displayMetrics.density * 10
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    fun setBands(bandsDb: FloatArray) {
        levels = bandsDb.copyOf()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val labelHeight = textPaint.textSize * 1.6f
        val barArea = h - labelHeight
        val current = levels ?: run {
            drawLabels(canvas, w, h)
            return
        }
        val barWidth = w / current.size
        val gap = barWidth * 0.15f
        for (i in current.indices) {
            val normalized = ((current[i] - MeterEngine.MIN_DISPLAY_DB.toFloat()) /
                (MeterEngine.MAX_DISPLAY_DB - MeterEngine.MIN_DISPLAY_DB).toFloat())
                .coerceIn(0.02f, 1f)
            val barHeight = barArea * normalized
            rect.set(
                i * barWidth + gap, barArea - barHeight,
                (i + 1) * barWidth - gap, barArea
            )
            canvas.drawRoundRect(rect, 6f, 6f, barPaint)
        }
        drawLabels(canvas, w, h)
    }

    private fun drawLabels(canvas: Canvas, w: Float, h: Float) {
        val barWidth = w / labels.size
        for (i in labels.indices) {
            canvas.drawText(
                labels[i], i * barWidth + barWidth / 2f, h - textPaint.textSize * 0.4f, textPaint
            )
        }
    }
}
