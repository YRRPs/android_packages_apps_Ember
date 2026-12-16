package dev.yimura.ember.search

/**
 * Scores how well a query matches a label. Higher is better; null is no match.
 *
 * The tiers follow what a person expects from a launcher: the whole name, then
 * its start, then the start of any word in it, then any substring, and last a
 * scattered match of the query's letters in order ("ffx" finds "Firefox").
 */
object Matcher {
    const val EXACT = 100
    const val PREFIX = 80
    const val WORD_PREFIX = 60
    const val SUBSTRING = 40
    const val SUBSEQUENCE = 20

    fun score(label: String, query: String): Int? {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return 0
        val hay = label.lowercase()
        return when {
            hay == needle -> EXACT
            hay.startsWith(needle) -> PREFIX
            startsAnyWord(hay, needle) -> WORD_PREFIX
            hay.contains(needle) -> SUBSTRING
            isSubsequence(hay, needle) -> SUBSEQUENCE
            else -> null
        }
    }

    private fun startsAnyWord(hay: String, needle: String): Boolean =
        hay.split(' ', '-', '_', '.').any { it.startsWith(needle) }

    private fun isSubsequence(hay: String, needle: String): Boolean {
        var next = 0
        for (c in hay) {
            if (next < needle.length && c == needle[next]) next++
        }
        return next == needle.length
    }
}
