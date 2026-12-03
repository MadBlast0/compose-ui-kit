package com.example.designsystem.material

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.SpringToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** How a lens moves: a thumb rises with a little overshoot and settles slowly, an indicator does both quickly. */
enum class LensKind(internal val rise: SpringToken, internal val fall: SpringToken) {
    /** A switch's or a slider's thumb. */
    Thumb(Motion.LensLift, Motion.LensSettle),

    /** The marker under the chosen segment or tab. */
    Indicator(Motion.IndicatorLift, Motion.IndicatorLift),
}

/**
 * Whether a control's thumb or indicator is lifted into a lens: 0 at rest, 1 while held. Lift it when a finger goes
 * down and settle it when the finger comes up. A quick tap still shows the lens, held up for at least [Hold.Press].
 */
@Stable
class LensLift internal constructor(private val scope: CoroutineScope, private val kind: LensKind) {
    private val lift = Animatable(0f, VISIBILITY)
    private var liftedAt = 0L
    private var settling: Job? = null

    /** 0 at rest, 1 fully lifted. */
    val progress: Float get() = lift.value

    fun lift() {
        settling?.cancel()
        settling = null
        if (lift.targetValue < 1f) liftedAt = SystemClock.uptimeMillis()
        scope.launch { lift.animateTo(1f, kind.rise.spec()) }
    }

    fun settle() {
        settling?.cancel()
        settling = scope.launch {
            val held = SystemClock.uptimeMillis() - liftedAt
            if (held < Hold.Press) delay(Hold.Press - held)
            lift.animateTo(0f, kind.fall.spec())
        }
    }

    private companion object {
        const val VISIBILITY = 0.001f
    }
}

@Composable
fun rememberLensLift(kind: LensKind): LensLift {
    val scope = rememberCoroutineScope()
    return remember(scope, kind) { LensLift(scope, kind) }
}

/**
 * Draws this element as a lens over what [LensScope] recorded under it: at rest it is drawn in [color] alone, and as
 * [lift] rises it grows to [lifted] times its size and turns to clear glass in [material], bending and magnifying
 * what is under it. [beneath] is what lies under the control itself, usually the page's [LocalBackdrop], so clear
 * parts of the control show the page rather than nothing. [velocity], in the lens's own widths per second, stretches
 * it along its travel and thins it across, as a drop of liquid would.
 */
@Composable
fun Modifier.lens(
    lift: LensLift,
    shape: Shape,
    color: Color,
    lifted: Float,
    beneath: Backdrop?,
    material: Material = Material.Lens,
    velocity: () -> Float = { 0f },
): Modifier {
    val progress = lift.progress
    val glass = Material(
        frost = 0f,
        refraction = material.refraction * progress,
        dispersion = material.dispersion * progress,
    )
    return this
        .graphicsLayer {
            val grow = 1f + (lifted - 1f) * lift.progress
            val stretch = (abs(velocity()) / FULL_STRETCH_SPEED).coerceAtMost(MAX_STRETCH)
            scaleX = grow * (1f + stretch * STRETCH_ALONG)
            scaleY = grow * (1f - stretch * STRETCH_ACROSS)
        }
        .material(shape, color, glass, beneath = beneath, magnify = true)
}

/**
 * The colour of a lens that is solid [rest] at rest and only a faint wash of it while lifted, for a thumb that is
 * also its own resting look, such as a switch's.
 */
fun LensLift.thumbColor(rest: Color): Color = rest.copy(alpha = rest.alpha * (1f - (1f - LENS_WASH) * progress))

/**
 * The colour of a lens drawn over a resting indicator of its own, such as a segmented control's: clear at rest, where
 * the indicator under it shows, and a faint wash of [rest] while lifted, as the indicator under it fades.
 */
fun LensLift.lensColor(rest: Color): Color = rest.copy(alpha = rest.alpha * LENS_WASH * progress)

/** How solid a resting indicator under a lens is as the lens lifts over it. */
val LensLift.restAlpha: Float get() = 1f - progress

/**
 * Records [content] for a [lens] in [lens] to sample, and draws [lens] over it. With [enabled] false, [content] is
 * drawn alone and nothing is recorded. The scope takes its size from [content]; [lens] fills it and may draw past it.
 */
@Composable
fun LensScope(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    lens: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    if (!enabled) {
        Box(modifier, propagateMinConstraints = true) { Box(content = content) }
        return
    }
    val recording = rememberBackdrop()
    Box(modifier, propagateMinConstraints = true) {
        Box(Modifier.backdropSource(recording), content = content)
        CompositionLocalProvider(LocalBackdrop provides recording) { Box(Modifier.matchParentSize(), content = lens) }
    }
}

/** How much of the colour a lifted lens keeps, so its edge still reads against what it magnifies. */
private const val LENS_WASH = 0.1f

/** Speed, in lens widths per second, at which the stretch reaches [MAX_STRETCH]. */
private const val FULL_STRETCH_SPEED = 25f
private const val MAX_STRETCH = 0.2f

/** How far a stretch lengthens the lens along its travel and thins it across, per unit of stretch. */
private const val STRETCH_ALONG = 0.75f
private const val STRETCH_ACROSS = 0.25f
