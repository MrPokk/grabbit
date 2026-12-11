@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.grabbit.ui.history

import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.rememberAsyncImagePainter
import com.grabbit.R
import com.grabbit.core.Formatters
import com.grabbit.core.UiValues
import com.grabbit.data.db.HistoryEntity
import com.grabbit.ui.components.CollapsingTopAppBar
import com.grabbit.ui.components.DeleteConfirmationDialog
import com.grabbit.ui.components.DeleteMode
import com.grabbit.ui.components.DownloadActionsCallbacks
import com.grabbit.ui.components.DownloadActionsMenu
import com.grabbit.ui.components.EmptyState
import com.grabbit.ui.components.GroupedListItem
import com.grabbit.ui.components.ListItemTransition
import com.grabbit.ui.components.PhotoPagerControls
import com.grabbit.ui.components.Thumbnail
import com.grabbit.ui.components.openSavedFile
import com.grabbit.ui.components.rememberGrabbitHaptics
import com.grabbit.ui.components.shareSavedFile
import com.grabbit.ui.components.showSavedFileInFolder
import com.grabbit.ui.theme.ComponentShapes
import com.grabbit.ui.theme.Dimens
import kotlinx.coroutines.launch

private val HistoryThumbnailWidth = 56.dp

private val SearchBorderWidth = 1.dp

@Composable
private fun HistorySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    focused: Boolean,
    onFocusedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ComponentShapes.SearchExteriorCornerRadius),
        color =
            if (focused) {
                MaterialTheme.colorScheme.surfaceContainerHighest
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        border =
            androidx.compose.foundation.BorderStroke(
                SearchBorderWidth,
                if (focused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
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
                onValueChange = onQueryChange,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = Dimens.xs)
                        .onFocusChanged { onFocusedChange(it.isFocused) },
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
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear))
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var searchFocused by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var pendingDelete by remember { mutableStateOf<PendingHistoryDelete?>(null) }

    LaunchedEffect(message) {
        message?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.consumeMessage()
        }
    }

    Column(Modifier.fillMaxSize()) {
        CollapsingTopAppBar(
            title = stringResource(R.string.history_title),
            scrollBehavior = scrollBehavior,
        )
        HistorySearchField(
            query = query,
            onQueryChange = viewModel::setQuery,
            onClear = { viewModel.setQuery("") },
            focused = searchFocused,
            onFocusedChange = { searchFocused = it },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = Dimens.md, top = Dimens.md, end = Dimens.md, bottom = Dimens.xs)
                    .height(Dimens.iconLg),
        )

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
                    Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(start = Dimens.md, end = Dimens.md, bottom = Dimens.xl),
                verticalArrangement = Arrangement.spacedBy(Dimens.xs),
            ) {
                itemsIndexed(historyListEntries(items), key = { _, entry -> entry.key }) { index, entry ->
                    val totalCount = historyListEntries(items).size
                    ListItemTransition {
                        GroupedListItem(index = index, count = totalCount) {
                            when (entry) {
                                is HistoryListEntry.Single -> {
                                    val entity = entry.entity
                                    HistoryRow(
                                        entity = entity,
                                        onOpen = { openSavedFile(context, entity.uri, entity.mimeType) },
                                        onShowInFolder = { showSavedFileInFolder(context, entity.uri) },
                                        onShare = {
                                            shareSavedFile(context, entity.uri, entity.fileName, entity.mimeType)
                                        },
                                        onRedownload = { viewModel.redownload(entity) },
                                        onRemove = {
                                            pendingDelete =
                                                PendingHistoryDelete(
                                                    listOf(entity),
                                                    DeleteMode.REMOVE,
                                                )
                                        },
                                        onDelete = {
                                            pendingDelete =
                                                PendingHistoryDelete(listOf(entity), DeleteMode.DELETE_FILE)
                                        },
                                    )
                                }

                                is HistoryListEntry.PhotoGroup ->
                                    HistoryPhotoGroupRow(
                                        entries = entry.images,
                                        onOpen = { openSavedFile(context, it.uri, it.mimeType) },
                                        onShowInFolder = { showSavedFileInFolder(context, it.uri) },
                                        onShare = { shareSavedFile(context, it.uri, it.fileName, it.mimeType) },
                                        onRedownload = { viewModel.redownload(it) },
                                        onRemove = {
                                            pendingDelete =
                                                PendingHistoryDelete(
                                                    listOf(it),
                                                    DeleteMode.REMOVE,
                                                )
                                        },
                                        onDelete = {
                                            pendingDelete =
                                                PendingHistoryDelete(listOf(it), DeleteMode.DELETE_FILE)
                                        },
                                    )
                            }
                        }
                    }
                }
            }
        }
    }

    val pending = pendingDelete
    DeleteConfirmationDialog(
        expanded = pending != null,
        mode = pending?.mode ?: DeleteMode.REMOVE,
        onConfirm = {
            if (pending != null) {
                when (pending.mode) {
                    DeleteMode.REMOVE -> pending.entities.forEach { viewModel.remove(it) }
                    DeleteMode.DELETE_FILE -> pending.entities.forEach { viewModel.deleteFromDevice(it) }
                }
            }
            pendingDelete = null
        },
        onDismiss = { pendingDelete = null },
    )
}

private data class PendingHistoryDelete(
    val entities: List<HistoryEntity>,
    val mode: DeleteMode,
)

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
    val haptic = rememberGrabbitHaptics()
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
                        onClick = {
                            haptic.press()
                            onOpen()
                        },
                        onLongClick = {
                            haptic.longPress()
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
                shape = ComponentShapes.SmallThumbnailShape,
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

@Composable
private fun HistoryPhotoGroupRow(
    entries: List<HistoryEntity>,
    onOpen: (HistoryEntity) -> Unit,
    onShowInFolder: (HistoryEntity) -> Unit,
    onShare: (HistoryEntity) -> Unit,
    onRedownload: (HistoryEntity) -> Unit,
    onRemove: (HistoryEntity) -> Unit,
    onDelete: (HistoryEntity) -> Unit,
) {
    if (entries.isEmpty()) return
    var viewerOpen by remember { mutableStateOf(false) }
    val first = entries.first()
    val totalSize = entries.sumOf { it.sizeBytes }
    val latestCreatedAt = entries.maxOf { it.createdAt }
    val relativeDate =
        remember(latestCreatedAt) {
            DateUtils
                .getRelativeTimeSpanString(
                    latestCreatedAt,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                ).toString()
        }
    val context = LocalContext.current

    Box {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .combinedClickable(
                        onClick = { viewerOpen = true },
                        onLongClick = { onShare(first) },
                    ).padding(horizontal = Dimens.xs, vertical = Dimens.xxs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Thumbnail(
                url = first.uri,
                modifier =
                    Modifier
                        .width(HistoryThumbnailWidth)
                        .aspectRatio(UiValues.THUMBNAIL_ASPECT_RATIO),
                shape = ComponentShapes.SmallThumbnailShape,
            )
            Spacer(Modifier.width(Dimens.sm))
            Column(Modifier.weight(1f)) {
                Text(
                    text = first.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        stringResource(
                            R.string.history_meta,
                            pluralStringResource(R.plurals.photo_count, entries.size, entries.size),
                            Formatters.bytes(context.resources, totalSize),
                            relativeDate,
                        ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (viewerOpen) {
        PhotoGalleryDialog(
            entries = entries,
            onDismiss = { viewerOpen = false },
            callbacksFor = { current ->
                DownloadActionsCallbacks(
                    onOpen = { onOpen(current) },
                    onShowInFolder = { onShowInFolder(current) },
                    onShare = { onShare(current) },
                    onRedownload = { onRedownload(current) },
                    onRemove = { onRemove(current) },
                    onDelete = { onDelete(current) },
                )
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoGalleryDialog(
    entries: List<HistoryEntity>,
    onDismiss: () -> Unit,
    callbacksFor: (HistoryEntity) -> DownloadActionsCallbacks,
) {
    if (entries.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { entries.size })
    val scrollScope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    val currentPage = pagerState.currentPage.coerceIn(0, entries.size - 1)
    val current = entries[currentPage]
    val hasMultiple = entries.size > 1
    val scrollToPage: (Int) -> Unit = { targetPage ->
        val safeTargetPage = targetPage.coerceIn(0, entries.size - 1)
        if (safeTargetPage != pagerState.currentPage) {
            scrollScope.launch { pagerState.animateScrollToPage(safeTargetPage) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .pointerInput(pagerState, entries.size) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        val targetPage =
                                            if (offset.x < size.width * UiValues.MIDPOINT) {
                                                pagerState.currentPage - 1
                                            } else {
                                                pagerState.currentPage + 1
                                            }
                                        scrollToPage(targetPage)
                                    },
                                )
                            }.padding(
                                top = Dimens.iconLg + Dimens.sm,
                                bottom = Dimens.iconLg + Dimens.sm,
                                start = Dimens.sm,
                                end = Dimens.sm,
                            ),
                ) { page ->
                    FittedRoundedImage(
                        uri = entries[page].uri,
                        contentDescription = stringResource(R.string.cd_thumbnail),
                    )
                }
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = Dimens.sm, vertical = Dimens.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Spacer(Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more))
                        }
                        DownloadActionsMenu(
                            expanded = menuOpen,
                            onDismiss = { menuOpen = false },
                            callbacks = callbacksFor(current),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }
                if (hasMultiple) {
                    PhotoPagerControls(
                        currentPage = currentPage,
                        pageCount = entries.size,
                        onPrev = { scrollToPage(currentPage - 1) },
                        onNext = { scrollToPage(currentPage + 1) },
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = Dimens.sm, start = Dimens.sm, end = Dimens.sm),
                    )
                }
            }
        }
    }
}

@Composable
private fun FittedRoundedImage(
    uri: String,
    contentDescription: String?,
) {
    val painter = rememberAsyncImagePainter(model = uri)
    val shape = MaterialTheme.shapes.large
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val intrinsic = painter.intrinsicSize
        val canFit =
            intrinsic.width.isFinite() &&
                intrinsic.height.isFinite() &&
                intrinsic.width > 0f &&
                intrinsic.height > 0f &&
                maxWidth.value > 0f &&
                maxHeight.value > 0f
        if (!canFit) {
            Image(
                painter = painter,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(shape),
            )
            return@BoxWithConstraints
        }

        val imageAspect = intrinsic.width / intrinsic.height
        val boxAspect = maxWidth.value / maxHeight.value
        val (imageWidth, imageHeight) =
            if (imageAspect > boxAspect) {
                maxWidth to (maxWidth.value / imageAspect).dp
            } else {
                (maxHeight.value * imageAspect).dp to maxHeight
            }
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier =
                Modifier
                    .width(imageWidth)
                    .height(imageHeight)
                    .clip(shape),
        )
    }
}
