package com.symbl.app

import android.content.Context

enum class Track { LETTERS, NUMBERS }

class GameDef(
    val id: String,
    val title: String,
    val tagline: String,
    val glyph: String,
    val track: Track,
    val factory: (Context) -> BaseGameView
) {
    val accent: Int get() = if (track == Track.LETTERS) Ui.LETTERS else Ui.NUMBERS
    val deep: Int get() = if (track == Track.LETTERS) Ui.LETTERS_DEEP else Ui.NUMBERS_DEEP
}

object Games {
    val all: List<GameDef> = listOf(
        GameDef("mirror", "Mirror Match", "Tame b · d · p · q", "b", Track.LETTERS) { MirrorMatchView(it) },
        GameDef("sound", "Sound Forge", "Hear it, map it to letters", "S", Track.LETTERS) { SoundForgeView(it) },
        GameDef("trace", "Letter Trace", "Feel the shape of letters", "✎", Track.LETTERS) { LetterTraceView(it) },
        GameDef("rain", "Glyph Rain", "Fast eyes, sharp focus", "☂", Track.LETTERS) { GlyphRainView(it) },
        GameDef("dots", "Dot Duel", "Which side has more?", "●", Track.NUMBERS) { DotDuelView(it) },
        GameDef("line", "Number Line", "Roll the marble to the number", "⟷", Track.NUMBERS) { NumberLineView(it) },
        GameDef("flash", "Flash Count", "Count in a blink", "⚡", Track.NUMBERS) { FlashCountView(it) },
        GameDef("sprint", "Math Sprint", "Fast facts, big combos", "×", Track.NUMBERS) { MathSprintView(it) },
    )

    fun byId(id: String): GameDef = all.first { it.id == id }
}
