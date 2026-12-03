package com.example.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity

private const val SWEEP_LIGHT = Opacity.Light
private const val DIM_LOW = Opacity.Faint
private const val DIM_HIGH = Opacity.Light

/**
 * Something is on its way over a picture that stays in view, such as an image while its video starts: the
 * picture dims and brightens gently while a soft band of light passes across it, corner to corner. Laid over the
 * picture at its size and [shape]; it draws only light and shade, so the picture underneath stays recognisable.
 */
@Composable
fun LoadingSweep(modifier: Modifier = Modifier, shape: Shape = AppCorners.Misc.LoadingSkeleton) {
    val scrim = AppTheme.colors.scrim
    val onMedia = AppTheme.colors.onMedia
    val transition = rememberInfiniteTransition(label = "loadingSweep")
    // Read only while drawing, so the sweep redraws each frame without recomposing anything.
    val sweep = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Duration.Sweep, easing = Ease.Linear)),
        label = "loadingSweepBand",
    )
    val dim = transition.animateFloat(
        initialValue = DIM_LOW,
        targetValue = DIM_HIGH,
        animationSpec = infiniteRepeatable(
            tween(Duration.Sweep, easing = Ease.InOut),
            RepeatMode.Reverse,
        ),
        label = "loadingSweepDim",
    )
    Spacer(
        modifier
            .clip(shape)
            .drawBehind {
                drawRect(scrim, alpha = dim.value)
                // The band starts beyond the top left corner and leaves beyond the bottom right one.
                val span = size.width + size.height
                val at = -size.width + span * 2f * sweep.value
                drawRect(
                    Brush.linearGradient(
                        colors = listOf(Color.Transparent, onMedia.copy(alpha = SWEEP_LIGHT), Color.Transparent),
                        start = Offset(at, 0f),
                        end = Offset(at + size.width, size.height),
                    ),
                )
            },
    )
}
