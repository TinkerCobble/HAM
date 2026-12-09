package com.tinkercobble.ham

import com.tinkercobble.ham.data.AddressVerification
import org.junit.Assert.assertEquals
import org.junit.Assert.*
import org.junit.Test

class AddressVerificationTest {
    @Test fun canCheckAnAddressWithoutCommasAndWithAnOptionalVenue() {
        val address = "123 Fictional St Sampletown NY"
        assertTrue(AddressVerification.complete(address))
        assertTrue(AddressVerification.complete("123 Fictional St. Sampletown NY 12345"))
        assertFalse(AddressVerification.complete("123 Fictional St NY"))
        assertFalse(AddressVerification.complete("123 Fictional St, NY"))
        assertEquals(address, AddressVerification.streetAddress("Sample Community Center, $address"))
        assertEquals(address, AddressVerification.streetAddress(address))
    }

    @Test fun lookupNeedsCompletedAddress() {
        assertFalse(AddressVerification.complete(""))
        assertFalse(AddressVerification.complete("Example School"))
        assertFalse(AddressVerification.complete("123 Fictional Street"))
        assertTrue(AddressVerification.complete("123 Fictional Street, Exampletown"))
    }
}
