package com.intolerance.tracker.domain.search

import java.text.Normalizer
import java.util.Locale

private val COMBINING_MARKS = Regex("\\p{Mn}+")

/** Lower case without accents or ligatures, so "oeuf" finds "Œuf" and "pates" finds "Pâtes". */
fun foldForSearch(text: String): String =
    Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .replace("œ", "oe")
        .replace("æ", "ae")
        .replace('’', '\'')

/** True when [query] is blank or appears in the name or the synonyms. */
fun matchesSearch(query: String, name: String, synonyms: String): Boolean {
    val folded = foldForSearch(query.trim())
    return folded.isEmpty() || folded in foldForSearch(name) || folded in foldForSearch(synonyms)
}
