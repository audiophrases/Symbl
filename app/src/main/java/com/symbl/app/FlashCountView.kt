package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.random.Random

/**
 * Flash Count — subitizing training. A dot pattern flashes briefly; the player
 * picks how many dots there were. Low levels use structured dice patterns,
 * higher levels use random scatters and shorter flashes, pushing instant
 * quantity recognition instead of one-by-one counting.
 */
class FlashCountView(context: Context) : BaseGameView(context, "flash", Ui.NUMBERS, Ui.NUMBERS_DEEP) {

    override val title get() = L.t("Flash Count", "Compta Llampec")
    override val totalTrials = 14

    override fun instruction() = L.t(
        "Dots flash for a moment, then hide. Tap how many you saw. Learn to SEE the number, not count it!",
        "Els punts apareixen un instant i s'amaguen. Toca quants n'has vist. Aprèn a VEURE el nombre, no a comptar-lo!"
    )

    private var count = 3
    private var dots = listOf<Pair<Float, Float>>()   // normalized 0..1 in panel
    private var shownAt = 0L
    private var flashMs = 1200L
    private var answered = false

    private val panel = RectF()
    private val keys = Array(9) { RectF() }

    private fun maxCount() = (3 + level).coerceIn(4, 9)

    override fun startTrial() {
        count = Random.nextInt(1, maxCount() + 1)
        flashMs = (1300L - (level - 1) * 130L).coerceAtLeast(280L)
        dots = if (count <= 6 && (level <= 3 || Random.nextBoolean())) dicePattern(count) else scatter(count)
        shownAt = System.currentTimeMillis()
        answered = false
    }

    private fun dicePattern(n: Int): List<Pair<Float, Float>> {
        val l = 0.25f; val c = 0.5f; val r = 0.75f
        val t = 0.25f; val m = 0.5f; val b = 0.75f
        return when (n) {
            1 -> listOf(c to m)
            2 -> listOf(l to b, r to t)
            3 -> listOf(l to b, c to m, r to t)
            4 -> listOf(l to t, r to t, l to b, r to b)
            5 -> listOf(l to t, r to t, c to m, l to b, r to b)
            else -> listOf(l to t, r to t, l to m, r to m, l to b, r to b)
        }
    }

    private fun scatter(n: Int): List<Pair<Float, Float>> {
        val pts = ArrayList<Pair<Float, Float>>()
        var attempts = 0
        while (pts.size < n && attempts < 2000) {
            attempts++
            val x = 0.12f + Random.nextFloat() * 0.76f
            val y = 0.12f + Random.nextFloat() * 0.76f
            if (pts.all { (px, py) -> (px - x) * (px - x) + (py - y) * (py - y) > 0.045f }) pts.add(x to y)
        }
        return pts
    }

    private fun layout() {
        val w = width.toFloat(); val h = height.toFloat()
        val size = w - dp(48f)
        panel.set(dp(24f), contentTop() + dp(56f), dp(24f) + size, contentTop() + dp(56f) + size * 0.82f)
        val keyTop = panel.bottom + dp(28f)
        val kw = (w - dp(48f) - dp(24f)) / 3f
        val kh = ((h - dp(24f)) - keyTop - dp(24f)) / 3f
        val side = minOf(kw, kh)
        for (i in 0 until 9) {
            val row = i / 3; val col = i % 3
            val x = w / 2f + (col - 1) * (side + dp(12f)) - side / 2f
            val y = keyTop + row * (side + dp(12f))
            keys[i].set(x, y, x + side, y + side)
        }
    }

    private fun flashed(): Boolean = System.currentTimeMillis() - shownAt > flashMs

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN || !flashed()) return false
        for (i in 0 until 9) {
            if (keys[i].contains(e.x, e.y)) {
                answered = true
                val pick = i + 1
                val correct = pick == count
                finishTrial(correct, if (correct) 10 + level else 0, showMs = 1000)
                return true
            }
        }
        return false
    }

    override fun drawTrial(canvas: Canvas) {
        layout()
        canvas.card(panel, dp(22f), fillPaint(0xFFFFFFFF.toInt()), dp(3f))
        if (!flashed()) {
            drawDots(canvas)
        } else {
            canvas.textCentered(L.t("How many?", "Quants?"), panel.centerX(), panel.centerY(),
                textPaint(Ui.INK_SOFT, dp(26f)))
        }
        drawKeys(canvas, enabled = flashed())
    }

    private fun drawDots(canvas: Canvas) {
        val p = fillPaint(Ui.NUMBERS)
        val r = dp(16f)
        for ((nx, ny) in dots) {
            canvas.drawCircle(panel.left + nx * panel.width(), panel.top + ny * panel.height(), r, p)
        }
    }

    private fun drawKeys(canvas: Canvas, enabled: Boolean) {
        for (i in 0 until 9) {
            val a = if (enabled) 255 else 90
            canvas.card(keys[i], dp(18f), fillPaint(if (enabled) 0xFFFFFFFF.toInt() else Ui.withAlpha(0xFFFFFFFF.toInt(), a)), if (enabled) dp(3f) else 0f)
            canvas.textCentered("${i + 1}", keys[i].centerX(), keys[i].centerY(),
                textPaint(Ui.withAlpha(Ui.INK, a), dp(26f)))
        }
    }

    override fun drawFeedback(canvas: Canvas) {
        layout()
        canvas.card(panel, dp(22f), fillPaint(0xFFFFFFFF.toInt()), dp(3f))
        drawDots(canvas)
        canvas.textCentered("$count", panel.centerX(), panel.bottom - dp(34f),
            textPaint(Ui.NUMBERS_DEEP, dp(44f)))
        drawKeys(canvas, enabled = false)
    }
}
