package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A bounded number with − and + on either side. Each step ticks, the digits roll the way the number moved, and
 * holding a button repeats, faster the longer it is held. At a limit its button dims, and pushing past it nudges the
 * number toward the press and refuses with a haptic.
 */
@Composable
fun NumberField(
    value: Int,
    onValueChange: (Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    range: IntRange = 0..99,
    step: Int = 1,
    format: (Long) -> String = { it.toString() },
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val nudge = remember { Animatable(0f) }
    val latest by rememberUpdatedState(value)
    val latestChange by rememberUpdatedState(onValueChange)

    fun bump(direction: Int): Boolean {
        val next = latest + direction * step
        if (next !in range) {
            haptics.reject()
            scope.launch {
                nudge.snapTo(direction * NUDGE_DP)
                nudge.animateTo(0f, Motion.Bouncy.spec())
            }
            return false
        }
        haptics.tick()
        latestChange(next)
        return true
    }

    Row(
        modifier
            .height(Sizes.Control.LG)
            .material(AppCorners.Capsule, shown.fill(colors.secondaryContainer), shown)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat())
                setProgress { target ->
                    latestChange(target.toInt().coerceIn(range))
                    true
                }
            }
            .padding(horizontal = Spacing.XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        StepButton(Icons.Minus, enabled = value - step >= range.first) { bump(-1) }
        Box(
            Modifier
                .widthIn(min = Sizes.Control.MD)
                .graphicsLayer { translationX = nudge.value * density },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedCounter(
                value.toLong(),
                MaterialTheme.typography.titleMedium.copy(
                    color = colors.onSurface,
                    fontWeight = TextWeight.Semibold,
                    fontFeatureSettings = "tnum",
                ),
                format = format,
            )
        }
        StepButton(Icons.Add, enabled = value + step <= range.last) { bump(1) }
    }
}

/** One of the two buttons: a press steps once; holding repeats, speeding up, until a step is refused. */
@Composable
private fun StepButton(icon: IconAsset, enabled: Boolean, onStep: () -> Boolean) {
    val step by rememberUpdatedState(onStep)
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .size(Sizes.Control.MD)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    val repeating: kotlinx.coroutines.Job
                    scope.launch { scale.animateTo(PRESSED_SCALE, Motion.Press.spec()) }
                    step()
                    repeating = scope.launch {
                        delay(Hold.Settle)
                        var wait = REPEAT_START_MILLIS
                        while (step()) {
                            delay(wait)
                            wait = (wait * REPEAT_SPEEDUP).toLong().coerceAtLeast(REPEAT_FASTEST_MILLIS)
                        }
                    }
                    waitForUpOrCancellation()
                    repeating.cancel()
                    scope.launch { scale.animateTo(1f, Motion.Bouncy.spec()) }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, size = Sizes.Icon.MD, tint = MaterialTheme.colorScheme.onSurface)
    }
}

private val NUDGE_DP = 6.dp.value
private const val PRESSED_SCALE = 0.86f
private const val REPEAT_START_MILLIS = 140L
private const val REPEAT_SPEEDUP = 0.82f
private const val REPEAT_FASTEST_MILLIS = 40L
