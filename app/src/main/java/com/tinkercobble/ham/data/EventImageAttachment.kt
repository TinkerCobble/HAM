package com.tinkercobble.ham.data

internal data class EventImageAttachment(val notes: String, val id: String?) {
    fun withNotes(text: String = notes): String {
        val imageId = id ?: return text
        val marker = "HAM image: ham-attachment://$imageId\nOpen in HAM on a connected device."
        return listOf(text.trim(), marker).filter(String::isNotEmpty).joinToString("\n\n")
    }

    companion object {
        private val marker = Regex(
            "^\\h*HAM image:\\h*ham-attachment://([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})\\h*(?:\\R\\h*Open in HAM on a connected device\\.\\h*)?(?=\\R|$)",
            setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)
        )

        fun read(description: String): EventImageAttachment {
            val match = marker.find(description) ?: return EventImageAttachment(description, null)
            return EventImageAttachment(description.removeRange(match.range).trim(), match.groupValues[1])
        }
    }
}
