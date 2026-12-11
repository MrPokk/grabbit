package com.grabbit.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

private val ExtraSmallCorner = 16.dp
private val SmallCorner = 20.dp
private val MediumCorner = 24.dp
private val LargeCorner = 28.dp
private val ExtraLargeCorner = 32.dp

private val MenuItemCorner = 8.dp
private val ThumbnailCorner = 12.dp
private val SmallThumbnailCorner = 8.dp
private val SearchItemCorner = 6.dp

val GrabbitShapes =
    Shapes(
        extraSmall = RoundedCornerShape(ExtraSmallCorner),
        small = RoundedCornerShape(SmallCorner),
        medium = RoundedCornerShape(MediumCorner),
        large = RoundedCornerShape(LargeCorner),
        extraLarge = RoundedCornerShape(ExtraLargeCorner),
    )

object ComponentShapes {
    val CardShape = RoundedCornerShape(SmallCorner)
    val BottomSheetShape = RoundedCornerShape(topStart = ExtraLargeCorner, topEnd = ExtraLargeCorner)
    val MenuGroupShape = RoundedCornerShape(SmallCorner)
    val MenuExteriorShape = RoundedCornerShape(LargeCorner)
    val MenuItemShape = RoundedCornerShape(MenuItemCorner)
    val SearchExteriorCornerRadius = MediumCorner
    val SearchItemCornerRadius = SearchItemCorner
    val ThumbnailShape = RoundedCornerShape(ThumbnailCorner)
    val SmallThumbnailShape = RoundedCornerShape(SmallThumbnailCorner)
}
