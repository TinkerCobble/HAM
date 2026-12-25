package com.tinkercobble.ham.updates

import java.net.URI
import java.security.MessageDigest

/** Pure validation for the canonical release feed and its unit tests. */
object UpdatePolicy {
    const val FEED_URL = "https://apps.cindercat.cc/cinderdiem7/releases.json"
    const val PACKAGE = "com.tinkercobble.cinderdiem7"
    const val CHANNEL = "stable"

    private const val DOWNLOADS = "https://github.com/TinkerCobble/HAM/releases/download/"
    fun validApkUrl(value: String): Boolean {
        val match = Regex("""cinderdiem7-v([0-9]+(?:\.[0-9]+){2})/cinderdiem7-([0-9]+(?:\.[0-9]+){2})-code([1-9][0-9]*)\.apk""")
            .matchEntire(value.removePrefix(DOWNLOADS)) ?: return false
        return value.startsWith(DOWNLOADS) && match.groupValues[1] == match.groupValues[2]
    }

    fun allowedAssetRedirect(url: String): Boolean = runCatching {
        val target = URI(url)
        target.scheme == "https" && target.host == "release-assets.githubusercontent.com" &&
            target.userInfo == null && target.port == -1 && target.fragment == null &&
            target.rawPath.startsWith("/github-production-release-asset/")
    }.getOrDefault(false)

    fun validSha256(value: String): Boolean = Regex("[a-fA-F0-9]{64}").matches(value)

    fun checksumMatches(expected: String, actual: String): Boolean =
        validSha256(expected) && validSha256(actual) &&
            MessageDigest.isEqual(expected.lowercase().toByteArray(), actual.lowercase().toByteArray())

    fun validMetadata(packageName: String, channel: String, versionCode: Int,
                      versionName: String, minSdk: Int, apkUrl: String, sha256: String): Boolean =
        packageName == PACKAGE && channel == CHANNEL && versionCode > 0 &&
            versionName.matches(Regex("[0-9]+(?:\\.[0-9]+){1,3}")) &&
            minSdk in 25..100 && validApkUrl(apkUrl) &&
            apkUrl == "${DOWNLOADS}cinderdiem7-v$versionName/cinderdiem7-$versionName-code$versionCode.apk" &&
            validSha256(sha256)

    fun shouldOffer(versionCode: Int, installedCode: Int, dismissedThisSession: Int): Boolean =
        versionCode > installedCode && versionCode != dismissedThisSession

    fun compatibleAndroid(minSdk: Int, deviceSdk: Int): Boolean =
        minSdk in 25..100 && deviceSdk >= minSdk

    fun sameSigner(installed: ByteArray?, candidate: ByteArray?): Boolean =
        installed != null && candidate != null && MessageDigest.isEqual(installed, candidate)
}
