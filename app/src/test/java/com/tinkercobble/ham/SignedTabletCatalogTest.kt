package com.tinkercobble.ham

import com.tinkercobble.ham.updates.ReleaseCatalog
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class SignedTabletCatalogTest {
    private fun fixture(name: String) = requireNotNull(javaClass.getResourceAsStream("/cinderdiem7/$name")).use { it.readBytes() }

    @Test fun acceptsThePublishedTabletReleaseAndRejectsChangesAndExpiry() {
        val body = fixture("releases.json")
        val signature = fixture("releases.json.sig")
        val now = Instant.parse("2026-12-25T21:26:50Z")
        val offered = requireNotNull(ReleaseCatalog.verify(body, signature, now))
        assertEquals(9, offered.versionCode)
        assertEquals(25, offered.minSdk)
        assertThrows(Exception::class.java) { ReleaseCatalog.verify(body, signature, now.plusSeconds(365L * 86400)) }
        body[0] = 0
        assertThrows(Exception::class.java) { ReleaseCatalog.verify(body, signature, now) }
    }
}
