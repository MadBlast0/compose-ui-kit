package com.example.designsystem.motion

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** A spring by how long it takes to settle, [duration] seconds, and how much it [bounce]s, 0 for none. */
data class DurationSpring(val duration: Float, val bounce: Float) {
    val omega = (2.0 * PI / duration).toFloat()
    val damping = if (bounce >= 0f) 1f - bounce else 1f / (1f + bounce)
}

/** One value on a [DurationSpring], solved exactly each step; retargeting keeps its position and speed. */
class SpringTrack(
    initial: Float,
    private val positionTolerance: Float = 0.001f,
    private val velocityTolerance: Float = 0.015f,
) {
    var value by mutableFloatStateOf(initial)
        private set
    var velocity = 0f
        private set
    var target = initial
    var spring = DurationSpring(0.416f, 0.25f)
    var delay = 0f
    val settled get() = abs(value - target) < positionTolerance && abs(velocity) < velocityTolerance && delay <= 0f

    fun snap(value: Float, velocity: Float = 0f) {
        this.value = value
        this.velocity = velocity
        target = value
        delay = 0f
    }

    fun advance(seconds: Float, reduceMotion: Boolean = false) {
        val dt = (seconds - delay.coerceAtLeast(0f)).coerceAtLeast(0f)
        delay = (delay - seconds).coerceAtLeast(0f)
        if (dt == 0f) return
        val w = spring.omega
        val z = if (reduceMotion) 1f else spring.damping
        val x = value - target
        val v = velocity
        val decay = exp(-z * w * dt)
        if (z < 1f) {
            val wd = w * sqrt(1f - z * z)
            val c = cos(wd * dt)
            val s = sin(wd * dt)
            value = target + decay * (x * c + (v + z * w * x) / wd * s)
            velocity = decay * (v * c - (z * w * v + w * w * x) / wd * s)
        } else {
            val b = v + w * x
            value = target + decay * (x + b * dt)
            velocity = decay * (v - w * b * dt)
        }
        if (settled) {
            value = target
            velocity = 0f
        }
    }
}

/**
 * A bar of tabs turning into a sidebar and back as one piece of glass.
 *
 * When the two are far apart on both axes it goes in two stages: first to a capsule lined up with where it is going,
 * with the old content leaving, then on to the far end once a rope spring crosses its gate, with the new content
 * arriving. Otherwise it goes straight there. Each content crossfades with a blur, and interrupting it keeps every
 * spring's position and speed. Geometry is in pixels.
 */
class SidebarMotion(initialExpanded: Boolean) {
    var running by mutableStateOf(false)
        private set
    var expanded by mutableStateOf(initialExpanded)
        private set

    /**
     * The tabs' corner radius in pixels, as the tabs draw it on their own, such as a dock's. Unset (NaN), the tabs
     * are a capsule. Never more than half their height.
     */
    var tabsCornerRadius = Float.NaN

    private val tabsCorner: Float
        get() = tabsCornerRadius.takeIf { it.isFinite() }?.coerceAtMost(tabs.height / 2f) ?: (tabs.height / 2f)

    /** -1 at rest, 0 in the middle capsule, 1 heading for the far end after the gate, 2 heading straight there. */
    var phase by mutableIntStateOf(-1)
        private set

    private var initialized = false
    private var tabs = Rect.Zero
    private var sidebar = Rect.Zero
    private var pixelsPerPoint = 1f
    private var scaleX = 1f
    private var scaleY = 1f
    private var sourceWide = false
    private var twoStage = false
    private var transitionSource = Rect.Zero

    private val centerX = SpringTrack(0f)
    private val centerY = SpringTrack(0f)
    private val width = SpringTrack(0f)
    private val height = SpringTrack(0f)
    private val corner = SpringTrack(0f)
    private val material = SpringTrack(if (initialExpanded) 1f else 0f)
    private val inset = SpringTrack(if (initialExpanded) 1f else 0f)
    private val tabPreview = SpringTrack(if (initialExpanded) 0f else 1f)
    private val sidebarPreview = SpringTrack(if (initialExpanded) 1f else 0f)
    private val rope = SpringTrack(0f)
    private val geometryTracks = listOf(centerX, centerY, width, height)
    private val presentationTracks = geometryTracks + listOf(corner, material, inset, tabPreview, sidebarPreview)

    /** Where the glass is now. */
    val bounds: Rect
        get() {
            val w = max(width.value * scaleX, .001f)
            val h = max(height.value * scaleY, .001f)
            val x = centerX.value * scaleX
            val y = centerY.value * scaleY
            return Rect(x - w / 2f, y - h / 2f, x + w / 2f, y + h / 2f)
        }

    val cornerRadius: Float
        get() = (corner.value * scaleX).coerceIn(
            0f,
            min(max(width.value * scaleX, .001f), max(height.value * scaleY, .001f)) / 2f,
        )

    /** 0 with the tabs' glass, 1 with the sidebar's. */
    val materialProgress: Float get() = material.value.coerceIn(0f, 1f)

    /** How far the sidebar's content has moved in from the edge it was inset from. */
    val contentInsetProgress: Float get() = inset.value.coerceIn(0f, 1f)

    /** How much of the tabs' content shows: it fades by this and blurs by 4 dp at none. */
    val tabsPreviewProgress: Float get() = tabPreview.value.coerceIn(0f, 1f)

    /** How much of the sidebar's content shows, the same way. */
    val sidebarPreviewProgress: Float get() = sidebarPreview.value.coerceIn(0f, 1f)

    /** Moves the two ends without spending a pending change or dropping a spring that is running. */
    fun updateGeometry(tabs: Rect, sidebar: Rect, density: Float) {
        if (!valid(tabs) || !valid(sidebar)) return
        val newDensity = density.takeIf { it.isFinite() && it > 0f } ?: 1f
        if (initialized && this.tabs == tabs && this.sidebar == sidebar && pixelsPerPoint == newDensity) return
        val oldScaleX = scaleX
        val oldScaleY = scaleY
        this.tabs = tabs
        this.sidebar = sidebar
        pixelsPerPoint = newDensity
        scaleX = maxOf(
            abs(tabs.left), abs(tabs.right), abs(sidebar.left), abs(sidebar.right), tabs.width, sidebar.width, 1f,
        )
        scaleY = maxOf(
            abs(tabs.top), abs(tabs.bottom), abs(sidebar.top), abs(sidebar.bottom), tabs.height, sidebar.height, 1f,
        )
        if (initialized && running) {
            rebase(centerX, oldScaleX / scaleX)
            rebase(width, oldScaleX / scaleX)
            rebase(corner, oldScaleX / scaleX)
            rebase(centerY, oldScaleY / scaleY)
            rebase(height, oldScaleY / scaleY)
            val endpoint = if (phase == 0) intermediateBounds(transitionSource, targetBounds()) else targetBounds()
            targetGeometry(endpoint, if (phase == 0) InitialSpring else if (expanded) SidebarSpring else TabsSpring)
            targetCorner(
                if (phase == 0) min(endpoint.height, endpoint.width) / 2f else if (expanded) 0f else tabsCorner,
                if (phase == 0) InitialSpring else CornerSpring,
            )
            return
        }
        initialized = true
        // Settle where it is shown now; the requested end is reached through [retarget].
        snap(expanded)
    }

    /** Heads for the sidebar ([expanded] true) or the tabs, from wherever it is and at whatever speed. */
    fun retarget(expanded: Boolean) {
        if (this.expanded == expanded) return
        this.expanded = expanded
        if (!initialized) return
        val source = bounds
        transitionSource = source
        val target = targetBounds()
        sourceWide = source.width / source.height > 2f
        val threshold = 100f * pixelsPerPoint
        twoStage = abs(source.center.x - target.center.x) > threshold &&
            abs(source.center.y - target.center.y) > threshold
        running = true
        rope.snap(0f)
        rope.spring = RopeSpring
        rope.target = if (twoStage) 2f else 1f
        if (twoStage) {
            phase = 0
            val middle = intermediateBounds(source, target)
            targetGeometry(middle, InitialSpring)
            targetCorner(min(middle.height, middle.width) / 2f, InitialSpring)
            // The middle capsule has no content of its own: the old content leaves, and the new arrives only past
            // the gate.
            targetPreviews(0f, 0f, InitialSpring)
            if (sourceWide) targetInset()
        } else {
            beginTarget(2)
        }
    }

    /** Moves every spring on by [seconds]. */
    fun advance(seconds: Float, reduceMotion: Boolean = false) {
        if (!running) return
        if (reduceMotion) {
            snap(expanded)
            return
        }
        val dt = seconds.coerceIn(0f, 1f)
        if (!dt.isFinite() || dt == 0f) return
        geometryTracks.forEach { it.advance(dt) }
        corner.advance(dt)
        inset.advance(dt)
        tabPreview.advance(dt)
        sidebarPreview.advance(dt)
        // The middle stage sets no new glass; an interrupted change carries on until the far end takes over.
        material.advance(dt)
        rope.advance(dt)
        if (phase == 0 && rope.value >= 1f) beginTarget(1)
        if (phase != 0 && presentationTracks.all { it.settled } && rope.settled) snap(expanded)
    }

    /** Jumps to an end, such as when the layout no longer allows a sidebar. */
    fun snapTo(expanded: Boolean) = snap(expanded)

    private fun intermediateBounds(source: Rect, target: Rect): Rect = if (sourceWide) {
        Rect(target.center.x - target.width / 2f, source.top, target.center.x + target.width / 2f, source.bottom)
    } else {
        Rect(source.left, target.center.y - target.height / 2f, source.right, target.center.y + target.height / 2f)
    }

    private fun rebase(track: SpringTrack, factor: Float) {
        val target = track.target * factor
        val delay = track.delay
        track.snap(track.value * factor, track.velocity * factor)
        track.target = target
        track.delay = delay
    }

    private fun beginTarget(targetPhase: Int) {
        phase = targetPhase
        val spring = if (expanded) SidebarSpring else TabsSpring
        targetGeometry(targetBounds(), spring)
        targetCorner(if (expanded) 0f else tabsCorner, CornerSpring)
        material.spring = spring
        material.target = if (expanded) 1f else 0f
        targetPreviews(if (expanded) 0f else 1f, if (expanded) 1f else 0f, spring)
        if (!twoStage || !sourceWide) targetInset()
    }

    private fun targetInset() {
        inset.spring = ContentSpring
        inset.target = if (expanded) 1f else 0f
    }

    private fun targetGeometry(rect: Rect, spring: DurationSpring) {
        centerX.spring = spring
        centerX.target = rect.center.x / scaleX
        centerY.spring = spring
        centerY.target = rect.center.y / scaleY
        width.spring = spring
        width.target = rect.width / scaleX
        height.spring = spring
        height.target = rect.height / scaleY
    }

    private fun targetCorner(radius: Float, spring: DurationSpring) {
        corner.spring = spring
        corner.target = radius / scaleX
    }

    private fun targetPreviews(tabs: Float, sidebar: Float, spring: DurationSpring) {
        tabPreview.spring = spring
        tabPreview.target = tabs
        sidebarPreview.spring = spring
        sidebarPreview.target = sidebar
    }

    private fun targetBounds() = if (expanded) sidebar else tabs

    private fun snap(expanded: Boolean) {
        this.expanded = expanded
        val rect = targetBounds()
        centerX.snap(rect.center.x / scaleX)
        centerY.snap(rect.center.y / scaleY)
        width.snap(rect.width / scaleX)
        height.snap(rect.height / scaleY)
        corner.snap(if (expanded) 0f else tabsCorner / scaleX)
        material.snap(if (expanded) 1f else 0f)
        inset.snap(if (expanded) 1f else 0f)
        tabPreview.snap(if (expanded) 0f else 1f)
        sidebarPreview.snap(if (expanded) 1f else 0f)
        rope.snap(2f)
        running = false
        phase = -1
    }

    private fun valid(rect: Rect) = rect.left.isFinite() && rect.top.isFinite() &&
        rect.right.isFinite() && rect.bottom.isFinite() && rect.width > 0f && rect.height > 0f

    private companion object {
        val RopeSpring = DurationSpring(.3f, 0f)
        val InitialSpring = DurationSpring(.2f, 0f)
        val SidebarSpring = DurationSpring(.4f, .1f)
        val TabsSpring = DurationSpring(.45f, 0f)
        val CornerSpring = DurationSpring(.2f, .2f)
        val ContentSpring = DurationSpring(.4f, .1f)
    }
}
