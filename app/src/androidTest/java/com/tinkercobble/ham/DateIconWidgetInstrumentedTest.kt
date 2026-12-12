package com.tinkercobble.ham

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.util.SizeF
import android.widget.FrameLayout
import android.widget.TextClock
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class DateIconWidgetInstrumentedTest {
    @Test fun dateTileIsASeparateOneCellWidgetWithoutScheduledUpdates() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val providers = AppWidgetManager.getInstance(context).installedProviders
        val tile = providers.single { it.provider == ComponentName(context, DateIconWidget::class.java) }
        assertEquals(R.layout.cinderdiem_date_preview, tile.initialLayout)
        assertEquals(0, tile.updatePeriodMillis)
        assertEquals(0, tile.resizeMode)
        if (Build.VERSION.SDK_INT >= 31) {
            assertEquals(1, tile.targetCellWidth)
            assertEquals(1, tile.targetCellHeight)
        }
        assertTrue(providers.any { it.provider == ComponentName(context, HamAgendaWidget::class.java) })
        val launcherIcon = context.getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable
        assertNotNull(launcherIcon.foreground)
        if (Build.VERSION.SDK_INT >= 33) assertNotNull(launcherIcon.monochrome)
    }

    @Test fun remoteViewsUseLocalDatesAndCenterTheTileInATallOneCellSlot() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val host = FrameLayout(activity)
                val options = Bundle().apply {
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 48)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 100)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 48)
                    putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 100)
                    if (Build.VERSION.SDK_INT >= 31) {
                        putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(SizeF(48f, 100f)))
                    }
                }
                val tile = DateIconWidget.remoteViews(activity, options).apply(activity, host)
                val density = activity.resources.displayMetrics.density
                host.addView(tile, FrameLayout.LayoutParams((48 * density).roundToInt(), (100 * density).roundToInt()))
                activity.setContentView(host)
            }
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                fun checkClock(id: Int, pattern: String): TextClock {
                    val clock = activity.findViewById<TextClock>(id)
                    assertEquals(pattern, clock.format12Hour.toString())
                    assertEquals(pattern, clock.format24Hour.toString())
                    assertNull(clock.timeZone)
                    assertEquals(DateFormat.format(pattern, Calendar.getInstance()).toString(), clock.text.toString())
                    assertNotNull(clock.layout)
                    assertEquals(1, clock.layout.lineCount)
                    assertEquals(0, clock.layout.getEllipsisCount(0))
                    assertEquals(clock.text.length, clock.layout.getLineEnd(0))
                    assertTrue(clock.layout.height <= clock.height)
                    return clock
                }
                val weekday = checkClock(R.id.date_icon_weekday, "EEE")
                val day = checkClock(R.id.date_icon_day, "d")
                assertTrue(day.textSize > weekday.textSize)
                val face = activity.findViewById<android.view.View>(android.R.id.background)
                assertTrue(kotlin.math.abs(face.width - face.height) <= 1)
                assertTrue(face.hasOnClickListeners())
            }
        }
    }
}
