package com.example.lab3_ui.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * Compact Garmin Connect-style heart-rate sparkline for the "At a Glance" Heart Rate tile.
 */
class HeartRateSparklineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private var samples: List<Int> = listOf(62, 68, 74, 82, 118, 134, 96, 84, 78, 88)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#FF3B30")
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FF3B30")
    }

    private val linePath = Path()
    private val fillPath = Path()

    fun setHeartRateSeries(currentHr: Int, recentWorkoutHrs: List<Int> = emptyList()) {
        val base = if (recentWorkoutHrs.isNotEmpty()) {
            val cleaned = recentWorkoutHrs.filter { it in 40..210 }.take(6).reversed()
            listOf(58, 64) + cleaned + listOf((currentHr - 6).coerceAtLeast(52), currentHr.coerceIn(45, 200))
        } else {
            val hr = currentHr.coerceIn(50, 195)
            listOf(58, 62, 70, (hr * 0.85f).toInt(), (hr * 1.15f).toInt().coerceAtMost(180), (hr * 0.95f).toInt(), hr)
        }
        samples = base
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (h > 0) {
            fillPaint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#55FF3B30"),
                Color.parseColor("#00FF3B30"),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (samples.size < 2) return

        val padX = 4f * density
        val padY = 5f * density
        val chartW = (width - padX * 2).coerceAtLeast(1f)
        val chartH = (height - padY * 2).coerceAtLeast(1f)

        val minVal = (samples.minOrNull() ?: 50).coerceAtMost(55).toFloat()
        val maxVal = (samples.maxOrNull() ?: 160).coerceAtLeast(150).toFloat()
        val range = (maxVal - minVal).coerceAtLeast(20f)

        linePath.reset()
        fillPath.reset()

        val stepX = chartW / (samples.size - 1)
        var lastX = padX
        var lastY = padY + chartH

        samples.forEachIndexed { index, value ->
            val x = padX + index * stepX
            val normalized = ((value - minVal) / range).coerceIn(0f, 1f)
            val y = padY + chartH - (normalized * chartH)
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, height - padY)
                fillPath.lineTo(x, y)
            } else {
                val prevX = padX + (index - 1) * stepX
                val prevNorm = ((samples[index - 1] - minVal) / range).coerceIn(0f, 1f)
                val prevY = padY + chartH - (prevNorm * chartH)
                val midX = (prevX + x) / 2f
                linePath.cubicTo(midX, prevY, midX, y, x, y)
                fillPath.cubicTo(midX, prevY, midX, y, x, y)
            }
            lastX = x
            lastY = y
        }

        fillPath.lineTo(lastX, height - padY)
        fillPath.close()

        canvas.drawPath(fillPath, fillPaint)
        canvas.drawPath(linePath, linePaint)
        canvas.drawCircle(lastX, lastY, 3.2f * density, dotPaint)
    }
}
