package com.tinkercobble.ham

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.tinkercobble.ham.auth.SecureSession
import com.tinkercobble.ham.auth.Session
import com.tinkercobble.ham.data.AgendaCache
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CachedAgenda
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.OfflineMode
import com.tinkercobble.ham.ui.HamViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.net.InetAddress
import java.net.ServerSocket
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

class CalendarStartupInstrumentedTest {
    @get:Rule val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val application = instrumentation.targetContext.applicationContext as Application

    @Test fun earlyNavigationKeepsTheSavedAgendaWhileProviderIsStalled() {
        withStalledProvider { server, requested ->
            val today = LocalDate.now()
            val source = CalendarSource("calendar.sample", "Sample calendar", 0)
            val event = AgendaEvent(source.id, source.name, "Saved event", today.toString(),
                today.plusDays(1).toString(), true, "", "", "synthetic", null)
            AgendaCache(application).save(server, CachedAgenda(listOf(source), listOf(event)), today)
            val store = ViewModelStore()
            try {
                lateinit var model: HamViewModel
                instrumentation.runOnMainSync {
                    model = ViewModelProvider(store, ViewModelProvider.AndroidViewModelFactory(application))
                        .get(HamViewModel::class.java)
                    model.enterToday()
                }
                assertTrue("Provider refresh did not start", requested.await(8, TimeUnit.SECONDS))
                instrumentation.runOnMainSync {
                    assertTrue(model.loading.value)
                    assertEquals("Today", model.activeAgenda.value)
                    assertEquals(listOf(source), model.calendars.value)
                    assertEquals(listOf(event), model.visibleEvents)
                }
            } finally {
                instrumentation.runOnMainSync { store.clear() }
            }
        }
    }

    @Test fun firstLoadDoesNotOfferToAddACalendarWhileWaitingForProvider() {
        withStalledProvider { _, requested ->
            ActivityScenario.launch(MainActivity::class.java).use {
                assertTrue("Provider refresh did not start", requested.await(8, TimeUnit.SECONDS))
                compose.onNodeWithText("Loading calendars…").assertIsDisplayed()
                compose.onNodeWithText("No calendars found yet").assertDoesNotExist()
                compose.onNodeWithText("+ Add Calendar").assertDoesNotExist()
            }
        }
    }

    private fun withStalledProvider(block: (String, CountDownLatch) -> Unit) {
        check(BuildConfig.APPLICATION_ID.endsWith(".debug"))
        val session = SecureSession(application)
        val cache = AgendaCache(application)
        val previousOffline = OfflineMode.enabled(application)
        check(session.load() == null)
        cache.clear()
        OfflineMode.setEnabled(application, false)
        try {
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { listener ->
                val server = "http://127.0.0.1:${listener.localPort}"
                session.save(Session(server, "synthetic", "synthetic", Instant.now().plusSeconds(3600).toEpochMilli()))
                val requested = CountDownLatch(1)
                val release = CountDownLatch(1)
                val provider = thread(isDaemon = true) {
                    runCatching {
                        listener.accept().use {
                            requested.countDown()
                            release.await(15, TimeUnit.SECONDS)
                        }
                    }
                }
                try {
                    block(server, requested)
                } finally {
                    release.countDown()
                    listener.close()
                    provider.join(2_000)
                }
            }
        } finally {
            cache.clear()
            session.clear()
            OfflineMode.setEnabled(application, previousOffline)
        }
    }
}
