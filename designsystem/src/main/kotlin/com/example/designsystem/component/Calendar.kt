package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.menuSource
import com.example.designsystem.material.rememberMenuSource
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * A month of days. Tap a day to choose it: its circle pops in and the old one shrinks away. Swipe sideways or use the
 * arrows to change month; the grid slides in the direction of travel. Today is ringed. Days outside [allowed] are dimmed
 * and can't be chosen. Weeks start on the locale's first day.
 */
@Composable
fun Calendar(
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    allowed: (LocalDate) -> Boolean = { true },
    today: LocalDate = LocalDate.now(),
    previousLabel: String = "Previous month",
    nextLabel: String = "Next month",
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    val locale = Locale.getDefault()
    var month by rememberSaveable { mutableStateOf(YearMonth.from(selected ?: today)) }
    var forward by remember { mutableStateOf(true) }
    val firstDay = WeekFields.of(locale).firstDayOfWeek

    fun go(delta: Long) {
        forward = delta > 0
        haptics.select()
        month = month.plusMonths(delta)
    }

    // Days stay a comfortable size on wide screens: past this width the month no longer grows.
    Column(modifier.widthIn(max = CalendarMaxWidth), verticalArrangement = Arrangement.spacedBy(Spacing.SM)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedLabel(
                month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                MaterialTheme.typography.titleMedium.copy(color = colors.onSurface, fontWeight = TextWeight.Semibold),
                modifier = Modifier.weight(1f).padding(start = Spacing.XS),
                alignment = Alignment.CenterStart,
            )
            IconButton(Icons.Chevron, previousLabel, { go(-1) }, size = Sizes.Control.MD, iconSize = Sizes.Icon.MD, modifier = Modifier.graphicsLayer { rotationZ = 180f })
            IconButton(Icons.Chevron, nextLabel, { go(1) }, size = Sizes.Control.MD, iconSize = Sizes.Icon.MD)
        }
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val day = firstDay.plus(i.toLong())
                Text(
                    day.getDisplayName(TextStyle.NARROW, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        var dragged by remember { mutableFloatStateOf(0f) }
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val dir = if (forward) 1 else -1
                (slideInHorizontally(Motion.Soft.spec()) { it / 3 * dir } + fadeIn(Motion.fade(Duration.Short))) togetherWith
                    (slideOutHorizontally(Motion.Soft.spec()) { -it / 3 * dir } + fadeOut(Motion.fade(Duration.Instant)))
            },
            modifier = Modifier.pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (dragged < -SWIPE_PX * density) go(1) else if (dragged > SWIPE_PX * density) go(-1)
                    },
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                }
            },
            label = "calendarMonth",
        ) { shown ->
            MonthGrid(shown, firstDay, selected, today, allowed) {
                haptics.select()
                onSelect(it)
            }
        }
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    firstDay: DayOfWeek,
    selected: LocalDate?,
    today: LocalDate,
    allowed: (LocalDate) -> Boolean,
    onSelect: (LocalDate) -> Unit,
) {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val days = month.lengthOfMonth()
    // Always six rows, so the height never jumps between months.
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.XXS)) {
        for (week in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val n = week * 7 + col - lead + 1
                    Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (n in 1..days) {
                            val date = month.atDay(n)
                            Day(date, date == selected, date == today, allowed(date)) { onSelect(date) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Day(date: LocalDate, chosen: Boolean, isToday: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill by animateFloatAsState(if (chosen) 1f else 0f, Motion.Pop.spec(), label = "dayFill")
    val ink by animateColorAsState(
        when {
            chosen -> colors.onPrimary
            !enabled -> colors.onSurfaceVariant.copy(alpha = 0.35f)
            isToday -> colors.primary
            else -> colors.onSurface
        },
        Motion.fade(Duration.Short),
        label = "dayInk",
    )
    Box(
        Modifier
            .padding(Spacing.XXS)
            .fillMaxWidth()
            .aspectRatio(1f)
            .then(if (isToday && !chosen) Modifier.border(Sizes.Stroke.Thin, colors.primary.copy(alpha = 0.5f), AppCorners.Circle) else Modifier)
            .selectable(chosen, enabled = enabled, role = Role.RadioButton, interactionSource = null, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = MotionScale.Collapsed + (1f - MotionScale.Collapsed) * fill
                    scaleY = scaleX
                    alpha = fill.coerceIn(0f, 1f)
                }
                .background(colors.primary, AppCorners.Circle),
        )
        Text(
            date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = ink,
            fontWeight = if (chosen || isToday) TextWeight.Semibold else TextWeight.Regular,
        )
    }
}


/**
 * A field showing a chosen date that opens a [Calendar] in a popover grown out of the field. Choosing a day closes it.
 */
@Composable
fun DatePicker(
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    allowed: (LocalDate) -> Boolean = { true },
    format: (LocalDate) -> String = { it.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM)) },
) {
    val colors = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    val source = rememberMenuSource()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.XSPlus)) {
        label?.let { Text(it, style = MaterialTheme.typography.labelLarge, color = colors.onSurface, fontWeight = TextWeight.Medium) }
        Box {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(Sizes.Control.LG)
                    .menuSource(source)
                    .background(colors.secondaryContainer, AppCorners.Inputs.TextField)
                    .pressable(onClick = { open = true }, role = Role.DropdownList, pressedScale = MotionScale.PressLight)
                    .semantics { contentDescription = label ?: placeholder }
                    .padding(horizontal = Spacing.MD),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.SM),
            ) {
                Icon(Icons.Calendar, contentDescription = null, size = Sizes.Icon.MD, tint = colors.onSurfaceVariant)
                AnimatedLabel(
                    selected?.let(format) ?: placeholder,
                    MaterialTheme.typography.bodyMedium.copy(color = if (selected != null) colors.onSurface else colors.onSurfaceVariant),
                    modifier = Modifier.weight(1f),
                    alignment = Alignment.CenterStart,
                    animateSize = false,
                )
            }
            Popover(open, { open = false }, source = source) {
                Calendar(
                    selected = selected,
                    onSelect = {
                        onSelect(it)
                        open = false
                    },
                    allowed = allowed,
                )
            }
        }
    }
}

private const val SWIPE_PX = 48f
private val CalendarMaxWidth = 380.dp

