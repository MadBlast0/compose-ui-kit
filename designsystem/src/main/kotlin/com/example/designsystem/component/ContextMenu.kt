package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.LiquidLobe
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.forMenus
import com.example.designsystem.material.LocalWindowBackdrop
import com.example.designsystem.material.fill
import com.example.designsystem.material.liquidGlass
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.ReactionMotion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** One action in a [ContextMenu]. */
@Immutable
data class ContextAction(
    val title: String,
    val onClick: () -> Unit,
    val icon: IconAsset? = null,
    val destructive: Boolean = false,
    val separatorBefore: Boolean = false,
    val enabled: Boolean = true,
)

/** One reaction in a [ContextMenu]'s bar: a short [symbol], such as an emoji, named by [label] for accessibility. */
@Immutable
data class Reaction(val id: String, val label: String, val symbol: String)

/**
 * Long-press [content] to lift it out of the page: it rises a little larger as the page dims, a bar of [reactions]
 * grows out of a bubble beside it, and its [actions] open below. Tapping a reaction or an action, or anywhere else,
 * sets it back down; an action runs once it has landed.
 *
 * [alignEnd] lines the menu and the bar's tail up with the item's end, as for something on the end side of a
 * conversation. With no [onReaction] there is no bar.
 */
@Composable
fun ContextMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    actions: List<ContextAction>,
    modifier: Modifier = Modifier,
    reactions: List<Reaction> = emptyList(),
    onReaction: ((Reaction) -> Unit)? = null,
    selectedReaction: String? = null,
    onMoreReactions: (() -> Unit)? = null,
    alignEnd: Boolean = false,
    shape: Shape = AppCorners.Cards.Standard,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val tailOnRight = alignEnd == (direction == LayoutDirection.Ltr)
    val latestChange by rememberUpdatedState(onExpandedChange)
    val recording = rememberGraphicsLayer()
    var source by remember { mutableStateOf<LiftSource?>(null) }
    var session by remember { mutableStateOf<LiftSource?>(null) }
    var kept by remember { mutableStateOf(actions) }
    var keptReactions by remember { mutableStateOf(reactions) }
    var alive by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val progress = remember { Animatable(0f) }
    val safe = WindowInsets.safeDrawing
    val keyboard = WindowInsets.ime
    val insets = Rect(
        safe.getLeft(density, direction).toFloat(),
        safe.getTop(density).toFloat(),
        safe.getRight(density, direction).toFloat(),
        max(safe.getBottom(density), keyboard.getBottom(density)).toFloat(),
    )
    val close: (() -> Unit) -> Unit = { action ->
        pending = action
        latestChange(false)
    }
    LaunchedEffect(expanded, source != null) {
        if (expanded && source != null) {
            pending = null
            if (!alive) {
                session = source
                kept = actions.toList()
                keptReactions = if (onReaction != null) reactions.toList() else emptyList()
                progress.snapTo(0f)
                alive = true
            }
            progress.animateTo(1f, spring(dampingRatio = OPEN_DAMPING, stiffness = OPEN_STIFFNESS))
        } else if (alive) {
            val action = pending
            val started = withFrameNanos { it }
            // An action closes a little quicker than a tap outside.
            progress.animateTo(
                0f,
                spring(
                    dampingRatio = CLOSE_DAMPING,
                    stiffness = if (action != null) ACTION_STIFFNESS else DISMISS_STIFFNESS,
                ),
            )
            if (keptReactions.isNotEmpty()) {
                // The bar's tail finishes leaving on its own clock.
                val hold = ReactionMotion.ExitRetentionMillis * NANOS_PER_MILLI
                while (withFrameNanos { it } - started < hold) Unit
            }
            alive = false
            session = null
            pending = null
            action?.invoke()
        }
    }
    Box(
        modifier
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onClick = {},
                onLongClick = { if (!alive && source != null) latestChange(true) },
            )
            .onGloballyPositioned { coordinates ->
                val root = coordinates.findRootCoordinates()
                val next = LiftSource(
                    Rect(coordinates.localToScreen(Offset.Zero), coordinates.size.toSize()),
                    Rect(root.localToScreen(Offset.Zero), root.size.toSize()),
                )
                source = next
                if (alive && session != next) latestChange(false)
            }
            .drawWithContent {
                // While lifted, the item is drawn by the menu instead, so it is never seen twice.
                if (!alive) {
                    recording.record { this@drawWithContent.drawContent() }
                    drawLayer(recording)
                }
            },
    ) { content() }

    val captured = session ?: return
    if (!alive) return
    val px = density.density
    val viewport = Rect(
        captured.viewport.left + insets.left, captured.viewport.top + insets.top,
        captured.viewport.right - insets.right, captured.viewport.bottom - insets.bottom,
    )
    val pickerScale = density.fontScale.coerceIn(MIN_PICKER_SCALE, MAX_PICKER_SCALE)
    val rowHeight = with(density) { Sizes.Control.LG.toPx() }
    val dividerHeight = with(density) { (Spacing.XSPlus * 2 + Sizes.Stroke.Thin).toPx() }
    val menuPadding = with(density) { Spacing.XSPlus.toPx() }
    val menuWidth = with(density) { Sizes.Layout.ContextMenuWidth.toPx() }
    val placement = remember(captured, viewport, kept, keptReactions, tailOnRight, px, pickerScale) {
        val requested = kept.size * rowHeight + kept.count { it.separatorBefore } * dividerHeight + menuPadding * 2
        placeContextMenu(
            captured.bounds, viewport, requested, menuWidth, keptReactions.isNotEmpty(), tailOnRight, px, pickerScale,
        )
    }
    val backdrop = LocalWindowBackdrop.current ?: LocalBackdrop.current
    val material = LocalMaterial.current.forMenus().over(backdrop)
    val colors = MaterialTheme.colorScheme
    val dim = if (colors.background.luminance() < DARK_LUMINANCE) DIM_DARK else DIM_LIGHT
    val scrim = AppTheme.colors.scrim
    var popupOrigin by remember { mutableStateOf<Offset?>(null) }
    Popup(
        popupPositionProvider = WholeWindowPosition,
        onDismissRequest = { latestChange(false) },
        properties = PopupProperties(
            focusable = expanded,
            dismissOnBackPress = expanded,
            dismissOnClickOutside = expanded,
            clippingEnabled = false,
        ),
    ) {
        Box(Modifier.fillMaxSize().onGloballyPositioned { popupOrigin = it.localToScreen(Offset.Zero) }) {
            Box(
                Modifier
                    .matchParentSize()
                    .drawWithContent {
                        drawContent()
                        drawRect(scrim.copy(alpha = dim * progress.value.coerceIn(0f, 1f)))
                    }
                    .clickable(interactionSource = null, indication = null) { latestChange(false) },
            )
            val origin = popupOrigin ?: return@Box
            fun Modifier.at(rect: Rect) = absoluteOffset {
                IntOffset((rect.left - origin.x).roundToInt(), (rect.top - origin.y).roundToInt())
            }
            val lifted = placement.preview
            Box(
                Modifier
                    .at(lifted)
                    .requiredSize(
                        with(density) { captured.bounds.width.toDp() },
                        with(density) { captured.bounds.height.toDp() },
                    )
                    .graphicsLayer {
                        val p = progress.value
                        translationX = (captured.bounds.left - lifted.left) * (1f - p)
                        translationY = (captured.bounds.top - lifted.top) * (1f - p)
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = 1f + (placement.previewScale - 1f) * p
                        scaleY = scaleX
                        this.shape = shape
                        clip = false
                        shadowElevation = LiftElevation.toPx() * p.coerceIn(0f, 1f)
                    }
                    .drawWithContent { drawLayer(recording) },
            )
            val menu = placement.menu
            Column(
                Modifier
                    .at(menu)
                    .requiredSize(with(density) { menu.width.toDp() }, with(density) { menu.height.toDp() })
                    .graphicsLayer {
                        alpha = progress.value.coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(if (tailOnRight) 1f else 0f, 0f)
                        scaleX = MENU_START_SCALE + (1f - MENU_START_SCALE) * progress.value
                        scaleY = scaleX
                    }
                    .material(
                        AppCorners.Menus.Dropdown,
                        material.fill(colors.surfaceVariant, MENU_WASH),
                        material,
                        backdrop,
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.XSPlus),
            ) {
                kept.forEach { action ->
                    if (action.separatorBefore) DropdownDivider()
                    DropdownItem(
                        text = action.title,
                        onClick = { if (action.enabled && expanded) close(action.onClick) },
                        icon = action.icon,
                        destructive = action.destructive,
                    )
                }
            }
            placement.reactions?.let { bar ->
                val hangFrom = if (tailOnRight) lifted.left - TAIL_OFFSET * px else lifted.right + TAIL_OFFSET * px
                val tailCenter = hangFrom - bar.left
                ReactionBar(
                    reactions = keptReactions,
                    tailOnRight = tailOnRight,
                    expanded = expanded,
                    onReaction = { reaction -> close { onReaction?.invoke(reaction) } },
                    selected = selectedReaction,
                    onMore = onMoreReactions?.let { more -> { close(more) } },
                    tailCenter = with(density) { tailCenter.toDp().value },
                    modifier = Modifier.at(bar).requiredWidth(with(density) { bar.width.toDp() }),
                )
            }
        }
    }
}

private data class LiftSource(val bounds: Rect, val viewport: Rect)

private fun IntSize.toSize() = androidx.compose.ui.geometry.Size(width.toFloat(), height.toFloat())

/** Where the lifted item, its menu and its reaction bar go, all in screen pixels. */
internal data class ContextPlacement(val preview: Rect, val menu: Rect, val reactions: Rect?, val previewScale: Float)

/**
 * Places a lifted item at [source] inside [viewport]: it grows a little, up to 15% or 26 dp more, but never so much
 * that the menu below or the bar above would not fit; the menu takes what height is left, at most 60% of it and
 * 520 dp; and the bar stands just above the item. With little room the bar is left out, so the actions stay reachable.
 */
internal fun placeContextMenu(
    source: Rect,
    viewport: Rect,
    requestedMenuHeight: Float,
    requestedMenuWidth: Float,
    reactions: Boolean,
    tailOnRight: Boolean,
    density: Float,
    pickerScale: Float = 1f,
): ContextPlacement {
    val area = viewport.deflate(EDGE * density)
    val width = area.width.coerceAtLeast(1f)
    val height = area.height.coerceAtLeast(1f)
    val requestedPicker = ReactionMotion.PickerHeight * density * pickerScale
    val showReactions = reactions && height >= requestedPicker + PICKER_ROOM * density
    val pickerHeight = if (showReactions) requestedPicker else 0f
    val pickerReserve = if (showReactions) pickerHeight + PICKER_GAP * density else 0f
    val menuGap = MENU_GAP * density
    val available = (height - pickerReserve - menuGap).coerceAtLeast(1f)
    val tailFloor = if (showReactions) (ReactionMotion.TailExtent - PICKER_GAP) * density else 0f
    val menuHeight = min(
        min(requestedMenuHeight, MAX_MENU_HEIGHT * density),
        min(available * MENU_SHARE, available - tailFloor).coerceAtLeast(1f),
    )
    val menuWidth = min(requestedMenuWidth, width)
    val edge = max(source.width, source.height).coerceAtLeast(1f)
    val liftScale = min(MAX_LIFT, (edge + LIFT_GROWTH * density) / edge)
    val previewScale = min(
        liftScale,
        min(
            (width - if (showReactions) TAIL_ROOM * density else 0f).coerceAtLeast(1f) / source.width.coerceAtLeast(1f),
            (height - pickerReserve - menuHeight - menuGap).coerceAtLeast(1f) / source.height.coerceAtLeast(1f),
        ),
    )
    val previewWidth = source.width * previewScale
    val previewHeight = source.height * previewScale
    val stackHeight = max(previewHeight, tailFloor)
    val left = (if (tailOnRight) source.right - previewWidth else source.left)
        .coerceIn(area.left, (area.right - previewWidth).coerceAtLeast(area.left))
    val top = source.top.coerceIn(
        area.top + pickerReserve,
        (area.bottom - menuHeight - menuGap - stackHeight).coerceAtLeast(area.top + pickerReserve),
    )
    val preview = Rect(left, top, left + previewWidth, top + previewHeight)
    val menuLeft = (if (tailOnRight) preview.right - menuWidth else preview.left)
        .coerceIn(area.left, (area.right - menuWidth).coerceAtLeast(area.left))
    val menuTop = preview.top + stackHeight + menuGap
    val menu = Rect(menuLeft, menuTop, menuLeft + menuWidth, menuTop + menuHeight)
    val bar = if (showReactions) {
        Rect(
            area.left, preview.top - PICKER_GAP * density - pickerHeight,
            area.right, preview.top - PICKER_GAP * density + ReactionMotion.TailExtent * density,
        )
    } else {
        null
    }
    return ContextPlacement(preview, menu, bar, previewScale)
}

/**
 * The bar of reactions: a pill and three bubbles of shrinking size trailing toward the item, all one piece of glass
 * (see [ReactionMotion] for how each part arrives). The largest bubble holds a button for more reactions.
 * [tailCenter] is where the bubbles hang, in dp from the bar's left edge.
 */
@Composable
private fun ReactionBar(
    reactions: List<Reaction>,
    tailOnRight: Boolean,
    expanded: Boolean,
    onReaction: (Reaction) -> Unit,
    selected: String?,
    onMore: (() -> Unit)?,
    tailCenter: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    val channels = ReactionMotion.Channel.entries
    var elapsed by remember { mutableLongStateOf(0L) }
    var entering by remember { mutableStateOf(true) }
    var initial by remember { mutableStateOf(FloatArray(channels.size)) }
    fun values(): FloatArray = FloatArray(channels.size) { index ->
        val p = ReactionMotion.value(channels[index], elapsed, entering)
        if (entering) initial[index] + (1f - initial[index]) * p else initial[index] * p
    }
    LaunchedEffect(expanded) {
        // Turning back starts each part from where it is.
        initial = values()
        entering = expanded
        elapsed = 0L
        val start = withFrameNanos { it }
        val duration = if (expanded) ReactionMotion.EnterDurationMillis else ReactionMotion.ExitRetentionMillis
        while (elapsed < duration * NANOS_PER_MILLI) elapsed = withFrameNanos { it } - start
    }
    val progress = values()
    fun at(channel: ReactionMotion.Channel) = progress[channel.ordinal]
    val scale = density.fontScale.coerceIn(MIN_PICKER_SCALE, MAX_PICKER_SCALE)
    val pillHeight = ReactionMotion.PickerHeight * scale
    val totalHeight = pillHeight + ReactionMotion.TailExtent
    val backdrop = LocalWindowBackdrop.current ?: LocalBackdrop.current
    val material = LocalMaterial.current.forMenus()
    BoxWithConstraints(modifier.fillMaxWidth().height(totalHeight.dp)) {
        val geometry = reactionGeometry(maxWidth.value, pillHeight, tailCenter, tailOnRight, progress)
        Box(
            Modifier
                .fillMaxSize()
                .liquidGlass(
                    lobes = {
                        with(density) {
                            fun circle(center: Offset, radius: Float) = LiquidLobe(
                                Rect(
                                    (center.x - radius).dp.toPx(), (center.y - radius).dp.toPx(),
                                    (center.x + radius).dp.toPx(), (center.y + radius).dp.toPx(),
                                ),
                            )
                            buildList {
                                val pill = geometry.pill
                                if (pill.width > 0f && pill.height > 0f) {
                                    add(
                                        LiquidLobe(
                                            Rect(
                                                pill.left.dp.toPx(), pill.top.dp.toPx(),
                                                pill.right.dp.toPx(), pill.bottom.dp.toPx(),
                                            ),
                                        ),
                                    )
                                }
                                if (geometry.emojiRadius > 0f) add(circle(geometry.emoji, geometry.emojiRadius))
                                if (geometry.mediumRadius > 0f) add(circle(geometry.medium, geometry.mediumRadius))
                                if (geometry.smallRadius > 0f) add(circle(geometry.small, geometry.smallRadius))
                            }
                        }
                    },
                    smoothing = { with(density) { geometry.smoothness.dp.toPx() } },
                    color = colors.surfaceContainerHigh,
                    material = material,
                    backdrop = backdrop,
                ),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(pillHeight.dp)
                .graphicsLayer {
                    val p = at(ReactionMotion.Channel.Content).coerceIn(0f, 1f)
                    alpha = p
                    val blur = (CONTENT_BLUR * (1f - p)).dp.toPx()
                    clip = blur > MIN_BLUR
                    renderEffect = if (blur > MIN_BLUR) blurOf(blur) else null
                }
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = (PILL_PADDING * scale).dp),
            horizontalArrangement = Arrangement.spacedBy((REACTION_GAP * scale).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            reactions.forEach { reaction ->
                val chosen = reaction.id == selected
                Box(
                    Modifier
                        .size((REACTION_CELL * scale).dp)
                        .background(
                            if (chosen) colors.primary.copy(alpha = Opacity.Light) else Color.Transparent,
                            AppCorners.Circle,
                        )
                        .semantics {
                            contentDescription = reaction.label
                            this.selected = chosen
                        }
                        .clickable(enabled = expanded, role = Role.Button) { onReaction(reaction) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        reaction.symbol,
                        fontSize = (REACTION_GLYPH * scale / density.fontScale).sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            Modifier
                .absoluteOffset {
                    IntOffset(
                        (geometry.emoji.x - EMOJI_RADIUS).dp.roundToPx(),
                        (geometry.emoji.y - EMOJI_RADIUS).dp.roundToPx(),
                    )
                }
                .size((EMOJI_RADIUS * 2).dp)
                .graphicsLayer {
                    val grow = at(ReactionMotion.Channel.EmojiSize)
                    scaleX = (HALF + HALF * grow).coerceAtLeast(0f)
                    scaleY = scaleX
                    alpha = at(ReactionMotion.Channel.EmojiAlpha).coerceIn(0f, 1f)
                    val blur = (CONTENT_BLUR * (1f - at(ReactionMotion.Channel.EmojiBlur)).coerceIn(0f, 1f)).dp.toPx()
                    clip = blur > MIN_BLUR
                    shape = AppCorners.Circle
                    renderEffect = if (blur > MIN_BLUR) blurOf(blur) else null
                }
                .then(
                    if (onMore != null) {
                        Modifier.clickable(enabled = expanded, role = Role.Button, onClick = onMore)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Add, contentDescription = null, size = Sizes.Icon.LG, tint = colors.onSurfaceVariant)
        }
    }
}

private fun blurOf(radius: Float): RenderEffect = BlurEffect(radius, radius, TileMode.Decal)

private data class ReactionGeometry(
    val pill: Rect,
    val emoji: Offset,
    val emojiRadius: Float,
    val medium: Offset,
    val mediumRadius: Float,
    val small: Offset,
    val smallRadius: Float,
    val smoothness: Float,
)

/**
 * The bar's shapes at one moment, in dp: the pill swells from a bubble beside the item to the bar's full width; the
 * largest bubble settles 14.3 dp below the pill, with a medium and a small one trailing from it at fixed angles,
 * mirrored when the tail hangs on the left.
 */
private fun reactionGeometry(width: Float, height: Float, x: Float, right: Boolean, p: FloatArray): ReactionGeometry {
    fun value(c: ReactionMotion.Channel) = p[c.ordinal]
    fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    val stage = value(ReactionMotion.Channel.StageSize).coerceAtLeast(0f)
    val pillWidth = (height * stage + (width - height) * value(ReactionMotion.Channel.Pill)).coerceIn(0f, width)
    val sourceX = x + if (right) TAIL_OFFSET else -TAIL_OFFSET
    val sourceY = height + PICKER_GAP
    val centerX = lerp(sourceX, width / 2f, value(ReactionMotion.Channel.Pill))
    val centerY = lerp(sourceY, height / 2f, value(ReactionMotion.Channel.Pill))
    val hang = height + EMOJI_DROP
    val emoji = Offset(
        lerp(sourceX, x, value(ReactionMotion.Channel.EmojiX)),
        lerp(sourceY, hang, value(ReactionMotion.Channel.EmojiY)),
    )
    // Both trailing bubbles first ride toward the largest one, then part from that shared path.
    val staged = Offset(
        lerp(sourceX, x, value(ReactionMotion.Channel.StageX)),
        lerp(sourceY, hang, value(ReactionMotion.Channel.StageY)),
    )
    val mediumAngle = (if (right) MEDIUM_ANGLE_RIGHT else MEDIUM_ANGLE_LEFT) * PI / 180.0
    val smallAngle = (if (right) SMALL_ANGLE_RIGHT else SMALL_ANGLE_LEFT) * PI / 180.0
    val mediumX = x + MEDIUM_REACH * cos(mediumAngle).toFloat()
    val mediumY = hang + MEDIUM_REACH * sin(mediumAngle).toFloat()
    val medium = Offset(
        lerp(staged.x, mediumX, value(ReactionMotion.Channel.MediumX)),
        lerp(staged.y, mediumY, value(ReactionMotion.Channel.MediumY)),
    )
    val small = Offset(
        lerp(staged.x, mediumX + SMALL_REACH * cos(smallAngle).toFloat(), value(ReactionMotion.Channel.SmallX)),
        lerp(staged.y, mediumY + SMALL_REACH * sin(smallAngle).toFloat(), value(ReactionMotion.Channel.SmallY)),
    )
    return ReactionGeometry(
        Rect(
            centerX - pillWidth / 2f, centerY - height * stage / 2f,
            centerX + pillWidth / 2f, centerY + height * stage / 2f,
        ),
        emoji, EMOJI_RADIUS * value(ReactionMotion.Channel.EmojiSize).coerceAtLeast(0f),
        medium, MEDIUM_RADIUS * value(ReactionMotion.Channel.TailSize).coerceAtLeast(0f),
        small, SMALL_RADIUS * value(ReactionMotion.Channel.TailSize).coerceAtLeast(0f),
        lerp(SMOOTHNESS_START, SMOOTHNESS_END, value(ReactionMotion.Channel.Smoothness)),
    )
}

/** Places a popup's window over the whole window it opens from. */
private object WholeWindowPosition : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset.Zero
}

private val LiftElevation = Sizes.Elevation.XL
private const val NANOS_PER_MILLI = 1_000_000L

// Springs: opening by damping 0.8 and a 0.32 s response; closing by 0.85, after an action in 0.35 s, else in 0.4 s.
private const val OPEN_DAMPING = 0.8f
private const val OPEN_STIFFNESS = 385.5314f
private const val CLOSE_DAMPING = 0.85f
private const val ACTION_STIFFNESS = 322.2728f
private const val DISMISS_STIFFNESS = 246.7401f

// The page's dim behind a lifted item: deeper in a dark theme, where a light dim would not read.
private const val DIM_DARK = 0.48f
private const val DIM_LIGHT = 0.2f
private const val DARK_LUMINANCE = 0.5f

/** The menu grows in from this share of its size. */
private const val MENU_START_SCALE = 0.2f

// Placement, in dp: the margin from the viewport's edge, the gaps above and below the item, the room the bar needs,
// the room its tail takes beside the item, and how far the lifted item may grow.
private const val EDGE = 8f
private const val PICKER_GAP = 5f
private const val PICKER_ROOM = 59f
private const val MENU_GAP = 8f
private const val TAIL_ROOM = 61f
private const val TAIL_OFFSET = 28f
private const val LIFT_GROWTH = 26f
private const val MAX_LIFT = 1.15f
private const val MAX_MENU_HEIGHT = 520f
private const val MENU_SHARE = 0.6f

// The bar's shapes, in dp: the bubbles' radii, where they hang, and how smoothly they join as they settle.
private const val EMOJI_RADIUS = 22f
private const val MEDIUM_RADIUS = 7.92f
private const val SMALL_RADIUS = 3.96f
private const val EMOJI_DROP = 14.3f
private const val MEDIUM_REACH = 23.584f
private const val SMALL_REACH = 14.96f
private const val MEDIUM_ANGLE_RIGHT = 124.0
private const val MEDIUM_ANGLE_LEFT = 56.0
private const val SMALL_ANGLE_RIGHT = 127.0
private const val SMALL_ANGLE_LEFT = 53.0
private const val SMOOTHNESS_START = 3.9f
private const val SMOOTHNESS_END = 1.66f

// The bar's contents, in dp before the font scale, and how blurred they start.
private const val PILL_PADDING = 10.12f
private const val REACTION_GAP = 5f
private const val REACTION_CELL = 44f
private const val REACTION_GLYPH = 28f
private const val CONTENT_BLUR = 3f
private const val MIN_BLUR = 0.01f
private const val HALF = 0.5f
private const val MIN_PICKER_SCALE = 0.88f
private const val MAX_PICKER_SCALE = 1.3f
