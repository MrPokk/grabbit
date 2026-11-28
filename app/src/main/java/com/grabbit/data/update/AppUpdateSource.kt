package com.grabbit.data.update

/**
 * Where app updates come from.
 *
 * Implement this interface and bind it in `di.AppModule` to add another update backend.
 * The current implementation is [GitHubReleasesUpdateSource]; a store flavor can provide its own
 * [AppUpdateSource] (e.g. Google Play In-App Updates reading `AppUpdateManager`) and its own
 * [UpdateInstaller], without touching callers.
 */
interface AppUpdateSource {
    /** Returns [AppUpdateCheck.UpdateAvailable] when a release newer than [currentVersion] exists. */
    suspend fun checkForUpdate(currentVersion: String): AppUpdateCheck
}
