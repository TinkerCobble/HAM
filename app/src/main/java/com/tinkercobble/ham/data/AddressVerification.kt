package com.tinkercobble.ham.data

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class VenueCandidate(val name: String, val address: String, val latitude: Double, val longitude: Double)

/** One explicit, complete address query through the device's geocoder; never autocomplete. */
object AddressVerification {
    private val streetAndCity = Regex("^\\d{1,6}\\s+[^,]{3,},\\s*[^,]{2,}.*$")
    private val unpunctuated = Regex(
        "^\\d{1,6}\\s+.+?\\s(?:street|st|road|rd|avenue|ave|boulevard|blvd|drive|dr|lane|ln|court|ct|way|square|sq|place|pl|terrace|ter|parkway|pkwy|circle|cir|trail|trl)\\.?\\s+.+\\s+[a-z]{2}(?:\\s+\\d{5}(?:-\\d{4})?)?$",
        RegexOption.IGNORE_CASE
    )

    fun complete(address: String): Boolean {
        if (address.length > 512) return false
        val singleLine = address.trim().replace(Regex("\\s+"), " ")
        if (unpunctuated.matches(singleLine)) return true
        return streetAndCity.matches(singleLine) &&
            !Regex("^[a-z]{2}(?:\\s+\\d{5}(?:-\\d{4})?)?$", RegexOption.IGNORE_CASE)
                .matches(singleLine.substringAfter(',').trim())
    }

    fun streetAddress(location: String): String? =
        Regex("(?:^|[,\\n])\\s*(?=\\d{1,6}\\s)")
            .findAll(location)
            .map { location.substring(it.range.last + 1).trim() }
            .firstOrNull(::complete)

    @Suppress("DEPRECATION")
    suspend fun lookup(context: Context, address: String): List<VenueCandidate> = withContext(Dispatchers.IO) {
        require(complete(address)) { "Enter a street address and city before verification" }
        check(Geocoder.isPresent()) { "Android address lookup is unavailable" }
        Geocoder(context, Locale.getDefault()).getFromLocationName(address.trim().replace(Regex("\\s+"), " "), 5).orEmpty()
            .mapNotNull { result ->
                val display = result.getAddressLine(0)?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                VenueCandidate(result.featureName.orEmpty(), display, result.latitude, result.longitude)
            }.distinctBy { it.address }
    }
}
