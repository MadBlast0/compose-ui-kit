package com.example.designsystem.material

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Dp
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

/** Which edge a [ProgressiveBlur] grows towards. */
enum class BlurEdge { Top, Bottom }

// One blur of the page's own backdrop, faded by a mask from whole at the edge to
// nothing at the inner end. There is no overlay colour: the edges are blur only.
// A touch under full strength, so what passes under the edges stays faintly readable.
private val BlurRadius = Sizes.Blur.XL

// How far into the fade the blur has already dropped to a third: an ease-out, so it clears quickly past the solid part
// and its last trace never shows as an edge.
private const val FADE_MID = 0.45f
private const val FADE_MID_ALPHA = 0.35f

/**
 * Blur that is heaviest at [edge] and thins smoothly to nothing, so content melts into a bar instead of stopping at a
 * line.
 *
 * A progressive blur: the recorded [backdrop] is blurred once and drawn through a mask that is whole for
 * [solid] from [edge], such as over the status bar, then eases to clear at the inner end. There is no colour, only
 * blur. [strength] runs from 0 to 1 and is read only
 * while drawing, so a scroll-driven value never recomposes anything.
 */
@Composable
fun ProgressiveBlur(
    backdrop: Backdrop,
    edge: BlurEdge,
    modifier: Modifier = Modifier,
    strength: () -> Float = { 1f },
    /** How far from [edge] the blur stays whole before it starts to fade. */
    solid: Dp = Spacing.None,
) {
    val layer = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    Spacer(
        modifier
            .onGloballyPositioned { origin = it.positionOnScreen() }
            .drawBehind {
                val shown = strength().coerceIn(0f, 1f)
                if (shown <= 0f) return@drawBehind
                val (edgeY, innerY) = if (edge == BlurEdge.Bottom) size.height to 0f else 0f to size.height
                // Tells this to redraw whenever the content behind it is drawn again.
                backdrop.version
                val radius = BlurRadius.toPx()
                layer.renderEffect = BlurEffect(radius, radius)
                layer.alpha = shown
                // Worked out here: inside the recording, the page's density is not to be asked for.
                val whole = (solid.toPx() / size.height).coerceIn(0f, 1f)
                val mid = whole + (1f - whole) * FADE_MID
                layer.record {
                    translate(backdrop.origin.x - origin.x, backdrop.origin.y - origin.y) {
                        drawLayer(backdrop.layer)
                    }
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Black,
                            whole to Color.Black,
                            mid to Color.Black.copy(alpha = FADE_MID_ALPHA),
                            1f to Color.Transparent,
                            startY = edgeY,
                            endY = innerY,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
                drawLayer(layer)
            },
    )
}
