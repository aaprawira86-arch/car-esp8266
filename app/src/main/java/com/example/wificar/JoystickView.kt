package com.example.wificar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.min

/** Joystick analog. onMove(x, y): x kanan(+)/kiri(-), y maju(+)/mundur(-), rentang -1..1 */
class JoystickView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var onMove: ((Float, Float) -> Unit)? = null

    private var kx = 0f
    private var ky = 0f

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#232830") }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3C4553"); style = Paint.Style.STROKE; strokeWidth = 6f
    }
    private val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2F3641"); strokeWidth = 4f
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4DABF7") }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B7686"); textSize = 40f; textAlign = Paint.Align.CENTER
    }

    private fun baseRadius() = min(width, height) / 2f - 8f
    private fun knobRadius() = baseRadius() * 0.3f
    private fun maxTravel() = baseRadius() - knobRadius()

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = baseRadius()
        canvas.drawCircle(cx, cy, r, basePaint)
        canvas.drawCircle(cx, cy, r, ringPaint)
        canvas.drawLine(cx - r, cy, cx + r, cy, guidePaint)
        canvas.drawLine(cx, cy - r, cx, cy + r, guidePaint)
        canvas.drawText("▲", cx, cy - r + 50f, arrowPaint)
        canvas.drawText("▼", cx, cy + r - 20f, arrowPaint)
        canvas.drawText("◀", cx - r + 40f, cy + 14f, arrowPaint)
        canvas.drawText("▶", cx + r - 40f, cy + 14f, arrowPaint)
        canvas.drawCircle(cx + kx, cy + ky, knobRadius(), knobPaint)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                var dx = e.x - width / 2f
                var dy = e.y - height / 2f
                val maxT = maxTravel()
                val dist = hypot(dx, dy)
                if (dist > maxT && dist > 0f) {
                    dx = dx / dist * maxT
                    dy = dy / dist * maxT
                }
                kx = dx; ky = dy
                onMove?.invoke(kx / maxT, -ky / maxT)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                kx = 0f; ky = 0f
                onMove?.invoke(0f, 0f)
            }
        }
        invalidate()
        return true
    }
}
