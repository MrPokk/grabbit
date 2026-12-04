package com.grabbit

import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import com.grabbit.core.AppLog
import com.grabbit.core.AppUpdate
import com.grabbit.core.FetchTrace
import com.grabbit.core.Timing
import com.grabbit.core.suspendRunCatching
import com.grabbit.data.newpipe.NewPipeEngine
import com.grabbit.data.settings.SettingsRepository
import com.grabbit.data.update.AppUpdateCheck
import com.grabbit.data.update.AppUpdateInfo
import com.grabbit.data.update.AppUpdateSource
import com.grabbit.data.ytdlp.YtDlpEngine
import com.grabbit.service.DownloadNotificationManager
import com.grabbit.service.DownloadService
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "GrabbitApp"
private const val CRASH_TAG = "GrabbitCrash"

@HiltAndroidApp
class GrabbitApp : Application() {
    @Inject
    lateinit var ytDlp: YtDlpEngine

    @Inject
    lateinit var newPipe: NewPipeEngine

    @Inject
    lateinit var settings: SettingsRepository

    @Inject
    lateinit var appUpdateSource: AppUpdateSource

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        installCrashLogger()
        DownloadService.createChannels(this)

        appScope.launch {
            val startedAt = FetchTrace.startedAt()
            suspendRunCatching { ytDlp.ensureInitialized() }
                .onFailure { e -> AppLog.e(TAG, "yt-dlp initialization failed", e) }
            AppLog.d(TAG) { "yt-dlp/ffmpeg warm-up finished in ${FetchTrace.sinceMs(startedAt)}ms" }
        }
        appScope.launch {
            val startedAt = FetchTrace.startedAt()
            suspendRunCatching { newPipe.ensureInitialized() }
                .onFailure { e -> AppLog.e(TAG, "NewPipe initialization failed", e) }
            AppLog.d(TAG) { "NewPipe warm-up finished in ${FetchTrace.sinceMs(startedAt)}ms" }
        }
        appScope.launch { autoUpdateIfDue() }
        appScope.launch { appUpdateCheckIfDue() }
    }

    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler() ?: return
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            AppLog.e(CRASH_TAG, "Uncaught exception on ${thread.name}", throwable)
            previous.uncaughtException(thread, throwable)
        }
    }

    private suspend fun autoUpdateIfDue() {
        val current = settings.current()
        if (!current.autoCheckUpdates) return
        val sinceLastCheck = System.currentTimeMillis() - current.lastUpdateCheck
        if (sinceLastCheck < Timing.UPDATE_CHECK_INTERVAL.inWholeMilliseconds) return
        suspendRunCatching { ytDlp.update() }
            .onFailure { e -> AppLog.e(TAG, "yt-dlp auto-update failed", e) }
    }

    /** App self-update check on launch; posts a notification when a newer release exists. */
    private suspend fun appUpdateCheckIfDue() {
        val current = settings.current()
        if (!current.autoCheckUpdates) return
        val sinceLastCheck = System.currentTimeMillis() - current.lastAppUpdateCheck
        if (sinceLastCheck < Timing.UPDATE_CHECK_INTERVAL.inWholeMilliseconds) return
        val result =
            suspendRunCatching { appUpdateSource.checkForUpdate(BuildConfig.VERSION_NAME) }
                .onFailure { e -> AppLog.e(TAG, "app update check failed", e) }
                .getOrNull()
        settings.setLastAppUpdateCheck(System.currentTimeMillis())
        if (result is AppUpdateCheck.UpdateAvailable) postAppUpdateNotification(result.info)
    }

    private fun postAppUpdateNotification(info: AppUpdateInfo) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent =
            PendingIntent.getActivity(
                this,
                NOTIFICATION_REQUEST_CODE,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val notification =
            NotificationCompat
                .Builder(this, DownloadNotificationManager.CHANNEL_UPDATES)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.update_app_title))
                .setContentText(getString(R.string.update_app_available, info.version.toString()))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
        try {
            getSystemService(NotificationManager::class.java).notify(AppUpdate.NOTIFICATION_ID_APP_UPDATE, notification)
        } catch (e: SecurityException) {
            // POST_NOTIFICATIONS not granted; nothing to show.
            AppLog.e(TAG, "could not post app-update notification", e)
        }
    }

    private companion object {
        const val NOTIFICATION_REQUEST_CODE = 1
    }
}
