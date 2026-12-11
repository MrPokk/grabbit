package com.grabbit.ui.queue

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabbit.R
import com.grabbit.core.MimeTypes
import com.grabbit.data.download.DownloadTask
import com.grabbit.data.download.MediaType
import com.grabbit.ui.components.DeleteConfirmationDialog
import com.grabbit.ui.components.DeleteMode
import com.grabbit.ui.components.EmptyState
import com.grabbit.ui.components.ListItemTransition
import com.grabbit.ui.components.Material3MenuGroup
import com.grabbit.ui.components.Material3MenuItemData
import com.grabbit.ui.components.openSavedFile
import com.grabbit.ui.components.shareSavedFile
import com.grabbit.ui.components.showSavedFileInFolder
import com.grabbit.ui.theme.Dimens

private val QueueSmallIconButtonSize = Dimens.iconButton - Dimens.md

@Composable
fun QueueScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onCollapse: (() -> Unit)? = null,
    viewModel: QueueViewModel = hiltViewModel(),
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<Pair<DownloadTask, DeleteMode>?>(null) }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeMessage()
        }
    }

    Column(modifier.fillMaxSize()) {
        BackHandler(enabled = onCollapse != null) {
            onCollapse?.invoke()
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.md, top = Dimens.xxs, end = Dimens.md, bottom = Dimens.xxs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val leadingAction = onCollapse ?: onBack
            IconButton(
                onClick = leadingAction,
                modifier = Modifier.size(QueueSmallIconButtonSize),
            ) {
                if (onCollapse == null) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                } else {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        modifier = Modifier.size(Dimens.iconSm),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tasks.any { it.status.isFinished }) {
                    IconButton(
                        onClick = viewModel::clearFinished,
                        modifier = Modifier.size(QueueSmallIconButtonSize),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.action_clear_finished),
                            modifier = Modifier.size(Dimens.iconSm),
                        )
                    }
                }
            }
        }

        if (tasks.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.DownloadDone,
                title = stringResource(R.string.queue_empty_title),
                body = stringResource(R.string.queue_empty_body),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = Dimens.md,
                        end = Dimens.md,
                        top = Dimens.xxs,
                        bottom = Dimens.xl,
                    ),
                verticalArrangement = Arrangement.spacedBy(Dimens.xs),
            ) {
                items(tasks, key = { it.id }) { task ->
                    ListItemTransition {
                        TaskCard(
                            task = task,
                            callbacks =
                                TaskCallbacks(
                                    onPause = { viewModel.pause(task.id) },
                                    onResume = { viewModel.resume(task.id) },
                                    onCancel = { viewModel.cancel(task.id) },
                                    onRetry = { viewModel.retry(task.id) },
                                    onRemove = { viewModel.remove(task.id) },
                                    onOpen = {
                                        task.savedUri?.let { uri -> openSavedFile(context, uri, task.mimeType()) }
                                    },
                                    onShowInFolder = {
                                        task.savedUri?.let { uri -> showSavedFileInFolder(context, uri) }
                                    },
                                    onShare = {
                                        task.savedUri?.let { uri ->
                                            shareSavedFile(context, uri, task.fileName, task.mimeType())
                                        }
                                    },
                                    onRedownload = { viewModel.downloadAgain(task) },
                                    onDelete = { pendingDelete = task to DeleteMode.DELETE_FILE },
                                ),
                        )
                    }
                }
                item(key = "settings") {
                    Material3MenuGroup(
                        items =
                            listOf(
                                Material3MenuItemData(
                                    icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                    title = { Text(stringResource(R.string.action_open_settings)) },
                                    onClick = onOpenSettings,
                                    cardColors =
                                        CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        ),
                                ),
                            ),
                    )
                }
            }
        }
    }

    val pending = pendingDelete
    DeleteConfirmationDialog(
        expanded = pending != null,
        mode = pending?.second ?: DeleteMode.REMOVE,
        onConfirm = {
            if (pending != null) {
                val (task, mode) = pending
                when (mode) {
                    DeleteMode.REMOVE -> viewModel.remove(task.id)
                    DeleteMode.DELETE_FILE -> viewModel.deleteFromDevice(task)
                }
            }
            pendingDelete = null
        },
        onDismiss = { pendingDelete = null },
    )
}

private fun DownloadTask.mimeType(): String {
    val extension =
        fileName
            ?.substringAfterLast('.', "")
            ?.takeIf { it.isNotEmpty() }
            ?: if (options.mediaType == MediaType.AUDIO) options.audioFormat else options.container
    return MimeTypes.forExt(extension)
}
