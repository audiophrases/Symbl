package com.symbl.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.ScrollView

class HomeActivity : Activity() {
    private lateinit var home: HomeView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this); Sfx.init(this); Speaker.init(this); Haptics.init(this)
        home = HomeView(this)
        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(home)
        setContentView(scroll)
        scroll.setOnApplyWindowInsetsListener { _, insets ->
            home.topInset = insets.getInsets(android.view.WindowInsets.Type.statusBars()).top.toFloat()
            home.requestLayout()
            insets
        }
    }

    override fun onResume() {
        super.onResume()
        home.invalidate()
    }

    fun openGame(id: String) {
        startActivity(Intent(this, GameActivity::class.java).putExtra("game", id))
    }

    fun openSettings() {
        val labels = arrayOf("Sounds", "Vibration", "Voice (text to speech)")
        val values = booleanArrayOf(Store.sound, Store.haptics, Store.voice)
        AlertDialog.Builder(this)
            .setTitle("Settings")
            .setMultiChoiceItems(labels, values) { _, which, checked ->
                when (which) {
                    0 -> Store.sound = checked
                    1 -> Store.haptics = checked
                    2 -> Store.voice = checked
                }
            }
            .setNeutralButton("Voice…") { _, _ -> openVoicePicker() }
            .setPositiveButton("Done", null)
            .show()
    }

    private fun openVoicePicker() {
        val voices = Speaker.availableVoices().take(10)
        if (voices.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Voice")
                .setMessage("No voices found. Install \"Speech Services by Google\" from the Play Store for the best voices.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        val labels = voices.mapIndexed { i, v ->
            val quality = when {
                v.quality >= 400 -> "natural"
                v.quality >= 300 -> "good"
                else -> "basic"
            }
            val net = if (v.isNetworkConnectionRequired) " · needs internet" else ""
            "Voice ${i + 1} · ${v.locale.toLanguageTag()} · $quality$net"
        }.toTypedArray()
        val current = voices.indexOfFirst { it.name == Speaker.currentVoiceName() }
        AlertDialog.Builder(this)
            .setTitle("Pick a voice (tap to preview)")
            .setSingleChoiceItems(labels, current) { _, which ->
                Speaker.useVoice(voices[which])
            }
            .setPositiveButton("Done", null)
            .show()
    }
}

class HomeView(context: Context) : View(context) {
    var topInset = 0f

    private class Card(val def: GameDef, val rect: RectF)
    private val cards = ArrayList<Card>()
    private val gearRect = RectF()
    private var pressedCard: Card? = null

    private val cardH = dp(96f)
    private val margin = dp(20f)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        layoutCards(w.toFloat())
        val h = (cards.lastOrNull()?.rect?.bottom ?: dp(600f)) + dp(36f)
        setMeasuredDimension(w, h.toInt())
    }

    private fun layoutCards(w: Float) {
        cards.clear()
        var y = topInset + dp(150f)
        for (track in Track.entries) {
            y += dp(44f)
            for (def in Games.all.filter { it.track == track }) {
                cards.add(Card(def, RectF(margin, y, w - margin, y + cardH)))
                y += cardH + dp(14f)
            }
            y += dp(10f)
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        canvas.drawColor(Ui.BG)

        // ---- header ----
        val hy = topInset + dp(24f)
        val logo = textPaint(Ui.INK, dp(40f), Ui.heavy, 0.02f).apply { textAlign = Paint.Align.LEFT }
        canvas.drawText("Symbl", margin, hy + dp(36f), logo)
        // mirrored accent dot over the 'y'
        canvas.drawCircle(margin + dp(58f), hy + dp(4f), dp(5f), fillPaint(Ui.LETTERS))

        val sub = textPaint(Ui.INK_SOFT, dp(15f), Ui.book, 0.02f).apply { textAlign = Paint.Align.LEFT }
        canvas.drawText("Train your letters & numbers", margin, hy + dp(64f), sub)

        // gear
        gearRect.set(w - dp(64f), hy, w - dp(16f), hy + dp(48f))
        canvas.drawCircle(gearRect.centerX(), gearRect.centerY(), dp(21f), fillPaint(Ui.withAlpha(Ui.INK, 16)))
        canvas.textCentered("⚙", gearRect.centerX(), gearRect.centerY(), textPaint(Ui.INK, dp(21f)))

        // streak + xp chips
        val chipY = hy + dp(86f)
        drawChip(canvas, margin, chipY, "🔥 ${Store.streak()} day streak", Ui.LETTERS)
        drawChip(canvas, margin + dp(170f), chipY, "★ ${Store.xp()} XP", Ui.NUMBERS)

        // ---- sections + cards ----
        var currentTrack: Track? = null
        val sectionPaint = textPaint(Ui.INK_SOFT, dp(15f), Ui.heavy, 0.18f).apply { textAlign = Paint.Align.LEFT }
        for (card in cards) {
            if (card.def.track != currentTrack) {
                currentTrack = card.def.track
                val label = if (currentTrack == Track.LETTERS) "LETTERS · READING" else "NUMBERS · MATH"
                canvas.drawText(label, margin + dp(4f), card.rect.top - dp(16f), sectionPaint)
            }
            drawCard(canvas, card)
        }
    }

    private fun drawChip(canvas: Canvas, x: Float, y: Float, text: String, color: Int) {
        val p = textPaint(Ui.INK, dp(14f), Ui.heavy, 0.02f)
        val tw = p.measureText(text)
        val r = RectF(x, y, x + tw + dp(28f), y + dp(34f))
        canvas.card(r, dp(17f), fillPaint(Ui.withAlpha(color, 26)), 0f)
        canvas.textCentered(text, r.centerX(), r.centerY(), p)
    }

    private fun drawCard(canvas: Canvas, card: Card) {
        val r = card.rect
        val pressed = card === pressedCard
        val bg = if (pressed) Ui.mix(Ui.CARD, card.def.accent, 0.10f) else Ui.CARD
        canvas.card(r, dp(22f), fillPaint(bg), dp(4f))

        // glyph badge
        val bx = r.left + dp(46f); val by = r.centerY()
        canvas.drawCircle(bx, by, dp(28f), fillPaint(Ui.withAlpha(card.def.accent, 34)))
        canvas.textCentered(card.def.glyph, bx, by, textPaint(card.def.deep, dp(26f)))

        val titleP = textPaint(Ui.INK, dp(19f), Ui.heavy, 0.02f).apply { textAlign = Paint.Align.LEFT }
        canvas.drawText(card.def.title, r.left + dp(88f), by - dp(6f), titleP)
        val tagP = textPaint(Ui.INK_SOFT, dp(14f), Ui.book, 0.02f).apply { textAlign = Paint.Align.LEFT }
        canvas.drawText(card.def.tagline, r.left + dp(88f), by + dp(18f), tagP)

        // level + stars
        val lvl = Store.level(card.def.id)
        val stars = Store.bestStars(card.def.id)
        val lp = textPaint(card.def.deep, dp(13f), Ui.heavy, 0.06f)
        canvas.textCentered("LV $lvl", r.right - dp(38f), by - dp(12f), lp)
        for (i in 0 until 3) {
            val sx = r.right - dp(56f) + i * dp(18f)
            canvas.drawPath(
                starPath(sx, by + dp(14f), dp(7f)),
                fillPaint(if (i < stars) Ui.GOLD else Ui.withAlpha(Ui.INK, 26))
            )
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.action) {
            MotionEvent.ACTION_DOWN -> {
                pressedCard = cards.firstOrNull { it.rect.contains(e.x, e.y) }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                val card = pressedCard
                pressedCard = null
                invalidate()
                if (gearRect.contains(e.x, e.y)) { (context as HomeActivity).openSettings(); return true }
                if (card != null && card.rect.contains(e.x, e.y)) {
                    Sfx.pop()
                    (context as HomeActivity).openGame(card.def.id)
                    return true
                }
            }
            MotionEvent.ACTION_CANCEL -> { pressedCard = null; invalidate() }
        }
        return super.onTouchEvent(e)
    }
}
