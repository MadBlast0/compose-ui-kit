package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.Icons
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.pressGlow
import com.example.designsystem.material.rememberPressGlow
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.launch

private val ChipHeight = Sizes.Control.SM
private val ChipIconGap = Spacing.XSPlus
private const val CHIP_MILLIS = Duration.Standard
private const val CHECK_MILLIS = Duration.Medium

/**
 * A toggle chip. A check slides in when selected. Solid by default; in a [material] it is clear glass, and tinted glass
 * in the theme's primary colour when selected.
 *
 * An optional [icon] sits at [iconPosition], either end of the label; the check, when selected, always leads.
 */
@Composable
fun Chip(
    label: String,
    selected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    material: Material = Material.None,
    icon: IconAsset? = null,
    iconPosition: IconPosition = IconPosition.Start,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val glow = rememberPressGlow(shown)
    val haptics = rememberHaptics()
    val background by animateColorAsState(
        when {
            shown.isNone -> if (selected) colors.primary else colors.secondaryContainer
            selected -> colors.primary.copy(alpha = TINTED_GLASS_ALPHA)
            else -> shown.fill(colors.surfaceVariant)
        },
        Motion.fade(CHIP_MILLIS),
        label = "chipBackground",
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSecondaryContainer,
        Motion.fade(CHIP_MILLIS),
        label = "chipContent",
    )
    val checkWidth by animateDpAsState(if (selected) Sizes.Icon.SM else Spacing.None, Motion.fade(CHECK_MILLIS), label = "chipCheck")
    val checkGap by animateDpAsState(if (selected) Spacing.XSPlus else Spacing.None, Motion.fade(CHECK_MILLIS), label = "chipGap")
    Row(
        modifier = modifier
            .height(ChipHeight)
            .toggleable(
                value = selected,
                interactionSource = null,
                indication = null,
                role = Role.Checkbox,
                onValueChange = { haptics.select(); onSelectedChange(it) },
            )
            .pressGlow(glow)
            .material(AppCorners.Pills.Standard, background, shown, glow = glow)
            .padding(horizontal = Spacing.MDPlus),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(checkWidth)
                .clipToBounds(),
        ) {
            Icon(
                Icons.Tick,
                contentDescription = null,
                size = Sizes.Icon.SM,
                tint = content,
                modifier = Modifier.wrapContentWidth(unbounded = true),
            )
        }
        Box(Modifier.width(checkGap))
        if (icon != null && iconPosition == IconPosition.Start) {
            Icon(icon, contentDescription = null, size = Sizes.Icon.SM, tint = content)
            Box(Modifier.width(ChipIconGap))
        }
        Text(
            label,
            color = content,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = TextWeight.Medium,
            maxLines = 1,
        )
        if (icon != null && iconPosition == IconPosition.End) {
            Box(Modifier.width(ChipIconGap))
            Icon(icon, contentDescription = null, size = Sizes.Icon.SM, tint = content)
        }
    }
}

/**
 * A set of chips. With [wrap] they flow onto new lines; without it they stay on one line that scrolls sideways.
 * Neighbours glide aside as a chip grows, even across lines.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipGroup(
    labels: List<String>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
    material: Material = Material.None,
    wrap: Boolean = true,
) {
    if (!wrap) {
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.SM),
        ) {
            labels.forEachIndexed { index, label ->
                Chip(
                    label = label,
                    selected = index in selected,
                    onSelectedChange = { onToggle(index) },
                    modifier = Modifier.animatePlacement(),
                    material = material,
                )
            }
        }
        return
    }
    FlowRow(
        modifier = modifier.animateContentSize(Motion.Smooth.spec()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.SM),
        verticalArrangement = Arrangement.spacedBy(Spacing.SM),
    ) {
        labels.forEachIndexed { index, label ->
            Chip(
                label = label,
                selected = index in selected,
                onSelectedChange = { onToggle(index) },
                modifier = Modifier.animatePlacement(),
                material = material,
            )
        }
    }
}

/**
 * A filter pill that opens a second choice inside itself.
 *
 * Selecting it fills [label] white and slides [trailingLabel] out of the same pill. Choosing that as well fills it
 * white too, as a capsule nested inside the pill with a tick, and a sliver of the pill always shows between the two, so
 * they read as two choices of one filter rather than one button.
 */
@Composable
fun SplitChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingLabel: String? = null,
    trailingSelected: Boolean = false,
    onTrailingClick: () -> Unit = {},
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val segment by animateColorAsState(
        if (selected) colors.primary else Color.Transparent,
        Motion.fade(CHIP_MILLIS),
        label = "splitSegment",
    )
    val labelColor by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSecondaryContainer,
        Motion.fade(CHIP_MILLIS),
        label = "splitText",
    )
    Row(
        modifier
            .height(ChipHeight)
            .material(
                AppCorners.Pills.Standard,
                if (shown.isNone) colors.secondaryContainer else shown.fill(colors.surfaceVariant),
                shown,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.fillMaxHeight().background(segment, AppCorners.Pills.Standard).pressable(onClick).padding(horizontal = Spacing.MDPlus),
            contentAlignment = Alignment.Center,
        ) {
            ChipText(label, labelColor)
        }
        if (trailingLabel != null) {
            AnimatedVisibility(
                visible = selected,
                enter = expandHorizontally(Motion.Expand.spec()) + fadeIn(Motion.fade(Duration.Medium)),
                exit = shrinkHorizontally(Motion.Expand.spec()) + fadeOut(Motion.fade(Duration.Short)),
            ) {
                TrailingSegment(trailingLabel, trailingSelected, onTrailingClick)
            }
        }
    }
}

/** The second choice: plain text in the pill until chosen, then a white capsule of its own with a tick. */
@Composable
private fun TrailingSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        if (selected) colors.primary else Color.Transparent,
        Motion.fade(CHIP_MILLIS),
        label = "trailingFill",
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSecondaryContainer,
        Motion.fade(CHIP_MILLIS),
        label = "trailingText",
    )
    val checkWidth by animateDpAsState(
        if (selected) Sizes.Icon.XS else Spacing.None,
        Motion.fade(CHECK_MILLIS),
        label = "trailingCheck",
    )
    val checkGap by animateDpAsState(if (selected) Spacing.XS else Spacing.None, Motion.fade(CHECK_MILLIS), label = "trailingGap")
    // Full height like every other chip; a sliver of the pill shows only between it and the first choice.
    Box(Modifier.fillMaxHeight().padding(start = TrailingGap).pressable(onClick), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .fillMaxHeight()
                .background(fill, AppCorners.Pills.Standard)
                .padding(horizontal = Spacing.SMPlus),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(checkWidth).clipToBounds()) {
                Icon(
                    Icons.Tick,
                    contentDescription = null,
                    size = Sizes.Icon.XS,
                    tint = content,
                    modifier = Modifier.wrapContentWidth(unbounded = true),
                )
            }
            Box(Modifier.width(checkGap))
            ChipText(label, content)
        }
    }
}

@Composable
private fun ChipText(value: String, color: Color) {
    Text(
        value,
        color = color,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = TextWeight.Medium,
        maxLines = 1,
    )
}

private val TrailingGap = Spacing.XXS


/** Glides the element to its new position whenever layout moves it. */
private fun Modifier.animatePlacement(): Modifier = composed {
    val coroutineScope = rememberCoroutineScope()
    var target by remember { mutableStateOf<IntOffset?>(null) }
    var animatable by remember { mutableStateOf<Animatable<IntOffset, AnimationVector2D>?>(null) }
    onPlaced { target = it.positionInParent().round() }
        .offset {
            val destination = target ?: return@offset IntOffset.Zero
            val current = animatable ?: Animatable(destination, IntOffset.VectorConverter).also { animatable = it }
            if (current.targetValue != destination) {
                coroutineScope.launch { current.animateTo(destination, Motion.ShapeMorph.spec()) }
            }
            current.value - destination
        }
}
