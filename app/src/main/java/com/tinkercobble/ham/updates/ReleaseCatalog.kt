package com.tinkercobble.ham.updates

import com.google.crypto.tink.subtle.Ed25519Verify
import java.time.Instant
import org.json.JSONObject

/** Verify the signed bytes before trusting any release fields or download links. */
internal object ReleaseCatalog {
    private const val KEY_ID = "782412ada35e3aa05e1e7afe85fa8405bbd94782f0778e38d1cb61a618fcf11e"
    private const val SIGNER = "fd8acd492f859a8bc6e739c2ca00fefe4fb0d73c7906b0a3a3512ecebf212283"
    private val key = byteArrayOf(-99, 90, 121, -109, 76, -79, 109, 125, -9, 67, 101, 101, -3, -59, 20, -46, 108, -110, -27, 54, -50, -128, 66, 47, -98, -127, -61, -98, 96, 14, 16, 86)

    fun verify(bytes: ByteArray, signature: ByteArray, now: Instant): AvailableUpdate? {
        require(signature.size == 64)
        Ed25519Verify(key).verify(signature, bytes)
        val feed = JSONObject(String(bytes, Charsets.UTF_8))
        require(feed.getInt("schemaVersion") == 1 && feed.getString("kind") == "application")
        require(feed.getString("signingKeyId") == KEY_ID && feed.getLong("revision") >= 1798234010L)
        val product = feed.getJSONObject("product")
        require(product.getString("id") == UpdatePolicy.PACKAGE && product.getString("slug") == "cinderdiem7")
        require(product.getString("feedUrl") == UpdatePolicy.FEED_URL)
        val generated = Instant.parse(feed.getString("generatedAt"))
        val expires = Instant.parse(feed.getString("expiresAt"))
        require(generated <= now.plusSeconds(600) && expires > now && expires > generated)
        val releases = feed.getJSONArray("releases")
        var best: AvailableUpdate? = null
        for (i in 0 until releases.length()) {
            val release = releases.getJSONObject(i)
            if (release.getString("channel") != UpdatePolicy.CHANNEL || release.getString("status") != "active") continue
            val artifacts = release.getJSONArray("artifacts")
            val code = release.getInt("versionCode")
            val version = release.getString("version")
            if (code < (best?.versionCode ?: 1)) continue
            for (j in 0 until artifacts.length()) {
                val artifact = artifacts.getJSONObject(j)
                if (artifact.getString("kind") != "installer") continue
                val platform = artifact.getJSONObject("platform")
                if (platform.getString("system") != "android") continue
                val sdk = Regex("""Android [0-9.]+ \(API ([0-9]{1,3})\)""")
                    .matchEntire(platform.getString("minimumOs"))!!.groupValues[1].toInt()
                val link = artifact.getString("url")
                val digest = artifact.getString("sha256")
                require(artifact.getString("signingCertificateSha256") == SIGNER)
                require(UpdatePolicy.validMetadata(artifact.getString("applicationId"), UpdatePolicy.CHANNEL,
                    code, version, sdk, link, digest))
                val notes = listOf("warnings", "changelog").flatMap { field ->
                    val lines = release.getJSONArray(field)
                    (0 until lines.length()).map { lines.getString(it) }
                }.joinToString("\n")
                val candidate = AvailableUpdate(code, version, link, digest, sdk, notes.trim().take(600))
                require(best?.versionCode != code || best == candidate)
                best = candidate
            }
        }
        return best
    }
}
