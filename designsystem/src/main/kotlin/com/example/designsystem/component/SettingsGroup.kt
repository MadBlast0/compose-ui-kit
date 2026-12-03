package com.example.designsystem.component

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.menuSource
import com.example.designsystem.material.over
import com.example.designsystem.material.rememberMenuSource
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlinx.coroutines.delay

private val HeaderTop = Spacing.XXL
private val HeaderBottom = Spacing.XSPlus
private val GroupGap = Spacing.LG
private val RowMinHeight = Sizes.Control.XL
private val RowHorizontalPadding = Spacing.LG
private val RowGap = Spacing.LG
private val RowVerticalPadding = Spacing.SM

// An inset grouped list: rows on a rounded card, a hairline between them that starts where their words start.
private val GroupShape = AppCorners.Lists.GroupedList
private val Hairline = Sizes.Stroke.Hairline
private const val DARK_LUMINANCE = 0.5f
private val BarHeight = Sizes.Indicator.Bar
private val BarGap = Spacing.XXS
private val LegendDot = Sizes.Indicator.Swatch

/**
 * A titled block of [SettingsRow]s in an inset grouped style: a quiet grey title, the rows together on one rounded
 * card with a hairline between each, starting where the rows' words start ([seamStart]). A row that is hidden, such
 * as one closing with its switch, takes no line. Every settings page shares this look.
 * Give it a [material] to float the card over a recorded page.
 */
@Composable
fun SettingsGroup(
    title: String?,
    modifier: Modifier = Modifier,
    seamStart: Dp = RowHorizontalPadding,
    /**
     * False for a group that is only segmented controls: they are already a filled track, so they sit straight on the
     * page under the title instead of a card inside a card.
     */
    card: Boolean = true,
    material: Material = Material.None,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val drawn = material.over()
    val dark = colors.background.luminance() < DARK_LUMINANCE
    val cardColor = drawn.fill(if (dark) colors.surfaceContainerHigh else colors.surfaceVariant)
    val line = colors.outlineVariant
    Column(modifier.fillMaxWidth()) {
        if (title != null) {
            Text(
                title,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .padding(start = RowHorizontalPadding, top = HeaderTop, bottom = HeaderBottom)
                    .semantics { heading() },
            )
        } else {
            Box(Modifier.height(GroupGap))
        }
        if (!card) {
            CompositionLocalProvider(LocalOnCard provides false) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
                    content()
                }
            }
            return@Column
        }
        val seams = remember { Seams() }
        Layout(
            content = content,
            modifier = Modifier
                .fillMaxWidth()
                .material(GroupShape, cardColor, drawn)
                .drawWithContent {
                    drawContent()
                    val start = seamStart.toPx()
                    seams.ys.forEach { y ->
                        drawLine(line, Offset(start, y), Offset(size.width, y), Hairline.toPx())
                    }
                },
        ) { measurables, constraints ->
            val loose = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
            val placeables = measurables.map { it.measure(loose) }
            var y = 0
            val ys = ArrayList<Float>()
            val shown = placeables.count { it.height > 0 }
            var seen = 0
            placeables.forEach { placeable ->
                y += placeable.height
                if (placeable.height > 0 && ++seen < shown) ys += y.toFloat()
            }
            seams.ys = ys
            layout(constraints.maxWidth, y) {
                var top = 0
                placeables.forEach { placeable ->
                    placeable.place(0, top)
                    top += placeable.height
                }
            }
        }
    }
}

/** False inside a [SettingsGroup] drawn without its card, so rows line up with the page rather than a card's inside. */
private val LocalOnCard = staticCompositionLocalOf { true }

/** Where a group's hairlines fall, written while it is measured and read while it is drawn. */
private class Seams {
    var ys: List<Float> = emptyList()
}

/**
 * A row that slides open and shut as [visible] changes, such as a strength that only one material has. Closed it
 * takes no height, so its group draws no line for it.
 */
@Composable
fun SettingsReveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(Motion.Reveal.spec()) + fadeIn(Motion.fade(Duration.Short)),
        exit = shrinkVertically(Motion.Reveal.spec()) + fadeOut(Motion.fade(Duration.Short)),
    ) { content() }
}

/**
 * One setting: a [label], an optional [description] under it, an optional [icon] before the label, and [trailing]
 * content such as a switch or a value at the end. A row with [onClick] highlights on press.
 *
 * The icon sits on the label's first line; the trailing content is centred on the whole row, as a control belongs to
 * the setting rather than to its first line. The label always gets the width the trailing content leaves, so long
 * labels wrap instead of running under a switch.
 */
@Composable
fun SettingsRow(
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    icon: IconAsset? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val press = if (onClick != null && enabled) {
        Modifier.highlightOnPress(RectangleShape, onClick)
    } else {
        Modifier
    }
    val labelStyle = MaterialTheme.typography.bodyLarge
    ContentRow(
        firstLine = labelStyle,
        modifier = modifier
            .fillMaxWidth()
            .then(press)
            .heightIn(min = RowMinHeight)
            .padding(horizontal = RowHorizontalPadding, vertical = RowVerticalPadding)
            .alpha(if (enabled) 1f else DISABLED_ALPHA),
        leading = if (icon != null) {
            { Icon(icon, contentDescription = null, size = Sizes.Icon.LG, tint = colors.onSurface) }
        } else {
            null
        },
        trailing = { Row(verticalAlignment = Alignment.CenterVertically, content = trailing) },
        spacing = RowGap,
        trailingAlignment = SideAlignment.Center,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(label, color = labelColor, style = labelStyle)
            description?.let {
                Text(it, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** A setting with a few named choices, which get the whole width under the label, or alone when the group's title says it. */
@Composable
fun SettingsChoiceRow(
    label: String?,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    // On a card the control keeps the card's inner margin; on the page it runs the page's width like the cards do,
    // with its name in line with the group's title.
    val onCard = LocalOnCard.current
    Column(
        modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (onCard) RowHorizontalPadding else Spacing.None,
                vertical = if (onCard) RowVerticalPadding else Spacing.None,
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.SM),
    ) {
        label?.let {
            Text(
                it,
                color = if (onCard) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                style = if (onCard) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = if (onCard) Spacing.None else RowHorizontalPadding),
            )
        }
        SegmentedControl(options, selected, onSelect, Modifier.fillMaxWidth())
    }
}

/** A part of [StorageBar]: its share of the whole, how solid it is drawn, and what it is called. */
data class StorageSlice(val fraction: Float, val alpha: Float, val label: String)

/** How the space is shared out, as one bar and a legend. */
@Composable
fun StorageBar(slices: List<StorageSlice>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.SM)) {
        Row(
            Modifier.fillMaxWidth().height(BarHeight).clip(AppCorners.Selection.ProgressTrack).background(colors.surfaceVariant),
            horizontalArrangement = Arrangement.spacedBy(BarGap),
        ) {
            slices.filter { it.fraction > 0f }.forEach { slice ->
                Box(
                    Modifier
                        .weight(slice.fraction)
                        .height(BarHeight)
                        .background(colors.onSurface.copy(alpha = slice.alpha)),
                )
            }
            val rest = 1f - slices.sumOf { it.fraction.toDouble() }.toFloat()
            if (rest > 0f) Box(Modifier.weight(rest))
        }
        slices.forEach { slice ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(LegendDot).background(colors.onSurface.copy(alpha = slice.alpha), AppCorners.Badges.Dot))
                Box(Modifier.width(Spacing.SM))
                Text(slice.label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/**
 * A setting with a few named choices, shown as one line: its name, then the current choice with a small chevron.
 * Tapping anywhere on the row opens a menu of the [options] from where the choice sits.
 */
@Composable
fun <T> SettingsMenuRow(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val opener = rememberMenuSource()
    var open by remember { mutableStateOf(false) }
    SettingsRow(label, modifier, description = description, onClick = { open = true }) {
        Box(Modifier.menuSource(opener)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    optionLabel(selected),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                val turn by animateFloatAsState(
                    if (open) MENU_CHEVRON_OPEN else MENU_CHEVRON_TURN,
                    Motion.Snappy.spec(),
                    label = "menuChevron",
                )
                Icon(
                    Icons.Chevron,
                    contentDescription = null,
                    modifier = Modifier.rotate(turn),
                    size = MenuChevron,
                    tint = colors.onSurfaceVariant,
                )
            }
            DropdownMenu(expanded = open, onDismiss = { open = false }, alignEnd = true, source = opener) {
                options.forEach { option ->
                    DropdownItem(
                        text = optionLabel(option),
                        onClick = {
                            onSelect(option)
                            open = false
                        },
                        checked = option == selected,
                    )
                }
            }
        }
    }
}

/**
 * A strength set with a slider: its name with the value at the far end, and the slider under them across the whole
 * row, so it is long enough to set finely. [onChange] runs as it moves, so what it changes follows the finger.
 */
@Composable
fun SettingsSliderRow(
    label: String,
    value: String,
    position: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onChangeFinished: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().padding(horizontal = RowHorizontalPadding, vertical = RowVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(SliderLabelGap),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                color = colors.onSurface,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(value, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        }
        Slider(position, onChange, label, Modifier.fillMaxWidth(), onChangeFinished)
    }
}

/**
 * Where a slider's thumb stands while the finger moves it, and for a moment after it lifts, so the thumb never springs
 * back to the old saved value before the new one is read back. [shown] is what the slider and its value text draw.
 */
@Stable
class SliderHold internal constructor() {
    /** The position under the finger, or the one just let go of, until the saved value has had time to arrive. */
    var held by mutableStateOf<Float?>(null)
        private set
    internal var released by mutableStateOf(false)

    fun move(position: Float) {
        held = position
        released = false
    }

    fun release() {
        released = true
    }

    fun shown(stored: Float): Float = held ?: stored

    internal fun settle() {
        held = null
        released = false
    }
}

/** A [SliderHold] that gives way to [stored] once the finger is up and [stored] has stopped changing for a moment. */
@Composable
fun rememberSliderHold(stored: Any?): SliderHold {
    val hold = remember { SliderHold() }
    LaunchedEffect(hold.released, stored) {
        if (hold.released) {
            delay(SLIDER_SETTLE_MS)
            hold.settle()
        }
    }
    return hold
}

private const val SLIDER_SETTLE_MS = Hold.Settle
private val SliderLabelGap = Spacing.XXS
private val MenuChevron = Sizes.Icon.SM
private const val MENU_CHEVRON_TURN = 90f
private const val MENU_CHEVRON_OPEN = 270f
