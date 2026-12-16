package dev.yimura.ember.apps

/**
 * One launchable activity, as the search panel and the dock see it.
 *
 * [key] is unique per activity and per profile, so a work-profile copy of an
 * app is its own entry. The icon and the launch intent stay in
 * [AppRepository]; this type holds only plain data so the search code is
 * testable on a JVM.
 */
data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    /** Bumps when the icons are redrawn, so an unchanged app still triggers a recomposition. */
    val iconVersion: Int = 0,
)
