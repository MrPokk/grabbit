@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.grabbit.ui.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun RectangularClickable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
    ) {
        content()
    }
}

@Composable
fun RectangularClickableGroupedListItem(
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    RectangularClickable(
        onClick = onClick,
        modifier = modifier,
        onLongClick = onLongClick,
    ) {
        GroupedListItem(index = index, count = count) {
            content()
        }
    }
}
