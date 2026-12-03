package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes

private const val SPIN_MILLIS = Duration.Spin
private const val SPIN_SWEEP = 270f
private const val FULL_TURN = 360f

/** An indeterminate spinner for loading states. */
@Composable
fun Spinner(modifier: Modifier = Modifier, color: Color = LocalContentColor.current, size: Dp = Sizes.Icon.MD) {
    // Read only while drawing, so spinning redraws without recomposing.
    val rotation = rememberInfiniteTransition(label = "spinner").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(SPIN_MILLIS, easing = Ease.Linear)),
        label = "spinnerRotation",
    )
    Spacer(
        modifier
            .size(size)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
            .drawBehind {
                val stroke = this.size.minDimension * 0.14f
                drawArc(
                    color = color,
                    startAngle = rotation.value,
                    sweepAngle = SPIN_SWEEP,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            },
    )
}

/** A short track with a segment sliding across it, for waits of unknown length. */
@Composable
fun LoadingLine(modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    // Read only while drawing, so the slide redraws without recomposing.
    val travel = rememberInfiniteTransition(label = "loadingLine").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Duration.Sweep, easing = Ease.InOut)),
        label = "loadingLineTravel",
    )
    Spacer(
        modifier
            .size(LoadingLineWidth, LoadingLineHeight)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
            .drawBehind {
                val radius = CornerRadius(size.height / 2f)
                drawRoundRect(track, cornerRadius = radius)
                val segment = size.width * LOADING_SEGMENT
                // The segment enters from beyond the left end and leaves past the right, clipped to the track.
                val start = -segment + (size.width + segment) * travel.value
                val left = start.coerceAtLeast(0f)
                val right = (start + segment).coerceAtMost(size.width)
                if (right > left) {
                    drawRoundRect(color, Offset(left, 0f), Size(right - left, size.height), radius)
                }
            },
    )
}

private val LoadingLineWidth = Sizes.Indicator.LoadingSegment
private val LoadingLineHeight = Sizes.Stroke.Indicator
private const val LOADING_SEGMENT = 0.4f

/**
 * A horizontal bar. [progress] runs from 0 to 1. One spring drives the fill and, with [showValue], the percentage
 * beside [label], so the two always agree. At 100% the fill turns the success colour and a tick settles in.
 */
@Composable
fun LinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
    showValue: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val done = progress >= 1f
    val fraction by animateFloatAsState(progress.coerceIn(0f, 1f), Motion.Smooth.spec(), label = "linearProgress")
    val fill by animateColorAsState(
        targetValue = if (done) AppTheme.colors.success else colors.primary,
        animationSpec = Motion.fade(Duration.Medium),
        label = "linearProgressColor",
    )
    val bar = @Composable { barModifier: Modifier ->
        Spacer(
            barModifier
                .fillMaxWidth()
                .height(Sizes.Indicator.ProgressBar)
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) }
                .drawBehind {
                    val radius = CornerRadius(size.height / 2f)
                    drawRoundRect(colors.surfaceVariant, cornerRadius = radius)
                    drawRoundRect(fill, size = Size(size.width * fraction, size.height), cornerRadius = radius)
                },
        )
    }
    if (label == null && !showValue) {
        bar(modifier)
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.SM)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            label?.let {
                AnimatedLabel(
                    it,
                    MaterialTheme.typography.labelLarge.copy(color = colors.onSurface, fontWeight = TextWeight.Medium),
                    modifier = Modifier.weight(1f),
                    alignment = Alignment.CenterStart,
                )
            } ?: Spacer(Modifier.weight(1f))
            if (showValue) {
                DoneTick(done, fill)
                AnimatedCounter(
                    (fraction * 100f).roundToInt().toLong(),
                    MaterialTheme.typography.labelLarge.copy(
                        color = colors.onSurfaceVariant,
                        fontFeatureSettings = "tnum",
                    ),
                    format = { "$it%" },
                )
            }
        }
        bar(Modifier)
    }
}

/** A tick that settles in beside a finished count. */
@Composable
private fun DoneTick(done: Boolean, tint: Color) {
    val shown by animateFloatAsState(if (done) 1f else 0f, Motion.Pop.spec(), label = "progressTick")
    val gap = Spacing.XS
    Box(Modifier.width((Sizes.Icon.SM + gap) * shown.coerceIn(0f, 1f))) {
        Icon(
            Icons.Tick,
            contentDescription = null,
            size = Sizes.Icon.SM,
            tint = tint,
            modifier = Modifier
                .wrapContentWidth(unbounded = true, align = Alignment.Start)
                .graphicsLayer {
                    scaleX = shown
                    scaleY = shown
                    alpha = shown.coerceIn(0f, 1f)
                },
        )
    }
}

/**
 * A circular meter. [progress] runs from 0 to 1. The arc follows one smooth spring; at 100% it turns the success
 * colour and a tick draws itself in the middle.
 */
@Composable
fun RingProgress(progress: Float, modifier: Modifier = Modifier, size: Dp = Sizes.Icon.XL) {
    val colors = MaterialTheme.colorScheme
    val done = progress >= 1f
    val fraction by animateFloatAsState(progress.coerceIn(0f, 1f), Motion.Smooth.spec(), label = "ringProgress")
    val arc by animateColorAsState(
        if (done) AppTheme.colors.success else colors.primary,
        Motion.fade(Duration.Medium),
        label = "ringColor",
    )
    val tick by animateFloatAsState(if (done) 1f else 0f, Motion.fade(Duration.Medium), label = "ringTick")
    Spacer(
        modifier
            .size(size)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f) }
            .drawBehind {
                val stroke = this.size.minDimension * 0.12f
                val inset = stroke / 2f
                val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                val topLeft = Offset(inset, inset)
                drawArc(colors.surfaceVariant, 0f, FULL_TURN, false, topLeft, arcSize, style = Stroke(stroke))
                drawArc(
                    arc,
                    -90f,
                    FULL_TURN * fraction,
                    false,
                    topLeft,
                    arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                if (tick > 0f) {
                    // A tick in the middle, drawn from its short arm to the end of its long one.
                    val d = this.size.minDimension
                    val a = Offset(d * 0.32f, d * 0.52f)
                    val b = Offset(d * 0.45f, d * 0.64f)
                    val c = Offset(d * 0.69f, d * 0.38f)
                    val first = (tick / TICK_SPLIT).coerceIn(0f, 1f)
                    val second = ((tick - TICK_SPLIT) / (1f - TICK_SPLIT)).coerceIn(0f, 1f)
                    val path = Path().apply {
                        moveTo(a.x, a.y)
                        lineTo(a.x + (b.x - a.x) * first, a.y + (b.y - a.y) * first)
                        if (second > 0f) lineTo(b.x + (c.x - b.x) * second, b.y + (c.y - b.y) * second)
                    }
                    drawPath(path, arc, style = Stroke(stroke * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            },
    )
}

private const val TICK_SPLIT = 0.35f
