package com.example.designsystem.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.exp

/**
 * How an alert comes and goes. It arrives from a little larger than its size, settling in as it fades up and the page
 * dims; it leaves by fading only, keeping its size. All three move together over [DurationMillis].
 */
object AlertMotion {
    /** The alert starts this much larger than its size. */
    const val InitialScale = 1.2f
    const val DurationMillis = 404

    /**
     * A spring with no overshoot, stiff enough to come within a thousandth of its end in [DurationMillis]:
     * (1 + w t) e^(-w t) = 0.001 at t = 0.404 s.
     */
    private const val AngularFrequency = 22.854984466344746

    /** The spring's path from start to end, as an easing curve over [DurationMillis]. */
    val Timing = Easing { fraction ->
        when {
            fraction <= 0f -> 0f
            fraction >= 1f -> 1f
            else -> {
                val position = AngularFrequency * (DurationMillis / 1000.0) * fraction
                (1.0 - (1.0 + position) * exp(-position)).toFloat()
            }
        }
    }

    fun <T> spec(): TweenSpec<T> = tween(DurationMillis, easing = Timing)

    /**
     * Shows ([visible] true) or hides an alert by its [scale], [opacity] and the page's [dimming]. Hiding keeps the
     * scale where it is. Interrupted, each keeps its value, so turning back carries on from there.
     */
    suspend fun animate(
        visible: Boolean,
        scale: Animatable<Float, AnimationVector1D>,
        opacity: Animatable<Float, AnimationVector1D>,
        dimming: Animatable<Float, AnimationVector1D>,
    ) = coroutineScope {
        val timing = spec<Float>()
        if (visible) launch { scale.animateTo(1f, timing) }
        launch { opacity.animateTo(if (visible) 1f else 0f, timing) }
        launch { dimming.animateTo(if (visible) 1f else 0f, timing) }
    }
}
