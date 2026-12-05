package com.storeinvoice.app

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.core.graphics.PathParser
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** 24x24 Material-style icon paths. */
object Icons {
    const val HOME = "M10,20v-6h4v6h5v-8h3L12,3 2,12h3v8z"
    const val RECEIPT = "M18,17H6v-2h12V17zM18,13H6v-2h12V13zM18,9H6V7h12V9zM3,22l1.5,-1.5L6,22l1.5,-1.5L9,22l1.5,-1.5L12,22l1.5,-1.5L15,22l1.5,-1.5L18,22l1.5,-1.5L21,22V2l-1.5,1.5L18,2l-1.5,1.5L15,2l-1.5,1.5L12,2l-1.5,1.5L9,2L7.5,3.5L6,2L4.5,3.5L3,2V22z"
    const val BOX = "M12,2l-5.5,9h11z M3,13.5h8v8H3z M13,13.5h8v8h-8z"
    const val PEOPLE = "M16,11c1.66,0 2.99,-1.34 2.99,-3S17.66,5 16,5c-1.66,0 -3,1.34 -3,3s1.34,3 3,3zM8,11c1.66,0 2.99,-1.34 2.99,-3S9.66,5 8,5C6.34,5 5,6.34 5,8s1.34,3 3,3zM8,13c-2.33,0 -7,1.17 -7,3.5V19h14v-2.5c0,-2.33 -4.67,-3.5 -7,-3.5zM16,13c-0.29,0 -0.62,0.02 -0.97,0.05 1.16,0.84 1.97,1.97 1.97,3.45V19h6v-2.5c0,-2.33 -4.67,-3.5 -7,-3.5z"
    const val HISTORY = "M13,3c-4.97,0 -9,4.03 -9,9L1,12l3.89,3.89 0.07,0.14L9,12L6,12c0,-3.87 3.13,-7 7,-7s7,3.13 7,7 -3.13,7 -7,7c-1.93,0 -3.68,-0.79 -4.94,-2.06l-1.42,1.42C8.27,19.99 10.51,21 13,21c4.97,0 9,-4.03 9,-9s-4.03,-9 -9,-9zM12,8v5l4.28,2.54 0.72,-1.21 -3.5,-2.08L13.5,8L12,8z"
    const val BACK = "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z"
    const val MOON = "M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9 9,-4.03 9,-9c0,-0.46 -0.04,-0.92 -0.1,-1.36 -0.98,1.37 -2.58,2.26 -4.4,2.26 -2.98,0 -5.4,-2.42 -5.4,-5.4 0,-1.81 0.89,-3.42 2.26,-4.4C12.92,3.04 12.46,3 12,3z"
    const val SUN = "M12,7c-2.76,0 -5,2.24 -5,5s2.24,5 5,5 5,-2.24 5,-5 -2.24,-5 -5,-5zM2,13h2c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1H2c-0.55,0 -1,0.45 -1,1s0.45,1 1,1zM20,13h2c0.55,0 1,-0.45 1,-1s-0.45,-1 -1,-1h-2c-0.55,0 -1,0.45 -1,1s0.45,1 1,1zM11,2v2c0,0.55 0.45,1 1,1s1,-0.45 1,-1V2c0,-0.55 -0.45,-1 -1,-1s-1,0.45 -1,1zM11,20v2c0,0.55 0.45,1 1,1s1,-0.45 1,-1v-2c0,-0.55 -0.45,-1 -1,-1s-1,0.45 -1,1z"
    const val CHEVRON = "M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z"
}

/** Draws one 24x24 icon path scaled to the view, in a changeable colour. */
class IconView(ctx: Context, d: String, color: Int) : View(ctx) {
    private val path: Path? = PathParser.createPathFromPathData(d)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    fun tint(c: Int) { paint.color = c; invalidate() }
    override fun onDraw(c: Canvas) {
        val p = path ?: return
        val s = min(width, height) / 24f
        c.save(); c.translate((width - 24 * s) / 2f, (height - 24 * s) / 2f); c.scale(s, s); c.drawPath(p, paint); c.restore()
    }
}

/**
 * Floating dark pill navigation. The highlight capsule follows your finger while you drag and
 * springs (elastic overshoot) into the nearest item when you let go; a tap works the same way.
 */
class PillNav(ctx: Context, private val ui: Ui, private val items: List<Pair<String, String>>, private val onSelect: (Int) -> Unit) : View(ctx) {
    private var selected = 0
    private var cx = 0f
    private var indAlpha = 1f
    private var stretch = 1f
    private var dragging = false
    private var downX = 0f
    private var lastTick = -1
    private var anim: ValueAnimator? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val paths: List<Path?> = items.map { PathParser.createPathFromPathData(it.second) }
    private val dim = Color.parseColor("#8E96A3")

    init {
        background = ui.round(ui.pal.nav, 100)
        elevation = ui.dp(10).toFloat()
    }

    private fun itemW() = width / items.size.toFloat()
    private fun center(i: Int) = (i + 0.5f) * itemW()
    private fun index(x: Float) = (x / itemW()).toInt().coerceIn(0, items.size - 1)

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) { super.onSizeChanged(w, h, ow, oh); cx = center(max(selected, 0)) }

    /** Programmatic selection (no callback). -1 hides the highlight (screens that are not tabs). */
    fun select(i: Int) {
        if (i == selected && !dragging) return
        selected = i
        if (width == 0) return
        if (i < 0) animateAlpha(0f) else { animateAlpha(1f); springTo(center(i)) }
    }

    private fun animateAlpha(to: Float) {
        ValueAnimator.ofFloat(indAlpha, to).apply { duration = 200; addUpdateListener { indAlpha = it.animatedValue as Float; invalidate() }; start() }
    }

    private fun springTo(x: Float) {
        anim?.cancel()
        anim = ValueAnimator.ofFloat(cx, x).apply {
            duration = 460; interpolator = OvershootInterpolator(2.4f)
            addUpdateListener { cx = it.animatedValue as Float; invalidate() }; start()
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                downX = e.x; dragging = false; if (indAlpha < 1f) animateAlpha(1f)
                springTo(center(index(e.x))); return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && abs(e.x - downX) > ui.dp(6)) { dragging = true; anim?.cancel() }
                if (dragging) {
                    cx = e.x.coerceIn(itemW() / 2f, width - itemW() / 2f); stretch = 1.08f; invalidate()
                    val i = index(cx)
                    if (i != lastTick) { lastTick = i; performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val up = e.actionMasked == MotionEvent.ACTION_UP
                val i = index(if (dragging) cx else e.x)
                dragging = false; stretch = 1f; lastTick = -1
                if (up) {
                    springTo(center(i))
                    if (i != selected) { selected = i; performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY); onSelect(i) }
                } else if (selected >= 0) springTo(center(selected))
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = itemW(); val h = height.toFloat()
        val ac = ui.pal.accent
        paint.style = Paint.Style.FILL
        paint.color = Color.argb((0x40 * indAlpha).toInt(), Color.red(ac), Color.green(ac), Color.blue(ac))
        val iw = (w - ui.dp(8)) * stretch
        c.drawRoundRect(RectF(cx - iw / 2, ui.dp(7).toFloat(), cx + iw / 2, h - ui.dp(7)), h, h, paint)
        for (i in items.indices) {
            val ic = (i + 0.5f) * w
            val near = max(0f, 1f - abs(cx - ic) / w) * indAlpha
            paint.color = blend(dim, Color.WHITE, near)
            paths[i]?.let { p ->
                val s = ui.dp(22) / 24f
                c.save(); c.translate(ic - ui.dp(11), ui.dp(12).toFloat()); c.scale(s, s); c.drawPath(p, paint); c.restore()
            }
            paint.textSize = ui.dp(10).toFloat() * (1f + 0.08f * near)
            c.drawText(items[i].first, ic, h - ui.dp(11), paint)
        }
    }

    private fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())
}
