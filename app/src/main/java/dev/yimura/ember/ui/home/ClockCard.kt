package dev.yimura.ember.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.yimura.ember.ui.theme.Ember
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")
private const val DATE_PATTERN = "EEEE d MMMM"

/** The big time over the date, in the display face and the mono face. */
@Composable
fun ClockCard(modifier: Modifier = Modifier) {
    val now by rememberMinute()
    Column(modifier = modifier.padding(horizontal = 28.dp)) {
        BasicText(now.format(TimeFormat), style = Ember.type.clock)
        BasicText(now.format(DateTimeFormatter.ofPattern(DATE_PATTERN, Locale.getDefault())).lowercase(), style = Ember.type.date)
    }
}

/** The current time, refreshed on the minute so the clock never ticks mid-minute. */
@Composable
internal fun rememberMinute(): State<LocalDateTime> = produceState(LocalDateTime.now()) {
    while (true) {
        value = LocalDateTime.now()
        val secondsLeft = 60 - value.second
        delay(secondsLeft * 1000L)
    }
}
