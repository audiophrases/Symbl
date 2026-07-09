package com.symbl.app

import android.content.Context

enum class Track { LETTERS, NUMBERS }

class GameDef(
    val id: String,
    private val titleEn: String,
    private val titleCa: String,
    private val tagEn: String,
    private val tagCa: String,
    val glyph: String,
    val track: Track,
    val factory: (Context) -> BaseGameView
) {
    val title: String get() = L.t(titleEn, titleCa)
    val tagline: String get() = L.t(tagEn, tagCa)
    val accent: Int get() = if (track == Track.LETTERS) Ui.LETTERS else Ui.NUMBERS
    val deep: Int get() = if (track == Track.LETTERS) Ui.LETTERS_DEEP else Ui.NUMBERS_DEEP
}

object Games {
    val all: List<GameDef> = listOf(
        GameDef("mirror", "Mirror Match", "Miralls",
            "Tame b · d · p · q", "Domina b · d · p · q", "b", Track.LETTERS) { MirrorMatchView(it) },
        GameDef("sound", "Sound Forge", "Farga de Sons",
            "Hear it, map it to letters", "Escolta i troba les lletres", "S", Track.LETTERS) { SoundForgeView(it) },
        GameDef("trace", "Letter Trace", "Traça Lletres",
            "Feel the shape of letters", "Sent la forma de les lletres", "✎", Track.LETTERS) { LetterTraceView(it) },
        GameDef("echo", "Echo Words", "Llegeix en Veu Alta",
            "Read aloud, be heard", "Llegeix fort i clar", "🎤", Track.LETTERS) { EchoWordsView(it) },
        GameDef("hunt", "Letter Hunt", "Caça de Lletres",
            "Find letters in your world", "Troba lletres al teu món", "📷", Track.LETTERS) { LetterHuntView(it) },
        GameDef("rain", "Glyph Rain", "Pluja de Lletres",
            "Fast eyes, sharp focus", "Ulls ràpids, atenció fina", "☂", Track.LETTERS) { GlyphRainView(it) },
        GameDef("dots", "Dot Duel", "Duel de Punts",
            "Which side has more?", "Quin costat en té més?", "●", Track.NUMBERS) { DotDuelView(it) },
        GameDef("line", "Number Line", "Recta Numèrica",
            "Roll the marble to the number", "Porta la bola fins al nombre", "⟷", Track.NUMBERS) { NumberLineView(it) },
        GameDef("flash", "Flash Count", "Compta Llampec",
            "Count in a blink", "Compta en un obrir i tancar d'ulls", "⚡", Track.NUMBERS) { FlashCountView(it) },
        GameDef("sprint", "Math Sprint", "Esprint de Càlcul",
            "Fast facts, big combos", "Càlcul ràpid, combos grans", "×", Track.NUMBERS) { MathSprintView(it) },
    )

    fun byId(id: String): GameDef = all.first { it.id == id }
}
