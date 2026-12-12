@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.grabbit.ui.components

import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import com.grabbit.ui.theme.ComponentShapes
import com.grabbit.ui.theme.Dimens
import kotlinx.coroutines.launch

private val IndicationInset = Dimens.xxs
private const val INSET_BOTH_SIDES = 2f

/**
 * Shape of the rounded block an inset highlight sits in. Containers provide it so a row does not have to repeat
 * the shape, and the highlight follows the block's own corners.
 */
internal val LocalInsetHighlightShape = staticCompositionLocalOf<Shape?> { null }

@Composable
internal fun ProvideInsetHighlightShape(
    shape: Shape,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalInsetHighlightShape provides shape, content = content)
}

private data class InsetRoundedRipple(
    private val color: State<Color>,
    private val rippleAlpha: RippleAlpha,
    private val shape: Shape,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        InsetRoundedRippleNode(interactionSource, color, rippleAlpha, shape)
}

private class InsetRoundedRippleNode(
    private val interactionSource: InteractionSource,
    private val color: State<Color>,
    private val rippleAlpha: RippleAlpha,
    private val shape: Shape,
) : Modifier.Node(),
    DrawModifierNode {
    private val pressed = mutableSetOf<PressInteraction.Press>()
    private val hovered = mutableSetOf<HoverInteraction.Enter>()
    private val focused = mutableSetOf<FocusInteraction.Focus>()
    private val dragged = mutableSetOf<DragInteraction.Start>()

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction -> onInteraction(interaction) }
        }
    }

    override fun onDetach() {
        pressed.clear()
        hovered.clear()
        focused.clear()
        dragged.clear()
    }

    private fun onInteraction(interaction: Interaction) {
        when (interaction) {
            is PressInteraction.Press -> pressed += interaction
            is PressInteraction.Release -> pressed -= interaction.press
            is PressInteraction.Cancel -> pressed -= interaction.press
            is HoverInteraction.Enter -> hovered += interaction
            is HoverInteraction.Exit -> hovered -= interaction.enter
            is FocusInteraction.Focus -> focused += interaction
            is FocusInteraction.Unfocus -> focused -= interaction.focus
            is DragInteraction.Start -> dragged += interaction
            is DragInteraction.Stop -> dragged -= interaction.start
            is DragInteraction.Cancel -> dragged -= interaction.start
            else -> Unit
        }
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        drawContent()

        val stateAlpha =
            maxOf(
                if (pressed.isNotEmpty()) rippleAlpha.pressedAlpha else 0f,
                if (hovered.isNotEmpty()) rippleAlpha.hoveredAlpha else 0f,
                if (focused.isNotEmpty()) rippleAlpha.focusedAlpha else 0f,
                if (dragged.isNotEmpty()) rippleAlpha.draggedAlpha else 0f,
            )
        if (stateAlpha == 0f) return

        val inset = IndicationInset.toPx()
        val insetSize = Size(size.width - inset * INSET_BOTH_SIDES, size.height - inset * INSET_BOTH_SIDES)
        if (insetSize.width <= 0f || insetSize.height <= 0f) return

        val outline = shape.createOutline(insetSize, layoutDirection, this)
        translate(left = inset, top = inset) {
            drawOutline(outline = outline, color = color.value, alpha = stateAlpha)
        }
    }
}

@Composable
fun rememberInsetRoundedRipple(shape: Shape? = null): Indication {
    val color = rememberUpdatedState(MaterialTheme.colorScheme.onSurface)
    val indicationShape = shape ?: LocalInsetHighlightShape.current ?: ComponentShapes.HighlightShape
    return remember(indicationShape) { InsetRoundedRipple(color, RippleDefaults.RippleAlpha, indicationShape) }
}

@Composable
fun Modifier.insetRoundedClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    shape: Shape? = null,
    onClick: () -> Unit,
): Modifier =
    clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        interactionSource = remember { MutableInteractionSource() },
        indication = rememberInsetRoundedRipple(shape),
        onClick = onClick,
    )

@Composable
fun Modifier.insetRoundedCombinedClickable(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    shape: Shape? = null,
): Modifier =
    combinedClickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = rememberInsetRoundedRipple(shape),
        onClick = onClick,
        onLongClick = onLongClick,
    )

@Composable
fun InsetRoundedDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val indication = rememberInsetRoundedRipple()
    CompositionLocalProvider(LocalRippleConfiguration provides null) {
        DropdownMenuItem(
            text = text,
            onClick = onClick,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            interactionSource = interactionSource,
            modifier = Modifier.indication(interactionSource, indication),
        )
    }
}
