package com.example.designsystem.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ButtonShape = AppCorners.Buttons.Primary
private const val FILL_ALPHA = Opacity.Quiet
private const val PRESSED_SCALE = MotionScale.PressLight
private const val CONFIRMED_MILLIS = Hold.Brief

/**
 * A destructive action that needs more than a tap. The fill advances while held, springs back on release,
 * and a quick re-press resumes from where it was. Screen readers can activate it directly.
 */
@Composable
fun HoldToConfirm(
    label: String,
    confirmedLabel: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    icon: IconAsset? = null,
    holdMillis: Int = 1000,
) {
    val colors = MaterialTheme.colorScheme
    val danger = AppTheme.colors.danger
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val latestConfirmed by rememberUpdatedState(onConfirmed)
    val fill = remember { Animatable(0f) }
    var pressed by remember { mutableStateOf(false) }
    var confirmed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, Motion.Press.spec(), label = "holdPress")

    suspend fun complete() {
        confirmed = true
        pressed = false
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        latestConfirmed()
        delay(CONFIRMED_MILLIS)
        fill.animateTo(0f, Motion.Smooth.spec())
        confirmed = false
    }

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(Sizes.Control.Default)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(ButtonShape)
            .drawBehind {
                drawRect(danger.copy(alpha = FILL_ALPHA), size = Size(size.width * fill.value, size.height))
            }
            .border(Sizes.Stroke.Thin, colors.outlineVariant, ButtonShape)
            .semantics {
                role = Role.Button
                onClick {
                    coroutineScope.launch { complete() }
                    true
                }
            }
            .pointerInput(holdMillis) {
                awaitEachGesture {
                    awaitFirstDown()
                    var job: Job? = null
                    if (!confirmed) {
                        pressed = true
                        job = coroutineScope.launch {
                            val remaining = ((1f - fill.value) * holdMillis).toInt()
                            fill.animateTo(1f, tween(remaining, easing = Ease.Linear))
                            complete()
                        }
                    }
                    waitForUpOrCancellation()
                    if (!confirmed) {
                        job?.cancel()
                        pressed = false
                        coroutineScope.launch { fill.animateTo(0f, Motion.Smooth.spec()) }
                    }
                }
            }
            .animateContentSize(Motion.Soft.spec())
            .padding(horizontal = Spacing.LGPlus),
        horizontalArrangement = Arrangement.spacedBy(Spacing.XSPlus),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shownIcon = if (confirmed) Icons.Tick else icon
        shownIcon?.let { Icon(it, contentDescription = null, size = Sizes.Icon.MD, tint = colors.onSurface) }
        AnimatedLabel(
            text = if (confirmed) confirmedLabel else label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = colors.onSurface,
                fontSize = TextSize.MD,
                fontWeight = TextWeight.Medium,
            ),
            animateSize = false,
        )
    }
}
