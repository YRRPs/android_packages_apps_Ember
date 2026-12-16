package dev.yimura.ember.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.yimura.ember.settings.Accents
import dev.yimura.ember.settings.EmberSettings
import dev.yimura.ember.settings.IconStyle
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.ui.theme.pressable
import dev.yimura.ember.widgets.PageChip

/** What the settings screen reads and can change. */
class SettingsModel(
    val settings: EmberSettings,
    val change: ((EmberSettings) -> EmberSettings) -> Unit,
    val notificationAccess: Boolean,
    val openNotificationAccess: () -> Unit,
    val calendarGranted: Boolean,
    val requestCalendar: () -> Unit,
    val blurSupported: Boolean,
    val exportState: () -> Unit,
    val importState: () -> Unit,
)

/** Ember's own settings, as a glass sheet over the home screen. */
@Composable
fun SettingsScreen(model: SettingsModel, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(Tokens.radiusWindow)
    Column(
        modifier.glass(Ember.palette, shape, alpha = Tokens.GLASS_ALPHA_SHEET, elevation = 24.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("EMBER SETTINGS", style = Ember.type.section, modifier = Modifier.weight(1f))
            PageChip("close", lit = false, onClick = onClose)
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            AccentRow(model)
            ChoiceRow("Icons", listOf("tile" to IconStyle.Tile, "themed" to IconStyle.Themed), model.settings.iconStyle) { choice ->
                model.change { it.copy(iconStyle = choice) }
            }
            ChoiceRow("Drawer columns", EmberSettings.COLUMN_CHOICES.map { (if (it == 0) "auto" else "$it") to it }, model.settings.columns) { choice ->
                model.change { it.copy(columns = choice) }
            }
            BlurRow(model)
            ChoiceRow("Refresh rate", listOf("max (120 Hz)" to true, "system" to false), model.settings.smooth) { choice ->
                model.change { it.copy(smooth = choice) }
            }
            PermissionRow("Notification dots and media card", model.notificationAccess, "grant", model.openNotificationAccess)
            PermissionRow("Calendar events", model.calendarGranted, "grant", model.requestCalendar)
            BackupRow(model)
        }
    }
}

@Composable
private fun Setting(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(title, style = Ember.type.label)
        content()
    }
}

@Composable
private fun AccentRow(model: SettingsModel) {
    val palette = Ember.palette
    Setting("Accent") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Accents.choices.forEach { argb ->
                val chosen = argb == model.settings.accent
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(2.dp, if (chosen) palette.text else Color.Transparent, CircleShape)
                        .pressable({ model.change { it.copy(accent = argb) } }),
                )
            }
        }
    }
}

@Composable
private fun <T> ChoiceRow(title: String, choices: List<Pair<String, T>>, current: T, onPick: (T) -> Unit) {
    Setting(title) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { (label, value) -> PageChip(label, lit = value == current) { onPick(value) } }
        }
    }
}

@Composable
private fun BlurRow(model: SettingsModel) {
    val on = model.settings.blur
    Setting("Blur behind panels") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PageChip("on", lit = on) { model.change { it.copy(blur = true) } }
            PageChip("off", lit = !on) { model.change { it.copy(blur = false) } }
            if (!model.blurSupported) {
                BasicText("Not enabled on this device", style = Ember.type.caption)
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, action: String, onClick: () -> Unit) {
    Setting(title) {
        if (granted) {
            BasicText("granted", style = Ember.type.caption.copy(color = Ember.palette.success))
        } else {
            PageChip(action, lit = false, onClick = onClick)
        }
    }
}

/** Export and import of settings, favorites and pins; the one thing that outlives an uninstall. */
@Composable
private fun BackupRow(model: SettingsModel) {
    Setting("Backup") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PageChip("export", lit = false, onClick = model.exportState)
            PageChip("import", lit = false, onClick = model.importState)
        }
        BasicText("Saves settings, favorites and dock pins to a file you keep. Uninstalling Ember deletes its data; import restores it.", style = Ember.type.caption)
    }
}
