package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.BlurEdge
import com.example.designsystem.material.ProgressiveBlur
import com.example.designsystem.material.backdropSource
import com.example.designsystem.material.rememberBackdrop
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

private val ActionShape = AppCorners.Lists.ListItem
private const val GRABBER_ALPHA = Opacity.Half
private const val MAX_HEIGHT_FRACTION = 0.8f
private const val TALL_HEIGHT_FRACTION = 0.94f
private const val ACCENT_ALPHA = Opacity.Quiet

/** How far from a sheet's edge its scrolling content melts into blur. */
private val EdgeBlur = Sizes.Blur.Huge

/** Where in that reach, and how strongly, [ProgressiveBlur] has eased off, so the fade of the words mirrors it. */
private const val EDGE_MID = 0.45f
private const val EDGE_MID_BLUR = 0.35f

/** Lets sheet content close the sheet with its slide-out animation. */
@Stable
class BottomSheetScope internal constructor(private val close: () -> Unit) {
    fun dismiss() = close()
}

/**
 * Drags follow the finger, pull up with resistance, and a release uses its velocity to settle or dismiss.
 * A sheet that announces something, such as an update, passes an [accent] that washes down from its top.
 * Content taller than the sheet scrolls; a scrolling list inside the sheet hands over to the sheet once it reaches
 * its top.
 */
@Composable
fun BottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    accent: Color? = null,
    scrollable: Boolean = true,
    /** Takes the sheet's full height whatever its content, for a sheet that lays itself out in the room it has. */
    tall: Boolean = false,
    content: @Composable BottomSheetScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalPanel(
        visible = visible,
        onDismiss = onDismiss,
        edge = PanelEdge.Bottom,
        alignment = Alignment.BottomCenter,
        shape = AppCorners.Sheets.BottomSheet,
        panelModifier = { _, maxHeight ->
            Modifier
                .widthIn(max = Sizes.Layout.SheetMaxWidth)
                .fillMaxWidth()
                .then(
                    if (tall) {
                        Modifier.height(maxHeight * TALL_HEIGHT_FRACTION)
                    } else {
                        Modifier.heightIn(max = maxHeight * MAX_HEIGHT_FRACTION)
                    },
                )
        },
    ) { close ->
        Column(
            Modifier
                .then(
                    if (accent == null) {
                        Modifier
                    } else {
                        Modifier.background(
                            Brush.verticalGradient(listOf(accent.copy(alpha = ACCENT_ALPHA), Color.Transparent)),
                        )
                    },
                )
                // Above the keyboard too, so a field in a sheet stays in sight while typing.
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(start = Spacing.MD, end = Spacing.MD, top = Spacing.SM, bottom = Spacing.LG),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = Spacing.SMPlus)
                    .size(Sizes.Indicator.GrabberWidth, Sizes.Indicator.GrabberHeight)
                    .background(colors.onSurfaceVariant.copy(alpha = GRABBER_ALPHA), AppCorners.Misc.Grabber),
            )
            // Content taller than the sheet's cap scrolls, so the last rows are never cut off, and where it runs on
            // past an edge it melts into blur there rather than stopping at a line. A sheet holding its own lazy list
            // passes scrollable = false, since a lazy list cannot sit inside another scroll.
            if (scrollable) {
                ScrollingContent(Modifier.weight(1f, fill = false)) { BottomSheetScope(close).content() }
            } else {
                Column(Modifier.weight(1f, fill = tall)) { BottomSheetScope(close).content() }
            }
        }
    }
}

/**
 * Scrolling content whose edges blur where more of it runs on, as a page's top does under the status bar: the same
 * [ProgressiveBlur] of the content's own recording, heaviest at the edge. The content itself fades out at the same rate
 * there, since a sheet has no solid page behind its words for the blur to image. An edge with nothing past it is sharp.
 */
@Composable
private fun ScrollingContent(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    val recording = rememberBackdrop()
    val reach = with(LocalDensity.current) { EdgeBlur.toPx() }
    val above = { (scroll.value / reach).coerceIn(0f, 1f) }
    val below = { ((scroll.maxValue - scroll.value) / reach).coerceIn(0f, 1f) }
    Box(modifier) {
        Column(
            Modifier
                .fadeAtEdges(above, below)
                .backdropSource(recording)
                .verticalScroll(scroll),
            content = content,
        )
        // Sized to the content, never adding to it.
        Box(Modifier.matchParentSize()) {
            ProgressiveBlur(
                recording,
                BlurEdge.Top,
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(EdgeBlur),
                strength = above,
            )
            ProgressiveBlur(
                recording,
                BlurEdge.Bottom,
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(EdgeBlur),
                strength = below,
            )
        }
    }
}

/**
 * Fades the content out toward an edge by [above] and [below] (0 to 1), as the blur over it fades in, so at the edge
 * only the blur is left.
 */
private fun Modifier.fadeAtEdges(above: () -> Float, below: () -> Float): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val reach = EdgeBlur.toPx().coerceAtMost(size.height / 2)
        fun fade(strength: Float, fromY: Float, toY: Float) {
            if (strength <= 0f) return
            // The opposite of the blur's own curve: gone at the edge, mostly back by the middle, whole at the end.
            fun kept(alpha: Float) = Color.Black.copy(alpha = 1f - strength * (1f - alpha))
            drawRect(
                Brush.verticalGradient(
                    0f to kept(0f),
                    EDGE_MID to kept(1f - EDGE_MID_BLUR),
                    1f to kept(1f),
                    startY = fromY,
                    endY = toY,
                ),
                topLeft = Offset(0f, minOf(fromY, toY)),
                size = Size(size.width, reach),
                blendMode = BlendMode.DstIn,
            )
        }
        fade(above(), 0f, reach)
        fade(below(), size.height, size.height - reach)
    }

/**
 * A sheet row that runs [onClick] and closes the sheet: an icon and a label, with room to tap. With [opensPage] it
 * opens a page of the same sheet instead (see [SheetPages]): the sheet stays open and a chevron shows the way on.
 * The icon sits at [iconPosition], either end; the row keeps its shape whichever it is.
 */
@Composable
fun BottomSheetScope.BottomSheetAction(
    icon: IconAsset,
    text: String,
    onClick: () -> Unit,
    filled: Boolean = false,
    /** A second, quieter line under [text]. */
    detail: String? = null,
    enabled: Boolean = true,
    opensPage: Boolean = false,
    iconPosition: IconPosition = IconPosition.Start,
) {
    BottomSheetAction(
        leading = { Icon(icon, contentDescription = null, filled = filled, size = Sizes.Icon.LG) },
        text = text,
        onClick = onClick,
        detail = detail,
        enabled = enabled,
        opensPage = opensPage,
        iconPosition = iconPosition,
    )
}

/** A sheet row whose icon is drawn by [leading], for one that changes with what it stands for, such as a download's. */
@Composable
fun BottomSheetScope.BottomSheetAction(
    leading: @Composable () -> Unit,
    text: String,
    onClick: () -> Unit,
    /** A second, quieter line under [text]. */
    detail: String? = null,
    enabled: Boolean = true,
    opensPage: Boolean = false,
    iconPosition: IconPosition = IconPosition.Start,
) {
    val colors = MaterialTheme.colorScheme
    val titleStyle = MaterialTheme.typography.bodyLarge
    val mark: @Composable () -> Unit = {
        Box(Modifier.size(Sizes.Icon.LG), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = leading)
        }
    }
    val chevron: @Composable () -> Unit = {
        Icon(Icons.Chevron, contentDescription = null, size = Sizes.Icon.Default, tint = colors.onSurfaceVariant)
    }
    val atEnd = iconPosition == IconPosition.End
    ContentRow(
        firstLine = titleStyle,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ActionHeight)
            .highlightOnPress(ActionShape, {
                if (enabled) {
                    onClick()
                    if (!opensPage) dismiss()
                }
            })
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED_ACTION_ALPHA }
            .padding(horizontal = Spacing.MD, vertical = Spacing.SMPlus),
        leading = if (atEnd) null else mark,
        trailing = when {
            atEnd && opensPage -> {
                { Row(horizontalArrangement = Arrangement.spacedBy(Spacing.SM)) { mark(); chevron() } }
            }
            atEnd -> mark
            opensPage -> chevron
            else -> null
        },
        spacing = Spacing.LGPlus,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(text, style = titleStyle, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 2)
            }
        }
    }
}

/**
 * What a sheet is about, above its rows: [artwork] (or its [poster]) beside [title] and a quieter [subtitle], as an item's
 * options name the item they act on. Its image lines up with the rows' icons.
 */
@Composable
fun BottomSheetScope.BottomSheetHeader(
    artwork: Any?,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    poster: ArtworkPoster? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().padding(start = Spacing.MD, end = Spacing.MD, top = Spacing.XS, bottom = Spacing.MD),
        horizontalArrangement = Arrangement.spacedBy(Spacing.MD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artwork, contentDescription = null, modifier = Modifier.size(HeaderArtwork), poster = poster)
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = TextWeight.Semibold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A sheet's heading, above its rows. */
@Composable
fun BottomSheetScope.BottomSheetTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = TextWeight.Semibold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = Spacing.MD, end = Spacing.MD, top = Spacing.XS, bottom = Spacing.SM),
    )
}

/** A sheet row for picking one of several options. The current one is filled softly and carries a tick. */
@Composable
fun BottomSheetScope.BottomSheetChoice(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ActionHeight)
            .clip(ActionShape)
            .background(if (selected) colors.onSurface.copy(alpha = SELECTED_ALPHA) else Color.Transparent)
            .highlightOnPress(ActionShape, {
                onClick()
                dismiss()
            })
            .padding(horizontal = Spacing.MD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
            fontWeight = if (selected) TextWeight.Semibold else TextWeight.Regular,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(Icons.Tick, contentDescription = null, size = Sizes.Icon.Default, tint = colors.onSurface)
    }
}

private val ActionHeight = Sizes.Control.XXL
private val HeaderArtwork = Sizes.Thumbnail.SM
private const val SELECTED_ALPHA = Opacity.Subtle

private const val DISABLED_ACTION_ALPHA = Opacity.Disabled
