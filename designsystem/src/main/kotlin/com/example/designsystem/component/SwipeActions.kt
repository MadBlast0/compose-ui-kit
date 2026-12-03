package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// The circle plus a small gap, so revealed buttons sit as close together as the row's own.
private val ActionWidth = Sizes.Control.XXL
private val ActionCircle = Sizes.TouchTarget.Minimum
private val Overdrag = Sizes.Gesture.Overdrag
private const val FULL_SWIPE_FRACTION = 0.6f
private const val PROJECTION_SECONDS = 0.18f
private const val SLIDE_OUT_MILLIS = Duration.Brief
private const val AUTO_CLOSE_MILLIS = Hold.Long
private const val HIDDEN_ACTION_SCALE = MotionScale.Pop

@Immutable
data class SwipeAction(val icon: IconAsset, val label: String, val onClick: () -> Unit, val primary: Boolean = false)

/** Remembers which swiped row is open, so opening another closes it. One is shared by the whole app by default. */
@Stable
class SwipeCoordinator {
    internal var open by mutableStateOf<Any?>(null)
}

val LocalSwipeCoordinator = staticCompositionLocalOf { SwipeCoordinator() }

/**
 * Swipe a row left to reveal [actions] as round buttons that grow in as they are uncovered. The row follows the
 * finger, resists past its last stop and springs into place with a little bounce. It cannot be pulled the other way.
 *
 * Only one row is open at a time, an open row closes by itself after a few seconds, and tapping it closes it rather
 * than opening the item. With [fullSwipe], dragging far enough runs the last action.
 */
@Composable
fun SwipeActions(
    actions: List<SwipeAction>,
    modifier: Modifier = Modifier,
    fullSwipe: Boolean = false,
    containerColor: Color = Color.Transparent,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val actionWidth = with(density) { ActionWidth.toPx() }
    val overdrag = with(density) { Overdrag.toPx() }
    val openStop = -actionWidth * actions.size
    val coroutineScope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var rawOffset by remember { mutableFloatStateOf(0f) }
    var rowWidth by remember { mutableFloatStateOf(1f) }
    val haptics = rememberHaptics()
    val coordinator = LocalSwipeCoordinator.current
    val self = remember { Any() }
    val isOpen = coordinator.open === self

    fun settle(target: Float, velocity: Float = 0f) {
        rawOffset = target
        if (target < 0f) {
            coordinator.open = self
        } else if (coordinator.open === self) {
            coordinator.open = null
        }
        // Opening overshoots a little, which is the bounce. Closing settles without one.
        val spec = if (target < 0f) Motion.SwipeOpen.spec<Float>() else Motion.SwipeSettle.spec()
        coroutineScope.launch { offset.animateTo(target, spec, velocity) }
    }

    // Another row opened, or this one sat open too long.
    LaunchedEffect(isOpen, offset.targetValue) {
        if (offset.targetValue < 0f && !isOpen) settle(0f)
        if (isOpen) {
            delay(AUTO_CLOSE_MILLIS)
            settle(0f)
        }
    }

    fun displayed(raw: Float): Float = when {
        raw > 0f -> 0f
        raw < openStop && !fullSwipe -> openStop + rubberBand(raw - openStop, overdrag)
        else -> raw
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { rowWidth = it.width.toFloat().coerceAtLeast(1f) }
            .semantics {
                customActions = actions.map { action ->
                    CustomAccessibilityAction(action.label) {
                        action.onClick()
                        true
                    }
                }
            },
    ) {
        Row(
            Modifier
                .matchParentSize()
                // Rows may be see-through, so the buttons show only in the part the swipe has uncovered.
                .drawWithContent {
                    if (offset.value >= 0f) return@drawWithContent
                    if (rtl) {
                        clipRect(right = -offset.value) { this@drawWithContent.drawContent() }
                    } else {
                        clipRect(left = size.width + offset.value) { this@drawWithContent.drawContent() }
                    }
                },
            horizontalArrangement = Arrangement.End,
        ) {
            actions.forEachIndexed { index, action ->
                // Each button grows in as the swipe uncovers it, nearest the row first.
                val fromEnd = actions.size - index
                SwipeButton(
                    action = action,
                    reveal = { ((-offset.value - actionWidth * (fromEnd - 1)) / actionWidth).coerceIn(0f, 1f) },
                    wide = if (fullSwipe && index == actions.lastIndex) {
                        { maxOf(actionWidth, -offset.value - actionWidth * (actions.size - 1)) }
                    } else {
                        null
                    },
                    fill = if (action.primary) colors.primary else colors.secondaryContainer,
                    tint = if (action.primary) colors.onPrimary else colors.onSecondaryContainer,
                    onClick = {
                        action.onClick()
                        settle(0f)
                    },
                )
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(containerColor)
                .draggable(
                    orientation = Orientation.Horizontal,
                    reverseDirection = rtl,
                    state = rememberDraggableState { delta ->
                        val wasPast = fullSwipe && rawOffset < -rowWidth * FULL_SWIPE_FRACTION
                        rawOffset += delta
                        // Crossing the point where letting go runs the action is felt, either way.
                        if (fullSwipe && (rawOffset < -rowWidth * FULL_SWIPE_FRACTION) != wasPast) haptics.threshold()
                        val next = displayed(rawOffset)
                        coroutineScope.launch { offset.snapTo(next) }
                    },
                    onDragStarted = {
                        rawOffset = offset.value
                        coordinator.open = self
                    },
                    onDragStopped = { velocity ->
                        val signed = if (rtl) -velocity else velocity
                        val projected = offset.value + signed * PROJECTION_SECONDS
                        if (fullSwipe && rawOffset < -rowWidth * FULL_SWIPE_FRACTION) {
                            offset.animateTo(-rowWidth, tween(SLIDE_OUT_MILLIS, easing = Ease.Out))
                            actions.lastOrNull()?.onClick()
                            offset.snapTo(0f)
                            rawOffset = 0f
                            if (coordinator.open === self) coordinator.open = null
                        } else {
                            settle(if (projected < openStop / 2f) openStop else 0f, minOf(signed, 0f))
                        }
                    },
                ),
        ) {
            content()
            // While open, a tap anywhere on the row closes it instead of reaching the row.
            if (offset.targetValue < 0f) {
                Box(
                    Modifier
                        .matchParentSize()
                        .pointerInput(Unit) { detectTapGestures { settle(0f) } },
                )
            }
        }
    }
}

@Composable
private fun SwipeButton(
    action: SwipeAction,
    reveal: () -> Float,
    wide: (() -> Float)?,
    fill: Color,
    tint: Color,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    Box(
        Modifier
            .then(
                if (wide == null) {
                    Modifier.width(ActionWidth)
                } else {
                    Modifier.width(with(density) { wide().toDp() })
                },
            )
            .fillMaxHeight()
            .pressable(onClick, pressedScale = 0.9f)
            .semantics { contentDescription = action.label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(ActionCircle)
                .graphicsLayer {
                    val shown = reveal()
                    alpha = shown
                    val scale = HIDDEN_ACTION_SCALE + (1f - HIDDEN_ACTION_SCALE) * shown
                    scaleX = scale
                    scaleY = scale
                }
                .clip(AppCorners.Circle)
                .background(fill),
            contentAlignment = Alignment.Center,
        ) {
            Icon(action.icon, contentDescription = null, size = Sizes.Icon.Default, tint = tint)
        }
    }
}
