package com.grabbit.data.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.grabbit.core.AppLog
import com.grabbit.core.AppUpdate
import com.grabbit.core.Storage
import com.grabbit.core.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

private const val TAG = "AndroidApkInstaller"

/**
 * [UpdateInstaller] for sideloading: downloads the APK to cache, verifies it, then hands it to the system installer.
 *
 * Verification (before launching install):
 * - **SHA-256** against the release `sha256sums.txt` ([AppUpdate.SHA256SUMS_ASSET_NAME], canonical release form);
 * - **signing certificate match** with the currently installed app (`PackageManager`, API-appropriate `SigningInfo`).
 *
 * The update APK must be signed with the same key; Android always asks the user to confirm.
 */
class AndroidApkInstaller(
    private val context: Context,
    private val client: OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(AppUpdate.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(AppUpdate.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            // update assets are HTTPS-only; never follow a downgrade redirect to http
            .followSslRedirects(false)
            .build(),
) : UpdateInstaller {
    override suspend fun install(update: AppUpdateInfo): Result<Unit> =
        withContext(Dispatchers.IO) {
            suspendRunCatching {
                val asset = update.asset ?: error("no installable APK asset")
                val apk = download(asset.downloadUrl, sanitizedName(asset.name))
                verifySha256(apk, asset.name, update.checksumsAsset)
                verifySignatureMatchesInstalled(apk)
                launchInstall(apk)
            }
        }

    override fun canRequestInstalls(): Boolean = context.packageManager.canRequestPackageInstalls()

    override fun openInstallPermissionSettings() {
        val intent =
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:" + context.packageName),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            AppLog.e(TAG, "could not open unknown-sources settings", e)
        }
    }

    private fun download(
        url: String,
        fileName: String,
    ): File {
        if (!url.startsWith("https://", ignoreCase = true)) {
            error("refusing non-HTTPS update download")
        }
        val dir = File(context.cacheDir, AppUpdate.UPDATE_DIR_NAME).apply { mkdirs() }
        val target = File(dir, fileName)
        val request =
            Request
                .Builder()
                .url(url)
                .header("Accept", "application/octet-stream")
                .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("download HTTP ${response.code}")
            val body = response.body ?: error("empty download response")
            target.outputStream().use { output -> body.byteStream().copyTo(output) }
        }
        return target
    }

    /** Verifies [apk] against its line in the release `sha256sums.txt`. */
    private fun verifySha256(
        apk: File,
        apkName: String,
        checksumsAsset: AppReleaseAsset?,
    ) {
        val checksumsAssetNonNull = checksumsAsset ?: error("missing ${AppUpdate.SHA256SUMS_ASSET_NAME}")
        val sums = download(checksumsAssetNonNull.downloadUrl, checksumsAssetNonNull.name).readText()
        val expected = parseSha256Sums(sums)[apkName] ?: error("no checksum for $apkName")
        val actual = sha256Hex(apk)
        // constant-time compare of hex digests
        val actualBytes = actual.lowercase().toByteArray(Charsets.UTF_8)
        val expectedBytes = expected.lowercase().toByteArray(Charsets.UTF_8)
        if (!MessageDigest.isEqual(actualBytes, expectedBytes)) error("SHA-256 mismatch for $apkName")
    }

    private fun sha256Hex(file: File): String =
        file.inputStream().use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(Storage.COPY_BUFFER_BYTES)
            var read = input.read(buffer)
            while (read >= 0) {
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }

    /** Rejects an APK whose signing certificate differs from the installed app. */
    private fun verifySignatureMatchesInstalled(apk: File) {
        val pm = context.packageManager
        val signingFlags = signingFlags()
        val archive = pm.getPackageArchiveInfo(apk.absolutePath, signingFlags) ?: error("cannot read APK signature")
        val installed = pm.getPackageInfo(context.packageName, signingFlags)
        val archiveCerts = certHashes(archive)
        val installedCerts = certHashes(installed)
        if (archiveCerts.isEmpty() || installedCerts.isEmpty()) error("could not read signing certificate")
        if (archiveCerts != installedCerts) error("APK signing certificate does not match installed app")
    }

    private fun signingFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            // API 26-27 lacks SigningInfo; GET_SIGNATURES is the only option.
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

    private fun certHashes(info: PackageInfo): Set<String> {
        val signatures: Array<Signature> =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo ?: return emptySet()
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                // API 26-27 has no SigningInfo.
                @Suppress("DEPRECATION")
                info.signatures ?: emptyArray()
            }
        return signatures.map { sha256Hex(it.toByteArray()) }.toSet()
    }

    private fun launchInstall(apk: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", apk)
        val intent =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, AppUpdate.APK_MIME_TYPE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            throw IllegalStateException("no package installer available", e)
        }
    }

    private fun sanitizedName(name: String): String {
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return if (safe.isBlank()) "update.apk" else safe
    }
}

/** `<sha256-hex>  <name>` lines (canonical `sha256sums.txt`); comment/blank lines ignored. Keyed by file name. */
internal fun parseSha256Sums(content: String): Map<String, String> =
    content
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { line ->
            val sep = line.indexOfFirst { it == ' ' || it == '\t' }
            if (sep <= 0) return@mapNotNull null
            val hash = line.substring(0, sep).trim()
            val name =
                line
                    .substring(sep + 1)
                    .trim()
                    .removePrefix("*")
                    .substringAfterLast('/')
            if (hash.isEmpty() || name.isEmpty()) null else name to hash
        }.toMap()

internal fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
