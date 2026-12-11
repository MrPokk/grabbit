package com.grabbit.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.grabbit.R
import com.grabbit.data.download.MediaType
import com.grabbit.ui.theme.Dimens

@Composable
fun QuickDownloadControls(
    mediaType: MediaType,
    enabled: Boolean,
    onMediaTypeChange: (MediaType) -> Unit,
    onQuickDownload: () -> Unit,
    imageMode: Boolean = false,
) {
    val firstOption = if (imageMode) MediaType.IMAGE else MediaType.VIDEO
    val selectedOption =
        when (mediaType) {
            MediaType.AUDIO -> MediaType.AUDIO
            MediaType.IMAGE -> if (imageMode) MediaType.IMAGE else MediaType.VIDEO
            MediaType.VIDEO -> if (imageMode) MediaType.IMAGE else MediaType.VIDEO
        }
    ConnectedSegmentedGroup(
        options = listOf(firstOption, MediaType.AUDIO),
        selected = selectedOption,
        onSelect = onMediaTypeChange,
        label = { option ->
            Text(
                stringResource(
                    when (option) {
                        MediaType.AUDIO -> if (imageMode) R.string.photo_sound else R.string.tab_audio
                        MediaType.IMAGE -> R.string.photo_image
                        MediaType.VIDEO -> if (imageMode) R.string.photo_image else R.string.tab_video
                    },
                ),
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )

    Button(
        onClick = onQuickDownload,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Rounded.Download, contentDescription = null)
        Spacer(Modifier.width(Dimens.xs))
        Text(
            text = stringResource(R.string.action_quick_download),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
