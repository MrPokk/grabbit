package com.grabbit.ui.history

import com.grabbit.data.db.HistoryEntity
import com.grabbit.data.download.DownloadOptions
import com.grabbit.data.download.MediaType
import kotlinx.serialization.json.Json

internal sealed interface HistoryListEntry {
    val key: String

    data class Single(
        val entity: HistoryEntity,
    ) : HistoryListEntry {
        override val key: String get() = "single-${entity.id}"
    }

    data class PhotoGroup(
        val id: String,
        val images: List<HistoryEntity>,
    ) : HistoryListEntry {
        override val key: String get() = "photo-$id"
    }
}

internal fun historyListEntries(items: List<HistoryEntity>): List<HistoryListEntry> {
    val photoGroups =
        items
            .mapNotNull { entity ->
                photoGroupId(entity)?.let { it to entity }
            }.groupBy({ it.first }, { it.second })
    val emittedGroups = mutableSetOf<String>()
    val result = mutableListOf<HistoryListEntry>()

    for (entity in items) {
        val groupId = photoGroupId(entity)
        if (groupId == null) {
            result += HistoryListEntry.Single(entity)
        } else if (emittedGroups.add(groupId)) {
            val images =
                photoGroups[groupId].orEmpty().sortedWith(
                    compareBy({
                        photoSequence(it) ?: Int.MAX_VALUE
                    }, { it.fileName }),
                )
            result += HistoryListEntry.PhotoGroup(groupId, images)
        }
    }
    return result
}

private val historyJson =
    Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

private fun photoGroupId(entity: HistoryEntity): String? {
    if (entity.mediaType != MediaType.IMAGE.name) return null
    return downloadOptions(entity)?.historyGroupId?.takeIf { it.isNotBlank() }
}

private fun photoSequence(entity: HistoryEntity): Int? =
    downloadOptions(entity)
        ?.fileName
        ?.substringBeforeLast('.')
        ?.substringAfterLast('-')
        ?.toIntOrNull()

private fun downloadOptions(entity: HistoryEntity): DownloadOptions? =
    runCatching { historyJson.decodeFromString<DownloadOptions>(entity.optionsJson) }.getOrNull()
