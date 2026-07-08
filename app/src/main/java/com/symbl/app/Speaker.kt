package com.symbl.app

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale

/**
 * Text-to-speech wrapper. Voice is a central part of Symbl, so this is picky:
 * prefers the Google engine, then pins the highest-quality installed English
 * voice (instead of letting the engine pick per-utterance defaults, which
 * sounds inconsistent). The user can override the voice in Settings.
 */
object Speaker {
    const val RATE_NORMAL = 1.0f
    const val RATE_SLOW = 0.7f      // "hear it again slowly"
    const val RATE_STRETCH = 0.5f   // blending: stretched but still natural
    const val RATE_LETTER = 0.85f   // single letter names

    private const val GOOGLE_ENGINE = "com.google.android.tts"

    private var tts: TextToSpeech? = null
    private var ready = false
    private var triedGoogle = false
    private var appCtx: Context? = null
    private val pending = ArrayList<Pair<String, Float>>()

    fun init(context: Context) {
        appCtx = context.applicationContext
        if (tts != null) return
        create(engine = null)
    }

    private fun create(engine: String?) {
        ready = false
        val ctx = appCtx ?: return
        var instance: TextToSpeech? = null
        instance = TextToSpeech(ctx, { status ->
            if (status != TextToSpeech.SUCCESS) {
                Log.w("Symbl", "TTS init failed (engine=$engine)")
                return@TextToSpeech
            }
            val t = instance ?: return@TextToSpeech
            // If the default engine isn't Google's but Google's is installed, switch once.
            if (engine == null && !triedGoogle) {
                triedGoogle = true
                val hasGoogle = try { t.engines.any { it.name == GOOGLE_ENGINE } } catch (_: Exception) { false }
                val current = try { t.defaultEngine } catch (_: Exception) { null }
                if (hasGoogle && current != GOOGLE_ENGINE) {
                    t.shutdown()
                    create(GOOGLE_ENGINE)
                    return@TextToSpeech
                }
            }
            t.language = Locale.US
            applyBestVoice(t)
            ready = true
            synchronized(pending) {
                pending.forEach { speakNow(it.first, it.second, flush = false) }
                pending.clear()
            }
        }, engine)
        tts = instance
    }

    /** Highest-quality installed English voice; user's saved choice wins if still present. */
    private fun applyBestVoice(t: TextToSpeech) {
        val voices = englishVoices(t)
        if (voices.isEmpty()) return
        val savedName = Store.voiceName
        val saved = voices.firstOrNull { it.name == savedName }
        val chosen = saved ?: voices.first()
        try {
            t.voice = chosen
            Log.i("Symbl", "TTS voice=${chosen.name} quality=${chosen.quality} network=${chosen.isNetworkConnectionRequired}")
        } catch (e: Exception) {
            Log.w("Symbl", "setting voice failed", e)
        }
    }

    private fun englishVoices(t: TextToSpeech): List<Voice> = try {
        (t.voices ?: emptySet())
            .filter { it.locale.language == "en" }
            .filter { !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            .sortedWith(
                compareByDescending<Voice> { it.quality }
                    .thenBy { it.isNetworkConnectionRequired }          // offline first: reliable + low latency
                    .thenByDescending { it.locale == Locale.US }
            )
    } catch (_: Exception) { emptyList() }

    /** For the Settings voice picker. */
    fun availableVoices(): List<Voice> = tts?.let { englishVoices(it) } ?: emptyList()

    fun currentVoiceName(): String? = try { tts?.voice?.name } catch (_: Exception) { null }

    fun useVoice(v: Voice) {
        try {
            tts?.voice = v
            Store.voiceName = v.name
            say("Hi! I will be your voice.", RATE_NORMAL)
        } catch (e: Exception) {
            Log.w("Symbl", "useVoice failed", e)
        }
    }

    private fun speakNow(text: String, rate: Float, flush: Boolean) {
        val t = tts ?: return
        t.setSpeechRate(rate)
        t.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "symbl${System.nanoTime()}")
    }

    /** Speak text. rate < 1 stretches the word (used for blending/segmenting). */
    fun say(text: String, rate: Float = RATE_NORMAL, flush: Boolean = true) {
        if (!Store.voice) return
        if (!ready) {
            synchronized(pending) { pending.add(text to rate) }
            return
        }
        speakNow(text, rate, flush)
    }

    fun sayQueued(text: String, rate: Float = RATE_NORMAL) = say(text, rate, flush = false)

    fun pause(ms: Long) {
        if (!Store.voice || !ready) return
        tts?.playSilentUtterance(ms, TextToSpeech.QUEUE_ADD, "sil${System.nanoTime()}")
    }

    fun stop() {
        tts?.stop()
    }
}
