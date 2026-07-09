package com.symbl.app

/**
 * Stroke definitions for traceable glyphs. Coordinates are normalized to a
 * 0..1 box (y grows downward). Each glyph is a list of strokes in writing
 * order; each stroke is a polyline of waypoints (smoothed + resampled at
 * render time).
 */
object LetterStrokes {

    private fun s(vararg p: Float): List<Pair<Float, Float>> {
        val out = ArrayList<Pair<Float, Float>>(p.size / 2)
        var i = 0
        while (i < p.size) { out.add(p[i] to p[i + 1]); i += 2 }
        return out
    }

    val glyphs: Map<Char, List<List<Pair<Float, Float>>>> = mapOf(
        'b' to listOf(
            s(0.32f, 0.08f, 0.32f, 0.95f),
            s(0.32f, 0.55f, 0.45f, 0.50f, 0.58f, 0.52f, 0.67f, 0.62f, 0.69f, 0.74f, 0.64f, 0.86f, 0.52f, 0.93f, 0.40f, 0.93f, 0.32f, 0.88f)
        ),
        'd' to listOf(
            s(0.68f, 0.55f, 0.55f, 0.50f, 0.42f, 0.52f, 0.33f, 0.62f, 0.31f, 0.74f, 0.36f, 0.86f, 0.48f, 0.93f, 0.60f, 0.93f, 0.68f, 0.88f),
            s(0.68f, 0.08f, 0.68f, 0.95f)
        ),
        'p' to listOf(
            s(0.32f, 0.35f, 0.32f, 0.98f),
            s(0.32f, 0.42f, 0.45f, 0.36f, 0.58f, 0.38f, 0.67f, 0.48f, 0.69f, 0.58f, 0.64f, 0.68f, 0.52f, 0.74f, 0.40f, 0.73f, 0.32f, 0.68f)
        ),
        'q' to listOf(
            s(0.68f, 0.42f, 0.55f, 0.36f, 0.42f, 0.38f, 0.33f, 0.48f, 0.31f, 0.58f, 0.36f, 0.68f, 0.48f, 0.74f, 0.60f, 0.73f, 0.68f, 0.68f),
            s(0.68f, 0.35f, 0.68f, 0.98f)
        ),
        'm' to listOf(
            s(0.18f, 0.38f, 0.18f, 0.93f),
            s(0.18f, 0.52f, 0.23f, 0.42f, 0.31f, 0.38f, 0.40f, 0.42f, 0.44f, 0.52f, 0.44f, 0.93f),
            s(0.44f, 0.52f, 0.49f, 0.42f, 0.57f, 0.38f, 0.66f, 0.42f, 0.70f, 0.52f, 0.70f, 0.93f)
        ),
        'n' to listOf(
            s(0.30f, 0.38f, 0.30f, 0.93f),
            s(0.30f, 0.52f, 0.36f, 0.42f, 0.46f, 0.38f, 0.57f, 0.42f, 0.62f, 0.52f, 0.62f, 0.93f)
        ),
        'u' to listOf(
            s(0.30f, 0.38f, 0.30f, 0.72f, 0.33f, 0.84f, 0.42f, 0.92f, 0.53f, 0.92f, 0.62f, 0.85f, 0.66f, 0.75f, 0.66f, 0.38f),
            s(0.66f, 0.38f, 0.66f, 0.93f)
        ),
        's' to listOf(
            s(0.64f, 0.44f, 0.55f, 0.37f, 0.44f, 0.36f, 0.35f, 0.41f, 0.33f, 0.50f, 0.40f, 0.58f, 0.52f, 0.62f, 0.62f, 0.68f, 0.65f, 0.78f, 0.58f, 0.88f, 0.46f, 0.91f, 0.36f, 0.87f)
        ),
        'z' to listOf(
            s(0.30f, 0.38f, 0.68f, 0.38f, 0.30f, 0.92f, 0.68f, 0.92f)
        ),
        'a' to listOf(
            s(0.64f, 0.52f, 0.52f, 0.44f, 0.40f, 0.45f, 0.31f, 0.55f, 0.29f, 0.68f, 0.34f, 0.81f, 0.46f, 0.88f, 0.58f, 0.85f, 0.64f, 0.76f),
            s(0.64f, 0.44f, 0.64f, 0.92f)
        ),
        'e' to listOf(
            s(0.31f, 0.65f, 0.66f, 0.65f, 0.66f, 0.55f, 0.58f, 0.45f, 0.46f, 0.42f, 0.35f, 0.48f, 0.30f, 0.60f, 0.31f, 0.74f, 0.38f, 0.85f, 0.50f, 0.90f, 0.62f, 0.86f)
        ),
        '2' to listOf(
            s(0.32f, 0.30f, 0.40f, 0.20f, 0.52f, 0.17f, 0.63f, 0.22f, 0.67f, 0.33f, 0.62f, 0.46f, 0.48f, 0.60f, 0.34f, 0.74f, 0.30f, 0.85f, 0.68f, 0.85f)
        ),
        '3' to listOf(
            s(0.33f, 0.24f, 0.44f, 0.17f, 0.57f, 0.18f, 0.65f, 0.27f, 0.63f, 0.39f, 0.52f, 0.48f, 0.46f, 0.50f, 0.54f, 0.52f, 0.64f, 0.60f, 0.66f, 0.72f, 0.59f, 0.83f, 0.46f, 0.87f, 0.34f, 0.81f)
        ),
        '5' to listOf(
            s(0.64f, 0.18f, 0.36f, 0.18f),
            s(0.36f, 0.18f, 0.34f, 0.45f, 0.45f, 0.40f, 0.56f, 0.42f, 0.65f, 0.52f, 0.67f, 0.65f, 0.61f, 0.78f, 0.48f, 0.85f, 0.36f, 0.80f)
        ),
        '6' to listOf(
            s(0.60f, 0.18f, 0.48f, 0.28f, 0.38f, 0.42f, 0.32f, 0.58f, 0.33f, 0.72f, 0.42f, 0.84f, 0.55f, 0.85f, 0.65f, 0.76f, 0.66f, 0.63f, 0.57f, 0.54f, 0.44f, 0.55f, 0.35f, 0.64f)
        ),
        '7' to listOf(
            s(0.30f, 0.18f, 0.68f, 0.18f, 0.48f, 0.55f, 0.38f, 0.88f)
        ),
        '9' to listOf(
            s(0.64f, 0.35f, 0.56f, 0.24f, 0.44f, 0.21f, 0.34f, 0.28f, 0.31f, 0.40f, 0.36f, 0.51f, 0.48f, 0.55f, 0.60f, 0.50f, 0.65f, 0.40f, 0.66f, 0.60f, 0.62f, 0.78f, 0.54f, 0.88f)
        )
    )

    /** Words spoken when a glyph starts ("b — as in ball"). */
    private val exampleWordEn: Map<Char, String> = mapOf(
        'b' to "ball", 'd' to "dog", 'p' to "pig", 'q' to "queen", 'm' to "moon",
        'n' to "nose", 'u' to "umbrella", 's' to "sun", 'z' to "zebra", 'a' to "apple", 'e' to "egg"
    )
    private val exampleWordCa: Map<Char, String> = mapOf(
        'b' to "bola", 'd' to "dit", 'p' to "peix", 'q' to "quatre", 'm' to "mà",
        'n' to "nas", 'u' to "ull", 's' to "sol", 'z' to "zebra", 'a' to "avió", 'e' to "elefant"
    )

    fun exampleFor(c: Char): String? = (if (L.ca) exampleWordCa else exampleWordEn)[c]

    fun poolForLevel(level: Int): List<Char> = when {
        level <= 1 -> listOf('b', 'd')
        level == 2 -> listOf('p', 'q')
        level == 3 -> listOf('b', 'd', 'p', 'q')
        level == 4 -> listOf('m', 'n', 'u')
        level == 5 -> listOf('s', 'z', 'e', 'a')
        level == 6 -> listOf('2', '5', '6', '9')
        level == 7 -> listOf('3', '7', '2', '5', '6', '9')
        else -> glyphs.keys.toList()
    }
}
