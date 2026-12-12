package com.grabbit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.grabbit.data.settings.ThemeMode
import com.grabbit.ui.theme.DefaultThemeColor
import com.grabbit.ui.theme.Dimens
import com.grabbit.ui.theme.pureBlack
import com.grabbit.ui.theme.themeColorScheme
import com.materialkolor.PaletteStyle

private val PreviewWidth = 44.dp
private val PreviewHeight = 28.dp
private val PreviewCorner = 7.dp
private val ValueWidth = 140.dp

private const val DARK_LUMINANCE_THRESHOLD = 0.5f
private const val THUMB_HORIZONTAL_PADDING = 0.12f
private const val THUMB_HEADER_HEIGHT = 0.24f
private const val THUMB_CORNER_RADIUS = 0.08f
private const val THUMB_CARD_TOP = 0.38f
private const val THUMB_CARD_HEIGHT = 0.24f
private const val THUMB_BAR_TOP = 0.7f
private const val THUMB_BAR_WIDTH = 0.6f
private const val THUMB_BAR_HEIGHT = 0.16f
private const val THUMB_SIDES = 2f
private const val SWATCH_DIAMETER_DIVISOR = 10f
private const val SWATCH_CENTER = 0.5f

/**
 * A settings row that opens a dropdown with the given options. Selected and listed options can carry a small
 * preview, which keeps theme and palette choices readable without a separate screen.
 */
@Composable
fun <T> SettingDropdown(
    title: String,
    selectedValue: T,
    options: List<DropdownOption<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val selected = options.firstOrNull { it.value == selectedValue }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .onGloballyPositioned { anchorWidth = it.size.width }
                .insetRoundedClickable { expanded = true },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.iconButton)
                    .padding(horizontal = Dimens.md, vertical = Dimens.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            selected?.preview?.invoke()
            Text(
                text = selected?.label.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = ValueWidth),
            )
            Icon(
                imageVector = Icons.Rounded.ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val popupModifier =
            if (anchorWidth > 0) Modifier.width(with(density) { anchorWidth.toDp() }) else Modifier
        ExpressiveDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = popupModifier,
        ) {
            options.forEach { option ->
                InsetRoundedDropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
                        ) {
                            option.preview?.invoke()
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    trailingIcon =
                        if (option.value == selectedValue) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                    onClick = {
                        onSelect(option.value)
                        expanded = false
                    },
                )
            }
        }
    }
}

data class DropdownOption<T>(
    val value: T,
    val label: String,
    val preview: (@Composable () -> Unit)? = null,
)

/** A miniature screen that shows how light, dark, black or split system themes look. */
@Composable
fun ThemeModePreview(
    mode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(PreviewCorner)
    val outline =
        if (mode == ThemeMode.BLACK) {
            Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
        } else {
            Modifier
        }

    Box(
        modifier =
            modifier
                .size(PreviewWidth, PreviewHeight)
                .clip(shape)
                .then(outline),
    ) {
        if (mode == ThemeMode.SYSTEM) {
            Row(Modifier.fillMaxSize()) {
                ThemeModeThumb(isDark = false, modifier = Modifier.weight(1f).fillMaxSize())
                ThemeModeThumb(isDark = true, modifier = Modifier.weight(1f).fillMaxSize())
            }
        } else {
            ThemeModeThumb(
                isDark = mode != ThemeMode.LIGHT,
                black = mode == ThemeMode.BLACK,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun ThemeModeThumb(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    black: Boolean = false,
) {
    val scheme =
        remember(isDark, black) {
            val base = themeColorScheme(DefaultThemeColor, isDark, PaletteStyle.TonalSpot)
            if (black) base.pureBlack() else base
        }

    Canvas(modifier) {
        val width = size.width
        val height = size.height
        val padding = width * THUMB_HORIZONTAL_PADDING
        val corner = width * THUMB_CORNER_RADIUS

        drawRect(color = scheme.surface)
        drawRect(color = scheme.primary, size = Size(width, height * THUMB_HEADER_HEIGHT))
        drawRoundRect(
            color = scheme.surfaceContainerHigh,
            topLeft = Offset(padding, height * THUMB_CARD_TOP),
            size = Size(width - padding * THUMB_SIDES, height * THUMB_CARD_HEIGHT),
            cornerRadius = CornerRadius(corner),
        )
        drawRoundRect(
            color = scheme.secondaryContainer,
            topLeft = Offset(padding, height * THUMB_BAR_TOP),
            size = Size((width - padding * THUMB_SIDES) * THUMB_BAR_WIDTH, height * THUMB_BAR_HEIGHT),
            cornerRadius = CornerRadius(corner),
        )
    }
}

/** Four swatches from the palette, so each style is recognizable before applying it. */
@Composable
fun PaletteStylePreview(
    style: PaletteStyle,
    modifier: Modifier = Modifier,
    isDark: Boolean = MaterialTheme.colorScheme.surface.luminance() < DARK_LUMINANCE_THRESHOLD,
) {
    val shape = RoundedCornerShape(PreviewCorner)
    val scheme = remember(style, isDark) { themeColorScheme(DefaultThemeColor, isDark, style) }

    Canvas(
        modifier =
            modifier
                .size(PreviewWidth, PreviewHeight)
                .clip(shape),
    ) {
        drawRect(color = scheme.surfaceContainerHighest)

        val colors = listOf(scheme.primary, scheme.secondary, scheme.tertiary, scheme.surfaceVariant)
        val radius = size.width / SWATCH_DIAMETER_DIVISOR
        colors.forEachIndexed { index, color ->
            drawCircle(
                color = color,
                radius = radius,
                center = Offset(size.width * (index + SWATCH_CENTER) / colors.size, size.height * SWATCH_CENTER),
            )
        }
    }
}
