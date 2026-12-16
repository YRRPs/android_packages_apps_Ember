package dev.yimura.ember.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yimura.ember.widgets.WidgetsPage

/** The number of swipeable home pages: the cards, and the widgets. */
const val HOME_PAGE_COUNT = 2

/** The home pager: page 0 holds the clock and the shell-style cards, page 1 the Android widgets. */
@Composable
fun HomePages(model: HomeModel, pager: PagerState, onAddWidget: () -> Unit, modifier: Modifier = Modifier) {
    HorizontalPager(state = pager, modifier = modifier.fillMaxSize(), pageSpacing = 12.dp) { page ->
        when (page) {
            0 -> CardsPage(model)
            else -> WidgetsPage(model.widgets, onAddWidget, Modifier.fillMaxSize().padding(horizontal = 16.dp))
        }
    }
}

/**
 * The clock over the cards. The column scrolls only when it overflows, so on a tall
 * screen an upward swipe on it still reaches the drawer gesture beneath.
 */
@Composable
private fun CardsPage(model: HomeModel) {
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll, enabled = scroll.maxValue > 0).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ClockCard(Modifier.padding(top = 8.dp, bottom = 4.dp))
        MediaCard(model.media)
        CalendarCard(model.calendarGranted, model.requestCalendar)
        BatteryCard(model.battery, Modifier.fillMaxWidth())
        TogglesCard(model.toggles)
    }
}
