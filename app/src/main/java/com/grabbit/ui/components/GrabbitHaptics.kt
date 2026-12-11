package com.grabbit.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

enum class GrabbitHapticEvent {
    PRESS,
    TOGGLE_ON,
    TOGGLE_OFF,
    CONFIRM,
    REJECT,
    LONG_PRESS,
    DRAG_START,
    DRAG_SNAP,
    SEGMENT_TICK,
}

class GrabbitHaptics(
    private val feedback: HapticFeedback,
) {
    fun perform(event: GrabbitHapticEvent) {
        feedback.performHapticFeedback(event.platformType())
    }

    fun press() = perform(GrabbitHapticEvent.PRESS)

    fun toggle(checked: Boolean) = perform(if (checked) GrabbitHapticEvent.TOGGLE_ON else GrabbitHapticEvent.TOGGLE_OFF)

    fun confirm() = perform(GrabbitHapticEvent.CONFIRM)

    fun reject() = perform(GrabbitHapticEvent.REJECT)

    fun longPress() = perform(GrabbitHapticEvent.LONG_PRESS)

    fun dragStart() = perform(GrabbitHapticEvent.DRAG_START)

    fun dragSnap() = perform(GrabbitHapticEvent.DRAG_SNAP)

    fun segmentTick() = perform(GrabbitHapticEvent.SEGMENT_TICK)

    private fun GrabbitHapticEvent.platformType(): HapticFeedbackType =
        when (this) {
            GrabbitHapticEvent.PRESS -> HapticFeedbackType.VirtualKey
            GrabbitHapticEvent.TOGGLE_ON -> HapticFeedbackType.ToggleOn
            GrabbitHapticEvent.TOGGLE_OFF -> HapticFeedbackType.ToggleOff
            GrabbitHapticEvent.CONFIRM -> HapticFeedbackType.Confirm
            GrabbitHapticEvent.REJECT -> HapticFeedbackType.Reject
            GrabbitHapticEvent.LONG_PRESS -> HapticFeedbackType.LongPress
            GrabbitHapticEvent.DRAG_START -> HapticFeedbackType.GestureThresholdActivate
            GrabbitHapticEvent.DRAG_SNAP -> HapticFeedbackType.GestureEnd
            GrabbitHapticEvent.SEGMENT_TICK -> HapticFeedbackType.SegmentTick
        }
}

@Composable
fun rememberGrabbitHaptics(): GrabbitHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { GrabbitHaptics(feedback) }
}
