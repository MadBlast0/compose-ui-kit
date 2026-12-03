package com.example.designsystem.component

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.reducedMotion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme

private const val SHIMMER_MILLIS = Duration.Shimmer

/** A shimmering placeholder. Size it to match the content it stands in for, so nothing shifts on load. */
@Composable
fun Skeleton(
    modifier: Modifier = Modifier,
    shape: Shape = AppCorners.Misc.LoadingSkeleton,
    base: Color = MaterialTheme.colorScheme.surfaceVariant,
    highlight: Color = AppTheme.colors.accent,
    durationMillis: Int = SHIMMER_MILLIS,
) {
    // Reduced motion shows a still block.
    val still = reducedMotion
    // Read only while drawing, so the shimmer redraws each frame without recomposing anything.
    val sweep = rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis, easing = Ease.Linear)),
        label = "skeletonSweep",
    )
    Spacer(
        modifier
            .clip(shape)
            .drawBehind {
                if (still) {
                    drawRect(base)
                    return@drawBehind
                }
                val span = size.width * 2f
                val x = span * sweep.value
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(base, highlight, base),
                        start = Offset(x, 0f),
                        end = Offset(x + span, 0f),
                        tileMode = TileMode.Repeated,
                    ),
                )
            },
    )
}
