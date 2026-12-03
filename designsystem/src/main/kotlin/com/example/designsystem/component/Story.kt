package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.Hold
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

private val SegmentHeight = Sizes.Stroke.Indicator
private val SegmentGap = Spacing.XS
private val SegmentShape = AppCorners.Selection.ProgressTrack
private const val TRACK_ALPHA = Opacity.Quiet

/** A tap this far in from the left goes back a page; anywhere else goes on. */
private const val BACK_ZONE = 0.3f

/** Held longer than this, a press pauses the story instead of turning the page. */
private const val HOLD_MS = Hold.Press

/**
 * A story told a page at a time, as in a stories viewer: a bar for each page across
 * the top fills as the page plays, the next page comes by itself after [Duration.StoryPage], a tap on the
 * right goes on and on the left goes back, and holding pauses. The last page stays until closed.
 *
 * @param content one page, drawn over [background] of that page; [ink] is the colour its bars and close button take.
 */
@Composable
fun Story(
    pageCount: Int,
    closeLabel: String,
    onClose: () -> Unit,
    background: (page: Int) -> Color,
    ink: (page: Int) -> Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(page: Int) -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    var playing by remember { mutableIntStateOf(-1) }
    LaunchedEffect(page, paused) {
        // A new page starts its bar from empty; a page resumed after a hold carries on where it was.
        if (playing != page) {
            playing = page
            progress.snapTo(0f)
        }
        if (paused) {
            progress.stop()
            return@LaunchedEffect
        }
        if (page == pageCount - 1) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        val left = ((1f - progress.value) * Duration.StoryPage).toInt()
        progress.animateTo(1f, tween(left, easing = Ease.Linear))
        page += 1
    }
    fun turn(to: Int) {
        val next = to.coerceIn(0, pageCount - 1)
        if (next == page) return
        page = next
        paused = false
    }
    Box(
        modifier
            .fillMaxSize()
            .background(background(page))
            .pointerInput(pageCount) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    paused = true
                    val up = waitForUpOrCancellation()
                    paused = false
                    // A quick tap turns the page; a hold only paused it.
                    if (up != null && up.uptimeMillis - down.uptimeMillis < HOLD_MS) {
                        turn(if (down.position.x < size.width * BACK_ZONE) page - 1 else page + 1)
                    }
                }
            },
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                fadeIn(tween(Duration.Standard)) togetherWith fadeOut(tween(Duration.Short))
            },
            label = "story-page",
        ) { shown ->
            Box(Modifier.fillMaxSize().background(background(shown))) { content(shown) }
        }
        Row(
            Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = Spacing.MD)
                .padding(top = Spacing.SM),
            horizontalArrangement = Arrangement.spacedBy(SegmentGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val color = ink(page)
            repeat(pageCount) { index ->
                val filled = when {
                    index < page -> 1f
                    index == page -> progress.value
                    else -> 0f
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(SegmentHeight)
                        .clip(SegmentShape)
                        .background(color.copy(alpha = TRACK_ALPHA)),
                ) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(filled).background(color))
                }
            }
            IconButton(Icons.Close, closeLabel, onClose)
        }
    }
}
