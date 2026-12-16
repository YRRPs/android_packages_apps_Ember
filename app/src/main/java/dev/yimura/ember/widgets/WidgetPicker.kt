package dev.yimura.ember.widgets

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.yimura.ember.ui.theme.Ember
import dev.yimura.ember.ui.theme.Tokens
import dev.yimura.ember.ui.theme.glass
import dev.yimura.ember.ui.theme.pressable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PREVIEW_PX = 360

/** A sheet listing every widget on the device, with its preview and grid size. */
@Composable
fun WidgetPicker(
    providers: List<AppWidgetProviderInfo>,
    onPick: (AppWidgetProviderInfo) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = Ember.palette
    val shape = RoundedCornerShape(Tokens.radiusWindow)
    Column(
        modifier.glass(palette, shape, alpha = Tokens.GLASS_ALPHA_SHEET, elevation = 24.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicText("ADD A WIDGET", style = Ember.type.section, modifier = Modifier.weight(1f))
            PageChip("close", lit = false, onClick = onClose)
        }
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(providers, key = { it.provider.flattenToString() }) { provider -> PickerRow(provider) { onPick(provider) } }
        }
    }
}

@Composable
private fun PickerRow(provider: AppWidgetProviderInfo, onClick: () -> Unit) {
    val context = LocalContext.current
    val palette = Ember.palette
    val preview by produceState<ImageBitmap?>(null, provider) { value = loadPreview(context, provider) }
    val label = remember(provider) { provider.loadLabel(context.packageManager) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Tokens.radiusRow)).background(palette.surface07).pressable(onClick).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(96.dp).clip(RoundedCornerShape(Tokens.radiusTile)).background(palette.surface10), contentAlignment = Alignment.Center) {
            preview?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(label, style = Ember.type.label, maxLines = 2)
            BasicText("${provider.targetCellWidth} × ${provider.targetCellHeight}", style = Ember.type.caption)
        }
    }
}

private suspend fun loadPreview(context: Context, provider: AppWidgetProviderInfo): ImageBitmap? = withContext(Dispatchers.IO) {
    val drawable = provider.loadPreviewImage(context, 0) ?: provider.loadIcon(context, 0) ?: return@withContext null
    val ratio = drawable.intrinsicHeight.coerceAtLeast(1).toFloat() / drawable.intrinsicWidth.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(PREVIEW_PX, (PREVIEW_PX * ratio).toInt().coerceIn(1, PREVIEW_PX * 2), Bitmap.Config.ARGB_8888)
    drawable.setBounds(0, 0, bitmap.width, bitmap.height)
    drawable.draw(Canvas(bitmap))
    bitmap.asImageBitmap()
}
