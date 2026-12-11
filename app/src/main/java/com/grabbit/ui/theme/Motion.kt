package com.grabbit.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.grabbit.core.Timing

object Motion {
    // Metrolist / Material 3 Expressive spring parameters.
    const val SpatialFastDampingRatio: Float = 0.6f
    const val SpatialFastStiffness: Float = 800f
    const val SpatialDefaultDampingRatio: Float = 0.8f
    const val SpatialDefaultStiffness: Float = 380f
    const val SpatialSlowDampingRatio: Float = 0.8f
    const val SpatialSlowStiffness: Float = 200f
    const val EffectsFastDampingRatio: Float = 1.0f
    const val EffectsFastStiffness: Float = 3800f
    const val EffectsDefaultDampingRatio: Float = 1.0f
    const val EffectsDefaultStiffness: Float = 1600f
    const val EffectsSlowDampingRatio: Float = 1.0f
    const val EffectsSlowStiffness: Float = 800f

    const val PopupEnterDampingRatio: Float = 0.7f
    const val PopupEnterStiffness: Float = 500f
    const val PopupExitDampingRatio: Float = 0.8f
    const val PopupExitStiffness: Float = 600f
    const val PopupScaleIn: Float = 0.85f
    const val PopupScaleOut: Float = 0.85f

    const val NavScaleIn: Float = 0.96f
    const val NavScaleOut: Float = 0.96f

    fun <T> spatialFast(): SpringSpec<T> =
        spring(dampingRatio = SpatialFastDampingRatio, stiffness = SpatialFastStiffness)

    fun <T> spatialDefault(): SpringSpec<T> =
        spring(dampingRatio = SpatialDefaultDampingRatio, stiffness = SpatialDefaultStiffness)

    fun <T> spatialSlow(): SpringSpec<T> =
        spring(dampingRatio = SpatialSlowDampingRatio, stiffness = SpatialSlowStiffness)

    fun <T> effectsFast(): SpringSpec<T> =
        spring(dampingRatio = EffectsFastDampingRatio, stiffness = EffectsFastStiffness)

    fun <T> effectsDefault(): SpringSpec<T> =
        spring(dampingRatio = EffectsDefaultDampingRatio, stiffness = EffectsDefaultStiffness)

    fun <T> effectsSlow(): SpringSpec<T> =
        spring(dampingRatio = EffectsSlowDampingRatio, stiffness = EffectsSlowStiffness)

    val StandardEasing: Easing = FastOutSlowInEasing

    val EmphasisEasing: Easing = LinearOutSlowInEasing

    val NavDurationMs: Int = Timing.NAV_ANIMATION_DURATION_MS

    val FloatingSnapDurationMs: Int = Timing.FLOATING_SNAP_DURATION_MS

    val QueuePanelDurationMs: Int = Timing.QUEUE_PANEL_ANIMATION_DURATION_MS

    val ListItemAppearMs: Int = 220

    val ListItemDisappearMs: Int = 160

    val ProgressChangeMs: Int = 120

    val StatusChangeMs: Int = 200

    val PressMs: Int = 100

    val TerminalFeedbackHoldMs: Int = 150

    val DialogMs: Int = 220

    val BottomSheetMs: Int = 220

    val FabMs: Int = 200

    val EmptyStateMs: Int = 250

    val NavSpec: SpringSpec<Float> = spatialDefault()

    val NavSlideSpec: SpringSpec<IntOffset> = spatialDefault()

    val ListItemAppearSpec: SpringSpec<Float> = spatialDefault()

    val ListItemDisappearSpec: SpringSpec<Float> = effectsFast()

    val ListItemSlideSpec: SpringSpec<IntOffset> = spatialDefault()

    val ListItemDisappearSlideSpec: SpringSpec<IntOffset> = spatialDefault()

    val ProgressChangeSpec =
        tween<Float>(durationMillis = ProgressChangeMs, easing = StandardEasing)

    val StatusChangeSpec: SpringSpec<Float> = effectsDefault()

    val StatusColorSpec: SpringSpec<Color> = effectsDefault()

    val PressSpec: SpringSpec<Float> = spatialFast()

    val DialogSpec: SpringSpec<Float> = spatialDefault()

    val BottomSheetSpec: SpringSpec<Float> = spatialDefault()

    val FabSpec: SpringSpec<Float> = spatialFast()

    val EmptyStateSpec: SpringSpec<Float> = spatialDefault()

    val EmptyStateSlideSpec: SpringSpec<IntOffset> = spatialDefault()

    val PressedScale: Float = 0.96f

    val TerminalPopScale: Float = 1.04f

    val NavSlideDp: Dp = 16.dp

    val ListItemSlideDp: Dp = 8.dp

    val EmptyStateSlideDp: Dp = 12.dp

    val PlatformChangeMs: Int = Timing.PLATFORM_COLOR_DURATION_MS

    val PlatformTransitionMs: Int = Timing.PLATFORM_TRANSITION_DURATION_MS

    val PlatformInactiveAlpha: Float = 0.45f
    val PlatformActiveAlpha: Float = 1.0f

    val PlatformInactiveScale: Float = 0.92f
    val PlatformActiveScale: Float = 1.0f

    val PlatformChangeSpec: SpringSpec<Float> = effectsFast()

    val PlatformColorSpec: SpringSpec<Color> = effectsFast()

    val PlatformTransitionSpec: SpringSpec<Float> = spatialDefault()

    val PlatformResizeSpec: SpringSpec<IntSize> = spatialDefault()
}
