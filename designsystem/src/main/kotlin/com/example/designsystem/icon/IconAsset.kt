package com.example.designsystem.icon

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val VIEWPORT = 24f
private const val STROKE_WIDTH = 1.5f
private const val BOLD_STROKE_WIDTH = 2.1f

/** One icon. Each style is built once, on first use, and shared by every screen that shows it. */
@Immutable
class IconAsset internal constructor(private val name: String, private vararg val paths: String) {
    val outline: ImageVector by lazy { build(filled = false) }
    val filled: ImageVector by lazy { build(filled = true) }
    val bold: ImageVector by lazy { build(filled = false, strokeWidth = BOLD_STROKE_WIDTH, suffix = ".bold") }

    private fun build(filled: Boolean, strokeWidth: Float = STROKE_WIDTH, suffix: String = ""): ImageVector {
        val builder = ImageVector.Builder(
            name = (if (filled) "$name.filled" else name) + suffix,
            defaultWidth = VIEWPORT.dp,
            defaultHeight = VIEWPORT.dp,
            viewportWidth = VIEWPORT,
            viewportHeight = VIEWPORT,
        )
        paths.forEach { data ->
            builder.addPath(
                pathData = addPathNodes(data),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }
}
