package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes

/**
 * A small trend line beside a value. It draws itself in from the left, a soft fill rises under it, and the last point
 * is marked. Coloured for success when the trend ends higher than it began and danger when lower, unless [color] is given.
 */
@Composable
fun Sparkline(
    values: List<Float>,
    contentDescription: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    width: Dp = 96.dp,
    height: Dp = 32.dp,
) {
    val trend = when {
        values.size < 2 -> MaterialTheme.colorScheme.primary
        values.last() >= values.first() -> AppTheme.colors.success
        else -> AppTheme.colors.danger
    }
    val ink = color ?: trend
    val draw = remember { Animatable(0f) }
    LaunchedEffect(values) {
        draw.snapTo(0f)
        draw.animateTo(1f, Motion.fade(Duration.Slower))
    }
    Canvas(modifier.width(width).height(height).semantics { this.contentDescription = contentDescription }) {
        if (values.size < 2) return@Canvas
        val low = values.min()
        val high = values.max()
        val span = (high - low).takeIf { it > 0f } ?: 1f
        val pad = Sizes.Stroke.Medium.toPx() * 2f
        val points = values.mapIndexed { i, v ->
            Offset(
                pad + (size.width - pad * 2) * i / (values.size - 1),
                pad + (size.height - pad * 2) * (1f - (v - low) / span),
            )
        }
        val line = Path().apply {
            moveTo(points[0].x, points[0].y)
            // Soft curves between points, through their midpoints.
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val now = points[i]
                val mid = Offset((prev.x + now.x) / 2f, (prev.y + now.y) / 2f)
                quadraticTo(prev.x, prev.y, mid.x, mid.y)
            }
            lineTo(points.last().x, points.last().y)
        }
        val measure = PathMeasure().apply { setPath(line, false) }
        val partial = Path()
        measure.getSegment(0f, measure.length * draw.value, partial, true)
        val reach = pad + (size.width - pad * 2) * draw.value
        clipRect(right = reach) {
            val area = Path().apply {
                addPath(line)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(area, Brush.verticalGradient(listOf(ink.copy(alpha = FILL_ALPHA), Color.Transparent)))
        }
        drawPath(partial, ink, style = Stroke(Sizes.Stroke.Medium.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (draw.value >= 1f) {
            drawCircle(ink, radius = Sizes.Stroke.Medium.toPx() * 1.6f, center = points.last())
        }
    }
}

private const val FILL_ALPHA = 0.22f
