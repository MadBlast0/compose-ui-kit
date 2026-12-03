package com.example.designsystem.component

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val EdgeZone = Sizes.Gesture.EdgeZone
private val LiftOutset = Spacing.SM
private val LiftElevation = Sizes.Elevation.SM
private const val LIFT_SCALE = 0.02f
private const val MAX_AUTO_SCROLL_PER_FRAME = 22f
private const val LIFT_FILL_ALPHA = Opacity.Soft
private const val SETTLE_WAIT_MILLIS = Hold.Brief
private const val HANDLE_REST_ALPHA = Opacity.Scrim
private const val HANDLE_PILL_ALPHA = Opacity.Soft
private val HandleTouch = Sizes.Control.Default
private val HandleIcon = Sizes.Icon.Default

/**
 * A list reordered by dragging. Apply the `handle` modifier to the row's drag handle. Rows lift on grab, neighbours
 * slide aside on a spring, and the list scrolls when a row is held near its edge.
 *
 * While a row is held the list is reordered here, so it follows the finger frame by frame; [onMove] is called once,
 * from where the row started to where it was let go, when it is dropped. The list keeps that order until [items]
 * arrives in it.
 * [moveUpLabel] and [moveDownLabel] expose the same moves to screen readers. [longPressToDrag] also lets a long press
 * anywhere on the row pick it up. [leading] sits above the first row, and [header] above a row without moving with it.
 */
@Composable
fun <T> ReorderableList(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    moveUpLabel: String,
    moveDownLabel: String,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(Spacing.None),
    longPressToDrag: Boolean = false,
    leading: (@Composable LazyItemScope.() -> Unit)? = null,
    /** Drawn above a row; `previous` is the row above it as the list stands now, while dragging too. */
    header: (@Composable LazyItemScope.(item: T, index: Int, previous: T?) -> Unit)? = null,
    itemContent: @Composable LazyItemScope.(item: T, handle: Modifier, dragging: Boolean) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val latestMove by rememberUpdatedState(onMove)
    val latestCount by rememberUpdatedState(items.size)
    var draggingKey by remember { mutableStateOf<Any?>(null) }
    // Where the held row is drawn, from the top of the list's viewport, set by the finger alone; the list may
    // scroll or reorder under it without moving it.
    var dragTop by remember { mutableFloatStateOf(0f) }
    // The held row's place in the list as last laid out, kept for the frames it is out of view.
    var slotTop by remember { mutableFloatStateOf(0f) }
    var heldSize by remember { mutableIntStateOf(0) }
    // Once dropped, how far the row still sits from its place, easing to zero.
    var dropOffset by remember { mutableStateOf<Float?>(null) }
    // The layout a swap was made against: its offsets are stale until the swap has been laid out.
    var swappedIn by remember { mutableStateOf<LazyListLayoutInfo?>(null) }
    // The order on screen while a row is held, and after it is dropped until [items] catches up.
    var held by remember { mutableStateOf<List<T>?>(null) }
    var settling by remember { mutableStateOf(false) }
    val latestItems by rememberUpdatedState(items)
    val shown = held ?: items
    LaunchedEffect(items) { if (draggingKey == null) held = null }
    val edgeZone = with(LocalDensity.current) { EdgeZone.toPx() }
    val haptics = LocalHapticFeedback.current

    // A leading item shifts every list index by one, while callers count their own items from zero.
    val offsetIndex = if (leading != null) 1 else 0

    fun draggedInfo(): LazyListItemInfo? = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == draggingKey }

    fun lift(itemKey: Any) {
        if (settling) return
        val info = state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey } ?: return
        // A fling still running would carry the list away under the finger.
        coroutineScope.launch { state.stopScroll() }
        held = latestItems
        draggingKey = itemKey
        dragTop = info.offset.toFloat()
        slotTop = dragTop
        heldSize = info.size
        dropOffset = null
        swappedIn = null
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun drop() {
        val itemKey = draggingKey ?: return
        val order = held ?: return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        val from = latestItems.indexOfFirst { key(it) == itemKey }
        val to = order.indexOfFirst { key(it) == itemKey }
        if (from >= 0 && to >= 0 && from != to) latestMove(from, to)
        settling = true
        val start = dragTop - (draggedInfo()?.offset?.toFloat() ?: slotTop)
        dropOffset = start
        coroutineScope.launch {
            animate(start, 0f, animationSpec = Motion.Lift.spec()) { value, _ -> dropOffset = value }
            draggingKey = null
            dropOffset = null
            settling = false
            // Kept until the new order arrives, so the row never jumps back; given up if it never does.
            if (latestItems.map(key) == held?.map(key)) {
                held = null
            } else {
                delay(SETTLE_WAIT_MILLIS)
                if (draggingKey == null) held = null
            }
        }
    }

    fun abandon() {
        draggingKey = null
        dropOffset = null
        held = null
    }

    fun moveDragged(delta: Float) {
        if (dropOffset != null) return
        val layout = state.layoutInfo
        // Kept inside the list, where the edge scrolling runs at full speed, and back under the finger as it returns.
        val lowest = layout.viewportStartOffset.toFloat()
        dragTop = (dragTop + delta).coerceIn(lowest, maxOf(lowest, (layout.viewportEndOffset - heldSize).toFloat()))
        // Acting on a layout from before the last swap would move the wrong row.
        if (layout === swappedIn) return
        draggedInfo()?.let {
            slotTop = it.offset.toFloat()
            heldSize = it.size
        }
        val order = held ?: return
        // Counted from the order held here, so a swap still works while the row's own place is out of view.
        val from = order.indexOfFirst { key(it) == draggingKey }.takeIf { it >= 0 } ?: return
        val middle = (dragTop + heldSize / 2f).toInt()
        val target = layout.visibleItemsInfo.firstOrNull {
            it.key != draggingKey && it.index >= offsetIndex && middle in it.offset..(it.offset + it.size)
        } ?: return
        // A lazy list follows its first item when the order changes, which would scroll the list under the finger;
        // asked here, in the same layout as the swap, it stays put instead. Unlike a scroll, the request never
        // interrupts the edge scrolling below.
        state.requestScrollToItem(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        held = order.toMutableList().apply { add(target.index - offsetIndex, removeAt(from)) }
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        swappedIn = layout
    }

    LaunchedEffect(draggingKey) {
        while (draggingKey != null) {
            withFrameMillis { }
            if (dropOffset != null) continue
            val top = dragTop
            val bottom = top + heldSize
            val info = state.layoutInfo
            val overflow = when {
                top < info.viewportStartOffset + edgeZone -> top - (info.viewportStartOffset + edgeZone)
                bottom > info.viewportEndOffset - edgeZone -> bottom - (info.viewportEndOffset - edgeZone)
                else -> 0f
            }
            if (overflow != 0f) {
                // Faster the deeper into the edge, and applied at once rather than through a scroll that a swap's
                // position request could cancel. The row stays under the finger; the rows passing beneath it are
                // then checked for a swap.
                val speed = (overflow / edgeZone).coerceIn(-1f, 1f) * MAX_AUTO_SCROLL_PER_FRAME
                if (state.dispatchRawDelta(speed) != 0f) moveDragged(0f)
            }
        }
    }

    LazyColumn(modifier = modifier, state = state, contentPadding = contentPadding) {
        if (leading != null) item(key = "reorderable-leading") { leading() }
        itemsIndexed(shown, key = { _, item -> key(item) }) { index, item ->
            val itemKey = key(item)
            val dragging = itemKey == draggingKey
            // The held row stays composed while its place scrolls out of view, so the drag is never cut off.
            val pinnable = LocalPinnableContainer.current
            DisposableEffect(dragging, pinnable) {
                val pin = if (dragging) pinnable?.pin() else null
                onDispose { pin?.release() }
            }
            val lift by animateFloatAsState(if (dragging) 1f else 0f, Motion.Snappy.spec(), label = "rowLift")
            val handle = Modifier
                .pointerInput(itemKey) {
                    detectDragGestures(
                        onDragStart = { lift(itemKey) },
                        onDragEnd = { drop() },
                        onDragCancel = { abandon() },
                        onDrag = { change, amount ->
                            change.consume()
                            moveDragged(amount.y)
                        },
                    )
                }
                .semantics {
                    customActions = listOfNotNull(
                        if (index > 0) {
                            CustomAccessibilityAction(moveUpLabel) {
                                if (draggingKey == null) latestMove(index, index - 1)
                                true
                            }
                        } else {
                            null
                        },
                        if (index < latestCount - 1) {
                            CustomAccessibilityAction(moveDownLabel) {
                                if (draggingKey == null) latestMove(index, index + 1)
                                true
                            }
                        } else {
                            null
                        },
                    )
                }
            val pressToLift = if (longPressToDrag) {
                Modifier.pointerInput(itemKey) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { lift(itemKey) },
                        onDragEnd = { drop() },
                        onDragCancel = { abandon() },
                        onDrag = { change, amount ->
                            change.consume()
                            moveDragged(amount.y)
                        },
                    )
                }
            } else {
                Modifier
            }
            // The surface the list sits on, lifted a step, and solid, so the shadow under it never shows through.
            val colors = MaterialTheme.colorScheme
            val plate = colors.onSurface.copy(alpha = LIFT_FILL_ALPHA).compositeOver(colors.surface)
            Column(
                Modifier
                    .then(
                        if (dragging) {
                            Modifier
                        } else {
                            Modifier.animateItem(placementSpec = Motion.Reorder.spec<IntOffset>())
                        },
                    )
                    .zIndex(if (dragging) 1f else 0f),
            ) {
                header?.invoke(this@itemsIndexed, item, index, shown.getOrNull(index - 1))
                Box(
                    Modifier
                        .then(pressToLift)
                        .graphicsLayer {
                            translationY = when {
                                !dragging -> 0f
                                else -> dropOffset ?: (dragTop - (draggedInfo()?.offset?.toFloat() ?: slotTop))
                            }
                            val scale = 1f + LIFT_SCALE * lift
                            scaleX = scale
                            scaleY = scale
                        },
                ) {
                    // A rounded plate with a floating shadow, wider than the row so that, with the lift, the image sits
                    // as far in from the plate's edge as the title sits from the image.
                    if (lift > 0f) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .layout { measurable, constraints ->
                                    val out = LiftOutset.roundToPx()
                                    val placeable = measurable.measure(
                                        Constraints.fixed(constraints.maxWidth + out * 2, constraints.maxHeight),
                                    )
                                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-out, 0) }
                                }
                                .graphicsLayer {
                                    val shown = lift.coerceIn(0f, 1f)
                                    alpha = shown
                                    shape = AppCorners.Lists.ListItem
                                    clip = true
                                    shadowElevation = LiftElevation.toPx() * shown
                                }
                                .background(plate),
                        )
                    }
                    itemContent(item, handle, dragging)
                }
            }
        }
    }
}

/** The grip on a reorderable row: two faint lines that firm up while the row is held. */
@Composable
fun DragHandle(handle: Modifier, contentDescription: String, modifier: Modifier = Modifier, active: Boolean = false) {
    val alpha by animateFloatAsState(
        if (active) 1f else HANDLE_REST_ALPHA,
        Motion.Lift.spec(),
        label = "handleAlpha",
    )
    val pill by animateFloatAsState(if (active) 1f else 0f, Motion.Lift.spec(), label = "handlePill")
    val pillColor = MaterialTheme.colorScheme.onSurface.copy(alpha = HANDLE_PILL_ALPHA)
    Box(
        modifier
            .size(HandleTouch)
            .then(handle)
            .graphicsLayer {
                shape = AppCorners.Lists.ListItem
                clip = true
            }
            .background(pillColor.copy(alpha = pillColor.alpha * pill)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Drag,
            contentDescription = contentDescription,
            size = HandleIcon,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
        )
    }
}
