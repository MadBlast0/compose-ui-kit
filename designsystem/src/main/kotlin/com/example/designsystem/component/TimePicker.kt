package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs

/**
 * A time chosen on wheels: hours and minutes that spin with momentum and settle on a value, ticking as each one
 * passes the middle. Rows away from the middle shrink, fade and tilt back, as on a drum. [minuteStep] thins the minutes.
 */
@Composable
fun TimePicker(
    hour: Int,
    minute: Int,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    use24Hour: Boolean = true,
    minuteStep: Int = 1,
    hourLabel: String = "Hour",
    minuteLabel: String = "Minute",
) {
    val colors = MaterialTheme.colorScheme
    val latest by rememberUpdatedState(onTimeChange)
    val latestHour by rememberUpdatedState(hour)
    val latestMinute by rememberUpdatedState(minute)
    val hours = if (use24Hour) (0..23).toList() else (1..12).toList()
    val minutes = (0 until 60 step minuteStep).toList()
    Box(modifier.height(RowHeight * VISIBLE_ROWS), contentAlignment = Alignment.Center) {
        // The band the chosen row sits in.
        Box(Modifier.fillMaxWidth().height(RowHeight).background(colors.surfaceVariant, AppCorners.Inputs.TextField))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.XS), verticalAlignment = Alignment.CenterVertically) {
            Wheel(
                values = hours,
                selected = if (use24Hour) hour else ((hour + 11) % 12 + 1),
                label = hourLabel,
                format = { if (use24Hour) "%02d".format(it) else it.toString() },
            ) { h ->
                val next = if (use24Hour) h else (h % 12) + if (latestHour >= 12) 12 else 0
                latest(next, latestMinute)
            }
            Text(":", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface, fontWeight = TextWeight.Semibold)
            Wheel(values = minutes, selected = minute - minute % minuteStep, label = minuteLabel, format = { "%02d".format(it) }) { m ->
                latest(latestHour, m)
            }
            if (!use24Hour) {
                Wheel(values = listOf(0, 1), selected = if (hour >= 12) 1 else 0, label = "AM/PM", format = { if (it == 0) "AM" else "PM" }) { pm ->
                    val base = latestHour % 12
                    latest(base + if (pm == 1) 12 else 0, latestMinute)
                }
            }
        }
    }
}

@Composable
private fun Wheel(values: List<Int>, selected: Int, label: String, format: (Int) -> String, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val start = values.indexOf(selected).coerceAtLeast(0)
    val state = rememberLazyListState(start)
    val fling = rememberSnapFlingBehavior(state)
    val pick by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selected)
    // The row in the middle band: the scroll anchor, or the next row once the anchor is more than half gone.
    val centre by remember {
        derivedStateOf {
            val row = state.layoutInfo.visibleItemsInfo.firstOrNull()?.size?.takeIf { it > 0 } ?: 1
            (state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > row / 2) 1 else 0).coerceIn(0, values.lastIndex)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { centre }.distinctUntilChanged().collect { if (state.isScrollInProgress) haptics.tick() }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.distinctUntilChanged().collect { scrolling ->
            if (!scrolling) values.getOrNull(centre)?.let { if (it != current) pick(it) }
        }
    }
    LaunchedEffect(selected) {
        val i = values.indexOf(selected)
        if (i >= 0 && !state.isScrollInProgress && state.firstVisibleItemIndex != i) state.animateScrollToItem(i)
    }
    LazyColumn(
        state = state,
        flingBehavior = fling,
        contentPadding = PaddingValues(vertical = RowHeight * (VISIBLE_ROWS / 2)),
        modifier = Modifier
            .width(WheelWidth)
            .height(RowHeight * VISIBLE_ROWS)
            .semantics { contentDescription = "$label ${format(selected)}" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        items(values.size) { i ->
            Text(
                format(values[i]),
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                color = colors.onSurface,
                fontWeight = TextWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .height(RowHeight)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val info = state.layoutInfo
                        val item = info.visibleItemsInfo.firstOrNull { it.index == i }
                        if (item != null) {
                            val viewportCentre = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                            val away = ((item.offset + item.size / 2f) - viewportCentre) / item.size
                            val d = abs(away).coerceAtMost(3f)
                            alpha = 1f - d * 0.3f
                            scaleX = 1f - d * 0.1f
                            scaleY = scaleX
                            rotationX = -away * 18f
                        }
                    }
                    .wrapContentHeight(Alignment.CenterVertically),
            )
        }
    }
}


private val RowHeight: Dp = 40.dp
private val WheelWidth: Dp = 64.dp
private const val VISIBLE_ROWS = 5
