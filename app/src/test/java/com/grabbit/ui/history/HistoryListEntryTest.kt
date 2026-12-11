package com.grabbit.ui.history

import com.grabbit.data.db.HistoryEntity
import com.grabbit.data.download.DownloadOptions
import com.grabbit.data.download.MediaType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryListEntryTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun entity(
        id: Long,
        fileName: String,
        groupId: String? = null,
        mediaType: MediaType = MediaType.IMAGE,
    ) = HistoryEntity(
        id = id,
        url = "https://example.com/$id",
        title = "Photo",
        uploader = null,
        thumbnail = null,
        uri = "content://media/$id",
        fileName = fileName,
        mimeType = "image/jpeg",
        mediaType = mediaType.name,
        formatLabel = "Image",
        sizeBytes = 1,
        durationSeconds = 0,
        createdAt = id,
        sourceSite = null,
        optionsJson =
            json.encodeToString(
                DownloadOptions(
                    mediaType = mediaType,
                    direct = true,
                    historyGroupId = groupId,
                    fileName = fileName.removeSuffix(".jpeg"),
                ),
            ),
    )

    @Test
    fun `groups photo images and sorts by sequence`() {
        val entries =
            historyListEntries(
                listOf(
                    entity(1, "name-02.jpeg", "photo"),
                    entity(2, "name-01.jpeg", "photo"),
                    entity(3, "name-03.jpeg", "photo"),
                    entity(4, "other-01.jpeg", "other"),
                    entity(5, "single-01.jpeg"),
                    entity(6, "sound.mp3", "photo", MediaType.AUDIO),
                ),
            )

        val photo = entries.filterIsInstance<HistoryListEntry.PhotoGroup>().single { it.id == "photo" }
        assertEquals(listOf(2L, 1L, 3L), photo.images.map { it.id })
        assertEquals(1, entries.count { it is HistoryListEntry.PhotoGroup && it.id == "other" })
        assertEquals(1, entries.count { it is HistoryListEntry.Single && it.entity.id == 5L })
        assertEquals(1, entries.count { it is HistoryListEntry.Single && it.entity.id == 6L })
        assertEquals(4, entries.size)
    }
}
