package com.example.designsystem.component

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.TonedInk
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.rememberBackdropTone
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val PLAIN_TOAST_MILLIS = Hold.Notice
private const val ACTION_TOAST_MILLIS = Hold.Long
private const val MAX_VISIBLE = 3
private const val EXIT_MILLIS = Duration.Brief
private const val SWIPE_DISMISS_FRACTION = 0.4f
private const val SWIPE_FLING_VELOCITY = 800f

/** Holds the toasts on screen. Create one at the app root and call [show] from anywhere below it. */
@Stable
class ToastState {
    internal val toasts = mutableStateListOf<ToastEntry>()
    private var nextId = 0L

    fun show(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        toasts += ToastEntry(nextId++, message, actionLabel, onAction)
        while (toasts.size > MAX_VISIBLE) toasts.removeAt(0)
    }

    internal fun remove(entry: ToastEntry) {
        toasts.remove(entry)
    }
}

internal data class ToastEntry(
    val id: Long,
    val message: String,
    val actionLabel: String?,
    val onAction: (() -> Unit)?,
)

/**
 * Draws the stack: new toasts spring in, older ones fall back and fade. In [material] they are glass over the page,
 * in whichever ink reads on what shows through; with none, or nothing recorded behind them, they are solid and
 * inverted to stand out.
 */
@Composable
fun ToastHost(state: ToastState, modifier: Modifier = Modifier, material: Material = LocalMaterial.current) {
    val shown = material.over()
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        val last = state.toasts.lastIndex
        state.toasts.forEachIndexed { index, entry ->
            key(entry.id) {
                ToastItem(entry, depth = last - index, material = shown, onFinished = { state.remove(entry) })
            }
        }
    }
}

@Composable
private fun ToastItem(entry: ToastEntry, depth: Int, material: Material, onFinished: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill = if (material.isNone) colors.onBackground else material.fill(colors.surfaceVariant, Opacity.Quiet)
    val tone = if (material.isNone) null else rememberBackdropTone()
    val appear = remember { Animatable(0f) }
    val stackDepth by animateFloatAsState(depth.toFloat(), Motion.Overlay.spec(), label = "toastDepth")
    val density = LocalDensity.current
    val stackStep = with(density) { Spacing.MDPlus.toPx() }
    val swipeLimit = with(density) { Sizes.Gesture.Threshold.toPx() }
    val swipe = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    var width by remember { mutableFloatStateOf(1f) }
    var rawSwipe by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, Motion.Toast.spec())
        delay(if (entry.actionLabel != null) ACTION_TOAST_MILLIS else PLAIN_TOAST_MILLIS)
        appear.animateTo(0f, tween(EXIT_MILLIS))
        onFinished()
    }
    ContentRow(
        firstLine = MaterialTheme.typography.labelLarge,
        modifier = Modifier
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .draggable(
                orientation = Orientation.Horizontal,
                enabled = depth == 0,
                state = rememberDraggableState { delta ->
                    rawSwipe += delta
                    val next = if (rawSwipe < 0f) rubberBand(rawSwipe, swipeLimit) else rawSwipe
                    coroutineScope.launch { swipe.snapTo(next) }
                },
                onDragStarted = { rawSwipe = swipe.value },
                onDragStopped = { velocity ->
                    if (swipe.value > width * SWIPE_DISMISS_FRACTION || velocity > SWIPE_FLING_VELOCITY) {
                        swipe.animateTo(width * 1.4f, tween(EXIT_MILLIS), velocity)
                        onFinished()
                    } else {
                        swipe.animateTo(0f, Motion.Overlay.spec(), velocity)
                    }
                },
            )
            .graphicsLayer {
                val visible = appear.value.coerceIn(0f, 1f)
                val depthScale = 1f - 0.05f * stackDepth
                val swipeFade = 1f - (swipe.value / width).coerceIn(0f, 1f)
                alpha = visible * swipeFade * (1f - 0.3f * stackDepth).coerceAtLeast(0f)
                translationX = swipe.value
                translationY = (1f - appear.value) * size.height - stackDepth * stackStep
                scaleX = (0.96f + 0.04f * appear.value) * depthScale
                scaleY = scaleX
            }
            .semantics { liveRegion = LiveRegionMode.Polite }
            // Glass needs no shadow: it reads by what shows through it. Solid toasts keep a soft one to lift them.
            .then(if (material.isNone) Modifier.shadow(Sizes.Elevation.MD, AppCorners.Floating.Toast) else Modifier)
            .material(AppCorners.Floating.Toast, fill, material, tone = tone)
            .padding(horizontal = Spacing.LG, vertical = Spacing.SMPlus),
        // The action is measured first and the message takes what is left, so a long message wraps instead of
        // pushing the action out.
        fill = false,
        spacing = Spacing.MD,
        trailing = if (entry.actionLabel != null && entry.onAction != null) {
            {
                TonedInk(tone) {
                    Text(
                        text = entry.actionLabel,
                        color = if (material.isNone) colors.background else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = TextWeight.Bold,
                        modifier = Modifier.pressable(
                            onClick = {
                                entry.onAction.invoke()
                                onFinished()
                            },
                        ),
                    )
                }
            }
        } else {
            null
        },
    ) {
        TonedInk(tone) {
            // Inside, so glass takes the ink chosen for what shows through.
            val ink = if (material.isNone) colors.background else MaterialTheme.colorScheme.onSurface
            Text(
                entry.message,
                color = ink,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = TextWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
