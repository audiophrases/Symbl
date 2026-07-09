package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Dot Duel — approximate number system (ANS) training. Two dot clouds appear;
 * pick the side with more dots. The ratio between sides shrinks as level rises,
 * exposure time drops, and on half the trials total dot AREA is equated between
 * sides so surface cannot be used as a shortcut (a standard control in ANS research).
 */
class DotDuelView(context: Context) : BaseGameView(context, "dots", Ui.NUMBERS, Ui.NUMBERS_DEEP) {

    override val title get() = L.t("Dot Duel", "Duel de Punts")
    override val totalTrials = 14

    override fun instruction() = L.t(
        "Two clouds of dots appear. Tap the side that has MORE dots. Trust your eyes — no counting time!",
        "Apareixen dos núvols de punts. Toca el costat que en té MÉS. Confia en els ulls — no hi ha temps per comptar!"
    )

    private class Dot(val x: Float, val y: Float, val r: Float)

    private var leftDots = listOf<Dot>()
    private var rightDots = listOf<Dot>()
    private var leftCount = 0
    private var rightCount = 0
    private var shownAt = 0L
    private var exposureMs = 0L      // 0 = unlimited
    private var answered = false

    private val panelL = RectF()
    private val panelR = RectF()

    override fun startTrial() {
        val ratios = floatArrayOf(2.0f, 1.7f, 1.5f, 1.35f, 1.25f, 1.18f, 1.12f)
        val ratio = ratios[(level - 1).coerceIn(0, ratios.size - 1)]
        exposureMs = when {
            level <= 2 -> 0L
            level <= 4 -> 1500L
            level <= 6 -> 1000L
            else -> 700L
        }
        val base = Random.nextInt(6, 9 + 2 * level.coerceAtMost(8))
        var big = (base * ratio).roundToInt()
        if (big == base) big = base + 1
        val leftIsBig = Random.nextBoolean()
        leftCount = if (leftIsBig) big else base
        rightCount = if (leftIsBig) base else big

        layoutPanels()
        val equateArea = Random.nextBoolean()
        leftDots = scatter(panelL, leftCount)
        rightDots = scatter(panelR, rightCount)
        if (equateArea) {
            // scale radii so both sides have the same total dot area
            val areaL = leftDots.sumOf { (it.r * it.r).toDouble() }
            val areaR = rightDots.sumOf { (it.r * it.r).toDouble() }
            val k = sqrt(areaL / areaR).toFloat()
            rightDots = rightDots.map { Dot(it.x, it.y, it.r * k) }
        }
        shownAt = System.currentTimeMillis()
        answered = false
    }

    private fun layoutPanels() {
        val w = width.toFloat(); val h = height.toFloat()
        val top = contentTop() + dp(64f)
        val bottom = h - dp(60f)
        panelL.set(dp(14f), top, w / 2f - dp(7f), bottom)
        panelR.set(w / 2f + dp(7f), top, w - dp(14f), bottom)
    }

    private fun scatter(panel: RectF, count: Int): List<Dot> {
        val dots = ArrayList<Dot>()
        val pad = dp(14f)
        var attempts = 0
        while (dots.size < count && attempts < 4000) {
            attempts++
            val r = dp(6f) + Random.nextFloat() * dp(8f)
            val x = panel.left + pad + r + Random.nextFloat() * (panel.width() - 2 * (pad + r))
            val y = panel.top + pad + r + Random.nextFloat() * (panel.height() - 2 * (pad + r))
            val ok = dots.all { d ->
                val dx = d.x - x; val dy = d.y - y
                dx * dx + dy * dy > (d.r + r + dp(4f)) * (d.r + r + dp(4f))
            }
            if (ok) dots.add(Dot(x, y, r))
        }
        return dots
    }

    private fun hidden(): Boolean =
        exposureMs > 0 && System.currentTimeMillis() - shownAt > exposureMs && !answered

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN) return false
        val left = panelL.contains(e.x, e.y)
        val right = panelR.contains(e.x, e.y)
        if (!left && !right) return false
        answered = true
        val correct = if (left) leftCount > rightCount else rightCount > leftCount
        finishTrial(correct, if (correct) 10 + level else 0, showMs = 900)
        return true
    }

    override fun drawTrial(canvas: Canvas) {
        if (panelL.width() <= 0f) layoutPanels()
        canvas.textCentered(L.t("Which side has MORE?", "Quin costat en té MÉS?"), width / 2f, contentTop() + dp(34f),
            textPaint(Ui.INK, dp(21f)))
        drawPanel(canvas, panelL, leftDots, Ui.NUMBERS)
        drawPanel(canvas, panelR, rightDots, Ui.PURPLE)
        if (hidden()) {
            canvas.card(panelL, dp(22f), fillPaint(Ui.withAlpha(Ui.INK, 200)), 0f)
            canvas.card(panelR, dp(22f), fillPaint(Ui.withAlpha(Ui.INK, 200)), 0f)
            canvas.textCentered("?", panelL.centerX(), panelL.centerY(), textPaint(Ui.BG, dp(52f)))
            canvas.textCentered("?", panelR.centerX(), panelR.centerY(), textPaint(Ui.BG, dp(52f)))
        }
    }

    private fun drawPanel(canvas: Canvas, panel: RectF, dots: List<Dot>, color: Int) {
        canvas.card(panel, dp(22f), fillPaint(0xFFFFFFFF.toInt()), dp(3f))
        val p = fillPaint(color)
        for (d in dots) canvas.drawCircle(d.x, d.y, d.r, p)
    }

    override fun drawFeedback(canvas: Canvas) {
        drawPanel(canvas, panelL, leftDots, Ui.NUMBERS)
        drawPanel(canvas, panelR, rightDots, Ui.PURPLE)
        canvas.textCentered(L.t("Which side has MORE?", "Quin costat en té MÉS?"), width / 2f, contentTop() + dp(34f),
            textPaint(Ui.INK, dp(21f)))
        val big = textPaint(Ui.INK, dp(42f))
        canvas.textCentered("$leftCount", panelL.centerX(), panelL.bottom + dp(6f) - dp(28f), big)
        canvas.textCentered("$rightCount", panelR.centerX(), panelR.bottom + dp(6f) - dp(28f), big)
    }
}
