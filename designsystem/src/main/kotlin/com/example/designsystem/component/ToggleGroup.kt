package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlin.math.roundToInt

/** One option of a [ToggleGroup]: an icon, and what it is called for screen readers. */
data class ToggleOption(val icon: IconAsset, val label: String)

/**
 * A row of icon toggles in one capsule, like a formatting bar.
 *
 * With [multiple] off, one choice at a time: a single fill glides from option to option. With it on, each option
 * toggles on its own and its fill grows in where it sits. Every change ticks.
 */
@Composable
fun ToggleGroup(
    options: List<ToggleOption>,
    selected: Set<Int>,
    onToggle: (Int) -> Unit,
    modifier: Modifier = Modifier,
    multiple: Boolean = false,
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val haptics = rememberHaptics()
    val cell = Sizes.Control.MD
    val slide = remember { Animatable((selected.firstOrNull() ?: 0).toFloat()) }
    val single = selected.firstOrNull()
    LaunchedEffect(single) { if (single != null) slide.animateTo(single.toFloat(), Motion.IndicatorSlide.spec()) }
    val singleShown by animateFloatAsState(if (single != null) 1f else 0f, Motion.Snappy.spec(), label = "toggleFill")
    Box(
        modifier
            .height(cell + GroupPadding * 2)
            .material(AppCorners.Capsule, shown.fill(colors.secondaryContainer), shown)
            .padding(GroupPadding),
    ) {
        if (!multiple) {
            Box(
                Modifier
                    .offset { IntOffset((slide.value * cell.toPx()).roundToInt(), 0) }
                    .width(cell)
                    .fillMaxHeight()
                    .graphicsLayer {
                        alpha = singleShown
                        scaleX = MotionScale.Appear + (1f - MotionScale.Appear) * singleShown
                        scaleY = scaleX
                    }
                    .background(colors.background, AppCorners.Circle),
            )
        }
        Row(Modifier.selectableGroup()) {
            options.forEachIndexed { index, option ->
                val on = index in selected
                val fill by animateFloatAsState(if (on && multiple) 1f else 0f, Motion.Snappy.spec(), label = "toggleOwnFill")
                val tint by animateColorAsState(
                    if (on) colors.onSurface else colors.onSurfaceVariant,
                    Motion.fade(Duration.Short),
                    label = "toggleTint",
                )
                Box(
                    Modifier
                        .width(cell)
                        .fillMaxHeight()
                        .semantics { contentDescription = option.label }
                        .toggleable(
                            value = on,
                            interactionSource = null,
                            indication = null,
                            role = if (multiple) Role.Checkbox else Role.RadioButton,
                        ) {
                            haptics.select()
                            onToggle(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (multiple) {
                        Box(
                            Modifier
                                .width(cell)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    alpha = fill
                                    scaleX = MotionScale.Appear + (1f - MotionScale.Appear) * fill
                                    scaleY = scaleX
                                }
                                .background(colors.background, AppCorners.Circle),
                        )
                    }
                    Icon(option.icon, contentDescription = null, size = Sizes.Icon.MD, tint = tint)
                }
            }
        }
    }
}

private val GroupPadding = 3.dp
