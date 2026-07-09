package com.symbl.app

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

/** Tiny persistence layer: per-game adaptive level, stars, XP, streak, settings. */
object Store {
    private lateinit var sp: SharedPreferences

    fun init(context: Context) {
        if (!::sp.isInitialized) {
            sp = context.applicationContext.getSharedPreferences("symbl", Context.MODE_PRIVATE)
        }
    }

    // ---- adaptive level (1-based, per game) ----
    fun level(gameId: String): Int = sp.getInt("lvl_$gameId", 1)

    fun setLevel(gameId: String, level: Int) {
        sp.edit().putInt("lvl_$gameId", level.coerceIn(1, 12)).apply()
    }

    // ---- stars ----
    fun bestStars(gameId: String): Int = sp.getInt("star_$gameId", 0)

    fun recordStars(gameId: String, stars: Int) {
        if (stars > bestStars(gameId)) sp.edit().putInt("star_$gameId", stars).apply()
    }

    // ---- xp ----
    fun xp(): Int = sp.getInt("xp", 0)

    fun addXp(amount: Int) {
        sp.edit().putInt("xp", xp() + amount).apply()
    }

    fun plays(gameId: String): Int = sp.getInt("plays_$gameId", 0)

    fun recordPlay(gameId: String) {
        sp.edit().putInt("plays_$gameId", plays(gameId) + 1).apply()
    }

    // ---- daily streak ----
    private fun dayStamp(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
    }

    /** Call when a session completes; returns current streak length. */
    fun touchStreak(): Int {
        val today = dayStamp()
        val last = sp.getInt("streak_day", 0)
        var count = sp.getInt("streak_n", 0)
        if (last == today) return count
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
        count = if (last == yesterday) count + 1 else 1
        sp.edit().putInt("streak_day", today).putInt("streak_n", count).apply()
        return count
    }

    fun streak(): Int {
        val today = dayStamp()
        val last = sp.getInt("streak_day", 0)
        if (last == today) return sp.getInt("streak_n", 0)
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
        return if (last == yesterday) sp.getInt("streak_n", 0) else 0
    }

    // ---- settings ----
    var sound: Boolean
        get() = sp.getBoolean("set_sound", true)
        set(v) = sp.edit().putBoolean("set_sound", v).apply()

    var haptics: Boolean
        get() = sp.getBoolean("set_haptics", true)
        set(v) = sp.edit().putBoolean("set_haptics", v).apply()

    var voice: Boolean
        get() = sp.getBoolean("set_voice", true)
        set(v) = sp.edit().putBoolean("set_voice", v).apply()

    /** "en" or "ca" (Catalan). */
    var lang: String
        get() = sp.getString("set_lang", "en") ?: "en"
        set(v) = sp.edit().putString("set_lang", v).apply()

    var dark: Boolean
        get() = sp.getBoolean("set_dark", false)
        set(v) = sp.edit().putBoolean("set_dark", v).apply()

    var dyslexicFont: Boolean
        get() = sp.getBoolean("set_dysfont", false)
        set(v) = sp.edit().putBoolean("set_dysfont", v).apply()

    /** Prefer the natural network TTS voice when online (falls back to offline automatically). */
    var preferNaturalVoice: Boolean
        get() = sp.getBoolean("set_natural_voice", true)
        set(v) = sp.edit().putBoolean("set_natural_voice", v).apply()

    /** Preferred TTS voice, remembered per language. */
    fun voiceName(lang: String): String? = sp.getString("set_voice_name_$lang", null)

    fun setVoiceName(lang: String, name: String?) {
        sp.edit().putString("set_voice_name_$lang", name).apply()
    }
}
