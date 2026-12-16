package dev.yimura.ember.ui.drawer

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Motion
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** How open the drawer is: 0 shut, 1 fully open. A drag sets it directly; a release springs it to one end. */
@Stable
class DrawerState(private val scope: CoroutineScope) {
    val progress = Animatable(0f)

    /** Whether the search field should take focus: true when opened by the search button, false by a swipe. */
    var focusOnShow by mutableStateOf(false)
        private set

    val isOpen: Boolean get() = progress.value > OPEN_THRESHOLD

    fun open(focus: Boolean) {
        focusOnShow = focus
        scope.launch { progress.animateTo(1f, Motion.settle()) }
    }

    fun close() {
        scope.launch { progress.animateTo(0f, Motion.settle()) }
    }

    internal fun dragBy(fraction: Float) {
        focusOnShow = false
        scope.launch { progress.snapTo((progress.value + fraction).coerceIn(0f, 1f)) }
    }

    internal fun release(velocityPxPerSecond: Float) {
        val open = when {
            velocityPxPerSecond < -FLING -> true
            velocityPxPerSecond > FLING -> false
            else -> progress.value > HALF
        }
        if (open) open(focus = false) else close()
    }

    private companion object {
        const val OPEN_THRESHOLD = 0.01f
        const val HALF = 0.5f
        const val FLING = 900f
    }
}

@Composable
fun rememberDrawerState(): DrawerState {
    val scope = rememberCoroutineScope()
    return remember { DrawerState(scope) }
}

/**
 * Drives the drawer from a vertical drag. A drag up opens it, following the finger;
 * a drag down while it is shut is reported to [onPullDown] instead, for the notification shade.
 */
fun Modifier.drawerSwipe(state: DrawerState, rangePx: Float, onPullDown: () -> Unit): Modifier = composed {
    var pulled by remember { mutableFloatStateOf(0f) }
    // A scrollable child (the cards) takes the drag first; what it cannot scroll any further comes here.
    val leftover = remember(state, rangePx) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                if (available.y < 0f || state.progress.value > 0f) {
                    state.dragBy(-available.y / rangePx)
                    return Offset(0f, available.y)
                }
                pulled += available.y
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pulled > PULL_DOWN_PX && state.progress.value == 0f) onPullDown() else if (state.progress.value > 0f) state.release(available.y)
                pulled = 0f
                return Velocity.Zero
            }
        }
    }
    this.nestedScroll(leftover).draggable(
        orientation = Orientation.Vertical,
        state = rememberDraggableState { delta ->
            if (state.progress.value > 0f || delta < 0f) state.dragBy(-delta / rangePx) else pulled += delta
        },
        onDragStarted = { pulled = 0f },
        onDragStopped = { velocity ->
            if (pulled > PULL_DOWN_PX && state.progress.value == 0f) onPullDown() else state.release(velocity)
        },
    )
}

private const val PULL_DOWN_PX = 120f

/**
 * The drawer's surface: a glass sheet that rises with [DrawerState.progress]. The progress is
 * read only inside the graphics layers, so a drag moves the sheet without recomposing
 * its content; only crossing the closed edge adds or removes it.
 */
@Composable
fun DrawerSurface(state: DrawerState, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val visible by remember { derivedStateOf { state.progress.value > 0f } }
    if (!visible) return
    Box(modifier.fillMaxSize().graphicsLayer { alpha = state.progress.value }) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(10.dp)
                .graphicsLayer { translationY = (1f - state.progress.value) * size.height * RISE }
                .glass(Ember.palette, RoundedCornerShape(Tokens.radiusWindow), Ember.glassAlpha(Tokens.GLASS_ALPHA_PANEL), elevation = 24.dp)
                .padding(14.dp),
        ) { content() }
    }
}

private const val RISE = 0.22f
