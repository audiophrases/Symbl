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

/**
 * Shared palette + drawing helpers. Warm cream by default (reduces glare),
 * with a dark theme and an optional OpenDyslexic typeface — call [apply]
 * before building any screen.
 */
object Ui {
    var BG = 0xFFFAF4E8.toInt(); private set
    var INK = 0xFF2B2B33.toInt(); private set
    var INK_SOFT = 0xFF6E6A5E.toInt(); private set
    var CARD = 0xFFFFFFFF.toInt(); private set
    var CARD_EDGE = 0xFFEDE4D3.toInt(); private set
    var LETTERS = 0xFFE8604C.toInt(); private set      // coral — dyslexia track
    var LETTERS_DEEP = 0xFFC74A38.toInt(); private set
    var NUMBERS = 0xFF1FA8A0.toInt(); private set      // teal — dyscalculia track
    var NUMBERS_DEEP = 0xFF15807A.toInt(); private set
    var GOLD = 0xFFF5B841.toInt(); private set
    var GOOD = 0xFF43A860.toInt(); private set
    var BAD = 0xFFD95757.toInt(); private set
    var PURPLE = 0xFF7A6FF0.toInt(); private set

    var heavy: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); private set
    var book: Typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL); private set

    private var dysHeavy: Typeface? = null
    private var dysBook: Typeface? = null

    /** Re-reads theme + font settings. Call in every Activity before views are built. */
    fun apply(context: Context) {
        if (Store.dark) {
            BG = 0xFF1B1A17.toInt()
            INK = 0xFFEFE9DC.toInt()
            INK_SOFT = 0xFFA9A294.toInt()
            CARD = 0xFF2A2823.toInt()
            CARD_EDGE = 0xFF3A372F.toInt()
            LETTERS = 0xFFF0705C.toInt()
            LETTERS_DEEP = 0xFFFF9A88.toInt()
            NUMBERS = 0xFF27B6AD.toInt()
            NUMBERS_DEEP = 0xFF5BD6CD.toInt()
            GOLD = 0xFFF5C05C.toInt()
            GOOD = 0xFF57C176.toInt()
            BAD = 0xFFE86D6D.toInt()
            PURPLE = 0xFF968CF5.toInt()
        } else {
            BG = 0xFFFAF4E8.toInt()
            INK = 0xFF2B2B33.toInt()
            INK_SOFT = 0xFF6E6A5E.toInt()
            CARD = 0xFFFFFFFF.toInt()
            CARD_EDGE = 0xFFEDE4D3.toInt()
            LETTERS = 0xFFE8604C.toInt()
            LETTERS_DEEP = 0xFFC74A38.toInt()
            NUMBERS = 0xFF1FA8A0.toInt()
            NUMBERS_DEEP = 0xFF15807A.toInt()
            GOLD = 0xFFF5B841.toInt()
            GOOD = 0xFF43A860.toInt()
            BAD = 0xFFD95757.toInt()
            PURPLE = 0xFF7A6FF0.toInt()
        }
        if (Store.dyslexicFont) {
            if (dysHeavy == null) {
                try {
                    dysHeavy = Typeface.createFromAsset(context.assets, "fonts/OpenDyslexic-Bold.otf")
                    dysBook = Typeface.createFromAsset(context.assets, "fonts/OpenDyslexic-Regular.otf")
                } catch (_: Exception) { /* assets missing: keep system font */ }
            }
            heavy = dysHeavy ?: Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            book = dysBook ?: Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        } else {
            heavy = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            book = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
    }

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

/** Like [textCentered], but shrinks the text size so it never exceeds maxWidth. */
fun Canvas.textCenteredFit(text: String, x: Float, y: Float, p: Paint, maxWidth: Float) {
    val tw = p.measureText(text)
    if (tw > maxWidth && tw > 0f) {
        val old = p.textSize
        p.textSize = old * (maxWidth / tw)
        textCentered(text, x, y, p)
        p.textSize = old
    } else {
        textCentered(text, x, y, p)
    }
}

/** Draws left-aligned text on a baseline, shrinking to fit maxWidth. */
fun Canvas.textFit(text: String, x: Float, baselineY: Float, p: Paint, maxWidth: Float) {
    val tw = p.measureText(text)
    if (tw > maxWidth && tw > 0f) {
        val old = p.textSize
        p.textSize = old * (maxWidth / tw)
        drawText(text, x, baselineY, p)
        p.textSize = old
    } else {
        drawText(text, x, baselineY, p)
    }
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
