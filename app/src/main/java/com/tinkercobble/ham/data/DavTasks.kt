package com.tinkercobble.ham.data

import com.tinkercobble.ham.data.DavConnection.direct
import com.tinkercobble.ham.data.DavConnection.goodProperties
import net.fortuna.ical4j.data.CalendarBuilder
import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.Property
import net.fortuna.ical4j.model.PropertyContainer
import net.fortuna.ical4j.model.component.CalendarComponent
import net.fortuna.ical4j.model.component.VToDo
import net.fortuna.ical4j.model.property.Completed
import net.fortuna.ical4j.model.property.Description
import net.fortuna.ical4j.model.property.DtStamp
import net.fortuna.ical4j.model.property.LastModified
import net.fortuna.ical4j.model.property.PercentComplete
import net.fortuna.ical4j.model.property.Status
import net.fortuna.ical4j.model.property.Summary
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit

data class DavTask(val uid: String, val title: String, val notes: String, val completed: Boolean,
    val editable: Boolean)

object DavTaskPayload {
    private val timestamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
    private fun Calendar.tasks() = getComponents<CalendarComponent>().filterIsInstance<VToDo>()
    private fun VToDo.value(name: String) = getProperty<Property>(name).orElse(null)?.value

    private fun parse(bytes: ByteArray): Calendar {
        require(bytes.size in 1..512 * 1024)
        return CalendarBuilder().build(bytes.inputStream())
    }

    fun read(bytes: ByteArray): DavTask {
        val tasks = parse(bytes).tasks()
        val item = tasks.firstOrNull { it.value("RECURRENCE-ID") == null } ?: tasks.first()
        val status = item.value("STATUS")
        return DavTask(item.value("UID")?.takeIf { it.isNotBlank() } ?: error("Task lacks an identifier"),
            item.value("SUMMARY").orEmpty().ifBlank { "Untitled task" },
            item.value("DESCRIPTION").orEmpty(), status == "COMPLETED",
            tasks.size == 1 && status != "CANCELLED" &&
                listOf("RECURRENCE-ID", "RRULE", "RDATE", "EXDATE").none { item.value(it) != null })
    }

    private fun String.escape() = replace("\\", "\\\\").replace("\r\n", "\n")
        .replace("\r", "\n").replace("\n", "\\n").replace(";", "\\;").replace(",", "\\,")

    fun create(id: UUID, title: String, notes: String, now: Instant): ByteArray {
        require(title.isNotBlank() && title.length <= 200 && notes.length <= 2000)
        return (listOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//TinkerCobble//CinderDiem Tasks//EN",
            "BEGIN:VTODO", "UID:$id", "DTSTAMP:${timestamp.format(now)}", "SUMMARY:${title.escape()}",
            "DESCRIPTION:${notes.escape()}", "STATUS:NEEDS-ACTION", "END:VTODO", "END:VCALENDAR")
            .joinToString("\r\n", transform = IcsContentLines::fold) + "\r\n").toByteArray()
    }

    fun update(bytes: ByteArray, expected: DavTask, title: String, notes: String, completed: Boolean,
        now: Instant): ByteArray {
        check(expected.editable && read(bytes) == expected)
        val calendar = parse(bytes)
        val task = calendar.tasks().single()
        if (title != expected.title) {
            require(title.isNotBlank() && title.length <= 200)
            task.replace<PropertyContainer>(Summary(title))
        }
        if (notes != expected.notes) {
            require(notes.length <= 2000)
            if (notes.isBlank()) task.removeAll<PropertyContainer>("DESCRIPTION")
            else task.replace<PropertyContainer>(Description(notes))
        }
        if (completed != expected.completed) {
            task.replace<PropertyContainer>(Status(if (completed) "COMPLETED" else "NEEDS-ACTION"))
            task.replace<PropertyContainer>(PercentComplete(if (completed) 100 else 0))
            if (completed) task.replace<PropertyContainer>(Completed(now))
            else task.removeAll<PropertyContainer>("COMPLETED")
        }
        task.replace<PropertyContainer>(DtStamp(now))
        task.replace<PropertyContainer>(LastModified(now))
        return calendar.toString().toByteArray(Charsets.UTF_8)
    }
}

object DavTasks {
    data class Item(val task: DavTask, val url: String, val etag: String?, val payload: ByteArray)
    data class Snapshot(val items: List<Item>, val unreadable: Int)
    private const val DAV = "DAV:"
    private const val CALDAV = "urn:ietf:params:xml:ns:caldav"
    private val client = OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(15, TimeUnit.SECONDS).build()
    private val xml = "application/xml; charset=utf-8".toMediaType()

    fun lists(account: DavAccount, http: OkHttpClient = client) = DavConnection.listAccount(account, http, tasks = true)

    private fun sameChild(account: DavAccount, parent: HttpUrl, url: HttpUrl) =
        DavConnection.permittedRedirect(account.kind, parent, url) &&
            url.host == parent.host && url.port == parent.port &&
            url.encodedPath.startsWith(parent.encodedPath) && url.encodedPath != parent.encodedPath

    private fun request(account: DavAccount, url: HttpUrl) = Request.Builder().url(url)
        .header("Authorization", Credentials.basic(account.username, account.secret, Charsets.UTF_8))

    /** Use a stable collection address so both devices can select the same task list. */
    fun createList(account: DavAccount, http: OkHttpClient = client): DavConnection.DiscoveredCalendar {
        val parent = DavConnection.normalize(DavKind.CALDAV, account.url)
        require(account.kind == DavKind.CALDAV && parent.encodedPath.endsWith('/'))
        val url = parent.newBuilder().addPathSegment("cinderdiem-tasks").addPathSegment("").build()
        fun existing() = lists(account, http).singleOrNull { it.url == url.toString() }
        existing()?.let { return it }
        val body = """<c:mkcalendar xmlns:d="DAV:" xmlns:c="$CALDAV">
            <d:set><d:prop><d:displayname>CinderDiem Tasks</d:displayname>
            <c:supported-calendar-component-set><c:comp name="VTODO"/></c:supported-calendar-component-set>
            </d:prop></d:set></c:mkcalendar>""".trimIndent()
        val status = http.newCall(request(account, url).method("MKCALENDAR", body.toRequestBody(xml)).build())
            .execute().use { it.code }
        return existing() ?: error(if (status == 401 || status == 403)
            "This account cannot create the task list" else "The task list could not be verified")
    }

    fun read(account: DavAccount, list: DavConnection.DiscoveredCalendar,
        http: OkHttpClient = client): Snapshot = with(DavConnection) {
        require(list.supportsTasks)
        val home = normalize(DavKind.CALDAV, account.url)
        val url = normalize(DavKind.CALDAV, list.url)
        check(home.encodedPath.endsWith('/') && url.encodedPath.endsWith('/') && sameChild(account, home, url))
        val body = """<c:calendar-query xmlns:d="DAV:" xmlns:c="$CALDAV">
            <d:prop><d:getetag/><c:calendar-data/></d:prop><c:filter><c:comp-filter name="VCALENDAR">
            <c:comp-filter name="VTODO"/></c:comp-filter></c:filter></c:calendar-query>""".trimIndent()
        val bytes = http.newCall(request(account, url).method("REPORT", body.toRequestBody(xml))
            .header("Depth", "1").build()).execute().use {
            check(it.code == 207) { "The task list could not be read" }
            responseBytes(it, 4 * 1024 * 1024)
        }
        val responses = document(bytes).documentElement.direct(DAV, "response")
        check(responses.size <= 2000) { "The task list has too many items" }
        val items = responses.mapNotNull { response ->
            val href = response.direct(DAV, "href").singleOrNull()?.textContent?.trim()
            val item = href?.let(url::resolve)?.takeIf { sameChild(account, url, it) }
                ?: return@mapNotNull null
            val properties = response.goodProperties()
            fun value(ns: String, name: String) = properties.flatMap { it.direct(ns, name) }
                .firstOrNull()?.textContent
            val text = value(CALDAV, "calendar-data") ?: return@mapNotNull null
            val payload = text.replace("\r\n", "\n").replace("\n", "\r\n").toByteArray(Charsets.UTF_8)
            val task = runCatching { DavTaskPayload.read(payload) }.getOrNull() ?: return@mapNotNull null
            val etag = value(DAV, "getetag")?.trim()?.takeIf { Regex("^\"[^\"\\r\\n]{1,200}\"$").matches(it) }
            Item(task, item.toString(), etag, payload)
        }.distinctBy { it.url }
        Snapshot(items, responses.size - items.size)
    }
}
