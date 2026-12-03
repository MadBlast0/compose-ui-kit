package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlin.math.roundToInt

/** One line of a [LineChart]. Every series has a value for each label. */
data class LineSeries(val name: String, val values: List<Float>)

/**
 * A multi-series line chart. Lines draw in from the left on first view and morph to new data. Touch and drag across it
 * and a crosshair glides to the nearest point, ticking at each one, while the headline shows each series' value there.
 * Tap a legend entry to hide or show its line.
 */
@Composable
fun LineChart(
    series: List<LineSeries>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    height: Dp = Sizes.Chart.Height,
    format: (Float) -> String = { groupedNumber(it.roundToInt().toLong()) },
) {
    val colors = MaterialTheme.colorScheme
    val palette = AppTheme.colors.series
    val haptics = rememberHaptics()
    val count = labels.size
    var scrub by remember { mutableStateOf<Int?>(null) }
    val hidden = remember { mutableStateListOf<Int>() }
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, Motion.fade(Duration.Slower)) }
    val crossX by animateFloatAsState((scrub ?: 0).toFloat(), Motion.Snappy.spec(), label = "crossX")
    val crossShown by animateFloatAsState(if (scrub != null) 1f else 0f, Motion.fade(Duration.Short), label = "crossShown")
    // Every point morphs to new data from where it is.
    val animated = series.map { s -> s.values.mapIndexed { i, v -> animateFloatAsState(v, Motion.Smooth.spec(), label = "line$i").value } }
    val visibility = series.indices.map { i -> animateFloatAsState(if (i in hidden) 0f else 1f, Motion.fade(Duration.Medium), label = "lineVis$i").value }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            AnimatedLabel(
                scrub?.let { labels[it] } ?: labels.firstOrNull().orEmpty() + " – " + labels.lastOrNull().orEmpty(),
                MaterialTheme.typography.labelLarge.copy(color = colors.onSurfaceVariant),
                modifier = Modifier.weight(1f),
                alignment = Alignment.CenterStart,
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(count) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun pick(x: Float) {
                            val i = (x / size.width * (count - 1)).roundToInt().coerceIn(0, count - 1)
                            if (i != scrub) {
                                haptics.tick()
                                scrub = i
                            }
                        }
                        pick(down.position.x)
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            change.consume()
                            pick(change.position.x)
                        }
                        scrub = null
                    }
                },
        ) {
            Canvas(Modifier.fillMaxWidth().height(height)) {
                if (count < 2) return@Canvas
                val all = animated.flatten()
                val low = (all.minOrNull() ?: 0f).coerceAtMost(0f)
                val high = (all.maxOrNull() ?: 1f).coerceAtLeast(low + 1f)
                fun x(i: Float) = size.width * i / (count - 1)
                fun y(v: Float) = size.height * (1f - (v - low) / (high - low)) * 0.92f + size.height * 0.04f
                // Quiet guides at the quarters.
                for (g in 0..3) {
                    val gy = size.height * g / 3f
                    drawLine(
                        colors.onSurface.copy(alpha = Opacity.Subtle),
                        Offset(0f, gy.coerceIn(0.5f, size.height - 0.5f)),
                        Offset(size.width, gy.coerceIn(0.5f, size.height - 0.5f)),
                        strokeWidth = Sizes.Stroke.Thin.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(Sizes.Chart.Dash.toPx(), Sizes.Chart.Dash.toPx())),
                    )
                }
                clipRect(right = size.width * reveal.value) {
                    animated.forEachIndexed { s, values ->
                        if (visibility[s] <= 0f) return@forEachIndexed
                        val ink = palette[s % palette.size].copy(alpha = visibility[s])
                        val path = Path()
                        values.forEachIndexed { i, v ->
                            val p = Offset(x(i.toFloat()), y(v))
                            if (i == 0) path.moveTo(p.x, p.y) else {
                                val prev = Offset(x(i - 1f), y(values[i - 1]))
                                val midX = (prev.x + p.x) / 2f
                                path.cubicTo(midX, prev.y, midX, p.y, p.x, p.y)
                            }
                        }
                        drawPath(path, ink, style = Stroke(Sizes.Stroke.Medium.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                if (crossShown > 0f) {
                    val cx = x(crossX)
                    drawLine(colors.onSurface.copy(alpha = Opacity.Quiet * crossShown), Offset(cx, 0f), Offset(cx, size.height), Sizes.Stroke.Thin.toPx())
                    animated.forEachIndexed { s, values ->
                        if (visibility[s] <= 0f) return@forEachIndexed
                        val i = crossX.coerceIn(0f, count - 1f)
                        val lo = i.toInt()
                        val hi = (lo + 1).coerceAtMost(count - 1)
                        val v = values[lo] + (values[hi] - values[lo]) * (i - lo)
                        val p = Offset(cx, y(v))
                        drawCircle(colors.background.copy(alpha = crossShown), Sizes.Stroke.Medium.toPx() * 3f, p)
                        drawCircle(palette[s % palette.size].copy(alpha = crossShown * visibility[s]), Sizes.Stroke.Medium.toPx() * 2f, p)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.SM)) {
            series.forEachIndexed { s, line ->
                val off = s in hidden
                val dim by animateFloatAsState(if (off) Opacity.Quiet else 1f, Motion.fade(Duration.Short), label = "legendDim")
                Row(
                    Modifier
                        .graphicsLayer { alpha = dim }
                        .background(colors.surfaceVariant.copy(alpha = Opacity.Medium), AppCorners.Capsule)
                        .pressable(onClick = {
                            haptics.select()
                            if (off) hidden.remove(s) else if (hidden.size < series.size - 1) hidden.add(s)
                        })
                        .padding(horizontal = Spacing.SMPlus, vertical = Spacing.XSPlus),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.XSPlus),
                ) {
                    Box(Modifier.size(Sizes.Indicator.Swatch).background(palette[s % palette.size], AppCorners.Circle))
                    Text(line.name, style = MaterialTheme.typography.labelMedium, color = colors.onSurface, fontWeight = TextWeight.Medium)
                    val at = scrub
                    if (at != null) {
                        Text(format(line.values[at]), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

