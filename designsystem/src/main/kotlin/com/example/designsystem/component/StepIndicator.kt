package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/**
 * Where a person is in a flow of [steps]: finished steps hold a tick, the current one is ringed, and the line between
 * them fills on a spring as [current] moves on. Labels sit centred under their dots, two lines at most.
 */
@Composable
fun StepIndicator(steps: List<String>, current: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val dot = Sizes.Control.XS
    Row(modifier.fillMaxWidth().semantics { stateDescription = "${current + 1} / ${steps.size}" }) {
        steps.forEachIndexed { index, label ->
            val done = index < current
            val here = index == current
            val fill by animateColorAsState(
                if (done || here) colors.primary else colors.surfaceVariant,
                Motion.fade(Duration.Medium),
                label = "stepFill",
            )
            val tick by animateFloatAsState(if (done) 1f else 0f, Motion.Pop.spec(), label = "stepTick")
            val ring by animateFloatAsState(if (here) 1f else 0f, Motion.Snappy.spec(), label = "stepRing")
            val leftLine by animateFloatAsState(if (index <= current) 1f else 0f, Motion.Smooth.spec(), label = "stepLeft")
            val rightLine by animateFloatAsState(if (index < current) 1f else 0f, Motion.Smooth.spec(), label = "stepRight")
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(dot + Spacing.XS * 2)
                        .drawBehind {
                            // The joining line runs dot edge to dot edge, half on each side of this step.
                            val y = size.height / 2f
                            val stroke = Sizes.Stroke.Medium.toPx()
                            val half = (dot / 2 + Spacing.XS).toPx()
                            val base = colors.surfaceVariant
                            if (index > 0) {
                                drawLine(base, Offset(0f, y), Offset(size.width / 2f - half, y), stroke)
                                drawLine(colors.primary, Offset(0f, y), Offset((size.width / 2f - half) * leftLine, y), stroke)
                            }
                            if (index < steps.lastIndex) {
                                val from = size.width / 2f + half
                                drawLine(base, Offset(from, y), Offset(size.width, y), stroke)
                                drawLine(colors.primary, Offset(from, y), Offset(from + (size.width - from) * rightLine, y), stroke)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(dot + Spacing.XS * 2)
                            .graphicsLayer { alpha = ring }
                            .border(Sizes.Stroke.Medium, colors.primary.copy(alpha = 0.35f), AppCorners.Circle),
                    )
                    Box(Modifier.size(dot).background(fill, AppCorners.Circle), contentAlignment = Alignment.Center) {
                        if (tick > 0f) {
                            Icon(
                                Icons.Tick,
                                contentDescription = null,
                                size = Sizes.Icon.SM,
                                tint = colors.onPrimary,
                                bold = true,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = tick
                                    scaleY = tick
                                },
                            )
                        } else {
                            Text(
                                "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (here) colors.onPrimary else colors.onSurfaceVariant,
                                fontWeight = TextWeight.Semibold,
                            )
                        }
                    }
                }
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (here) colors.onSurface else colors.onSurfaceVariant,
                    fontWeight = if (here) TextWeight.Semibold else TextWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = Spacing.XS, start = Spacing.XXS, end = Spacing.XXS),
                )
            }
        }
    }
}
