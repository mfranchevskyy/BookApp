package com.example.bookapptest.utils

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.example.bookapptest.R

fun View.addPressAnimationWithRipple(rippleDrawable: CircularRippleDrawable, scaleFactor: Float = 0.9f, duration: Long = 100) {
    this.setOnTouchListener { view, event ->
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // Trigger ripple animation
                rippleDrawable.startRipple()
                rippleDrawable.animateRipple()

                // Scale down for press effect
                view.animate()
                    .scaleX(scaleFactor)
                    .scaleY(scaleFactor)
                    .setDuration(duration)
                    .start()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // Revert to normal size
                view.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(duration)
                    .start()
            }
        }
        false
    }
}

class CircularRippleDrawable(private val rippleColor: Int) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = rippleColor
        alpha = 80 // Adjust opacity for the ripple effect
    }

    private var rippleRadius = 0f
    private var maxRippleRadius = 0f

    override fun draw(canvas: Canvas) {
        val centerX = bounds.centerX().toFloat()
        val centerY = bounds.centerY().toFloat()
        canvas.drawCircle(centerX, centerY, rippleRadius, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    override fun getOpacity(): Int {
        return android.graphics.PixelFormat.TRANSLUCENT
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        maxRippleRadius = bounds.width().coerceAtLeast(bounds.height()) / 2f
    }

    fun startRipple() {
        rippleRadius = 0f
        invalidateSelf()
    }

    fun animateRipple() {
        ValueAnimator.ofFloat(0f, maxRippleRadius).apply {
            duration = 300
            addUpdateListener {
                rippleRadius = it.animatedValue as Float
                invalidateSelf()
            }
            start()
        }
    }
}


