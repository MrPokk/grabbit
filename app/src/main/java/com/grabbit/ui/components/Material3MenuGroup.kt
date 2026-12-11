@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.grabbit.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.grabbit.ui.theme.ComponentShapes
import com.grabbit.ui.theme.Motion

private val MenuGroupGap = 2.dp
private val MenuOuterCorner = 20.dp
private val MenuInnerCorner = 5.dp
private val MenuRowHorizontalPadding = 20.dp
private val MenuRowVerticalPadding = 16.dp
private val MenuIconSpacing = 16.dp
private val MenuDescriptionSpacing = 2.dp
private val MenuTrailingSpacing = 8.dp

@Composable
fun Material3MenuGroup(
    items: List<Material3MenuItemData>,
    modifier: Modifier = Modifier,
    rowHorizontalPadding: Dp = MenuRowHorizontalPadding,
    rowVerticalPadding: Dp = MenuRowVerticalPadding,
    rowHeight: Dp? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MenuGroupGap),
    ) {
        items.forEachIndexed { index, item ->
            Material3MenuGroupItem(
                item = item,
                index = index,
                count = items.size,
                rowHorizontalPadding = rowHorizontalPadding,
                rowVerticalPadding = rowVerticalPadding,
                rowHeight = rowHeight,
            )
        }
    }
}

@Composable
internal fun Material3MenuGroupItem(
    item: Material3MenuItemData,
    index: Int,
    count: Int,
    rowHorizontalPadding: Dp = MenuRowHorizontalPadding,
    rowVerticalPadding: Dp = MenuRowVerticalPadding,
    rowHeight: Dp? = null,
) {
    val shape =
        when {
            count == 1 -> ComponentShapes.MenuGroupShape
            index == 0 ->
                RoundedCornerShape(
                    topStart = MenuOuterCorner,
                    topEnd = MenuOuterCorner,
                    bottomStart = MenuInnerCorner,
                    bottomEnd = MenuInnerCorner,
                )

            index == count - 1 ->
                RoundedCornerShape(
                    topStart = MenuInnerCorner,
                    topEnd = MenuInnerCorner,
                    bottomStart = MenuOuterCorner,
                    bottomEnd = MenuOuterCorner,
                )

            else -> RoundedCornerShape(MenuInnerCorner)
        }

    val haptic = rememberGrabbitHaptics()
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = Motion.spatialDefault())
                .clickable(
                    enabled = item.onClick != null,
                    onClick = {
                        haptic.press()
                        item.onClick?.invoke()
                    },
                ),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            colors =
                item.cardColors ?: CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Material3MenuItemRow(
                item = item,
                horizontalPadding = rowHorizontalPadding,
                verticalPadding = rowVerticalPadding,
                rowHeight = rowHeight,
            )
        }
    }
}

@Composable
private fun Material3MenuItemRow(
    item: Material3MenuItemData,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    rowHeight: Dp?,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (rowHeight == null) Modifier else Modifier.height(rowHeight))
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item.icon?.let { icon ->
            icon()
            Spacer(modifier = Modifier.width(MenuIconSpacing))
        }

        Column(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(MaterialTheme.typography.titleMediumEmphasized) {
                item.title()
            }

            item.description?.let { desc ->
                Spacer(modifier = Modifier.height(MenuDescriptionSpacing))
                ProvideTextStyle(
                    MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    desc()
                }
            }
        }
        item.trailingContent?.let { trailing ->
            Spacer(modifier = Modifier.width(MenuTrailingSpacing))
            trailing()
        }
    }
}

data class Material3MenuItemData(
    val icon: (@Composable () -> Unit)? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val onClick: (() -> Unit)? = null,
    val cardColors: CardColors? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
)
