package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.material.LensScope
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.Material
import com.example.designsystem.material.MorphSpring
import com.example.designsystem.material.MorphSpringSpec
import com.example.designsystem.material.material
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A slider across three stops, low, middle and high, with a capsule thumb of glass. Held, the thumb swells and clears
 * to show the track through it; let go, it springs to where it was released, or with [discrete] to the nearest stop.
 * [value] may be null, for nothing chosen yet, and then the thumb is hidden. [labels] name the three stops under it.
 */
@Composable
fun AdaptiveSlider(
    value: Float?,
    onValueChange: (Float) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    discrete: Boolean = false,
    onValueChangeFinished: (() -> Unit)? = null,
    labels: List<String>? = null,
) {
    require(labels == null || labels.size == STOPS) { "An adaptive slider names all three of its stops." }
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val slop = LocalViewConfiguration.current.touchSlop
    val page = LocalBackdrop.current
    val actual = value?.coerceIn(0f, 1f)
    val latestValue by rememberUpdatedState(actual)
    val latestChange by rememberUpdatedState(onValueChange)
    val latestFinished by rememberUpdatedState(onValueChangeFinished)
    val latestDiscrete by rememberUpdatedState(discrete)
    val position = remember { SpringValue(actual ?: HALF, SnapSpring) }
    val swell = remember { SpringValue(1f, ScaleSpring) }
    val fill = remember { SpringValue(RESTING_FILL, SnapSpring) }
    var dragging by remember { mutableStateOf(false) }
    var draft by remember { mutableFloatStateOf(actual ?: HALF) }
    LaunchedEffect(actual) { if (!dragging && actual != null) position.target(actual) }
    SideEffect { fill.target(if (dragging) 0f else RESTING_FILL) }
    val tracks = listOf(position, swell, fill)
    val running = tracks.any { it.running }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (tracks.any { it.running }) {
            val now = withFrameNanos { it }
            tracks.forEach { it.advance((now - previous) / NANOS_PER_SECOND) }
            previous = now
        }
    }

    val stretch = rememberTrackStretch()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(TrackHeight)
                .alpha(if (enabled) 1f else Opacity.Disabled)
                .progressSemantics(actual ?: 0f, 0f..1f)
                .semantics {
                    this.contentDescription = contentDescription
                    if (enabled) {
                        setProgress { requested ->
                            latestChange(snap(requested.coerceIn(0f, 1f), latestDiscrete))
                            latestFinished?.invoke()
                            true
                        }
                    }
                }
                .pointerInput(enabled, ltr) {
                    if (!enabled) return@pointerInput
                    val unit = size.width / STOPS.toFloat()
                    fun along(x: Float) = if (ltr) x else size.width - x
                    // The thumb's centre runs from the middle of the first stop to the middle of the last.
                    fun valueAt(x: Float): Float {
                        val fraction = (along(x) - unit * HALF) / (unit * (STOPS - 1))
                        return snap(fraction.coerceIn(0f, 1f), latestDiscrete)
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var moved = 0f
                        var last = latestValue
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                val released = valueAt(change.position.x)
                                draft = released
                                if (released != last) latestChange(released)
                                latestFinished?.invoke()
                                position.target(released, if (latestDiscrete) SnapSpring else ReleaseSpring)
                                break
                            }
                            moved += abs(change.positionChange().x)
                            if (!dragging && moved > slop) {
                                dragging = true
                                swell.target(DRAG_SCALE)
                            }
                            if (dragging) {
                                change.consume()
                                draft = valueAt(change.position.x)
                                // The thumb rides the finger while held; it springs only once let go.
                                position.snap(draft)
                                stretch.follow(change.position.x, size.width.toFloat())
                                if (draft != last) {
                                    last = draft
                                    latestChange(draft)
                                }
                            }
                        }
                        dragging = false
                        stretch.release()
                        swell.target(1f)
                    }
                }
                .trackStretch(stretch),
        ) {
            val width = constraints.maxWidth.toFloat()
            val unit = width / STOPS
            val thumbWidth = (unit - with(density) { ThumbInset.toPx() } * 2f).coerceAtLeast(1f)
            val thumbHeight = with(density) { (TrackHeight - ThumbInset * 2).toPx() }
            LensScope(
                enabled = true,
                modifier = Modifier.fillMaxSize(),
                lens = {
                    if (actual != null || dragging) {
                        Box(
                            Modifier
                                .absoluteOffset {
                                    val center = unit * HALF + unit * (STOPS - 1) * position.value
                                    val left = (if (ltr) center else width - center) - thumbWidth / 2f
                                    IntOffset(left.roundToInt(), ThumbInset.roundToPx())
                                }
                                .graphicsLayer {
                                    scaleX = swell.value
                                    scaleY = swell.value
                                }
                                .width(with(density) { thumbWidth.toDp() })
                                .height(with(density) { thumbHeight.toDp() })
                                .material(
                                    AppCorners.Circle,
                                    Palette.White.copy(alpha = fill.value.coerceIn(0f, 1f)),
                                    ThumbGlass,
                                    magnify = true,
                                    beneath = page,
                                ),
                        )
                    }
                },
            ) {
                Box(Modifier.fillMaxSize().background(colors.surfaceVariant, AppCorners.Circle))
            }
        }
        labels?.let { names ->
            Row(Modifier.fillMaxWidth()) {
                names.forEach { name ->
                    Text(
                        name,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** With [discrete], a value is snapped to the nearest stop: low below 0.31, high above 0.7, the middle between. */
private fun snap(value: Float, discrete: Boolean): Float = when {
    !discrete -> value
    value < LOW_EDGE -> 0f
    value > HIGH_EDGE -> 1f
    else -> HALF
}

/** A value on a [MorphSpring], with the spring it heads home on by default. */
private class SpringValue(initial: Float, private val spec: MorphSpringSpec) {
    private val spring = MorphSpring(VALUE_TOLERANCE, VELOCITY_TOLERANCE).apply { reset(initial) }
    var value by mutableFloatStateOf(initial)
        private set
    private var goal by mutableFloatStateOf(initial)
    val running: Boolean get() = value != goal || !spring.isSettled

    fun target(next: Float, using: MorphSpringSpec = spec) {
        goal = next
        spring.target(next, using)
    }

    fun snap(next: Float) {
        goal = next
        spring.reset(next)
        value = next
    }

    fun advance(seconds: Float) {
        spring.advance(seconds)
        value = spring.value
    }
}

/** The thumb: clear glass with a little bend at its edge. */
private val ThumbGlass = Material(refraction = 0.3f)

private val TrackHeight = Sizes.Control.XXL + Spacing.XS
private val ThumbInset = Spacing.XXS

// Springs as damping ratio and response: snapping to a value, swelling while held, and settling once let go.
private val SnapSpring = MorphSpringSpec(0.7f, 0.3f)
private val ScaleSpring = MorphSpringSpec(0.5f, 0.2f)
private val ReleaseSpring = MorphSpringSpec(0.86f, 0.15f)

private const val STOPS = 3
private const val HALF = 0.5f
private const val LOW_EDGE = 0.31f
private const val HIGH_EDGE = 0.7f
private const val DRAG_SCALE = 1.3f
private const val RESTING_FILL = 0.8f
private const val VALUE_TOLERANCE = 0.0005f
private const val VELOCITY_TOLERANCE = 0.005f
private const val NANOS_PER_SECOND = 1_000_000_000f
