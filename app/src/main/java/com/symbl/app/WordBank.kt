package com.symbl.app

import kotlin.random.Random

/** Curated word content for the phonics games, in English and Catalan. */
object WordBank {

    class W(val text: String, val syllables: Int, val rhymeKey: String = "")

    // ---------- English ----------

    /** Short transparent words: first & last letter match their sound. */
    private val cvcEn = listOf(
        W("cat", 1, "at"), W("hat", 1, "at"), W("bat", 1, "at"), W("rat", 1, "at"), W("mat", 1, "at"),
        W("map", 1, "ap"), W("cap", 1, "ap"), W("tap", 1, "ap"), W("nap", 1, "ap"),
        W("van", 1, "an"), W("man", 1, "an"), W("pan", 1, "an"), W("can", 1, "an"), W("fan", 1, "an"),
        W("dog", 1, "og"), W("log", 1, "og"), W("fog", 1, "og"), W("jog", 1, "og"),
        W("top", 1, "op"), W("hop", 1, "op"), W("mop", 1, "op"), W("pop", 1, "op"),
        W("sun", 1, "un"), W("fun", 1, "un"), W("run", 1, "un"), W("bun", 1, "un"),
        W("pig", 1, "ig"), W("big", 1, "ig"), W("dig", 1, "ig"), W("wig", 1, "ig"),
        W("bug", 1, "ug"), W("rug", 1, "ug"), W("mug", 1, "ug"), W("hug", 1, "ug"),
        W("zip", 1, "ip"), W("lip", 1, "ip"), W("hip", 1, "ip"), W("tip", 1, "ip"),
        W("bed", 1, "ed"), W("red", 1, "ed"), W("fed", 1, "ed"),
        W("ten", 1, "en"), W("hen", 1, "en"), W("pen", 1, "en"), W("den", 1, "en"),
        W("net", 1, "et"), W("wet", 1, "et"), W("jet", 1, "et"), W("pet", 1, "et"),
        W("hot", 1, "ot"), W("dot", 1, "ot"), W("pot", 1, "ot"),
        W("cub", 1, "ub"), W("tub", 1, "ub"), W("rub", 1, "ub"),
        W("kid", 1, "id"), W("lid", 1, "id"), W("bad", 1, "ad"), W("sad", 1, "ad"), W("dad", 1, "ad"),
        W("gum", 1, "um"), W("hum", 1, "um"), W("yes", 1, ""), W("web", 1, ""), W("six", 1, "")
    )

    /** Words for syllable clapping, mixed lengths. */
    private val syllEn = listOf(
        W("sun", 1), W("dog", 1), W("fish", 1), W("moon", 1), W("star", 1), W("book", 1),
        W("tiger", 2), W("rainbow", 2), W("window", 2), W("pencil", 2), W("music", 2),
        W("garden", 2), W("monkey", 2), W("paper", 2), W("robot", 2), W("thunder", 2),
        W("banana", 3), W("elephant", 3), W("computer", 3), W("dinosaur", 3), W("umbrella", 3),
        W("tomato", 3), W("hospital", 3), W("kangaroo", 3), W("potato", 3), W("gorilla", 3),
        W("helicopter", 4), W("watermelon", 4), W("caterpillar", 4), W("television", 4),
        W("motorcycle", 4), W("alligator", 4), W("hippopotamus", 5)
    )

    /** Sets of easily-confused written words for the blending / word-recognition task. */
    private val blendEasyEn = listOf(
        listOf("cat", "hat", "bat", "rat"),
        listOf("map", "mad", "man", "mat"),
        listOf("big", "bag", "bug", "beg"),
        listOf("dog", "dot", "dig", "dug"),
        listOf("pin", "pan", "pen", "pun"),
        listOf("top", "tap", "tip", "pot"),
        listOf("on", "no", "an", "in"),
        listOf("was", "saw", "wax", "jaw")
    )
    private val blendHardEn = listOf(
        listOf("form", "from", "farm", "firm"),
        listOf("left", "felt", "lift", "loft"),
        listOf("angel", "angle", "ankle", "uncle"),
        listOf("quiet", "quite", "quit", "white"),
        listOf("calm", "clam", "claim", "cram"),
        listOf("trail", "trial", "trill", "tail"),
        listOf("bread", "beard", "board", "broad"),
        listOf("stop", "spot", "pots", "tops")
    )

    /** Words for the read-aloud game, roughly by difficulty tier (1..4). */
    private val readEn = listOf(
        1 to listOf("cat", "sun", "dog", "map", "red", "big", "top", "pen", "bus", "hat"),
        2 to listOf("frog", "ship", "hand", "milk", "star", "jump", "nest", "wind", "clap", "drum"),
        3 to listOf("garden", "window", "monkey", "rocket", "purple", "thunder", "basket", "dragon"),
        4 to listOf("umbrella", "computer", "elephant", "dinosaur", "hospital", "adventure", "chocolate", "butterfly")
    )

    // ---------- Catalan ----------

    private val cvcCa = listOf(
        W("gat", 1, "at"), W("plat", 1, "at"), W("prat", 1, "at"), W("blat", 1, "at"),
        W("sol", 1, "ol"), W("col", 1, "ol"), W("gol", 1, "ol"), W("vol", 1, "ol"), W("dol", 1, "ol"),
        W("foc", 1, "oc"), W("joc", 1, "oc"), W("poc", 1, "oc"), W("toc", 1, "oc"),
        W("dit", 1, "it"), W("pit", 1, "it"), W("nit", 1, "it"), W("crit", 1, "it"),
        W("nas", 1, "as"), W("pas", 1, "as"), W("cas", 1, "as"), W("gras", 1, "as"),
        W("mel", 1, "el"), W("cel", 1, "el"), W("gel", 1, "el"), W("tel", 1, "el"),
        W("set", 1, "et"), W("net", 1, "et"), W("fet", 1, "et"),
        W("pou", 1, "ou"), W("nou", 1, "ou"), W("sou", 1, "ou"), W("tou", 1, "ou"),
        W("peu", 1, "eu"), W("deu", 1, "eu"), W("neu", 1, "eu"), W("seu", 1, "eu"),
        W("mar", 1, "ar"), W("bar", 1, "ar"), W("car", 1, "ar"), W("far", 1, "ar"),
        W("got", 1, ""), W("gos", 1, ""), W("gas", 1, ""), W("dau", 1, ""), W("dos", 1, ""),
        W("mos", 1, ""), W("mal", 1, ""), W("sal", 1, ""), W("sec", 1, ""), W("ruc", 1, ""),
        W("fil", 1, ""), W("pal", 1, ""), W("tap", 1, ""), W("cap", 1, ""), W("cop", 1, ""),
        W("cub", 1, ""), W("sac", 1, ""), W("fum", 1, "")
    )

    private val syllCa = listOf(
        W("sol", 1), W("gat", 1), W("flor", 1), W("tren", 1), W("pa", 1), W("llum", 1),
        W("casa", 2), W("lluna", 2), W("taula", 2), W("porta", 2), W("poma", 2),
        W("cotxe", 2), W("mare", 2), W("pare", 2), W("llibre", 2), W("plàtan", 2),
        W("escola", 3), W("formiga", 3), W("muntanya", 3), W("finestra", 3),
        W("tomàquet", 3), W("cirera", 3), W("germana", 3), W("cadira", 3), W("taronja", 3),
        W("papallona", 4), W("bicicleta", 4), W("ordinador", 4), W("hipopòtam", 4),
        W("calculadora", 5)
    )

    private val blendEasyCa = listOf(
        listOf("gat", "got", "gos", "gas"),
        listOf("sol", "sal", "sec", "sac"),
        listOf("nit", "net", "nou", "nas"),
        listOf("pit", "pas", "peu", "pou"),
        listOf("mel", "mar", "mal", "mos"),
        listOf("dit", "dau", "dos", "deu"),
        listOf("foc", "fum", "fil", "fet"),
        listOf("cap", "cop", "cub", "cel")
    )
    private val blendHardCa = listOf(
        listOf("porta", "punta", "pinta", "pasta"),
        listOf("calma", "clama", "cama", "clima"),
        listOf("forn", "font", "fons", "fort"),
        listOf("era", "ara", "arc", "art"),
        listOf("verd", "verb", "vers", "verí"),
        listOf("blanc", "banc", "branca", "barca")
    )

    private val readCa = listOf(
        1 to listOf("gat", "sol", "pa", "mà", "nas", "peu", "foc", "nit", "mel", "dit"),
        2 to listOf("casa", "lluna", "porta", "poma", "taula", "tren", "flor", "llibre", "vent", "plou"),
        3 to listOf("escola", "finestra", "formiga", "muntanya", "taronja", "cadira", "germana", "cirera"),
        4 to listOf("papallona", "bicicleta", "ordinador", "hipopòtam", "xocolata", "aventura", "primavera", "biblioteca")
    )

    // ---------- language-aware accessors ----------

    private val cvc get() = if (L.ca) cvcCa else cvcEn
    private val syllableWords get() = if (L.ca) syllCa else syllEn

    /** Visually/phonologically confusable letters used as answer distractors. */
    private val confusable = mapOf(
        'b' to "dph", 'd' to "bqt", 'p' to "qbg", 'q' to "pgd", 'm' to "nwu", 'n' to "mur",
        'f' to "tvk", 's' to "zce", 't' to "fld", 'c' to "eog", 'v' to "wyf", 'w' to "mvx",
        'z' to "snx", 'h' to "bkn", 'j' to "gyi", 'r' to "nmk", 'l' to "tij", 'g' to "qpj",
        'k' to "hxt", 'y' to "jvg", 'x' to "zks"
    )

    fun letterOptions(correct: Char, n: Int = 4): List<Char> {
        val out = LinkedHashSet<Char>()
        out.add(correct)
        val conf = confusable[correct] ?: ""
        for (c in conf) { if (out.size < n) out.add(c) }
        while (out.size < n) {
            val c = ('a' + Random.nextInt(26))
            out.add(c)
        }
        return out.toMutableList().also { it.shuffle() }
    }

    fun randomCvc(exclude: Set<String>): W {
        val pool = cvc.filter { it.text !in exclude }
        return (if (pool.isEmpty()) cvc else pool).random()
    }

    fun randomSyllable(exclude: Set<String>, maxSyll: Int): W {
        val pool = syllableWords.filter { it.text !in exclude && it.syllables <= maxSyll }
        return (if (pool.isEmpty()) syllableWords.filter { it.syllables <= maxSyll } else pool).random()
    }

    fun rhymeTrial(exclude: Set<String>): Triple<W, W, List<W>>? {
        val groups = cvc.filter { it.rhymeKey.isNotEmpty() }.groupBy { it.rhymeKey }
            .filterValues { it.size >= 2 }
        if (groups.isEmpty()) return null
        val key = groups.keys.random()
        val fam = groups[key]!!.shuffled()
        val target = fam[0]
        val match = fam[1]
        val others = cvc.filter { it.rhymeKey != key && it.rhymeKey.isNotEmpty() }.shuffled().take(2)
        return Triple(target, match, others)
    }

    fun blendTrial(hardMode: Boolean): Pair<String, List<String>> {
        val set = (if (hardMode) (if (L.ca) blendHardCa else blendHardEn)
                   else (if (L.ca) blendEasyCa else blendEasyEn)).random()
        val target = set.random()
        return target to set.shuffled()
    }

    /** Read-aloud word for the Echo game; tier 1..4. */
    fun readWord(tier: Int, exclude: Set<String>): String {
        val bank = if (L.ca) readCa else readEn
        val list = bank.first { it.first == tier.coerceIn(1, 4) }.second
        val pool = list.filter { it !in exclude }
        return (pool.ifEmpty { list }).random()
    }
}
