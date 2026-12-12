package com.tinkercobble.ham

/** Established TinkerCobble publishing routes. The OAuth identity is part of saved sessions. */
object PublisherLinks {
    const val HOST = "tinkercobble.com"
    const val HOME = "https://$HOST/"
    const val PRODUCT = "${HOME}ham/"
    const val UPDATE_FEED = "${PRODUCT}update.json"
    const val APK_DIRECTORY = "/downloads/ham/"
}
