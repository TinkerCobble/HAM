package com.tinkercobble.ham

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.tinkercobble.ham.data.AddressVerification
import com.tinkercobble.ham.data.VenueCandidate
import kotlinx.coroutines.CancellationException

@Composable
internal fun AddressCheck(location: String, offline: Boolean, onMatch: ((String) -> Unit)?,
    lookup: suspend (Context, String) -> List<VenueCandidate> = AddressVerification::lookup) {
    val context = LocalContext.current
    val query = remember(location) { AddressVerification.streetAddress(location) }
    var requested by remember(location, offline) { mutableStateOf(false) }
    var working by remember(location, offline) { mutableStateOf(false) }
    var matches by remember(location, offline) { mutableStateOf<List<VenueCandidate>?>(null) }
    var failed by remember(location, offline) { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(location, offline, requested) {
        if (!requested || query == null || offline) return@LaunchedEffect
        working = true
        failed = false
        matches = null
        try {
            matches = lookup(context, query)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        } finally {
            working = false
            requested = false
        }
    }
    if (location.isBlank()) return
    if (selected == location) {
        Text("Address match selected", style = MaterialTheme.typography.bodySmall)
    } else if (query == null) {
        Text("Include the street number and city to check this address.", style = MaterialTheme.typography.bodySmall)
    } else if (offline) {
        Text("Address lookup is unavailable while Offline is on.", style = MaterialTheme.typography.bodySmall)
    } else {
        Text("Checking may send the address to Android’s location provider.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(onClick = { requested = true }, enabled = !requested && !working) {
            Text(if (working) "Checking address…" else if (failed || matches != null) "Check again" else "Check address")
        }
        if (failed) Text("Address lookup unavailable. Check your connection and try again.",
            style = MaterialTheme.typography.bodySmall)
        matches?.let { results ->
            if (results.isEmpty()) Text("No address match found. Check the spelling, city, or ZIP code.",
                style = MaterialTheme.typography.bodySmall)
            else {
                Text(if (onMatch == null) "Compare these matches with the saved address." else "Choose the correct address.",
                    style = MaterialTheme.typography.bodySmall)
                results.forEach { match ->
                    if (onMatch == null) Text(match.address, style = MaterialTheme.typography.bodyMedium)
                    else TextButton(onClick = {
                        val corrected = location.trimEnd().removeSuffix(query) + match.address
                        selected = corrected
                        matches = null
                        onMatch(corrected)
                    }, modifier = Modifier.fillMaxWidth()) { Text(match.address) }
                }
            }
        }
    }
}
