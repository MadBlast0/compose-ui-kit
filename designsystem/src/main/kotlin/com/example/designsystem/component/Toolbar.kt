package com.example.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.material.LiquidLobe
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.MaterialSurface
import com.example.designsystem.material.liquidGlass
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

/** Whether a [ToolbarGroup]'s actions share one piece of glass or each have their own. */
enum class ToolbarGroupStyle { Merged, Separated }

/**
 * Actions side by side on glass. [ToolbarGroupStyle.Merged] puts them on one capsule; [ToolbarGroupStyle.Separated]
 * gives each its own. Switching between the two, the capsule parts into pieces joined by liquid necks that thin and
 * break most of the way through, or the pieces flow back together; the actions never move.
 *
 * Pass [separation] (0 merged, 1 apart) to drive the parting yourself, such as from a scroll.
 */
@Composable
fun ToolbarGroup(
    modifier: Modifier = Modifier,
    style: ToolbarGroupStyle = ToolbarGroupStyle.Merged,
    separation: Float? = null,
    material: Material = LocalMaterial.current,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val styled by animateFloatAsState(
        if (style == ToolbarGroupStyle.Separated) 1f else 0f,
        Motion.ToolbarSeparate.spec(),
        label = "toolbarSeparation",
    )
    val apart = { separation?.coerceIn(0f, 1f) ?: styled }
    val slots = remember { mutableStateListOf<Rect>() }
    Layout(
        content = { CompositionLocalProvider(LocalContentColor provides colors.onSurface, content = content) },
        modifier = modifier.liquidGlass(
            lobes = {
                if (slots.isEmpty()) return@liquidGlass emptyList()
                val whole = slots.reduce { a, b ->
                    Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
                }
                val p = apart()
                // Each piece shrinks from the whole capsule to its own action's slot.
                slots.map { slot ->
                    LiquidLobe(
                        Rect(
                            whole.left + (slot.left - whole.left) * p,
                            whole.top + (slot.top - whole.top) * p,
                            whole.right + (slot.right - whole.right) * p,
                            whole.bottom + (slot.bottom - whole.bottom) * p,
                        ),
                    )
                }
            },
            // The necks between pieces thin out and break by DETACH of the way through.
            smoothing = { with(density) { NeckReach.toPx() } * (1f - (apart() / DETACH).coerceIn(0f, 1f)) },
            color = colors.surfaceVariant,
            material = material,
        ),
    ) { measurables, constraints ->
        // The actions side by side, [GroupGap] apart; each one's slot is kept for the glass to draw around.
        val gap = GroupGap.roundToPx()
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val height = placeables.maxOfOrNull { it.height } ?: 0
        val width = placeables.sumOf { it.width } + gap * (placeables.size - 1).coerceAtLeast(0)
        layout(width, height) {
            var x = 0
            val placed = placeables.map { placeable ->
                val y = (height - placeable.height) / 2
                placeable.placeRelative(x, y)
                val rtl = layoutDirection == LayoutDirection.Rtl
                val left = if (rtl) width - x - placeable.width else x
                Rect(left.toFloat(), y.toFloat(), (left + placeable.width).toFloat(), (y + placeable.height).toFloat())
                    .also { x += placeable.width + gap }
            }
            if (slots.toList() != placed) {
                slots.clear()
                slots.addAll(placed)
            }
        }
    }
}

/**
 * An action in a toolbar: an icon in a slot the size of a touch target, with nothing of its own behind it, so it sits
 * on its group's glass. It sinks a little under the finger.
 */
@Composable
fun ToolbarAction(
    icon: IconAsset,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(Sizes.Control.LG)
            .pressScale(interactionSource, MotionScale.PressDeep)
            .selectable(
                selected = selected,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                role = Role.Button
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            size = Sizes.Icon.LG,
            tint = if (selected) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            modifier = Modifier.graphicsLayer { alpha = if (enabled) 1f else DISABLED_ALPHA },
        )
    }
}

/** A floating bar of actions along the bottom of a page, one capsule of glass. */
@Composable
fun BottomToolbar(
    modifier: Modifier = Modifier,
    material: Material = LocalMaterial.current,
    content: @Composable RowScope.() -> Unit,
) {
    MaterialSurface(AppCorners.Circle, modifier.height(BottomBarHeight), material = material) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = Spacing.SMPlus),
            horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * A page's top bar: [navigation] at the start, [actions] at the end, each on its own glass group, and [title] in the
 * middle. With [largeTitle] the title sits large under the bar instead.
 *
 * [collapse] is how far the page has scrolled under the bar, 0 to 1. The middle title comes into focus as it rises:
 * fading in, growing from 92% and sharpening from an 8 dp blur, so it reads as surfacing rather than appearing.
 */
@Composable
fun TopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    largeTitle: Boolean = false,
    collapse: () -> Float = { 1f },
    navigation: (@Composable () -> Unit)? = null,
    actions: (@Composable () -> Unit)? = null,
    actionsStyle: ToolbarGroupStyle = ToolbarGroupStyle.Merged,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    if (largeTitle) {
        Column(modifier.padding(horizontal = Spacing.MD, vertical = Spacing.SMPlus)) {
            Row(Modifier.fillMaxWidth().height(BarHeight), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { navigation?.let { ToolbarGroup(content = it) } }
                actions?.let { ToolbarGroup(style = actionsStyle, content = it) }
            }
            Column(Modifier.offset(y = -Spacing.SMPlus)) {
                Text(title, style = typography.headlineLarge, color = colors.onSurface, maxLines = 2)
                subtitle?.let { Text(it, style = typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1) }
            }
        }
        return
    }
    Box(modifier.fillMaxWidth().height(BarHeight).padding(horizontal = Spacing.MD)) {
        navigation?.let { Box(Modifier.align(Alignment.CenterStart)) { ToolbarGroup(content = it) } }
        Column(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = Sizes.Control.LG + Spacing.SM)
                .graphicsLayer {
                    val p = collapse().coerceIn(0f, 1f)
                    alpha = p
                    val grow = TITLE_START_SCALE + (1f - TITLE_START_SCALE) * p
                    scaleX = grow
                    scaleY = grow
                    val blur = TitleBlur.toPx() * (1f - p)
                    clip = blur >= MIN_BLUR
                    renderEffect = if (blur >= MIN_BLUR) BlurEffect(blur, blur, TileMode.Clamp) else null
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                title,
                style = typography.titleMedium,
                fontWeight = if (subtitle == null) typography.titleMedium.fontWeight else FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            subtitle?.let {
                Text(
                    it,
                    style = typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        actions?.let { Box(Modifier.align(Alignment.CenterEnd)) { ToolbarGroup(style = actionsStyle, content = it) } }
    }
}

private val BarHeight = Sizes.Control.XXL + Spacing.XXS
private val BottomBarHeight = Sizes.Control.XXL + Spacing.XS
private val NeckReach = Spacing.MD
private val TitleBlur = Spacing.SM
private val GroupGap = Spacing.XS

/** How far through parting the necks between a group's pieces break. */
private const val DETACH = 0.8f
private const val TITLE_START_SCALE = 0.92f
private const val MIN_BLUR = 0.5f
