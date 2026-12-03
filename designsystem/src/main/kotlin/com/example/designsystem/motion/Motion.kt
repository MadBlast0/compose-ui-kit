package com.example.designsystem.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlin.math.PI
import kotlin.math.sqrt

// Motion tokens. Every duration, curve, spring, delay and animated scale the components use comes from here, so
// changing a value here changes it everywhere. Android's "remove animations" setting scales animations to zero, so
// components need no reduced-motion timing of their own.

/** How long an animation runs, in milliseconds, from a quick flash to a slow loop. */
object Duration {
    /** A page fading out before the next one shows. */
    const val Flash = 90

    /** Press highlights and the smallest changes. */
    const val Instant = 120

    /** Fades in and out, and most small changes. */
    const val Short = 160

    /** Menus and dialogs fading, light and dark blending. */
    const val Brief = 200

    /** A change the eye should follow, such as one page's content swapping for another. */
    const val Standard = 240

    /** A shape or icon going as another takes its place. */
    const val Moderate = 280

    /** Checks drawing in, panels closing. */
    const val Medium = 320

    /** A turn or a settle. */
    const val Slow = 400

    /** Images fading in, bursts, the default fade. */
    const val Long = 520

    /** The slowest single change: an image's scale settling, a wave across a chart. */
    const val Slower = 700

    /** One turn of a spinner. */
    const val Spin = 800

    /** One pass of a loading line across its track. */
    const val Sweep = 1300

    /** One pass of a loading shimmer, and a figure counting up to its value. */
    const val Shimmer = 1400

    /** One image melting into the next; a longer transition can stretch it up to [MeltLongest]. */
    const val Melt = 2400
    const val MeltLongest = 4000

    /** How long one page of a story stays before it moves on by itself. */
    const val StoryPage = 7000
}

/** Easing curves for timed animations. Springs ([Motion]) need none. */
object Ease {
    /** Starts fast and settles gently: the default for things arriving or changing. */
    val Out: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    /** Eases in and out at both ends, so it never visibly starts or stops. */
    val InOut: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

    /** Constant speed: progress fills, loops and spinners. */
    val Linear: Easing = LinearEasing

    /** Speeds up as it goes: things leaving. */
    val Accelerate: Easing = FastOutLinearInEasing

    /** Slows down as it arrives: things entering after something has left. */
    val Decelerate: Easing = LinearOutSlowInEasing
}

/** The gap between one item of a list starting to animate and the next, in milliseconds, so a list builds in order. */
object Stagger {
    const val Tight = 30L
    const val Standard = 40L
    const val Loose = 90L
}

/** How long something waits or stays before it acts, in milliseconds: delays, timeouts and time on screen. */
object Hold {
    /** Waits out the first frames of another animation, such as a field taking focus once its page shows. */
    const val Instant = 90L

    /** Below this, a press counts as a tap; at or above, as a hold. */
    const val Press = 220L

    /** Waits for a value to stop changing before it is used. */
    const val Settle = 400L

    /** Keeps a small label up after a gesture ends. */
    const val Linger = 700L

    /** A short note: a tooltip, a confirmation, a retry. */
    const val Brief = 1500L

    /** A toast with only a message. */
    const val Notice = 3200L

    /** A toast with an action, or a revealed control closing by itself. */
    const val Long = 4500L
}

/** Scales things animate to or from, as a fraction of their full size. */
object MotionScale {
    /** A pressed control sinks this far: a firm press. */
    const val PressDeep = 0.92f

    /** A pressed control sinks this far. */
    const val Press = 0.95f

    /** A large pressed surface sinks only this far, so the change stays subtle. */
    const val PressLight = 0.97f

    /** A pressed card that grows instead of sinking. */
    const val PressGrow = 1.02f

    /** A menu or group appears from this scale. */
    const val Appear = 0.94f

    /** A small floating label appears from, or leaves to, this scale. */
    const val AppearSubtle = 0.97f

    /** Something that pops in starts from this scale. */
    const val Pop = 0.5f

    /** An icon shrunk this far as another takes its place. */
    const val Collapsed = 0.4f

    /** A thumb, such as a switch's or a slider's, swells this far as it lifts into a lens. */
    const val LensThumb = 1.5f

    /** A segment or tab indicator swells this far as it lifts into a lens. */
    const val LensIndicator = 39f / 28f

    /** A tab indicator inside a bar swells only this far as it lifts, so the lens stays within the bar. */
    const val LensTab = 1.12f
}

/** A spring in the stiffness and damping units used by Motion for web, so spec values can be copied unchanged. */
data class SpringToken(val stiffness: Float, val damping: Float) {
    val dampingRatio: Float get() = damping / (2f * sqrt(stiffness))

    fun <T> spec(): SpringSpec<T> = spring(dampingRatio = dampingRatio, stiffness = stiffness)

    companion object {
        /** Motion's `visualDuration` spring: settles in about [seconds], with [bounce] from 0 (none) to 1. */
        fun fromVisualDuration(seconds: Float, bounce: Float = 0f): SpringToken {
            val root = 2f * PI.toFloat() / (1.2f * seconds)
            return SpringToken(stiffness = root * root, damping = 2f * (1f - bounce) * root)
        }
    }
}

/** Every spring, plus the timed specs built from [Duration] and [Ease]. */
object Motion {
    // Base springs.
    val Snappy = SpringToken(stiffness = 700f, damping = 32f)
    val Soft = SpringToken(stiffness = 420f, damping = 30f)
    val Bouncy = SpringToken(stiffness = 300f, damping = 16f)
    val Smooth = SpringToken.fromVisualDuration(0.4f)

    // Springs by role. Most reuse a base spring; change a role here to retune only that role.
    val Press = Snappy
    val Pane = Soft
    val Sheet = Soft
    val Overlay = Soft
    val Reveal = Soft

    /** The same speed as [Pane] with no overshoot, for a pane that fills the screen, where a bounce would push it past the edges. */
    val PaneSettled = SpringToken(stiffness = 420f, damping = 41f)
    val SheetOpen = SpringToken(stiffness = 380f, damping = 38f)
    val Expand = SpringToken(stiffness = 380f, damping = 34f)

    /** Rows making way for a dragged one: quick, with the slightest give. */
    val Reorder = SpringToken(stiffness = 520f, damping = 36f)

    /** A row picked up or set down: a soft pop with a little bounce. */
    val Lift = SpringToken(stiffness = 460f, damping = 26f)
    val SwipeSettle = SpringToken(stiffness = 420f, damping = 34f)
    val SwipeOpen = SpringToken(stiffness = 520f, damping = 26f)
    val Toast = SpringToken(stiffness = 500f, damping = 34f)

    /** Something popping into place, such as a finished mark. */
    val Pop = SpringToken(stiffness = 500f, damping = 18f)
    val LikeBurst = SpringToken(stiffness = 600f, damping = 14f)
    val MorphIn = SpringToken(stiffness = 420f, damping = 22f)
    val ShapeMorph = SpringToken.fromVisualDuration(0.42f)
    val HighlightSettle = SpringToken.fromVisualDuration(0.26f)
    val ElasticSnap = SpringToken.fromVisualDuration(0.5f, bounce = 0.42f)
    val ValueTag = SpringToken(stiffness = 600f, damping = 42.86f)

    /** A story page's figures and cards rising into place as the page opens. */
    val StoryReveal = SpringToken(stiffness = 260f, damping = 24f)

    /** A thumb lifting into a lens under the finger: quick, with a little overshoot. */
    val LensLift = SpringToken(stiffness = 541.5f, damping = 29.1f)

    /** A lifted thumb settling back: slower and softer than it rose. */
    val LensSettle = SpringToken(stiffness = 157.9f, damping = 17.6f)

    /** A segment or tab indicator lifting or settling: quick and without overshoot. */
    val IndicatorLift = SpringToken(stiffness = 631.7f, damping = 50.3f)

    /** A segment or tab indicator sliding to a new choice: quick and without overshoot. */
    val IndicatorSlide = SpringToken(stiffness = 1000f, damping = 63.2f)

    /** A submenu growing out of its row: damping 0.85 over a 0.4 s response, a slight settle. */
    val SubmenuOpen = SpringToken(stiffness = 246.74f, damping = 26.70f)

    /** A submenu drawing back into its row: the same response, no overshoot. */
    val SubmenuClose = SpringToken(stiffness = 246.74f, damping = 31.42f)

    /** A submenu's rows coming in: quick, in 0.2 s. */
    val SubmenuReveal = SpringToken(stiffness = 986.96f, damping = 62.83f)

    /** A submenu's rows going: slower than they came, in 0.5 s. */
    val SubmenuFade = SpringToken(stiffness = 157.91f, damping = 25.13f)

    /** A toolbar group parting into separate pieces of glass, or joining back: 0.416 s with a little bounce. */
    val ToolbarSeparate = SpringToken(stiffness = 228.125f, damping = 22.656f)

    /** The light under a finger on glass coming up: nearly at once. */
    val GlowIn = SpringToken(stiffness = 3947.8f, damping = 125.7f)

    /** The light under a finger fading and spreading once it lifts. */
    val GlowOut = SpringToken(stiffness = 157.9f, damping = 25.1f)

    fun <T> fade(durationMillis: Int = Duration.Long): TweenSpec<T> = tween(durationMillis, easing = Ease.Out)

    /** A fade that waits [delayMillis] first, so a shape can finish most of its change before it fades. */
    fun <T> fadeAfter(delayMillis: Int, durationMillis: Int = Duration.Medium): TweenSpec<T> =
        tween(durationMillis, delayMillis, easing = Ease.Out)

    fun <T> morphOut(): TweenSpec<T> = fade(Duration.Moderate)

    /** One image melting into the next ([com.example.designsystem.component.Melt]). */
    fun <T> imageMelt(durationMillis: Int = Duration.Melt): TweenSpec<T> = tween(durationMillis, easing = Ease.InOut)

    /** Constant speed for [durationMillis]: progress that fills, and loops. */
    fun <T> linear(durationMillis: Int): TweenSpec<T> = tween(durationMillis, easing = Ease.Linear)

    /**
     * A page going: opening another, switching tabs, or Back. Pages change by a fade through, with no slide or scale:
     * the old page fades out quickly, then the new one fades in, so the two never show over each other.
     */
    fun <T> pageOut(): TweenSpec<T> = tween(Duration.Flash, easing = Ease.Accelerate)

    /** A page arriving, after the page before has faded out. See [pageOut]. */
    fun <T> pageIn(): TweenSpec<T> = tween(Duration.Brief, delayMillis = Duration.Flash, easing = Ease.Decelerate)
}
