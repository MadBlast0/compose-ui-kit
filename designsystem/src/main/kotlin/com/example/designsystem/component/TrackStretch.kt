package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.reducedMotion
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * How far a slider's track is stretched past one of its ends, the same elastic give [Slider] has: dragged past an
 * end the track lengthens toward the finger and thins a little, harder to pull the further it goes, and springs back
 * when let go. Feed it the finger with [follow] while dragging and [release] at the end; draw it with [trackStretch].
 */
@Stable
class TrackStretch internal constructor(
    private val scope: CoroutineScope,
    internal val limit: Float,
    private val enabled: Boolean = true,
) {
    private val amount = Animatable(0f)

    /** Signed pixels past an end: negative past the start, positive past the end. */
    val value: Float get() = amount.value

    /** The finger is at [x] on a track [width] wide. */
    fun follow(x: Float, width: Float) {
        if (!enabled) return
        val over = when {
            x < 0f -> x
            x > width -> x - width
            else -> 0f
        }
        scope.launch { amount.snapTo(rubberBand(over, limit, STRETCH_RESISTANCE)) }
    }

    /** The finger has let go: the track springs back. */
    fun release() {
        scope.launch { amount.animateTo(0f, Motion.Bouncy.spec()) }
    }
}

@Composable
fun rememberTrackStretch(): TrackStretch {
    val scope = rememberCoroutineScope()
    val limit = with(LocalDensity.current) { Sizes.Gesture.Overdrag.toPx() }
    // Reduced motion keeps the track still.
    val enabled = !reducedMotion
    return remember(scope, limit, enabled) { TrackStretch(scope, limit, enabled) }
}

/** Draws this track stretched by [stretch], from the end opposite the pull. Touches are not affected. */
fun Modifier.trackStretch(stretch: TrackStretch): Modifier = graphicsLayer {
    val pulled = stretch.value
    if (pulled == 0f) return@graphicsLayer
    val reach = abs(pulled)
    scaleX = 1f + reach / size.width.coerceAtLeast(1f)
    scaleY = 1f - STRETCH_THINNING * (reach / stretch.limit).coerceIn(0f, 1f)
    // Past the end it grows from the start; past the start it grows from the end.
    transformOrigin = TransformOrigin(if (pulled > 0f) 0f else 1f, 0.5f)
}

private const val STRETCH_RESISTANCE = 0.55f
private const val STRETCH_THINNING = 0.18f
