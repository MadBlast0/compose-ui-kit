package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.ContinuousCornerShape
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val PRESSED_SCALE = MotionScale.PressLight
private const val APPEAR_SCALE = MotionScale.Appear
private const val VISIBLE_THRESHOLD = 0.15f
private const val GROUP_DISABLED_ALPHA = Opacity.Disabled
private val BorderWidth = Sizes.Stroke.Thin
private val GroupIconGap = Spacing.XSPlus

sealed interface FloatingButtonGroupItem

/**
 * One button in a [FloatingButtonGroup]. [pressed] marks an action that switches a mode on. [reserveLabels] lists the
 * other labels the item can switch to, so a label change never resizes the tray. [shortcut] is shown in the tooltip only.
 */
@Immutable
data class FloatingButtonGroupAction(
    val id: String,
    val label: String,
    val icon: IconAsset? = null,
    val iconOnly: Boolean? = null,
    val disabled: Boolean = false,
    val pressed: Boolean? = null,
    val shortcut: String? = null,
    val reserveLabels: List<String> = emptyList(),
    val onSelect: (() -> Unit)? = null,
) : FloatingButtonGroupItem

/** A short rule between logical clusters of buttons. */
@Immutable
data object FloatingButtonGroupSeparator : FloatingButtonGroupItem

enum class FloatingButtonGroupVariant { Muted, Floating }

enum class FloatingButtonGroupOrientation { Horizontal, Vertical }

enum class FloatingButtonGroupSize(
    internal val height: Dp,
    internal val trayPadding: Dp,
    internal val horizontalPadding: Dp,
    internal val outerRadius: Dp,
    internal val iconSize: Dp,
    internal val fontSize: TextUnit,
) {
    Small(Sizes.Control.SM, Spacing.XXS, Spacing.SMPlus, Radii.SMPlus, Sizes.Icon.SM, TextSize.SM),
    Medium(Sizes.Control.MD, Spacing.XS, Spacing.MD, Radii.MD, Sizes.Icon.SM, TextSize.Body),

    /** Sized for touch, as a floating navigation dock. */
    Large(Sizes.Control.Bar, Spacing.XS, Spacing.LG, Radii.LG, Sizes.Icon.XL, TextSize.LG),
}

/** A rounded box drawn under the buttons that travels between them, in position and size, without recomposing them. */
private class SharedPill(private val scope: CoroutineScope) {
    private val x = Animatable(0f)
    private val y = Animatable(0f)
    private val width = Animatable(0f)
    private val height = Animatable(0f)
    private val opacity = Animatable(0f)
    private val pillScale = Animatable(1f)
    private var traveling = false

    /** Travels when already visible and [move] is set. Appearing from nothing lands in place and grows in. */
    fun place(rect: Rect?, move: Boolean, restScale: Float) {
        if (rect == null) {
            scope.launch { opacity.animateTo(0f, Motion.fade(Duration.Standard)) }
            return
        }
        val visible = opacity.value > VISIBLE_THRESHOLD
        if (visible && (move || traveling)) {
            traveling = true
            scope.launch { x.animateTo(rect.left, Motion.ShapeMorph.spec()) }
            scope.launch { y.animateTo(rect.top, Motion.ShapeMorph.spec()) }
            scope.launch { width.animateTo(rect.width, Motion.ShapeMorph.spec()) }
            scope.launch {
                val result = height.animateTo(rect.height, Motion.ShapeMorph.spec())
                if (result.endReason == AnimationEndReason.Finished) traveling = false
            }
        } else {
            traveling = false
            scope.launch {
                x.snapTo(rect.left)
                y.snapTo(rect.top)
                width.snapTo(rect.width)
                height.snapTo(rect.height)
            }
            if (!visible) {
                scope.launch {
                    pillScale.snapTo(APPEAR_SCALE)
                    pillScale.animateTo(restScale, Motion.HighlightSettle.spec())
                }
            }
        }
        if (opacity.targetValue != 1f) {
            scope.launch { opacity.animateTo(1f, Motion.fade(Duration.Short)) }
        }
    }

    fun settle(target: Float) {
        scope.launch { pillScale.animateTo(target, Motion.HighlightSettle.spec()) }
    }

    fun DrawScope.drawPill(color: Color, radius: Float) {
        val alpha = opacity.value
        if (alpha <= 0f || width.value <= 0f) return
        val topLeft = Offset(x.value, y.value)
        val pillSize = Size(width.value, height.value)
        scale(pillScale.value, pivot = topLeft + Offset(pillSize.width / 2f, pillSize.height / 2f)) {
            drawRoundRect(
                color = color,
                topLeft = topLeft,
                size = pillSize,
                cornerRadius = CornerRadius(radius),
                alpha = alpha,
            )
        }
    }
}

/**
 * Separate soft buttons in a quiet tray. One shared highlight morphs to the button under the pointer or keyboard focus,
 * and settles darker in place while pressed. On touch it shows under the finger and fades on release.
 *
 * Use it for actions. [selectedId] is an addition for navigation: it keeps one quiet tint on the chosen button and glides
 * that tint to the next one, so the group can act as a dock.
 *
 * The [FloatingButtonGroupVariant.Floating] tray is glass in [material] by default; the muted one sits in the page and
 * is solid unless given a material.
 */
@Composable
fun FloatingButtonGroup(
    items: List<FloatingButtonGroupItem>,
    label: String,
    modifier: Modifier = Modifier,
    variant: FloatingButtonGroupVariant = FloatingButtonGroupVariant.Muted,
    size: FloatingButtonGroupSize = FloatingButtonGroupSize.Medium,
    orientation: FloatingButtonGroupOrientation = FloatingButtonGroupOrientation.Horizontal,
    iconOnly: Boolean = false,
    selectedId: String? = null,
    fillWidth: Boolean = false,
    onAction: ((String) -> Unit)? = null,
    material: Material = if (variant == FloatingButtonGroupVariant.Floating) LocalMaterial.current else Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val foreground = colors.onSurface
    val shown = material.over()
    val dark = colors.background.luminance() < 0.5f
    val scope = rememberCoroutineScope()
    val highlight = remember { SharedPill(scope) }
    val selection = remember { SharedPill(scope) }
    val rects = remember { mutableStateMapOf<String, Rect>() }
    val requesters = remember { mutableMapOf<String, FocusRequester>() }

    var hoverId by remember { mutableStateOf<String?>(null) }
    var focusId by remember { mutableStateOf<String?>(null) }
    var pressing by remember { mutableStateOf(false) }
    var tabStop by remember { mutableStateOf<String?>(null) }

    val actions = items.filterIsInstance<FloatingButtonGroupAction>()
    val enabledActions = actions.filter { !it.disabled }
    val latestActions by rememberUpdatedState(actions)
    val latestSelected by rememberUpdatedState(selectedId)
    val stopId by rememberUpdatedState(
        tabStop?.takeIf { id -> enabledActions.any { it.id == id } } ?: enabledActions.firstOrNull()?.id,
    )

    fun activeId(): String? {
        val hovered = hoverId?.takeIf { id -> latestActions.any { it.id == id && !it.disabled } }
        return hovered ?: focusId?.takeIf { id -> latestActions.any { it.id == id } }
    }

    LaunchedEffect(Unit) {
        var lastId: String? = null
        snapshotFlow {
            val id = activeId()
            id to id?.let { rects[it] }
        }.collect { (id, rect) ->
            val move = id != lastId
            lastId = id
            highlight.place(rect, move, if (pressing) PRESSED_SCALE else 1f)
        }
    }
    LaunchedEffect(Unit) {
        var lastId: String? = null
        snapshotFlow {
            val id = latestSelected
            id to id?.let { rects[it] }
        }.collect { (id, rect) ->
            val move = id != lastId
            lastId = id
            selection.place(rect, move, 1f)
        }
    }
    LaunchedEffect(Unit) {
        snapshotFlow { pressing && activeId() != null }.collect { pressed ->
            highlight.settle(if (pressed) PRESSED_SCALE else 1f)
        }
    }

    val highlightColor by animateColorAsState(
        targetValue = foreground.copy(alpha = highlightAlpha(dark, pressing)),
        animationSpec = tween(if (pressing) Duration.Instant else Duration.Short),
        label = "floatingGroupHighlight",
    )
    val selectedTint = foreground.copy(alpha = if (dark) 0.16f else 0.12f)
    val itemRadius = size.outerRadius - size.trayPadding - BorderWidth
    val shape = ContinuousCornerShape(size.outerRadius)
    val vertical = orientation == FloatingButtonGroupOrientation.Vertical
    val tray = when {
        !shown.isNone -> shown.fill(colors.surfaceContainerHigh)
        variant == FloatingButtonGroupVariant.Muted -> foreground.copy(alpha = if (dark) 0.06f else 0.045f)
        else -> colors.surfaceContainerHigh.copy(alpha = ISLAND_ALPHA)
    }

    val trayModifier = modifier
        .material(shape, tray, shown)
        .semantics {
            contentDescription = label
            isTraversalGroup = true
        }
        .then(if (selectedId != null) Modifier.selectableGroup() else Modifier)
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val usable = latestActions.filter { !it.disabled }
            val current = usable.indexOfFirst { it.id == focusId }
            if (current < 0) return@onPreviewKeyEvent false
            val next = if (vertical) Key.DirectionDown else Key.DirectionRight
            val previous = if (vertical) Key.DirectionUp else Key.DirectionLeft
            val target = when (event.key) {
                Key.MoveHome -> usable.first()
                Key.MoveEnd -> usable.last()
                next -> usable[(current + 1) % usable.size]
                previous -> usable[(current - 1 + usable.size) % usable.size]
                else -> return@onPreviewKeyEvent false
            }
            hoverId = null
            tabStop = target.id
            requesters[target.id]?.requestFocus()
            true
        }
        .padding(size.trayPadding + BorderWidth)
        .drawBehind {
            with(selection) { drawPill(selectedTint, itemRadius.toPx()) }
            with(highlight) { drawPill(highlightColor, itemRadius.toPx()) }
        }

    val body: @Composable (Modifier) -> Unit = { itemModifier ->
        items.forEachIndexed { index, item ->
            when (item) {
                is FloatingButtonGroupSeparator -> key("separator-$index") {
                    GroupSeparator(size, vertical, foreground)
                }

                is FloatingButtonGroupAction -> key(item.id) {
                    val requester = remember { FocusRequester() }
                    requesters[item.id] = requester
                    GroupButton(
                        modifier = itemModifier,
                        fillWidth = fillWidth,
                        action = item,
                        size = size,
                        iconOnly = item.icon != null && (item.iconOnly ?: iconOnly),
                        vertical = vertical,
                        active = activeId() == item.id,
                        selected = selectedId == item.id,
                        selectable = selectedId != null,
                        itemRadius = itemRadius,
                        selectedTint = selectedTint,
                        requester = requester,
                        canFocus = { !item.disabled && stopId == item.id },
                        onPlaced = { rects[item.id] = it },
                        onHover = { hovering ->
                            if (hovering) {
                                hoverId = item.id
                            } else if (hoverId == item.id) {
                                hoverId = null
                                pressing = false
                            }
                        },
                        onPress = { down, keepHover ->
                            pressing = down
                            if (down) {
                                hoverId = item.id
                            } else if (!keepHover && hoverId == item.id) {
                                hoverId = null
                            }
                        },
                        onFocus = { focused ->
                            if (focused) {
                                tabStop = item.id
                                focusId = item.id
                            } else if (focusId == item.id) {
                                focusId = null
                                pressing = false
                            }
                        },
                        onClick = {
                            item.onSelect?.invoke()
                            onAction?.invoke(item.id)
                        },
                    )
                }
            }
        }
    }

    if (vertical) {
        Column(
            trayModifier,
            verticalArrangement = Arrangement.spacedBy(size.trayPadding),
            horizontalAlignment = Alignment.Start,
        ) { body(if (fillWidth) Modifier.fillMaxWidth() else Modifier) }
    } else {
        Row(
            trayModifier,
            horizontalArrangement = Arrangement.spacedBy(size.trayPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) { body(if (fillWidth) Modifier.weight(1f) else Modifier) }
    }
}

private fun highlightAlpha(dark: Boolean, pressing: Boolean): Float = when {
    dark && pressing -> 0.15f
    dark -> 0.09f
    pressing -> 0.12f
    else -> 0.07f
}

@Composable
private fun GroupSeparator(size: FloatingButtonGroupSize, vertical: Boolean, foreground: Color) {
    val length = size.height * 0.5f
    val rule = foreground.copy(alpha = Opacity.Soft)
    Spacer(
        if (vertical) {
            Modifier.padding(vertical = Spacing.XXS).width(length).height(BorderWidth).background(rule)
        } else {
            Modifier.padding(horizontal = Spacing.XXS).width(BorderWidth).height(length).background(rule)
        },
    )
}

@Composable
private fun GroupButton(
    modifier: Modifier,
    fillWidth: Boolean,
    action: FloatingButtonGroupAction,
    size: FloatingButtonGroupSize,
    iconOnly: Boolean,
    vertical: Boolean,
    active: Boolean,
    selected: Boolean,
    selectable: Boolean,
    itemRadius: Dp,
    selectedTint: Color,
    requester: FocusRequester,
    canFocus: () -> Boolean,
    onPlaced: (Rect) -> Unit,
    onHover: (Boolean) -> Unit,
    onPress: (down: Boolean, keepHover: Boolean) -> Unit,
    onFocus: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val latestDisabled by rememberUpdatedState(action.disabled)
    val latestOnHover by rememberUpdatedState(onHover)
    val latestOnPress by rememberUpdatedState(onPress)
    val latestOnFocus by rememberUpdatedState(onFocus)
    LaunchedEffect(interactionSource) {
        var hovering = false
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is HoverInteraction.Enter -> {
                    hovering = true
                    latestOnHover(true)
                }

                is HoverInteraction.Exit -> {
                    hovering = false
                    latestOnHover(false)
                }

                is PressInteraction.Press -> if (!latestDisabled) latestOnPress(true, hovering)

                is PressInteraction.Release, is PressInteraction.Cancel -> latestOnPress(false, hovering)

                is FocusInteraction.Focus -> latestOnFocus(true)

                is FocusInteraction.Unfocus -> latestOnFocus(false)
            }
        }
    }

    val emphasized = active || selected || action.pressed == true
    val contentColor by animateColorAsState(
        targetValue = if (emphasized && !action.disabled) colors.onSurface else colors.onSurfaceVariant,
        animationSpec = tween(Duration.Short),
        label = "floatingGroupItem",
    )
    val pressedFill by animateColorAsState(
        targetValue = if (action.pressed == true) selectedTint else Color.Transparent,
        animationSpec = tween(Duration.Short),
        label = "floatingGroupPressed",
    )
    val shape = ContinuousCornerShape(itemRadius)

    val button: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .focusRequester(requester)
                .focusProperties { this.canFocus = canFocus() }
                .hoverable(interactionSource, enabled = !action.disabled)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = !action.disabled,
                    role = if (selectable) Role.Tab else Role.Button,
                    onClickLabel = null,
                    onClick = onClick,
                )
                .semantics {
                    contentDescription = action.label
                    if (selectable) this.selected = selected
                    action.pressed?.let { toggleableState = ToggleableState(it) }
                }
                .then(if (action.disabled) Modifier.alpha(GROUP_DISABLED_ALPHA) else Modifier)
                .background(pressedFill, shape)
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .height(size.height)
                .defaultMinSize(minWidth = size.height)
                .then(
                    when {
                        iconOnly -> Modifier.width(size.height)

                        action.icon != null -> Modifier.padding(
                            start = size.horizontalPadding - Spacing.XXS,
                            end = size.horizontalPadding,
                        )

                        else -> Modifier.padding(horizontal = size.horizontalPadding)
                    },
                ),
            contentAlignment = if (vertical && !iconOnly) Alignment.CenterStart else Alignment.Center,
        ) {
            ButtonBody(action, size, iconOnly, contentColor)
        }
    }

    Box(modifier.onPlaced { onPlaced(it.boundsInParent()) }) {
        val tip = when {
            action.shortcut != null -> "${action.label}  ${action.shortcut}"
            iconOnly -> action.label
            else -> null
        }
        if (tip != null) Tooltip(tip) { button() } else button()
    }
}

/** Every label the item can show is laid out invisibly in one cell, so the button always has the width of the widest. */
@Composable
private fun ButtonBody(
    action: FloatingButtonGroupAction,
    size: FloatingButtonGroupSize,
    iconOnly: Boolean,
    color: Color,
) {
    val style = TextStyle(color = color, fontSize = size.fontSize, fontWeight = TextWeight.Medium)
    Box(contentAlignment = Alignment.Center) {
        if (!iconOnly) {
            (listOf(action.label) + action.reserveLabels).distinct().forEach { text ->
                Row(
                    modifier = Modifier
                        .alpha(0f)
                        .clearAndSetSemantics { },
                    horizontalArrangement = Arrangement.spacedBy(GroupIconGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (action.icon != null) Spacer(Modifier.size(size.iconSize))
                    Text(text, style = style, maxLines = 1)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(GroupIconGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (action.icon != null) {
                Icon(action.icon, contentDescription = null, size = size.iconSize, tint = color)
            }
            if (!iconOnly) AnimatedLabel(action.label, style, animateSize = false)
        }
    }
}
