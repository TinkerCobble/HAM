package com.tinkercobble.ham.data

import android.content.Intent
import java.net.URI
import java.time.LocalDate

internal object CinderFileReference {
    const val ACTION_DRAFT = "com.tinkercobble.ham.REVIEW_CINDERFILE_EVENT"
    const val ACTION_SCHEDULE = "com.tinkercobble.ham.REVIEW_CINDERFILE_SCHEDULE"
    const val ACTION_OPEN = "com.tinkercobble.schoolpapers.OPEN_PAPER_REFERENCE"
    private val reference = Regex("""cinderfile://paper/[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}""")
    private const val label = "CinderFile paper: "

    fun read(notes: String): URI? = notes.lineSequence()
        .map(String::trim)
        .filter { it.startsWith(label) }
        .map { it.removePrefix(label) }
        .firstOrNull(reference::matches)?.let(::URI)

    fun draft(intent: Intent): IcsImportDraft? {
        if (intent.action != ACTION_DRAFT) return null
        return draft(intent.getStringExtra("title"), intent.getStringExtra("date"),
            intent.getStringExtra("last_date"), intent.getStringExtra("reference"))
    }

    fun schedule(intent: Intent): List<IcsImportDraft>? {
        if (intent.action != ACTION_SCHEDULE) return null
        val titles = intent.getStringArrayListExtra("titles") ?: return null
        val dates = intent.getStringArrayListExtra("dates") ?: return null
        val last = intent.getStringArrayListExtra("last_dates") ?: return null
        val link = intent.getStringExtra("reference") ?: return null
        if (titles.size !in 1..50 || titles.size != dates.size || titles.size != last.size) return null
        return titles.indices.map { index -> draft(titles[index], dates[index], last[index], link) ?: return null }
            .distinctBy { Triple(it.title.lowercase(java.util.Locale.ROOT), it.date, it.endExclusive) }
    }

    fun draft(title: String?, date: String?, end: String?, link: String?): IcsImportDraft? = runCatching {
        val name = requireNotNull(title).trim()
        require(name.isNotEmpty() && name.length <= 160 && name.none(Char::isISOControl))
        require(link != null && reference.matches(link))
        val start = LocalDate.parse(date)
        val last = LocalDate.parse(end)
        require(!last.isBefore(start))
        IcsImportDraft(start, name, true, "", "", "$label$link", "", endExclusive = last.plusDays(1))
    }.getOrNull()
}
