package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.IconSwap
import com.example.designsystem.material.LensKind
import com.example.designsystem.material.LensScope
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.lens
import com.example.designsystem.material.rememberLensLift
import com.example.designsystem.material.restAlpha
import com.example.designsystem.material.thumbColor
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.reducedMotion
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

private val TouchHeight = Sizes.TouchTarget.Minimum
private val TrackHeight = Sizes.Indicator.SliderTrack
private val PressedTrackGrowth = Spacing.XXS
private val ThumbRadius = Sizes.Indicator.SliderThumbRadius
private val LensThumbWidth = Sizes.Control.MD
private val LensThumbHeight = Sizes.Control.XS - Spacing.XS
private val ThumbGrabReach = Spacing.XXL
private val MaxStretch = Sizes.Gesture.Overdrag
private val LeadingIconSize = Sizes.Icon.Default
private val LeadingIconGap = Spacing.SM
private val TagGap = Spacing.XL
private val TagHeight = Sizes.Control.XS
private val TagHorizontalPadding = Spacing.MD
private val TagEnterRise = Spacing.XSPlus
private const val HIDDEN_THUMB_SCALE = 0.01f
private const val ELASTIC_THUMB_SCALE = 1.28f
private val DetentDot = Spacing.XS
private const val MAX_MARKED_STEPS = 20
private const val DETENT_ON_FILL = 0.55f
private const val DETENT_ON_TRACK = 0.3f
private const val THUMB_MILLIS = Duration.Brief
private const val STRETCH_RESISTANCE = 0.55f
private const val STRETCH_THINNING = 0.32f
private const val TAG_LINGER_MILLIS = Hold.Linger
private const val TAG_START_SCALE = 0.7f
private const val TAG_PIVOT_BELOW = 1.3f
private const val TAG_SWAY_PER_SPEED = 0.009f
private const val TAG_MAX_SWAY_DEGREES = 11f
private const val RELEASE_WAIT_MILLIS = Hold.Linger

/**
 * Compresses drag past the end so the band stretches less the further it is pulled.
 *
 * [resistance] below 1 makes the first pixels give less as well.
 */
internal fun rubberBand(overflow: Float, limit: Float, resistance: Float = 1f): Float {
    if (limit <= 0f) return 0f
    val stretched = limit * (1f - 1f / (abs(overflow) * resistance / limit + 1f))
    return if (overflow < 0f) -stretched else stretched
}

/**
 * A seek or volume slider. [value] runs from 0 to 1. The thumb appears and the track grows while dragging.
 *
 * With [elastic] it behaves like the elastic slider: the band stretches past its ends and thins as it does, the
 * thumb swells under the finger, a pressed spot pulls the thumb over on a spring, and the release springs back with
 * the speed it was let go at. With [steps] above 0 the value lands on that many equal steps, each marked on the track
 * and felt as a light tick. [leadingIcon] and [trailingIcon] are pushed outward with the band. [valueLabel] hangs a tag over the thumb
 * that stays right over it and sways with its speed.
 *
 * While touched, the slider draws where the finger is, not [value] coming back from its owner, so a value kept in
 * coarse steps (the system volume) never makes the thumb stutter. With [glide], a [value] changed from elsewhere, such
 * as by the volume keys, slides the thumb to it rather than jumping.
 *
 * In a [material] (the user's, by default) the thumb is a capsule that stays on the track and lifts into a glass lens
 * while dragged, swelling and magnifying the track under it. With [Material.None] the thumb shows only while dragged.
 */
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
    elastic: Boolean = true,
    steps: Int = 0,
    leadingIcon: IconAsset? = null,
    trailingIcon: IconAsset? = null,
    valueLabel: ((Float) -> String)? = null,
    glide: Boolean = false,
    material: Material = LocalMaterial.current,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val stretchLimit = with(density) { MaxStretch.toPx() }
    val grabReach = with(density) { ThumbGrabReach.toPx() }
    val coroutineScope = rememberCoroutineScope()
    val latestChange by rememberUpdatedState(onValueChange)
    val latestFinished by rememberUpdatedState(onValueChangeFinished)
    val latestLabel by rememberUpdatedState(valueLabel)
    val fraction = value.coerceIn(0f, 1f)
    val latestFraction by rememberUpdatedState(fraction)
    val textMeasurer = rememberTextMeasurer()
    val lensOn = !material.isNone
    val haptics = rememberHaptics()
    // Reduced motion keeps the slider exact: no stretch past the ends.
    val stretchy = elastic && !reducedMotion
    var lastNotch by remember { mutableIntStateOf(-1) }
    val page = LocalBackdrop.current
    val lift = rememberLensLift(LensKind.Thumb)
    val lensThumbPx = with(density) { LensThumbWidth.toPx() }.coerceAtLeast(1f)

    var trackWidth by remember { mutableFloatStateOf(1f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var grab by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    var tagVisible by remember { mutableStateOf(false) }
    // Where the finger put the value, until the owner's value has caught up with it.
    var touched by remember { mutableStateOf<Float?>(null) }
    val shown = remember { Animatable(fraction) }
    val stretch = remember { Animatable(0f) }
    val lag = remember { Animatable(0f) }
    val tagTrail = remember { Animatable(fraction) }
    val tagShown = remember { Animatable(0f) }
    val press by animateFloatAsState(
        targetValue = if (dragging) 1f else 0f,
        animationSpec = Motion.fade(THUMB_MILLIS),
        label = "sliderPress",
    )

    LaunchedEffect(glide) {
        snapshotFlow { touched to latestFraction }.collectLatest { (finger, owned) ->
            when {
                finger != null -> shown.snapTo(finger)
                glide -> shown.animateTo(owned, Motion.Smooth.spec())
                else -> shown.snapTo(owned)
            }
        }
    }
    // Once let go, the finger's value is kept until the owner's comes back, so the thumb never steps back first.
    LaunchedEffect(dragging, touched) {
        val released = touched ?: return@LaunchedEffect
        if (dragging) return@LaunchedEffect
        val before = latestFraction
        withTimeoutOrNull(RELEASE_WAIT_MILLIS) {
            snapshotFlow { latestFraction }.first { it != before || it == released }
        }
        touched = null
    }
    LaunchedEffect(dragging, taps) {
        if (valueLabel == null) return@LaunchedEffect
        if (dragging || taps > 0) tagVisible = true
        if (!dragging && tagVisible) {
            delay(TAG_LINGER_MILLIS)
            tagVisible = false
        }
    }
    LaunchedEffect(tagVisible) {
        if (tagVisible) {
            tagTrail.snapTo(shown.value + lag.value)
            launch { tagShown.animateTo(1f, Motion.Snappy.spec()) }
            // The trail only sets how far the tag sways: the faster the thumb moves, the further it leans.
            snapshotFlow { shown.value + lag.value }.collectLatest { tagTrail.animateTo(it, Motion.ValueTag.spec()) }
        } else {
            tagShown.animateTo(0f, Motion.fade(Duration.Instant))
        }
    }

    /** [x] is measured from the track's start, so it reads the same in either layout direction. */
    fun moveTo(x: Float, glide: Boolean) {
        val raw = (x / trackWidth).coerceIn(0f, 1f)
        val target = if (steps > 0) (raw * steps).roundToInt() / steps.toFloat() else raw
        // A detent, or either end, gives a light tick as the value lands on it.
        val notch = when {
            steps > 0 -> (raw * steps).roundToInt()
            raw <= 0f -> 0
            raw >= 1f -> 1
            else -> -1
        }
        if (notch != lastNotch) {
            if (notch >= 0) haptics.tick()
            lastNotch = notch
        }
        val from = shown.value + lag.value
        touched = target
        if (stretchy && glide) {
            coroutineScope.launch {
                lag.snapTo(from - target)
                lag.animateTo(0f, Motion.Snappy.spec())
            }
        }
        latestChange(target)
        if (stretchy) {
            val overflow = when {
                x < 0f -> x
                x > trackWidth -> x - trackWidth
                else -> 0f
            }
            coroutineScope.launch { stretch.snapTo(rubberBand(overflow, stretchLimit, STRETCH_RESISTANCE)) }
        }
    }

    fun finish(velocity: Float = 0f) {
        dragging = false
        if (lensOn) lift.settle()
        latestFinished?.invoke()
        if (stretchy) {
            // The finger moves far faster than the band it is pulling, by as much as the band resists right here.
            val give = 1f - abs(stretch.value) / stretchLimit
            val released = if (stretch.value == 0f) 0f else velocity * STRETCH_RESISTANCE * give * give
            coroutineScope.launch { stretch.animateTo(0f, Motion.ElasticSnap.spec(), released) }
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(LeadingIconGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leadingIcon?.let { icon ->
            IconSwap(
                icon,
                contentDescription = null,
                size = LeadingIconSize,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.graphicsLayer {
                    val pull = minOf(stretch.value, 0f)
                    translationX = if (rtl) -pull else pull
                },
            )
        }
        val trailing: (@Composable () -> Unit)? = trailingIcon?.let { icon ->
            {
                Icon(
                    icon,
                    contentDescription = null,
                    size = LeadingIconSize,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer {
                        val pull = maxOf(stretch.value, 0f)
                        translationX = if (rtl) -pull else pull
                    },
                )
            }
        }
        LensScope(
            enabled = lensOn,
            modifier = Modifier
                .weight(1f)
                .height(TouchHeight)
                .alpha(if (enabled) 1f else DISABLED_ALPHA),
            lens = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .layout { measurable, constraints ->
                            val thumbWidth = LensThumbWidth.roundToPx()
                            val thumbHeight = LensThumbHeight.roundToPx()
                            val placeable = measurable.measure(Constraints.fixed(thumbWidth, thumbHeight))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                val width = constraints.maxWidth.toFloat()
                                val at = (shown.value + lag.value).coerceIn(0f, 1f)
                                val left = minOf(stretch.value, 0f)
                                val right = width + maxOf(stretch.value, 0f)
                                // The thumb stays wholly on the track, centred on the fill's end where it can.
                                val half = thumbWidth / 2f
                                val end = (left + (right - left) * at).coerceIn(half, maxOf(half, width - half))
                                val x = (if (rtl) width - end else end) - thumbWidth / 2f
                                placeable.place(x.roundToInt(), (constraints.maxHeight - thumbHeight) / 2)
                            }
                        }
                        .shadow(Sizes.Elevation.XS * lift.restAlpha, AppCorners.Circle)
                        .lens(
                            lift = lift,
                            shape = AppCorners.Circle,
                            color = lift.thumbColor(Palette.White),
                            lifted = MotionScale.LensThumb,
                            beneath = page,
                            velocity = { shown.velocity * trackWidth / lensThumbPx },
                        ),
                )
            },
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { trackWidth = it.width.toFloat().coerceAtLeast(1f) }
                    .semantics {
                        this.contentDescription = contentDescription
                        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                        if (enabled) {
                            setProgress { target ->
                                latestChange(target.coerceIn(0f, 1f))
                                latestFinished?.invoke()
                                true
                            }
                        }
                    }
                    .pointerInput(enabled, rtl) {
                        if (enabled) {
                            detectTapGestures { offset ->
                                if (lensOn) lift.lift()
                                moveTo(if (rtl) trackWidth - offset.x else offset.x, glide = true)
                                taps++
                                finish()
                            }
                        }
                    }
                    .draggable(
                        state = rememberDraggableState { delta ->
                            dragX += if (rtl) -delta else delta
                            moveTo(dragX - grab, glide = false)
                        },
                        orientation = Orientation.Horizontal,
                        enabled = enabled,
                        onDragStarted = { start ->
                            dragging = true
                            if (lensOn) lift.lift()
                            dragX = if (rtl) trackWidth - start.x else start.x
                            // A grabbed thumb stays under the finger. A pressed track pulls the thumb over.
                            val fromThumb = dragX - (shown.value + lag.value) * trackWidth
                            val grabbed = elastic && abs(fromThumb) <= grabReach
                            grab = if (grabbed) fromThumb else 0f
                            moveTo(dragX - grab, glide = !grabbed)
                        },
                        onDragStopped = { velocity -> finish(if (rtl) -velocity else velocity) },
                    )
                    .drawBehind {
                        val at = (shown.value + lag.value).coerceIn(0f, 1f)
                        val tension = abs(stretch.value) / stretchLimit
                        val left = minOf(stretch.value, 0f)
                        val right = size.width + maxOf(stretch.value, 0f)
                        val fillEnd = left + (right - left) * at
                        scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f) {
                            val thinning = if (stretchy) 1f - tension * STRETCH_THINNING else 1f
                            val height = (TrackHeight + PressedTrackGrowth * press).toPx() * thinning
                            val top = (size.height - height) / 2f
                            val radius = CornerRadius(height / 2f)
                            drawRoundRect(
                                colors.onSurface.copy(alpha = TRACK_ALPHA),
                                topLeft = Offset(left, top),
                                size = Size(right - left, height),
                                cornerRadius = radius,
                            )
                            drawRoundRect(
                                colors.primary,
                                topLeft = Offset(left, top),
                                size = Size(fillEnd - left, height),
                                cornerRadius = radius,
                            )
                            // Detents: a small dot at each step, light on the fill and faint on the empty track.
                            if (steps in 1..MAX_MARKED_STEPS) {
                                val dot = minOf(height, DetentDot.toPx()) / 2f
                                for (i in 1 until steps) {
                                    val x = left + (right - left) * i / steps
                                    drawCircle(
                                        if (x <= fillEnd) colors.onPrimary.copy(alpha = DETENT_ON_FILL) else colors.onSurface.copy(alpha = DETENT_ON_TRACK),
                                        radius = dot,
                                        center = Offset(x, size.height / 2f),
                                    )
                                }
                            }
                            // A lens thumb is drawn over the track instead, by the lens scope.
                            if (!lensOn) {
                                val fullScale = if (elastic) ELASTIC_THUMB_SCALE else 1f
                                val thumbScale = HIDDEN_THUMB_SCALE + (fullScale - HIDDEN_THUMB_SCALE) * press
                                drawCircle(
                                    colors.primary,
                                    radius = ThumbRadius.toPx() * thumbScale,
                                    center = Offset(fillEnd, size.height / 2f),
                                )
                            }
                        }

                        val label = latestLabel
                        val appear = tagShown.value
                        if (label != null && appear > 0f) {
                            val text = textMeasurer.measure(
                                label(touched ?: shown.value),
                                typography.labelMedium.copy(color = colors.surface, fontWeight = TextWeight.Medium),
                            )
                            val tagHeight = TagHeight.toPx()
                            val tagWidth = text.size.width + TagHorizontalPadding.toPx() * 2f
                            val along = fillEnd.coerceIn(
                                tagWidth / 2f,
                                size.width - tagWidth / 2f,
                            )
                            val centerX = if (rtl) size.width - along else along
                            val tagScale = TAG_START_SCALE + (1f - TAG_START_SCALE) * appear
                            val rise = TagEnterRise.toPx() * (1f - appear)
                            val bottom = size.height / 2f - TagGap.toPx() + rise
                            val top = bottom - tagHeight
                            val speedPerSecond = tagTrail.velocity * size.width / density.density
                            val sway = (-speedPerSecond * TAG_SWAY_PER_SPEED).coerceIn(
                                -TAG_MAX_SWAY_DEGREES,
                                TAG_MAX_SWAY_DEGREES,
                            )
                            val pivot = Offset(centerX, top + tagHeight * TAG_PIVOT_BELOW)
                            val opacity = appear.coerceIn(0f, 1f)
                            rotate(if (rtl) -sway else sway, pivot) {
                                scale(tagScale, pivot) {
                                    drawRoundRect(
                                        colors.onSurface.copy(alpha = opacity),
                                        topLeft = Offset(centerX - tagWidth / 2f, top),
                                        size = Size(tagWidth, tagHeight),
                                        cornerRadius = CornerRadius(tagHeight / 2f),
                                    )
                                    drawText(
                                        text,
                                        alpha = opacity,
                                        topLeft = Offset(
                                            centerX - text.size.width / 2f,
                                            top + (tagHeight - text.size.height) / 2f,
                                        ),
                                    )
                                }
                            }
                        }
                    },
            )
        }
        trailing?.invoke()
    }
}

/** The empty track is a light tint of the ink, so it shows on any surface. */
private const val TRACK_ALPHA = Opacity.Light
