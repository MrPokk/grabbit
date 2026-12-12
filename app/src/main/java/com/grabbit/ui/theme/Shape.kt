package com.grabbit.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val ExtraSmallCorner = 16.dp
private val SmallCorner = 20.dp
private val MediumCorner = 24.dp
private val LargeCorner = 28.dp
private val ExtraLargeCorner = 32.dp

private val MenuItemCorner = 8.dp
private val HighlightCorner = 12.dp
private val ThumbnailCorner = 12.dp
private val SmallThumbnailCorner = 8.dp
private val SearchItemCorner = 6.dp

private val GroupExteriorCorner = 16.dp
private val GroupInteriorCorner = 4.dp
private val MenuGroupExteriorCorner = 20.dp
private val MenuGroupInteriorCorner = 5.dp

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

    /** Default shape of the inset hover/press highlight when the row has no rounded container of its own. */
    val HighlightShape = RoundedCornerShape(HighlightCorner)
    val SearchExteriorCornerRadius = MediumCorner
    val SearchItemCornerRadius = SearchItemCorner
    val ThumbnailShape = RoundedCornerShape(ThumbnailCorner)
    val SmallThumbnailShape = RoundedCornerShape(SmallThumbnailCorner)

    /** Photo gallery dialog card; slightly larger than the image clip (shapes.large = 28dp). */
    val PhotoCardCornerRadius = 36.dp

    /** Rows of a grouped list: the first row rounds its top, the last its bottom. */
    fun groupedItemShape(
        index: Int,
        count: Int,
        exteriorCorner: Dp = GroupExteriorCorner,
        interiorCorner: Dp = GroupInteriorCorner,
    ): RoundedCornerShape =
        when {
            count <= 1 -> RoundedCornerShape(exteriorCorner)
            index <= 0 ->
                RoundedCornerShape(
                    topStart = exteriorCorner,
                    topEnd = exteriorCorner,
                    bottomStart = interiorCorner,
                    bottomEnd = interiorCorner,
                )

            index >= count - 1 ->
                RoundedCornerShape(
                    topStart = interiorCorner,
                    topEnd = interiorCorner,
                    bottomStart = exteriorCorner,
                    bottomEnd = exteriorCorner,
                )

            else -> RoundedCornerShape(interiorCorner)
        }

    fun menuGroupItemShape(
        index: Int,
        count: Int,
    ): RoundedCornerShape = groupedItemShape(index, count, MenuGroupExteriorCorner, MenuGroupInteriorCorner)
}
