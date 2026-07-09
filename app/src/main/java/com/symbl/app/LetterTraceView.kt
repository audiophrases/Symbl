package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Letter Trace — multisensory letterform training (Orton-Gillingham style):
 * see the letter, hear its name and a keyword, and FEEL its shape by tracing
 * with haptic feedback. Focuses on reversal-prone letters and digits.
 */
class LetterTraceView(context: Context) : BaseGameView(context, "trace", Ui.LETTERS, Ui.LETTERS_DEEP) {

    override val title get() = L.t("Letter Trace", "Traça Lletres")
    override val totalTrials = 5

    override fun instruction() = L.t(
        "Trace the glowing letter with your finger, stroke by stroke. Follow the pulsing dot — feel the shape as you go.",
        "Resegueix la lletra amb el dit, traç a traç. Segueix el punt que batega — sent la forma mentre avances."
    )

    private var glyph = 'b'
    private var strokes: List<List<FloatArray>> = emptyList()  // resampled [x,y] points per stroke
    private var strokeIdx = 0
    private var progressIdx = 0
    private var offPathEvents = 0
    private var lastBuzz = 0L
    private var lastHapticMark = 0
    private var fingerX = -1f
    private var fingerY = -1f
    private var pulse = 0f
    private val box = RectF()
    private val usedGlyphs = HashSet<Char>()

    private val donePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Ui.LETTERS; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val restPaint = Paint(donePaint).apply { color = Ui.withAlpha(Ui.INK, 36) }
    private val futurePaint = Paint(donePaint).apply { color = Ui.withAlpha(Ui.INK, 22) }

    override fun startTrial() {
        val pool = LetterStrokes.poolForLevel(level).filter { it !in usedGlyphs }
        glyph = (pool.ifEmpty { LetterStrokes.poolForLevel(level) }).random()
        usedGlyphs.add(glyph)
        strokeIdx = 0
        progressIdx = 0
        offPathEvents = 0
        lastHapticMark = 0
        layoutBox()
        strokes = LetterStrokes.glyphs[glyph]!!.map { resample(smooth(it)) }
        val example = LetterStrokes.exampleFor(glyph)
        if (example != null) Speaker.say(L.t("$glyph. as in $example", "$glyph. com a $example"))
        else Speaker.say(glyph.toString())
    }

    private fun layoutBox() {
        val w = width.toFloat(); val h = height.toFloat()
        val side = minOf(w - dp(64f), h * 0.56f)
        val cx = w / 2f
        val top = contentTop() + dp(110f)
        box.set(cx - side / 2f, top, cx + side / 2f, top + side)
    }

    /** Chaikin smoothing, two rounds. */
    private fun smooth(pts: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        var cur = pts
        repeat(2) {
            if (cur.size < 3) return@repeat
            val out = ArrayList<Pair<Float, Float>>()
            out.add(cur.first())
            for (i in 0 until cur.size - 1) {
                val (x0, y0) = cur[i]; val (x1, y1) = cur[i + 1]
                out.add((x0 * 0.75f + x1 * 0.25f) to (y0 * 0.75f + y1 * 0.25f))
                out.add((x0 * 0.25f + x1 * 0.75f) to (y0 * 0.25f + y1 * 0.75f))
            }
            out.add(cur.last())
            cur = out
        }
        return cur
    }

    /** Map to screen space and resample at ~4dp steps. */
    private fun resample(pts: List<Pair<Float, Float>>): List<FloatArray> {
        val step = dp(4f)
        val screen = pts.map { floatArrayOf(box.left + it.first * box.width(), box.top + it.second * box.height()) }
        val out = ArrayList<FloatArray>()
        out.add(screen[0])
        var carry = 0f
        for (i in 0 until screen.size - 1) {
            val a = screen[i]; val b = screen[i + 1]
            val seg = hypot((b[0] - a[0]).toDouble(), (b[1] - a[1]).toDouble()).toFloat()
            if (seg <= 0f) continue
            var d = step - carry
            while (d < seg) {
                val t = d / seg
                out.add(floatArrayOf(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t))
                d += step
            }
            carry = (carry + seg) % step
        }
        out.add(screen.last())
        return out
    }

    override fun update(dt: Float) {
        pulse += dt * 4f
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (strokeIdx >= strokes.size) return false
        when (e.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                fingerX = e.x; fingerY = e.y
                followPath(e.x, e.y)
                return true
            }
            MotionEvent.ACTION_UP -> { fingerX = -1f; fingerY = -1f; return true }
        }
        return false
    }

    private fun followPath(x: Float, y: Float) {
        val pts = strokes[strokeIdx]
        val tol = dp(36f)
        val lookahead = 18  // ~72dp of path
        var advanced = false
        val maxIdx = (progressIdx + lookahead).coerceAtMost(pts.size - 1)
        for (i in maxIdx downTo progressIdx) {
            val d = hypot((pts[i][0] - x).toDouble(), (pts[i][1] - y).toDouble()).toFloat()
            if (d < tol) {
                if (i > progressIdx) { progressIdx = i; advanced = true }
                break
            }
        }
        if (advanced) {
            val pct = progressIdx * 10 / pts.size
            if (pct > lastHapticMark) { lastHapticMark = pct; Haptics.tick() }
            if (progressIdx >= pts.size - 2) strokeDone()
        } else {
            // finger far from the live point -> off-path buzz (throttled)
            val cur = pts[progressIdx]
            val d = hypot((cur[0] - x).toDouble(), (cur[1] - y).toDouble()).toFloat()
            if (d > tol * 1.6f && System.currentTimeMillis() - lastBuzz > 500) {
                lastBuzz = System.currentTimeMillis()
                offPathEvents++
                Haptics.error()
            }
        }
    }

    private fun strokeDone() {
        strokeIdx++
        progressIdx = 0
        lastHapticMark = 0
        if (strokeIdx >= strokes.size) {
            val pts = (14 - 3 * offPathEvents).coerceAtLeast(4)
            finishTrial(offPathEvents <= 2, pts, showMs = 1000)
        } else {
            Sfx.tick()
        }
    }

    override fun drawTrial(canvas: Canvas) {
        layoutIfNeeded()
        val w = width.toFloat()
        val heading = if (glyph.isDigit()) L.t("Trace the number", "Traça el nombre")
                      else L.t("Trace the letter", "Traça la lletra")
        canvas.textCentered(heading, w / 2f, contentTop() + dp(40f), textPaint(Ui.INK, dp(22f)))
        canvas.textCentered(glyph.toString(), w / 2f, contentTop() + dp(84f),
            textPaint(Ui.withAlpha(Ui.INK, 110), dp(34f)))

        canvas.card(box, dp(26f), fillPaint(0xFFFFFFFF.toInt()), dp(4f))

        val thick = dp(26f)
        donePaint.strokeWidth = thick
        restPaint.strokeWidth = thick
        futurePaint.strokeWidth = thick

        for (i in strokes.indices) {
            when {
                i < strokeIdx -> drawPoly(canvas, strokes[i], 0, strokes[i].size - 1, donePaint)
                i == strokeIdx -> {
                    drawPoly(canvas, strokes[i], 0, strokes[i].size - 1, restPaint)
                    if (progressIdx > 0) drawPoly(canvas, strokes[i], 0, progressIdx, donePaint)
                }
                else -> drawPoly(canvas, strokes[i], 0, strokes[i].size - 1, futurePaint)
            }
        }

        // pulsing guide dot at the live point
        if (strokeIdx < strokes.size) {
            val cur = strokes[strokeIdx][progressIdx]
            val r = dp(13f) + sin(pulse) * dp(3f)
            canvas.drawCircle(cur[0], cur[1], r + dp(8f), fillPaint(Ui.withAlpha(Ui.GOLD, 90)))
            canvas.drawCircle(cur[0], cur[1], r, fillPaint(Ui.GOLD))
            // arrow hint toward the next point
            val next = strokes[strokeIdx][(progressIdx + 8).coerceAtMost(strokes[strokeIdx].size - 1)]
            val ang = Math.atan2((next[1] - cur[1]).toDouble(), (next[0] - cur[0]).toDouble())
            val ax = cur[0] + Math.cos(ang).toFloat() * dp(30f)
            val ay = cur[1] + Math.sin(ang).toFloat() * dp(30f)
            val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Ui.withAlpha(Ui.INK, 120); strokeWidth = dp(4f); strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
            }
            canvas.drawLine(cur[0], cur[1], ax, ay, ap)
        }

        canvas.textCentered(
            L.t("stroke ${strokeIdx + 1} of ${strokes.size}", "traç ${strokeIdx + 1} de ${strokes.size}"),
            w / 2f, box.bottom + dp(34f), softText)
    }

    private fun layoutIfNeeded() {
        if (box.width() <= 0f && width > 0) {
            layoutBox()
            strokes = LetterStrokes.glyphs[glyph]!!.map { resample(smooth(it)) }
        }
    }

    private fun drawPoly(canvas: Canvas, pts: List<FloatArray>, from: Int, to: Int, paint: Paint) {
        if (to <= from) return
        val path = Path()
        path.moveTo(pts[from][0], pts[from][1])
        for (i in from + 1..to) path.lineTo(pts[i][0], pts[i][1])
        canvas.drawPath(path, paint)
    }

    override fun drawFeedback(canvas: Canvas) {
        layoutIfNeeded()
        val w = width.toFloat()
        canvas.card(box, dp(26f), fillPaint(0xFFFFFFFF.toInt()), dp(4f))
        donePaint.strokeWidth = dp(26f)
        for (s in strokes) drawPoly(canvas, s, 0, s.size - 1, donePaint)
        canvas.textCentered(glyph.toString(), w / 2f, contentTop() + dp(84f),
            textPaint(Ui.LETTERS_DEEP, dp(40f)))
        val word = LetterStrokes.exampleFor(glyph)
        if (word != null) canvas.textCentered(
            L.t("$glyph as in $word", "«$glyph» com a $word"),
            w / 2f, box.bottom + dp(34f), textPaint(Ui.LETTERS_DEEP, dp(22f)))
    }
}
