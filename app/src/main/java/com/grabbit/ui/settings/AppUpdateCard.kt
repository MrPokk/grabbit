package com.grabbit.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabbit.R
import com.grabbit.core.AppLog
import com.grabbit.data.update.AppUpdateCheck
import com.grabbit.ui.theme.Dimens

private const val TAG = "AppUpdateContent"
private val ProgressStrokeWidth = 2.dp

/** App self-update controls; merged into the updates block, info + buttons on the right like the yt-dlp row. */
@Composable
internal fun AppUpdateContent(viewModel: AppUpdateViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val available = state.check as? AppUpdateCheck.UpdateAvailable

    Column(Modifier.fillMaxWidth().padding(Dimens.md)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
            Spacer(Modifier.width(Dimens.sm))
            Text(
                text = stringResource(R.string.update_app_title),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(R.string.update_app_current_version, viewModel.appVersion),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
                when (val check = state.check) {
                    null -> Unit
                    AppUpdateCheck.UpToDate ->
                        Text(
                            text = stringResource(R.string.update_app_up_to_date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                    is AppUpdateCheck.CheckFailed ->
                        Text(
                            text = stringResource(R.string.update_app_failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.End,
                        )
                    is AppUpdateCheck.UpdateAvailable ->
                        Text(
                            text = stringResource(R.string.update_app_available, check.info.version.toString()),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.End,
                        )
                }
                Spacer(Modifier.height(Dimens.xs))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.checking || state.downloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Dimens.iconSm),
                            strokeWidth = ProgressStrokeWidth,
                        )
                        Spacer(Modifier.width(Dimens.xs))
                    }
                    Button(
                        onClick = { viewModel.check() },
                        enabled = !state.checking && !state.downloading,
                    ) {
                        Text(stringResource(if (state.checking) R.string.update_checking else R.string.update_check))
                    }
                    if (available != null) {
                        Spacer(Modifier.width(Dimens.xs))
                        if (available.info.asset != null) {
                            Button(onClick = viewModel::updateApp, enabled = !state.downloading) {
                                Text(
                                    stringResource(
                                        if (state.downloading) R.string.update_downloading else R.string.update_app_now,
                                    ),
                                )
                            }
                        }
                        TextButton(onClick = { openUrl(context, available.info.releaseUrl) }) {
                            Text(stringResource(R.string.update_open_release))
                        }
                    }
                }
            }
        }

        val notes = available?.info?.notes
        if (!notes.isNullOrBlank()) {
            Spacer(Modifier.height(Dimens.xs))
            Text(
                text = notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.installPermissionRequired) {
            Spacer(Modifier.height(Dimens.xs))
            Text(
                text = stringResource(R.string.update_unknown_sources),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = viewModel::openInstallPermissionSettings) {
                Text(stringResource(R.string.update_unknown_sources_open))
            }
        }

        state.errorRes?.let { errorRes ->
            Spacer(Modifier.height(Dimens.xs))
            Text(
                text = stringResource(errorRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

private fun openUrl(
    context: Context,
    url: String,
) {
    if (url.isBlank()) return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        AppLog.e(TAG, "could not open release URL", e)
    }
}
