package com.grabbit.data.update

import android.os.Build
import com.grabbit.core.AppLog
import com.grabbit.core.AppUpdate
import com.grabbit.core.SemanticVersion
import com.grabbit.core.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private const val TAG = "GitHubReleasesUpdateSource"

/** [AppUpdateSource] backed by the GitHub Releases API (`GET /releases/latest`, canonical release form). */
class GitHubReleasesUpdateSource(
    private val client: OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(AppUpdate.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(AppUpdate.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build(),
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val supportedAbis: List<String> = Build.SUPPORTED_ABIS.toList(),
    private val apiBaseUrl: String = AppUpdate.GITHUB_API_BASE,
    private val latestReleasePath: String = AppUpdate.LATEST_RELEASE_PATH,
) : AppUpdateSource {
    override suspend fun checkForUpdate(currentVersion: String): AppUpdateCheck =
        withContext(Dispatchers.IO) {
            suspendRunCatching { fetchLatestRelease() }
                .fold(
                    onSuccess = { release -> release.toCheck(currentVersion) },
                    onFailure = { e ->
                        AppLog.e(TAG, "app update check failed", e)
                        AppUpdateCheck.CheckFailed(e.message)
                    },
                )
        }

    private fun fetchLatestRelease(): GitHubRelease {
        val request =
            Request
                .Builder()
                .url(apiBaseUrl + latestReleasePath)
                .header("Accept", "application/vnd.github+json")
                .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("GitHub API HTTP ${response.code}")
            val body = response.body?.string() ?: error("empty GitHub API response")
            return json.decodeFromString(GitHubRelease.serializer(), body)
        }
    }

    private fun GitHubRelease.toCheck(currentVersion: String): AppUpdateCheck {
        val latest = SemanticVersion.parse(tagName)
        val current = SemanticVersion.parse(currentVersion)
        if (draft || prerelease) return AppUpdateCheck.UpToDate
        if (latest == null || current == null || latest <= current) return AppUpdateCheck.UpToDate
        val assets = assets.map { it.toDomain() }
        return AppUpdateCheck.UpdateAvailable(
            AppUpdateInfo(
                version = latest,
                tagName = tagName,
                title = name.ifBlank { tagName },
                notes = body.orEmpty(),
                releaseUrl = htmlUrl,
                asset = selectAsset(assets, supportedAbis),
                checksumsAsset = assets.firstOrNull { it.name == AppUpdate.SHA256SUMS_ASSET_NAME },
            ),
        )
    }

    @Serializable
    private data class GitHubRelease(
        @SerialName("tag_name") val tagName: String,
        val name: String = "",
        val body: String? = null,
        @SerialName("html_url") val htmlUrl: String = "",
        val draft: Boolean = false,
        val prerelease: Boolean = false,
        val assets: List<GitHubAsset> = emptyList(),
    )

    @Serializable
    private data class GitHubAsset(
        val name: String,
        @SerialName("browser_download_url") val browserDownloadUrl: String,
        val size: Long = 0L,
    ) {
        fun toDomain(): AppReleaseAsset =
            AppReleaseAsset(name = name, downloadUrl = browserDownloadUrl, sizeBytes = size)
    }
}

/** Picks `grabbit-<abi>-release.apk` for the first supported ABI, else `grabbit-universal-release.apk`. */
internal fun selectAsset(
    assets: List<AppReleaseAsset>,
    supportedAbis: List<String>,
): AppReleaseAsset? {
    supportedAbis.forEach { abi ->
        val match = assets.firstOrNull { it.name == AppUpdate.ASSET_PREFIX + abi + AppUpdate.ASSET_SUFFIX }
        if (match != null) return match
    }
    return assets.firstOrNull { it.name == AppUpdate.UNIVERSAL_ASSET_NAME }
}
