package com.tinkercobble.ham.data

import android.content.Intent
import java.net.URI
import java.time.LocalDate

internal object CinderFileReference {
    const val ACTION_DRAFT = "com.tinkercobble.ham.REVIEW_CINDERFILE_EVENT"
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
