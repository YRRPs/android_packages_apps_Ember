package dev.yimura.ember.layout

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

/** The hinge in the current window, or null on a flat window or a device without one. */
@Composable
fun rememberHinge(activity: Activity): Hinge? {
    val density = LocalDensity.current.density
    val flow = remember(activity) { WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity) }
    val info by flow.collectAsState(initial = null)
    return info?.let { toHinge(it, density) }
}

private fun toHinge(info: WindowLayoutInfo, density: Float): Hinge? {
    val fold = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull() ?: return null
    val bounds = fold.bounds
    val vertical = fold.orientation == FoldingFeature.Orientation.VERTICAL
    return Hinge(
        orientation = if (vertical) Hinge.Orientation.Vertical else Hinge.Orientation.Horizontal,
        separating = fold.isSeparating,
        halfOpened = fold.state == FoldingFeature.State.HALF_OPENED,
        startDp = (if (vertical) bounds.left else bounds.top) / density,
        endDp = (if (vertical) bounds.right else bounds.bottom) / density,
    )
}
