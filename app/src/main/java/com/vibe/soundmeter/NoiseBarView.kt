package com.vibe.soundmeter

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/** Horizontal level bar with green/yellow/red zones, driven by a normalized 0..1 level. */
class NoiseBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val zonePaint = Paint(Paint.Style.FILL)
    private val needlePaint = Paint(Paint.Style.FILL).apply { color = Color.WHITE }
    private val rect = RectF()

    @Volatile private var level: Float = 0f

    fun setLevel(normalized: Float) {
        level = normalized.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = h / 2f

        rect.set(0f, 0f, w / 3f, h)
        zonePaint.color = 0xFF2E7D32.toInt()
        canvas.drawRoundRect(rect, radius, radius, zonePaint)

        rect.set(w / 3f, 0f, w * 2f / 3f, h)
        zonePaint.color = 0xFFF9A825.toInt()
        canvas.drawRect(rect, zonePaint)

        rect.set(w * 2f / 3f, 0f, w, h)
        zonePaint.color = 0xFFC62828.toInt()
        canvas.drawRoundRect(rect, radius, radius, zonePaint)

        val x = (w - radius) * level + radius / 2f
        rect.set(x, 0f, x + radius, h)
        canvas.drawRoundRect(rect, radius / 2f, radius / 2f, needlePaint)
    }
}
