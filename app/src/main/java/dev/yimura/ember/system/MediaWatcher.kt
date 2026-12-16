package dev.yimura.ember.system

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class MediaInfo(
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val playing: Boolean,
    val appLabel: String,
)

/**
 * What is playing now, from Android's active media sessions. Reading them needs
 * notification access (the same grant as the app badges); without it the flow
 * stays null and the media card does not show.
 */
class MediaWatcher(private val context: Context) {
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val listener = ComponentName(context, EmberNotificationListener::class.java)

    private val _now = MutableStateFlow<MediaInfo?>(null)
    val now: StateFlow<MediaInfo?> = _now

    private var controller: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }

    fun start() {
        if (!NotificationBadges.isGranted(context)) return
        manager.addOnActiveSessionsChangedListener(sessionsListener, listener)
        follow(manager.getActiveSessions(listener))
    }

    fun stop() {
        controller?.unregisterCallback(callback)
        controller = null
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
    }

    fun togglePlay() {
        val current = controller ?: return
        val controls = current.transportControls
        if (current.playbackState?.state == PlaybackState.STATE_PLAYING) controls.pause() else controls.play()
    }

    fun next() = controller?.transportControls?.skipToNext()

    fun previous() = controller?.transportControls?.skipToPrevious()

    private fun follow(sessions: List<MediaController>) {
        controller?.unregisterCallback(callback)
        // A playing session wins over a paused one; otherwise the most recent.
        controller = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
        controller?.registerCallback(callback)
        publish()
    }

    private fun publish() {
        val current = controller
        val meta = current?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
        if (current == null || title == null) {
            _now.value = null
            return
        }
        _now.value = MediaInfo(
            title = title,
            artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART),
            playing = current.playbackState?.state == PlaybackState.STATE_PLAYING,
            appLabel = appLabel(current.packageName),
        )
    }

    private fun appLabel(packageName: String): String =
        runCatching { context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(packageName, 0)).toString() }
            .getOrDefault(packageName)
}

/** A [MediaWatcher] registered while the composition is on screen. */
@Composable
fun rememberMediaWatcher(): MediaWatcher {
    val context = LocalContext.current
    val watcher = remember(context) { MediaWatcher(context) }
    DisposableEffect(watcher) {
        watcher.start()
        onDispose { watcher.stop() }
    }
    return watcher
}
