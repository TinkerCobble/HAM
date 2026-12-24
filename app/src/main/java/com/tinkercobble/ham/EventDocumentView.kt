package com.tinkercobble.ham

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tinkercobble.ham.data.AgendaEvent
import com.tinkercobble.ham.data.CinderFileReference
import com.tinkercobble.ham.data.EventDocuments
import com.tinkercobble.ham.data.HomeAssistantClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun DayDocumentsDialog(events: List<AgendaEvent>, offline: Boolean, onBack: () -> Unit) {
    val withDocuments = remember(events) {
        events.map { it to EventDocuments.read(it) }.filterNot { (_, documents) -> documents.isEmpty }
    }
    AlertDialog(onDismissRequest = onBack,
        title = { Text("Supporting documents") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (withDocuments.isEmpty()) Text("No supporting documents are linked to this day's events.")
                for ((event, documents) in withDocuments) key(event.identity) {
                    Column {
                        Text(event.summary, style = MaterialTheme.typography.titleSmall)
                        Text(event.calendarName, style = MaterialTheme.typography.bodySmall)
                        SupportingDocumentLinks(documents, offline)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onBack) { Text("Back") } },
    )
}

@Composable
internal fun SupportingDocumentLinks(documents: EventDocuments, offline: Boolean) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    documents.paper?.let { paper ->
        OutlinedButton(onClick = {
            val packageName = if (BuildConfig.DEBUG) "com.tinkercobble.schoolpapers.acceptance"
                else "com.tinkercobble.schoolpapers"
            val intent = Intent(CinderFileReference.ACTION_OPEN, Uri.parse(paper.toString()))
                .setClassName(packageName, "com.tinkercobble.schoolpapers.MainActivity")
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "Open this on the device with the CinderFile paper.", Toast.LENGTH_LONG).show()
            }
        }) { Text("Open paper in CinderFile") }
    }
    for (link in documents.links) {
        OutlinedButton(
            enabled = !offline,
            onClick = {
                try {
                    uriHandler.openUri(link.toString())
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(context, "No app could open this document.", Toast.LENGTH_SHORT).show()
                }
            },
        ) {
            val file = link.path.substringAfterLast('/').takeIf { '.' in it } ?: "Open document"
            Column {
                Text(file, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(link.host, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    documents.imageId?.let { id ->
        var imageOpen by remember(id) { mutableStateOf(false) }
        TextButton(onClick = { imageOpen = true }, enabled = !offline) {
            Text("View original image")
        }
        if (imageOpen && !offline) OriginalImageDialog(id, close = { imageOpen = false })
    }
    if (offline && (documents.links.isNotEmpty() || documents.imageId != null)) {
        Text("Turn off Offline to open online supporting documents.")
    }
}

@Composable
private fun OriginalImageDialog(id: String, close: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember(id) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(id) { mutableStateOf(false) }
    LaunchedEffect(id) {
        try {
            val bytes = HomeAssistantClient(context).screenshot(id)
            bitmap = withContext(Dispatchers.Default) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 2400) sample *= 2
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = sample }) ?: error("Invalid image")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                TextButton(onClick = close) { Text("Close image") }
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
                    val image = bitmap
                    when {
                        image != null -> ZoomableDocumentImage(image)
                        failed -> Text("Could not load the original image from Home Assistant.")
                        else -> Text("Loading original image…")
                    }
                }
            }
        }
    }
}

@Composable
internal fun ZoomableDocumentImage(bitmap: Bitmap) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val state = rememberTransformableState { _, zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 6f)
        offset = if (scale == 1f) Offset.Zero else offset + pan
    }
    Box(Modifier.fillMaxSize().transformable(state), contentAlignment = Alignment.Center) {
        Image(bitmap.asImageBitmap(), "Original event image",
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            })
    }
}
