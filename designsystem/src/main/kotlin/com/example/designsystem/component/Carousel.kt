package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp as lerpFloat
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.Stagger
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlinx.coroutines.delay
import kotlin.math.absoluteValue

private const val REVEAL_STAGGER_MILLIS = Stagger.Standard
private const val MAX_STAGGERED_ITEMS = 6
private val RevealRise = Spacing.SMPlus
private val DotSize = Sizes.Indicator.Dot
private val ActiveDotWidth = Sizes.Indicator.ActiveDotWidth
private val DotGap = Spacing.XSPlus
private const val SIDE_PAGE_SCALE = 0.9f
private const val SIDE_PAGE_ALPHA = Opacity.Muted

/**
 * A horizontal row that snaps to items, bleeds off the edges and staggers in the first time it appears. [trailing]
 * goes after the last item, such as a View all card.
 */
@Composable
fun <T> Shelf(
    items: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    sidePadding: Dp = Spacing.LG,
    trailing: (@Composable () -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    val state = rememberLazyListState()
    // Tapping the open tab again brings every row back to its start along with the page.
    OnTabReselect { state.animateScrollToItem(0) }
    val revealed = remember { mutableSetOf<Any>() }
    val rise = with(LocalDensity.current) { RevealRise.toPx() }
    LazyRow(
        state = state,
        modifier = modifier.fillMaxWidth(),
        flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start),
        contentPadding = PaddingValues(horizontal = sidePadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.MDPlus),
    ) {
        itemsIndexed(items, key = { _, item -> key(item) }) { index, item ->
            val itemKey = key(item)
            val reveal = remember { Animatable(if (itemKey in revealed) 1f else 0f) }
            LaunchedEffect(Unit) {
                if (itemKey !in revealed) {
                    revealed += itemKey
                    delay(index.coerceAtMost(MAX_STAGGERED_ITEMS) * REVEAL_STAGGER_MILLIS)
                    reveal.animateTo(1f, Motion.Reveal.spec())
                }
            }
            Box(
                Modifier.graphicsLayer {
                    alpha = reveal.value.coerceIn(0f, 1f)
                    translationY = (1f - reveal.value) * rise
                },
            ) {
                itemContent(item)
            }
        }
        trailing?.let { item(key = "trailing") { it() } }
    }
}

/** Paged slides. Neighbours shrink and dim with distance, and the indicator stretches as slides move. */
@Composable
fun Carousel(
    pageCount: Int,
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPagerState { pageCount },
    pageContent: @Composable (Int) -> Unit,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.MD),
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = Spacing.Huge),
            pageSpacing = Spacing.MD,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            Box(
                Modifier.graphicsLayer {
                    val distance = pagerState.getOffsetDistanceInPages(page).absoluteValue.coerceIn(0f, 1f)
                    val scale = lerpFloat(1f, SIDE_PAGE_SCALE, distance)
                    scaleX = scale
                    scaleY = scale
                    alpha = lerpFloat(1f, SIDE_PAGE_ALPHA, distance)
                },
            ) {
                pageContent(page)
            }
        }
        CarouselIndicator(pageCount, pagerState)
    }
}

@Composable
private fun CarouselIndicator(pageCount: Int, pagerState: PagerState) {
    val colors = MaterialTheme.colorScheme
    val totalWidth = ActiveDotWidth + (DotSize + DotGap) * (pageCount - 1).coerceAtLeast(0)
    Spacer(
        Modifier
            .size(totalWidth, DotSize)
            .drawBehind {
                val current = pagerState.currentPage + pagerState.currentPageOffsetFraction
                val dot = DotSize.toPx()
                val active = ActiveDotWidth.toPx()
                var x = 0f
                for (index in 0 until pageCount) {
                    val nearness = 1f - (current - index).absoluteValue.coerceIn(0f, 1f)
                    val width = lerpFloat(dot, active, nearness)
                    drawRoundRect(
                        lerp(colors.outline, colors.primary, nearness),
                        topLeft = Offset(x, 0f),
                        size = Size(width, dot),
                        cornerRadius = CornerRadius(dot / 2f),
                    )
                    x += width + DotGap.toPx()
                }
            },
    )
}
