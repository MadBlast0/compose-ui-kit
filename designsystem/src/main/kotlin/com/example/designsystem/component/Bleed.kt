package com.example.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainWidth
import com.example.designsystem.theme.Sizes

private val MinTouchSize = Sizes.TouchTarget.Comfortable
private val DefaultGlyphSize = Sizes.Icon.XL

/**
 * How far an icon button's glyph sits in from the edge of its touch area: the least touch size less the glyph's.
 * A row of icon buttons widened by this on each side ([glyphBleed]) puts its outer glyphs in line with words and
 * bars above and below, while keeping each button's full touch area.
 */
val GlyphInset: Dp = (MinTouchSize - DefaultGlyphSize) / 2

/** Widens a row of icon buttons so its outer glyphs, not their touch areas, line up with the content edges. */
fun Modifier.glyphBleed(): Modifier = bleed(GlyphInset)

/**
 * Widens the element by [horizontal] on each side, past its parent's padding, so a sideways row inside a padded list
 * still scrolls from edge to edge. Give the row the same amount of content padding to keep its first item in line.
 */
fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val extra = horizontal.roundToPx() * 2
    val wider = if (constraints.hasBoundedWidth) {
        constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra)
    } else {
        constraints
    }
    val placeable = measurable.measure(wider)
    layout(constraints.constrainWidth(placeable.width - extra).coerceAtLeast(0), placeable.height) {
        placeable.place(-horizontal.roundToPx(), 0)
    }
}
