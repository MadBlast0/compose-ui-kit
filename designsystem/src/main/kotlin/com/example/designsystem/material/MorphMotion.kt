package com.example.designsystem.material

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * One frame of a [MorphMotion], in screen pixels. [bounds] is the shape growing into the panel and [sourceLobe] the
 * shape the control it opens from shrinks into; [smoothing] joins the two into one liquid outline.
 *
 * - [contentProgress]: how far the panel's content has come in, 0 to 1. It fades in by this, comes into focus from
 *   [contentBlur] and settles from [contentZoom].
 * - [sourceOpacity], [sourceBlur], [sourceZoom]: the same for the control's own content as it leaves.
 * - [lensProgress], [lensHeight], [lensAmount]: an extra lens at the edge while the shape is in flight.
 * - [portalBlur]: a blur over everything inside the outline while it is in flight.
 */
data class MorphFrame(
    val bounds: Rect,
    val radiusX: Float,
    val radiusY: Float,
    val contentProgress: Float,
    val lensProgress: Float,
    val sourceLobe: Rect? = null,
    val sourceRadiusX: Float = 0f,
    val sourceRadiusY: Float = 0f,
    val smoothing: Float = 0f,
    val sourceOpacity: Float = 1f,
    val sourceBlur: Float = 0f,
    val sourceZoom: Float = 1f,
    val contentBlur: Float = 0f,
    val contentZoom: Float = 1f,
    val portalBlur: Float = 0f,
    val lensHeight: Float = 0f,
    val lensAmount: Float = 0f,
)

/**
 * A panel, such as a menu, growing out of the control that opens it as one liquid shape, and drawing back into it.
 *
 * A droplet leaves the control and swells into the panel while the control shrinks after it; the two stay joined by a
 * smoothed outline until they part. Each part runs on its own spring, and a timeline releases the corner correction,
 * the joining, the lens and the blur at set moments. Interrupting it retargets every spring from where it is, keeping
 * its speed, so a menu closed while it opens turns back without a jump.
 */
class MorphMotion {
    var initialized by mutableStateOf(false)
        private set
    var isExpandedSettled by mutableStateOf(false)
        private set
    var frame by mutableStateOf(MorphFrame(Rect.Zero, 0f, 0f, 0f, 1f))
        private set

    private var source = Rect.Zero
    internal val sourceBounds: Rect get() = source

    /** How much of the control's own drawing to show in place of the shape, as it lands back home. */
    internal val renderedSourceBlend: Float
        get() = ((1f - frame.contentProgress / .12f) * (sourcePositionMerge.value / .98f).coerceIn(0f, 1f))
            .coerceIn(0f, 1f)

    private var through = Rect.Zero
    private var destination = Rect.Zero
    private var destinationRadius = 0f
    private var portalZoomReferenceHeight = 0f
    private var density = 1f
    private var opensAbove = false
    private var expanded = false
    private var elapsed = 0f
    private var correctionApplied = false
    private var smoothingReleased = false
    private var lensReleased = false
    private var closingKickReleased = false
    private var sourceKickReleased = false
    private var portalBlurReleased = false
    private var request = 0
    private var runningRequest: Int? = null
    private var runningJob: Job? = null

    private val x = MorphSpring()
    private val y = MorphSpring()
    private val recoilY = MorphSpring()
    private val width = MorphSpring()
    private val height = MorphSpring()
    private val radiusX = MorphSpring()
    private val radiusY = MorphSpring()
    private val sourceX = MorphSpring()
    private val sourceY = MorphSpring()
    private val sourceWidth = MorphSpring()
    private val sourceHeight = MorphSpring()
    private val sourceScale = MorphSpring(0.0005f, 0.01f)
    private val sourcePositionMerge = MorphSpring(0.001f, 0.01f)
    private val incomingScale = MorphSpring(0.0005f, 0.01f)
    private val kick = MorphSpring()
    private val sourceKick = MorphSpring()
    private val content = MorphSpring(0.001f, 0.01f)
    private val sourceContent = MorphSpring(0.001f, 0.01f)
    private val lens = MorphSpring(0.001f, 0.01f)
    private val portalBlur = MorphSpring(0.001f, 0.01f)
    private val smoothing = MorphSpring(0.05f, 1f)
    private val channels = listOf(
        x, y, recoilY, width, height, radiusX, radiusY,
        sourceX, sourceY, sourceWidth, sourceHeight, sourceScale, sourcePositionMerge, incomingScale,
        kick, sourceKick, content, sourceContent, lens, portalBlur, smoothing,
    )

    /**
     * Starts a morph from the control at [source] to the panel at [target], with corners of [targetRadius], all in
     * screen pixels. [through] is the part of the control the droplet leaves from; by default the whole control.
     */
    fun initialize(source: Rect, target: Rect, targetRadius: Float, density: Float = 1f, through: Rect = source) {
        require(source.isFiniteAndPositive() && target.isFiniteAndPositive() && through.isFiniteAndPositive())
        require(targetRadius.isFinite() && targetRadius >= 0f)
        require(density.isFinite() && density > 0f)
        this.source = source
        this.through = through
        destination = target
        destinationRadius = targetRadius.coerceAtMost(target.size.minDimension / 2f)
        portalZoomReferenceHeight = target.height
        this.density = density
        opensAbove = target.center.y < source.center.y
        val diameter = initialIncomingDiameter()
        val incomingCenter = initialIncomingCenter()
        x.reset(incomingCenter.x)
        y.reset(incomingCenter.y)
        recoilY.reset(incomingCenter.y)
        // The droplet starts as a square of the panel's width, shrunk by a separate scale. Growing that scale, rather
        // than the rectangle itself, keeps the droplet round for longer as it swells.
        width.reset(target.width)
        height.reset(target.width)
        radiusX.reset(target.width / 2f)
        radiusY.reset(target.width / 2f)
        incomingScale.reset(diameter / target.width)
        sourceX.reset(source.center.x)
        sourceY.reset(source.center.y)
        sourceWidth.reset(source.width)
        sourceHeight.reset(source.height)
        sourceScale.reset(1f)
        sourcePositionMerge.reset(0f)
        kick.reset(0f)
        sourceKick.reset(0f)
        content.reset(0f)
        sourceContent.reset(1f)
        lens.reset(1f)
        portalBlur.reset(0f)
        smoothing.reset(0f)
        expanded = false
        elapsed = 0f
        correctionApplied = false
        smoothingReleased = false
        lensReleased = false
        closingKickReleased = false
        sourceKickReleased = false
        portalBlurReleased = false
        initialized = true
        isExpandedSettled = false
        frame = calculateFrame()
    }

    /** Follows the control as it moves, such as while its own press eases off, without restarting any spring. */
    fun updateSource(source: Rect, through: Rect = source) {
        if (!initialized || !source.isFiniteAndPositive() || !through.isFiniteAndPositive()) return
        this.source = source
        this.through = through
        if (!expanded) configureCollapse()
    }

    internal fun setOpeningDirection(opensAbove: Boolean) {
        this.opensAbove = opensAbove
    }

    /** Opens ([expanded] true) or closes, frame by frame, until it settles or is retargeted. */
    suspend fun animateTo(expanded: Boolean) {
        if (!initialized) return
        retarget(expanded)
        animateCurrentTargets()
    }

    /** Resizes the panel without replaying the droplet, blur or lens. */
    fun updateTarget(target: Rect, targetRadius: Float): Boolean {
        if (!initialized || !target.isFiniteAndPositive() || !targetRadius.isFinite() || targetRadius < 0f) return false
        val radius = targetRadius.coerceAtMost(target.size.minDimension / 2f)
        if (destination == target && destinationRadius == radius) return false
        destination = target
        destinationRadius = radius
        isExpandedSettled = false
        if (expanded) configureExpansionGeometry() else configureCollapse()
        frame = calculateFrame()
        return true
    }

    /** Carries on an opening that is under way, or starts its springs again once it has settled. */
    suspend fun animateToTarget(target: Rect, targetRadius: Float) {
        if (!updateTarget(target, targetRadius) || runningRequest == request && runningJob?.isActive == true) return
        animateCurrentTargets()
    }

    private suspend fun animateCurrentTargets() {
        val currentRequest = ++request
        runningRequest = currentRequest
        runningJob = currentCoroutineContext().job
        try {
            var previousFrame = withFrameNanos { it }
            while (currentRequest == request) {
                val currentFrame = withFrameNanos { it }
                val seconds = ((currentFrame - previousFrame) / 1_000_000_000.0).toFloat()
                previousFrame = currentFrame
                if (advanceBy(seconds)) return
            }
        } finally {
            if (runningRequest == currentRequest) {
                runningRequest = null
                runningJob = null
            }
        }
    }

    /** Retargets every spring. Values and speeds are never reset on interruption. */
    fun retarget(expanded: Boolean) {
        if (!initialized) return
        if (this.expanded != expanded) {
            val pace = if (expanded) RecoilPlaybackRate else 1f / RecoilPlaybackRate
            recoilY.scaleVelocity(pace)
            sourcePositionMerge.scaleVelocity(pace)
        }
        this.expanded = expanded
        isExpandedSettled = false
        portalZoomReferenceHeight = destination.height
        elapsed = 0f
        correctionApplied = false
        smoothingReleased = false
        lensReleased = false
        closingKickReleased = false
        sourceKickReleased = expanded
        portalBlurReleased = false
        portalBlur.target(1f, BlurInSpring)
        lens.target(1f, LensOnSpring)
        if (expanded) {
            configureExpansionGeometry()
            sourcePositionMerge.target(0f, EjectSpring)
            incomingScale.target(1f, EjectSpring)
            sourceKick.target(0f, KickSpring)
            sourceContent.target(0f, EjectSpring)
            content.target(1f, EjectSpring)
            smoothing.target(20f * density, CollapseSpring)
        } else {
            sourcePositionMerge.target(1f, ExpansionSpring)
            configureCollapse()
        }
        frame = calculateFrame()
    }

    private fun configureExpansionGeometry() {
        val pivot = collapsedPivot()
        sourceX.target(pivot.x, EjectSpring)
        sourceY.target(pivot.y, EjectSpring)
        sourceWidth.target(source.size.minDimension, CollapseSpring)
        sourceHeight.target(source.size.minDimension, CollapseSpring)
        // The control's bounds keep their collapse spring while its scale follows the eject.
        sourceScale.target(0.25f, EjectSpring)
        x.target(destination.center.x, EjectSpring)
        y.target(destination.center.y, EjectSpring)
        recoilY.target(destination.center.y, EjectSpring)
        width.target(destination.width, EjectSpring)
        height.target(destination.height, EjectSpring)
        // A resize late in the opening keeps the corner correction that has already happened.
        radiusX.target(if (correctionApplied) destinationRadius else destination.width, EjectSpring)
        radiusY.target(if (correctionApplied) destinationRadius else destination.width, EjectSpring)
        kick.target(if (correctionApplied) 0f else kickAmount(-80f), KickSpring)
    }

    /** Advances every spring by [seconds] exactly, splitting the step wherever the timeline releases something. */
    fun advanceBy(seconds: Float): Boolean {
        if (!initialized) return true
        var remaining = seconds.takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: 0f
        while (remaining > 0f) {
            applyTimelineActions()
            val nextAction = minOf(
                if (expanded && !correctionApplied) CorrectionDelay else Float.POSITIVE_INFINITY,
                if (!lensReleased) opticalReleaseDelay() else Float.POSITIVE_INFINITY,
                if (!portalBlurReleased) opticalReleaseDelay() else Float.POSITIVE_INFINITY,
                if (!smoothingReleased) {
                    if (expanded) SmoothingReleaseDelay else AbsorbSmoothingReleaseDelay
                } else {
                    Float.POSITIVE_INFINITY
                },
                if (!expanded && !closingKickReleased) AbsorbEjecteeUnkickDelay else Float.POSITIVE_INFINITY,
                if (!expanded && !sourceKickReleased) AbsorbSourceUnkickDelay else Float.POSITIVE_INFINITY,
            )
            val step = minOf(remaining, (nextAction - elapsed).coerceAtLeast(0f))
            if (step <= 0f) {
                applyTimelineActions()
                continue
            }
            val nextElapsed = elapsed + step
            val recoilStep = if (expanded) step else step * RecoilPlaybackRate
            channels.forEach { spring ->
                val stepFor = if (spring === recoilY || spring === sourcePositionMerge) recoilStep else step
                spring.advance(stepFor, snapWhenSettled = expanded)
            }
            elapsed = nextElapsed
            remaining -= step
        }
        applyTimelineActions()
        val nextFrame = calculateFrame()
        val timelineFinished = smoothingReleased && (expanded || sourceKickReleased)
        val settled = timelineFinished && (channels.all { it.isSettled } || (!expanded && visuallyCollapsed(nextFrame)))
        if (!expanded && settled) {
            // The exact resting pose, once, with every closing spring finished.
            channels.forEach { it.finish() }
            frame = calculateFrame()
        } else {
            frame = nextFrame
        }
        isExpandedSettled = expanded && settled
        return settled
    }

    private fun applyTimelineActions() {
        if (!portalBlurReleased && elapsed + 0.000001f >= opticalReleaseDelay()) {
            portalBlurReleased = true
            portalBlur.target(0f, BlurOutSpring)
        }
        if (!lensReleased && elapsed + 0.000001f >= opticalReleaseDelay()) {
            lensReleased = true
            lens.target(0f, if (expanded) EjectLensOffSpring else AbsorbLensOffSpring)
        }
        if (!expanded) {
            if (!closingKickReleased && elapsed + 0.000001f >= AbsorbEjecteeUnkickDelay) {
                closingKickReleased = true
                kick.target(0f, KickSpring)
            }
            if (!sourceKickReleased && elapsed + 0.000001f >= AbsorbSourceUnkickDelay) {
                sourceKickReleased = true
                sourceKick.target(0f, KickSpring)
            }
            if (!smoothingReleased && elapsed + 0.000001f >= AbsorbSmoothingReleaseDelay) {
                smoothingReleased = true
                smoothing.target(0f, SmoothingReleaseSpring)
            }
            return
        }
        if (!correctionApplied && elapsed + 0.000001f >= CorrectionDelay) {
            correctionApplied = true
            // The over-rounded droplet settles its corners on their own once the eject has gathered speed.
            radiusX.target(destinationRadius, CorrectionSpring)
            radiusY.target(destinationRadius, CorrectionSpring)
            kick.target(0f, KickSpring)
        }
        if (!smoothingReleased && elapsed + 0.000001f >= SmoothingReleaseDelay) {
            smoothingReleased = true
            smoothing.target(0f, SmoothingReleaseSpring)
        }
    }

    private fun configureCollapse() {
        val diameter = initialIncomingDiameter()
        // Closing heads for the middle of the whole control, not only the part the droplet left from.
        x.target(source.center.x, CollapseSpring)
        y.target(source.center.y, ExpansionSpring)
        recoilY.target(source.center.y, ExpansionSpring)
        width.target(destination.width, AbsorbSpring)
        height.target(destination.width, AbsorbSpring)
        incomingScale.target(diameter / destination.width, AbsorbSpring)
        // The droplet is a square with half-width corners; its corners stay apart from its scale, even turning back.
        radiusX.target(destination.width / 2f, AbsorbSpring)
        radiusY.target(destination.width / 2f, AbsorbSpring)
        // Across, the control settles without overshoot, so the visible recoil reads along the way it opened.
        sourceX.target(source.center.x, CollapseSpring)
        sourceY.target(source.center.y, AbsorbSpring)
        sourceWidth.target(source.width, AbsorbSpring)
        sourceHeight.target(source.height, AbsorbSpring)
        sourceScale.target(1f, AbsorbSpring)
        kick.target(if (closingKickReleased) 0f else kickAmount(-80f), KickSpring)
        sourceKick.target(if (sourceKickReleased) 0f else kickAmount(40f), KickSpring)
        content.target(0f, AbsorbSpring)
        sourceContent.target(1f, AbsorbSpring)
        smoothing.target(
            if (smoothingReleased) 0f else 20f * density,
            if (smoothingReleased) SmoothingReleaseSpring else AbsorbSmoothingSpring,
        )
    }

    private fun visuallyCollapsed(frame: MorphFrame): Boolean {
        if (!x.isSettled || !sourceScale.isSettled || !sourceWidth.isSettled || !sourceHeight.isSettled) return false
        // After its first turn, a landing within a pixel may end before a second swing.
        if (!recoilY.isSettled && (sourcePositionMerge.velocity >= 0f || abs(recoilY.velocity) > 30f)) return false
        val shell = frame.sourceLobe ?: return false
        val epsilon = 0.25f
        if (abs(shell.left - source.left) > epsilon || abs(shell.top - source.top) > epsilon ||
            abs(shell.right - source.right) > epsilon || abs(shell.bottom - source.bottom) > epsilon
        ) {
            return false
        }
        val incoming = frame.bounds
        return incoming.left >= source.left - epsilon && incoming.top >= source.top - epsilon &&
            incoming.right <= source.right + epsilon && incoming.bottom <= source.bottom + epsilon &&
            frame.contentProgress < 0.02f && frame.sourceOpacity > 0.98f &&
            abs(kick.value) < epsilon && abs(sourceKick.value) < epsilon &&
            frame.smoothing < epsilon && frame.lensProgress < 0.02f
    }

    private fun collapsedPivot(): Offset {
        val center = through.center * 0.75f + destination.center * 0.25f
        val inset = source.size.minDimension / 8f
        return alignedCenter(
            Offset(
                boundedCenter(center.x, destination.left, destination.right, inset),
                boundedCenter(center.y, destination.top, destination.bottom, inset),
            ),
            source.size.minDimension,
        )
    }

    private fun initialIncomingDiameter(): Float =
        (destination.width * 0.5f * through.height / maxOf(destination.width, destination.height))
            .coerceAtLeast(1f)

    private fun initialIncomingCenter(): Offset = alignedCenter(
        Offset(
            boundedCenter(through.center.x, source.left, source.right, through.width / 2f),
            boundedCenter(through.center.y, source.top, source.bottom, through.height / 2f),
        ),
        destination.width,
    )

    private fun boundedCenter(value: Float, start: Float, end: Float, inset: Float): Float {
        val minimum = start + inset
        val maximum = end - inset
        // Anchors rounded apart can overrun their host by a fraction of a pixel. Something that cannot fit is
        // centred, so it overflows equally on both sides.
        return if (minimum <= maximum) value.coerceIn(minimum, maximum) else start + (end - start) / 2f
    }

    private fun alignedCenter(center: Offset, side: Float): Offset {
        // The droplet's square is placed on whole dp, rounding halves away from zero, before its scale applies.
        fun aligned(value: Float): Float {
            val points = value / density
            return (if (points < 0f) ceil(points - 0.5f) else floor(points + 0.5f)) * density
        }
        return Offset(aligned(center.x - side / 2f) + side / 2f, aligned(center.y - side / 2f) + side / 2f)
    }

    private fun kickAmount(points: Float): Float {
        val heightPoints = destination.height / density
        val heightFactor = ((heightPoints - 60f) / 140f).coerceIn(0.5f, 1f)
        val anchorY = ((through.center.y - destination.top) / destination.height).coerceIn(0f, 1f)
        return points * density * heightFactor * (2f * anchorY - 1f)
    }

    private fun calculateFrame(): MorphFrame {
        val scaleIn = incomingScale.value.coerceAtLeast(0.001f)
        val size = Size((width.value * scaleIn).coerceAtLeast(1f), (height.value * scaleIn).coerceAtLeast(1f))
        val incoming = Rect(
            // The kick moves the droplet by an amount that shrinks with it.
            Offset(x.value - size.width / 2f, y.value + kick.value * scaleIn - size.height / 2f),
            size,
        )
        val scale = sourceScale.value.coerceAtLeast(0.01f)
        val sourceSize = Size(
            (sourceWidth.value * scale).coerceAtLeast(1f),
            (sourceHeight.value * scale).coerceAtLeast(1f),
        )
        // As the two shapes come together the control's shape hands its position over, so the droplet's spring
        // carries the outline through the crossing and the recoil as one motion.
        val merge = sourcePositionMerge.value.coerceIn(0f, 1f)
        val capsuleCenter = Offset(sourceX.value, sourceY.value + sourceKick.value * scale)
        val openingDirection = if (opensAbove) -1f else 1f
        val traveledY = (destination.center.y - source.center.y) * openingDirection
        val minimumTravel = 60f * density
        // A panel kept on screen may sit close to, or past, the control's middle. The late recoil still follows the
        // side the panel opened on.
        val verticalCorrection = (minimumTravel - traveledY).coerceAtLeast(0f) * openingDirection *
            (1f - sourcePositionMerge.value)
        val returningCenter = Offset(incoming.center.x, recoilY.value + kick.value * scaleIn + verticalCorrection)
        val sourceCenter = capsuleCenter + (returningCenter - capsuleCenter) * (merge * merge * merge)
        val sourceBounds = Rect(
            Offset(sourceCenter.x - sourceSize.width / 2f, sourceCenter.y - sourceSize.height / 2f),
            sourceSize,
        )
        val sourceRadius = sourceSize.minDimension / 2f
        val lensDimension = if (expanded) source.size.minDimension else destination.size.minDimension
        val lensFactor = lens.value.coerceIn(0f, 1f) * (lensDimension / (250f * density)).coerceAtMost(1f)
        val lensHeight = 75f * density * lensFactor
        // The corner springs overshoot while the droplet leaves. Their speed is kept, but each visible corner fits
        // its half side, so neighbouring corners meet smoothly.
        return MorphFrame(
            bounds = incoming,
            radiusX = (radiusX.value * scaleIn).coerceIn(0f, size.width / 2f),
            radiusY = (radiusY.value * scaleIn).coerceIn(0f, size.height / 2f),
            contentProgress = content.value.coerceIn(0f, 1f),
            lensProgress = lens.value.coerceIn(0f, 1f),
            sourceLobe = sourceBounds,
            sourceRadiusX = sourceRadius,
            sourceRadiusY = sourceRadius,
            smoothing = smoothing.value.coerceAtLeast(0f),
            sourceOpacity = sourceContent.value.coerceIn(0f, 1f),
            sourceBlur = 4f * density * (1f - sourceContent.value.coerceIn(0f, 1f)),
            sourceZoom = 1f + (portalZoomScale() - 1f) * portalBlur.value,
            contentBlur = 4f * density * (1f - content.value.coerceIn(0f, 1f)),
            contentZoom = 1f + (portalZoomScale() - 1f) * portalBlur.value,
            portalBlur = 4f * density * portalBlur.value.coerceAtLeast(0f),
            lensHeight = lensHeight,
            lensAmount = minOf(-lensHeight, -0.001f * density),
        )
    }

    private fun opticalReleaseDelay(): Float = if (expanded) EjectOpticalReleaseDelay else AbsorbOpticalReleaseDelay

    private fun portalZoomScale(): Float {
        // The zoom belongs to the current opening or closing. A resize only retargets the shape, so the zoom never
        // jumps mid-flight.
        val heightFactor = ((portalZoomReferenceHeight / density - 215f) / 305f).coerceIn(0f, 1f)
        return 1.65f + (1.2f - 1.65f) * heightFactor
    }

    private companion object {
        /** Every shape spring and delay runs at this share of its nominal time. */
        const val GeometrySpeed = 0.7f
        const val CorrectionDelay = 0.1f * GeometrySpeed
        const val SmoothingReleaseDelay = 0.3f * GeometrySpeed
        const val EjectOpticalReleaseDelay = 0.12f * GeometrySpeed
        const val AbsorbOpticalReleaseDelay = 0.1f * GeometrySpeed
        const val AbsorbEjecteeUnkickDelay = 0.1f * GeometrySpeed
        const val AbsorbSourceUnkickDelay = 0.15f * GeometrySpeed
        const val AbsorbSmoothingReleaseDelay = 0.1f * GeometrySpeed
        val CollapseSpring = MorphSpringSpec(1f, 0.3f * GeometrySpeed)
        val EjectSpring = MorphSpringSpec(0.75f, 0.5f * GeometrySpeed)
        val CorrectionSpring = EjectSpring
        val KickSpring = MorphSpringSpec(1f, 0.2f * GeometrySpeed)
        val BlurInSpring = MorphSpringSpec(1f, 0.3f * GeometrySpeed)
        val BlurOutSpring = MorphSpringSpec(0.8f, 0.45f * GeometrySpeed)
        val LensOnSpring = MorphSpringSpec(1f, 0.2f * GeometrySpeed)
        val EjectLensOffSpring = MorphSpringSpec(1f, 0.6f * GeometrySpeed)
        val AbsorbLensOffSpring = MorphSpringSpec(1f, 0.4f * GeometrySpeed)
        val AbsorbSpring = MorphSpringSpec(0.8f, 0.7f * GeometrySpeed)
        val AbsorbSmoothingSpring = MorphSpringSpec(1f, 0.1f * GeometrySpeed)
        val SmoothingReleaseSpring = MorphSpringSpec(1f, 0.6f * GeometrySpeed)
        val ExpansionSpring = MorphSpringSpec(0.7f, 0.5f)

        /** Plays the whole recoil faster or slower so its approach, peak and return stay in step. */
        val RecoilPlaybackRate = PI.toFloat() / (ExpansionSpring.frequency * 0.250f)
    }
}

/** A spring by [dampingRatio] (1 is no overshoot) and [response], the seconds one undamped swing would take. */
data class MorphSpringSpec(val dampingRatio: Float, val response: Float) {
    val omega = (2.0 * PI / response).toFloat()
    val alpha = dampingRatio * omega
    val frequency = if (dampingRatio >= 0.9999f) 0f else omega * sqrt(1f - dampingRatio * dampingRatio)
}

/** A damped spring solved exactly, so a long frame never adds energy. */
class MorphSpring(
    private val valueTolerance: Float = 0.2f,
    private val velocityTolerance: Float = 3f,
) {
    var value = 0f
        private set
    var velocity = 0f
        private set
    private var destination = 0f
    private var spec = MorphSpringSpec(1f, 0.3f)
    val isSettled: Boolean get() = abs(value - destination) < valueTolerance && abs(velocity) < velocityTolerance

    fun reset(value: Float) {
        this.value = value
        destination = value
        velocity = 0f
    }

    fun target(value: Float, spec: MorphSpringSpec) {
        destination = value
        this.spec = spec
    }

    fun finish() {
        value = destination
        velocity = 0f
    }

    internal fun scaleVelocity(pace: Float) {
        velocity *= pace
    }

    fun advance(seconds: Float) = advance(seconds, snapWhenSettled = true)

    internal fun advance(seconds: Float, snapWhenSettled: Boolean) {
        val omega = spec.omega
        val displacement = value - destination
        val alpha = spec.alpha
        val decay = exp(-alpha * seconds)
        if (spec.dampingRatio >= 0.9999f) {
            val coefficient = velocity + omega * displacement
            val nextDisplacement = decay * (displacement + coefficient * seconds)
            velocity = decay * (velocity - omega * coefficient * seconds)
            value = destination + nextDisplacement
        } else {
            val frequency = spec.frequency
            val cosine = cos(frequency * seconds)
            val sine = sin(frequency * seconds)
            val coefficient = (velocity + alpha * displacement) / frequency
            val nextDisplacement = decay * (displacement * cosine + coefficient * sine)
            velocity = decay * (
                -alpha * (displacement * cosine + coefficient * sine) +
                    frequency * (-displacement * sine + coefficient * cosine)
                )
            value = destination + nextDisplacement
        }
        if (snapWhenSettled && isSettled) finish()
    }
}

private fun Rect.isFiniteAndPositive(): Boolean =
    left.isFinite() && top.isFinite() && right.isFinite() && bottom.isFinite() && width > 0f && height > 0f
