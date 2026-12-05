package com.storeinvoice.app

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.LruCache
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL

/** One place for every colour. Change these to retheme the whole app. */
class Pal(val dark: Boolean) {
    private fun c(s: String) = Color.parseColor(s)
    val bg = c(if (dark) "#0E1013" else "#F3F5F7")
    val surface = c(if (dark) "#191C21" else "#FFFFFF")
    val field = c(if (dark) "#23272E" else "#EEF1F4")
    val stroke = c(if (dark) "#2A2F37" else "#E1E6EB")
    val ink = c(if (dark) "#ECEFF3" else "#15202B")
    val sub = c(if (dark) "#98A2B0" else "#667585")
    val accent = c(if (dark) "#2DD4BF" else "#0F766E")
    val onAccent = c(if (dark) "#062B27" else "#FFFFFF")
    val accentSoft = c(if (dark) "#2A2DD4BF" else "#1F0F766E")
    val nav = c(if (dark) "#2A2D33" else "#17181B")
    val heroA = c(if (dark) "#0F766E" else "#14B8A6")
    val heroB = c(if (dark) "#134E4A" else "#0F766E")
}

/** Small programmatic-UI toolkit (no layout XML, no UI libraries): rounded surfaces, pill buttons, motion. */
class Ui(val a: Activity, val dark: Boolean) {
    val density = a.resources.displayMetrics.density
    val pal = Pal(dark)
    fun dp(i: Int) = (i * density).toInt()
    val ink get() = pal.ink
    val sub get() = pal.sub
    val accent get() = pal.accent
    private val cache = object : LruCache<String, Bitmap>(24) {}
    private val main = Handler(Looper.getMainLooper())

    fun round(color: Int, r: Int, stroke: Int = 0, sw: Int = 0) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat(); if (sw > 0) setStroke(dp(sw), stroke)
    }

    fun lp(w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT, wt: Float = 0f, m: Int = 0) =
        LinearLayout.LayoutParams(w, h, wt).also { it.setMargins(dp(m), dp(m), dp(m), dp(m)) }

    fun text(s: String, size: Float = 14f, bold: Boolean = false, color: Int = ink): TextView = TextView(a).apply {
        text = s; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD)
    }
    fun h2(s: String) = text(s, 15f, true, accent).also { it.setPadding(dp(4), dp(18), 0, dp(2)) }

    // ---------- motion ----------
    @SuppressLint("ClickableViewAccessibility")
    fun pressable(v: View) {
        v.setOnTouchListener { view, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(OvershootInterpolator(3f)).start()
            }
            false
        }
    }
    fun appear(v: View, delay: Long = 0) {
        v.alpha = 0f; v.translationY = dp(18).toFloat()
        v.animate().alpha(1f).translationY(0f).setStartDelay(delay).setDuration(280).setInterpolator(DecelerateInterpolator()).start()
    }
    fun stagger(g: ViewGroup) { for (i in 0 until g.childCount) appear(g.getChildAt(i), minOf(i, 9) * 40L) }

    // ---------- buttons ----------
    fun btn(label: String, fill: Boolean = true, onClick: () -> Unit): Button = Button(a).apply {
        text = label; isAllCaps = false; textSize = 14f; setTypeface(null, Typeface.BOLD); stateListAnimator = null; elevation = 0f
        setTextColor(if (fill) pal.onAccent else accent)
        background = round(if (fill) pal.accent else pal.accentSoft, 28)
        minHeight = dp(46); minimumHeight = dp(46); setPadding(dp(18), 0, dp(18), 0)
        layoutParams = lp(m = 4)
        setOnClickListener { onClick() }; pressable(this)
    }

    fun iconBtn(path: String, size: Int = 44, onClick: () -> Unit): FrameLayout = FrameLayout(a).apply {
        background = round(pal.surface, 40, pal.stroke, 1); layoutParams = lp(dp(size), dp(size))
        addView(IconView(a, path, ink), FrameLayout.LayoutParams(dp(size * 11 / 20 + 4), dp(size * 11 / 20 + 4), Gravity.CENTER))
        setOnClickListener { onClick() }; pressable(this)
    }

    // ---------- inputs ----------
    private fun styleField(e: EditText) = e.apply {
        background = round(pal.field, 14); setPadding(dp(14), dp(12), dp(14), dp(12)); textSize = 15f
        setTextColor(ink); setHintTextColor(sub); layoutParams = lp(m = 2)
    }

    fun field(hint: String, value: String = "", type: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, onChange: ((String) -> Unit)? = null): EditText =
        styleField(EditText(a).apply {
            this.hint = hint; setText(value); inputType = type; setSingleLine(type and InputType.TYPE_TEXT_FLAG_MULTI_LINE == 0)
            if (onChange != null) addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { onChange(s.toString()) }
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, af: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            })
        })

    fun autoField(hint: String, value: String, items: List<String>, onChange: ((String) -> Unit)? = null): AutoCompleteTextView =
        styleField(AutoCompleteTextView(a).apply {
            this.hint = hint; setText(value); setSingleLine(); threshold = 1
            setAdapter(ArrayAdapter(a, android.R.layout.simple_dropdown_item_1line, items))
            if (onChange != null) addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { onChange(s.toString()) }
                override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, af: Int) {}
                override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
            })
        }) as AutoCompleteTextView

    /** Field-styled drop-down; opens a themed list dialog. */
    fun spinner(items: List<String>, sel: Int = 0, onPick: (Int) -> Unit): TextView = TextView(a).apply {
        fun set(i: Int) { text = (items.getOrNull(i) ?: "") + "   ▾" }
        set(sel); textSize = 15f; setTextColor(ink); background = round(pal.field, 14); setPadding(dp(14), dp(13), dp(14), dp(13)); layoutParams = lp(m = 2)
        setOnClickListener { AlertDialog.Builder(a).setItems(items.toTypedArray()) { _, i -> set(i); onPick(i) }.show() }
    }

    val NUM = InputType.TYPE_CLASS_NUMBER
    val DEC = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
    val PLAIN = InputType.TYPE_CLASS_TEXT
    val EMAIL = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
    val PHONE = InputType.TYPE_CLASS_PHONE
    val URI = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI

    // ---------- containers ----------
    private fun label(v: View): TextView? {
        val h = (v as? EditText)?.hint?.toString()
        return if (h.isNullOrEmpty()) null else text(h, 12f, true, sub).also { it.setPadding(dp(6), dp(10), 0, dp(2)) }
    }
    fun col(vararg v: View, pad: Int = 16): LinearLayout = LinearLayout(a).apply {
        orientation = LinearLayout.VERTICAL; setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
        v.forEach { c -> label(c)?.let { addView(it) }; addView(c) }
    }
    fun row(vararg v: View): LinearLayout = LinearLayout(a).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        v.forEach { c ->
            val l = label(c)
            if (l == null) {
                val p = c.layoutParams as? LinearLayout.LayoutParams
                if (c is Button && p != null && p.width == ViewGroup.LayoutParams.MATCH_PARENT && p.weight == 0f) c.layoutParams = lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f, 4)
                addView(c)
            } else {
                val w = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; layoutParams = (c.layoutParams as? LinearLayout.LayoutParams)?.takeIf { it.width != ViewGroup.LayoutParams.MATCH_PARENT || it.weight > 0f } ?: lp(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) }
                c.layoutParams = lp(m = 2); w.addView(l); w.addView(c); addView(w)
            }
        }
    }
    fun card(vararg v: View): LinearLayout = col(*v, pad = 14).apply {
        background = round(pal.surface, 20, pal.stroke, 1); elevation = dp(2).toFloat(); layoutParams = lp(m = 6)
    }
    fun clickable(v: View, onClick: () -> Unit) = v.apply { isClickable = true; setOnClickListener { onClick() }; pressable(this) }
    fun scroll(v: View) = ScrollView(a).apply { addView(v); isFillViewport = true; isVerticalScrollBarEnabled = false }
    fun toast(s: String) = Toast.makeText(a, s, Toast.LENGTH_LONG).show()
    fun confirm(msg: String, yes: () -> Unit) { AlertDialog.Builder(a).setMessage(msg).setPositiveButton("Yes") { _, _ -> yes() }.setNegativeButton("Cancel", null).show() }

    /** Form dialog; onSave returns an error message (dialog stays open) or null (dialog closes). */
    fun form(title: String, vararg v: View, onSave: () -> String?) {
        val d = AlertDialog.Builder(a).setTitle(title).setView(scroll(col(*v))).setPositiveButton("Save", null).setNegativeButton("Cancel", null).create()
        d.show()
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { val e = onSave(); if (e == null) d.dismiss() else toast(e) }
    }

    fun loadImage(url: String, iv: ImageView) {
        iv.setImageDrawable(null)
        if (url.isBlank()) return
        cache.get(url)?.let { iv.setImageBitmap(it); return }
        Thread {
            try {
                val c = URL(url).openConnection() as HttpURLConnection; c.connectTimeout = 6000; c.readTimeout = 8000
                val bmp = BitmapFactory.decodeStream(c.inputStream)
                if (bmp != null) { cache.put(url, bmp); main.post { iv.setImageBitmap(bmp) } }
            } catch (e: Exception) { /* offline or bad URL: leave blank */ }
        }.start()
    }
}
