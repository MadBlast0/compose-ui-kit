package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlin.math.min

private val MaxBarWidth = Sizes.Chart.MaxBarWidth
private val BarRadius = Radii.XSPlus
private val Dash = Sizes.Chart.Dash
private val Hairline = Sizes.Stroke.Thin
private const val BAR_SHARE = 0.62f
private const val QUIET_ALPHA = Opacity.Quiet
private const val AVERAGE_ALPHA = Opacity.Muted

/** How many bars the growth wave spans at once, so neighbours overlap as they rise. */
private const val WAVE_SPAN = 6f

/** One bar. A [key] that survives a change of range keeps its bar, which then morphs to its new height. */
@Immutable
data class BarDatum(val key: String, val label: String, val value: Float, val axisLabel: String? = null)

/**
 * Values over time. The headline shows the average until a bar is scrubbed (drag
 * sideways or tap; vertical swipes still scroll the page), then that bar's value and label. Bars grow in a wave on
 * first view and morph when the data changes; the average is a dashed reference line.
 */
@Composable
fun BarChart(
    data: List<BarDatum>,
    label: String,
    period: String,
    averageLabel: String,
    modifier: Modifier = Modifier,
    formatValue: (Float) -> String = { groupedNumber(it.toLong()) },
    showAverage: Boolean = true,
    height: Dp = Sizes.Chart.Height,
) {
    val colors = MaterialTheme.colorScheme
    var scrubbed by remember(data.size) { mutableStateOf<Int?>(null) }
    val most = (data.maxOfOrNull { it.value } ?: 0f).coerceAtLeast(1f)
    val average = if (data.isEmpty()) 0f else data.sumOf { it.value.toDouble() }.toFloat() / data.size
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, Motion.fade(Duration.Long * 2)) }
    val heights = data.map { datum ->
        key(datum.key) { animateFloatAsState(datum.value / most, Motion.Soft.spec(), label = "bar").value }
    }
    val averageAt by animateFloatAsState(average / most, Motion.Soft.spec(), label = "average")
    val picked = scrubbed?.let(data::getOrNull)
    val highest = data.maxByOrNull { it.value }
    val lowest = data.minByOrNull { it.value }
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        AnimatedLabel(
            formatValue(picked?.value ?: average),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = TextWeight.Bold, color = colors.onSurface),
            alignment = Alignment.CenterStart,
        )
        AnimatedLabel(
            picked?.label ?: "$averageLabel · $period",
            style = MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant),
            alignment = Alignment.CenterStart,
        )
        Canvas(
            Modifier
                .padding(top = Spacing.MD)
                .fillMaxWidth()
                .height(height)
                .semantics {
                    contentDescription = listOfNotNull(
                        "$label, $period",
                        "$averageLabel ${formatValue(average)}",
                        highest?.let { "${it.label} ${formatValue(it.value)}" },
                        lowest?.let { "${it.label} ${formatValue(it.value)}" },
                    ).joinToString(". ")
                }
                .pointerInput(data.size) {
                    fun at(x: Float) = (x / (size.width / data.size.coerceAtLeast(1))).toInt().coerceIn(data.indices)
                    detectHorizontalDragGestures(
                        onDragStart = { if (data.isNotEmpty()) scrubbed = at(it.x) },
                        onDragEnd = { scrubbed = null },
                        onDragCancel = { scrubbed = null },
                    ) { change, _ -> if (data.isNotEmpty()) scrubbed = at(change.position.x) }
                }
                .pointerInput(data.size) {
                    detectTapGestures { offset ->
                        if (data.isEmpty()) return@detectTapGestures
                        val index = (offset.x / (size.width / data.size)).toInt().coerceIn(data.indices)
                        scrubbed = if (scrubbed == index) null else index
                    }
                },
        ) {
            val count = data.size
            if (count == 0) return@Canvas
            val slot = size.width / count
            val barWidth = min(slot * BAR_SHARE, MaxBarWidth.toPx())
            val radius = min(barWidth / 2, BarRadius.toPx())
            val plot = size.height
            heights.forEachIndexed { index, share ->
                val wave = ((grow.value * (count + WAVE_SPAN) - index) / WAVE_SPAN).coerceIn(0f, 1f)
                val barHeight = (share * plot * wave).coerceAtLeast(if (share > 0f) radius else 0f)
                val left = slot * index + (slot - barWidth) / 2
                val quiet = scrubbed != null && scrubbed != index
                drawRoundRect(
                    color = if (quiet) colors.onSurface.copy(alpha = QUIET_ALPHA) else colors.onSurface,
                    topLeft = Offset(left, plot - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }
            drawLine(colors.outline, Offset(0f, plot), Offset(size.width, plot), Hairline.toPx())
            if (showAverage && average > 0f) {
                val y = plot - averageAt * plot * grow.value
                drawLine(
                    colors.onSurfaceVariant.copy(alpha = AVERAGE_ALPHA),
                    Offset(0f, y),
                    Offset(size.width, y),
                    Hairline.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(Dash.toPx(), Dash.toPx())),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = Spacing.XS)) {
            data.forEach { datum ->
                Text(
                    datum.axisLabel.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
