package com.example.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.theme.ContinuousCornerShape
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

/**
 * A message bubble's outline: a rounded body and, with [tail], a small curl at the bottom corner on the sender's
 * side, the end side when [outgoing]. The curl hangs below the body, inside the shape's bounds, so it adds no width.
 * The body's corners ease out of its edges and round off to a pill when the bubble is a single line.
 */
@Immutable
class MessageBubbleShape(
    private val outgoing: Boolean,
    private val tail: Boolean = true,
    private val cornerRadius: Dp = Sizes.Control.LG / 2,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        if (size.width <= 0f || size.height <= 0f) return Outline.Generic(Path())
        val fits = size.height / if (tail) TAILED_HEIGHT else 2f
        val radius = minOf(with(density) { cornerRadius.toPx() }, size.width / 2f, fits)
        val curl = if (tail) radius * TAIL_DEPTH else 0f
        val body = Size(size.width, size.height - curl)
        val bodyPath = Path().apply {
            when (val outline = ContinuousCornerShape(cornerRadius).createOutline(body, layoutDirection, density)) {
                is Outline.Generic -> addPath(outline.path)
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Rectangle -> addRect(outline.rect)
            }
        }
        if (!tail) return Outline.Generic(bodyPath)
        // The curl on the right, mirrored for a left one: it leaves the body's bottom edge, sweeps down to a point at
        // the bounds' corner, and comes back up into the body's side.
        val right = outgoing == (layoutDirection == LayoutDirection.Ltr)
        fun x(value: Float) = if (right) value else size.width - value
        val w = size.width
        val bottom = body.height
        val curlPath = Path().apply {
            moveTo(x(w - radius * TAIL_START), bottom - radius * TAIL_LIFT)
            cubicTo(
                x(w - radius * TAIL_SWEEP), bottom + curl * TAIL_BELLY,
                x(w - radius * TAIL_TIP_IN), size.height,
                x(w), size.height,
            )
            cubicTo(
                x(w - radius * TAIL_RETURN), bottom + curl * TAIL_HOOK,
                x(w), bottom - radius * TAIL_SIDE,
                x(w), bottom - radius,
            )
            close()
        }
        return Outline.Generic(Path.combine(PathOperation.Union, bodyPath, curlPath))
    }

    private companion object {
        /** A tailed bubble's height, in radii, below which its radius shrinks to fit. */
        const val TAILED_HEIGHT = 2.34f

        // The curl, in radii from the body's bottom corner.
        const val TAIL_DEPTH = 0.34f
        const val TAIL_START = 1.1f
        const val TAIL_LIFT = 0.1f
        const val TAIL_SWEEP = 0.45f
        const val TAIL_BELLY = 0.6f
        const val TAIL_TIP_IN = 0.15f
        const val TAIL_RETURN = 0.05f
        const val TAIL_HOOK = 0.2f
        const val TAIL_SIDE = 0.4f
    }
}

/**
 * A message in a conversation: [content] in a bubble with a tail on the sender's side. Sent messages ([outgoing])
 * are in the primary colour on the end side; received ones in a quiet surface colour. [tail] is usually shown only on
 * the last message of a run from one sender.
 */
@Composable
fun MessageBubble(
    outgoing: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    tail: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(
        start = Spacing.MD,
        end = Spacing.MD,
        top = Spacing.SMPlus,
        bottom = Spacing.SMPlus + if (tail) Sizes.Control.LG / 2 * BOTTOM_ROOM else Spacing.None,
    ),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val fill = when {
        color != Color.Unspecified -> color
        outgoing -> colors.primary
        else -> colors.surfaceVariant
    }
    val ink = when {
        contentColor != Color.Unspecified -> contentColor
        outgoing -> colors.onPrimary
        else -> colors.onSurface
    }
    val shape = MessageBubbleShape(outgoing, tail)
    CompositionLocalProvider(
        LocalContentColor provides ink,
        LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(color = ink),
    ) {
        Column(
            modifier
                .defaultMinSize(minWidth = Sizes.Control.LG, minHeight = Sizes.Control.LG)
                .drawWithCache {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val clip = when (outline) {
                        is Outline.Generic -> outline.path
                        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
                        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
                    }
                    onDrawWithContent {
                        drawOutline(outline, fill)
                        clipPath(clip) { this@onDrawWithContent.drawContent() }
                    }
                }
                .padding(contentPadding),
            content = content,
        )
    }
}

/** How much of the curl, in radii, the bubble's content keeps clear of. */
private const val BOTTOM_ROOM = 0.34f

