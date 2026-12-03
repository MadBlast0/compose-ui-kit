package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.IntOffset
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Two images, one over the other, with a divider to drag across and see what changed. Tapping anywhere glides the
 * divider there; the handle swells while held, and each end ticks. [beforeLabel] and [afterLabel] sit in the corners
 * and fade as the divider covers them.
 */
@Composable
fun ImageCompare(
    before: ImageBitmap,
    after: ImageBitmap,
    contentDescription: String,
    modifier: Modifier = Modifier,
    beforeLabel: String? = null,
    afterLabel: String? = null,
) {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val split = remember { Animatable(0.5f) }
    var width by remember { mutableFloatStateOf(1f) }
    var held by remember { mutableStateOf(false) }
    val swell by animateFloatAsState(if (held) 1f else 0f, Motion.Snappy.spec(), label = "compareHandle")
    val shape = AppCorners.Cards.Standard
    val onMedia = AppTheme.colors.onMedia
    Box(
        modifier
            .clip(shape)
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(split.value, 0f..1f)
                setProgress { scope.launch { split.snapTo(it.coerceIn(0f, 1f)) }; true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    held = true
                    scope.launch { split.animateTo((down.position.x / width).coerceIn(0f, 1f), Motion.Snappy.spec()) }
                    var atEnd = false
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        val to = (change.position.x / width).coerceIn(0f, 1f)
                        val nowEnd = to <= 0f || to >= 1f
                        if (nowEnd && !atEnd) haptics.tick()
                        atEnd = nowEnd
                        scope.launch { split.snapTo(to) }
                    }
                    held = false
                }
            },
    ) {
        Image(after, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Image(
            before,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent { clipRect(right = size.width * split.value) { this@drawWithContent.drawContent() } },
        )
        beforeLabel?.let { Tag(it, Alignment.TopStart, alpha = ((split.value - 0.15f) / 0.15f).coerceIn(0f, 1f)) }
        afterLabel?.let { Tag(it, Alignment.TopEnd, alpha = ((0.85f - split.value) / 0.15f).coerceIn(0f, 1f)) }
        // The divider and its handle.
        Box(
            Modifier
                .fillMaxHeight()
                .width(Sizes.Stroke.Medium)
                .offset { IntOffset((split.value * width - Sizes.Stroke.Medium.toPx() / 2f).roundToInt(), 0) }
                .background(onMedia),
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((split.value * width - Sizes.Control.MD.toPx() / 2f).roundToInt(), 0) }
                .size(Sizes.Control.MD)
                .graphicsLayer {
                    scaleX = 1f + 0.15f * swell
                    scaleY = scaleX
                }
                .shadow(Sizes.Elevation.SM, AppCorners.Circle)
                .background(Palette.White, AppCorners.Circle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Adjust, contentDescription = null, size = Sizes.Icon.SM, tint = Palette.Black)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Tag(text: String, where: Alignment, alpha: Float) {
    Text(
        text,
        color = AppTheme.colors.onMedia,
        style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
        fontWeight = TextWeight.Semibold,
        modifier = Modifier
            .align(where)
            .padding(Spacing.MD)
            .graphicsLayer { this.alpha = alpha }
            .background(AppTheme.colors.scrim.copy(alpha = 0.45f), AppCorners.Capsule)
            .padding(horizontal = Spacing.SMPlus, vertical = Spacing.XS),
    )
}
