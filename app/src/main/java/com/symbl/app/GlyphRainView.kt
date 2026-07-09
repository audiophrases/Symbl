package com.symbl.app

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Glyph Rain — visuo-spatial attention training under time pressure, inspired
 * by the action-video-game studies that improved reading speed in dyslexia
 * (Franceschini et al.). Letters rain down; tap ONLY the target letter while
 * its mirror twins fall as distractors.
 */
class GlyphRainView(context: Context) : BaseGameView(context, "rain", Ui.LETTERS, Ui.LETTERS_DEEP) {

    override val title get() = L.t("Glyph Rain", "Pluja de Lletres")
    override val timedMode = true
    override val sessionMs = 55_000L

    override fun instruction() = L.t(
        "One target letter. Its mirror twins rain down with it. Tap ONLY the target — fast eyes win!",
        "Una lletra objectiu. Les seves bessones mirall cauen amb ella. Toca NOMÉS l'objectiu — guanyen els ulls ràpids!"
    )

    private class Drop(var x: Float, var y: Float, var speed: Float, val c: Char) {
        var alive = true
        var burst = 0f
    }

    private var target = 'd'
    private var drops = ArrayList<Drop>()
    private var spawnIn = 0f
    private var elapsed = 0f
    private var hits = 0
    private var misses = 0
    private var falseTaps = 0

    override fun startTrial() {
        target = charArrayOf('b', 'd', 'p', 'q')[Random.nextInt(4)]
        drops.clear()
        elapsed = 0f
        spawnIn = 0.3f
        hits = 0; misses = 0; falseTaps = 0
        Speaker.say(L.t("Tap every $target", "Toca cada $target"))
    }

    override fun sessionQuality(): Float {
        val total = hits + misses + falseTaps
        return if (total == 0) 0f else hits.toFloat() / total
    }

    override fun update(dt: Float) {
        elapsed += dt
        val heat = (elapsed / (sessionMs / 1000f)).coerceIn(0f, 1f)  // ramps over the session
        spawnIn -= dt
        if (spawnIn <= 0f) {
            spawnIn = (0.95f - heat * 0.45f - level * 0.03f).coerceAtLeast(0.35f)
            spawn(heat)
        }
        val h = height.toFloat()
        for (d in drops) {
            if (!d.alive) { d.burst += dt * 4f; continue }
            d.y += d.speed * dt
            if (d.y > h + dp(30f)) {
                d.alive = false; d.burst = 1e9f
                if (d.c == target) { misses++; Sfx.wrong() }
            }
        }
        drops.removeAll { (!it.alive && it.burst > 1f) }
    }

    private fun spawn(heat: Float) {
        val mirrors = when (target) {
            'b' -> charArrayOf('d', 'p', 'q'); 'd' -> charArrayOf('b', 'q', 'p')
            'p' -> charArrayOf('q', 'b', 'd'); else -> charArrayOf('p', 'd', 'b')
        }
        val roll = Random.nextFloat()
        val c = when {
            roll < 0.38f -> target
            roll < 0.85f -> mirrors[Random.nextInt(3)]
            else -> charArrayOf('o', 'e', 'a', 'n')[Random.nextInt(4)]
        }
        val x = dp(40f) + Random.nextFloat() * (width - dp(80f))
        val speed = dp(95f) + heat * dp(130f) + level * dp(9f)
        drops.add(Drop(x, -dp(30f), speed, c))
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN) return false
        var best: Drop? = null
        var bestD = dp(52f)
        for (d in drops) {
            if (!d.alive) continue
            val dist = hypot((d.x - e.x).toDouble(), (d.y - e.y).toDouble()).toFloat()
            if (dist < bestD) { bestD = dist; best = d }
        }
        val d = best ?: return false
        d.alive = false
        d.burst = 0f
        if (d.c == target) {
            hits++
            points += 6
            Sfx.pop(); Haptics.tick()
        } else {
            falseTaps++
            points = (points - 3).coerceAtLeast(0)
            Sfx.wrong(); Haptics.error()
        }
        return true
    }

    override fun drawTrial(canvas: Canvas) {
        val w = width.toFloat()
        for (d in drops) {
            if (d.alive) {
                canvas.textCentered(d.c.toString(), d.x, d.y, textPaint(Ui.INK, dp(44f)))
            } else if (d.burst <= 1f) {
                // pop ring
                val p = fillPaint(Ui.withAlpha(if (d.c == target) Ui.GOOD else Ui.BAD, ((1f - d.burst) * 180).toInt()))
                canvas.drawCircle(d.x, d.y, dp(22f) + d.burst * dp(26f), p)
            }
        }

        // mask the header band so drops slide in underneath it
        canvas.drawRect(0f, 0f, w, contentTop() + dp(66f), fillPaint(Ui.BG))
        canvas.textCentered(L.t("tap every", "toca cada"), w / 2f - dp(50f), contentTop() + dp(42f), softText)
        canvas.drawCircle(w / 2f + dp(36f), contentTop() + dp(38f), dp(26f), fillPaint(Ui.withAlpha(Ui.LETTERS, 40)))
        canvas.textCentered(target.toString(), w / 2f + dp(36f), contentTop() + dp(38f),
            textPaint(Ui.LETTERS_DEEP, dp(34f)))

        canvas.textCentered("✓ $hits   ✗ ${falseTaps + misses}", w / 2f, height - dp(40f), softText)
    }
}
