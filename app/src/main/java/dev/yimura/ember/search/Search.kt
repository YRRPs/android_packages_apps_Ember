package dev.yimura.ember.search

import dev.yimura.ember.apps.AppEntry

/** Turns a query into ordered result rows. Pure, so it is unit-tested without a device. */
object Search {
    /** The chips above the results: which kinds of row to show. */
    enum class Provider(val label: String) {
        All("all"),
        Apps("apps"),
        Settings("settings"),
    }

    fun run(query: String, apps: List<AppEntry>, provider: Provider = Provider.All): List<SearchResult> {
        val typed = query.isNotBlank()
        val calculation = Calculator.evaluate(query)?.takeIf { provider == Provider.All }
            ?.let { SearchResult.Calculation(query.trim(), it) }
        val appRows = if (provider == Provider.Settings) emptyList() else appRows(query, apps)
        val web = SearchResult.Web(query.trim()).takeIf { typed && provider == Provider.All }
        return listOfNotNull(calculation) + appRows + settingRows(query, provider) + listOfNotNull(web)
    }

    private fun appRows(query: String, apps: List<AppEntry>): List<SearchResult> =
        (if (query.isBlank()) alphabetical(apps) else ranked(query, apps)).map { SearchResult.App(it) }

    /** Settings pages show under All only once something is typed, so they never bury the app list. */
    private fun settingRows(query: String, provider: Provider): List<SearchResult> {
        val wanted = provider == Provider.Settings || (provider == Provider.All && query.isNotBlank())
        if (!wanted) return emptyList()
        return SettingEntries.matching(query).map { SearchResult.Setting(it) }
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
