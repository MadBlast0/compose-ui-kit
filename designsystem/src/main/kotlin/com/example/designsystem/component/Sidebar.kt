package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.rememberBackdropTone
import com.example.designsystem.material.TonedInk
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.LocalSheetMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.SidebarMotion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.ContinuousCornerShape
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlin.math.roundToInt

/**
 * A full-height column of navigation along a page's start edge, in [material] (the sheets' by default). Fill it with
 * [SidebarSectionHeader] and [SidebarRow]. With [surface] false it draws no glass of its own, for a sidebar inside a
 * [NavigationMorph].
 */
@Composable
fun Sidebar(
    modifier: Modifier = Modifier,
    material: Material = LocalSheetMaterial.current,
    surface: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    Box(modifier.fillMaxSize()) {
        if (surface) {
            val fill = shown.fill(colors.surfaceContainerHigh, Opacity.Medium)
            Box(Modifier.matchParentSize().material(RectangleShape, fill, shown))
        }
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
                )
                .padding(horizontal = Spacing.SM),
            content = content,
        )
    }
}

/** A place in a [Sidebar]: its icon, its name and an optional [detail], on a soft capsule when [selected]. */
@Composable
fun SidebarRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: IconAsset? = null,
    selected: Boolean = false,
    detail: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.Control.LG)
            .background(
                if (selected) colors.onSurface.copy(alpha = Opacity.Soft) else Color.Transparent,
                AppCorners.Circle,
            )
            .selectable(selected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick)
            .padding(start = Spacing.SMPlus, end = Spacing.MD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(IconColumn), contentAlignment = Alignment.Center) {
            icon?.let { Icon(it, contentDescription = null, size = Sizes.Icon.Default, tint = colors.primary) }
        }
        Spacer(Modifier.width(Spacing.XS))
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = Spacing.SMPlus),
        )
        detail?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = Spacing.SM),
            )
        }
    }
}

/** A section's name in a [Sidebar]. Given [onExpandedChange], tapping it folds the section away and back. */
@Composable
fun SidebarSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    onExpandedChange: ((Boolean) -> Unit)? = null,
    detail: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = HeaderHeight)
            .then(
                if (onExpandedChange != null) {
                    Modifier.clickable(interactionSource = null, indication = null) { onExpandedChange(!expanded) }
                } else {
                    Modifier
                },
            )
            .padding(start = Spacing.MD, end = Spacing.MD, top = Spacing.MD),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        detail?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant) }
        if (onExpandedChange != null) {
            Icon(
                Icons.Chevron,
                contentDescription = null,
                size = Sizes.Icon.SM,
                tint = colors.onSurface,
                modifier = Modifier
                    .padding(start = Spacing.MD)
                    .graphicsLayer { rotationZ = if (expanded) QUARTER_TURN else 0f },
            )
        }
    }
}

/**
 * A bar of [tabs] that turns into a [sidebar] and back as one piece of glass (see [SidebarMotion]): the glass moves
 * and reshapes between where each rests, the tabs' glass turning into the sidebar's, and each one's content fades and
 * blurs out as the other's comes in.
 *
 * [tabs] rests at [tabsAlignment] and [sidebar] along the start edge, [sidebarWidth] wide. Neither draws glass of its
 * own: pass `surface = false` to [DockBar] and [Sidebar]. Whichever is hidden takes no touches.
 */
@Composable
fun NavigationMorph(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    tabsAlignment: Alignment = Alignment.BottomCenter,
    sidebarWidth: Dp = Sizes.Layout.DrawerMaxWidth,
    /** The tabs' corners, so the glass matches a dock drawn on its own: the dock's by default. */
    tabsCorner: Dp = Radii.Tier.Dock,
    tabs: @Composable () -> Unit,
    sidebar: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val motion = remember { SidebarMotion(expanded) }
    motion.tabsCornerRadius = with(density) { tabsCorner.toPx() }
    var tabsBounds by remember { mutableStateOf(Rect.Zero) }
    var sidebarBounds by remember { mutableStateOf(Rect.Zero) }
    LaunchedEffect(tabsBounds, sidebarBounds) { motion.updateGeometry(tabsBounds, sidebarBounds, density.density) }
    LaunchedEffect(expanded) {
        motion.retarget(expanded)
        var previous = withFrameNanos { it }
        while (motion.running) {
            val now = withFrameNanos { it }
            motion.advance((now - previous) / NANOS_PER_SECOND)
            previous = now
        }
    }
    val tabsMaterial = LocalMaterial.current
    val sidebarMaterial = LocalSheetMaterial.current
    // What shows through the shared glass picks the ink for both the tabs and the sidebar, as a dock's own glass does.
    val tone = rememberBackdropTone()
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize()) {
        // The one piece of glass both share, wherever the motion has it.
        val p = motion.materialProgress
        val glass = Material(
            frost = tabsMaterial.frost + (sidebarMaterial.frost - tabsMaterial.frost) * p,
            refraction = tabsMaterial.refraction + (sidebarMaterial.refraction - tabsMaterial.refraction) * p,
            dispersion = tabsMaterial.dispersion + (sidebarMaterial.dispersion - tabsMaterial.dispersion) * p,
        ).over()
        // The tabs' light wash firms up into the sidebar's as the glass changes over.
        val wash = Opacity.Light + (Opacity.Medium - Opacity.Light) * p
        val fill = colors.surfaceVariant.copy(alpha = colors.surfaceVariant.alpha * wash)
        val radius = with(density) { motion.cornerRadius.toDp() }
        Box(
            Modifier
                .layout { measurable, _ ->
                    val bounds = motion.bounds
                    val placeable = measurable.measure(
                        Constraints.fixed(
                            bounds.width.roundToInt().coerceAtLeast(1),
                            bounds.height.roundToInt().coerceAtLeast(1),
                        ),
                    )
                    layout(0, 0) { placeable.place(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                }
                .material(ContinuousCornerShape(radius), if (glass.isNone) colors.surfaceVariant else fill, glass, tone = tone),
        )
        Box(
            Modifier
                .align(tabsAlignment)
                .onPlaced { tabsBounds = it.boundsInParent() }
                .crossBlur { motion.tabsPreviewProgress }
                .then(if (expanded) Modifier.blockTouches() else Modifier),
        ) { TonedInk(tone) { tabs() } }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(sidebarWidth)
                .fillMaxHeight()
                .onPlaced { sidebarBounds = it.boundsInParent() }
                .crossBlur { motion.sidebarPreviewProgress }
                .then(if (expanded) Modifier else Modifier.blockTouches()),
        ) { TonedInk(tone) { sidebar() } }
    }
}

/** Fades by [progress] and blurs by up to 4 dp as it goes, so one content dissolves into the other. */
private fun Modifier.crossBlur(progress: () -> Float): Modifier = graphicsLayer {
    val p = progress()
    alpha = p
    val blur = CrossBlur.toPx() * (1f - p)
    clip = blur > MIN_BLUR
    renderEffect = if (blur > MIN_BLUR) BlurEffect(blur, blur, TileMode.Decal) else null
}

/** Takes every touch before what is inside sees it. */
private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}

private val IconColumn = Sizes.Control.SM + Spacing.XXS
private val HeaderHeight = Sizes.Control.XXL + Spacing.XXS
private val CrossBlur = Spacing.XS
private const val QUARTER_TURN = 90f
private const val MIN_BLUR = 0.01f
private const val NANOS_PER_SECOND = 1_000_000_000f
