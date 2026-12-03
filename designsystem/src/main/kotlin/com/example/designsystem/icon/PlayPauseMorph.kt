package com.example.designsystem.icon

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Sizes

private const val VIEWPORT = 24f
private const val STROKE_WIDTH = 1.5f
private const val COORDINATES_PER_QUAD = 8

// Play is split down the middle into two quads, so each half can straighten into one pause bar.
private val PlayShape = floatArrayOf(
    7f, 4.5f, 12f, 7.42f, 12f, 16.58f, 7f, 19.5f,
    12f, 7.42f, 19.5f, 11.8f, 19.5f, 12.2f, 12f, 16.58f,
)
private val PauseShape = floatArrayOf(
    6.5f, 5f, 10f, 5f, 10f, 19f, 6.5f, 19f,
    14f, 5f, 17.5f, 5f, 17.5f, 19f, 14f, 19f,
)

/** Reshapes play into pause, so a quick toggle reverses from wherever the shape is. */
@Composable
fun PlayPauseMorph(
    playing: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.Icon.XL,
    tint: Color = LocalContentColor.current,
) {
    val progress by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = Motion.ShapeMorph.spec(),
        label = "playPauseMorph",
    )
    val path = remember { Path() }
    val opaqueTint = tint.copy(alpha = 1f)
    Spacer(
        modifier = modifier
            .size(size)
            .alpha(tint.alpha)
            .semantics { contentDescription?.let { this.contentDescription = it } }
            .drawBehind {
                val unit = this.size.minDimension / VIEWPORT
                path.rewind()
                path.addMorphedQuads(progress, unit)
                drawPath(path, opaqueTint)
                drawPath(
                    path = path,
                    color = opaqueTint,
                    style = Stroke(
                        width = STROKE_WIDTH * unit,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            },
    )
}

private fun Path.addMorphedQuads(progress: Float, unit: Float) {
    fun coordinate(index: Int) = (PlayShape[index] + (PauseShape[index] - PlayShape[index]) * progress) * unit

    for (start in PlayShape.indices step COORDINATES_PER_QUAD) {
        moveTo(coordinate(start), coordinate(start + 1))
        for (corner in 1 until 4) {
            lineTo(coordinate(start + corner * 2), coordinate(start + corner * 2 + 1))
        }
        close()
    }
}
