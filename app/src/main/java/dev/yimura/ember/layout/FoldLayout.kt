package dev.yimura.ember.layout

/** A hinge reported by the window manager, in dp from the window's top-left. */
data class Hinge(
    val orientation: Orientation,
    /** True when the hinge splits the display into two regions that should not share content. */
    val separating: Boolean,
    /** True when the device is half-opened, not flat. */
    val halfOpened: Boolean,
    /** Where the hinge starts and ends along the axis it splits. */
    val startDp: Float,
    val endDp: Float,
) {
    enum class Orientation { Vertical, Horizontal }
}

/** What the home screen arranges itself as. */
sealed interface HomeLayout {
    /** Cover screen or any narrow window: one column, dock at the bottom. */
    data object Compact : HomeLayout

    /** Inner screen: home on one side, the persistent search panel on the other. */
    data class TwoPane(val splitDp: Float, val gapDp: Float) : HomeLayout

    /** Laptop-style half fold: clock above the hinge, dock and search below it. */
    data class Tabletop(val hingeTopDp: Float, val hingeBottomDp: Float) : HomeLayout
}

object FoldLayout {
    /** Width from which a window counts as expanded: the Material "medium" breakpoint. */
    const val EXPANDED_MIN_WIDTH_DP = 600f

    /** Fraction of a flat inner screen given to the home pane. */
    const val HOME_PANE_FRACTION = 0.46f

    fun choose(widthDp: Float, hinge: Hinge?): HomeLayout {
        if (hinge != null && hinge.separating && hinge.halfOpened && hinge.orientation == Hinge.Orientation.Horizontal) {
            return HomeLayout.Tabletop(hinge.startDp, hinge.endDp)
        }
        if (widthDp < EXPANDED_MIN_WIDTH_DP) return HomeLayout.Compact
        if (hinge != null && hinge.separating && hinge.orientation == Hinge.Orientation.Vertical) {
            return HomeLayout.TwoPane(splitDp = hinge.startDp, gapDp = hinge.endDp - hinge.startDp)
        }
        return HomeLayout.TwoPane(splitDp = widthDp * HOME_PANE_FRACTION, gapDp = 0f)
    }
}
