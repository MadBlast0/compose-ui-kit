package com.example.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.theme.Spacing

/**
 * A row that scrolls sideways under the screen's own edges: its viewport reaches past the page's side insets (a
 * camera cut-out, a curved edge, the side of a landscape phone) to the glass, while its first and last items still
 * start where the page's content does, by [contentPadding] plus those insets.
 */
@Composable
fun HorizontalScroller(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(horizontal = Spacing.MD),
    spacing: Dp = Spacing.SM,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: LazyListScope.() -> Unit,
) {
    LazyRow(
        modifier = modifier.edgeToEdgeHorizontally(),
        state = state,
        contentPadding = withSideInsets(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = verticalAlignment,
        content = content,
    )
}

/**
 * Widens this element past the side [insets] on both sides, keeping it placed as before, so a scrolling viewport
 * reaches the screen's physical edges. Pair it with [withSideInsets] on the content so nothing starts under them.
 */
@Composable
fun Modifier.edgeToEdgeHorizontally(insets: WindowInsets = WindowInsets.safeDrawing): Modifier {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val left = insets.getLeft(density, direction)
    val right = insets.getRight(density, direction)
    if (left == 0 && right == 0) return this
    val extra = (left.toLong() + right.toLong()).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    fun plus(value: Int) = if (value > Int.MAX_VALUE - extra) Int.MAX_VALUE else value + extra
    return layout { measurable, constraints ->
        val wider = constraints.copy(
            minWidth = plus(constraints.minWidth),
            maxWidth = if (constraints.hasBoundedWidth) plus(constraints.maxWidth) else Constraints.Infinity,
        )
        val placeable = measurable.measure(wider)
        val width = (placeable.width - extra).coerceIn(constraints.minWidth, constraints.maxWidth)
        // Insets are on the physical sides, so the shift is too, in either direction.
        layout(width, placeable.height) { placeable.place(-left, 0) }
    }
}

/** [padding] with the side [insets] added at each end, for content inside [edgeToEdgeHorizontally]. */
@Composable
fun withSideInsets(padding: PaddingValues, insets: WindowInsets = WindowInsets.safeDrawing): PaddingValues {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val left = with(density) { insets.getLeft(density, direction).toDp() }
    val right = with(density) { insets.getRight(density, direction).toDp() }
    val start = if (direction == LayoutDirection.Ltr) left else right
    val end = if (direction == LayoutDirection.Ltr) right else left
    return PaddingValues(
        start = padding.calculateStartPadding(direction) + start,
        top = padding.calculateTopPadding(),
        end = padding.calculateEndPadding(direction) + end,
        bottom = padding.calculateBottomPadding(),
    )
}
