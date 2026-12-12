package com.grabbit.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import com.grabbit.ui.theme.ComponentShapes

@Composable
fun RectangularClickable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shape: Shape? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .insetRoundedCombinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick,
                    shape = shape,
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
        shape = ComponentShapes.groupedItemShape(index = index, count = count),
    ) {
        GroupedListItem(index = index, count = count) {
            content()
        }
    }
}
