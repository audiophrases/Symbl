package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Number Line Marble — number line estimation, the core task of proven
 * dyscalculia trainers (Rescue Calcularis / Calcularis). A target number is
 * shown; the player TILTS the phone to roll a marble along the line and holds
 * it still to lock in the estimate. Builds the mental number line.
 */
class NumberLineView(context: Context) : BaseGameView(context, "line", Ui.NUMBERS, Ui.NUMBERS_DEEP) {

    override val title get() = L.t("Number Line", "Recta Numèrica")
    override val totalTrials = 10
    override val wantsTilt = true

    override fun instruction() = L.t(
        "Tilt the phone to roll the marble along the line. Park it where the number lives, then hold still to lock it in. You can also drag the marble.",
        "Inclina el mòbil per fer rodar la bola per la recta. Aparca-la on viu el nombre i queda't quiet per fixar-la. També pots arrossegar la bola."
    )

    private var rangeMax = 10
    private var target = 5
    private var pos = 0.5f          // 0..1 along the line
    private var vel = 0f
    private var lockMs = 0f
    private var locked = false
    private var dragging = false
    private var hasMoved = false    // the marble must travel before "holding still" can lock
    private var err = 0f
    private var wobble = 0f

    private val lineY get() = height * 0.52f
    private val lineL get() = dp(36f)
    private val lineR get() = width - dp(36f)

    override fun startTrial() {
        rangeMax = when {
            level <= 1 -> 10
            level == 2 -> 20
            level <= 5 -> 100
            else -> if (Random.nextBoolean()) 100 else 1000
        }
        target = Random.nextInt((rangeMax * 0.05f).toInt().coerceAtLeast(1), (rangeMax * 0.95f).toInt())
        pos = 0.5f
        vel = 0f
        lockMs = 0f
        locked = false
        dragging = false
        hasMoved = false
        Speaker.say(L.t("Find $target", "Troba el $target"))
    }

    override fun update(dt: Float) {
        wobble += dt * 4f
        if (locked || phase != Phase.PLAYING) return
        if (!dragging) {
            val accel = sin(Math.toRadians(rollDeg.toDouble())).toFloat() * 2.6f
            vel += accel * dt
            vel *= (1f - 2.2f * dt).coerceAtLeast(0f)   // rolling friction
            pos += vel * dt
            if (pos < 0f) { pos = 0f; vel = -vel * 0.3f }
            if (pos > 1f) { pos = 1f; vel = -vel * 0.3f }
        }
        // parking only counts after the marble has actually been moved:
        // a still phone at trial start must not lock in the centre by default
        if (dragging || abs(vel) > 0.05f) hasMoved = true
        val still = hasMoved && abs(vel) < 0.02f && abs(rollDeg) < 6f && !dragging
        lockMs = if (still) lockMs + dt * 1000f else 0f
        if (lockMs >= 850f) {
            locked = true
            val estimate = pos * rangeMax
            err = abs(estimate - target) / rangeMax
            val pts = when {
                err <= 0.02f -> 15
                err <= 0.05f -> 12
                err <= 0.10f -> 8
                err <= 0.20f -> 4
                else -> 0
            }
            finishTrial(err <= 0.10f, pts, showMs = 1500)
        }
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        val mx = lineL + pos * (lineR - lineL)
        when (e.action) {
            MotionEvent.ACTION_DOWN -> {
                if (abs(e.x - mx) < dp(60f) && abs(e.y - lineY) < dp(90f)) {
                    dragging = true; vel = 0f
                    return true
                }
            }
            MotionEvent.ACTION_MOVE -> if (dragging) {
                pos = ((e.x - lineL) / (lineR - lineL)).coerceIn(0f, 1f)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                dragging = false; vel = 0f
                return true
            }
        }
        return false
    }

    override fun drawTrial(canvas: Canvas) {
        val w = width.toFloat()

        // target
        canvas.textCentered(L.t("Find", "Troba"), w / 2f, contentTop() + dp(52f), softText)
        canvas.textCentered("$target", w / 2f, contentTop() + dp(120f), textPaint(Ui.INK, dp(72f)))

        drawLine(canvas)
        drawMarble(canvas)

        // lock progress ring under marble
        if (lockMs > 80f && !locked) {
            val mx = lineL + pos * (lineR - lineL)
            val frac = (lockMs / 850f).coerceIn(0f, 1f)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = dp(5f); strokeCap = Paint.Cap.ROUND
                color = Ui.NUMBERS_DEEP
            }
            val r = dp(34f)
            canvas.drawArc(RectF(mx - r, lineY - r, mx + r, lineY + r), -90f, 360f * frac, false, p)
        }

        val hint = if (!hasMoved) L.t("roll the marble to the number", "fes rodar la bola fins al nombre")
                   else L.t("hold still to lock in", "queda't quiet per fixar-la")
        canvas.textCentered(hint, w / 2f, height - dp(52f), softText)
    }

    private fun drawLine(canvas: Canvas) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Ui.withAlpha(Ui.INK, 90); strokeWidth = dp(6f); strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(lineL, lineY, lineR, lineY, p)
        // end ticks + labels
        val tick = Paint(p).apply { strokeWidth = dp(4f) }
        canvas.drawLine(lineL, lineY - dp(16f), lineL, lineY + dp(16f), tick)
        canvas.drawLine(lineR, lineY - dp(16f), lineR, lineY + dp(16f), tick)
        canvas.textCentered("0", lineL, lineY + dp(42f), textPaint(Ui.INK, dp(22f)))
        canvas.textCentered("$rangeMax", lineR, lineY + dp(42f), textPaint(Ui.INK, dp(22f)))
        // intermediate ticks on easy levels
        if (rangeMax <= 20) {
            val n = if (rangeMax == 10) 10 else 20
            for (i in 1 until n) {
                val x = lineL + (lineR - lineL) * i / n
                canvas.drawLine(x, lineY - dp(7f), x, lineY + dp(7f), tick.apply { strokeWidth = dp(2f) })
            }
        } else if (rangeMax == 100 && level <= 4) {
            for (i in 1 until 10) {
                val x = lineL + (lineR - lineL) * i / 10
                canvas.drawLine(x, lineY - dp(9f), x, lineY + dp(9f), tick.apply { strokeWidth = dp(2f) })
            }
        }
    }

    private fun drawMarble(canvas: Canvas) {
        val mx = lineL + pos * (lineR - lineL)
        val bob = sin(wobble) * dp(1.5f)
        canvas.drawCircle(mx, lineY + bob, dp(24f), fillPaint(Ui.withAlpha(Ui.NUMBERS, 70)))
        canvas.drawCircle(mx, lineY + bob, dp(18f), fillPaint(Ui.NUMBERS))
        canvas.drawCircle(mx - dp(6f), lineY + bob - dp(6f), dp(5f), fillPaint(Ui.withAlpha(0xFFFFFFFF.toInt(), 200)))
    }

    override fun drawFeedback(canvas: Canvas) {
        val w = width.toFloat()
        canvas.textCentered("$target", w / 2f, contentTop() + dp(120f), textPaint(Ui.INK, dp(72f)))
        drawLine(canvas)

        // true position flag
        val tx = lineL + (target / rangeMax.toFloat()) * (lineR - lineL)
        val flag = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Ui.GOOD; strokeWidth = dp(5f); strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(tx, lineY - dp(64f), tx, lineY + dp(20f), flag)
        canvas.textCentered("$target", tx, lineY - dp(84f), textPaint(Ui.GOOD, dp(26f)))

        drawMarble(canvas)

        val pct = (err * 100).roundToInt()
        val msg = when {
            err <= 0.02f -> L.t("Bullseye!", "Diana!")
            err <= 0.05f -> L.t("So close — off by $pct%", "Gairebé — t'has desviat un $pct%")
            err <= 0.10f -> L.t("Good — off by $pct%", "Bé — t'has desviat un $pct%")
            else -> L.t("Off by $pct% — check the flag", "Desviat un $pct% — mira la bandera")
        }
        canvas.textCentered(msg, w / 2f, lineY + dp(110f), textPaint(Ui.INK, dp(22f)))
    }
}
