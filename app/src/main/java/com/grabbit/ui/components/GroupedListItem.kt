package com.grabbit.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.grabbit.ui.theme.Motion

private val OuterCorner = 16.dp
private val InnerCorner = 4.dp
private val ItemGap = 3.dp

@Composable
fun GroupedListItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isCurrent: Boolean = false,
    shape: Shape? = null,
    content: @Composable () -> Unit,
) {
    val topRadius = if (index == 0) OuterCorner else InnerCorner
    val bottomRadius = if (index == count - 1) OuterCorner else InnerCorner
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

    Box(modifier.padding(bottom = if (index < count - 1) ItemGap else 0.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape =
                shape
                    ?: if (isCurrent) {
                        CircleShape
                    } else {
                        RoundedCornerShape(
                            topStart = topRadius,
                            topEnd = topRadius,
                            bottomStart = bottomRadius,
                            bottomEnd = bottomRadius,
                        )
                    },
            color = container,
            content = content,
        )
    }
}
