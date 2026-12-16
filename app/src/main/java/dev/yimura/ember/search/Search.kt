package dev.yimura.ember.search

import dev.yimura.ember.apps.AppEntry

/** Turns a query into ordered result rows. Pure, so it is unit-tested without a device. */
object Search {
    fun run(query: String, apps: List<AppEntry>): List<SearchResult> {
        val calculation = Calculator.evaluate(query)?.let { SearchResult.Calculation(query.trim(), it) }
        val matches = if (query.isBlank()) alphabetical(apps) else ranked(query, apps)
        return listOfNotNull(calculation) + matches.map { SearchResult.App(it) }
    }

    private fun alphabetical(apps: List<AppEntry>): List<AppEntry> =
        apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })

    private fun ranked(query: String, apps: List<AppEntry>): List<AppEntry> =
        apps.mapNotNull { app -> Matcher.score(app.label, query)?.let { app to it } }
            .sortedWith(
                compareByDescending<Pair<AppEntry, Int>> { it.second }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.first.label },
            )
            .map { it.first }
}
