package com.example.designsystem.component

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlin.math.abs

/**
 * A volume control: a tall capsule that fills with white from the start as [value] (0 to 1) rises, a speaker icon at
 * its start that shows how loud it is. Tap or drag anywhere on it; while dragged it follows the finger rather than
 * [value] coming back, so a volume kept in coarse steps never stutters. The arrow keys step it by 5%.
 */
@Composable
fun VolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    val slop = LocalViewConfiguration.current.touchSlop
    val latestEnabled by rememberUpdatedState(enabled)
    val latestValue by rememberUpdatedState(value.coerceIn(0f, 1f))
    val latestChange by rememberUpdatedState(onValueChange)
    val latestFinished by rememberUpdatedState(onValueChangeFinished)
    var dragging by remember(enabled) { mutableStateOf(false) }
    var dragValue by remember(enabled) { mutableFloatStateOf(latestValue) }
    var focused by remember { mutableStateOf(false) }
    val shown = if (dragging) dragValue else latestValue
    val stretch = rememberTrackStretch()
    fun update(requested: Float): Boolean {
        val next = requested.coerceIn(0f, 1f)
        val previous = if (dragging) dragValue else latestValue
        if (next == previous) return false
        if (dragging) dragValue = next
        latestChange(next)
        return true
    }
    val icon = when {
        shown <= 0f -> Icons.Mute
        shown < HALF -> Icons.VolumeLow
        else -> Icons.VolumeHigh
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(TrackHeight)
            .alpha(if (enabled) 1f else Opacity.Disabled)
            .progressSemantics(shown, 0f..1f)
            .semantics {
                this.contentDescription = contentDescription
                if (!enabled) disabled()
                setProgress { requested ->
                    if (!latestEnabled || !requested.isFinite() || !update(requested)) {
                        false
                    } else {
                        latestFinished?.invoke()
                        true
                    }
                }
            }
            .onKeyEvent { event ->
                if (!latestEnabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val next = when (event.key) {
                    Key.DirectionLeft -> shown + if (ltr) -KEY_STEP else KEY_STEP
                    Key.DirectionRight -> shown + if (ltr) KEY_STEP else -KEY_STEP
                    Key.DirectionUp -> shown + KEY_STEP
                    Key.DirectionDown -> shown - KEY_STEP
                    Key.MoveHome -> 0f
                    Key.MoveEnd -> 1f
                    else -> return@onKeyEvent false
                }
                if (update(next)) latestFinished?.invoke()
                true
            }
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = enabled)
            .pointerInput(enabled, ltr) {
                if (!enabled) return@pointerInput
                fun at(x: Float) {
                    val fraction = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    update(if (ltr) fraction else 1f - fraction)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var moved = 0f
                    try {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (!dragging) {
                                    at(change.position.x)
                                    latestFinished?.invoke()
                                }
                                break
                            }
                            moved += abs(change.positionChange().x)
                            if (!dragging && moved > slop) {
                                dragValue = latestValue
                                dragging = true
                            }
                            if (dragging) {
                                change.consume()
                                at(change.position.x)
                                stretch.follow(change.position.x, size.width.toFloat())
                            }
                        }
                    } finally {
                        stretch.release()
                        if (dragging) {
                            if (latestEnabled) latestFinished?.invoke()
                            dragging = false
                        }
                    }
                }
            }
            .trackStretch(stretch)
            .clip(AppCorners.Circle)
            .drawBehind {
                drawRect(colors.surfaceVariant)
                val width = size.width * shown
                drawRect(Palette.White, Offset(if (ltr) 0f else size.width - width, 0f), Size(width, size.height))
            }
            .then(
                if (enabled && focused) {
                    Modifier.border(Sizes.Stroke.Medium, colors.primary, AppCorners.Circle)
                } else {
                    Modifier
                },
            ),
    ) {
        val place = IconPlace.align(Alignment.CenterStart)
        Icon(icon, null, size = Sizes.Icon.LG, tint = colors.onSurface, modifier = place)
        // The same icon in black over the white fill, so it reads on both halves.
        Box(
            Modifier.matchParentSize().drawWithContent {
                val width = size.width * shown
                clipRect(left = if (ltr) 0f else size.width - width, right = if (ltr) width else size.width) {
                    this@drawWithContent.drawContent()
                }
            },
        ) {
            Icon(icon, null, size = Sizes.Icon.LG, tint = Palette.Black, modifier = place)

        }
    }
}

private val TrackHeight = Sizes.Control.XXL
private val IconPlace = Modifier.padding(start = Spacing.MD)
private const val KEY_STEP = 0.05f
private const val HALF = 0.5f
