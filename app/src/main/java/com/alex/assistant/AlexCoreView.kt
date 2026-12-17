package com.alex.assistant

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

class AlexCoreView(context: Context) : View(context) {
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f

    init {
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2600
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height * 0.48f
        val base = (width.coerceAtMost(height) * 0.31f).coerceAtLeast(80f)
        val pulse = 1f + 0.045f * sin(phase * Math.PI * 2).toFloat()
        val radius = base * pulse

        glow.shader = RadialGradient(cx, cy, radius * 1.65f,
            intArrayOf(0xAA087BFF.toInt(), 0x552A35FF, 0x00102050),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * 1.65f, glow)
        glow.shader = RadialGradient(cx, cy, radius,
            intArrayOf(0xFFB7F7FF.toInt(), 0xFF168BFF.toInt(), 0xFF3424B8.toInt(), 0xFF07142D.toInt()),
            null, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius * 0.72f, glow)
        glow.shader = null

        for (i in 0..3) {
            val rotation = phase * Math.PI * 2 * (if (i % 2 == 0) 1 else -1) + i * 0.62
            ring.color = if (i % 2 == 0) 0xFF5DEBFF.toInt() else 0xFF9B68FF.toInt()
            ring.alpha = 125 + (105 * (0.5 + 0.5 * sin(phase * Math.PI * 2 + i))).toInt()
            ring.strokeWidth = 3f + i
            val oval = android.graphics.RectF(
                cx - radius * (1.05f + i * 0.07f),
                cy - radius * (0.62f + i * 0.06f),
                cx + radius * (1.05f + i * 0.07f),
                cy + radius * (0.62f + i * 0.06f)
            )
            canvas.save()
            canvas.rotate((rotation * 28).toFloat(), cx, cy)
            canvas.drawOval(oval, ring)
            canvas.restore()
        }

        dot.color = 0xFFE6FDFF.toInt()
        canvas.drawCircle(cx, cy, radius * 0.12f, dot)
        dot.color = 0xFF8DEBFF.toInt()
        for (i in 0 until 22) {
            val a = i * Math.PI * 2 / 22 + phase * Math.PI * 2
            val r = radius * (0.88f + 0.16f * sin(i.toDouble() + phase * 6).toFloat())
            canvas.drawCircle(cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r,
                if (i % 3 == 0) 3.5f else 2f, dot)
        }

        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEAFBFF.toInt()
            textAlign = Paint.Align.CENTER
            textSize = 29f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            setShadowLayer(18f, 0f, 0f, 0xFF168BFF.toInt())
        }
        canvas.drawText("ALEX", cx, cy + radius * 1.42f, label)
        label.textSize = 12f
        label.color = 0xFF75C9F8.toInt()
        label.clearShadowLayer()
        canvas.drawText("LIVING INTELLIGENCE CORE", cx, cy + radius * 1.62f, label)
    }
}
