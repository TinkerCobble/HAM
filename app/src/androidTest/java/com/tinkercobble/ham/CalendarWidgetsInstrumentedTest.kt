package com.tinkercobble.ham

import android.content.Intent
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.data.AgendaCache
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CachedAgenda
import com.tinkercobble.ham.data.CalendarProviderKind
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.IcsSubscriptions
import com.tinkercobble.ham.data.ScheduleWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class CalendarWidgetsInstrumentedTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun widgetsUseIndependentSelectionsFromSavedDataAndRespectRemovedSources() {
        assumeTrue(Build.FINGERPRINT.contains("generic", true) || Build.PRODUCT.contains("sdk", true))
        assumeTrue(context.packageName.endsWith(".debug"))
        assumeTrue(!File(context.filesDir, "agenda-cache-v1.bin").exists())
        val store = IcsSubscriptions(context)
        val settings = CalendarWidgetSettings(context)
        val selection = ScheduleWidget.entries.associateWith(settings::selection)
        val details = ScheduleWidget.entries.associateWith(settings::showDetails)
        val range = settings.todayOnly()
        val prefs = context.getSharedPreferences("ham-ics-selection", 0)
        val previous = prefs.getStringSet("visible", null)?.toSet()
        val ids = listOf("Orchard", "Workshop").map {
            store.save(it, "https://example.invalid/$it.ics", "", "")
        }
        val cache = AgendaCache(context)
        val today = LocalDate.now()
        val sources = ids.zip(listOf("Orchard", "Workshop")).map { (id, name) ->
            CalendarSource("ics:$id", name, 0, provider = CalendarProviderKind.ICS)
        }
        val events = sources.map { source ->
            AgendaEvent(source.id, source.name, "${source.name} synthetic event",
                today.toString(), today.plusDays(1).toString(), true,
                "Private details", "", null, null, source.provider)
        }
        try {
            assertTrue(prefs.edit().putStringSet("visible", sources.map { it.id }.toSet()).commit())
            cache.save("android-device", CachedAgenda(sources, events), today)
            assertTrue(settings.setSelection(ScheduleWidget.UPCOMING,
                setOf(CalendarWidgetSettings.calendarKey(sources.first()))))
            assertTrue(settings.setSelection(ScheduleWidget.MONTH,
                setOf(CalendarWidgetSettings.calendarKey(sources.last()))))
            assertTrue(settings.setDetails(ScheduleWidget.UPCOMING, true))
            assertTrue(settings.setDetails(ScheduleWidget.MONTH, false))
            assertTrue(settings.setTodayOnly(false))
            val month = CalendarWidgetSnapshot.read(context, ScheduleWidget.MONTH)
            assertEquals(listOf(events.last()), month?.events)
            assertNotNull(month?.savedAt)
            assertEquals(listOf(events.first()),
                CalendarWidgetSnapshot.read(context, ScheduleWidget.UPCOMING)?.events)
            val rows = UpcomingWidgetRows(context)
            rows.onDataSetChanged()
            assertEquals(2, rows.getCount())
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                val parent = FrameLayout(context)
                val eventRow = rows.getViewAt(1)?.apply(context, parent) as TextView
                assertTrue(eventRow.text.contains("Orchard synthetic event"))
                val monthWidget = CalendarMonthWidget()
                val narrow = monthWidget.monthViews(context, month, 230, 185, today).apply(context, parent)
                val wide = monthWidget.monthViews(context, month, 390, 330, today).apply(context, parent)
                val compactGrid = narrow.findViewById<ViewGroup>(R.id.widget_month_weeks)
                assertTrue(compactGrid.childCount in 5..7)
                assertEquals(7, (compactGrid.getChildAt(0) as ViewGroup).childCount)
                assertEquals(View.GONE, narrow.findViewById<TextView>(R.id.widget_month_agenda).visibility)
                assertEquals("Today · 1 event", wide.findViewById<TextView>(R.id.widget_month_agenda).text.toString())
            }
            store.remove(ids.first())
            rows.onDataSetChanged()
            assertEquals(0, rows.getCount())
            assertEquals(1, CalendarWidgetSnapshot.read(context, ScheduleWidget.MONTH)?.events?.size)
            assertTrue(settings.setSelection(ScheduleWidget.MONTH, emptySet()))
            assertEquals(false, CalendarWidgetSnapshot.read(context, ScheduleWidget.MONTH)?.hasSelectedCalendars)
        } finally {
            ids.forEach(store::remove)
            cache.clear()
            prefs.edit().putStringSet("visible", previous).commit()
            ScheduleWidget.entries.forEach { widget ->
                settings.setSelection(widget, selection[widget])
                settings.setDetails(widget, details.getValue(widget))
            }
            settings.setTodayOnly(range)
        }
    }

    @Test fun widgetNavigationBindsDatesAndKeepsQuickAddSeparate() {
        val date = LocalDate.now().plusDays(3)
        val dayIntent = CalendarWidgetNavigation.agendaRow(date, null)
            .setAction("com.tinkercobble.ham.OPEN_WIDGET_DAY")
        assertEquals(date, CalendarWidgetNavigation.parse(dayIntent)?.day)
        assertEquals(false, CalendarWidgetNavigation.parse(dayIntent)?.add)
        assertEquals(true, CalendarWidgetNavigation.parse(Intent("com.tinkercobble.ham.WIDGET_QUICK_ADD"))?.add)
        assertNull(CalendarWidgetNavigation.parse(dayIntent.putExtra("widget_day", "bad date")))
        assertNull(CalendarWidgetNavigation.parse(Intent(Intent.ACTION_VIEW)))
    }

    @Test fun monthRefreshReplacesRowsAndResetsTheAgendaWhenResized() {
        val snapshot = CalendarWidgetSnapshot(emptyList(), emptyMap(), null, true)
        val today = LocalDate.of(2026, 12, 18)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val widget = CalendarMonthWidget()
            val host = FrameLayout(context)
            val tall = widget.monthViews(context, snapshot, 390, 330, today)
            val view = tall.apply(context, host)
            val grid = view.findViewById<ViewGroup>(R.id.widget_month_weeks)
            val originalRows = grid.childCount
            val agenda = view.findViewById<TextView>(R.id.widget_month_agenda)
            assertEquals(View.VISIBLE, agenda.visibility)

            repeat(3) {
                widget.monthViews(context, snapshot, 390, 330, today).reapply(context, view)
                assertEquals(originalRows, grid.childCount)
            }
            val compact = widget.monthViews(context, snapshot, 230, 185, today.plusMonths(1))
            val expectedRows = compact.apply(context, host)
                .findViewById<ViewGroup>(R.id.widget_month_weeks).childCount
            compact.reapply(context, view)
            assertEquals(expectedRows, grid.childCount)
            assertEquals(View.GONE, agenda.visibility)
            assertEquals("", agenda.text.toString())
        }
    }
}
