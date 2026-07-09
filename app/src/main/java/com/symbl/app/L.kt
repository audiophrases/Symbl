package com.symbl.app

/**
 * Tiny bilingual layer. Every user-facing string passes through [t] with its
 * English and Catalan forms side by side, so translations stay in context.
 */
object L {
    val ca: Boolean get() = Store.lang == "ca"

    fun t(en: String, cat: String): String = if (ca) cat else en
}
