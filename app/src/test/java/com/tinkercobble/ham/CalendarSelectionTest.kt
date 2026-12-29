package com.tinkercobble.ham

import com.tinkercobble.ham.data.CalendarPreferences
import com.tinkercobble.ham.data.CalendarSelection
import com.tinkercobble.ham.data.CalendarSource
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CalendarProviderKind
import org.junit.Assert.*
import org.junit.Test

class CalendarSelectionTest {
    private val a = CalendarSource("calendar.appointments", "Appointments", 1, "Provider A")
    private val b = CalendarSource("calendar.voice_appointments", "Appointments", 1, "Provider B")
    private val readOnly = CalendarSource("calendar.scouts", "Scouts", 0)

    @Test fun rebrandedLocalCalendarRetainsPreFingerprintChoices() {
        val cached = CalendarSource("android:22", "HAM on this device", 7, "HAM local · this device",
            provider = CalendarProviderKind.ANDROID)
        val discovered = cached.copy(source = CalendarSource.LOCAL_ANDROID_SOURCE,
            identityFingerprint = "a".repeat(64))
        val prefs = CalendarPreferences(favorites = setOf(cached.id), defaultId = cached.id)

        val result = CalendarSelection.reconcileAndroidChoices(prefs, setOf(cached.id),
            listOf(discovered), listOf(cached), emptyMap())

        assertEquals("CinderDiem local · this device", discovered.displaySource)
        assertEquals(prefs, result.preferences)
        assertEquals(setOf(cached.id), result.visibleIds)
    }

    @Test fun managementSectionsNeverPromoteHiddenSources() {
        val prefs = CalendarPreferences(favorites = setOf(a.id), defaultId = a.id,
            recent = listOf(b.id))
        assertEquals("My Calendars", CalendarSelection.managementSection(a, prefs, true))
        assertEquals("Hidden Calendars", CalendarSelection.managementSection(a, prefs, false))
        assertEquals("My Calendars", CalendarSelection.managementSection(b, prefs, true))
        assertEquals("Home Assistant", CalendarSelection.managementSection(readOnly, prefs, true))
        val android = CalendarSource("android:2", "Synthetic", 0,
            provider = CalendarProviderKind.ANDROID)
        assertEquals("Other Calendars", CalendarSelection.managementSection(android, prefs, true))
    }

    @Test fun newHomeAssistantCalendarStartsHiddenWithoutChangingExistingChoices() {
        val prefs = CalendarPreferences(favorites = setOf(a.id), defaultId = a.id,
            hidden = setOf(readOnly.id))
        val next = CalendarSelection.hideNewHomeAssistantCalendars(prefs,
            setOf(a.id, b.id, readOnly.id), setOf(a.id, readOnly.id), emptySet())
        assertEquals(setOf(b.id, readOnly.id), next.hidden)
        assertEquals(a.id, next.defaultId)
        assertEquals(prefs.favorites, next.favorites)
        assertEquals(next, CalendarSelection.hideNewHomeAssistantCalendars(next,
            setOf(a.id, b.id, readOnly.id), setOf(a.id, b.id, readOnly.id), emptySet()))
    }

    @Test fun legacyCachedHomeAssistantChoicesSurviveFirstDiscovery() {
        val prefs = CalendarPreferences(defaultId = a.id)
        val next = CalendarSelection.hideNewHomeAssistantCalendars(prefs,
            setOf(a.id, b.id), null, setOf(a.id))
        assertEquals(setOf(b.id), next.hidden)
        assertEquals(a.id, next.defaultId)
        assertEquals(setOf(a.id, b.id), CalendarSelection.hideNewHomeAssistantCalendars(
            CalendarPreferences(), setOf(a.id, b.id), null, emptySet()).hidden)
        val upgraded = CalendarSelection.hideNewHomeAssistantCalendars(prefs,
            setOf(a.id, b.id), null, emptySet(), preserveLegacySession = true)
        assertTrue(upgraded.hidden.isEmpty())
        assertEquals(a.id, upgraded.defaultId)
        assertEquals(setOf(readOnly.id), CalendarSelection.hideNewHomeAssistantCalendars(
            upgraded, setOf(a.id, b.id, readOnly.id), setOf(a.id, b.id), emptySet()).hidden)
    }

    @Test fun sameNamesRemainSeparateAndOnlyExactIdResolves() {
        val list = listOf(a, b, readOnly)
        assertEquals(listOf(a, b), CalendarSelection.writable(list))
        assertEquals(b.id, CalendarSelection.resolveWritable(b.id, list)?.id)
        assertNull(CalendarSelection.resolveWritable("calendar.missing", list))
        assertNull(CalendarSelection.resolveWritable(readOnly.id, list))
        assertEquals(listOf(a, b), CalendarSelection.search(list, "Appointments"))
        assertEquals(listOf(b), CalendarSelection.search(list, "voice_appointments"))
        assertEquals(listOf(b), CalendarSelection.search(list, "Provider B"))
    }

    @Test fun hiddenOrReadOnlyDestinationCannotBeResolvedForWriting() {
        assertNull(CalendarSelection.resolveVisibleWritable(b.id, listOf(a, b),
            { it.id == a.id }))
        assertEquals(b, CalendarSelection.resolveVisibleWritable(b.id, listOf(a, b),
            { it.id == b.id }))
        assertNull(CalendarSelection.resolveVisibleWritable(readOnly.id, listOf(readOnly),
            { true }))
    }

    @Test fun permissionAndRefreshChangesNeverSwitchToNamesake() {
        assertEquals(b, CalendarSelection.resolveWritable(b.id, listOf(a, b)))
        assertNull(CalendarSelection.resolveWritable(b.id, listOf(a, b.copy(features = 0))))
        assertNull(CalendarSelection.resolveWritable(b.id, listOf(a)))
        assertEquals(b, CalendarSelection.resolveWritable(b.id, listOf(b, a)))
        assertNull(CalendarSelection.resolveWritable(null, listOf(a, b)))
    }

    @Test fun preferencesGroupByIdAndKeepAllAvailableInitially() {
        assertEquals(3, CalendarSelection.groups(listOf(a, b, readOnly), CalendarPreferences()).single().second.size)
        val saved = CalendarPreferences(favorites = setOf(b.id), hidden = setOf(readOnly.id),
            defaultId = b.id, recent = listOf(a.id))
        assertEquals(listOf("Favorites", "Recently Used", "All Calendars"),
            CalendarSelection.groups(listOf(a, b, readOnly), saved).map { it.first })
        assertEquals(b.id, CalendarSelection.groups(listOf(a, b), saved)[0].second.single().id)
        assertEquals(b.id, saved.defaultId)
        assertEquals(listOf(b.id, a.id), saved.used(b.id).recent)
        assertEquals(listOf(a.id, b.id), saved.used(b.id).used(a.id).recent)
        val restored = CalendarPreferences.fromStored(saved.favorites, saved.hidden, saved.defaultId, saved.recentString())
        assertEquals(saved, restored)
    }

    @Test fun duplicateIdCannotResolveAmbiguously() {
        assertNull(CalendarSelection.resolveWritable(a.id, listOf(a, a.copy(name = "Renamed"))))
        assertEquals(1, CalendarSelection.writable(listOf(a, a)).size)
    }

    @Test fun privateIcsFeedRequiresExplicitSelectionEvenWhenSearchingHiddenCalendars() {
        val id = "ics:00000000-0000-4000-8000-000000000001"
        val event = AgendaEvent(id, "Synthetic ICS", "Synthetic event", "2026-11-12",
            "2026-11-13", true, "", "", "synthetic-1", null, CalendarProviderKind.ICS)
        assertTrue(CalendarSelection.visibleEvents(listOf(event), CalendarPreferences(), false,
            false, emptySet(), includeHidden = true).isEmpty())
        assertEquals(listOf(event), CalendarSelection.visibleEvents(listOf(event),
            CalendarPreferences(), false, false, emptySet(), icsVisibleIds = setOf(id)))
        assertNull(CalendarSelection.resolveWritable(id,
            listOf(CalendarSource(id, "Synthetic ICS", 0, provider = CalendarProviderKind.ICS))))
    }

    @Test fun confirmedMirrorHidesOnlyDisplayedCopyAndPreservesSourceEvent() {
        val original = AgendaEvent(a.id, a.name, "Fictional checkup", "2026-12-03",
            "2026-12-04", true, "", "", "fixture-a", null, CalendarProviderKind.HOME_ASSISTANT)
        val mirrored = original.copy(calendarId = b.id, calendarName = b.name, uid = "fixture-b")
        val prefs = CalendarPreferences(mirrorHidden = setOf(b.id), order = mapOf(b.id to 2))
        assertEquals(listOf(original), CalendarSelection.visibleEvents(listOf(original, mirrored),
            prefs, false, false, emptySet()))
        assertEquals(listOf(original, mirrored), CalendarSelection.visibleEvents(listOf(original, mirrored),
            prefs, false, false, emptySet(), includeHidden = true))
        assertEquals(2, prefs.order[b.id])
        val restored = CalendarPreferences.fromStored(prefs.favorites, prefs.hidden,
            prefs.defaultId, prefs.recentString(), prefs.colorString(), prefs.view.name,
            prefs.mirrorHidden, "${b.id}\t2")
        assertEquals(prefs, restored)
    }

    @Test fun removedCalendarStaysExcludedEvenFromHiddenEventReads() {
        val kept = AgendaEvent(a.id, a.name, "Kept event", "2026-12-03",
            "2026-12-04", true, "", "", "fixture-a", null, CalendarProviderKind.HOME_ASSISTANT)
        val removed = kept.copy(calendarId = b.id, calendarName = b.name, uid = "fixture-b")
        val prefs = CalendarPreferences.fromStored(null, null, null, null, removed = setOf(b.id))

        assertEquals(listOf(kept), CalendarSelection.visibleEvents(listOf(kept, removed),
            prefs, false, false, emptySet(), includeHidden = true))
        assertEquals(listOf(kept, removed), CalendarSelection.visibleEvents(listOf(kept, removed),
            prefs.copy(removed = emptySet()), false, false, emptySet()))
    }

    @Test fun reusedAndroidRowIdCannotInheritSelectionOrWriteDefault() {
        val old = CalendarSource("android:1", "Old", 7, "Android · old account",
            provider = CalendarProviderKind.ANDROID, identityFingerprint = "a".repeat(64))
        val replacement = CalendarSource("android:1", "New", 7, "Android · new account",
            provider = CalendarProviderKind.ANDROID, identityFingerprint = "b".repeat(64))
        val prefs = CalendarPreferences(favorites = setOf(old.id, a.id),
            hidden = setOf(old.id), defaultId = old.id, recent = listOf(old.id, a.id),
            colors = mapOf(old.id to "#123456", a.id to "#654321"), removed = setOf(old.id))
        val result = CalendarSelection.reconcileAndroidChoices(prefs, setOf(old.id),
            listOf(replacement), listOf(old), mapOf(old.id to old.identityFingerprint!!))
        assertTrue(result.visibleIds.isEmpty())
        assertTrue(result.choicesRemoved)
        assertNull(result.preferences.defaultId)
        assertTrue(result.preferences.removed.isEmpty())
        assertEquals(setOf(a.id), result.preferences.favorites)
        assertEquals(listOf(a.id), result.preferences.recent)
        assertEquals(mapOf(a.id to "#654321"), result.preferences.colors)
        assertEquals(mapOf(replacement.id to replacement.identityFingerprint), result.fingerprints)
    }

    @Test fun temporarilyMissingBoundAndroidCalendarKeepsChoicesButCannotWrite() {
        val source = CalendarSource("android:7", "Synthetic", 7, "Android · synthetic account",
            provider = CalendarProviderKind.ANDROID, identityFingerprint = "d".repeat(64))
        val prefs = CalendarPreferences(favorites = setOf(source.id), defaultId = source.id,
            colors = mapOf(source.id to "#123456"))
        val missing = CalendarSelection.reconcileAndroidChoices(prefs, setOf(source.id),
            emptyList(), listOf(source), mapOf(source.id to source.identityFingerprint!!))
        assertEquals(prefs, missing.preferences)
        assertEquals(setOf(source.id), missing.visibleIds)
        assertEquals(source.identityFingerprint, missing.fingerprints[source.id])
        assertNull(CalendarSelection.resolveWritable(source.id, emptyList()))
        val returned = CalendarSelection.reconcileAndroidChoices(missing.preferences,
            missing.visibleIds, listOf(source), emptyList(), missing.fingerprints)
        assertEquals(source.id, returned.preferences.defaultId)
        assertEquals(setOf(source.id), returned.visibleIds)
        val reused = CalendarSelection.reconcileAndroidChoices(missing.preferences,
            missing.visibleIds, listOf(source.copy(identityFingerprint = "e".repeat(64))),
            emptyList(), missing.fingerprints)
        assertNull(reused.preferences.defaultId)
        assertTrue(reused.visibleIds.isEmpty())
    }

    @Test fun legacyCacheCanBindMatchingAndroidCalendarButMissingCacheFailsClosed() {
        val current = CalendarSource("android:7", "Synthetic", 7, "Android · account",
            provider = CalendarProviderKind.ANDROID, identityFingerprint = "c".repeat(64))
        val legacy = current.copy(identityFingerprint = null)
        val prefs = CalendarPreferences(defaultId = current.id)
        val accepted = CalendarSelection.reconcileAndroidChoices(prefs, setOf(current.id),
            listOf(current), listOf(legacy), emptyMap())
        assertEquals(current.id, accepted.preferences.defaultId)
        assertEquals(setOf(current.id), accepted.visibleIds)
        assertFalse(accepted.choicesRemoved)
        val rejected = CalendarSelection.reconcileAndroidChoices(prefs, setOf(current.id),
            listOf(current), emptyList(), emptyMap())
        assertNull(rejected.preferences.defaultId)
        assertTrue(rejected.visibleIds.isEmpty())
        assertTrue(rejected.choicesRemoved)
        assertEquals(mapOf(current.id to current.identityFingerprint),
            CalendarSelection.parseAndroidFingerprints(CalendarSelection.encodeAndroidFingerprints(
                accepted.fingerprints)))
    }
}
