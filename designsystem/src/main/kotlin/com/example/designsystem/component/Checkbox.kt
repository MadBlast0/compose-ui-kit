package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.util.lerp as lerpFloat
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Sizes

private const val CHECK_MILLIS = Duration.Medium
private const val MUTED_BORDER_ALPHA = Opacity.Muted
private const val VIEWPORT = 24f
private val CheckPoints = floatArrayOf(6f, 12.5f, 10f, 16.5f, 18f, 8f)
private val DashPoints = floatArrayOf(6f, 12f, 12f, 12f, 18f, 12f)

/**
 * The fill springs in while the check draws itself. [indeterminate] morphs the same path into a dash.
 * Give it a label by merging semantics with its row.
 */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    indeterminate: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val active = checked || indeterminate
    val haptics = rememberHaptics()
    val fill by animateFloatAsState(if (active) 1f else 0f, Motion.Snappy.spec(), label = "checkFill")
    val draw by animateFloatAsState(if (active) 1f else 0f, Motion.fade(CHECK_MILLIS), label = "checkDraw")
    val dash by animateFloatAsState(if (indeterminate) 1f else 0f, Motion.Snappy.spec(), label = "checkDash")
    val interactionSource = remember { MutableInteractionSource() }
    val source = remember { Path() }
    val drawn = remember { Path() }
    val measure = remember { PathMeasure() }
    val idleBorder = colors.onSurfaceVariant.copy(alpha = MUTED_BORDER_ALPHA)
    Spacer(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .pressScale(interactionSource, pressedScale = 0.9f)
            .size(Sizes.Icon.Default)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { haptics.toggle(it); onCheckedChange(it) },
            )
            .drawBehind {
                val corner = CornerRadius(Radii.XSPlus.toPx())
                if (fill < 1f) {
                    drawRoundRect(idleBorder, cornerRadius = corner, style = Stroke(Sizes.Stroke.Regular.toPx()))
                }
                scale(fill.coerceAtLeast(0f)) {
                    drawRoundRect(colors.primary, cornerRadius = corner)
                }
                val unit = size.minDimension / VIEWPORT
                fun point(index: Int) = lerpFloat(CheckPoints[index], DashPoints[index], dash) * unit
                source.rewind()
                source.moveTo(point(0), point(1))
                source.lineTo(point(2), point(3))
                source.lineTo(point(4), point(5))
                drawn.rewind()
                measure.setPath(source, false)
                measure.getSegment(0f, measure.length * draw.coerceIn(0f, 1f), drawn, true)
                drawPath(
                    drawn,
                    lerp(colors.primary, colors.onPrimary, fill.coerceIn(0f, 1f)),
                    style = Stroke(3f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            },
    )
}
