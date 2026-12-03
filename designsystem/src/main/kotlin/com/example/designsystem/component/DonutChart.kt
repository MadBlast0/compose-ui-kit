package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val Lift = Sizes.Chart.SliceLift
private val Swatch = Sizes.Indicator.Swatch
private val LegendRow = Spacing.XSPlus
private const val THICKEN = 0.18f
private const val DIM_ALPHA = Opacity.Quiet
private const val GAP_DEGREES = 2f
private const val TRAIL_DEGREES = 10f
private const val FULL_TURN = 360f
private const val TOP = -90f
private const val PERCENT = 100

@Immutable
data class DonutDatum(val key: String, val label: String, val value: Float)

/**
 * Shares of a whole. Small shares fold into Other ([groupBelow], [maxSegments]). On
 * first view the ring sweeps down from the top with each trailing edge a little behind the one before. Tapping a
 * segment or its legend row pins it: it slides out along its middle and thickens, the rest dim, and the centre rolls
 * to its value. Tapping it again, or the centre, lets go.
 */
@Composable
fun DonutChart(
    data: List<DonutDatum>,
    label: String,
    totalLabel: String,
    otherLabel: String,
    emptyLabel: String,
    modifier: Modifier = Modifier,
    formatValue: (Float) -> String = { groupedNumber(it.toLong()) },
    size: Dp = Sizes.Chart.DonutSize,
    thickness: Dp = Sizes.Chart.DonutThickness,
    groupBelow: Float = 0.04f,
    maxSegments: Int = 6,
) {
    val colors = MaterialTheme.colorScheme
    val series = AppTheme.colors.series.ifEmpty { listOf(colors.onSurface) }
    val shown = remember(data, groupBelow, maxSegments, otherLabel) {
        grouped(data.filter { it.value > 0f }, groupBelow, maxSegments, otherLabel)
    }
    val total = shown.sumOf { it.value.toDouble() }.toFloat()
    var active by remember { mutableStateOf<String?>(null) }
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) { sweep.animateTo(1f, Motion.fade(Duration.Long * 2)) }
    val lifts = shown.map { datum ->
        key(datum.key) {
            animateFloatAsState(if (active == datum.key) 1f else 0f, Motion.Snappy.spec(), label = "lift").value
        }
    }
    val dim by animateFloatAsState(if (active != null) 1f else 0f, Motion.Soft.spec(), label = "dim")
    val pinned = shown.firstOrNull { it.key == active }
    fun colorOf(index: Int): Color = series[index % series.size]

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .size(size)
                    .semantics {
                        contentDescription = "$label. " + shown.joinToString(", ") {
                            "${it.label} ${formatValue(it.value)}"
                        }
                    }
                    .pointerInput(shown) {
                        detectTapGestures { tap ->
                            val centre = Offset(this.size.width / 2f, this.size.height / 2f)
                            val distance = hypot(tap.x - centre.x, tap.y - centre.y)
                            val outer = this.size.width / 2f
                            if (distance < outer - thickness.toPx() * 2 || total <= 0f) {
                                active = null
                                return@detectTapGestures
                            }
                            val degrees = (
                                (atan2(tap.y - centre.y, tap.x - centre.x) * 180 / PI).toFloat() - TOP +
                                    FULL_TURN
                                ) % FULL_TURN
                            var start = 0f
                            for (datum in shown) {
                                val end = start + datum.value / total * FULL_TURN
                                if (degrees in start..end) {
                                    active = if (active == datum.key) null else datum.key
                                    break
                                }
                                start = end
                            }
                        }
                    },
            ) {
                if (total <= 0f) {
                    drawCircle(
                        colors.surfaceVariant,
                        radius = this.size.minDimension / 2 - thickness.toPx(),
                        style = Stroke(thickness.toPx()),
                    )
                    return@Canvas
                }
                val inset = thickness.toPx() / 2 + Lift.toPx() + thickness.toPx() * THICKEN
                val ring = Size(this.size.width - inset * 2, this.size.height - inset * 2)
                val reached = sweep.value * FULL_TURN
                var start = 0f
                val gap = if (shown.size > 1) GAP_DEGREES else 0f
                shown.forEachIndexed { index, datum ->
                    val span = datum.value / total * FULL_TURN
                    val end = (reached - index * TRAIL_DEGREES * (1f - sweep.value)).coerceAtMost(start + span)
                    if (end > start + gap) {
                        val lift = lifts[index]
                        val middle = (TOP + start + span / 2) * PI.toFloat() / 180f
                        val push = Offset(cos(middle), sin(middle)) * (Lift.toPx() * lift)
                        val quiet = 1f - dim * (1f - lift) * (1f - DIM_ALPHA)
                        drawArc(
                            color = colorOf(index).copy(alpha = quiet),
                            startAngle = TOP + start + gap / 2,
                            sweepAngle = end - start - gap,
                            useCenter = false,
                            topLeft = Offset(inset, inset) + push,
                            size = ring,
                            style = Stroke(thickness.toPx() * (1f + THICKEN * lift)),
                        )
                    }
                    start += span
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(size - thickness * 3),
            ) {
                AnimatedLabel(
                    if (total <= 0f) emptyLabel else formatValue(pinned?.value ?: total),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = TextWeight.Bold,
                        color = colors.onSurface,
                    ),
                )
                AnimatedLabel(
                    pinned?.label ?: totalLabel,
                    style = MaterialTheme.typography.labelMedium.copy(color = colors.onSurfaceVariant),
                )
            }
        }
        Spacer(Modifier.size(Spacing.LG))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LegendRow)) {
            shown.forEachIndexed { index, datum ->
                val share = if (total > 0f) (datum.value / total * PERCENT).roundToInt() else 0
                Row(
                    Modifier
                        .fillMaxWidth()
                        .pressable({ active = if (active == datum.key) null else datum.key })
                        .padding(vertical = Spacing.XXS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(Swatch).background(colorOf(index), AppCorners.Circle))
                    Text(
                        datum.label,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (active == datum.key) TextWeight.Semibold else TextWeight.Regular,
                        ),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = Spacing.SM),
                    )
                    Text(
                        "${formatValue(datum.value)} · $share%",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** The biggest shares, with what is under [groupBelow] of the whole, or past [maxSegments], as one Other. */
fun grouped(data: List<DonutDatum>, groupBelow: Float, maxSegments: Int, otherLabel: String): List<DonutDatum> {
    val total = data.sumOf { it.value.toDouble() }.toFloat()
    if (total <= 0f) return emptyList()
    val sorted = data.sortedByDescending { it.value }
    val big = sorted.filter { it.value / total >= groupBelow }.take((maxSegments - 1).coerceAtLeast(1))
    val rest = sorted - big.toSet()
    val other = rest.sumOf { it.value.toDouble() }.toFloat()
    return if (other > 0f) big + DonutDatum(OTHER_KEY, otherLabel, other) else big
}

private const val OTHER_KEY = "other"
