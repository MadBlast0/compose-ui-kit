package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Two thumbs on one track for a span such as a price or a date range. [start] and [end] run from 0 to 1. Touch near
 * either thumb to drag it; the nearer one is taken, and the thumbs never cross. The dragged thumb swells, a tag over
 * it shows [valueLabel], and with [steps] each step is marked and ticks.
 */
@Composable
fun RangeSlider(
    start: Float,
    end: Float,
    onRangeChange: (Float, Float) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    valueLabel: ((Float) -> String)? = null,
    onRangeChangeFinished: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val haptics = rememberHaptics()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val measurer = rememberTextMeasurer()
    var width by remember { mutableFloatStateOf(1f) }
    // Which thumb is held: 0 none, 1 start, 2 end.
    var held by remember { mutableIntStateOf(0) }
    var lastNotch by remember { mutableStateOf(-1) }
    val latestStart by rememberUpdatedState(start.coerceIn(0f, 1f))
    val latestEnd by rememberUpdatedState(end.coerceIn(0f, 1f))
    val latestChange by rememberUpdatedState(onRangeChange)
    val latestFinished by rememberUpdatedState(onRangeChangeFinished)
    val startSwell by animateFloatAsState(if (held == 1) 1f else 0f, Motion.Snappy.spec(), label = "rangeStart")
    val endSwell by animateFloatAsState(if (held == 2) 1f else 0f, Motion.Snappy.spec(), label = "rangeEnd")
    val tag by animateFloatAsState(if (held != 0 && valueLabel != null) 1f else 0f, Motion.fade(Duration.Short), label = "rangeTag")
    val shownStart by animateFloatAsState(latestStart, Motion.Snappy.spec(), label = "rangeShownStart")
    val shownEnd by animateFloatAsState(latestEnd, Motion.Snappy.spec(), label = "rangeShownEnd")

    fun snap(raw: Float): Float = if (steps > 0) (raw * steps).roundToInt() / steps.toFloat() else raw

    fun move(x: Float) {
        val along = ((if (rtl) width - x else x) / width).coerceIn(0f, 1f)
        val value = snap(along)
        val notch = if (steps > 0) (value * steps).roundToInt() else if (value <= 0f || value >= 1f) value.roundToInt() else -1
        if (notch != lastNotch && notch >= 0) haptics.tick()
        lastNotch = notch
        if (held == 1) latestChange(minOf(value, latestEnd), latestEnd)
        if (held == 2) latestChange(latestStart, maxOf(value, latestStart))
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(Sizes.TouchTarget.Comfortable + if (valueLabel != null) Spacing.XXL else Spacing.None)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = valueLabel?.let { "${it(start)} – ${it(end)}" } ?: "${(start * 100).roundToInt()}–${(end * 100).roundToInt()}%"
            }
            .pointerInput(rtl, steps) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val along = ((if (rtl) width - down.position.x else down.position.x) / width)
                    // The nearer thumb is taken; when they sit together, the side of the touch decides.
                    held = when {
                        abs(along - latestStart) < abs(along - latestEnd) -> 1
                        abs(along - latestStart) > abs(along - latestEnd) -> 2
                        along < latestStart -> 1
                        else -> 2
                    }
                    lastNotch = -1
                    move(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        move(change.position.x)
                    }
                    held = 0
                    latestFinished?.invoke()
                }
            }
            .drawBehind {
                val trackHeight = Sizes.Indicator.SliderTrack.toPx()
                val y = size.height - Sizes.TouchTarget.Comfortable.toPx() / 2f
                val top = y - trackHeight / 2f
                fun xOf(v: Float) = if (rtl) size.width - v * size.width else v * size.width
                val a = xOf(shownStart)
                val b = xOf(shownEnd)
                val radius = CornerRadius(trackHeight / 2f)
                drawRoundRect(colors.onSurface.copy(alpha = Opacity.Light), Offset(0f, top), Size(size.width, trackHeight), radius)
                drawRoundRect(colors.primary, Offset(minOf(a, b), top), Size(abs(b - a), trackHeight), radius)
                if (steps in 1..MAX_MARKS) {
                    for (i in 1 until steps) {
                        val v = i / steps.toFloat()
                        val inside = v in shownStart..shownEnd
                        drawCircle(
                            if (inside) colors.onPrimary.copy(alpha = 0.55f) else colors.onSurface.copy(alpha = 0.3f),
                            radius = Spacing.XXS.toPx(),
                            center = Offset(xOf(v), y),
                        )
                    }
                }
                val thumb = Sizes.Indicator.SliderThumbRadius.toPx() * 1.25f
                listOf(a to startSwell, b to endSwell).forEach { (x, swell) ->
                    val r = thumb * (1f + SWELL * swell)
                    drawCircle(colors.shadow(), radius = r + 1.5f, center = Offset(x, y + 1f))
                    drawCircle(androidx.compose.ui.graphics.Color.White, radius = r, center = Offset(x, y))
                }
                val label = valueLabel
                if (label != null && tag > 0f && held != 0) {
                    val value = if (held == 1) latestStart else latestEnd
                    val x = if (held == 1) a else b
                    val text = measurer.measure(label(value), typography.labelMedium.copy(color = colors.surface, fontWeight = TextWeight.Medium))
                    val w = text.size.width + Spacing.MD.toPx() * 2f
                    val h = Sizes.Control.XS.toPx()
                    val cx = x.coerceIn(w / 2f, size.width - w / 2f)
                    val bottom = y - Spacing.XL.toPx() + (1f - tag) * Spacing.XSPlus.toPx()
                    drawRoundRect(colors.onSurface.copy(alpha = tag), Offset(cx - w / 2f, bottom - h), Size(w, h), CornerRadius(h / 2f))
                    drawText(text, alpha = tag, topLeft = Offset(cx - text.size.width / 2f, bottom - h + (h - text.size.height) / 2f))
                }
            },
    )
}

private fun androidx.compose.material3.ColorScheme.shadow() = onSurface.copy(alpha = 0.18f)

private const val SWELL = 0.28f
private const val MAX_MARKS = 20
