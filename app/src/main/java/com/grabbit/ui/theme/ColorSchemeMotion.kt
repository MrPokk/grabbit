package com.grabbit.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Composable
fun animateColorScheme(
    colorScheme: ColorScheme,
    motionScheme: MotionScheme,
): ColorScheme {
    val scale = rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
    val enabled = scale > 0f
    val progress = remember { Animatable(1f) }
    var start by remember { mutableStateOf(colorScheme) }
    var end by remember { mutableStateOf(colorScheme) }
    val current by rememberUpdatedState(
        interpolateColorScheme(
            start = start,
            end = if (enabled) end else colorScheme,
            fraction = if (enabled) progress.value else 1f,
            enabled = enabled,
        ),
    )
    val snapshot by rememberUpdatedState(current)

    LaunchedEffect(colorScheme, motionScheme, enabled) {
        start = snapshot
        end = colorScheme
        val animate = enabled && start != end
        progress.snapTo(if (animate) 0f else 1f)
        if (animate) {
            progress.animateTo(1f, motionScheme.defaultEffectsSpec())
        }
    }
    return current
}

fun interpolateColorScheme(
    start: ColorScheme,
    end: ColorScheme,
    fraction: Float,
    enabled: Boolean = true,
): ColorScheme =
    if (!enabled || start == end) {
        end
    } else {
        val f = fraction
        start.copy(
            primary = lerpColor(start.primary, end.primary, f),
            onPrimary = lerpColor(start.onPrimary, end.onPrimary, f),
            primaryContainer = lerpColor(start.primaryContainer, end.primaryContainer, f),
            onPrimaryContainer = lerpColor(start.onPrimaryContainer, end.onPrimaryContainer, f),
            inversePrimary = lerpColor(start.inversePrimary, end.inversePrimary, f),
            secondary = lerpColor(start.secondary, end.secondary, f),
            onSecondary = lerpColor(start.onSecondary, end.onSecondary, f),
            secondaryContainer = lerpColor(start.secondaryContainer, end.secondaryContainer, f),
            onSecondaryContainer = lerpColor(start.onSecondaryContainer, end.onSecondaryContainer, f),
            tertiary = lerpColor(start.tertiary, end.tertiary, f),
            onTertiary = lerpColor(start.onTertiary, end.onTertiary, f),
            tertiaryContainer = lerpColor(start.tertiaryContainer, end.tertiaryContainer, f),
            onTertiaryContainer = lerpColor(start.onTertiaryContainer, end.onTertiaryContainer, f),
            background = lerpColor(start.background, end.background, f),
            onBackground = lerpColor(start.onBackground, end.onBackground, f),
            surface = lerpColor(start.surface, end.surface, f),
            onSurface = lerpColor(start.onSurface, end.onSurface, f),
            surfaceVariant = lerpColor(start.surfaceVariant, end.surfaceVariant, f),
            onSurfaceVariant = lerpColor(start.onSurfaceVariant, end.onSurfaceVariant, f),
            surfaceTint = lerpColor(start.surfaceTint, end.surfaceTint, f),
            inverseSurface = lerpColor(start.inverseSurface, end.inverseSurface, f),
            inverseOnSurface = lerpColor(start.inverseOnSurface, end.inverseOnSurface, f),
            error = lerpColor(start.error, end.error, f),
            onError = lerpColor(start.onError, end.onError, f),
            errorContainer = lerpColor(start.errorContainer, end.errorContainer, f),
            onErrorContainer = lerpColor(start.onErrorContainer, end.onErrorContainer, f),
            outline = lerpColor(start.outline, end.outline, f),
            outlineVariant = lerpColor(start.outlineVariant, end.outlineVariant, f),
            scrim = lerpColor(start.scrim, end.scrim, f),
            surfaceBright = lerpColor(start.surfaceBright, end.surfaceBright, f),
            surfaceDim = lerpColor(start.surfaceDim, end.surfaceDim, f),
            surfaceContainer = lerpColor(start.surfaceContainer, end.surfaceContainer, f),
            surfaceContainerHigh = lerpColor(start.surfaceContainerHigh, end.surfaceContainerHigh, f),
            surfaceContainerHighest = lerpColor(start.surfaceContainerHighest, end.surfaceContainerHighest, f),
            surfaceContainerLow = lerpColor(start.surfaceContainerLow, end.surfaceContainerLow, f),
            surfaceContainerLowest = lerpColor(start.surfaceContainerLowest, end.surfaceContainerLowest, f),
            primaryFixed = lerpColor(start.primaryFixed, end.primaryFixed, f),
            primaryFixedDim = lerpColor(start.primaryFixedDim, end.primaryFixedDim, f),
            onPrimaryFixed = lerpColor(start.onPrimaryFixed, end.onPrimaryFixed, f),
            onPrimaryFixedVariant = lerpColor(start.onPrimaryFixedVariant, end.onPrimaryFixedVariant, f),
            secondaryFixed = lerpColor(start.secondaryFixed, end.secondaryFixed, f),
            secondaryFixedDim = lerpColor(start.secondaryFixedDim, end.secondaryFixedDim, f),
            onSecondaryFixed = lerpColor(start.onSecondaryFixed, end.onSecondaryFixed, f),
            onSecondaryFixedVariant = lerpColor(start.onSecondaryFixedVariant, end.onSecondaryFixedVariant, f),
            tertiaryFixed = lerpColor(start.tertiaryFixed, end.tertiaryFixed, f),
            tertiaryFixedDim = lerpColor(start.tertiaryFixedDim, end.tertiaryFixedDim, f),
            onTertiaryFixed = lerpColor(start.onTertiaryFixed, end.onTertiaryFixed, f),
            onTertiaryFixedVariant = lerpColor(start.onTertiaryFixedVariant, end.onTertiaryFixedVariant, f),
        )
    }

private fun lerpColor(
    start: Color,
    end: Color,
    fraction: Float,
): Color = lerp(start, end, fraction)
