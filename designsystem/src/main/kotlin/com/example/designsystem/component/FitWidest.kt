package com.example.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * Shows [content] at one size chosen from its widest state, so nothing in it ever has to hide to make room.
 *
 * [widest] is the same content in its widest state, measured but never drawn. When that does not fit the space, the
 * content is scaled down by just enough for it to fit, and keeps that size whatever state it is in, so choosing
 * something never makes the rest jump or shrink.
 */
@Composable
fun FitWidest(widest: @Composable () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity)
        val widestWidth = subcompose(Slot.Widest, widest).maxOfOrNull { it.measure(loose).width } ?: 0
        val scale = if (constraints.hasBoundedWidth && widestWidth > constraints.maxWidth) {
            constraints.maxWidth.toFloat() / widestWidth
        } else {
            1f
        }
        val placeables = subcompose(Slot.Content, content).map { it.measure(loose) }
        val width = ((placeables.maxOfOrNull { it.width } ?: 0) * scale).roundToInt()
        val naturalHeight = placeables.maxOfOrNull { it.height } ?: 0
        val height = (naturalHeight * scale).roundToInt()
        layout(
            width.coerceIn(constraints.minWidth, constraints.maxWidth),
            height.coerceIn(constraints.minHeight, constraints.maxHeight),
        ) {
            placeables.forEach {
                it.placeWithLayer(0, 0) {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0f)
                }
            }
        }
    }
}

private enum class Slot { Widest, Content }
