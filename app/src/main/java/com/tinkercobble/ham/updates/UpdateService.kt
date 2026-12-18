package com.tinkercobble.ham.updates

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.annotation.RequiresApi
import com.tinkercobble.ham.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

/** Signed single-package updater; Android decides whether a self-update needs user action. */
object UpdateService {
    private const val MAX_MANIFEST = 16_384
    private const val MAX_APK = 100L * 1024L * 1024L
    private const val APK_NAME = "ham-update.apk"
    private const val APK_MIME = "application/vnd.android.package-archive"

    fun shouldAutoCheck(context: Context): Boolean = context.packageName == UpdatePolicy.PACKAGE

    suspend fun check(context: Context, manual: Boolean): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!shouldAutoCheck(context)) {
            return@withContext UpdateCheckResult(if (manual) "This build is installed manually." else "")
        }
        cleanupObsoleteDownload(context)
        try {
            val connection = open(UpdatePolicy.FEED_URL, 8_000)
            try {
                when (connection.responseCode) {
                    404 -> UpdateCheckResult(if (manual) "${BuildConfig.APP_NAME} update information is not available yet." else "")
                    200 -> {
                        val bytes = ByteArrayOutputStream()
                        connection.inputStream.use { input ->
                            val buffer = ByteArray(4096)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                require(bytes.size() + count <= MAX_MANIFEST) { "Update information is too large." }
                                bytes.write(buffer, 0, count)
                            }
                        }
                        val json = JSONObject(bytes.toString(Charsets.UTF_8.name()))
                        val update = AvailableUpdate(
                            json.getInt("versionCode"), json.getString("versionName"),
                            json.getString("apkUrl"), json.getString("sha256"),
                            json.getInt("minSdk"), json.optString("releaseNotes").take(240),
                        )
                        require(UpdatePolicy.validMetadata(json.getString("packageName"),
                            json.getString("channel"), update.versionCode, update.versionName,
                            update.minSdk, update.apkUrl, update.sha256) &&
                            context.packageName == UpdatePolicy.PACKAGE) { "Invalid ${BuildConfig.APP_NAME} update information." }
                        if (!UpdatePolicy.compatibleAndroid(update.minSdk, Build.VERSION.SDK_INT))
                            return@withContext UpdateCheckResult(if (manual) "This update needs a newer Android version." else "")
                        if (update.versionCode <= BuildConfig.VERSION_CODE) UpdateCheckResult("${BuildConfig.APP_NAME} is up to date.")
                        else UpdateCheckResult("${BuildConfig.APP_NAME} ${update.versionName} is available.", update)
                    }
                    else -> throw IllegalStateException("Update check returned ${connection.responseCode}.")
                }
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            UpdateCheckResult(if (manual) "Could not check updates. Try again." else "")
        }
    }

    fun later(context: Context, update: AvailableUpdate) = Unit

    @Suppress("DEPRECATION")
    private fun cleanupObsoleteDownload(context: Context) {
        val file = File(context.cacheDir, "updates/$APK_NAME")
        if (!file.isFile) return
        val packageInfo = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
        val code = packageInfo?.let { if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong() }
        if (code == null || code <= BuildConfig.VERSION_CODE ||
            System.currentTimeMillis() - file.lastModified() > 7L * 24L * 60L * 60L * 1000L) file.delete()
    }

    suspend fun downloadAndVerify(context: Context, update: AvailableUpdate, onProgress: (Int) -> Unit): File =
        withContext(Dispatchers.IO) {
            require(UpdatePolicy.validApkUrl(update.apkUrl) && UpdatePolicy.validSha256(update.sha256)) {
                "The update address or checksum is invalid."
            }
            require(update.versionCode > BuildConfig.VERSION_CODE) { "This update is not newer than ${BuildConfig.APP_NAME}." }
            require(UpdatePolicy.compatibleAndroid(update.minSdk, Build.VERSION.SDK_INT)) { "This update needs a newer Android version." }
            val folder = File(context.cacheDir, "updates")
            require(folder.isDirectory || folder.mkdirs()) { "Could not prepare the update folder." }
            val temporary = File(folder, "$APK_NAME.part")
            val target = File(folder, APK_NAME)
            temporary.delete()
            target.delete()
            try {
                val connection = open(update.apkUrl, 30_000)
                try {
                    require(connection.responseCode == 200) { "Could not download the update (${connection.responseCode})." }
                    val expected = connection.contentLengthLong
                    require(expected <= MAX_APK) { "The update file is too large." }
                    val digest = MessageDigest.getInstance("SHA-256")
                    var total = 0L
                    var lastProgress = -1
                    connection.inputStream.use { input ->
                        FileOutputStream(temporary).use { output ->
                            val buffer = ByteArray(65_536)
                            while (true) {
                                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= MAX_APK) { "The update file is too large." }
                                output.write(buffer, 0, count)
                                digest.update(buffer, 0, count)
                                if (expected > 0) {
                                    val progress = (total * 100 / expected).toInt().coerceIn(0, 100)
                                    if (progress != lastProgress) {
                                        lastProgress = progress
                                        withContext(Dispatchers.Main) { onProgress(progress) }
                                    }
                                }
                            }
                        }
                    }
                    require(total >= 100_000 && (expected < 0 || total == expected)) { "The update download was incomplete." }
                    val actual = digest.digest().joinToString("") { "%02x".format(it) }
                    require(UpdatePolicy.checksumMatches(update.sha256, actual)) { "The update checksum did not match." }
                } finally {
                    connection.disconnect()
                }
                // Keep the final filename stable for package verification and either
                // Android installation path after the SHA-256 check has passed.
                require(temporary.renameTo(target)) { "Could not save the verified update." }
                verifyPackage(context, target, update)
                withContext(Dispatchers.Main) { onProgress(100) }
                target
            } catch (error: Exception) {
                temporary.delete()
                target.delete()
                throw error
            }
        }

    fun canInstall(context: Context): Boolean = Build.VERSION.SDK_INT >= 26 &&
        context.packageManager.canRequestPackageInstalls()

    /** Hand a checksum, package and signer verified APK to Android's self-update API. */
    @RequiresApi(31)
    fun commitSelfUpdate(context: Context, file: File, update: AvailableUpdate) {
        require(Build.VERSION.SDK_INT >= 31 && canInstall(context)) { "Automatic installation is unavailable." }
        val folder = File(context.cacheDir, "updates").canonicalFile
        require(file.canonicalFile.parentFile == folder && file.name == APK_NAME && file.isFile) {
            "The verified update file is missing."
        }
        verifyPackage(context, file, update)
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(file.length())
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                    session.fsync(output)
                }
                val callback = Intent(context, UpdateInstallReceiver::class.java).apply {
                    putExtra(UpdateInstallReceiver.EXTRA_SESSION, sessionId)
                    putExtra(UpdateInstallReceiver.EXTRA_VERSION, update.versionCode)
                }
                val receiver = PendingIntent.getBroadcast(context, sessionId, callback,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
                session.commit(receiver.intentSender)
            }
        } catch (error: Exception) {
            runCatching { installer.abandonSession(sessionId) }
            throw error
        }
    }

    fun permissionIntent(context: Context): Intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"))

    fun installerIntent(context: Context, file: File): Intent {
        val folder = File(context.cacheDir, "updates").canonicalFile
        require(file.canonicalFile.parentFile == folder && file.name == APK_NAME && file.isFile) {
            "The verified update file is missing."
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        return Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
            setDataAndType(uri, APK_MIME)
            clipData = ClipData.newRawUri("${BuildConfig.APP_NAME} update", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun open(url: String, readTimeout: Int): HttpsURLConnection =
        (URL(url).openConnection() as HttpsURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 8_000
            this.readTimeout = readTimeout
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("Accept", if (url.endsWith(".json")) "application/json" else APK_MIME)
        }

    @Suppress("DEPRECATION")
    private fun verifyPackage(context: Context, file: File, update: AvailableUpdate) {
        val manager = context.packageManager
        // Some Android 9 package parsers omit archive SigningInfo even for a valid APK.
        val flags = if (Build.VERSION.SDK_INT >= 28)
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        else PackageManager.GET_SIGNATURES
        val candidate = manager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: throw IllegalStateException("The downloaded file is not a valid Android app.")
        val installed = manager.getPackageInfo(context.packageName, flags)
        val code = if (Build.VERSION.SDK_INT >= 28) candidate.longVersionCode else candidate.versionCode.toLong()
        val installedCode = if (Build.VERSION.SDK_INT >= 28) installed.longVersionCode else installed.versionCode.toLong()
        require(candidate.packageName == context.packageName && candidate.versionName == update.versionName &&
            code == update.versionCode.toLong() && code > installedCode) {
            "The downloaded app identity or version does not match the update."
        }
        require(candidate.applicationInfo?.minSdkVersion == update.minSdk &&
            UpdatePolicy.compatibleAndroid(update.minSdk, Build.VERSION.SDK_INT)) {
            "The downloaded app needs an incompatible Android version." }
        val oldSigner = signer(installed)
        val newSigner = signer(candidate)
        require(UpdatePolicy.sameSigner(oldSigner, newSigner)) {
            "The update is not signed by ${BuildConfig.APP_NAME}'s installed signing identity."
        }
    }

    @Suppress("DEPRECATION")
    private fun signer(info: PackageInfo): ByteArray? =
        (if (Build.VERSION.SDK_INT >= 28)
            info.signingInfo?.apkContentsSigners?.takeIf { it.isNotEmpty() } ?: info.signatures
        else info.signatures)
            ?.singleOrNull()?.toByteArray()
}
