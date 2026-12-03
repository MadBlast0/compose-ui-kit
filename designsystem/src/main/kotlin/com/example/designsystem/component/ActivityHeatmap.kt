package com.example.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.Stagger
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle as NameStyle

private val MinCell = Sizes.Chart.CellMin
private val MaxCell = Sizes.Chart.CellMax
private val CellGap = Sizes.Chart.CellGap
private val CellRadius = Radii.XS
private val Ring = Sizes.Stroke.Regular
private val DayLabels = Sizes.Chart.DayLabelWidth
private val MonthLabels = Sizes.Chart.MonthLabelHeight

/** Month names closer than this many weeks would run into each other, so the earlier one gives way. */
private const val MONTH_MIN_WEEKS = 3
private const val DAYS_A_WEEK = 7
private const val LEVELS = 4

/** The wave in takes at most this long, however many weeks there are. */
private const val WAVE_MILLIS_CAP = Duration.Slower
private const val WAVE_MILLIS_PER_WEEK = Stagger.Tight.toInt()
private const val WAVE_SPAN = 4f
private val LevelAlpha = floatArrayOf(0f, 0.28f, 0.52f, 0.76f, 1f)

@Immutable
data class HeatDay(val date: LocalDate, val count: Int)

/**
 * A day-by-day grid: weeks as columns and weekdays as rows, each square tinted by
 * how busy that day was (four levels from quarters of the busiest day). Every other weekday is named down the side and
 * each month along the top, in the person's language. Cells size themselves between 9 and 15 dp to fill the width,
 * and scroll from the newest week when they cannot. The grid waves in once; tapping a day shows it in the line above,
 * and tapping it again lets go.
 */
@Composable
fun ActivityHeatmap(
    days: List<HeatDay>,
    summary: String,
    describe: (HeatDay) -> String,
    lessLabel: String,
    moreLabel: String,
    modifier: Modifier = Modifier,
    weekStartsOn: DayOfWeek = DayOfWeek.MONDAY,
) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    if (days.isEmpty()) return
    val first = days.first().date
    val offset = ((first.dayOfWeek.value - weekStartsOn.value) + DAYS_A_WEEK) % DAYS_A_WEEK
    val weeks = (offset + days.size + DAYS_A_WEEK - 1) / DAYS_A_WEEK
    val busiest = days.maxOf { it.count }.coerceAtLeast(1)
    fun level(count: Int): Int = if (count <= 0) 0 else ((count * LEVELS + busiest - 1) / busiest).coerceIn(1, LEVELS)
    fun tint(level: Int): Color =
        if (level == 0) colors.surfaceVariant else colors.onSurface.copy(alpha = LevelAlpha[level])
    var picked by remember(days) { mutableStateOf<HeatDay?>(null) }
    val wave = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        wave.animateTo(1f, Motion.fade((weeks * WAVE_MILLIS_PER_WEEK).coerceAtMost(WAVE_MILLIS_CAP)))
    }
    Column(modifier.fillMaxWidth()) {
        AnimatedLabel(
            picked?.let(describe) ?: summary,
            style = MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant),
            alignment = Alignment.CenterStart,
        )
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = Spacing.SM)) {
            val fit = (maxWidth - DayLabels - CellGap * (weeks - 1)) / weeks
            val cell = fit.coerceIn(MinCell, MaxCell)
            val width = cell * weeks + CellGap * (weeks - 1)
            val height = cell * DAYS_A_WEEK + CellGap * (DAYS_A_WEEK - 1)
            val labelStyle = MaterialTheme.typography.labelSmall
            val scroll = rememberScrollState()
            LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            Row {
                Column(
                    Modifier.width(DayLabels).padding(top = MonthLabels).clearAndSetSemantics {},
                    verticalArrangement = Arrangement.spacedBy(CellGap),
                ) {
                    repeat(DAYS_A_WEEK) { row ->
                        Box(Modifier.height(cell), contentAlignment = Alignment.CenterStart) {
                            if (row % 2 == 0) {
                                Text(
                                    weekStartsOn.plus(
                                        row.toLong(),
                                    ).getDisplayName(NameStyle.SHORT, locale),
                                    style = labelStyle,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.wrapContentHeight(unbounded = true),
                                )
                            }
                        }
                    }
                }
                Box(Modifier.horizontalScroll(scroll)) {
                    Column {
                        Box(Modifier.size(width, MonthLabels).clearAndSetSemantics {}) {
                            monthStarts(days, offset, weeks).forEach { (column, month) ->
                                Text(
                                    month.getDisplayName(NameStyle.SHORT, locale),
                                    style = labelStyle,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.offset(x = (cell + CellGap) * column),
                                )
                            }
                        }
                        Canvas(
                            Modifier
                                .size(width, height)
                                .semantics { contentDescription = summary }
                                .pointerInput(days, cell) {
                                    detectTapGestures { tap ->
                                        val step = (cell + CellGap).toPx()
                                        val column = (tap.x / step).toInt()
                                        val row = (tap.y / step).toInt()
                                        val index = column * DAYS_A_WEEK + row - offset
                                        val day = days.getOrNull(index)
                                        picked = if (day == null || day == picked) null else day
                                    }
                                },
                        ) {
                            val size = cell.toPx()
                            val step = (cell + CellGap).toPx()
                            val radius = CornerRadius(CellRadius.toPx())
                            days.forEachIndexed { index, day ->
                                val slot = index + offset
                                val column = slot / DAYS_A_WEEK
                                val row = slot % DAYS_A_WEEK
                                val shown = ((wave.value * (weeks + WAVE_SPAN) - column) / WAVE_SPAN).coerceIn(0f, 1f)
                                val topLeft = Offset(column * step, row * step)
                                val tint = tint(level(day.count))
                                drawRoundRect(tint.copy(alpha = tint.alpha * shown), topLeft, Size(size, size), radius)
                                if (day == picked) {
                                    drawRoundRect(
                                        colors.onSurface,
                                        topLeft,
                                        Size(size, size),
                                        radius,
                                        style = Stroke(Ring.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = Spacing.SM),
            horizontalArrangement = Arrangement.spacedBy(CellGap, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(lessLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            (0..LEVELS).forEach { level ->
                Box(Modifier.size(MinCell).background(tint(level), AppCorners.Dashboard.GridCell))
            }
            Text(moreLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}

/**
 * Where each month's name goes along the top: the week column holding its first day, with the first column named
 * after the month it opens in. A name too close to the next one gives way to it, and none sits in the last column,
 * where it would be cut off.
 */
fun monthStarts(days: List<HeatDay>, offset: Int, weeks: Int): List<Pair<Int, Month>> {
    val starts = mutableListOf<Pair<Int, Month>>()
    for (column in 0 until weeks - 1) {
        val first = days.getOrNull((column * DAYS_A_WEEK - offset).coerceAtLeast(0)) ?: break
        if (starts.lastOrNull()?.second == first.date.month) continue
        if (starts.isNotEmpty() && column - starts.last().first < MONTH_MIN_WEEKS) starts.removeAt(starts.lastIndex)
        starts += column to first.date.month
    }
    return starts
}
