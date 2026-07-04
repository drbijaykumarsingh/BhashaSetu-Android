package com.bhashasetu.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class WaveformView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val NUM_BARS = 36

    // Quiet "idle" bars shown even when not recording
    private val amplitudes = FloatArray(NUM_BARS) { 0.07f }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1A5276.toInt()
        strokeCap = Paint.Cap.ROUND
    }

    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFC9920A.toInt()
        strokeCap = Paint.Cap.ROUND
    }

    private var animating = false
    private var tick = 0L

    private val ticker = object : Runnable {
        override fun run() {
            if (!animating) return
            tick++
            for (i in 0 until NUM_BARS) {
                val wave  = sin(tick * 0.09 + i * 0.38).toFloat()
                val noise = Random.nextFloat() * 0.22f
                amplitudes[i] = (abs(wave) * 0.65f + noise + 0.08f).coerceIn(0.05f, 1f)
            }
            invalidate()
            postDelayed(this, 75)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w         = width.toFloat()
        val h         = height.toFloat()
        val centerY   = h / 2f
        val slot      = w / NUM_BARS
        val barW      = slot * 0.55f
        val midBar    = NUM_BARS / 2

        for (i in 0 until NUM_BARS) {
            val x      = i * slot + slot / 2f
            val halfH  = amplitudes[i] * h * 0.44f
            val p      = if (i in (midBar - 3)..(midBar + 3) && animating) accentPaint else paint
            p.strokeWidth = barW
            p.alpha        = if (animating) 200 else 45
            canvas.drawLine(x, centerY - halfH, x, centerY + halfH, p)
        }
    }

    fun startAnimation() {
        animating = true
        post(ticker)
    }

    fun stopAnimation() {
        animating = false
        for (i in amplitudes.indices) amplitudes[i] = 0.07f
        invalidate()
    }
}
