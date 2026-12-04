# Downloads

`DownloadEngine` owns the queue; `DownloadRepository` exposes it to the UI and starts the service; `DownloadService` keeps the process alive; `MediaSaver` puts the finished file where the user expects it.

## Task lifecycle

`DownloadTask` moves through `QUEUED`, `PREPARING`, `DOWNLOADING`, `SAVING`, then `COMPLETED`, `PAUSED`, `CANCELLED` or `FAILED`. `TaskStatus.isActive` and `isFinished` decide every branch; do not compare statuses by hand in a new place.

- `enqueue` appends tasks, then signals the pump. The UI never starts a download directly.
- `pump` starts queued tasks up to `concurrentDownloads`, clamped to `Limits.MIN_CONCURRENT_DOWNLOADS` and `Limits.MAX_CONCURRENT_DOWNLOADS`. It is synchronized and re-checks each task before starting it.
- `pause` halts an active task, cancels its job and its engine process unless a save is in progress. `resume` resets it to `QUEUED` with zero progress. `cancel` removes a finished task or halts an active one.
- A task paused or cancelled while `MediaSaver` is writing cannot abort the save safely: the save finishes, then its file is deleted instead of being inserted into history.
- The queue is in memory only. A process death clears it, while finished downloads remain in Room history. Do not add queue persistence without agreeing on restore behavior first.

## Running a task

1. A working directory is created under `cacheDir/downloads/<taskId>` with an `output.path` marker.
2. `buildSpec` snapshots settings into `DownloadSpec`: cookies path if the file exists, proxy if non-blank, the filename template, the custom folder, and a fresh info JSON path when the cache entry is still fresh.
3. The engine downloads and writes the final path to the marker.
4. `MediaSaver` saves the file and the engine inserts a `HistoryEntity`.
5. The working directory is deleted unless the task was paused, so a resume can continue from the engine's own partial file.

`downloadWithInfoRetry` retries once on a transient failure, and first refreshes the info JSON when the failure is an expired format URL or 403. Keep the retry bounded at one; do not turn it into a loop.

Progress is throttled by `Timing.PROGRESS_THROTTLE` before it reaches the task state, so the UI does not recompose on every yt-dlp line.

## Saving

`MediaSaver.save` picks the destination in this order:

1. A user-chosen tree URI through `DocumentFile`, when one is set.
2. `MediaStore` on Android 10 and newer.
3. Legacy storage below Android 10.

Names are sanitized by `FileName.sanitize`, and collisions are resolved by `MediaSaver.uniqueFile`. The returned `SavedFile` carries the URI, display name, MIME type and size that history and the UI use.

## Naming and options

- The default template is `%(title)s - %(uploader)s`, stored in `AppSettings`. `FilenameTemplate` is shared by both engines: a custom filename wins over the template, `%(ext)s` is appended once, slashes become `-`, blank falls back to `%(title)s`, and playlist items get a two-digit `NN - ` prefix.
- `DownloadOptions` carries media type, height cap, container, audio format and bitrate, thumbnail and metadata embedding, subtitles, SponsorBlock, the save folder and an optional filename. Optional features that only one engine implements are rejected in the router, not dropped silently.
- `AppSettings.toDownloadOptions` clamps stored values to `UiValues.BITRATES`, `VIDEO_HEIGHTS`, `CONTAINERS` and `AUDIO_FORMATS`. Keep the clamp when adding a format.

## Service and notifications

- `DownloadRepository.enqueue` and `resume` call `DownloadService.start`, which runs the queue in the foreground for `Timing.SERVICE_STOP_GRACE` after the last activity.
- Notification channels are `downloads` and `updates` in `DownloadNotificationManager.CHANNEL_*`. Notification IDs are named constants in `UiValues` and `AppUpdate`; never inline one.
- The foreground notification aggregates active tasks. A per-task failure sets `AppError` on the task and never a raw engine string.

## Queue summary

`QueueSummary` counts active, paused and failed tasks, averages progress over active ones, and stays indeterminate until some task reports progress. The bottom bar and floating overlay read it; do not recompute the summary in a composable.
