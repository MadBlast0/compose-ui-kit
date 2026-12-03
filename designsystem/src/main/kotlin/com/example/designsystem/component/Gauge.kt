package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * A value against a known range, on a 240° arc. The arc sweeps to [value] on a spring and the number in the middle
 * rolls with it. Past [warnAt] the arc turns the warning colour, past [dangerAt] the danger colour.
 */
@Composable
fun Gauge(
    value: Float,
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp,
    warnAt: Float = 0.7f,
    dangerAt: Float = 0.9f,
    format: (Float) -> String = { "${(it * 100).roundToInt()}%" },
) {
    val colors = MaterialTheme.colorScheme
    val clamped = value.coerceIn(0f, 1f)
    val shown by animateFloatAsState(clamped, Motion.Smooth.spec(), label = "gauge")
    val arc by animateColorAsState(
        when {
            clamped >= dangerAt -> AppTheme.colors.danger
            clamped >= warnAt -> AppTheme.colors.warning
            else -> colors.primary
        },
        Motion.fade(Duration.Medium),
        label = "gaugeColor",
    )
    Box(
        modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.09f
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(colors.surfaceVariant, START, SWEEP, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(arc, START, SWEEP * shown, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            // A small knob at the end of the arc.
            val angle = Math.toRadians((START + SWEEP * shown).toDouble())
            val r = arcSize.width / 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(colors.background, radius = stroke * 0.32f, center = Offset(c.x + r * cos(angle).toFloat(), c.y + r * sin(angle).toFloat()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = Spacing.XS)) {
            AnimatedLabel(
                format(clamped),
                MaterialTheme.typography.headlineSmall.copy(color = colors.onSurface, fontWeight = TextWeight.Semibold, fontFeatureSettings = "tnum"),
                animateSize = false,
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant, maxLines = 1)
        }
    }
}

private const val START = 150f
private const val SWEEP = 240f
