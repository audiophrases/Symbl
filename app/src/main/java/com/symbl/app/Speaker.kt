package com.symbl.app

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Text-to-speech wrapper. Speaks instructions, words and phonics prompts. */
object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val pending = ArrayList<Pair<String, Float>>()

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ready = true
                synchronized(pending) {
                    pending.forEach { speakNow(it.first, it.second, flush = false) }
                    pending.clear()
                }
            }
        }
    }

    private fun speakNow(text: String, rate: Float, flush: Boolean) {
        val t = tts ?: return
        t.setSpeechRate(rate)
        t.speak(text, if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "symbl${System.nanoTime()}")
    }

    /** Speak text. rate < 1 stretches the word (used for blending/segmenting). */
    fun say(text: String, rate: Float = 1.0f, flush: Boolean = true) {
        if (!Store.voice) return
        if (!ready) {
            synchronized(pending) { pending.add(text to rate) }
            return
        }
        speakNow(text, rate, flush)
    }

    fun sayQueued(text: String, rate: Float = 1.0f) = say(text, rate, flush = false)

    fun pause(ms: Long) {
        if (!Store.voice || !ready) return
        tts?.playSilentUtterance(ms, TextToSpeech.QUEUE_ADD, "sil${System.nanoTime()}")
    }

    fun stop() {
        tts?.stop()
    }
}
