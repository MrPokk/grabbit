@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.grabbit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.grabbit.ui.theme.Motion

private val FloatingBarHeight: Dp = 64.dp
private val FloatingItemHeight: Dp = 48.dp
private val FloatingBarShadow: Dp = 6.dp
private val FloatingBarSpace: Dp = 12.dp
private val FloatingBarHorizontalPadding: Dp = 16.dp
private val FloatingBarVerticalPadding: Dp = 8.dp
private val FloatingItemHorizontalPadding: Dp = 16.dp
private val FloatingItemIconSpacing: Dp = 8.dp
private val FloatingIconSize: Dp = 24.dp

data class FloatingNavigationItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
    val selected: Boolean,
    val onClick: () -> Unit,
)

@Composable
fun FloatingNavigationBar(
    items: List<FloatingNavigationItem>,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = ShortNavigationBarDefaults.windowInsets,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(windowInsets)
                .padding(
                    start = FloatingBarHorizontalPadding,
                    end = FloatingBarHorizontalPadding,
                    top = FloatingBarVerticalPadding,
                    bottom = FloatingBarVerticalPadding,
                ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.height(FloatingBarHeight),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = FloatingBarShadow,
        ) {
            Row(
                modifier =
                    Modifier
                        .selectableGroup()
                        .padding(horizontal = FloatingBarHorizontalPadding, vertical = FloatingBarVerticalPadding),
                horizontalArrangement = Arrangement.spacedBy(FloatingBarSpace),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    FloatingNavigationBarItem(item = item)
                }
            }
        }
    }
}

@Composable
private fun FloatingNavigationBarItem(item: FloatingNavigationItem) {
    val haptic = rememberGrabbitHaptics()
    val floatingSpring: SpringSpec<Float> =
        spring(dampingRatio = Motion.FloatingNavDampingRatio, stiffness = Motion.FloatingNavStiffness)
    val intSizeSpring: SpringSpec<androidx.compose.ui.unit.IntSize> =
        spring(dampingRatio = Motion.FloatingNavDampingRatio, stiffness = Motion.FloatingNavStiffness)
    val colorSpring: SpringSpec<Color> =
        spring(dampingRatio = Motion.FloatingNavDampingRatio, stiffness = Motion.FloatingNavStiffness)
    val indicator by animateColorAsState(
        targetValue =
            if (item.selected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0f)
            },
        animationSpec = colorSpring,
        label = "floatingItemIndicator",
    )
    val contentColor by animateColorAsState(
        targetValue =
            if (item.selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        label = "floatingItemContent",
    )

    Row(
        modifier =
            Modifier
                .height(FloatingItemHeight)
                .clip(CircleShape)
                .background(indicator)
                .selectable(
                    selected = item.selected,
                    onClick = {
                        haptic.press()
                        item.onClick()
                    },
                    role = Role.Tab,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(),
                ).padding(horizontal = FloatingItemHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        AnimatedVisibility(
            visible = item.selected,
            enter =
                fadeIn(animationSpec = floatingSpring) +
                    expandHorizontally(animationSpec = intSizeSpring),
            exit =
                fadeOut(animationSpec = floatingSpring) +
                    shrinkHorizontally(animationSpec = intSizeSpring),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = item.selectedIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(FloatingIconSize),
                )
                Spacer(Modifier.width(FloatingItemIconSpacing))
            }
        }
        Text(
            text = item.label,
            color = contentColor,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
