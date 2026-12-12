package com.grabbit.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.grabbit.ui.theme.ComponentShapes
import com.grabbit.ui.theme.Motion

private val ItemGap = 0.dp

@Composable
fun GroupedListItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isCurrent: Boolean = false,
    content: @Composable () -> Unit,
) {
    val container by animateColorAsState(
        targetValue =
            when {
                isCurrent -> MaterialTheme.colorScheme.secondaryContainer
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = Motion.effectsDefault(),
        label = "groupedListContainer",
    )
    val shape =
        if (isCurrent) {
            CircleShape
        } else {
            ComponentShapes.groupedItemShape(index = index, count = count)
        }

    Box(modifier.padding(bottom = if (index < count - 1) ItemGap else 0.dp)) {
        ProvideInsetHighlightShape(shape = shape) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = container,
                content = content,
            )
        }
    }
}
