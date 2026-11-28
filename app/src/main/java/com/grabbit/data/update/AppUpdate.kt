package com.grabbit.data.update

import com.grabbit.core.SemanticVersion

/** A downloadable file attached to a release. */
data class AppReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

/** A newer release offered to the user. */
data class AppUpdateInfo(
    val version: SemanticVersion,
    val tagName: String,
    val title: String,
    val notes: String,
    val releaseUrl: String,
    /** Best asset for this device, or null when no installable package was found. */
    val asset: AppReleaseAsset?,
    /** Release `sha256sums.txt`, used to verify the downloaded APK before installing. */
    val checksumsAsset: AppReleaseAsset?,
)

/** Outcome of checking an [AppUpdateSource]. */
sealed interface AppUpdateCheck {
    data object UpToDate : AppUpdateCheck

    data class UpdateAvailable(
        val info: AppUpdateInfo,
    ) : AppUpdateCheck

    data class CheckFailed(
        val message: String?,
    ) : AppUpdateCheck
}
