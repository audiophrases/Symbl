package com.symbl.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import java.util.Locale

/**
 * Text-to-speech wrapper. Voice is a central part of Symbl, so this is picky:
 * prefers the Google engine, then picks the best voice for the app language.
 *
 * Android's TTS engine ships two tiers of voice per language: compact on-device
 * ("-local") voices, and much more natural WaveNet-style neural voices that need
 * a network round-trip ("-network", flagged isNetworkConnectionRequired). We
 * can't embed a proprietary cloud engine (no redistributable SDK), but this one
 * is reachable through the public Android TTS API — so when online, Symbl
 * prefers it; if a network utterance ever fails (or connectivity drops mid-use),
 * it falls back to the best offline voice automatically so speech never goes
 * silent. The user's explicit voice pick (Settings > Voice) always wins over
 * this default, and is remembered per language.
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

    private fun langCode() = if (Store.lang == "ca") "ca" else "en"
    private fun locale() = if (Store.lang == "ca") Locale("ca", "ES") else Locale.US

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
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {}
                override fun onError(utteranceId: String?) = handleSpeechError(t)
                override fun onError(utteranceId: String?, errorCode: Int) = handleSpeechError(t)
            })
            applyLanguage(t)
            ready = true
            synchronized(pending) {
                pending.forEach { speakNow(it.first, it.second, flush = false) }
                pending.clear()
            }
        }, engine)
        tts = instance
    }

    /** A network voice just failed (offline, weak signal, etc.) — drop to the best offline voice so speech keeps working. */
    private fun handleSpeechError(t: TextToSpeech) {
        val v = try { t.voice } catch (_: Exception) { null }
        if (v == null || !v.isNetworkConnectionRequired) return
        Log.w("Symbl", "Network voice '${v.name}' failed — falling back to offline")
        val offline = langVoices(t).firstOrNull { !it.isNetworkConnectionRequired }
        if (offline != null) try { t.voice = offline } catch (_: Exception) {}
    }

    private fun applyLanguage(t: TextToSpeech) {
        val result = t.setLanguage(locale())
        if (result < TextToSpeech.LANG_AVAILABLE) {
            Log.w("Symbl", "TTS language ${locale()} unavailable (code $result)")
        }
        applyBestVoice(t)
    }

    /** Call after Store.lang changes. */
    fun onLanguageChanged() {
        tts?.let { applyLanguage(it) }
    }

    /** Call after Store.preferNaturalVoice changes, to re-pick the default (explicit picks are untouched). */
    fun refreshVoice() {
        tts?.let { applyBestVoice(it) }
    }

    private fun hasInternet(): Boolean {
        val ctx = appCtx ?: return false
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /** User's saved explicit pick wins; otherwise prefer the natural network voice while online. */
    private fun applyBestVoice(t: TextToSpeech) {
        val voices = langVoices(t)
        if (voices.isEmpty()) return
        val saved = voices.firstOrNull { it.name == Store.voiceName(langCode()) }
        val chosen = saved ?: pickDefaultVoice(voices)
        try {
            t.voice = chosen
            Log.i("Symbl", "TTS voice=${chosen.name} quality=${chosen.quality} network=${chosen.isNetworkConnectionRequired}")
        } catch (e: Exception) {
            Log.w("Symbl", "setting voice failed", e)
        }
    }

    private fun pickDefaultVoice(voices: List<Voice>): Voice {
        val network = voices.filter { it.isNetworkConnectionRequired }
        val offline = voices.filter { !it.isNetworkConnectionRequired }
        val wantsNatural = Store.preferNaturalVoice && hasInternet()
        return (if (wantsNatural) network.firstOrNull() else null)
            ?: offline.firstOrNull() ?: voices.first()
    }

    private fun langVoices(t: TextToSpeech): List<Voice> = try {
        (t.voices ?: emptySet())
            .filter { it.locale.language == langCode() }
            .filter { !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            .sortedByDescending { it.quality }
    } catch (_: Exception) { emptyList() }

    /** For the Settings voice picker. */
    fun availableVoices(): List<Voice> = tts?.let { langVoices(it) } ?: emptyList()

    fun currentVoiceName(): String? = try { tts?.voice?.name } catch (_: Exception) { null }

    fun useVoice(v: Voice) {
        try {
            tts?.voice = v
            Store.setVoiceName(langCode(), v.name)
            say(L.t("Hi! I will be your voice.", "Hola! Seré la teva veu."), RATE_NORMAL)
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
