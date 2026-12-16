package dev.yimura.ember.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.pressable

/**
 * The drawer's one input. It sits at the bottom, where a thumb reaches and where
 * the keyboard opens, and shows an `esc` chip while it holds text.
 */
@Composable
fun SearchField(
    query: String,
    onChange: (String) -> Unit,
    focusOnShow: Boolean,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = Ember.palette
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusOnShow) { if (focusOnShow) focus.requestFocus() }
    val shape = RoundedCornerShape(Tokens.radiusRow)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surface07)
            .border(1.dp, palette.hairline, shape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicText("/", style = Ember.type.field.copy(color = palette.accent))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) BasicText("Search apps, settings, or 12*4", style = Ember.type.field.copy(color = palette.text3))
            BasicTextField(
                value = query,
                onValueChange = onChange,
                singleLine = true,
                textStyle = Ember.type.field,
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { onSubmit() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        if (query.isNotEmpty()) KeyChip("esc", onClick = { onChange("") })
    }
}

/** A small key-cap label, like the shell's `esc` and `↵` chips. */
@Composable
fun KeyChip(label: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(Tokens.radiusKbd)
    val base = modifier.clip(shape).background(palette.surface10).border(1.dp, palette.hairline, shape)
    BasicText(
        label,
        style = Ember.type.caption.copy(color = palette.text2),
        modifier = (if (onClick != null) base.pressable(onClick) else base).padding(horizontal = 7.dp, vertical = 3.dp),
    )
}
