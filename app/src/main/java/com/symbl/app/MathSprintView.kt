package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.random.Random

/**
 * Math Sprint — 60 seconds of adaptive arithmetic fact retrieval with combo
 * multipliers (action-game pressure). The difficulty rung climbs after streaks
 * of correct answers and steps back after mistakes, keeping the player at the
 * edge of fluency.
 */
class MathSprintView(context: Context) : BaseGameView(context, "sprint", Ui.NUMBERS, Ui.NUMBERS_DEEP) {

    override val title get() = L.t("Math Sprint", "Esprint de Càlcul")
    override val timedMode = true
    override val sessionMs = 60_000L

    override fun instruction() = L.t(
        "60 seconds. Solve as many as you can. Answer streaks build combos worth double and triple points!",
        "60 segons. Resol-ne tants com puguis. Les ratxes d'encerts fan combos que valen el doble i el triple!"
    )

    private var question = ""
    private var answerVal = 0
    private var options = intArrayOf(0, 0, 0, 0)
    private var rung = 0
    private var streakUp = 0
    private var streakDown = 0
    private var combo = 0

    private val optRects = Array(4) { RectF() }

    override fun startTrial() {
        if (trialIndex == 0) rung = (level - 1).coerceIn(0, 5)
        generate()
    }

    private fun generate() {
        var a: Int; var b: Int; var text: String; var ans: Int
        when (rung.coerceIn(0, 5)) {
            0 -> { a = Random.nextInt(1, 10); b = Random.nextInt(1, 10 - a + 1)
                   if (Random.nextBoolean()) { text = "$a + $b"; ans = a + b }
                   else { val s = a + b; text = "$s − $a"; ans = b } }
            1 -> { a = Random.nextInt(3, 19); b = Random.nextInt(2, 20 - a + 2).coerceAtLeast(2)
                   if (Random.nextBoolean()) { text = "$a + $b"; ans = a + b }
                   else { val s = a + b; text = "$s − $b"; ans = a } }
            2 -> { a = intArrayOf(2, 5, 10)[Random.nextInt(3)]; b = Random.nextInt(2, 10)
                   text = "$a × $b"; ans = a * b }
            3 -> { a = intArrayOf(3, 4, 6, 7)[Random.nextInt(4)]; b = Random.nextInt(3, 10)
                   text = "$a × $b"; ans = a * b }
            4 -> { b = Random.nextInt(2, 10); ans = Random.nextInt(2, 10); a = b * ans
                   text = "$a ÷ $b" }
            else -> { a = Random.nextInt(15, 90); b = Random.nextInt(10, 99 - a + 10).coerceAtLeast(10)
                   if (Random.nextBoolean()) { text = "$a + $b"; ans = a + b }
                   else { val s = a + b; text = "$s − $a"; ans = b } }
        }
        question = text
        answerVal = ans
        val opts = LinkedHashSet<Int>()
        opts.add(ans)
        val tricks = intArrayOf(ans + 1, ans - 1, ans + 10, ans - 10, ans + 2, ans - 2)
        var i = 0
        while (opts.size < 4) {
            val cand = if (i < tricks.size && Random.nextBoolean()) tricks[i] else ans + Random.nextInt(-12, 13)
            i++
            if (cand > 0 && cand != ans) opts.add(cand)
        }
        val shuffled = opts.toMutableList().also { it.shuffle() }
        for (j in 0 until 4) options[j] = shuffled[j]
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN) return false
        for (i in 0 until 4) {
            if (optRects[i].contains(e.x, e.y)) {
                val correct = options[i] == answerVal
                if (correct) {
                    streakUp++; streakDown = 0; combo++
                    if (streakUp >= 3) { rung = (rung + 1).coerceAtMost(5); streakUp = 0; Sfx.whoosh() }
                } else {
                    streakDown++; streakUp = 0; combo = 0
                    if (streakDown >= 2) { rung = (rung - 1).coerceAtLeast(0); streakDown = 0 }
                }
                val mult = if (combo >= 6) 3 else if (combo >= 3) 2 else 1
                finishTrial(correct, if (correct) 8 * mult else 0, showMs = 260)
                return true
            }
        }
        return false
    }

    override fun drawTrial(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()

        val mult = if (combo >= 6) 3 else if (combo >= 3) 2 else 1
        if (mult > 1) {
            canvas.textCentered("🔥 COMBO ×$mult", w / 2f, contentTop() + dp(40f),
                textPaint(Ui.LETTERS, dp(22f)))
        }

        canvas.textCentered(question, w / 2f, h * 0.30f, textPaint(Ui.INK, dp(64f), Ui.heavy, 0.04f))
        canvas.textCentered("= ?", w / 2f, h * 0.40f, textPaint(Ui.INK_SOFT, dp(30f)))

        val bw = (w - dp(64f)) / 2f
        val bh = dp(92f)
        val top = h * 0.50f
        for (i in 0 until 4) {
            val row = i / 2; val col = i % 2
            val x = dp(24f) + col * (bw + dp(16f))
            val y = top + row * (bh + dp(16f))
            optRects[i].set(x, y, x + bw, y + bh)
            canvas.card(optRects[i], dp(24f), fillPaint(0xFFFFFFFF.toInt()), dp(4f))
            canvas.textCentered("${options[i]}", optRects[i].centerX(), optRects[i].centerY(),
                textPaint(Ui.NUMBERS_DEEP, dp(32f)))
        }
    }
}
