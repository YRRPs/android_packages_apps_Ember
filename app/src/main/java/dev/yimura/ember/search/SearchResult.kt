package dev.yimura.ember.search

import dev.yimura.ember.apps.AppEntry

/** One row in the search panel. */
sealed interface SearchResult {
    val key: String

    data class App(val entry: AppEntry) : SearchResult {
        override val key: String get() = entry.key
    }

    data class Calculation(val expression: String, val value: String) : SearchResult {
        override val key: String get() = "calc"
    }
}
