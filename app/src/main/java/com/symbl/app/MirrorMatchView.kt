package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.random.Random

/**
 * Mirror Match — trains discrimination of mirror letters (b/d/p/q), the classic
 * dyslexia reversal confusion. The player answers by TILTING the phone toward the
 * side the letter's belly points to (or tapping a side). Speed pressure rises with level.
 */
class MirrorMatchView(context: Context) : BaseGameView(context, "mirror", Ui.LETTERS, Ui.LETTERS_DEEP) {

    override val title get() = L.t("Mirror Match", "Miralls")
    override val totalTrials = 16
    override val wantsTilt = true

    override fun instruction() = L.t(
        "A letter appears. Its round belly points LEFT or RIGHT. Tilt the phone to that side — or tap that side of the screen. Be quick!",
        "Apareix una lletra. La seva panxa rodona mira a l'ESQUERRA o a la DRETA. Inclina el mòbil cap a aquell costat — o toca aquell costat de la pantalla. Ràpid!"
    )

    private val bellyRight = setOf('b', 'p')
    private var letter = 'b'
    private var deadline = 0L
    private var windowMs = 4000L
    private var slideX = 0f            // visual slide of the letter with tilt
    private var hintSpoken = false     // letter name is spoken only as a hint / correction

    // Tilt-to-answer only arms after the phone has genuinely rested near level for a
    // short moment. A one-shot "is it level right now?" check is fooled by a phone
    // still settling from the previous trial's tilt (the sensor low-pass filter catches
    // up a few frames later and can cross the answer threshold on its own) — that read
    // as an instant, unearned wrong answer. Requiring a sustained neutral read fixes it
    // and never blocks answering: tapping a side always works immediately.
    private val neutralDeg = 8f
    private val answerDeg = 18f
    private val settleNeededMs = 180f
    private var settleMs = 0f
    private var tiltReady = false

    private val letterPaint = textPaint(Ui.INK, dp(190f), Ui.heavy, 0f)
    private val zonePaint = fillPaint(Ui.withAlpha(Ui.LETTERS, 30))

    private fun letterSet(): List<Char> = when {
        level <= 1 -> listOf('b', 'd')
        level == 2 -> listOf('p', 'q')
        else -> listOf('b', 'd', 'p', 'q')
    }

    override fun startTrial() {
        val prev = letter
        val set = letterSet()
        do { letter = set[Random.nextInt(set.size)] } while (set.size > 1 && letter == prev && Random.nextInt(3) > 0)
        windowMs = (4000L - (level - 1) * 350L).coerceAtLeast(1600L)
        deadline = System.currentTimeMillis() + windowMs
        slideX = 0f
        hintSpoken = false
        settleMs = 0f
        tiltReady = false
    }

    override fun update(dt: Float) {
        if (phase != Phase.PLAYING) return
        if (!tiltReady) {
            settleMs = if (abs(rollDeg) < neutralDeg) settleMs + dt * 1000f else 0f
            if (settleMs >= settleNeededMs) tiltReady = true
        }
        slideX = rollDeg / 30f * dp(60f)
        if (tiltReady && abs(rollDeg) > answerDeg) {
            answer(right = rollDeg > 0)
            return
        }
        val remaining = deadline - System.currentTimeMillis()
        // struggling on this one? speak the letter name once as a hint
        if (!hintSpoken && remaining < windowMs * 0.35f) {
            hintSpoken = true
            Speaker.say(letter.toString(), Speaker.RATE_LETTER)
        }
        if (remaining <= 0) {
            finishTrial(false, showMs = 900)
        }
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN && e.y > contentTop() + dp(60f)) {
            answer(right = e.x > width / 2f)
            return true
        }
        return false
    }

    private fun answer(right: Boolean) {
        val correct = (letter in bellyRight) == right
        val remaining = (deadline - System.currentTimeMillis()).coerceAtLeast(0)
        val speedBonus = (5f * remaining / windowMs).toInt()
        // speak only to correct a miss; correct answers get the chime, no chatter
        if (!correct) Speaker.say(letter.toString(), Speaker.RATE_LETTER)
        finishTrial(correct, if (correct) 10 + speedBonus else 0, showMs = 800)
    }

    override fun drawTrial(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val cy = h * 0.42f

        // side zones
        val zl = RectF(dp(12f), h * 0.68f, w / 2f - dp(8f), h * 0.68f + dp(110f))
        val zr = RectF(w / 2f + dp(8f), h * 0.68f, w - dp(12f), h * 0.68f + dp(110f))
        val tiltL = tiltReady && rollDeg < -neutralDeg; val tiltR = tiltReady && rollDeg > neutralDeg
        canvas.card(zl, dp(24f), fillPaint(Ui.withAlpha(Ui.LETTERS, if (tiltL) 70 else 24)), 0f)
        canvas.card(zr, dp(24f), fillPaint(Ui.withAlpha(Ui.LETTERS, if (tiltR) 70 else 24)), 0f)
        canvas.textCentered("◀", zl.centerX(), zl.centerY(), textPaint(Ui.LETTERS_DEEP, dp(34f)))
        canvas.textCentered("▶", zr.centerX(), zr.centerY(), textPaint(Ui.LETTERS_DEEP, dp(34f)))
        canvas.textCentered(L.t("belly left", "panxa a l'esquerra"), zl.centerX(), zl.bottom + dp(20f), softText)
        canvas.textCentered(L.t("belly right", "panxa a la dreta"), zr.centerX(), zr.bottom + dp(20f), softText)

        // countdown ring
        val remain = ((deadline - System.currentTimeMillis()).coerceAtLeast(0)) / windowMs.toFloat()
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = dp(7f); strokeCap = Paint.Cap.ROUND
            color = Ui.withAlpha(if (remain < 0.3f) Ui.BAD else Ui.LETTERS, 120)
        }
        val rr = dp(150f)
        canvas.drawArc(RectF(w / 2f - rr, cy - rr, w / 2f + rr, cy + rr), -90f, 360f * remain, false, ring)

        // the letter, sliding with tilt
        canvas.textCentered(letter.toString(), w / 2f + slideX, cy, letterPaint)

        // calm level indicator: only shown before the phone has first settled this trial,
        // so the player understands why a tilt isn't registering yet — no mystery, no stress
        if (!tiltReady) {
            val trackY = h * 0.60f
            val trackHalf = dp(70f)
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Ui.withAlpha(Ui.INK, 30); strokeWidth = dp(4f); strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(w / 2f - trackHalf, trackY, w / 2f + trackHalf, trackY, track)
            val zone = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Ui.withAlpha(Ui.GOOD, 50); strokeWidth = dp(8f); strokeCap = Paint.Cap.ROUND
            }
            val zoneHalf = trackHalf * (neutralDeg / 30f)
            canvas.drawLine(w / 2f - zoneHalf, trackY, w / 2f + zoneHalf, trackY, zone)
            val dotX = w / 2f + (rollDeg / 30f).coerceIn(-1f, 1f) * trackHalf
            val settled = abs(rollDeg) < neutralDeg
            canvas.drawCircle(dotX, trackY, dp(9f), fillPaint(if (settled) Ui.GOOD else Ui.INK_SOFT))
            canvas.textCentered(L.t("hold level…", "manté'l anivellat…"), w / 2f, trackY + dp(30f), softText)
        }
    }

    override fun drawFeedback(canvas: Canvas) {
        drawTrial(canvas)
        // reinforce: show belly direction
        val w = width.toFloat(); val h = height.toFloat()
        val dir = if (letter in bellyRight) L.t("▶  belly right", "▶  panxa a la dreta")
                  else L.t("◀  belly left", "◀  panxa a l'esquerra")
        canvas.textCentered("$letter   $dir", w / 2f, h * 0.62f, textPaint(Ui.LETTERS_DEEP, dp(24f)))
    }
}
