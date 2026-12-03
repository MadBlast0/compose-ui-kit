package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.Stagger
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay

/** One thing that happened. */
data class TimelineEvent(val title: String, val time: String, val detail: String? = null, val icon: IconAsset? = null, val tint: Color? = null)

/** A day's worth of [events], newest first. */
data class TimelineDay(val label: String, val events: List<TimelineEvent>)

/**
 * What happened, newest first, grouped under each day. Each event hangs off a thin rail by a dot or its icon, with the
 * time on the right; events rise in one after another the first time they show.
 */
@Composable
fun Timeline(days: List<TimelineDay>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    var order = 0
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.LG)) {
        days.forEach { day ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.XS)) {
                Text(
                    day.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    fontWeight = TextWeight.Semibold,
                    modifier = Modifier.padding(bottom = Spacing.XS),
                )
                day.events.forEachIndexed { i, event ->
                    EventRow(event, first = i == 0, last = i == day.events.lastIndex, order = order++)
                }
            }
        }
    }
}

@Composable
private fun EventRow(event: TimelineEvent, first: Boolean, last: Boolean, order: Int) {
    val colors = MaterialTheme.colorScheme
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(order * Stagger.Standard)
        rise.animateTo(1f, Motion.StoryReveal.spec())
    }
    val mark = Sizes.Control.XS
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .graphicsLayer {
                alpha = rise.value.coerceIn(0f, 1f)
                translationY = (1f - rise.value) * Spacing.SM.toPx()
            },
    ) {
        // The rail: a line through every mark, broken only above the first and below the last of the day.
        Box(Modifier.width(mark).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(Sizes.Stroke.Medium).height(Spacing.XS).background(if (first) Color.Transparent else colors.outlineVariant))
                Box(Modifier.size(mark).background(event.tint?.copy(alpha = 0.16f) ?: colors.surfaceVariant, AppCorners.Circle), contentAlignment = Alignment.Center) {
                    if (event.icon != null) {
                        Icon(event.icon, contentDescription = null, size = Sizes.Icon.XS, tint = event.tint ?: colors.onSurface)
                    } else {
                        Box(Modifier.size(Sizes.Indicator.Dot).background(event.tint ?: colors.primary, AppCorners.Circle))
                    }
                }
                Box(Modifier.width(Sizes.Stroke.Medium).weight(1f).background(if (last) Color.Transparent else colors.outlineVariant))
            }
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = Spacing.MD, top = Spacing.XS + Spacing.XXS, bottom = if (last) Spacing.None else Spacing.LG),
            verticalArrangement = Arrangement.spacedBy(Spacing.XXS),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                    fontWeight = TextWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    event.time,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(start = Spacing.SM),
                )
            }
            event.detail?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}
