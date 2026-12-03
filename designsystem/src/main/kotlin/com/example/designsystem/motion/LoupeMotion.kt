package com.example.designsystem.motion

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sqrt
import kotlin.math.tanh

/** One frame at 60 Hz, the cadence the follow filter's coefficient is given in. */
internal const val ReferenceFrameSeconds = 1f / 60f

/** The longest frame a step accepts, so a stall cannot fling the lens across the screen. */
private const val MaxFrameSeconds = 0.1f

/** Each frame is integrated in steps no longer than this, so a slow frame cannot overshoot or diverge. */
private const val MaxSubstepSeconds = 1f / 120f

/** Within this distance of its target, a follower parks there. */
private const val ParkDistance = 0.05f

/** Below this speed, a parked follower drops what speed it has left. */
private const val ParkSpeed = 0.5f

/**
 * How a magnifier lens moves. Springs are given as a damping ratio and a response, the period of the undamped spring;
 * [loupeSpringStiffness] turns a response into a stiffness.
 */
@Immutable
data class LoupeMotion(
    /** The finger's weight in the per-60 Hz filter the lens's centre follows, rescaled to the real frame time. */
    val followLowPass: Float = 0.3f,
    val followDampingRatio: Float = 0.7f,
    val followResponseSeconds: Float = 0.2f,
    /** The lens fading in where it is. */
    val openRevealDampingRatio: Float = 1f,
    val openRevealResponseSeconds: Float = 0.4f,
    /** The lens growing and lifting off the finger, with a slight overshoot. */
    val openMorphDampingRatio: Float = 0.8f,
    val openMorphResponseSeconds: Float = 0.5f,
    val closeDampingRatio: Float = 1f,
    val closeResponseSeconds: Float = 0.23f,
    val flex: LoupeFlexMotion = LoupeFlexMotion(),
)

/**
 * How the lens stretches with the finger's acceleration, not its speed: dragging steadily leaves it round; speeding up
 * stretches it along the way it moves and thins it across; slowing down does the opposite. Its leading edge stays put
 * while it does, so it reads as liquid rather than sliding.
 */
@Immutable
data class LoupeFlexMotion(
    val minScale: Float = 0.75f,
    val maxScale: Float = 1.15f,
    /** The most it may change, in dp; it only limits lenses smaller than twice this. */
    val scalePoints: Float = 100f,
    /** Acceleration, in dp per second squared, that stretches it fully. */
    val normalization: Float = 2500f,
    val dampingRatio: Float = 1f,
    val responseSeconds: Float = 0.5f,
    val trackingDampingRatio: Float = 0.9f,
    /** How much narrower and taller the lens starts when it appears, settling as it opens. */
    val activationSquash: Float = 0.02f,
    val activationStretch: Float = 0.012f,
    val activationEnabled: Boolean = true,
    val enabled: Boolean = true,
)

/** A stretch and the shift that keeps the leading edge in place. None when nothing moves. */
@Immutable
data class LoupeFlex(val scale: Offset = Offset(1f, 1f), val drift: Offset = Offset.Zero)

/** One step of a follower: where the lens is, its speed, and the filtered point it heads for and samples at. */
@Immutable
internal data class LoupeFollowFrame(val position: Offset, val velocity: Offset, val model: Offset)

/** The stiffness of a spring whose undamped period is [responseSeconds]. */
fun loupeSpringStiffness(responseSeconds: Float): Float {
    val angular = 2f * PI.toFloat() / responseSeconds
    return angular * angular
}

/** A per-60 Hz filter coefficient rescaled to [elapsedSeconds], so its time constant holds at any frame rate. */
internal fun loupeLowPassAlpha(alphaPerFrame: Float, elapsedSeconds: Float): Float {
    val frame = elapsedSeconds.coerceIn(0f, MaxFrameSeconds) / ReferenceFrameSeconds
    return 1f - (1f - alphaPerFrame).pow(frame)
}

internal fun loupeLowPass(current: Offset, target: Offset, alphaPerFrame: Float, elapsedSeconds: Float): Offset {
    if (current == target) return target
    val alpha = loupeLowPassAlpha(alphaPerFrame, elapsedSeconds)
    return Offset(current.x + (target.x - current.x) * alpha, current.y + (target.y - current.y) * alpha)
}

/**
 * One frame of the lens following the finger. Two points are kept: [model], the finger filtered toward [target],
 * which is what the lens magnifies; and [position], where the lens body is, springing after [model]. Filtering the
 * body instead would fold the spring's lag into the filter and leave the lens trailing about twice as far behind.
 */
internal fun loupeFollowStep(
    position: Offset,
    velocity: Offset,
    model: Offset,
    target: Offset,
    motion: LoupeMotion,
    elapsedSeconds: Float,
): LoupeFollowFrame {
    val dt = elapsedSeconds.coerceIn(0f, MaxFrameSeconds)
    if (dt <= 0f) return LoupeFollowFrame(position, velocity, model)
    if ((model - target).getDistance() < ParkDistance &&
        (position - model).getDistance() < ParkDistance &&
        velocity.getDistance() < ParkSpeed
    ) {
        return LoupeFollowFrame(target, Offset.Zero, target)
    }
    val goal = loupeLowPass(model, target, motion.followLowPass, dt)
    val stiffness = loupeSpringStiffness(motion.followResponseSeconds)
    val damping = 2f * motion.followDampingRatio * sqrt(stiffness)
    var integrated = position
    var current = velocity
    var remaining = dt
    while (remaining > 0f) {
        val step = minOf(remaining, MaxSubstepSeconds)
        current = Offset(
            current.x + (stiffness * (goal.x - integrated.x) - damping * current.x) * step,
            current.y + (stiffness * (goal.y - integrated.y) - damping * current.y) * step,
        )
        integrated += current * step
        remaining -= step
    }
    return LoupeFollowFrame(integrated, current, goal)
}

/** One frame of a spring toward [target] that keeps its speed when [target] moves. */
internal fun loupeSpringStep(
    position: Offset,
    velocity: Offset,
    target: Offset,
    dampingRatio: Float,
    stiffness: Float,
    elapsedSeconds: Float,
): LoupeFollowFrame {
    val dt = elapsedSeconds.coerceIn(0f, MaxFrameSeconds)
    if (dt <= 0f) return LoupeFollowFrame(position, velocity, target)
    if ((position - target).getDistance() < ParkDistance && velocity.getDistance() < ParkSpeed) {
        return LoupeFollowFrame(target, Offset.Zero, target)
    }
    val damping = 2f * dampingRatio * sqrt(stiffness)
    var integrated = position
    var current = velocity
    var remaining = dt
    while (remaining > 0f) {
        val step = minOf(remaining, MaxSubstepSeconds)
        current = Offset(
            current.x + (stiffness * (target.x - integrated.x) - damping * current.x) * step,
            current.y + (stiffness * (target.y - integrated.y) - damping * current.y) * step,
        )
        integrated += current * step
        remaining -= step
    }
    return LoupeFollowFrame(integrated, current, target)
}

/** The lens's centre on its lift axis: [lift] above the finger while it fits, otherwise pushed toward the middle. */
internal fun loupeLiftCenter(finger: Float, lift: Float, extent: Float, lower: Float, upper: Float): Float {
    val minimum = lower + extent / 2f
    val maximum = upper - extent / 2f
    if (maximum < minimum) return (lower + upper) / 2f
    return (finger - lift).coerceIn(minimum, maximum)
}

/** The lens's centre across, kept [inset] inside the edges; the far bound is inset twice, as the original does. */
internal fun loupeClampX(x: Float, left: Float, right: Float, lensWidth: Float, inset: Float): Float {
    val radius = lensWidth / 2f
    val minimum = left + inset + radius
    val maximum = left + (right - left) - 2f * inset - radius
    if (maximum < minimum) return (left + right) / 2f
    return x.coerceIn(minimum, maximum)
}

internal fun loupeLerp(amount: Float, from: Float, to: Float): Float = (1f - amount) * from + amount * to

/** The soft clamp's starting slope past its bounds. */
private const val SoftClampSlope = 0.55f

/**
 * Exact inside [lower]..[upper]; past them a tanh shoulder that starts at slope 0.55 and levels off a third of the
 * range outside, so no flick can stretch the lens past about 30%.
 */
internal fun loupeSoftClamp(value: Float, lower: Float, upper: Float): Float {
    val margin = (upper - lower) / 3f
    if (margin <= 0f) return value.coerceIn(lower, upper)
    return when {
        value > upper -> upper + margin * tanh((value - upper) / margin * SoftClampSlope)
        value < lower -> {
            val floor = lower - margin
            floor + margin * (tanh((value - floor) / margin * SoftClampSlope - SoftClampSlope) + 1f)
        }
        else -> value
    }
}

private fun flexLowerBound(dimension: Float, motion: LoupeFlexMotion): Float =
    max(motion.minScale, (dimension - motion.scalePoints) / dimension)

private fun flexUpperBound(dimension: Float, motion: LoupeFlexMotion): Float =
    min(motion.maxScale, (dimension + motion.scalePoints) / dimension)

/**
 * The lens's stretch for an [acceleration] and [velocity] in dp per second (squared), for a lens [width] by [height]
 * dp at rest and at [bodyScale] of that now. The acceleration has no direction: speeding up stretches and slowing
 * down squeezes either way; only the drift follows the direction of travel.
 */
internal fun loupeFlex(
    acceleration: Offset,
    velocity: Offset,
    width: Float,
    height: Float,
    motion: LoupeFlexMotion,
    bodyScale: Offset = Offset(1f, 1f),
): LoupeFlex {
    if (!motion.enabled || acceleration == Offset.Zero) return LoupeFlex()
    val liveWidth = (width * bodyScale.x).coerceAtLeast(1f)
    val liveHeight = (height * bodyScale.y).coerceAtLeast(1f)
    val nx = acceleration.x / motion.normalization
    val ny = acceleration.y / motion.normalization
    var scaleX = 1f
    var scaleY = 1f
    var driftX = 0f
    var driftY = 0f
    if (nx != 0f) {
        val widthLower = flexLowerBound(liveWidth, motion)
        val widthUpper = flexUpperBound(liveWidth, motion)
        val stretch = loupeSoftClamp(loupeLerp(nx, 1f, widthUpper), widthLower, widthUpper)
        scaleX += stretch - 1f
        val heightLower = flexLowerBound(liveHeight, motion)
        val heightUpper = flexUpperBound(liveHeight, motion)
        val squeeze = loupeSoftClamp(loupeLerp(nx, 1f, heightLower), heightLower, heightUpper)
        scaleY += squeeze - 1f
        driftX = (1f - stretch) * 0.5f * liveWidth * sign(velocity.x)
    }
    if (ny != 0f) {
        val heightLower = flexLowerBound(liveHeight, motion)
        val heightUpper = flexUpperBound(liveHeight, motion)
        val stretch = loupeSoftClamp(loupeLerp(ny, 1f, heightUpper), heightLower, heightUpper)
        scaleY += stretch - 1f
        driftY = (1f - stretch) * 0.5f * liveHeight * sign(velocity.y)
    }
    return LoupeFlex(scale = Offset(scaleX, scaleY), drift = Offset(driftX, driftY))
}

/** The lens's shape [pulse] of the way through its opening squash, 1 when it appears and 0 once settled. */
internal fun loupeActivationScale(pulse: Float, motion: LoupeFlexMotion): Offset {
    if (!motion.enabled || !motion.activationEnabled || pulse == 0f) return Offset(1f, 1f)
    return Offset(1f - motion.activationSquash * pulse, 1f + motion.activationStretch * pulse)
}

/**
 * The velocity of a run of positions: the least-squares slope over the newest [windowNanos]. Differencing only the
 * last two positions would turn sub-pixel rounding into huge accelerations.
 */
internal fun loupeWindowedVelocity(
    times: LongArray,
    positionsX: FloatArray,
    positionsY: FloatArray,
    size: Int,
    windowNanos: Long,
): Offset? {
    if (size < 2) return null
    val newest = times[size - 1]
    val oldest = newest - windowNanos
    var count = 0
    var sumT = 0.0
    var sumT2 = 0.0
    var sumX = 0.0
    var sumY = 0.0
    var sumTX = 0.0
    var sumTY = 0.0
    for (index in size - 1 downTo 0) {
        val time = times[index]
        if (time < oldest) break
        val t = (time - newest) / 1_000_000_000.0
        val x = positionsX[index].toDouble()
        val y = positionsY[index].toDouble()
        count++
        sumT += t
        sumT2 += t * t
        sumX += x
        sumY += y
        sumTX += t * x
        sumTY += t * y
    }
    if (count < 2) return null
    val denominator = count * sumT2 - sumT * sumT
    if (denominator <= 1e-12) return null
    return Offset(
        ((count * sumTX - sumT * sumX) / denominator).toFloat(),
        ((count * sumTY - sumT * sumY) / denominator).toFloat(),
    )
}

/** Acceleration with no direction: the change in each axis's speed, ignoring its sign, over [spanSeconds]. */
internal fun loupeDirectionlessAcceleration(velocity: Offset, previousVelocity: Offset, spanSeconds: Float): Offset {
    if (spanSeconds <= 0f) return Offset.Zero
    return Offset(
        (abs(velocity.x) - abs(previousVelocity.x)) / spanSeconds,
        (abs(velocity.y) - abs(previousVelocity.y)) / spanSeconds,
    )
}

/** Past this distance the follower jumps rather than catches up: twice the lens's diagonal. */
internal fun loupeSnapDistance(width: Float, height: Float): Float = hypot(width, height) * 2f
