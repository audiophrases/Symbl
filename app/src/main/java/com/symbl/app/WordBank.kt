package com.symbl.app

import kotlin.random.Random

/** Curated word content for the phonics game. */
object WordBank {

    class W(val text: String, val syllables: Int, val rhymeKey: String = "")

    /** Short transparent words: first & last letter match their sound. */
    val cvc = listOf(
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
    val syllableWords = listOf(
        W("sun", 1), W("dog", 1), W("fish", 1), W("moon", 1), W("star", 1), W("book", 1),
        W("tiger", 2), W("rainbow", 2), W("window", 2), W("pencil", 2), W("music", 2),
        W("garden", 2), W("monkey", 2), W("paper", 2), W("robot", 2), W("thunder", 2),
        W("banana", 3), W("elephant", 3), W("computer", 3), W("dinosaur", 3), W("umbrella", 3),
        W("tomato", 3), W("hospital", 3), W("kangaroo", 3), W("potato", 3), W("gorilla", 3),
        W("helicopter", 4), W("watermelon", 4), W("caterpillar", 4), W("television", 4),
        W("motorcycle", 4), W("alligator", 4), W("hippopotamus", 5)
    )

    /** Sets of easily-confused written words for the blending / word-recognition task. */
    val blendSets: List<List<String>> = listOf(
        listOf("cat", "hat", "bat", "rat"),
        listOf("map", "mad", "man", "mat"),
        listOf("big", "bag", "bug", "beg"),
        listOf("dog", "dot", "dig", "dug"),
        listOf("pin", "pan", "pen", "pun"),
        listOf("top", "tap", "tip", "pot"),
        listOf("on", "no", "an", "in"),
        listOf("was", "saw", "wax", "jaw"),
        listOf("form", "from", "farm", "firm"),
        listOf("left", "felt", "lift", "loft"),
        listOf("angel", "angle", "ankle", "uncle"),
        listOf("quiet", "quite", "quit", "white"),
        listOf("calm", "clam", "claim", "cram"),
        listOf("trail", "trial", "trill", "tail"),
        listOf("bread", "beard", "board", "broad"),
        listOf("stop", "spot", "pots", "tops")
    )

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
        val easy = blendSets.subList(0, 8)
        val hard = blendSets.subList(8, blendSets.size)
        val set = (if (hardMode) hard else easy).random()
        val target = set.random()
        return target to set.shuffled()
    }
}
