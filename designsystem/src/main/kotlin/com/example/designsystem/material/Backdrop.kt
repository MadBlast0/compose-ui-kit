package com.example.designsystem.material

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.IntSize

/**
 * The content that surfaces in a [Material] float over, recorded for them to sample.
 *
 * Compose has no backdrop blur, so the content is drawn into a layer as well as onto the screen, and each surface
 * reads that layer from its own position. A surface must never sit inside the content it samples: put
 * [backdropSource] on the page, and the bars, buttons and sheets beside it, not in it.
 */
@Stable
class Backdrop internal constructor(internal val layer: GraphicsLayer) {
    /** Raised each time the content is drawn again, so surfaces redraw with it. */
    internal var version by mutableIntStateOf(0)

    /** Where the content sits on the screen, so surfaces in other windows, such as menus and sheets, line up with it. */
    internal var origin by mutableStateOf(Offset.Zero)

    /** How big the recorded content is. */
    internal var size by mutableStateOf(IntSize.Zero)

    /**
     * Whether [bounds], on the screen, lie wholly over the recording. A surface over anything else would read past the
     * recording's edge and smear its last pixels into streaks.
     */
    fun covers(bounds: Rect): Boolean {
        if (size == IntSize.Zero) return false
        val recorded = Rect(origin, Size(size.width.toFloat(), size.height.toFloat()))
        return bounds.left >= recorded.left - EDGE_SLACK_PX && bounds.top >= recorded.top - EDGE_SLACK_PX &&
            bounds.right <= recorded.right + EDGE_SLACK_PX && bounds.bottom <= recorded.bottom + EDGE_SLACK_PX
    }

    private companion object {
        /** Rounding between windows can put an edge a pixel or two out. */
        const val EDGE_SLACK_PX = 2f
    }
}

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** The backdrop surfaces here sample. Null where nothing may be sampled, and the material then shows its colour only. */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/**
 * The whole screen's recording. Surfaces that open in a window of their own, such as sheets, dialogs and menus,
 * sample it wherever they are opened from, since they are never drawn into it.
 */
val LocalWindowBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Put this on the content surfaces float over. */
fun Modifier.backdropSource(backdrop: Backdrop): Modifier = this
    .onGloballyPositioned {
        backdrop.origin = it.positionOnScreen()
        backdrop.size = it.size
    }
    .drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
        // Tells the surfaces to redraw. Not read here, so it cannot make this draw itself again.
        Snapshot.withoutReadObservation { backdrop.version += 1 }
    }

/**
 * A screen whose surfaces can be drawn in a [Material]: [content] is recorded as [LocalBackdrop] and
 * [LocalWindowBackdrop], and [overlay] (bars, buttons and anything else that floats) is drawn over it, sampling it.
 * Give [modifier] the screen's size, usually `Modifier.fillMaxSize()`.
 */
@Composable
fun BackdropScope(
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = rememberBackdrop()
    // The content keeps whatever lies behind it, since sampling its own recording would draw it into itself. A
    // BackdropScope inside the content gives its own floating parts the content as their backdrop.
    val behind = LocalBackdrop.current
    CompositionLocalProvider(LocalWindowBackdrop provides (LocalWindowBackdrop.current ?: backdrop)) {
        Box(modifier) {
            Box(Modifier.matchParentSize().backdropSource(backdrop)) {
                CompositionLocalProvider(LocalBackdrop provides behind) { content() }
            }
            CompositionLocalProvider(LocalBackdrop provides backdrop) { overlay() }
        }
    }
}
