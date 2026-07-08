package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View

/** Shared palette + drawing helpers. Cream background, high contrast, dyslexia-friendly. */
object Ui {
    const val BG = 0xFFFAF4E8.toInt()          // warm cream (reduces glare vs pure white)
    const val INK = 0xFF2B2B33.toInt()          // near-black ink
    const val INK_SOFT = 0xFF6E6A5E.toInt()     // soft ink for subtitles
    const val CARD = 0xFFFFFFFF.toInt()
    const val CARD_EDGE = 0xFFEDE4D3.toInt()
    const val LETTERS = 0xFFE8604C.toInt()      // coral — dyslexia track
    const val LETTERS_DEEP = 0xFFC74A38.toInt()
    const val NUMBERS = 0xFF1FA8A0.toInt()      // teal — dyscalculia track
    const val NUMBERS_DEEP = 0xFF15807A.toInt()
    const val GOLD = 0xFFF5B841.toInt()
    const val GOOD = 0xFF43A860.toInt()
    const val BAD = 0xFFD95757.toInt()
    const val PURPLE = 0xFF7A6FF0.toInt()

    val heavy: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    val book: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

    fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

    fun mix(a: Int, b: Int, t: Float): Int {
        val tt = t.coerceIn(0f, 1f)
        fun ch(sa: Int, sb: Int) = (sa + ((sb - sa) * tt)).toInt()
        return Color.argb(
            ch(Color.alpha(a), Color.alpha(b)),
            ch(Color.red(a), Color.red(b)),
            ch(Color.green(a), Color.green(b)),
            ch(Color.blue(a), Color.blue(b))
        )
    }
}

fun View.dp(v: Float): Float = v * resources.displayMetrics.density
fun Context.dp(v: Float): Float = v * resources.displayMetrics.density

/** Paint pre-set for filled shapes. */
fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    this.color = color
}

/** Paint pre-set for text. */
fun textPaint(color: Int, size: Float, tf: Typeface = Ui.heavy, spacing: Float = 0.05f): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
        textSize = size
        typeface = tf
        letterSpacing = spacing
        textAlign = Paint.Align.CENTER
    }

/** Draws text centered vertically on the given y (baseline corrected). */
fun Canvas.textCentered(text: String, x: Float, y: Float, p: Paint) {
    val off = (p.descent() + p.ascent()) / 2f
    drawText(text, x, y - off, p)
}

/** Rounded card with soft drop shadow. */
fun Canvas.card(r: RectF, radius: Float, paint: Paint, shadow: Float) {
    if (shadow > 0f) {
        val sp = fillPaint(Ui.withAlpha(0xFF3A2E1A.toInt(), 24))
        val sr = RectF(r.left, r.top + shadow * 0.6f, r.right, r.bottom + shadow)
        drawRoundRect(sr, radius, radius, sp)
    }
    drawRoundRect(r, radius, radius, paint)
}

/** Five-point star path centered at (cx, cy). */
fun starPath(cx: Float, cy: Float, outer: Float): Path {
    val p = Path()
    val inner = outer * 0.45f
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = Math.PI / 2 + i * Math.PI / 5
        val x = cx + (r * Math.cos(a)).toFloat()
        val y = cy - (r * Math.sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

/** Vertical soft gradient paint for headers. */
fun gradientPaint(x0: Float, y0: Float, x1: Float, y1: Float, c0: Int, c1: Int): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(x0, y0, x1, y1, c0, c1, Shader.TileMode.CLAMP)
    }
