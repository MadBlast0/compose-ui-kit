package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.Stagger
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlinx.coroutines.delay
import kotlin.math.ceil

/**
 * Stars from 1 to [max]. Tap a star, or slide a finger along the row and the stars fill under it with a tick at each
 * one; the chosen star pops and those before it follow a beat apart. Tapping the current rating clears it.
 */
@Composable
fun Rating(
    value: Int,
    onValueChange: (Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    max: Int = 5,
    starSize: Dp = Sizes.Icon.XXL,
    readOnly: Boolean = false,
) {
    val haptics = rememberHaptics()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var width by remember { mutableIntStateOf(1) }
    var preview by remember { mutableStateOf<Int?>(null) }
    var popped by remember { mutableIntStateOf(0) }
    var popCount by remember { mutableIntStateOf(0) }
    val latestChange by rememberUpdatedState(onValueChange)
    val latestValue by rememberUpdatedState(value)
    val shown = preview ?: value

    fun starAt(x: Float): Int {
        val along = if (rtl) width - x else x
        return ceil(along / width * max).toInt().coerceIn(1, max)
    }

    fun hover(star: Int) {
        if (star != preview) {
            haptics.tick()
            preview = star
        }
    }

    fun commit(star: Int) {
        val next = if (star == latestValue && preview == null) 0 else star
        preview = null
        popped = next
        popCount++
        latestChange(next)
    }

    Row(
        modifier
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..max.toFloat(), max - 1)
                if (!readOnly) {
                    setProgress { target ->
                        latestChange(target.toInt().coerceIn(0, max))
                        true
                    }
                }
            }
            .then(
                if (readOnly) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(rtl, max) {
                            detectTapGestures { commit(starAt(it.x)) }
                        }
                        .pointerInput(rtl, max) {
                            detectHorizontalDragGestures(
                                onDragStart = { hover(starAt(it.x)) },
                                onDragEnd = { preview?.let { star -> commit(star) } },
                                onDragCancel = { preview = null },
                            ) { change, _ -> hover(starAt(change.position.x)) }
                        }
                },
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        for (star in 1..max) {
            Star(
                filled = star <= shown,
                previewing = preview != null && star <= shown,
                pop = if (star <= popped) popCount else 0,
                delayIndex = star - 1,
                size = starSize,
            )
        }
    }
}

@Composable
private fun Star(filled: Boolean, previewing: Boolean, pop: Int, delayIndex: Int, size: Dp) {
    val fill by animateFloatAsState(if (filled) 1f else 0f, Motion.Snappy.spec(), label = "starFill")
    val lift by animateFloatAsState(if (previewing) PREVIEW_SCALE else 1f, Motion.Snappy.spec(), label = "starLift")
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(pop) {
        if (pop == 0) return@LaunchedEffect
        delay(delayIndex * Stagger.Standard)
        bounce.snapTo(POP_SCALE)
        bounce.animateTo(1f, Motion.LikeBurst.spec())
    }
    val gold = AppTheme.colors.warning
    val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = EMPTY_ALPHA)
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                val s = lift * bounce.value
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Star, contentDescription = null, size = size, tint = empty)
        Icon(
            Icons.Star,
            contentDescription = null,
            size = size,
            tint = gold,
            filled = true,
            modifier = Modifier.graphicsLayer {
                alpha = fill
                scaleX = fill
                scaleY = fill
            },
        )
    }
}

private const val PREVIEW_SCALE = 1.12f
private const val POP_SCALE = 1.3f
private const val EMPTY_ALPHA = 0.45f
