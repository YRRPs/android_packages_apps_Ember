package dev.yimura.ember.system

import android.app.Activity

/** One display mode: a resolution and the rate it refreshes at. */
data class DisplayModeInfo(val id: Int, val width: Int, val height: Int, val refreshRate: Float)

/**
 * Chooses the display mode that keeps the screen as smooth as it can go. Pure, so the
 * choice is unit-tested; [RefreshRate.apply] feeds it the real modes.
 */
object ModeChoice {
    /**
     * The fastest mode at the current resolution, or null when [current] already is
     * one. Never changes the resolution: a fold switches displays, not the user's size.
     */
    fun fastest(modes: List<DisplayModeInfo>, current: DisplayModeInfo): Int? {
        val sameSize = modes.filter { it.width == current.width && it.height == current.height }
        val best = sameSize.maxByOrNull { it.refreshRate } ?: return null
        return best.id.takeIf { best.refreshRate > current.refreshRate }
    }
}

/** Asks the window for the display's fastest refresh rate while Ember is on screen. */
object RefreshRate {
    /**
     * Prefers the 120 Hz mode when [smooth] is on, and clears the preference when it is
     * off so the system's adaptive rate takes over. Also keeps the rate high while a finger
     * is down, which is what stops a drag from dropping to 60 Hz mid-gesture.
     */
    fun apply(activity: Activity, smooth: Boolean) {
        val window = activity.window
        window.setFrameRateBoostOnTouchEnabled(true)
        val attributes = window.attributes
        val target = if (smooth) preferredModeId(activity) else 0
        if (attributes.preferredDisplayModeId == target) return
        attributes.preferredDisplayModeId = target
        window.attributes = attributes
    }

    private fun preferredModeId(activity: Activity): Int {
        val display = activity.display ?: return 0
        val modes = display.supportedModes.map { DisplayModeInfo(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate) }
        val active = display.mode.let { DisplayModeInfo(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate) }
        return ModeChoice.fastest(modes, active) ?: active.id
    }
}
