package com.example.designsystem.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease

/** How wide the bright band is, as a share of the text's width. */
private const val BAND_SHARE = 0.6f

/**
 * Words with a soft band of light sweeping across them, over and over, to say something is under way, such as a sync
 * or an upload. The words are always readable in [color]; the band passes over them in [shine].
 */
@Composable
fun SweepText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    shine: Color = MaterialTheme.colorScheme.onSurface,
) {
    var width by remember { mutableIntStateOf(0) }
    val sweep by rememberInfiniteTransition(label = "sweepText").animateFloat(
        initialValue = -BAND_SHARE,
        targetValue = 1f + BAND_SHARE,
        animationSpec = infiniteRepeatable(
            tween(Duration.Sweep, easing = Ease.Linear),
            RepeatMode.Restart,
        ),
        label = "sweep",
    )
    val band = width * BAND_SHARE
    val centre = width * sweep
    Text(
        text = text,
        modifier = modifier.onSizeChanged { width = it.width },
        style = style.copy(
            brush = Brush.linearGradient(
                colors = listOf(color, shine, color),
                start = Offset(centre - band / 2f, 0f),
                end = Offset(centre + band / 2f, 0f),
            ),
        ),
        maxLines = 1,
    )
}
