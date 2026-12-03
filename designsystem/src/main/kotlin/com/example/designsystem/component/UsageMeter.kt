package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.unit.dp
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/** One part of what fills a [UsageMeter]. */
data class UsagePart(val label: String, val amount: Float, val color: Color? = null)

/**
 * What fills an allowance and how close it is to [limit]: one bar split into [parts], each growing to its share on a
 * spring, with a legend under it and the total rolling at the top. The total turns the warning colour past 80%
 * and the danger colour once full.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UsageMeter(
    title: String,
    parts: List<UsagePart>,
    limit: Float,
    modifier: Modifier = Modifier,
    format: (Float) -> String = { "%.1f".format(it) },
    unit: String = "",
) {
    val colors = MaterialTheme.colorScheme
    val series = AppTheme.colors.series
    val used = parts.sumOf { it.amount.toDouble() }.toFloat()
    val share = if (limit > 0f) used / limit else 0f
    val totalColor = when {
        share >= 1f -> AppTheme.colors.danger
        share >= 0.8f -> AppTheme.colors.warning
        else -> colors.onSurface
    }
    val shares = parts.map { (it.amount / limit.coerceAtLeast(0.0001f)).coerceAtLeast(0f) }
    val animated = shares.mapIndexed { i, s -> animateFloatAsState(s, Motion.Smooth.spec(), label = "usage$i").value }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = colors.onSurface, fontWeight = TextWeight.Medium, modifier = Modifier.weight(1f))
            AnimatedLabel(
                "${format(used)} / ${format(limit)}$unit",
                MaterialTheme.typography.labelLarge.copy(color = totalColor, fontFeatureSettings = "tnum"),
                animateSize = false,
            )
        }
        Canvas(Modifier.fillMaxWidth().height(Sizes.Indicator.Bar)) {
            val radius = CornerRadius(size.height / 2f)
            drawRoundRect(colors.surfaceVariant, cornerRadius = radius)
            clipPath(Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, radius)) }) {
                var x = 0f
                val gap = 2.dp.toPx()
                animated.forEachIndexed { i, s ->
                    val w = (size.width * s).coerceAtMost(size.width - x)
                    if (w > 0f) {
                        drawRect(parts[i].color ?: series[i % series.size], Offset(x, 0f), Size((w - gap).coerceAtLeast(0f), size.height))
                    }
                    x += w
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.LG), verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
            parts.forEachIndexed { i, part ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.XSPlus)) {
                    Box(Modifier.size(Sizes.Indicator.Swatch).background(part.color ?: series[i % series.size], AppCorners.Circle))
                    Text(part.label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    Text(format(part.amount) + unit, style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                }
            }
        }
    }
}
