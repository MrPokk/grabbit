package com.grabbit.ui.history

import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.grabbit.R
import com.grabbit.core.Formatters
import com.grabbit.core.UiValues
import com.grabbit.data.db.HistoryEntity
import com.grabbit.ui.components.DeleteConfirmationDialog
import com.grabbit.ui.components.DeleteMode
import com.grabbit.ui.components.DownloadActionsCallbacks
import com.grabbit.ui.components.DownloadActionsMenu
import com.grabbit.ui.components.EmptyState
import com.grabbit.ui.components.ListItemTransition
import com.grabbit.ui.components.Thumbnail
import com.grabbit.ui.components.openSavedFile
import com.grabbit.ui.components.shareSavedFile
import com.grabbit.ui.components.showSavedFileInFolder
import com.grabbit.ui.theme.Dimens

private val HistoryThumbnailWidth = 88.dp

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<Pair<HistoryEntity, DeleteMode>?>(null) }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeMessage()
        }
    }

    Column(Modifier.fillMaxSize()) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.md, top = Dimens.md, end = Dimens.md, bottom = Dimens.xs)
                    .height(Dimens.iconLg),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Dimens.md, vertical = Dimens.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BasicTextField(
                    value = query,
                    onValueChange = viewModel::setQuery,
                    modifier = Modifier.weight(1f).padding(horizontal = Dimens.xs),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.history_search),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        inner()
                    },
                )
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setQuery("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear))
                    }
                }
            }
        }

        if (items.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.History,
                title =
                    stringResource(
                        if (query.isBlank()) R.string.history_empty_title else R.string.history_empty_search,
                    ),
                body = stringResource(R.string.history_empty_body),
            )
        } else {
            LazyColumn(
                modifier =
                    Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = Dimens.md, end = Dimens.md, bottom = Dimens.xl),
                verticalArrangement = Arrangement.spacedBy(Dimens.xs),
            ) {
                items(items, key = { it.id }) { entity ->
                    ListItemTransition {
                        HistoryRow(
                            entity = entity,
                            onOpen = { openSavedFile(context, entity.uri, entity.mimeType) },
                            onShowInFolder = { showSavedFileInFolder(context, entity.uri) },
                            onShare = {
                                shareSavedFile(context, entity.uri, entity.fileName, entity.mimeType)
                            },
                            onRedownload = { viewModel.redownload(entity) },
                            onRemove = { pendingDelete = entity to DeleteMode.REMOVE },
                            onDelete = { pendingDelete = entity to DeleteMode.DELETE_FILE },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { (entity, mode) ->
        DeleteConfirmationDialog(
            mode = mode,
            onConfirm = {
                when (mode) {
                    DeleteMode.REMOVE -> viewModel.remove(entity)
                    DeleteMode.DELETE_FILE -> viewModel.deleteFromDevice(entity)
                }
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(
    entity: HistoryEntity,
    onOpen: () -> Unit,
    onShowInFolder: () -> Unit,
    onShare: () -> Unit,
    onRedownload: () -> Unit,
    onRemove: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val relativeDate =
        remember(entity.createdAt) {
            DateUtils
                .getRelativeTimeSpanString(
                    entity.createdAt,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ).toString()
        }

    Box {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .combinedClickable(
                        onClick = onOpen,
                        onLongClick = {
                            menuOpen = false
                            onShare()
                        },
                    ).padding(horizontal = Dimens.xs, vertical = Dimens.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Thumbnail(
                url = entity.thumbnail,
                modifier =
                    Modifier
                        .width(HistoryThumbnailWidth)
                        .aspectRatio(UiValues.THUMBNAIL_ASPECT_RATIO),
            )
            Spacer(Modifier.width(Dimens.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            R.string.history_meta,
                            entity.formatLabel,
                            Formatters.bytes(context.resources, entity.sizeBytes),
                            relativeDate,
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more))
            }
        }
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = Dimens.xxs)
                    .padding(bottom = Dimens.xs)
                    .size(Dimens.iconButton),
        ) {
            DownloadActionsMenu(
                expanded = menuOpen,
                onDismiss = { menuOpen = false },
                callbacks =
                    DownloadActionsCallbacks(
                        onOpen = onOpen,
                        onShowInFolder = onShowInFolder,
                        onShare = onShare,
                        onRedownload = onRedownload,
                        onRemove = onRemove,
                        onDelete = onDelete,
                    ),
            )
        }
    }
}
