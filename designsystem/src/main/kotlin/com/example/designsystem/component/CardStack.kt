package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Which way a card left a [CardStack]. */
enum class SwipeDirection { Left, Right }

/** Holds what has been thrown from a [CardStack], so the last throw can be undone. */
class CardStackState internal constructor() {
    internal val thrown = mutableStateListOf<Pair<Int, SwipeDirection>>()
    internal var undoRequests by mutableIntStateOf(0)

    /** How many cards have left the stack. */
    val position: Int get() = thrown.size

    /** Whether a card can come back. */
    val canUndo: Boolean get() = thrown.isNotEmpty()

    /** Brings the last thrown card back, flying in from where it went. */
    fun undo() {
        if (thrown.isNotEmpty()) undoRequests++
    }
}

@Composable
fun rememberCardStackState(): CardStackState = remember { CardStackState() }

/**
 * A deck reviewed one card at a time. Drag the top card: it follows the finger and tilts, and the card under it rises
 * to take its place. Let go past a third of the width, or with a flick, and it is thrown off that side; otherwise it
 * springs back. [CardStackState.undo] brings the last one back. Two cards show behind the top one, stepped down.
 */
@Composable
fun <T> CardStack(
    items: List<T>,
    onSwiped: (T, SwipeDirection) -> Unit,
    modifier: Modifier = Modifier,
    state: CardStackState = rememberCardStackState(),
    card: @Composable BoxScope.(T) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var size by remember { mutableStateOf(IntSize.Zero) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var past by remember { mutableStateOf(false) }
    val top = state.position
    val progress = (abs(drag.value.x) / (size.width / 3f).coerceAtLeast(1f)).coerceIn(0f, 1f)

    // An undo flies the card back in from the side it left.
    androidx.compose.runtime.LaunchedEffect(state.undoRequests) {
        if (state.undoRequests == 0) return@LaunchedEffect
        val (_, direction) = state.thrown.removeAt(state.thrown.lastIndex)
        val side = if (direction == SwipeDirection.Right) 1f else -1f
        drag.snapTo(Offset(side * size.width * 1.4f, 0f))
        drag.animateTo(Offset.Zero, Motion.Bouncy.spec())
    }

    Box(modifier.onSizeChanged { size = it }, contentAlignment = Alignment.Center) {
        for (depth in VISIBLE - 1 downTo 0) {
            val index = top + depth
            if (index !in items.indices) continue
            key(index) {
                // Cards behind rise toward the front as the top one is dragged away.
                val step = (depth - progress).coerceAtLeast(0f)
                val lift by animateFloatAsState(step, Motion.Soft.spec(), label = "stackLift")
                val isTop = depth == 0
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val behind = if (isTop) 0f else lift
                            scaleX = 1f - SCALE_STEP * behind
                            scaleY = scaleX
                            translationY = behind * OFFSET_STEP * density
                            if (isTop) {
                                translationX = drag.value.x
                                translationY += drag.value.y
                                rotationZ = drag.value.x / size.width.coerceAtLeast(1) * MAX_TILT
                            }
                        }
                        .shadow(if (isTop) Sizes.Elevation.MD else Sizes.Elevation.XS, AppCorners.Cards.Large)
                        .clip(AppCorners.Cards.Large)
                        .then(
                            if (isTop) {
                                Modifier.pointerInput(index) {
                                    val tracker = VelocityTracker()
                                    detectDragGestures(
                                        onDragStart = { tracker.resetTracking(); past = false },
                                        onDragEnd = {
                                            val velocity = tracker.calculateVelocity().x
                                            val x = drag.value.x
                                            val throwIt = abs(x) > size.width / 3f || abs(velocity) > FLING_VELOCITY
                                            scope.launch {
                                                if (throwIt) {
                                                    val side = if ((if (abs(x) > size.width / 3f) x else velocity) > 0f) 1f else -1f
                                                    val direction = if (side > 0) SwipeDirection.Right else SwipeDirection.Left
                                                    drag.animateTo(
                                                        Offset(side * size.width * 1.5f, drag.value.y + velocity * 0.05f),
                                                        Motion.Toast.spec(),
                                                        initialVelocity = Offset(velocity, 0f),
                                                    )
                                                    state.thrown.add(index to direction)
                                                    drag.snapTo(Offset.Zero)
                                                    onSwiped(items[index], direction)
                                                } else {
                                                    drag.animateTo(Offset.Zero, Motion.Bouncy.spec())
                                                }
                                            }
                                        },
                                        onDragCancel = { scope.launch { drag.animateTo(Offset.Zero, Motion.Bouncy.spec()) } },
                                    ) { change, amount ->
                                        change.consume()
                                        tracker.addPosition(change.uptimeMillis, change.position)
                                        scope.launch { drag.snapTo(drag.value + amount) }
                                        val nowPast = abs(drag.value.x + amount.x) > size.width / 3f
                                        if (nowPast != past) {
                                            haptics.threshold()
                                            past = nowPast
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            },
                        ),
                ) { card(items[index]) }
            }
        }
    }
}

private const val VISIBLE = 3
private const val SCALE_STEP = 0.05f
private const val OFFSET_STEP = 12f
private const val MAX_TILT = 14f
private const val FLING_VELOCITY = 1600f
