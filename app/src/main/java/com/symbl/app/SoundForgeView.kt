package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.min
import kotlin.random.Random

/**
 * Sound Forge — phonological awareness + letter-sound mapping, the strongest
 * evidence-based dyslexia intervention family. Trial types unlock with level:
 * first sound -> last sound -> rhymes -> syllable drumming -> blending
 * (stretched speech to written word). All prompts are spoken (TTS-first, so
 * reading ability is never a barrier to playing).
 */
class SoundForgeView(context: Context) : BaseGameView(context, "sound", Ui.LETTERS, Ui.LETTERS_DEEP) {

    override val title get() = L.t("Sound Forge", "Farga de Sons")
    override val totalTrials = 12

    override fun instruction() = L.t(
        "Listen closely. Match sounds to letters, find rhymes, drum the beats in words, and catch stretched-out words.",
        "Escolta bé. Relaciona sons amb lletres, troba rimes, toca el tambor per cada síl·laba i encerta paraules allargades."
    )

    private enum class Kind { FIRST, LAST, RHYME, SYLLABLE, BLEND }

    private var kind = Kind.FIRST
    private var word = ""
    private var prompt = ""
    private var letterOpts = listOf<Char>()
    private var wordOpts = listOf<String>()
    private var targetLetter = 'a'
    private var targetWordIdx = 0
    private var syllTarget = 1
    private var drumTaps = 0
    private var drumPulse = 0f
    private val used = HashSet<String>()

    private val tiles = Array(4) { RectF() }
    private val speakBtn = RectF()
    private val drumRect = RectF()
    private val checkRect = RectF()

    private fun unlockedKinds(): List<Kind> = when {
        level <= 1 -> listOf(Kind.FIRST)
        level == 2 -> listOf(Kind.FIRST, Kind.LAST)
        level == 3 -> listOf(Kind.FIRST, Kind.LAST, Kind.RHYME)
        level == 4 -> listOf(Kind.FIRST, Kind.LAST, Kind.RHYME, Kind.SYLLABLE)
        else -> Kind.entries
    }

    override fun startTrial() {
        val kinds = unlockedKinds()
        // bias toward the newest unlocked kind
        kind = if (Random.nextFloat() < 0.4f) kinds.last() else kinds.random()
        drumTaps = 0

        when (kind) {
            Kind.FIRST, Kind.LAST -> {
                val w = WordBank.randomCvc(used)
                used.add(w.text)
                word = w.text
                targetLetter = if (kind == Kind.FIRST) word.first() else word.last()
                letterOpts = WordBank.letterOptions(targetLetter)
                prompt = if (kind == Kind.FIRST) L.t("Which letter starts it?", "Amb quina lletra comença?")
                         else L.t("Which letter ends it?", "Amb quina lletra acaba?")
                Speaker.say(word)
                Speaker.pause(400)
                Speaker.sayQueued(word, rate = Speaker.RATE_SLOW)
            }
            Kind.RHYME -> {
                val t = WordBank.rhymeTrial(used) ?: run { kind = Kind.FIRST; startTrial(); return }
                word = t.first.text
                used.add(word)
                val opts = (listOf(t.second) + t.third).shuffled()
                wordOpts = opts.map { it.text }
                targetWordIdx = wordOpts.indexOf(t.second.text)
                prompt = L.t("Which one rhymes with “$word”?", "Quina rima amb «$word»?")
                Speaker.say(L.t("Which word rhymes with $word?", "Quina paraula rima amb $word?"))
                for (o in wordOpts) { Speaker.pause(350); Speaker.sayQueued(o) }
            }
            Kind.SYLLABLE -> {
                val maxSyll = min(2 + level / 2, 5)
                val w = WordBank.randomSyllable(used, maxSyll)
                used.add(w.text)
                word = w.text
                syllTarget = w.syllables
                prompt = L.t("Drum the beats you hear!", "Toca el tambor per cada síl·laba!")
                Speaker.say(word)
                Speaker.pause(400)
                Speaker.sayQueued(word, rate = Speaker.RATE_SLOW)
            }
            Kind.BLEND -> {
                val (t, opts) = WordBank.blendTrial(hardMode = level >= 7)
                word = t
                wordOpts = opts
                targetWordIdx = opts.indexOf(t)
                prompt = L.t("Which word did you hear?", "Quina paraula has sentit?")
                Speaker.say(word, rate = Speaker.RATE_STRETCH)
            }
        }
    }

    private fun sayAgain() {
        when (kind) {
            Kind.BLEND -> Speaker.say(word, rate = Speaker.RATE_STRETCH)
            Kind.RHYME -> {
                Speaker.say(L.t("Which word rhymes with $word?", "Quina paraula rima amb $word?"))
                for (o in wordOpts) { Speaker.pause(350); Speaker.sayQueued(o) }
            }
            else -> { Speaker.say(word); Speaker.pause(350); Speaker.sayQueued(word, rate = Speaker.RATE_SLOW) }
        }
    }

    override fun update(dt: Float) {
        if (drumPulse > 0f) drumPulse = (drumPulse - dt * 3.5f).coerceAtLeast(0f)
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN) return false
        if (hit(speakBtn, e)) { sayAgain(); return true }

        when (kind) {
            Kind.FIRST, Kind.LAST -> {
                for (i in letterOpts.indices) {
                    if (hit(tiles[i], e)) {
                        val correct = letterOpts[i] == targetLetter
                        val up = targetLetter.uppercaseChar()
                        Speaker.say(
                            if (kind == Kind.FIRST) L.t("$word. Starts with $up", "$word. Comença amb $up")
                            else L.t("$word. Ends with $up", "$word. Acaba amb $up"))
                        finishTrial(correct, if (correct) 10 else 0, showMs = 1300)
                        return true
                    }
                }
            }
            Kind.RHYME, Kind.BLEND -> {
                for (i in wordOpts.indices) {
                    if (hit(tiles[i], e)) {
                        val correct = i == targetWordIdx
                        if (kind == Kind.RHYME) Speaker.say(
                            L.t("$word rhymes with ${wordOpts[targetWordIdx]}", "$word rima amb ${wordOpts[targetWordIdx]}"))
                        else Speaker.say(word)
                        finishTrial(correct, if (correct) 10 + level else 0, showMs = 1300)
                        return true
                    }
                }
            }
            Kind.SYLLABLE -> {
                if (hit(drumRect, e)) {
                    drumTaps++
                    drumPulse = 1f
                    Sfx.tick()
                    Haptics.light()
                    return true
                }
                if (hit(checkRect, e) && drumTaps > 0) {
                    val correct = drumTaps == syllTarget
                    Speaker.say(L.t(
                        "$word has $syllTarget ${if (syllTarget == 1) "beat" else "beats"}",
                        "$word té $syllTarget ${if (syllTarget == 1) "síl·laba" else "síl·labes"}"))
                    finishTrial(correct, if (correct) 12 else 0, showMs = 1400)
                    return true
                }
            }
        }
        return false
    }

    override fun drawTrial(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()

        canvas.textCentered(prompt, w / 2f, contentTop() + dp(44f), textPaint(Ui.INK, dp(22f)))

        // big replay button
        speakBtn.set(w / 2f - dp(52f), contentTop() + dp(80f), w / 2f + dp(52f), contentTop() + dp(184f))
        canvas.drawCircle(speakBtn.centerX(), speakBtn.centerY(), dp(52f), fillPaint(Ui.withAlpha(Ui.LETTERS, 36)))
        canvas.drawCircle(speakBtn.centerX(), speakBtn.centerY(), dp(42f), fillPaint(Ui.LETTERS))
        canvas.textCentered("🔊", speakBtn.centerX(), speakBtn.centerY(), textPaint(0xFFFFFFFF.toInt(), dp(30f)))
        canvas.textCentered(L.t("tap to hear again", "toca per tornar-ho a sentir"),
            w / 2f, speakBtn.bottom + dp(24f), softText)

        when (kind) {
            Kind.FIRST, Kind.LAST -> {
                // word silhouette: one blank per letter, keeps the mystery visible
                val blanks = word.map { "_" }.joinToString(" ")
                canvas.textCentered(blanks, w / 2f, speakBtn.bottom + dp(80f),
                    textPaint(Ui.withAlpha(Ui.INK, 120), dp(40f), Ui.heavy, 0.2f))
                drawTiles(canvas, letterOpts.map { it.toString() }, big = true)
            }
            Kind.RHYME -> { canvas.textCentered("“$word”", w / 2f, speakBtn.bottom + dp(64f),
                textPaint(Ui.LETTERS_DEEP, dp(34f), Ui.heavy, 0.12f)); drawTiles(canvas, wordOpts, big = false) }
            Kind.BLEND -> drawTiles(canvas, wordOpts, big = false)
            Kind.SYLLABLE -> drawDrum(canvas)
        }
    }

    private fun drawTiles(canvas: Canvas, labels: List<String>, big: Boolean) {
        val w = width.toFloat(); val h = height.toFloat()
        val n = labels.size
        val cols = 2
        val rows = (n + 1) / 2
        val bw = (w - dp(64f)) / 2f
        val bh = if (big) dp(120f) else dp(96f)
        val top = h - dp(40f) - rows * (bh + dp(16f))
        for (i in 0 until n) {
            val row = i / cols; val col = i % cols
            val x = if (n % 2 == 1 && row == rows - 1 && col == 0 && i == n - 1)
                w / 2f - bw / 2f else dp(24f) + col * (bw + dp(16f))
            val y = top + row * (bh + dp(16f))
            tiles[i].set(x, y, x + bw, y + bh)
            canvas.card(tiles[i], dp(24f), fillPaint(0xFFFFFFFF.toInt()), dp(4f))
            val size = if (big) dp(52f) else dp(26f)
            // wide letter spacing on words (dyslexia-friendly, Zorzi et al.)
            canvas.textCentered(labels[i], tiles[i].centerX(), tiles[i].centerY(),
                textPaint(Ui.INK, size, Ui.heavy, 0.14f))
        }
    }

    private fun drawDrum(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        canvas.textCentered(word, w / 2f, speakBtn.bottom + dp(64f),
            textPaint(Ui.LETTERS_DEEP, dp(34f), Ui.heavy, 0.14f))

        val cy = h * 0.62f
        val r = dp(84f) * (1f + drumPulse * 0.10f)
        drumRect.set(w / 2f - dp(100f), cy - dp(100f), w / 2f + dp(100f), cy + dp(100f))
        canvas.drawCircle(w / 2f, cy, r + dp(14f), fillPaint(Ui.withAlpha(Ui.LETTERS, 30)))
        canvas.drawCircle(w / 2f, cy, r, fillPaint(Ui.mix(Ui.LETTERS, 0xFFFFFFFF.toInt(), drumPulse * 0.35f)))
        canvas.textCentered(if (drumTaps == 0) L.t("tap!", "toca!") else "$drumTaps",
            w / 2f, cy, textPaint(0xFFFFFFFF.toInt(), dp(44f)))

        checkRect.set(w / 2f - dp(70f), h - dp(130f), w / 2f + dp(70f), h - dp(66f))
        val enabled = drumTaps > 0
        canvas.card(checkRect, dp(32f), fillPaint(if (enabled) Ui.GOOD else Ui.withAlpha(Ui.INK, 30)), if (enabled) dp(4f) else 0f)
        canvas.textCentered(L.t("✓ done", "✓ fet"), checkRect.centerX(), checkRect.centerY(), textPaint(0xFFFFFFFF.toInt(), dp(21f)))
    }

    override fun drawFeedback(canvas: Canvas) {
        drawTrial(canvas)
        val w = width.toFloat()
        // reveal the word with the key letter loud and clear
        if (kind == Kind.FIRST || kind == Kind.LAST) {
            val label = word + "   →   " + targetLetter.uppercaseChar()
            canvas.textCentered(label, w / 2f, speakBtn.bottom + dp(64f),
                textPaint(Ui.LETTERS_DEEP, dp(30f), Ui.heavy, 0.14f))
        } else if (kind == Kind.SYLLABLE) {
            canvas.textCentered(L.t("$syllTarget beats", "$syllTarget síl·labes"),
                w / 2f, speakBtn.bottom + dp(100f), textPaint(Ui.LETTERS_DEEP, dp(26f)))
        }
    }
}
