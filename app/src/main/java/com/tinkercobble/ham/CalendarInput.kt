package com.tinkercobble.ham

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import com.tinkercobble.ham.data.CalendarLinks
import com.tinkercobble.ham.data.IcsImportDraft
import com.tinkercobble.ham.data.IcsSingleEventImport
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

internal data class CalendarInput(
    val drafts: List<IcsImportDraft> = emptyList(),
    val subscription: String? = null,
    val id: UUID = UUID.randomUUID()
) {
    val editable get() = drafts.singleOrNull()?.takeIf { it.repeat == null }

    companion object {
        private val calendarTypes = setOf("text/calendar", "application/ics", "application/icalendar")

        fun accepts(intent: Intent) = when (intent.action) {
            Intent.ACTION_INSERT, Intent.ACTION_VIEW -> true
            Intent.ACTION_SEND -> intent.type == "text/plain" || intent.type in calendarTypes
            else -> false
        }

        fun link(text: String): CalendarInput {
            val uri = CalendarLinks.extract(text)
            val feed = CalendarLinks.feed(uri)
            return if (feed != null) CalendarInput(subscription = feed)
                else CalendarInput(listOf(CalendarLinks.parse(uri)))
        }

        fun read(context: Context, intent: Intent): CalendarInput {
            if (intent.action == Intent.ACTION_INSERT) {
                require(intent.data == null || intent.data == Events.CONTENT_URI)
                require(!intent.hasExtra(Events.RRULE) && !intent.hasExtra(Events.RDATE))
                fun text(key: String) = intent.getStringExtra(key).orEmpty()
                fun moment(key: String): Instant {
                    val value = intent.getLongExtra(key, Long.MIN_VALUE)
                    require(value != Long.MIN_VALUE)
                    return Instant.ofEpochMilli(value)
                }
                val start = moment(CalendarContract.EXTRA_EVENT_BEGIN_TIME)
                val title = text(Events.TITLE)
                val notes = text(Events.DESCRIPTION)
                val location = text(Events.EVENT_LOCATION)
                val hasEnd = intent.hasExtra(CalendarContract.EXTRA_EVENT_END_TIME)
                val draft = if (intent.getBooleanExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, false)) {
                    val day = start.atZone(ZoneOffset.UTC).toLocalDate()
                    val end = if (hasEnd) moment(CalendarContract.EXTRA_EVENT_END_TIME)
                        .atZone(ZoneOffset.UTC).toLocalDate() else day.plusDays(1)
                    CalendarLinks.days(day, end, title, notes, location)
                } else CalendarLinks.timed(start, moment(CalendarContract.EXTRA_EVENT_END_TIME), title, notes, location)
                return CalendarInput(listOf(draft))
            }
            if (intent.type in calendarTypes) {
                @Suppress("DEPRECATION")
                val uri = if (intent.action == Intent.ACTION_VIEW) intent.data
                    else intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                        ?: intent.clipData?.getItemAt(0)?.uri
                require(uri != null && uri.scheme == "content" && !uri.authority.isNullOrBlank())
                require(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
                val provider = context.packageManager.resolveContentProvider(requireNotNull(uri.authority), 0)
                require(provider?.applicationInfo?.uid != android.os.Process.myUid())
                val bytes = requireNotNull(context.contentResolver.openInputStream(uri))
                    .use(IcsSingleEventImport::readLimited)
                return CalendarInput(IcsSingleEventImport.previewAll(bytes))
            }
            val text = if (intent.action == Intent.ACTION_VIEW) intent.dataString
                else intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            return link(requireNotNull(text))
        }
    }
}
