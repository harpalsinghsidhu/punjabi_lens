package com.punjabilens.app

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams as LP
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Once switched on in Accessibility settings, Android keeps this running (even after reboot).
 * Shows a corner button; tapping it grows a lens. The lens reads the on-screen text under it.
 */
class LensService : AccessibilityService() {
    private lateinit var wm: WindowManager
    private lateinit var speaker: Speaker
    private var button: View? = null
    private var lens: LensView? = null
    private val lensLp by lazy { newLp(dp(300), Gravity.TOP or Gravity.START) }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun newLp(size: Int, g: Int) = LP(
        size, size, LP.TYPE_ACCESSIBILITY_OVERLAY,
        LP.FLAG_NOT_FOCUSABLE or LP.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT
    ).apply { gravity = g }

    override fun onServiceConnected() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        speaker = Speaker(this)
        showButton()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() { speaker.stop() }
    override fun onDestroy() { removeAll(); speaker.shutdown(); super.onDestroy() }

    private fun removeAll() {
        listOf(button, lens).forEach { v -> try { if (v != null) wm.removeView(v) } catch (_: Exception) {} }
        button = null; lens = null
    }

    private fun showButton() {
        removeAll(); speaker.stop()
        val b = CornerButton(this) { showLens() }
        val lp = newLp(dp(56), Gravity.BOTTOM or Gravity.END).apply { x = dp(12); y = dp(110) }
        wm.addView(b, lp); button = b
    }

    private fun showLens() {
        removeAll()
        val m = resources.displayMetrics
        lensLp.x = (m.widthPixels - lensLp.width) / 2
        lensLp.y = (m.heightPixels - lensLp.height) / 2
        val v = LensView(this, { read() }, { showButton() }) { dx, dy ->
            lensLp.x += dx; lensLp.y += dy
            lens?.let { wm.updateViewLayout(it, lensLp) }
        }
        wm.addView(v, lensLp); lens = v
    }

    private fun read() {
        val v = lens ?: return
        val loc = IntArray(2); v.getLocationOnScreen(loc)
        val q = v.width / 4   // only the middle of the lens counts
        val zone = Rect(loc[0] + q, loc[1] + q, loc[0] + v.width - q, loc[1] + v.height - q)
        val found = ArrayList<Pair<Rect, String>>()
        rootInActiveWindow?.let { collect(it, zone, found) }
        val text = found.sortedWith(compareBy({ it.first.top }, { it.first.left }))
            .map { it.second }.distinct().joinToString(". ")
        v.busy = true
        val done: () -> Unit = { lens?.busy = false }
        speaker.say(if (text.isBlank()) Speaker.NOTHING else text, done)
    }

    private fun collect(n: AccessibilityNodeInfo, zone: Rect, out: MutableList<Pair<Rect, String>>) {
        if (!n.isVisibleToUser) return
        val t = (n.text ?: n.contentDescription)?.toString()
        if (!t.isNullOrBlank() && n.packageName?.toString() != packageName) {
            val r = Rect(); n.getBoundsInScreen(r)
            if (Rect.intersects(r, zone)) out.add(r to t.trim())
        }
        for (i in 0 until n.childCount) n.getChild(i)?.let { collect(it, zone, out) }
    }
}
