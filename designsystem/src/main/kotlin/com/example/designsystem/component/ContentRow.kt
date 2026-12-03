package com.example.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import com.example.designsystem.theme.Spacing
import kotlin.math.max
import kotlin.math.roundToInt

/** Which end of a row an icon sits at. Start and End follow the layout direction. */
enum class IconPosition { Start, End }

/** How a row's side item sits against its words. */
enum class SideAlignment {
    /** Centred on the words' first line: for icons, ticks and chevrons that belong to the title. */
    FirstLine,

    /** Centred on the whole row: for controls that belong to the row, such as a switch beside a label and its note. */
    Center,
}

/**
 * The layout every icon-and-words component shares: an optional [leading] item, the [text], and an optional
 * [trailing] item, [spacing] apart. Put an icon in either slot and the row holds its shape: nothing about the layout
 * depends on which end it is at.
 *
 * Side items sit by [leadingAlignment] and [trailingAlignment]. By default they are centred on the whole block of
 * words, as platform list rows centre their icons against title and subtitle together. On the first line they are
 * centred on the words' first line, set in [firstLine]'s style, so an icon lines up with a title whether the words
 * run to one line or several; an item taller than that line moves the words down instead, so both stay centred on each other.
 *
 * With [fill] the words take all the width between the side items and the row fills its width, for list rows; without
 * it the row is as wide as its content, for buttons and chips. A row given more height than it needs, such as a button
 * of fixed height, centres its content in it. Words always start at their column's leading edge.
 */
@Composable
fun ContentRow(
    firstLine: TextStyle,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    spacing: Dp = Spacing.MD,
    fill: Boolean = true,
    leadingAlignment: SideAlignment = SideAlignment.Center,
    trailingAlignment: SideAlignment = SideAlignment.Center,
    text: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            if (leading != null) Box(Modifier.layoutId(RowSlot.Leading)) { leading() }
            Box(Modifier.layoutId(RowSlot.Text)) { text() }
            if (trailing != null) Box(Modifier.layoutId(RowSlot.Trailing)) { trailing() }
        },
    ) { measurables, constraints ->
        val gap = spacing.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val bounded = constraints.hasBoundedWidth
        // In a list row, neither side may take more than half the width, so the words always keep room and never
        // run under a long value or a wide control.
        val sideLimit = if (fill && bounded) loose.copy(maxWidth = constraints.maxWidth / 2) else loose
        val start = measurables.firstOrNull { it.layoutId == RowSlot.Leading }?.measure(sideLimit)
        val end = measurables.firstOrNull { it.layoutId == RowSlot.Trailing }?.measure(sideLimit)
        val sides = (start?.width?.plus(gap) ?: 0) + (end?.width?.plus(gap) ?: 0)
        val textWidth = if (bounded) (constraints.maxWidth - sides).coerceAtLeast(0) else Constraints.Infinity
        val words = measurables.first { it.layoutId == RowSlot.Text }
            .measure(loose.copy(minWidth = if (fill && bounded) textWidth else 0, maxWidth = textWidth))
        val line = firstLineHeightPx(firstLine).takeIf { it > 0f } ?: words.height.toFloat()
        // Only first-line items push the words down; row-centred ones are placed once the row's height is known.
        val firstLineSides = listOfNotNull(
            start?.takeIf { leadingAlignment == SideAlignment.FirstLine },
            end?.takeIf { trailingAlignment == SideAlignment.FirstLine },
        )
        val tallest = firstLineSides.maxOfOrNull { it.height } ?: 0
        val textTop = max(0f, tallest / 2f - line / 2f)
        val centre = textTop + line / 2f
        fun firstLineTop(height: Int) = (centre - height / 2f).roundToInt().coerceAtLeast(0)
        val content = maxOf(
            (textTop + words.height).roundToInt(),
            firstLineSides.maxOfOrNull { firstLineTop(it.height) + it.height } ?: 0,
            start?.height ?: 0,
            end?.height ?: 0,
        )
        val height = content.coerceIn(constraints.minHeight, constraints.maxHeight)
        // Extra height given to the row centres the whole content in it.
        val shift = ((height - content) / 2).coerceAtLeast(0)
        val natural = sides + words.width
        val width = if (fill && bounded) constraints.maxWidth else natural.coerceIn(constraints.minWidth, constraints.maxWidth)
        fun topOf(height: Int, alignment: SideAlignment) = when (alignment) {
            SideAlignment.FirstLine -> firstLineTop(height) + shift
            SideAlignment.Center -> ((content - height) / 2).coerceAtLeast(0) + shift
        }
        layout(width, height) {
            // A row wider than its content, such as a stretched button, keeps the content together in the middle.
            var x = if (fill) 0 else ((width - natural) / 2).coerceAtLeast(0)
            start?.let {
                it.placeRelative(x, topOf(it.height, leadingAlignment))
                x += it.width + gap
            }
            words.placeRelative(x, textTop.roundToInt() + shift)
            x += words.width + gap
            end?.let { it.placeRelative(if (fill) width - it.width else x, topOf(it.height, trailingAlignment)) }
        }
    }
}

private enum class RowSlot { Leading, Text, Trailing }

/** The height of one line of [style] in pixels: its line height in sp or in ems of its font size, or 0 if unset. */
private fun Density.firstLineHeightPx(style: TextStyle): Float {
    val font = style.fontSize
    val line = style.lineHeight
    return when {
        line.isSp -> line.toPx()
        line.isEm && font.isSp -> font.toPx() * line.value
        font.isSp -> font.toPx() * DEFAULT_LINE_HEIGHT
        else -> 0f
    }
}

/** A line's height in ems where a style gives no line height of its own. */
private const val DEFAULT_LINE_HEIGHT = 1.2f
