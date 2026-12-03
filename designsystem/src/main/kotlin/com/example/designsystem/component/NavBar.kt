package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.material.Backdrop
import com.example.designsystem.material.LensKind
import com.example.designsystem.material.LensScope
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.MaterialSurface
import com.example.designsystem.material.fill
import com.example.designsystem.material.lens
import com.example.designsystem.material.lensColor
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.rememberLensLift
import com.example.designsystem.material.restAlpha
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.ContinuousCornerShape
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.concentric
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private val NavHeight = Sizes.Control.Bar
private const val NAV_BAR_ALPHA = Opacity.Near

@Immutable
data class NavBarItem(val icon: IconAsset, val label: String)

/**
 * Navigation as a full-width bar, for the phone and image layout. A [selected] of -1 highlights nothing. Drawn in
 * [material]; with none it is the page's background, nearly opaque. [surface] replaces the whole fill.
 */
@Composable
fun NavBar(
    items: List<NavBarItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    material: Material = Material.None,
    surface: Modifier? = null,
) {
    val background = MaterialTheme.colorScheme.background
    val fill = if (material.isNone) background.copy(alpha = NAV_BAR_ALPHA) else material.fill(background)
    Box(
        modifier
            .fillMaxWidth()
            .height(NavHeight)
            .then(surface ?: Modifier.material(RectangleShape, fill, material)),
    ) {
        NavItems(items, selected, onSelect, Modifier.fillMaxWidth())
    }
}

@Composable
private fun NavItems(items: List<NavBarItem>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier) {
    val haptics = rememberHaptics()
    val colors = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var lastSelected by remember { mutableIntStateOf(selected.coerceAtLeast(0)) }
    if (selected >= 0) lastSelected = selected
    val position by animateFloatAsState(lastSelected.toFloat(), Motion.Pane.spec(), label = "navIndicator")
    val indicator by animateFloatAsState(
        if (selected >= 0) 1f else 0f,
        Motion.fade(Duration.Short),
        label = "navIndicatorFade",
    )
    Row(
        modifier = modifier
            .fillMaxHeight()
            .selectableGroup()
            .drawBehind {
                val indicatorWidth = Sizes.Indicator.TabIndicatorWidth.toPx()
                val indicatorHeight = Sizes.Stroke.Indicator.toPx()
                val itemSpan = size.width / items.size
                val slot = if (rtl) items.size - 1 - position else position
                drawRoundRect(
                    colors.primary.copy(alpha = indicator),
                    topLeft = Offset(
                        itemSpan * slot + (itemSpan - indicatorWidth) / 2f,
                        size.height - indicatorHeight - Spacing.XXS.toPx(),
                    ),
                    size = Size(indicatorWidth, indicatorHeight),
                    cornerRadius = CornerRadius(indicatorHeight),
                )
            },
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selected
            val color by animateColorAsState(
                targetValue = if (isSelected) colors.primary else colors.onSurfaceVariant,
                animationSpec = Motion.fade(Duration.Short),
                label = "navItem",
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(
                        selected = isSelected,
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab,
                        onClick = { if (index != selected) haptics.select(); onSelect(index) },
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(item.icon, contentDescription = null, tint = color)
                Text(item.label, color = color, fontSize = TextSize.XS, maxLines = 1)
            }
        }
    }
}

private val DockIconSize = Sizes.Icon.XXL
private val DockLabelGap = Spacing.XXS
private const val DOCK_SELECTED_ICON_SCALE = 1.08f
private const val DOCK_PRESSED_SCALE = MotionScale.PressDeep
private val DockPillInset = Spacing.XS

/** The selected tab's pill, concentric with the dock: the dock's radius less the pill's inset. */
private val DockPillShape = ContinuousCornerShape(concentric(Radii.Tier.Dock, DockPillInset))
private const val DOCK_PILL_ALPHA = Opacity.Soft

/**
 * The floating navigation bar with labels under the icons. A soft pill marks the [selected] tab and slides to a new
 * one; a [selected] of -1 marks nothing. Drag the pill along the bar and let go over a tab to choose it.
 *
 * Drawn in [material] over [backdrop], the content it floats over, in [shape]. In glass, the pill lifts into a lens
 * while held, magnifying the tab under it, and words and icons take the ink that reads on what shows through.
 */
@Composable
fun DockBar(
    items: List<NavBarItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop? = LocalBackdrop.current,
    material: Material = LocalMaterial.current,
    shape: Shape = AppCorners.Navigation.FloatingNavBar,
    modifier: Modifier = Modifier,
    /** False to draw no glass of its own, for a dock inside a [NavigationMorph], which draws the glass. */
    surface: Boolean = true,
) {
    val drawn = if (surface) material else Material.None
    val lensOn = !drawn.over(backdrop).isNone
    val lift = rememberLensLift(LensKind.Indicator)
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val slop = LocalViewConfiguration.current.touchSlop
    val haptics = rememberHaptics()
    val latestSelect by rememberUpdatedState<(Int) -> Unit> { if (it != selected) haptics.select(); onSelect(it) }
    val latestSelected by rememberUpdatedState(selected)
    // Where the pill is, in tabs: 0 under the first, 1 under the second.
    val position = remember { Animatable(selected.coerceAtLeast(0).toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(selected, dragging) {
        if (!dragging && selected >= 0) position.animateTo(selected.toFloat(), Motion.IndicatorSlide.spec())
    }
    MaterialSurface(
        shape,
        modifier.fillMaxWidth(),
        material = drawn,
        color = if (surface) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        backdrop = backdrop,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // Read here, inside the surface, so the pill takes the ink chosen for what shows through.
            val pillColor = MaterialTheme.colorScheme.onSurface.copy(alpha = DOCK_PILL_ALPHA)
            val count = items.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val tabPx = with(LocalDensity.current) { tabWidth.toPx() }.coerceAtLeast(1f)
            val pill = Modifier
                .offset { IntOffset((position.value * tabPx).roundToInt(), 0) }
                .width(tabWidth)
                .fillMaxHeight()
                .padding(DockPillInset)
            LensScope(
                enabled = lensOn,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count, tabPx, rtl, lensOn) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            fun along(x: Float) = if (rtl) size.width - x else x
                            val start = position.value
                            val startAlong = along(down.position.x)
                            val onPill = latestSelected >= 0 &&
                                floor(startAlong / tabPx) == start.roundToInt().toFloat()
                            if (lensOn && onPill) lift.lift()
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val moved = along(change.position.x) - startAlong
                                if (!dragging && onPill && abs(moved) > slop) dragging = true
                                if (dragging) {
                                    // Taken here, so the tab under the finger does not also count it as a tap.
                                    change.consume()
                                    val to = (start + moved / tabPx).coerceIn(0f, (count - 1).toFloat())
                                    scope.launch { position.snapTo(to) }
                                }
                            }
                            if (dragging) {
                                val chosen = position.value.roundToInt()
                                if (chosen != latestSelected) latestSelect(chosen)
                                dragging = false
                            }
                            if (lensOn && onPill) lift.settle()
                        }
                    },
                lens = {
                    if (selected >= 0) {
                        Box(
                            pill.lens(
                                lift = lift,
                                shape = DockPillShape,
                                color = lift.lensColor(pillColor),
                                lifted = MotionScale.LensTab,
                                beneath = backdrop,
                                velocity = { position.velocity },
                            ),
                        )
                    }
                },
            ) {
                if (selected >= 0) {
                    Box(
                        pill
                            .graphicsLayer { alpha = if (lensOn) lift.restAlpha else 1f }
                            .background(pillColor, DockPillShape),
                    )
                }
                Row(Modifier.fillMaxSize().selectableGroup()) {
                    items.forEachIndexed { index, item ->
                        DockItem(item, index == selected, { latestSelect(index) }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DockItem(item: NavBarItem, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val color by animateColorAsState(
        if (selected) colors.onSurface else colors.onSurfaceVariant,
        Motion.fade(Duration.Short),
        label = "dockItem",
    )
    val iconScale by animateFloatAsState(
        if (selected) DOCK_SELECTED_ICON_SCALE else 1f,
        Motion.Bouncy.spec(),
        label = "dockIcon",
    )
    Column(
        modifier
            .fillMaxHeight()
            .pressScale(interactionSource, DOCK_PRESSED_SCALE)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DockLabelGap, Alignment.CenterVertically),
    ) {
        Icon(
            item.icon,
            contentDescription = null,
            size = DockIconSize,
            tint = color,
            bold = true,
            modifier = Modifier.graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
        )
        Text(item.label, color = color, fontSize = TextSize.XS, fontWeight = TextWeight.Medium, maxLines = 1)
    }
}
