package com.example.designsystem.motion

import androidx.compose.animation.core.FloatAnimationSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * How a sheet moves under the finger and settles when let go.
 *
 * Pulled past where it rests it resists, more the further it goes. Let go, it heads for the resting place nearest
 * where its speed would carry it, and a fast flick that has passed its nearest one carries on to the next. It settles
 * on a spring without overshoot, or with a little after a fast flick.
 */
object SheetMotion {
    /** The seconds one undamped swing of the settling spring takes. */
    const val ResponseSeconds = 0.3441442326
    const val DampingRatio = 1f
    const val HighSpeedDampingRatio = 0.8f

    /** How fast a flick's speed falls away per millisecond when projecting where it would end. */
    const val DecelerationRate = 0.99

    /** Below this speed, in dp per second, a release is not projected at all. */
    const val MinimumProjectionSpeed = 250f

    /** At or above this speed, in dp per second, a release is a fast flick. */
    const val HighSpeedThreshold = 1000f
    const val RubberBandCoefficient = 0.55f

    /** How close to its end a settling spring has to be, as a share of its travel, to be done. */
    const val SettlingEpsilon = 0.001

    val angularFrequency: Double = 2.0 * PI / ResponseSeconds
    val stiffness: Float = (angularFrequency * angularFrequency).toFloat()
    private val normalSpring = SheetSettlingSpec(highSpeed = false)
    private val highSpeedSpring = SheetSettlingSpec(highSpeed = true)

    /** The spring a released sheet settles on: with a little overshoot after a fast flick. */
    fun springSpec(highSpeed: Boolean = false): SheetSettlingSpec = if (highSpeed) highSpeedSpring else normalSpring

    /** A release slower than [MinimumProjectionSpeed] counts as none. [velocity] in pixels per second. */
    fun effectiveVelocity(velocity: Float, density: Float): Float =
        if (abs(velocity) < MinimumProjectionSpeed * density) 0f else velocity

    /** Where a release at [offset] with [velocity] would come to rest, coasting. */
    fun projectedOffset(offset: Float, velocity: Float, density: Float = 1f): Float =
        (
            offset.toDouble() + effectiveVelocity(velocity, density) *
                DecelerationRate / (1.0 - DecelerationRate) / 1000.0
            ).toFloat()

    /** How far a sheet pulled [excess] past its end actually moves, never more than [extent]. */
    fun rubberBand(excess: Float, extent: Float): Float = when {
        excess == 0f || extent <= 0f -> 0f
        else -> sign(excess) * extent * (1f - 1f / (abs(excess) / extent * RubberBandCoefficient + 1f))
    }

    /** The pull that moved a sheet [displacement] past its end: [rubberBand] undone. */
    fun unconstrainedExcess(displacement: Float, extent: Float): Float = when {
        displacement == 0f || extent <= 0f -> 0f
        else -> {
            val fraction = (abs(displacement) / extent).coerceAtMost(0.999999f)
            sign(displacement) * extent * fraction / ((1f - fraction) * RubberBandCoefficient)
        }
    }

    /**
     * A release's speed once pulled past an end: the finger's speed scaled by how far the sheet moved against how far
     * the finger did, so it does not shoot back.
     */
    fun constrainedReleaseVelocity(
        velocity: Float,
        rawOffset: Float,
        minimumOffset: Float,
        maximumOffset: Float,
        minimumExtent: Float,
        maximumExtent: Float,
        density: Float,
    ): Float {
        val effective = effectiveVelocity(velocity, density)
        val (excess, extent) = when {
            rawOffset < minimumOffset -> rawOffset - minimumOffset to minimumExtent
            rawOffset > maximumOffset -> rawOffset - maximumOffset to maximumExtent
            else -> return effective
        }
        return effective * rubberBand(excess, extent) / excess
    }

    /** How far a sheet can be pulled up past fully open: to the safe area, and at most 100 dp. */
    fun upperRubberBandExtent(openOffset: Float, safeAreaTop: Float, density: Float): Float =
        (openOffset - safeAreaTop).coerceIn(0f, 100f * density)

    /** How far a sheet that cannot be dismissed can be pulled down past its lowest rest. */
    fun lowerRubberBandExtent(hiddenOffset: Float, openOffset: Float, density: Float): Float =
        minOf((hiddenOffset - openOffset) * 0.25f, 200f * density)

    /**
     * Which of [rests] (offsets, top to bottom) a release at [offset] with [velocity] settles on: the one nearest
     * where it would coast to, or for a fast flick that has passed its nearest one, the next one on.
     */
    fun closestRest(offset: Float, velocity: Float, rests: List<Float>, density: Float = 1f): Int {
        val projected = projectedOffset(offset, velocity, density)
        fun nearest(position: Float): Int = rests.indices.minWith(compareBy { abs(rests[it] - position) })
        val current = nearest(offset)
        val destination = nearest(projected)
        if (abs(velocity) >= HighSpeedThreshold * density && current == destination &&
            ((offset >= rests[current]) xor (velocity < 0f))
        ) {
            return (current + if (velocity < 0f) -1 else 1).coerceIn(rests.indices)
        }
        return destination
    }
}

/**
 * The spring a released sheet settles on. It ends once within [SheetMotion.SettlingEpsilon] of its travel, by a
 * closed-form estimate, rather than once within some number of pixels, so a short move and a long one feel alike.
 */
class SheetSettlingSpec(private val highSpeed: Boolean) : FloatAnimationSpec {
    val dampingRatio: Float get() = if (highSpeed) SheetMotion.HighSpeedDampingRatio else SheetMotion.DampingRatio
    val stiffness: Float get() = SheetMotion.stiffness
    private val ratio = if (highSpeed) 0.8 else 1.0
    private val omega = SheetMotion.angularFrequency
    private val attenuation = ratio * omega
    private val dampedFrequency = if (highSpeed) omega * sqrt(1.0 - ratio * ratio) else 0.0

    override fun getValueFromNanos(
        playTimeNanos: Long,
        initialValue: Float,
        targetValue: Float,
        initialVelocity: Float,
    ): Float {
        if (playTimeNanos <= 0L) return initialValue
        if (playTimeNanos >= getDurationNanos(initialValue, targetValue, initialVelocity)) return targetValue
        val time = playTimeNanos / 1_000_000_000.0
        val displacement = initialValue.toDouble() - targetValue
        val remainder = if (highSpeed) {
            val coefficient = (initialVelocity + attenuation * displacement) / dampedFrequency
            (displacement * cos(dampedFrequency * time) + coefficient * sin(dampedFrequency * time)) *
                exp(-attenuation * time)
        } else {
            (displacement + (initialVelocity + omega * displacement) * time) * exp(-omega * time)
        }
        return (targetValue + remainder).toFloat()
    }

    override fun getVelocityFromNanos(
        playTimeNanos: Long,
        initialValue: Float,
        targetValue: Float,
        initialVelocity: Float,
    ): Float {
        if (playTimeNanos <= 0L) return initialVelocity
        if (playTimeNanos >= getDurationNanos(initialValue, targetValue, initialVelocity)) return 0f
        val time = playTimeNanos / 1_000_000_000.0
        val displacement = initialValue.toDouble() - targetValue
        return if (highSpeed) {
            val coefficient = (initialVelocity + attenuation * displacement) / dampedFrequency
            val cosine = cos(dampedFrequency * time)
            val sine = sin(dampedFrequency * time)
            (
                (-attenuation * displacement + dampedFrequency * coefficient) * cosine +
                    (-attenuation * coefficient - dampedFrequency * displacement) * sine
                ).times(exp(-attenuation * time)).toFloat()
        } else {
            (initialVelocity - omega * (initialVelocity + omega * displacement) * time)
                .times(exp(-omega * time)).toFloat()
        }
    }

    override fun getDurationNanos(initialValue: Float, targetValue: Float, initialVelocity: Float): Long {
        val distance = targetValue.toDouble() - initialValue
        if (distance == 0.0 && initialVelocity == 0f) return 0L
        // A release exactly at its rest is nudged a millisecond along first; if that is lost to rounding, a speed
        // of -1000 travels per second stands in.
        val normalizedVelocity = if (distance == 0.0) -1000.0 else initialVelocity / distance
        return (settlingDurationSeconds(normalizedVelocity) * 1_000_000_000.0).roundToLong()
    }

    internal fun settlingDurationSeconds(normalizedVelocity: Double): Double {
        if (highSpeed) {
            val amplitude = abs((attenuation - normalizedVelocity) / dampedFrequency)
            return if (amplitude < 1.1920928955078125e-7) {
                6.907755278982137 / attenuation
            } else {
                max(-ln(SheetMotion.SettlingEpsilon / (amplitude + 1.0)) / attenuation, 0.0)
            }
        }
        val coefficient = omega - normalizedVelocity
        val logarithm = -1.0 - ln(abs(omega * exp(-omega / coefficient) * SheetMotion.SettlingEpsilon / coefficient))
        val lambert = -1.0 - logarithm - 5.950609937518595 * (
            1.0 - 1.0 / (
                1.0 + 0.3361 * sqrt(0.5 * logarithm) /
                    (1.0 - 0.0042 * logarithm * exp(-0.0201 * sqrt(logarithm)))
                )
            )
        val duration = -(omega + coefficient * lambert) / (omega * coefficient)
        return if (duration.isFinite() && duration >= 0.0) duration else finiteCriticalDuration(normalizedVelocity)
    }

    /** Where the estimate above breaks down, the settling time found by halving the search. */
    private fun finiteCriticalDuration(normalizedVelocity: Double): Double {
        val coefficient = omega - normalizedVelocity
        if (coefficient == 0.0) return -ln(SheetMotion.SettlingEpsilon) / omega
        fun remainder(time: Double) = abs((1.0 + coefficient * time) * exp(-omega * time))
        val turningTime = max(0.0, -normalizedVelocity / (omega * coefficient))
        val smallOvershoot = coefficient < 0.0 && remainder(turningTime) <= SheetMotion.SettlingEpsilon
        var lower = if (smallOvershoot) 0.0 else turningTime
        var upper = if (smallOvershoot) -1.0 / coefficient else max(lower + 1.0 / omega, 1.0 / omega)
        while (remainder(upper) > SheetMotion.SettlingEpsilon) upper *= 2.0
        repeat(96) {
            val middle = (lower + upper) * 0.5
            if (remainder(middle) > SheetMotion.SettlingEpsilon) lower = middle else upper = middle
        }
        return upper
    }
}

/**
 * How a sheet opens and closes when asked to, rather than let go: a fixed half second on a spring with no overshoot.
 * Its dimming follows the same curve.
 */
object SheetPresentationSpec : FloatAnimationSpec {
    const val DurationMillis = 500
    private const val DurationNanos = DurationMillis * 1_000_000L

    /** A mass of 3 on a stiffness of 1000, damped critically. */
    private val angularFrequency = sqrt(1000.0 / 3.0)

    override fun getValueFromNanos(
        playTimeNanos: Long,
        initialValue: Float,
        targetValue: Float,
        initialVelocity: Float,
    ): Float {
        if (playTimeNanos <= 0L) return initialValue
        if (playTimeNanos >= DurationNanos) return targetValue
        val time = playTimeNanos / 1_000_000_000.0
        val displacement = initialValue.toDouble() - targetValue
        val coefficient = initialVelocity + angularFrequency * displacement
        return (targetValue + (displacement + coefficient * time) * exp(-angularFrequency * time)).toFloat()
    }

    override fun getVelocityFromNanos(
        playTimeNanos: Long,
        initialValue: Float,
        targetValue: Float,
        initialVelocity: Float,
    ): Float {
        if (playTimeNanos <= 0L) return initialVelocity
        if (playTimeNanos >= DurationNanos) return 0f
        val time = playTimeNanos / 1_000_000_000.0
        val displacement = initialValue.toDouble() - targetValue
        val coefficient = initialVelocity + angularFrequency * displacement
        return ((initialVelocity - angularFrequency * coefficient * time) * exp(-angularFrequency * time)).toFloat()
    }

    override fun getDurationNanos(initialValue: Float, targetValue: Float, initialVelocity: Float): Long = DurationNanos
}
