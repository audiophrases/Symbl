package com.symbl.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.RectF
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.MotionEvent
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

/**
 * Echo Words — reading aloud with on-device speech recognition. The word is
 * shown (never spoken first — this is reading practice); the player taps the
 * mic and reads it. Real decoding-to-speech practice with instant feedback,
 * the loop most dyslexia tutoring is built around.
 */
class EchoWordsView(context: Context) : BaseGameView(context, "echo", Ui.LETTERS, Ui.LETTERS_DEEP) {

    override val title get() = L.t("Echo Words", "Llegeix en Veu Alta")
    override val totalTrials = 8

    override fun instruction() = L.t(
        "A word appears. Tap the microphone and read it out loud, clearly. Two tries per word — you've got this!",
        "Apareix una paraula. Toca el micròfon i llegeix-la en veu alta, ben clar. Dos intents per paraula!"
    )

    private var word = ""
    private var attempts = 0
    private var listening = false
    private var heard = ""
    private var message = ""
    private var micPulse = 0f
    private var rms = 0f
    private val used = HashSet<String>()
    private var recognizer: SpeechRecognizer? = null

    private val micRect = RectF()
    private val skipRect = RectF()

    private fun tier() = when {
        level <= 2 -> 1
        level <= 4 -> 2
        level <= 7 -> 3
        else -> 4
    }

    override fun startTrial() {
        word = WordBank.readWord(tier(), used)
        used.add(word)
        attempts = 0
        heard = ""
        message = ""
        listening = false
    }

    private fun hasMic(): Boolean =
        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (recognizer == null && SpeechRecognizer.isRecognitionAvailable(context)) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
                it.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) { rms = rmsdB.coerceIn(0f, 10f) / 10f }
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { listening = false }
                    override fun onError(error: Int) {
                        listening = false
                        android.util.Log.w("Symbl", "SpeechRecognizer error $error")
                        message = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                L.t("I didn't catch that — try again", "No t'he sentit bé — torna-ho a provar")
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                L.t("Allow the microphone to play", "Permet el micròfon per jugar")
                            12, 13 -> // language unavailable / not supported
                                L.t("This speech language isn't installed — check Google app languages",
                                    "Aquesta llengua de veu no està instal·lada — revisa les llengües de l'app de Google")
                            else ->
                                L.t("Microphone hiccup — tap to retry", "Problema amb el micròfon — torna a tocar")
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        listening = false
                        val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: arrayListOf()
                        onHeard(texts)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        return recognizer
    }

    private fun listen() {
        if (phase != Phase.PLAYING || listening) return
        if (!hasMic()) {
            message = L.t("Allow the microphone to play", "Permet el micròfon per jugar")
            (context as? GameActivity)?.requestMic()
            return
        }
        val rec = ensureRecognizer()
        if (rec == null) {
            message = L.t("Speech recognition isn't available on this phone", "El reconeixement de veu no està disponible")
            return
        }
        Speaker.stop()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (L.ca) "ca-ES" else "en-US")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        heard = ""
        message = ""
        listening = true
        try {
            rec.startListening(intent)
        } catch (e: Exception) {
            listening = false
            message = L.t("Microphone hiccup — tap to retry", "Problema amb el micròfon — torna a tocar")
        }
    }

    private fun norm(s: String): String {
        val lower = s.lowercase().trim()
        val decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD)
        return decomposed.filter { it.isLetter() || it == ' ' }
            .filter { it.code < 0x300 || it.code > 0x36F }
    }

    private fun editDistance(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            dp[i][j] = min(
                min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                dp[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
            )
        }
        return dp[a.length][b.length]
    }

    private fun matches(candidate: String): Boolean {
        val target = norm(word)
        val cand = norm(candidate)
        if (cand == target) return true
        if (cand.split(" ").any { it == target }) return true
        val tol = if (target.length >= 5) 1 else 0
        return cand.split(" ").any { editDistance(it, target) <= tol }
    }

    private fun onHeard(texts: List<String>) {
        if (phase != Phase.PLAYING) return
        heard = texts.firstOrNull() ?: ""
        if (texts.any { matches(it) }) {
            finishTrial(true, if (attempts == 0) 14 else 8, showMs = 1000)
            return
        }
        attempts++
        if (attempts >= 2) {
            Speaker.say(word, Speaker.RATE_SLOW)
            finishTrial(false, showMs = 1600)
        } else {
            message = L.t("So close — one more try!", "Gairebé — un intent més!")
        }
    }

    override fun update(dt: Float) {
        micPulse += dt * 5f
        if (!listening) rms *= (1f - 4f * dt).coerceAtLeast(0f)
    }

    override fun onGameTouch(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_DOWN) return false
        if (hit(micRect, e)) { listen(); return true }
        if (hit(skipRect, e)) {
            recognizer?.cancel()
            listening = false
            Speaker.say(word, Speaker.RATE_SLOW)
            finishTrial(false, showMs = 1400)
            return true
        }
        return false
    }

    override fun drawTrial(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()

        canvas.textCentered(L.t("Read out loud:", "Llegeix en veu alta:"), w / 2f,
            contentTop() + dp(44f), textPaint(Ui.INK, dp(22f)))

        // the word — big, wide-spaced: this is the reading exercise
        val size = if (word.length > 8) dp(44f) else dp(60f)
        canvas.textCentered(word, w / 2f, h * 0.30f, textPaint(Ui.INK, size, Ui.heavy, 0.16f))

        // attempt dots
        for (i in 0 until 2) {
            canvas.drawCircle(w / 2f + (i - 0.5f) * dp(24f), h * 0.38f, dp(6f),
                fillPaint(if (i < 2 - attempts) Ui.withAlpha(Ui.LETTERS, 160) else Ui.withAlpha(Ui.INK, 40)))
        }

        // mic button
        val cy = h * 0.56f
        micRect.set(w / 2f - dp(70f), cy - dp(70f), w / 2f + dp(70f), cy + dp(70f))
        val glow = if (listening) dp(16f) + rms * dp(26f) + sin(micPulse) * dp(4f) else dp(10f)
        canvas.drawCircle(w / 2f, cy, dp(56f) + glow, fillPaint(Ui.withAlpha(Ui.LETTERS, if (listening) 70 else 34)))
        canvas.drawCircle(w / 2f, cy, dp(56f), fillPaint(if (listening) Ui.BAD else Ui.LETTERS))
        canvas.textCentered("🎤", w / 2f, cy, textPaint(0xFFFFFFFF.toInt(), dp(40f)))
        canvas.textCentered(
            if (listening) L.t("listening…", "t'escolto…") else L.t("tap and read", "toca i llegeix"),
            w / 2f, cy + dp(100f), softText)

        // status line
        if (message.isNotEmpty()) {
            canvas.textCentered(message, w / 2f, h * 0.74f, textPaint(Ui.LETTERS_DEEP, dp(17f)))
        } else if (heard.isNotEmpty()) {
            canvas.textCentered(L.t("I heard: “$heard”", "He sentit: «$heard»"), w / 2f, h * 0.74f,
                textPaint(Ui.INK_SOFT, dp(16f), Ui.book))
        }

        // skip
        skipRect.set(w / 2f - dp(70f), h - dp(120f), w / 2f + dp(70f), h - dp(66f))
        canvas.card(skipRect, dp(27f), fillPaint(Ui.withAlpha(Ui.INK, 20)), 0f)
        canvas.textCentered(L.t("skip", "salta"), skipRect.centerX(), skipRect.centerY(),
            textPaint(Ui.INK, dp(17f)))
    }

    override fun drawFeedback(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val size = if (word.length > 8) dp(44f) else dp(60f)
        canvas.textCentered(word, w / 2f, h * 0.30f, textPaint(Ui.LETTERS_DEEP, size, Ui.heavy, 0.16f))
        if (heard.isNotEmpty()) {
            canvas.textCentered(L.t("I heard: “$heard”", "He sentit: «$heard»"), w / 2f, h * 0.45f,
                textPaint(Ui.INK_SOFT, dp(17f), Ui.book))
        }
    }

    override fun onDetachedFromWindow() {
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
        super.onDetachedFromWindow()
    }
}
