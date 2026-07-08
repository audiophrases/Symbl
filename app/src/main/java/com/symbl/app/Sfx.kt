package com.symbl.app

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Synthesized sound effects: generated as WAV files in cache on first run,
 * then played through SoundPool. No bundled assets needed.
 */
object Sfx {
    private const val SR = 44100
    private var pool: SoundPool? = null
    private val ids = HashMap<String, Int>()

    fun init(context: Context) {
        if (pool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()

        val dir = File(context.cacheDir, "sfx").apply { mkdirs() }
        load(dir, "correct") { tone(it, 660.0, 0.0, 0.07, 0.16) + tone(it, 880.0, 0.0, 0.13, 0.18) }
        load(dir, "wrong") { tone(it, 170.0, 0.0, 0.16, 0.20, harmonic = 0.5) }
        load(dir, "tick") { tone(it, 1250.0, 0.0, 0.03, 0.08) }
        load(dir, "pop") { sweep(it, 340.0, 940.0, 0.07, 0.16) }
        load(dir, "fanfare") {
            tone(it, 523.25, 0.00, 0.09, 0.15) + tone(it, 659.25, 0.09, 0.09, 0.15) +
            tone(it, 783.99, 0.18, 0.09, 0.15) + tone(it, 1046.5, 0.27, 0.24, 0.17)
        }
        load(dir, "whoosh") { sweep(it, 900.0, 250.0, 0.18, 0.10) }
    }

    private inline fun load(dir: File, name: String, gen: (DoubleArray) -> Unit) {
        val f = File(dir, "$name.wav")
        if (!f.exists()) {
            val seconds = 0.6
            val buf = DoubleArray((SR * seconds).toInt())
            gen(buf)
            writeWav(f, buf)
        }
        ids[name] = pool!!.load(f.absolutePath, 1)
    }

    /** Adds a sine tone with attack/decay envelope into buf. Returns 0 so calls can be chained with +. */
    private fun tone(buf: DoubleArray, freq: Double, start: Double, dur: Double, gain: Double, harmonic: Double = 0.15): Int {
        val s0 = (start * SR).toInt()
        val n = (dur * SR).toInt()
        for (i in 0 until min(n, buf.size - s0)) {
            val t = i.toDouble() / SR
            val env = min(1.0, i / (0.006 * SR)) * (1.0 - i.toDouble() / n)
            val v = sin(2 * PI * freq * t) + harmonic * sin(4 * PI * freq * t)
            buf[s0 + i] += v * env * gain
        }
        return 0
    }

    private fun sweep(buf: DoubleArray, f0: Double, f1: Double, dur: Double, gain: Double): Int {
        val n = (dur * SR).toInt()
        var phase = 0.0
        for (i in 0 until min(n, buf.size)) {
            val f = f0 + (f1 - f0) * i / n
            phase += 2 * PI * f / SR
            val env = min(1.0, i / (0.004 * SR)) * (1.0 - i.toDouble() / n)
            buf[i] += sin(phase) * env * gain
        }
        return 0
    }

    private fun writeWav(f: File, buf: DoubleArray) {
        val pcm = ByteArray(buf.size * 2)
        for (i in buf.indices) {
            val v = (buf[i].coerceIn(-1.0, 1.0) * 32767).toInt()
            pcm[i * 2] = (v and 0xFF).toByte()
            pcm[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
        }
        FileOutputStream(f).use { out ->
            val dataLen = pcm.size
            val h = ByteArray(44)
            fun putStr(off: Int, s: String) { s.forEachIndexed { i, c -> h[off + i] = c.code.toByte() } }
            fun putInt(off: Int, v: Int) {
                h[off] = (v and 0xFF).toByte(); h[off + 1] = ((v shr 8) and 0xFF).toByte()
                h[off + 2] = ((v shr 16) and 0xFF).toByte(); h[off + 3] = ((v shr 24) and 0xFF).toByte()
            }
            fun putShort(off: Int, v: Int) { h[off] = (v and 0xFF).toByte(); h[off + 1] = ((v shr 8) and 0xFF).toByte() }
            putStr(0, "RIFF"); putInt(4, 36 + dataLen); putStr(8, "WAVE")
            putStr(12, "fmt "); putInt(16, 16); putShort(20, 1); putShort(22, 1)
            putInt(24, SR); putInt(28, SR * 2); putShort(32, 2); putShort(34, 16)
            putStr(36, "data"); putInt(40, dataLen)
            out.write(h); out.write(pcm)
        }
    }

    private fun play(name: String, vol: Float = 1f) {
        if (!Store.sound) return
        val id = ids[name] ?: return
        pool?.play(id, vol, vol, 1, 0, 1f)
    }

    fun correct() = play("correct")
    fun wrong() = play("wrong", 0.8f)
    fun tick() = play("tick", 0.6f)
    fun pop() = play("pop", 0.9f)
    fun fanfare() = play("fanfare")
    fun whoosh() = play("whoosh", 0.7f)
}
