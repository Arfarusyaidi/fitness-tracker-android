package com.example.lab3_ui.ui.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.min

/**
 * Garmin Connect-style thin circular progress gauge with rounded caps and optional center labels.
 */
class CircularGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progressFraction: Float = 0f
    private var displayedFraction: Float = 0f
    private var primaryText: String = ""
    private var secondaryText: String = ""
    private var animator: ValueAnimator? = null

    private val density = resources.displayMetrics.density

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#2E2E32")
        strokeWidth = 8f * density
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#2B8CEB")
        strokeWidth = 8f * density
    }

    private val primaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 20f * density
    }

    private val secondaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8E8E93")
        textAlign = Paint.Align.CENTER
        textSize = 11f * density
    }

    private val arcRect = RectF()

    fun setStrokeWidthDp(dp: Float) {
        val px = dp * density
        trackPaint.strokeWidth = px
        progressPaint.strokeWidth = px
        invalidate()
    }

    fun setAccentColor(color: Int) {
        progressPaint.color = color
        invalidate()
    }

    fun setTrackColor(color: Int) {
        trackPaint.color = color
        invalidate()
    }

    fun setCenterText(primary: String, secondary: String = "") {
        primaryText = primary
        secondaryText = secondary
        invalidate()
    }

    fun setProgress(fraction: Float, animate: Boolean = true) {
        val clamped = fraction.coerceIn(0f, 1f)
        progressFraction = clamped
        animator?.cancel()
        if (!animate) {
            displayedFraction = clamped
            invalidate()
            return
        }
        val start = displayedFraction
        animator = ValueAnimator.ofFloat(start, clamped).apply {
            duration = 500L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                displayedFraction = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width - paddingLeft - paddingRight, height - paddingTop - paddingBottom).toFloat()
        if (size <= 0f) return

        val stroke = progressPaint.strokeWidth
        val halfStroke = stroke / 2f
        val left = (width - size) / 2f + halfStroke
        val top = (height - size) / 2f + halfStroke
        arcRect.set(left, top, left + size - stroke, top + size - stroke)

        // Full 360-degree background ring
        canvas.drawArc(arcRect, -90f, 360f, false, trackPaint)

        // Progress arc starting at 12 o'clock
        if (displayedFraction > 0f) {
            canvas.drawArc(arcRect, -90f, 360f * displayedFraction, false, progressPaint)
        }

        // Optional center labels
        if (primaryText.isNotEmpty()) {
            val cx = width / 2f
            val cy = height / 2f
            if (secondaryText.isEmpty()) {
                val offset = (primaryTextPaint.descent() + primaryTextPaint.ascent()) / 2f
                canvas.drawText(primaryText, cx, cy - offset, primaryTextPaint)
            } else {
                canvas.drawText(primaryText, cx, cy + 2f * density, primaryTextPaint)
                canvas.drawText(secondaryText, cx, cy + 17f * density, secondaryTextPaint)
            }
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }
}
