package com.example.designsystem.motion

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * The kit's haptics: one short, quiet feel per kind of moment, so every control that ticks, toggles or confirms feels
 * the same. They follow the system's touch-feedback setting, as all view haptics do.
 */
@Stable
class Haptics internal constructor(private val view: View) {
    /** A value moved one step: a slider detent, a picker row, a counter. The lightest feel. */
    fun tick() = perform(if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK)

    /** A choice changed: a segment, a chip, a tab, a radio. */
    fun select() = perform(if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK)

    /** A switch or checkbox turned on or off. */
    fun toggle(on: Boolean) = perform(
        when {
            Build.VERSION.SDK_INT >= 34 -> if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF
            else -> HapticFeedbackConstants.CONTEXT_CLICK
        },
    )

    /** A drag crossed the point where letting go will act: a swipe action, a pull past an edge. */
    fun threshold() = perform(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CONTEXT_CLICK,
    )

    /** Something finished as asked: a hold completed, a copy, a confirm. */
    fun confirm() = perform(HapticFeedbackConstants.CONFIRM)

    /** Something was refused: a limit reached, a wrong value. */
    fun reject() = perform(HapticFeedbackConstants.REJECT)

    /** A long press took hold. */
    fun longPress() = perform(HapticFeedbackConstants.LONG_PRESS)

    private fun perform(constant: Int) {
        view.performHapticFeedback(constant)
    }
}

/** The kit's haptics for this screen. */
@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}
