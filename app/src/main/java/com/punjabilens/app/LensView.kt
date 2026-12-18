package com.punjabilens.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/** The big draggable magnifying-glass ring. Release or tap = read what is inside it. */
class LensView(
    c: Context,
    private val onRead: () -> Unit,
    private val onClose: () -> Unit,
    private val onMove: (Int, Int) -> Unit
) : View(c) {

    var busy = false
        set(v) { field = v; invalidate() }

    private val d = resources.displayMetrics.density
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5 * d }
    private val tint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1AFFFFFF }
    private val red = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE53935.toInt() }
    private val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); strokeWidth = 3 * d }
    private var lx = 0f
    private var ly = 0f
    private var closing = false

    private fun cx() = width / 2f + (width / 2f - 4 * d) * 0.707f
    private fun cy() = height / 2f - (height / 2f - 4 * d) * 0.707f

    override fun onDraw(c: Canvas) {
        val r = width / 2f
        ring.color = if (busy) 0xFFFFC107.toInt() else 0xFF2196F3.toInt()
        c.drawCircle(r, r, r - 4 * d, tint)
        c.drawCircle(r, r, r - 4 * d, ring)
        c.drawCircle(cx(), cy(), 18 * d, red)
        val k = 7 * d
        c.drawLine(cx() - k, cy() - k, cx() + k, cy() + k, cross)
        c.drawLine(cx() - k, cy() + k, cx() + k, cy() - k, cross)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lx = e.rawX; ly = e.rawY
                closing = Math.hypot((e.x - cx()).toDouble(), (e.y - cy()).toDouble()) < 26 * d
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (e.rawX - lx).toInt(); val dy = (e.rawY - ly).toInt()
                lx += dx; ly += dy
                if (!closing) onMove(dx, dy)
            }
            MotionEvent.ACTION_UP -> if (closing) onClose() else onRead()
        }
        return true
    }
}

/** The small round button parked in the screen corner. */
class CornerButton(c: Context, onTap: () -> Unit) : View(c) {
    private val d = resources.displayMetrics.density
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF9800.toInt() }
    private val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt(); style = Paint.Style.STROKE; strokeWidth = 4 * d; strokeCap = Paint.Cap.ROUND
    }

    init { setOnClickListener { onTap() } }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        c.drawCircle(w / 2, w / 2, w / 2, bg)
        c.drawCircle(w * 0.45f, w * 0.45f, w * 0.2f, fg)
        c.drawLine(w * 0.6f, w * 0.6f, w * 0.78f, w * 0.78f, fg)
    }
}
