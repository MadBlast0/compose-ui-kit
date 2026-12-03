package com.example.designsystem.component

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.forMenus
import com.example.designsystem.material.LocalWindowBackdrop
import com.example.designsystem.material.Material
import com.example.designsystem.material.MenuSource
import com.example.designsystem.material.MorphLook
import com.example.designsystem.material.MorphMotion
import com.example.designsystem.material.MorphSurface
import com.example.designsystem.material.boundsOnScreen
import com.example.designsystem.material.cornerRadii
import com.example.designsystem.material.fill
import com.example.designsystem.material.over
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

private val AnchorGap = Spacing.XSPlus
private val ScreenMargin = Spacing.MD
// Panels cast no shadow: like the dock, they are glass, and glass reads by what it shows through.
private val ShadowRadius = Spacing.None
private const val SHADOW_DROP = 0.5f

/** How much of the theme's colour washes over a menu's glass. */
internal const val MENU_WASH = 0.18f

/** Places the panel's window over the whole window it opens from, so the panel can grow from anywhere in it. */
private object WholeWindow : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset.Zero
}

/**
 * Where a panel of [size] goes for a control at [anchor], both in the same pixels as [window]: under the control,
 * lined up with its start (or end with [alignEnd]), or above it when there is no room below, and always [margin] in
 * from the window's edges. With a [touchPoint], it opens from there instead.
 */
private fun place(
    anchor: Rect,
    size: IntSize,
    window: IntSize,
    alignEnd: Boolean,
    gap: Float,
    margin: Float,
    touchPoint: IntOffset?,
): Rect {
    val x = when {
        touchPoint != null -> anchor.left + touchPoint.x
        alignEnd -> anchor.right - size.width
        else -> anchor.left
    }
    val below = if (touchPoint != null) anchor.top + touchPoint.y else anchor.bottom + gap
    val fitsBelow = below + size.height <= window.height - margin
    val y = if (fitsBelow) below else (if (touchPoint != null) below else anchor.top - gap) - size.height
    val left = x.coerceIn(margin, (window.width - size.width - margin).coerceAtLeast(margin))
    return Rect(Offset(left, y.coerceAtLeast(margin)), Size(size.width.toFloat(), size.height.toFloat()))
}

/**
 * A panel anchored to the composable that contains it. It grows out of that control as one liquid shape in the
 * sheets' material, its content coming into focus as it lands, and draws back into the control when closed. Pass the
 * control's [source] (see [com.example.designsystem.material.menuSource]) so its own drawing flows into the panel and
 * back; without one the control stays as it is and the panel grows out of it.
 */
@Composable
internal fun AnchoredPanel(
    expanded: Boolean,
    onDismiss: () -> Unit,
    alignEnd: Boolean,
    shape: Shape,
    minWidth: Dp,
    padding: Dp,
    touchPoint: IntOffset? = null,
    source: MenuSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    var anchor by remember { mutableStateOf(Rect.Zero) }
    // Takes no room; its parent is the control the panel opens from.
    Layout(
        content = {},
        modifier = Modifier.onGloballyPositioned { coordinates ->
            coordinates.parentLayoutCoordinates?.let { anchor = it.boundsOnScreen() }
        },
    ) { _, _ -> layout(0, 0) {} }

    var present by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) { if (expanded) present = true }
    // Whatever ends the panel, the control is drawn again.
    DisposableEffect(source) { onDispose { source?.hidden = false } }
    if (!present) return

    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val motion = remember { MorphMotion() }
    val backdrop = LocalWindowBackdrop.current ?: LocalBackdrop.current
    // Menus and popovers are the floating controls' glass, as the dock is, with a light wash of the theme so their
    // words read: clear and clean rather than frosted.
    val material = LocalMaterial.current.forMenus().over(backdrop)
    val colors = MaterialTheme.colorScheme
    val sourceMaterial = source?.material ?: Material.None
    val shadowRadius = with(density) { ShadowRadius.toPx() }
    val look = MorphLook(
        backdrop = backdrop,
        material = material,
        fill = material.fill(colors.surfaceVariant, MENU_WASH),
        sourceMaterial = sourceMaterial,
        sourceFill = sourceMaterial.fill(colors.surfaceVariant),
        shadow = AppTheme.colors.shadow,
        shadowRadius = shadowRadius,
        shadowOffset = shadowRadius * SHADOW_DROP,
    )
    val latestDismiss by rememberUpdatedState(onDismiss)
    fun radiusOf(panel: Rect) = cornerRadii(shape, panel.size, direction, density)[0]

    Popup(
        popupPositionProvider = WholeWindow,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, clippingEnabled = false),
    ) {
        var origin by remember { mutableStateOf<Offset?>(null) }
        var natural by remember { mutableStateOf(IntSize.Zero) }
        var target by remember { mutableStateOf<Rect?>(null) }
        val popupScope = rememberCoroutineScope()
        val host = remember { MenuHost(popupScope) }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { origin = it.localToScreen(Offset.Zero) }
                .pointerInput(Unit) {
                    // A tap anywhere but the panel closes it.
                    detectTapGestures { tap ->
                        val at = origin ?: return@detectTapGestures
                        if (target?.contains(tap + at) != true) latestDismiss()
                    }
                },
        ) {
            val window = IntSize(constraints.maxWidth, constraints.maxHeight)
            MorphSurface(
                motion = motion,
                screenOrigin = { origin ?: Offset.Zero },
                look = look,
                source = null,
                contentSize = { natural },
                modifier = Modifier.fillMaxSize(),
            ) {
                CompositionLocalProvider(LocalMenuHost provides host) {
                    Column(
                        Modifier
                            .onSizeChanged { natural = it }
                            // A menu with a submenu open settles back a little behind it.
                            .graphicsLayer {
                                scaleX = host.parentScale
                                scaleY = host.parentScale
                            }
                            .width(IntrinsicSize.Max)
                            .widthIn(min = minWidth)
                            .padding(padding),
                        content = content,
                    )
                }
            }
            val at = origin ?: Offset.Zero
            SubmenuOverlay(
                host = host,
                menu = target?.translate(-at),
                anchor = anchor.takeUnless { it.isEmpty }?.translate(-at),
                window = window,
                material = material,
                backdrop = backdrop,
            )
            LaunchedEffect(natural, anchor, origin, window) {
                val at = origin ?: return@LaunchedEffect
                if (natural == IntSize.Zero || anchor.isEmpty) return@LaunchedEffect
                val gap = with(density) { AnchorGap.toPx() }
                val margin = with(density) { ScreenMargin.toPx() }
                target = place(anchor.translate(-at), natural, window, alignEnd, gap, margin, touchPoint).translate(at)
            }
        }
        LaunchedEffect(expanded) {
            val to = snapshotFlow { target }.filterNotNull().first()
            if (!motion.initialized) {
                val from = source?.bounds?.takeUnless { it.isEmpty } ?: anchor
                motion.initialize(from, to, radiusOf(to), density.density)
            }
            if (!expanded) host.hide()
            if (expanded) {
                // The control stays as it is while the panel is open: its words never vanish.
                motion.animateTo(true)
            } else {
                motion.animateTo(false)
                source?.hidden = false
                present = false
            }
        }
        // A panel whose content changes size grows to it without starting over.
        LaunchedEffect(target) {
            val to = target ?: return@LaunchedEffect
            if (motion.initialized) motion.animateToTarget(to, radiusOf(to))
        }
    }
}

/**
 * A panel for richer content, anchored to the composable that contains it. It grows out of that control as one
 * liquid shape; pass the control's [source] so its own drawing flows into the panel.
 */
@Composable
fun Popover(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    source: MenuSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnchoredPanel(
        expanded = expanded,
        onDismiss = onDismiss,
        alignEnd = alignEnd,
        shape = AppCorners.Menus.Popup,
        minWidth = Sizes.Layout.PopoverMinWidth,
        padding = Spacing.MDPlus,
        source = source,
    ) {
        Column(modifier, content = content)
    }
}
