package com.example.designsystem.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

private const val MUTED_BORDER_ALPHA = Opacity.Medium
private val RowHeight = Sizes.Control.XL
private val RowShape = AppCorners.Lists.ListItem

/** Place inside a `selectableGroup` so screen readers treat the options as one set. */
@Composable
fun RadioButton(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Spacer(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .then(radioDot(selected, enabled)),
    )
}

@Composable
private fun radioDot(selected: Boolean, enabled: Boolean): Modifier {
    val colors = MaterialTheme.colorScheme
    val dot by animateFloatAsState(if (selected) 1f else 0f, Motion.Snappy.spec(), label = "radioDot")
    val idleBorder = colors.onSurfaceVariant.copy(alpha = MUTED_BORDER_ALPHA)
    return Modifier
        .size(Sizes.Icon.LG)
        .alpha(if (enabled) 1f else DISABLED_ALPHA)
        .drawBehind {
            val progress = dot.coerceIn(0f, 1f)
            val stroke = (1.5f + 0.5f * progress).dp.toPx()
            drawCircle(
                lerp(idleBorder, colors.primary, progress),
                radius = (size.minDimension - stroke) / 2f,
                style = Stroke(stroke),
            )
            drawCircle(colors.primary, radius = Sizes.Indicator.RadioDotRadius.toPx() * dot.coerceAtLeast(0f))
        }
}

/** A list of options. One highlight glides to the chosen row while the new dot springs in. */
@Composable
fun RadioGroup(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    val colors = MaterialTheme.colorScheme
    val highlightOffset by animateDpAsState(RowHeight * selected, Motion.ShapeMorph.spec(), label = "radioHighlight")
    Box(modifier.selectableGroup()) {
        Box(
            Modifier
                .offset { IntOffset(0, highlightOffset.roundToPx()) }
                .fillMaxWidth()
                .height(RowHeight)
                .background(AppTheme.colors.accent, RowShape),
        )
        Column {
            options.forEachIndexed { index, option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(RowHeight)
                        .selectable(
                            selected = index == selected,
                            interactionSource = null,
                            indication = null,
                            role = Role.RadioButton,
                            onClick = { if (index != selected) haptics.select(); onSelect(index) },
                        )
                        .padding(horizontal = Spacing.MD),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.MD),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(radioDot(index == selected, enabled = true))
                    Text(option, color = colors.onSurface, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                }
            }
        }
    }
}
