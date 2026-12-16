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

    data class Setting(val entry: SettingEntry) : SearchResult {
        override val key: String get() = "setting:${entry.action}"
    }

    data class Web(val query: String) : SearchResult {
        override val key: String get() = "web"
    }
}
