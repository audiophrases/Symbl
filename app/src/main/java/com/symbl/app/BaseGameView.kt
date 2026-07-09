package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Shared engine for all Symbl mini-games:
 * intro screen -> trial loop (with feedback flashes) -> results (stars, XP, adaptive level).
 * Subclasses implement trial content; the base owns HUD, scoring, sensors and the frame loop.
 */
abstract class BaseGameView(
    context: Context,
    val gameId: String,
    val accent: Int,
    val accentDeep: Int
) : View(context) {

    enum class Phase { INTRO, PLAYING, FEEDBACK, RESULTS }

    var phase = Phase.INTRO; private set
    var level = Store.level(gameId); protected set
    var trialIndex = 0; protected set
    open val totalTrials = 12
    /** In timed mode the session ends after sessionMs instead of after totalTrials. */
    open val timedMode = false
    open val sessionMs = 60_000L
    /** Whether this game uses the accelerometer tilt (base registers the sensor). */
    open val wantsTilt = false

    var correctCount = 0; private set
    var points = 0; protected set
    private var lastTrialCorrect = false
    private var feedbackUntil = 0L
    private var sessionEndAt = 0L
    private var resultsShownAt = 0L
    private var starsEarned = 0
    private var levelDelta = 0
    private var xpEarned = 0

    /** Low-pass filtered device roll in degrees: negative = tilted left, positive = right. */
    var rollDeg = 0f; private set
    var pitchDeg = 0f; private set

    var topInset = 0f

    // frame loop
    private var lastFrameNs = 0L
    private val frameLoop = object : Runnable {
        override fun run() {
            if (!isAttachedToWindow) return
            val now = System.nanoTime()
            val dt = if (lastFrameNs == 0L) 0.016f else min(0.05f, (now - lastFrameNs) / 1e9f)
            lastFrameNs = now
            if (phase == Phase.PLAYING || phase == Phase.FEEDBACK) update(dt)
            if (phase == Phase.FEEDBACK && System.currentTimeMillis() >= feedbackUntil) advance()
            if (phase == Phase.PLAYING && timedMode && System.currentTimeMillis() >= sessionEndAt) showResults()
            invalidate()
            postOnAnimation(this)
        }
    }

    private var sensorManager: SensorManager? = null
    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val x = e.values[0]; val y = e.values[1]; val z = e.values[2]
            val roll = Math.toDegrees(atan2(-x.toDouble(), sqrt((y * y + z * z).toDouble()))).toFloat()
            val pitch = Math.toDegrees(atan2(y.toDouble(), z.toDouble())).toFloat()
            rollDeg += (roll - rollDeg) * 0.25f
            pitchDeg += (pitch - pitchDeg) * 0.25f
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    // ------- subclass contract -------
    abstract val title: String
    abstract fun instruction(): String
    /** Set up state for the trial about to start. */
    abstract fun startTrial()
    /** Draw the live trial area (full canvas; HUD is drawn on top by base). */
    abstract fun drawTrial(canvas: Canvas)
    /** Handle touch during PLAYING. Return true when consumed. */
    open fun onGameTouch(e: MotionEvent): Boolean = false
    /** Per-frame update while playing (physics, timers). */
    open fun update(dt: Float) {}
    /** Extra drawing during FEEDBACK phase (defaults to trial drawing). */
    open fun drawFeedback(canvas: Canvas) = drawTrial(canvas)
    /** Quality 0..1 used for stars/level; default = accuracy. */
    open fun sessionQuality(): Float =
        if (trialIndex == 0) 0f else correctCount.toFloat() / trialIndex
    open fun introGlyph(): String = Games.byId(gameId).glyph

    // ------- shared paints -------
    protected val inkText = textPaint(Ui.INK, dp(22f))
    protected val softText = textPaint(Ui.INK_SOFT, dp(16f), Ui.book, 0.02f)
    private val hudPaint = fillPaint(Ui.withAlpha(Ui.INK, 16))
    private val white = fillPaint(0xFFFFFFFF.toInt())

    private val backRect = RectF()
    private val playRect = RectF()
    private val speakRect = RectF()
    private val replayRect = RectF()
    private val homeRect = RectF()
    private val levelMinusRect = RectF()
    private val levelPlusRect = RectF()

    init {
        isClickable = true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastFrameNs = 0L
        postOnAnimation(frameLoop)
        if (wantsTilt) {
            sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sensorManager?.registerListener(sensorListener, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    override fun onDetachedFromWindow() {
        sensorManager?.unregisterListener(sensorListener)
        removeCallbacks(frameLoop)
        super.onDetachedFromWindow()
    }

    // ------- flow -------
    private fun beginSession() {
        trialIndex = 0
        correctCount = 0
        points = 0
        phase = Phase.PLAYING
        sessionEndAt = System.currentTimeMillis() + sessionMs
        Sfx.pop()
        startTrial()
    }

    /** Subclasses call this when the player answered the current trial. */
    protected fun finishTrial(correct: Boolean, earned: Int = if (correct) 10 else 0, showMs: Long = 750) {
        if (phase != Phase.PLAYING) return
        trialIndex++
        lastTrialCorrect = correct
        if (correct) { correctCount++; Sfx.correct(); Haptics.light() }
        else { Sfx.wrong(); Haptics.error() }
        points += earned
        phase = Phase.FEEDBACK
        feedbackUntil = System.currentTimeMillis() + showMs
    }

    private fun advance() {
        if (!timedMode && trialIndex >= totalTrials) { showResults(); return }
        phase = Phase.PLAYING
        startTrial()
    }

    private fun showResults() {
        phase = Phase.RESULTS
        resultsShownAt = System.currentTimeMillis()
        val q = sessionQuality()
        starsEarned = if (q >= 0.9f) 3 else if (q >= 0.72f) 2 else if (q >= 0.5f) 1 else 0
        levelDelta = if (q >= 0.85f) 1 else if (q < 0.5f && level > 1) -1 else 0
        xpEarned = points.coerceAtLeast(0)
        Store.recordPlay(gameId)
        Store.recordStars(gameId, starsEarned)
        Store.addXp(xpEarned)
        Store.setLevel(gameId, level + levelDelta)
        Store.touchStreak()
        if (starsEarned >= 2) Sfx.fanfare() else Sfx.whoosh()
        if (starsEarned >= 2) Haptics.success()
    }

    // ------- drawing -------
    override fun onDraw(canvas: Canvas) {
        if (width == 0) return
        canvas.drawColor(Ui.BG)
        when (phase) {
            Phase.INTRO -> drawIntro(canvas)
            Phase.PLAYING -> { drawTrial(canvas); drawHud(canvas) }
            Phase.FEEDBACK -> { drawFeedback(canvas); drawHud(canvas); drawFlash(canvas) }
            Phase.RESULTS -> drawResults(canvas)
        }
    }

    private fun drawIntro(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        drawBack(canvas)
        // big glyph badge
        val cx = w / 2f; val cy = h * 0.30f
        canvas.drawCircle(cx, cy, dp(74f), fillPaint(Ui.withAlpha(accent, 36)))
        canvas.drawCircle(cx, cy, dp(58f), fillPaint(accent))
        canvas.textCentered(introGlyph(), cx, cy, textPaint(0xFFFFFFFF.toInt(), dp(56f)))

        canvas.textCenteredFit(title, cx, h * 0.46f, textPaint(Ui.INK, dp(34f)), w - dp(40f))
        // instruction, wrapped
        val ins = textPaint(Ui.INK_SOFT, dp(18f), Ui.book, 0.03f)
        val lines = wrap(instruction(), ins, w - dp(64f))
        var y = h * 0.52f
        for (line in lines) { canvas.textCentered(line, cx, y, ins); y += dp(26f) }

        // level stepper, below the instruction text: − LEVEL n +
        val chipY = y + dp(18f)
        val chip = textPaint(accentDeep, dp(16f))
        canvas.textCentered("${L.t("LEVEL", "NIVELL")} $level", cx, chipY, chip)
        levelMinusRect.set(cx - dp(110f), chipY - dp(22f), cx - dp(66f), chipY + dp(22f))
        levelPlusRect.set(cx + dp(66f), chipY - dp(22f), cx + dp(110f), chipY + dp(22f))
        val minusOn = level > 1
        val plusOn = level < 12
        canvas.drawCircle(levelMinusRect.centerX(), chipY, dp(18f),
            fillPaint(Ui.withAlpha(accent, if (minusOn) 40 else 14)))
        canvas.drawCircle(levelPlusRect.centerX(), chipY, dp(18f),
            fillPaint(Ui.withAlpha(accent, if (plusOn) 40 else 14)))
        canvas.textCentered("−", levelMinusRect.centerX(), chipY,
            textPaint(if (minusOn) accentDeep else Ui.withAlpha(Ui.INK, 60), dp(24f)))
        canvas.textCentered("+", levelPlusRect.centerX(), chipY,
            textPaint(if (plusOn) accentDeep else Ui.withAlpha(Ui.INK, 60), dp(24f)))

        // play button
        playRect.set(cx - dp(64f), h * 0.71f, cx + dp(64f), h * 0.71f + dp(64f))
        canvas.card(playRect, dp(32f), fillPaint(accent), dp(6f))
        val tri = Path()
        val tx = playRect.centerX(); val ty = playRect.centerY()
        tri.moveTo(tx - dp(10f), ty - dp(14f)); tri.lineTo(tx - dp(10f), ty + dp(14f)); tri.lineTo(tx + dp(16f), ty)
        tri.close()
        canvas.drawPath(tri, white)

        // speak instruction button
        speakRect.set(cx - dp(24f), playRect.bottom + dp(22f), cx + dp(24f), playRect.bottom + dp(70f))
        canvas.drawCircle(speakRect.centerX(), speakRect.centerY(), dp(22f), fillPaint(Ui.withAlpha(Ui.INK, 20)))
        canvas.textCentered("🔊", speakRect.centerX(), speakRect.centerY(), textPaint(Ui.INK, dp(19f)))
    }

    private fun drawHud(canvas: Canvas) {
        val w = width.toFloat()
        val top = topInset + dp(10f)
        drawBack(canvas)
        // progress track
        val barLeft = dp(64f); val barRight = w - dp(96f)
        val bar = RectF(barLeft, top + dp(14f), barRight, top + dp(26f))
        canvas.drawRoundRect(bar, dp(6f), dp(6f), hudPaint)
        val frac = if (timedMode) {
            1f - ((sessionEndAt - System.currentTimeMillis()).coerceAtLeast(0) / sessionMs.toFloat())
        } else trialIndex.toFloat() / totalTrials
        val fill = RectF(bar.left, bar.top, bar.left + (bar.width() * frac.coerceIn(0f, 1f)), bar.bottom)
        canvas.drawRoundRect(fill, dp(6f), dp(6f), fillPaint(accent))
        // score
        canvas.textCentered("$points", w - dp(48f), top + dp(20f), textPaint(accentDeep, dp(20f)))
    }

    private fun drawBack(canvas: Canvas) {
        val top = topInset + dp(10f)
        backRect.set(dp(12f), top, dp(56f), top + dp(40f))
        canvas.drawCircle(backRect.centerX(), backRect.centerY(), dp(19f), fillPaint(Ui.withAlpha(Ui.INK, 18)))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Ui.INK; style = Paint.Style.STROKE; strokeWidth = dp(3f); strokeCap = Paint.Cap.ROUND
        }
        val cx = backRect.centerX() + dp(2f); val cy = backRect.centerY()
        canvas.drawLine(cx, cy - dp(7f), cx - dp(7f), cy, p)
        canvas.drawLine(cx - dp(7f), cy, cx, cy + dp(7f), p)
    }

    private fun drawFlash(canvas: Canvas) {
        val remain = (feedbackUntil - System.currentTimeMillis()).coerceAtLeast(0)
        val a = (remain / 750f).coerceIn(0f, 1f)
        val color = if (lastTrialCorrect) Ui.GOOD else Ui.BAD
        val p = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(10f)
            this.color = Ui.withAlpha(color, (150 * a).toInt())
        }
        canvas.drawRoundRect(RectF(dp(5f), dp(5f), width - dp(5f), height - dp(5f)), dp(24f), dp(24f), p)
    }

    private fun drawResults(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val t = ((System.currentTimeMillis() - resultsShownAt) / 700f).coerceIn(0f, 1f)
        val ease = 1f - (1f - t) * (1f - t)

        val card = RectF(dp(28f), h * 0.20f, w - dp(28f), h * 0.66f)
        canvas.card(card, dp(28f), white, dp(8f))

        val headline = when {
            starsEarned >= 2 -> L.t("Great work!", "Molt bona feina!")
            starsEarned == 1 -> L.t("Nice effort!", "Bon intent!")
            else -> L.t("Keep going!", "Continua així!")
        }
        canvas.textCentered(headline, w / 2f, card.top + dp(52f), textPaint(Ui.INK, dp(28f)))

        // stars
        val scx = w / 2f; val scy = card.top + dp(130f)
        for (i in 0 until 3) {
            val x = scx + (i - 1) * dp(64f)
            val pop = ((ease * 3f) - i).coerceIn(0f, 1f)
            val r = dp(24f) * (0.5f + 0.5f * pop)
            val filled = i < starsEarned
            canvas.drawPath(starPath(x, scy, r), fillPaint(if (filled) Ui.GOLD else Ui.withAlpha(Ui.INK, 26)))
        }

        val acc = (sessionQuality() * 100).toInt()
        canvas.textCentered(L.t("$acc% accurate", "$acc% d'encerts"), w / 2f, card.top + dp(196f), textPaint(Ui.INK_SOFT, dp(19f), Ui.book))
        val shownXp = (xpEarned * ease).toInt()
        canvas.textCentered("+$shownXp XP", w / 2f, card.top + dp(240f), textPaint(accentDeep, dp(26f)))
        if (levelDelta > 0) canvas.textCentered(
            L.t("Level up! Now level ${level + levelDelta}", "Puges de nivell! Ara nivell ${level + levelDelta}"),
            w / 2f, card.top + dp(282f), textPaint(Ui.GOOD, dp(17f)))
        else if (levelDelta < 0) canvas.textCentered(
            L.t("Easing back to level ${level + levelDelta}", "Baixem al nivell ${level + levelDelta}"),
            w / 2f, card.top + dp(282f), textPaint(Ui.INK_SOFT, dp(15f), Ui.book))

        // buttons
        replayRect.set(w / 2f - dp(150f), card.bottom + dp(28f), w / 2f - dp(10f), card.bottom + dp(86f))
        homeRect.set(w / 2f + dp(10f), card.bottom + dp(28f), w / 2f + dp(150f), card.bottom + dp(86f))
        canvas.card(replayRect, dp(29f), fillPaint(accent), dp(5f))
        canvas.textCentered(L.t("Replay", "Repetir"), replayRect.centerX(), replayRect.centerY(), textPaint(0xFFFFFFFF.toInt(), dp(19f)))
        canvas.card(homeRect, dp(29f), fillPaint(Ui.withAlpha(Ui.INK, 22)), 0f)
        canvas.textCentered(L.t("Home", "Inici"), homeRect.centerX(), homeRect.centerY(), textPaint(Ui.INK, dp(19f)))
    }

    // ------- touch -------
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (phase) {
            Phase.INTRO -> {
                if (e.action == MotionEvent.ACTION_DOWN) {
                    if (hit(playRect, e)) { beginSession(); return true }
                    if (hit(speakRect, e)) { Speaker.say(instruction()); return true }
                    if (hit(backRect, e)) { exit(); return true }
                    if (hit(levelMinusRect, e) && level > 1) {
                        level--; Store.setLevel(gameId, level); Sfx.tick(); return true
                    }
                    if (hit(levelPlusRect, e) && level < 12) {
                        level++; Store.setLevel(gameId, level); Sfx.tick(); return true
                    }
                }
            }
            Phase.PLAYING -> {
                if (e.action == MotionEvent.ACTION_DOWN && hit(backRect, e)) { exit(); return true }
                if (onGameTouch(e)) return true
            }
            Phase.FEEDBACK -> return true
            Phase.RESULTS -> {
                if (e.action == MotionEvent.ACTION_DOWN) {
                    if (hit(replayRect, e)) {
                        level = Store.level(gameId)
                        phase = Phase.INTRO
                        Sfx.pop()
                        return true
                    }
                    if (hit(homeRect, e)) { exit(); return true }
                }
            }
        }
        return super.onTouchEvent(e)
    }

    private fun exit() {
        Speaker.stop()
        (context as? GameActivity)?.finish()
    }

    protected fun hit(r: RectF, e: MotionEvent): Boolean {
        val slop = dp(10f)
        return e.x >= r.left - slop && e.x <= r.right + slop && e.y >= r.top - slop && e.y <= r.bottom + slop
    }

    protected fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = ArrayList<String>()
        var cur = StringBuilder()
        for (word in words) {
            val attempt = if (cur.isEmpty()) word else "$cur $word"
            if (paint.measureText(attempt) <= maxWidth) cur = StringBuilder(attempt)
            else { if (cur.isNotEmpty()) lines.add(cur.toString()); cur = StringBuilder(word) }
        }
        if (cur.isNotEmpty()) lines.add(cur.toString())
        return lines
    }

    /** Playable area top (below HUD). */
    protected fun contentTop(): Float = topInset + dp(56f)
}
