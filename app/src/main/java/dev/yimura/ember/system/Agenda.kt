package dev.yimura.ember.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant

data class AgendaItem(val title: String, val startMillis: Long, val endMillis: Long, val allDay: Boolean)

/** Reads the next few calendar events. Needs the READ_CALENDAR runtime permission. */
object Agenda {
    private const val LOOKAHEAD_HOURS = 48L
    private const val LIMIT = 3
    private val PROJECTION = arrayOf(
        CalendarContract.Instances.TITLE,
        CalendarContract.Instances.BEGIN,
        CalendarContract.Instances.END,
        CalendarContract.Instances.ALL_DAY,
    )

    fun isGranted(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    suspend fun next(context: Context, now: Instant = Instant.now()): List<AgendaItem> = withContext(Dispatchers.IO) {
        if (!isGranted(context)) return@withContext emptyList()
        val from = now.toEpochMilli()
        val to = now.plus(Duration.ofHours(LOOKAHEAD_HOURS)).toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().appendPath(from.toString()).appendPath(to.toString()).build()
        val rows = ArrayList<AgendaItem>()
        context.contentResolver.query(uri, PROJECTION, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { cursor ->
            while (cursor.moveToNext() && rows.size < LIMIT) {
                rows += AgendaItem(
                    title = cursor.getString(0).orEmpty().ifBlank { "(no title)" },
                    startMillis = cursor.getLong(1),
                    endMillis = cursor.getLong(2),
                    allDay = cursor.getInt(3) != 0,
                )
            }
        }
        rows
    }
}
