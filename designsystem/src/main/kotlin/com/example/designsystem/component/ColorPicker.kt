package com.example.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.designsystem.icon.Icons
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlin.math.roundToInt

/** The words a [ColorPicker] shows, to translate. */
@Immutable
data class ColorPickerLabels(
    val grid: String = "Grid",
    val spectrum: String = "Spectrum",
    val sliders: String = "Sliders",
    val opacity: String = "Opacity",
    val close: String = "Close",
)

/**
 * A sheet for choosing a colour three ways: from a [ColorPickerLabels.grid] of shades, from a continuous spectrum
 * you can drag across, or by its red, green and blue. Under them, an opacity strip over a checkerboard, a preview of
 * the colour, and [swatches] to pick in one tap. Each change is reported through [onSelect] as it happens.
 */
@Composable
fun ColorPicker(
    visible: Boolean,
    selected: Color,
    onSelect: (Color) -> Unit,
    onDismiss: () -> Unit,
    title: String,
    labels: ColorPickerLabels = ColorPickerLabels(),
    swatches: List<Color> = DefaultSwatches,
) {
    var mode by remember { mutableIntStateOf(0) }
    var opacity by remember { mutableFloatStateOf(selected.alpha) }
    var color by remember { mutableStateOf(selected) }
    LaunchedEffect(visible) {
        if (visible) {
            mode = 0
            color = selected
            opacity = selected.alpha
        }
    }
    fun choose(next: Color) {
        color = next.copy(alpha = opacity)
        onSelect(color)
    }
    val colors = MaterialTheme.colorScheme
    val solid = color.copy(alpha = 1f)
    BottomSheet(visible = visible, onDismiss = onDismiss, scrollable = false) {
        Column(Modifier.fillMaxWidth().padding(bottom = Spacing.XL)) {
            Box(Modifier.fillMaxWidth().height(Sizes.Control.LG)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(
                    Icons.Close,
                    labels.close,
                    onClick = { dismiss() },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
            Spacer(Modifier.height(Spacing.SM))
            SegmentedControl(listOf(labels.grid, labels.spectrum, labels.sliders), mode, { mode = it })
            Spacer(Modifier.height(Spacing.MD))
            when (mode) {
                0 -> ShadeGrid(solid, ::choose)
                1 -> Spectrum(solid, ::choose)
                else -> ChannelSliders(solid, ::choose)
            }
            Spacer(Modifier.height(Spacing.MD))
            Text(
                labels.opacity.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
            Row(
                Modifier.padding(top = Spacing.XS, bottom = Spacing.MD),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.SMPlus),
            ) {
                OpacityStrip(opacity, solid, { next ->
                    opacity = next
                    color = color.copy(alpha = next)
                    onSelect(color)
                }, Modifier.weight(1f))
                Box(
                    Modifier
                        .background(colors.surfaceContainer, AppCorners.Badges.Small)
                        .padding(horizontal = Spacing.MD, vertical = Spacing.XSPlus),
                ) {
                    Text(
                        "${(opacity * PERCENT).roundToInt()}%",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurface,
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(Sizes.Stroke.Thin).background(colors.outlineVariant))
            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.LG),
                horizontalArrangement = Arrangement.spacedBy(Spacing.XL),
                verticalAlignment = Alignment.Top,
            ) {
                Box(Modifier.size(PreviewSize).clip(AppCorners.Cards.Compact).background(solid))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.MD)) {
                    swatches.chunked(SWATCHES_PER_ROW).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            row.forEach { swatch ->
                                Swatch(swatch, chosen = swatch.toArgb() == solid.toArgb()) { choose(swatch) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Twelve greys from white to black over nine rows of twelve hues, each row a step lighter. */
@Composable
private fun ShadeGrid(selected: Color, onSelect: (Color) -> Unit) {
    Column(Modifier.fillMaxWidth().height(GridHeight).clip(AppCorners.Cards.Compact)) {
        ShadeRows.forEach { row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                row.forEach { shade ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(shade)
                            .clickable { onSelect(shade) },
                    ) {
                        if (shade.toArgb() == selected.toArgb()) {
                            Box(Modifier.fillMaxSize().border(Sizes.Stroke.Thick, Palette.White))
                        }
                    }
                }
            }
        }
    }
}

/** Every hue across and every lightness down, from white at the top to black at the bottom. Drag to choose. */
@Composable
private fun Spectrum(selected: Color, onSelect: (Color) -> Unit) {
    val latest by rememberUpdatedState(onSelect)
    var picked by remember { mutableStateOf<Offset?>(null) }
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth().height(SpectrumHeight).clip(AppCorners.Cards.Compact)) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Brush.horizontalGradient(HueStops))
                    drawRect(Brush.verticalGradient(0f to Palette.White, HALF to Palette.Transparent))
                    drawRect(Brush.verticalGradient(HALF to Palette.Transparent, 1f to Palette.Black))
                }
                .pointerInput(Unit) {
                    fun pick(at: Offset) {
                        val x = (at.x / size.width).coerceIn(0f, 1f)
                        val y = (at.y / size.height).coerceIn(0f, 1f)
                        picked = Offset(x, y)
                        latest(Color.hsl((x * FULL_TURN).coerceAtMost(MAX_HUE), 1f, 1f - y))
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        pick(down.position)
                        do {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                change.consume()
                                pick(change.position)
                            }
                        } while (change.pressed)
                    }
                },
        )
        picked?.let { spot ->
            val ring = with(density) { KnobSize.toPx() }
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (spot.x * constraints.maxWidth - ring / 2f).roundToInt(),
                            (spot.y * constraints.maxHeight - ring / 2f).roundToInt(),
                        )
                    }
                    .size(KnobSize)
                    .border(Sizes.Stroke.Thick, Palette.White, AppCorners.Circle)
                    .background(selected, AppCorners.Circle),
            )
        }
    }
}

/** The colour's red, green and blue, each on its own slider. */
@Composable
private fun ChannelSliders(selected: Color, onSelect: (Color) -> Unit) {
    Column(Modifier.fillMaxWidth().height(SpectrumHeight), verticalArrangement = Arrangement.SpaceEvenly) {
        val channels = listOf("R" to selected.red, "G" to selected.green, "B" to selected.blue)
        channels.forEachIndexed { index, (name, value) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(Spacing.XL),
                )
                Slider(
                    value = value,
                    onValueChange = { next ->
                        onSelect(
                            when (index) {
                                0 -> selected.copy(red = next)
                                1 -> selected.copy(green = next)
                                else -> selected.copy(blue = next)
                            },
                        )
                    },
                    contentDescription = name,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** How see-through the colour is: the colour fading out over a checkerboard, with a round knob to drag. */
@Composable
private fun OpacityStrip(value: Float, color: Color, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val latest by rememberUpdatedState(onChange)
    val density = LocalDensity.current
    BoxWithConstraints(modifier.height(KnobSize)) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(AppCorners.Circle)
                .drawBehind {
                    val cell = Checker.toPx()
                    val columns = (size.width / cell).toInt() + 1
                    val rows = (size.height / cell).toInt() + 1
                    for (row in 0 until rows) {
                        for (column in 0 until columns) {
                            drawRect(
                                if ((row + column) % 2 == 0) Palette.White else Palette.Black,
                                topLeft = Offset(column * cell, row * cell),
                                size = Size(cell, cell),
                            )
                        }
                    }
                }
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0f), color)))
                .pointerInput(Unit) {
                    fun update(x: Float) = latest((x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        update(down.position.x)
                        do {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                change.consume()
                                update(change.position.x)
                            }
                        } while (change.pressed)
                    }
                },
        )
        val knob = with(density) { KnobSize.roundToPx() }
        Box(
            Modifier
                .offset { IntOffset(((constraints.maxWidth - knob) * value.coerceIn(0f, 1f)).roundToInt(), 0) }
                .size(KnobSize)
                .shadow(Sizes.Elevation.XS, AppCorners.Circle)
                .background(Palette.White, AppCorners.Circle),
        )
    }
}

@Composable
private fun Swatch(color: Color, chosen: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(SwatchSize)
            .clip(AppCorners.Circle)
            .background(color)
            .semantics { contentDescription = "#%06X".format(color.toArgb() and RGB) }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (chosen) Box(Modifier.size(SwatchRing).border(Sizes.Stroke.Medium, Palette.White, AppCorners.Circle))
    }
}

/** Twelve greys, then nine rows of twelve hues from deep to pale. */
private val ShadeRows: List<List<Color>> = buildList {
    add(List(GRID_COLUMNS) { Color.hsl(0f, 0f, 1f - it / (GRID_COLUMNS - 1f)) })
    for (row in 0 until GRID_ROWS - 1) {
        val lightness = DEEPEST + (PALEST - DEEPEST) * row / (GRID_ROWS - 2f)
        add(List(GRID_COLUMNS) { Color.hsl((it * FULL_TURN / GRID_COLUMNS + HUE_SHIFT) % FULL_TURN, 1f, lightness) })
    }
}

/** Nine bright hues around the wheel, as a default row of swatches. */
private val DefaultSwatches: List<Color> = List(DEFAULT_SWATCHES) {
    Color.hsl(it * FULL_TURN / DEFAULT_SWATCHES, SWATCH_SATURATION, SWATCH_LIGHTNESS)
}

private val HueStops: List<Color> = List(HUE_STOPS) {
    Color.hsl((it * FULL_TURN / (HUE_STOPS - 1)).coerceAtMost(MAX_HUE), 1f, HALF)
}

private val GridHeight = 296.dp
private val SpectrumHeight = 224.dp
private val PreviewSize = 75.dp
private val KnobSize = Sizes.Control.MD - Spacing.XXS
private val SwatchSize = Sizes.Control.SM - Spacing.XXS
private val SwatchRing = SwatchSize - Spacing.SM
private val Checker = Spacing.SM

private const val GRID_COLUMNS = 12
private const val GRID_ROWS = 10
private const val DEEPEST = 0.15f
private const val PALEST = 0.9f
private const val HUE_SHIFT = 195f
private const val FULL_TURN = 360f
private const val MAX_HUE = 359.99f
private const val HUE_STOPS = 13
private const val HALF = 0.5f
private const val PERCENT = 100f
private const val SWATCHES_PER_ROW = 5
private const val DEFAULT_SWATCHES = 9
private const val SWATCH_SATURATION = 0.8f
private const val SWATCH_LIGHTNESS = 0.55f
private const val RGB = 0xFFFFFF
