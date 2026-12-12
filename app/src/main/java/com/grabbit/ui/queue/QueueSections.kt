@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.grabbit.ui.queue

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.grabbit.R
import com.grabbit.core.Formatters
import com.grabbit.core.UiValues
import com.grabbit.data.download.DownloadTask
import com.grabbit.data.download.TaskStatus
import com.grabbit.ui.components.DownloadActionsCallbacks
import com.grabbit.ui.components.DownloadActionsMenu
import com.grabbit.ui.components.Thumbnail
import com.grabbit.ui.components.WordTruncatedText
import com.grabbit.ui.components.insetRoundedCombinedClickable
import com.grabbit.ui.components.rememberGrabbitHaptics
import com.grabbit.ui.theme.ComponentShapes
import com.grabbit.ui.theme.Dimens
import com.grabbit.ui.theme.Motion
import kotlinx.coroutines.delay

private val TaskThumbnailWidth = 88.dp
private val QueueProminentActionIconSize = Dimens.iconSm + Dimens.xxs

private const val TASK_TITLE_MAX_LINES = 2

internal data class TaskCallbacks(
    val onPause: () -> Unit,
    val onResume: () -> Unit,
    val onCancel: () -> Unit,
    val onRetry: () -> Unit,
    val onRemove: () -> Unit,
    val onOpen: () -> Unit,
    val onShowInFolder: () -> Unit,
    val onShare: () -> Unit,
    val onRedownload: () -> Unit,
    val onDelete: () -> Unit,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TaskCard(
    task: DownloadTask,
    callbacks: TaskCallbacks,
) {
    val resources = LocalResources.current
    var menuOpen by remember { mutableStateOf(false) }
    val canOpen = task.status == TaskStatus.COMPLETED && task.savedUri != null

    var pulse by remember { mutableStateOf(false) }
    var prevStatus by remember { mutableStateOf<TaskStatus?>(null) }
    LaunchedEffect(task.status) {
        val justBecameTerminal =
            prevStatus != null && task.status.isFinished && task.status != prevStatus
        prevStatus = task.status
        if (justBecameTerminal) {
            pulse = true
            delay(Motion.TerminalFeedbackHoldMs.toLong())
            pulse = false
        }
    }
    val popScale by animateFloatAsState(
        targetValue = if (pulse) Motion.TerminalPopScale else 1f,
        animationSpec = Motion.PressSpec,
        label = "taskTerminalPop",
    )

    val statusColor by animateColorAsState(
        targetValue =
            if (task.status == TaskStatus.FAILED) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        animationSpec = Motion.StatusColorSpec,
        label = "taskStatusColor",
    )
    val cardColor by animateColorAsState(
        targetValue =
            if (task.status == TaskStatus.FAILED) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = Motion.StatusColorSpec,
        label = "taskCardColor",
    )
    val haptic = rememberGrabbitHaptics()
    val openMenu = { menuOpen = true }
    val onMore = if (canOpen) openMenu else null
    val cardModifier =
        Modifier
            .fillMaxWidth()
            .clip(ComponentShapes.CardShape)
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
            }.then(
                if (canOpen) {
                    Modifier.insetRoundedCombinedClickable(
                        shape = ComponentShapes.CardShape,
                        onClick = {
                            haptic.press()
                            openMenu()
                        },
                        onLongClick = {
                            haptic.longPress()
                            menuOpen = false
                            callbacks.onShare()
                        },
                    )
                } else {
                    Modifier
                },
            )

    Box {
        Card(
            modifier = cardModifier,
            shape = ComponentShapes.CardShape,
            colors = CardDefaults.cardColors(containerColor = cardColor),
        ) {
            Column(Modifier.padding(Dimens.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Thumbnail(
                        url = task.thumbnail,
                        modifier =
                            Modifier
                                .width(TaskThumbnailWidth)
                                .aspectRatio(UiValues.THUMBNAIL_ASPECT_RATIO),
                        shape = ComponentShapes.SmallThumbnailShape,
                    )
                    Spacer(Modifier.width(Dimens.sm))
                    Column(Modifier.weight(1f)) {
                        WordTruncatedText(
                            text = task.title,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                            maxLines = TASK_TITLE_MAX_LINES,
                        )
                        Spacer(Modifier.height(Dimens.xxs))
                        Crossfade(
                            targetState = task.status,
                            animationSpec = Motion.StatusChangeSpec,
                            label = "taskStatusText",
                        ) { status ->
                            Text(
                                text = statusText(status),
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor,
                            )
                        }
                    }
                }

                if (task.status.isActive || task.status == TaskStatus.PAUSED) {
                    TaskProgressRow(task = task)
                }

                Spacer(Modifier.height(Dimens.sm))
                Crossfade(
                    targetState = task.status,
                    animationSpec = Motion.StatusChangeSpec,
                    label = "taskActions",
                ) { status ->
                    TaskActions(
                        task = task.copy(status = status),
                        callbacks = callbacks,
                        onMore = onMore,
                    )
                }

                TaskCardFooter(task = task)
            }
        }
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = -Dimens.sm, y = Dimens.sm)
                    .size(Dimens.iconButton),
        ) {
            DownloadActionsMenu(
                expanded = menuOpen && canOpen,
                onDismiss = { menuOpen = false },
                callbacks =
                    DownloadActionsCallbacks(
                        onOpen = callbacks.onOpen,
                        onShowInFolder = callbacks.onShowInFolder,
                        onShare = callbacks.onShare,
                        onRedownload = callbacks.onRedownload,
                        onRemove = callbacks.onRemove,
                        onDelete = callbacks.onDelete,
                    ),
            )
        }
    }
}

@Composable
private fun TaskCardFooter(task: DownloadTask) {
    val resources = LocalResources.current
    if (task.status == TaskStatus.COMPLETED) {
        task.fileName?.let { name ->
            Spacer(Modifier.height(Dimens.xxs))
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }

    if (task.sizeBytes > 0L) {
        Spacer(Modifier.height(Dimens.xxs))
        Text(
            text = Formatters.bytes(resources, task.sizeBytes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (task.status == TaskStatus.FAILED && task.error != null) {
        Spacer(Modifier.height(Dimens.xxs))
        Text(
            text = stringResource(task.error.messageRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun TaskProgressRow(task: DownloadTask) {
    Spacer(Modifier.height(Dimens.xs))
    AnimatedTaskProgress(
        progress = task.progress,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(Dimens.xxs))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                stringResource(
                    R.string.queue_progress_percent,
                    Formatters.percent(task.progress),
                ),
            style = MaterialTheme.typography.labelMedium,
        )
        ProgressMeta(
            speed = task.speed,
            etaText = task.etaSeconds?.let { eta -> stringResource(R.string.eta_label, Formatters.duration(eta)) },
        )
    }
}

@Composable
private fun ProgressMeta(
    speed: String?,
    etaText: String?,
) {
    val details =
        when {
            speed != null && etaText != null ->
                stringResource(R.string.status_downloading_details, speed, etaText)
            speed != null -> speed
            else -> etaText
        } ?: return
    Text(text = details, style = MaterialTheme.typography.labelMedium)
}

@Composable
internal fun TaskActions(
    task: DownloadTask,
    callbacks: TaskCallbacks,
    onMore: (() -> Unit)?,
) {
    val haptic = rememberGrabbitHaptics()

    fun click(action: () -> Unit): () -> Unit =
        {
            haptic.press()
            action()
        }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        when (task.status) {
            TaskStatus.QUEUED, TaskStatus.PREPARING, TaskStatus.DOWNLOADING, TaskStatus.SAVING -> {
                QueueMenuActionButton(
                    icon = Icons.Rounded.Pause,
                    title = stringResource(R.string.action_pause),
                    onClick = click(callbacks.onPause),
                    modifier = Modifier.weight(1f),
                    shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                    prominent = true,
                )
                QueueMenuActionButton(
                    icon = Icons.Rounded.Close,
                    title = stringResource(R.string.action_cancel),
                    onClick = click(callbacks.onCancel),
                    modifier = Modifier.weight(1f),
                    shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                    prominent = true,
                )
            }

            TaskStatus.PAUSED -> {
                QueueMenuActionButton(
                    icon = Icons.Rounded.PlayArrow,
                    title = stringResource(R.string.action_resume),
                    onClick = click(callbacks.onResume),
                    modifier = Modifier.weight(1f),
                    shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                )
                QueueMenuActionButton(
                    icon = Icons.Rounded.Close,
                    title = stringResource(R.string.action_cancel),
                    onClick = click(callbacks.onCancel),
                    modifier = Modifier.weight(1f),
                    shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                    prominent = true,
                )
            }

            TaskStatus.FAILED -> {
                QueueMenuActionButton(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.action_retry),
                    onClick = click(callbacks.onRetry),
                    modifier = Modifier.weight(1f),
                    shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                )
                QueueMenuActionButton(
                    icon = Icons.Rounded.Close,
                    title = stringResource(R.string.action_remove),
                    onClick = click(callbacks.onRemove),
                    modifier = Modifier.weight(1f),
                    shape = ButtonGroupDefaults.connectedTrailingButtonShape,
                )
            }

            TaskStatus.COMPLETED, TaskStatus.CANCELLED -> {
                if (onMore != null) {
                    QueueMenuActionButton(
                        icon = Icons.Rounded.MoreVert,
                        title = stringResource(R.string.cd_more),
                        onClick = click(onMore),
                        modifier = Modifier.weight(1f),
                        shape = ButtonGroupDefaults.connectedLeadingButtonShape,
                    )
                }
                QueueMenuActionButton(
                    icon = Icons.Rounded.Close,
                    title = stringResource(R.string.action_remove),
                    onClick = click(callbacks.onRemove),
                    modifier = Modifier.weight(1f),
                    shape =
                        if (onMore == null) {
                            ComponentShapes.MenuGroupShape
                        } else {
                            ButtonGroupDefaults.connectedTrailingButtonShape
                        },
                )
            }
        }
    }
}

@Composable
private fun QueueMenuActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = ComponentShapes.MenuGroupShape,
    prominent: Boolean = false,
) {
    Surface(
        shape = shape,
        color =
            if (prominent) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        contentColor =
            if (prominent) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        modifier = modifier.clip(shape).clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.sm, vertical = Dimens.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(if (prominent) QueueProminentActionIconSize else Dimens.iconSm),
            )
            Spacer(Modifier.width(Dimens.xxs))
            Text(
                text = title,
                style = if (prominent) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun statusText(status: TaskStatus): String =
    when (status) {
        TaskStatus.QUEUED -> stringResource(R.string.status_queued)
        TaskStatus.PREPARING -> stringResource(R.string.status_preparing)
        TaskStatus.DOWNLOADING -> stringResource(R.string.status_downloading)

        TaskStatus.SAVING -> stringResource(R.string.status_saving)
        TaskStatus.COMPLETED -> stringResource(R.string.status_completed)
        TaskStatus.PAUSED -> stringResource(R.string.status_paused)
        TaskStatus.CANCELLED -> stringResource(R.string.status_cancelled)
        TaskStatus.FAILED -> stringResource(R.string.status_failed)
    }

@Composable
private fun AnimatedTaskProgress(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = Motion.ProgressChangeSpec,
        label = "taskProgress",
    )
    LinearProgressIndicator(
        progress = { animatedProgress },
        modifier = modifier,
    )
}
