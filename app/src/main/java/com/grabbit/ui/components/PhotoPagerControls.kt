package com.grabbit.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.grabbit.R
import com.grabbit.core.UiValues
import com.grabbit.ui.theme.Dimens
import com.grabbit.ui.theme.Motion

private const val MAX_VISIBLE_DOTS = 7
private const val WINDOW_CENTER_OFFSET = MAX_VISIBLE_DOTS / 2

private val PagerButtonSize: Dp = Dimens.xl
private val PagerButtonSpacing: Dp = Dimens.xs
private val PagerIconSize: Dp = Dimens.iconSm

private val PagerDotCellSize: Dp = Dimens.xs
private val PagerDotInactiveSize: Dp = Dimens.xxs
private val PagerDotActiveSize: Dp = Dimens.xs
private val PagerDotEdgeSize: Dp = Dimens.xxs * UiValues.MIDPOINT
private val PagerDotSpacing: Dp = Dimens.xxs
private val PagerDotsHorizontalPadding: Dp = Dimens.xs

/** Bottom controls for a photo carousel: previous, progress dots, next. */
@Composable
fun PhotoPagerControls(
    currentPage: Int,
    pageCount: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pageCount <= 1) return

    val safeCurrentPage = currentPage.coerceIn(0, pageCount - 1)
    val visibleCount = minOf(pageCount, MAX_VISIBLE_DOTS)
    val windowStart =
        if (pageCount <= MAX_VISIBLE_DOTS) {
            0
        } else {
            (safeCurrentPage - WINDOW_CENTER_OFFSET).coerceIn(0, pageCount - MAX_VISIBLE_DOTS)
        }
    val windowEnd = windowStart + visibleCount
    val colorScheme = MaterialTheme.colorScheme
    val shapes = MaterialTheme.shapes
    val buttonColors =
        IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = colorScheme.surfaceContainerHigh,
            contentColor = colorScheme.onSurface,
        )
    val dotSizeAnimationSpec =
        tween<Dp>(durationMillis = Motion.StatusChangeMs, easing = Motion.StandardEasing)
    val dotColorAnimationSpec =
        tween<Color>(durationMillis = Motion.StatusChangeMs, easing = Motion.StandardEasing)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PagerButtonSpacing),
    ) {
        FilledTonalIconButton(
            onClick = onPrev,
            enabled = safeCurrentPage > 0,
            colors = buttonColors,
            modifier = Modifier.size(PagerButtonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = stringResource(R.string.photo_previous),
                modifier = Modifier.size(PagerIconSize),
            )
        }

        Surface(
            shape = shapes.large,
            color = colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier =
                    Modifier
                        .height(PagerButtonSize)
                        .padding(horizontal = PagerDotsHorizontalPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PagerDotSpacing),
            ) {
                for (page in windowStart until windowEnd) {
                    val active = page == safeCurrentPage
                    val atLeadingEdge = windowStart > 0 && page == windowStart
                    val atTrailingEdge = windowEnd < pageCount && page == windowEnd - 1
                    val targetSize =
                        when {
                            active -> PagerDotActiveSize
                            atLeadingEdge || atTrailingEdge -> PagerDotEdgeSize
                            else -> PagerDotInactiveSize
                        }
                    val dotSize by
                        animateDpAsState(
                            targetValue = targetSize,
                            animationSpec = dotSizeAnimationSpec,
                            label = "photo pager dot size",
                        )
                    val dotColor by
                        animateColorAsState(
                            targetValue = if (active) colorScheme.primary else colorScheme.onSurfaceVariant,
                            animationSpec = dotColorAnimationSpec,
                            label = "photo pager dot color",
                        )
                    Box(Modifier.size(PagerDotCellSize), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                    }
                }
            }
        }

        FilledTonalIconButton(
            onClick = onNext,
            enabled = safeCurrentPage < pageCount - 1,
            colors = buttonColors,
            modifier = Modifier.size(PagerButtonSize),
        ) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.photo_next),
                modifier = Modifier.size(PagerIconSize),
            )
        }
    }
}
