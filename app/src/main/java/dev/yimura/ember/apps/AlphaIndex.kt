package dev.yimura.ember.apps

/**
 * The letter scrubber's data: which letter each app falls under and where each
 * letter's first app sits in the sorted list. Anything that does not start with
 * A–Z (digits, symbols, other scripts) files under [OTHER].
 */
object AlphaIndex {
    const val OTHER = '#'

    fun letterFor(label: String): Char {
        val first = label.trim().firstOrNull()?.uppercaseChar() ?: return OTHER
        return if (first in 'A'..'Z') first else OTHER
    }

    /** One entry per letter that has at least one app, in list order, with the first index of that letter. */
    fun sections(labels: List<String>): List<Pair<Char, Int>> {
        val result = ArrayList<Pair<Char, Int>>()
        labels.forEachIndexed { index, label ->
            val letter = letterFor(label)
            if (result.lastOrNull()?.first != letter) result += letter to index
        }
        return result
    }

    /** The index to scroll to for [letter]: its own section, else the next letter that exists, else the end. */
    fun targetFor(letter: Char, sections: List<Pair<Char, Int>>, lastIndex: Int): Int {
        val exact = sections.firstOrNull { it.first == letter }
        if (exact != null) return exact.second
        val next = sections.firstOrNull { it.first > letter && it.first != OTHER }
        return next?.second ?: lastIndex
    }
}
