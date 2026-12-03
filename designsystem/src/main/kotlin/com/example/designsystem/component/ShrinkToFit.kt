package com.example.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * Lays the content out at its natural width and, when that is wider than the room it has, scales the whole of it down
 * to fit instead of cutting it off. Text, padding and touch areas shrink together, so a row of chips that grows stays
 * on one line and fully visible. It never scales up.
 */
fun Modifier.shrinkToFit(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val scale = if (constraints.hasBoundedWidth && placeable.width > constraints.maxWidth) {
        constraints.maxWidth.toFloat() / placeable.width
    } else {
        1f
    }
    val scaledHeight = (placeable.height * scale).roundToInt()
    val width = (placeable.width * scale).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth)
    val height = scaledHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(width, height) {
        placeable.placeWithLayer(0, (height - scaledHeight) / 2) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}
