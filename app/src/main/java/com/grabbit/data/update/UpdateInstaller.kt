package com.grabbit.data.update

/**
 * Installs a downloaded update.
 *
 * Separated from [AppUpdateSource] so a store backend can swap the install mechanism
 * (e.g. Google Play `AppUpdateManager.startUpdateFlow`) without changing update checking.
 */
interface UpdateInstaller {
    /** Downloads the update package and starts installation. The system always asks the user to confirm. */
    suspend fun install(update: AppUpdateInfo): Result<Unit>

    /** Whether this app is currently allowed to request package installation. */
    fun canRequestInstalls(): Boolean

    /** Opens system settings where the user can allow installs from this app. */
    fun openInstallPermissionSettings()
}
