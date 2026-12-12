@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.grabbit.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.grabbit.ui.theme.ComponentShapes
import com.grabbit.ui.theme.Motion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val MenuVerticalPadding: Dp = 8.dp
private val EmptyOffset = DpOffset.Zero

class PopupSession {
    val alpha = Animatable(0f)
    val scale = Animatable(Motion.PopupMotionScaleIn)
}

private val LocalPopupSession = staticCompositionLocalOf<PopupSession?> { null }

@Composable
fun PopupVisibility(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    val session = remember { PopupSession() }
    var retained by remember { mutableStateOf(visible) }
    if (visible) retained = true

    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(visible) {
        if (visible) {
            retained = true
            session.scale.snapTo(Motion.PopupMotionScaleIn)
            session.alpha.snapTo(0f)
            coroutineScope {
                launch { session.alpha.animateTo(1f, effectsSpec) }
                launch { session.scale.animateTo(1f, spatialSpec) }
            }
        } else if (retained) {
            coroutineScope {
                launch { session.alpha.animateTo(0f, effectsSpec) }
                launch { session.scale.animateTo(Motion.PopupMotionScaleOut, spatialSpec) }
            }
            retained = false
        }
    }

    if (retained || visible) {
        CompositionLocalProvider(LocalPopupSession provides session, content = content)
    }
}

@Composable
fun Modifier.popupMotion(): Modifier {
    val session = LocalPopupSession.current ?: return this
    return graphicsLayer {
        alpha = session.alpha.value.coerceIn(0f, 1f)
        scaleX = session.scale.value
        scaleY = session.scale.value
    }
}

@Composable
fun ExpressiveDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = EmptyOffset,
    properties: PopupProperties = PopupProperties(focusable = true),
    shape: Shape = ComponentShapes.MenuExteriorShape,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = expanded

    if (!transitionState.currentState && !transitionState.targetState) return

    DropdownMenuPopup(
        expanded = true,
        onDismissRequest = onDismissRequest,
        modifier = Modifier,
        offset = offset,
        properties = properties,
    ) {
        AnimatedVisibility(
            visibleState = transitionState,
            enter =
                fadeIn(animationSpec = Motion.popupEnter()) +
                    scaleIn(initialScale = Motion.PopupScaleIn, animationSpec = Motion.popupEnter()) +
                    expandVertically(expandFrom = Alignment.Top, animationSpec = Motion.popupEnter()),
            exit =
                fadeOut(animationSpec = Motion.popupExit()) +
                    scaleOut(targetScale = Motion.PopupScaleOut, animationSpec = Motion.popupExit()) +
                    shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = Motion.popupExit()),
            modifier = modifier,
        ) {
            Surface(
                shape = shape,
                color = containerColor,
                tonalElevation = MenuDefaults.TonalElevation,
                shadowElevation = MenuDefaults.ShadowElevation,
            ) {
                ProvideInsetHighlightShape(shape) {
                    Column(
                        modifier =
                            Modifier
                                .padding(vertical = MenuVerticalPadding)
                                .width(IntrinsicSize.Max)
                                .verticalScroll(rememberScrollState())
                                .fillMaxWidth(),
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: androidx.compose.ui.graphics.Color = AlertDialogDefaults.containerColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: androidx.compose.ui.window.DialogProperties =
        androidx.compose.ui.window
            .DialogProperties(),
    expanded: Boolean = true,
) {
    PopupVisibility(visible = expanded) {
        AlertDialog(
            onDismissRequest = onDismissRequest,
            confirmButton = confirmButton,
            modifier = modifier.popupMotion(),
            dismissButton = dismissButton,
            icon = icon,
            title = title,
            text = text,
            shape = shape,
            containerColor = containerColor,
            tonalElevation = tonalElevation,
            properties = properties,
        )
    }
}
