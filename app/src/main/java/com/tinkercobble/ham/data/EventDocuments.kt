package com.tinkercobble.ham.data

import java.net.URI

internal data class EventDocuments(val links: List<URI>, val imageId: String?, val paper: URI? = null) {
    val isEmpty get() = links.isEmpty() && imageId == null && paper == null

    companion object {
        private val link = Regex("""https://[^\s<>"']+""", RegexOption.IGNORE_CASE)
        private val documentLabel = Regex(
            """^\s*(?:flyer|original flyer|attachment|document|supporting document|schedule)\s*:\s*$""",
            RegexOption.IGNORE_CASE,
        )
        private val documentFile = Regex("""\.(?:pdf|png|jpe?g|webp|docx?|pptx?|xlsx?)$""", RegexOption.IGNORE_CASE)

        fun webUri(value: String): URI? = value.takeIf { it.length <= 4096 }?.let {
            runCatching { URI(it) }.getOrNull()
        }?.takeIf { it.scheme.equals("https", true) && it.host != null && it.rawUserInfo == null }

        fun read(event: AgendaEvent): EventDocuments {
            val image = EventImageAttachment.read(event.description)
            val notesLinks = image.notes.lineSequence().flatMap { line ->
                link.findAll(line).mapNotNull { match ->
                    val candidate = webUri(match.value.trimEnd('.', ',', ';', ')', ']'))
                    candidate?.takeIf {
                        documentLabel.matches(line.substring(0, match.range.first)) || documentFile.containsMatchIn(it.path)
                    }
                }
            }
            val links = (event.documentUrls.asSequence().mapNotNull(::webUri) + notesLinks)
                .distinct().take(20).toList()
            return EventDocuments(links, image.id, CinderFileReference.read(image.notes))
        }
    }
}
