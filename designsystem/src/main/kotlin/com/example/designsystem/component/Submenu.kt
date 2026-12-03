package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Backdrop
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** A submenu that is open, or drawing back into its row: the row it grew out of and what it holds. */
internal class OpenSubmenu(
    val title: String,
    val icon: IconAsset?,
    /** The row, in the menu window's pixels. */
    val row: Rect,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * The menu a [DropdownSubmenu] opens inside: it draws the open submenu over the menu and dims and shrinks the menu
 * behind it. One per open menu, from [AnchoredPanel].
 */
@Stable
internal class MenuHost(private val scope: CoroutineScope) {
    var open by mutableStateOf<OpenSubmenu?>(null)
        private set
    var expanded by mutableStateOf(false)
        private set

    /** How far the submenu has grown out of its row, 0 to 1, overshooting a little. */
    val geometry = Animatable(0f, VISIBILITY)

    /** How far the submenu's rows and heading have come in, 0 to 1. */
    val appearance = Animatable(0f, VISIBILITY)

    /** How much the growth still swings about the opening point, 1 at first and 0 once it has moved to the middle. */
    val pivot = Animatable(1f, VISIBILITY)

    /** The menu behind a submenu shrinks this much and fades by half. */
    val parentScale: Float get() = 1f - PARENT_SHRINK * geometry.value.coerceIn(0f, 1f)
    val parentAlpha: Float get() = 1f - PARENT_FADE * geometry.value.coerceIn(0f, 1f)

    fun show(submenu: OpenSubmenu) {
        open = submenu
        expanded = true
        scope.launch { pivot.snapTo(1f); pivot.animateTo(0f, Motion.SubmenuOpen.spec()) }
        scope.launch { geometry.animateTo(1f, Motion.SubmenuOpen.spec()) }
        scope.launch { appearance.animateTo(1f, Motion.SubmenuReveal.spec()) }
    }

    fun hide() {
        if (!expanded) return
        expanded = false
        scope.launch { appearance.animateTo(0f, Motion.SubmenuFade.spec()) }
        scope.launch {
            geometry.animateTo(0f, Motion.SubmenuClose.spec())
            if (!expanded && appearance.value == 0f) open = null
        }
    }

    private companion object {
        const val VISIBILITY = 0.001f
        const val PARENT_SHRINK = 0.03f
        const val PARENT_FADE = 0.5f
    }
}

internal val LocalMenuHost = staticCompositionLocalOf<MenuHost?> { null }

/** How solid a row of the menu behind an open submenu is. */
internal fun Modifier.menuRowAlpha(host: MenuHost?): Modifier =
    if (host == null) this else graphicsLayer { alpha = host.parentAlpha }

/**
 * A row of a [DropdownMenu] that opens a submenu of [content] rows. The submenu grows out of the row as a panel of
 * its own, with the row as its heading, while the menu behind it dims and settles back; tap the heading, or outside,
 * to close it.
 */
@Composable
fun DropdownSubmenu(text: String, icon: IconAsset? = null, content: @Composable ColumnScope.() -> Unit) {
    val host = LocalMenuHost.current
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val color = MaterialTheme.colorScheme.onSurface
    val mine = host?.open?.title == text && host.open?.row == bounds
    Row(
        modifier = Modifier
            .menuRowAlpha(host)
            .graphicsLayer { if (mine && host != null) alpha = 1f - host.appearance.value.coerceIn(0f, 1f) }
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .fillMaxWidth()
            .height(Sizes.Control.LG)
            .highlightOnPress(AppCorners.Menus.DropdownItem, {
                host?.show(OpenSubmenu(text, icon, bounds, content))
            })
            .padding(horizontal = Spacing.SMPlus),
        horizontalArrangement = Arrangement.spacedBy(Spacing.SMPlus),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { Icon(it, contentDescription = null, size = Sizes.Icon.MD, tint = color) }
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).widthIn(min = Spacing.None),
        )
        Icon(Icons.Chevron, contentDescription = null, size = Sizes.Icon.SM, tint = color)
    }
}

/**
 * Draws [host]'s open submenu over its menu. [menu] and [anchor] are the menu panel and the control it opened from,
 * and [window] the menu window's size, all in that window's pixels.
 */
@Composable
internal fun SubmenuOverlay(
    host: MenuHost,
    menu: Rect?,
    anchor: Rect?,
    window: IntSize,
    material: Material,
    backdrop: Backdrop?,
) {
    val submenu = host.open ?: return
    val parent = menu ?: return
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    var childHeight by remember(submenu) { mutableStateOf(0) }
    val inset = with(density) { Spacing.XSPlus.toPx() }
    val margin = with(density) { Spacing.MD.toPx() }
    val source = submenu.row
    // The panel is the row's width plus its padding, as tall as it needs, and kept on screen.
    val targetWidth = (source.width + inset * 2).coerceAtMost(window.width - margin * 2)
    val targetHeight = (if (childHeight > 0) childHeight.toFloat() else source.height + inset * 2)
        .coerceAtMost(window.height - margin * 2)
    val targetTop = (source.top - inset).coerceIn(margin, (window.height - margin - targetHeight).coerceAtLeast(margin))
    val targetLeft = (source.left - inset).coerceIn(margin, (window.width - margin - targetWidth).coerceAtLeast(margin))
    // It grows about the point the menu opened from, then hands that over to its top middle as it lands.
    val pivotX = anchor?.let { ((it.center.x - parent.left) / parent.width).coerceIn(0f, 1f) } ?: CENTER
    val pivotY = anchor?.let { ((it.center.y - parent.top) / parent.height).coerceIn(0f, 1f) } ?: 0f

    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { host.hide() })
    Column(
        Modifier
            .absoluteOffset {
                val p = host.geometry.value
                val swing = host.pivot.value.coerceIn(0f, 1f) * p
                val height = source.height + (targetHeight - source.height) * p
                val width = source.width + (targetWidth - source.width) * p
                val top = source.top + (targetTop - source.top) * p - (height - source.height) * (pivotY * swing)
                val left = source.left + (targetLeft - source.left) * p - (width - source.width) * ((pivotX - CENTER) * swing)
                IntOffset(left.roundToInt(), top.roundToInt())
            }
            .layoutSized(host, source, targetWidth, targetHeight)
            .material(AppCorners.Menus.Dropdown, material.fill(colors.surfaceContainerHigh, Opacity.Medium), material, backdrop)
            .padding(Spacing.XSPlus),
    ) {
        val reveal = { host.appearance.value.coerceIn(0f, 1f) }
        Row(
            Modifier
                .fillMaxWidth()
                .height(Sizes.Control.LG)
                .highlightOnPress(AppCorners.Menus.DropdownItem, { host.hide() })
                .padding(horizontal = Spacing.SMPlus),
            horizontalArrangement = Arrangement.spacedBy(Spacing.SMPlus),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val open = reveal()
            submenu.icon?.let { Icon(it, contentDescription = null, size = Sizes.Icon.MD, tint = colors.onSurface) }
            Text(
                text = submenu.title,
                color = colors.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                // The heading firms up as the submenu opens.
                fontWeight = FontWeight(
                    (TextWeight.Regular.weight + (TextWeight.Semibold.weight - TextWeight.Regular.weight) * open).roundToInt(),
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).widthIn(min = Spacing.None),
            )
            Icon(
                Icons.Chevron,
                contentDescription = null,
                size = Sizes.Icon.SM,
                tint = colors.onSurface,
                modifier = Modifier.graphicsLayer { rotationZ = QUARTER_TURN * reveal() },
            )
        }
        Column(Modifier.graphicsLayer { alpha = reveal() }.verticalScroll(rememberScrollState())) {
            // Measured inside the scroll, so it reports its whole height rather than the room it has.
            Column(
                Modifier.onSizeChanged { measured ->
                    val heading = with(density) { Sizes.Control.LG.roundToPx() }
                    childHeight = measured.height + heading + (inset * 2).roundToInt()
                },
            ) {
                DropdownDivider()
                submenu.content(this)
            }
        }
    }
}

/** Sizes the submenu panel between its row and its full size as it grows. */
private fun Modifier.layoutSized(host: MenuHost, source: Rect, width: Float, height: Float): Modifier =
    this.then(
        Modifier.layout { measurable, constraints ->
            val p = host.geometry.value
            val w = (source.width + (width - source.width) * p).roundToInt().coerceAtLeast(1)
            val h = (source.height + (height - source.height) * p).roundToInt().coerceAtLeast(1)
            val placeable = measurable.measure(Constraints.fixed(w, h))
            layout(w, h) { placeable.place(0, 0) }
        },
    )

private const val CENTER = 0.5f
private const val QUARTER_TURN = 90f
