package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.designsystem.material.Backdrop
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.Material
import com.example.designsystem.material.material
import com.example.designsystem.motion.LoupeFlex
import com.example.designsystem.motion.LoupeMotion
import com.example.designsystem.motion.ReferenceFrameSeconds
import com.example.designsystem.motion.loupeActivationScale
import com.example.designsystem.motion.loupeClampX
import com.example.designsystem.motion.loupeDirectionlessAcceleration
import com.example.designsystem.motion.loupeFlex
import com.example.designsystem.motion.loupeFollowStep
import com.example.designsystem.motion.loupeLerp
import com.example.designsystem.motion.loupeLiftCenter
import com.example.designsystem.motion.loupeLowPassAlpha
import com.example.designsystem.motion.loupeSnapDistance
import com.example.designsystem.motion.loupeSpringStep
import com.example.designsystem.motion.loupeSpringStiffness
import com.example.designsystem.motion.loupeWindowedVelocity
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Palette
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A glass lens that magnifies what is under a finger, for a caret, a selection handle or anything inspected by touch.
 *
 * Put it in an overlay over the content it magnifies; [sourcePosition] is the finger in that overlay's pixels, and
 * [backdrop] the recording of the content, without the lens. It grows out of [originSize], the caret or handle under
 * the finger, while fading in, and lifts [lift] above the finger to a capsule of [lensSize]. It trails the finger on a
 * soft spring and stretches as the finger speeds up or slows down. Hidden, it shrinks back as the magnified view
 * collapses, and calls [onDismissed] once it has gone.
 */
@Composable
fun Magnifier(
    visible: Boolean,
    sourcePosition: Offset,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalBackdrop.current,
    originSize: DpSize = DpSize(2.dp, 24.dp),
    lensSize: DpSize = DpSize(115.dp, 85.dp),
    lift: Dp = 75.dp,
    magnification: Float = 1.25f,
    collapsedMagnification: Float = 0.125f,
    edgeInset: Dp = 8.dp,
    motion: LoupeMotion = LoupeMotion(),
    tracking: Boolean = visible,
    onDismissed: (() -> Unit)? = null,
) {
    if (!sourcePosition.x.isFinite() || !sourcePosition.y.isFinite()) return
    val density = LocalDensity.current
    val widthPx = with(density) { lensSize.width.toPx() }
    val heightPx = with(density) { lensSize.height.toPx() }
    val open = spring<Float>(motion.openRevealDampingRatio, loupeSpringStiffness(motion.openRevealResponseSeconds))
    val grow = spring<Float>(motion.openMorphDampingRatio, loupeSpringStiffness(motion.openMorphResponseSeconds))
    val close = spring<Float>(motion.closeDampingRatio, loupeSpringStiffness(motion.closeResponseSeconds))
    val settle = spring<Float>(motion.flex.trackingDampingRatio, loupeSpringStiffness(motion.flex.responseSeconds))

    var mounted by remember { mutableStateOf(visible) }
    var closing by remember { mutableStateOf(false) }
    val currentSource by rememberUpdatedState(sourcePosition)
    val dismissed by rememberUpdatedState(onDismissed)
    val follow = remember(motion) { LoupeFollow(sourcePosition) }
    val reveal = remember { Animatable(0f) }
    val morph = remember { Animatable(0f) }
    val activation = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            closing = false
            follow.snapTo(currentSource)
            // The lens starts a little squashed and relaxes on the stretch's own spring.
            activation.snapTo(1f)
            coroutineScope {
                launch { reveal.animateTo(1f, open) }
                launch { morph.animateTo(1f, grow) }
                launch { activation.animateTo(0f, settle) }
            }
        } else if (mounted) {
            closing = true
            coroutineScope {
                launch { reveal.animateTo(0f, close) }
                launch { morph.animateTo(0f, close) }
                launch { activation.animateTo(0f, close) }
            }
            mounted = false
            dismissed?.invoke()
        }
    }
    LaunchedEffect(mounted, motion) {
        if (!mounted) return@LaunchedEffect
        var last = 0L
        val snap = loupeSnapDistance(widthPx, heightPx)
        while (isActive) {
            val now = withFrameNanos { it }
            val elapsed = if (last == 0L) ReferenceFrameSeconds else (now - last) / NANOS_PER_SECOND
            last = now
            val target = currentSource
            // A finger far from the lens starts it afresh there rather than flying it across.
            if ((follow.position - target).getDistance() > snap) {
                follow.snapTo(target)
            } else {
                follow.advance(target, motion, elapsed)
            }
        }
    }
    if (!mounted) return

    val sample = rememberVelocitySample(follow.position, tracking)
    var origin by remember { mutableStateOf(Offset.Zero) }
    val dark = MaterialTheme.colorScheme.background.luminance() < DARK_LUMINANCE
    val background = if (dark) Palette.Black else Palette.White
    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }) {
        val viewWidth = constraints.maxWidth.toFloat()
        val viewHeight = constraints.maxHeight.toFloat()
        if (viewWidth < 1f || viewHeight < 1f) return@BoxWithConstraints
        // A lens bigger than its overlay is shrunk to fit, whole.
        val fit = minOf(1f, viewWidth / widthPx, viewHeight / heightPx)
        val width = (widthPx * fit).coerceAtLeast(1f)
        val height = (heightPx * fit).coerceAtLeast(1f)
        val startWidth = (with(density) { originSize.width.toPx() } * fit).coerceIn(1f, width)
        val startHeight = (with(density) { originSize.height.toPx() } * fit).coerceIn(1f, height)
        val center = follow.position
        val lensX = loupeClampX(center.x, 0f, viewWidth, width, with(density) { edgeInset.toPx() })
        val lensY = loupeLiftCenter(center.y, with(density) { lift.toPx() }, height, 0f, viewHeight)
        val left = lensX - width / 2f
        val top = lensY - height / 2f
        // Opening, the lens sits on the finger and grows from the caret, then lifts; the overshoot is kept.
        val p = morph.value
        val anchorX = (1f - p) * (center.x - lensX)
        val anchorY = (1f - p) * (center.y - lensY)
        val bodyScale = Offset(1f - (1f - p) * (1f - startWidth / width), 1f - (1f - p) * (1f - startHeight / height))
        val kick = loupeActivationScale(activation.value, motion.flex)
        val flexTarget = if (!tracking) {
            LoupeFlex()
        } else {
            loupeFlex(
                acceleration = sample.acceleration / density.density,
                velocity = sample.velocity / density.density,
                width = width / density.density,
                height = height / density.density,
                motion = motion.flex,
                bodyScale = bodyScale,
            )
        }
        val flexDamping = if (tracking) motion.flex.trackingDampingRatio else motion.flex.dampingRatio
        val flexStiffness = loupeSpringStiffness(motion.flex.responseSeconds)
        val stretch = rememberSpringOffset(flexTarget.scale, flexDamping, flexStiffness, Offset(1f, 1f), mounted)
        val driftDp = rememberSpringOffset(flexTarget.drift, flexDamping, flexStiffness, Offset.Zero, mounted)
        val drift = driftDp * density.density
        val zoom = if (closing) loupeLerp(p.coerceIn(0f, 1f), collapsedMagnification, magnification) else magnification
        val currentZoom by rememberUpdatedState(zoom)
        Box(
            Modifier
                .absoluteOffset { IntOffset(left.roundToInt(), top.roundToInt()) }
                .graphicsLayer {
                    alpha = reveal.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin.Center
                    scaleX = bodyScale.x * stretch.x * kick.x
                    scaleY = bodyScale.y * stretch.y * kick.y
                    translationX = anchorX + drift.x
                    translationY = anchorY + drift.y
                }
                .size(with(density) { width.toDp() }, with(density) { height.toDp() })
                .material(
                    shape = AppCorners.Circle,
                    color = Palette.Transparent,
                    material = LensGlass,
                    backdrop = backdrop,
                    magnify = true,
                    focus = { origin + follow.samplePosition },
                    zoom = { currentZoom },
                    underlay = background,
                ),
        )
    }
}

/** Where the lens is and the point it magnifies, stepped each frame by [loupeFollowStep]. */
@Stable
private class LoupeFollow(initial: Offset) {
    var position by mutableStateOf(initial)
        private set
    var samplePosition by mutableStateOf(initial)
        private set
    private var velocity = Offset.Zero

    fun snapTo(target: Offset) {
        position = target
        samplePosition = target
        velocity = Offset.Zero
    }

    fun advance(target: Offset, motion: LoupeMotion, elapsedSeconds: Float) {
        val frame = loupeFollowStep(position, velocity, samplePosition, target, motion, elapsedSeconds)
        velocity = frame.velocity
        if (frame.position != position) position = frame.position
        if (frame.model != samplePosition) samplePosition = frame.model
    }
}

private class VelocitySample(val velocity: Offset, val acceleration: Offset)

/**
 * The speed and directionless acceleration of [position]: speed fitted over 56 ms, acceleration from the speed 56 ms
 * before, smoothed over 100 ms, so pointer rounding cannot set the lens trembling.
 */
@Composable
private fun rememberVelocitySample(position: Offset, enabled: Boolean): VelocitySample {
    val current by rememberUpdatedState(position)
    var sample by remember { mutableStateOf(VelocitySample(Offset.Zero, Offset.Zero)) }
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        val times = LongArray(SAMPLES)
        val xs = FloatArray(SAMPLES)
        val ys = FloatArray(SAMPLES)
        var size = 0
        val speedTimes = LongArray(SAMPLES)
        val speedX = FloatArray(SAMPLES)
        val speedY = FloatArray(SAMPLES)
        var speeds = 0
        var acceleration = Offset.Zero
        var last = 0L
        val smoothing = 1f - kotlin.math.exp(-ReferenceFrameSeconds / ACCELERATION_SMOOTHING)
        while (isActive) {
            val now = withFrameNanos { it }
            val elapsed = if (last == 0L) ReferenceFrameSeconds else (now - last) / NANOS_PER_SECOND
            last = now
            if (size == SAMPLES) {
                times.copyInto(times, 0, 1)
                xs.copyInto(xs, 0, 1)
                ys.copyInto(ys, 0, 1)
                size--
            }
            times[size] = now
            xs[size] = current.x
            ys[size] = current.y
            size++
            val velocity = loupeWindowedVelocity(times, xs, ys, size, WINDOW_NANOS) ?: continue
            if (speeds == SAMPLES) {
                speedTimes.copyInto(speedTimes, 0, 1)
                speedX.copyInto(speedX, 0, 1)
                speedY.copyInto(speedY, 0, 1)
                speeds--
            }
            speedTimes[speeds] = now
            speedX[speeds] = velocity.x
            speedY[speeds] = velocity.y
            speeds++
            val reference = now - WINDOW_NANOS
            val earlier = (speeds - 1 downTo 0).firstOrNull { speedTimes[it] <= reference }
            if (earlier != null) {
                val span = (now - speedTimes[earlier]) / NANOS_PER_SECOND
                if (span > MIN_SPAN) {
                    val before = Offset(speedX[earlier], speedY[earlier])
                    val instant = loupeDirectionlessAcceleration(velocity, before, span)
                    acceleration += (instant - acceleration) * loupeLowPassAlpha(smoothing, elapsed)
                    sample = VelocitySample(velocity, acceleration)
                }
            } else {
                sample = VelocitySample(velocity, acceleration)
            }
        }
    }
    return sample
}

private class SpringHolder(initial: Offset) {
    var value by mutableStateOf(initial)
    var velocity = Offset.Zero
}

/** An offset springing toward [target] every frame, keeping its speed when [target] moves. */
@Composable
private fun rememberSpringOffset(
    target: Offset,
    dampingRatio: Float,
    stiffness: Float,
    initial: Offset,
    enabled: Boolean,
): Offset {
    val holder = remember { SpringHolder(initial) }
    val currentTarget by rememberUpdatedState(target)
    val currentDamping by rememberUpdatedState(dampingRatio)
    LaunchedEffect(stiffness, enabled) {
        if (!enabled) return@LaunchedEffect
        var last = 0L
        while (isActive) {
            val now = withFrameNanos { it }
            val elapsed = if (last == 0L) ReferenceFrameSeconds else (now - last) / NANOS_PER_SECOND
            last = now
            val frame = loupeSpringStep(
                holder.value, holder.velocity, currentTarget, currentDamping, stiffness, elapsed,
            )
            holder.velocity = frame.velocity
            if (frame.position != holder.value) holder.value = frame.position
        }
    }
    return holder.value
}

/** The lens: clear glass that bends at its edge and does not frost what it magnifies. */
private val LensGlass = Material(refraction = 0.375f)

private const val NANOS_PER_SECOND = 1_000_000_000f
private const val SAMPLES = 24
private const val WINDOW_NANOS = 56_000_000L
private const val ACCELERATION_SMOOTHING = 0.1f
private const val MIN_SPAN = 1f / 240f
private const val DARK_LUMINANCE = 0.5f
