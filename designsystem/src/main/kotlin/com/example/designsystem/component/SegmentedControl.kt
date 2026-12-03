package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.material.LensKind
import com.example.designsystem.material.LensScope
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.lens
import com.example.designsystem.material.lensColor
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.rememberLensLift
import com.example.designsystem.material.restAlpha
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

private val TrackShape = AppCorners.Selection.SegmentedControl
private val ThumbShape = AppCorners.Selection.SegmentedItem
private val TrackPadding = Spacing.XXS

/**
 * Equal segments with a sliding thumb. Tap a segment to choose it, or drag the thumb across and let go on one.
 *
 * The track is solid by default and glass in a [material]. In glass over a recorded page, the thumb lifts into a lens
 * while held, swelling and magnifying the words under it, and stretches as it slides.
 */
@Composable
fun SegmentedControl(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val page = LocalBackdrop.current
    val shown = material.over(page)
    val lensOn = !shown.isNone
    val lift = rememberLensLift(LensKind.Indicator)
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val slop = LocalViewConfiguration.current.touchSlop
    val haptics = rememberHaptics()
    val latestSelect by rememberUpdatedState<(Int) -> Unit> { if (it != selected) haptics.select(); onSelect(it) }
    val latestSelected by rememberUpdatedState(selected)
    // Where the thumb is, in segments: 0 over the first, 1 over the second.
    val position = remember { Animatable(selected.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(selected, dragging) {
        if (!dragging) position.animateTo(selected.toFloat(), Motion.IndicatorSlide.spec())
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(Sizes.Control.MD)) {
        val count = labels.size.coerceAtLeast(1)
        val segmentWidth = (maxWidth - TrackPadding * 2) / count
        val segmentPx = with(LocalDensity.current) { segmentWidth.toPx() }.coerceAtLeast(1f)
        val thumb = Modifier
            .offset { IntOffset((position.value * segmentPx).roundToInt(), 0) }
            .width(segmentWidth)
            .fillMaxHeight()
        LensScope(
            enabled = lensOn,
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(count, segmentPx, rtl, lensOn) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        // Measured from the first segment's start, so it reads the same in either direction.
                        fun along(x: Float) = (if (rtl) size.width - x else x) - TrackPadding.toPx()
                        val start = position.value
                        val startAlong = along(down.position.x)
                        val onThumb = floor(startAlong / segmentPx) == start.roundToInt().toFloat()
                        if (lensOn) lift.lift()
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                .firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val moved = along(change.position.x) - startAlong
                            if (!dragging && onThumb && abs(moved) > slop) dragging = true
                            if (dragging) {
                                // Taken here, so the segment under the finger does not also count it as a tap.
                                change.consume()
                                val to = (start + moved / segmentPx).coerceIn(0f, (count - 1).toFloat())
                                scope.launch { position.snapTo(to) }
                            }
                        }
                        if (dragging) {
                            val chosen = position.value.roundToInt()
                            if (chosen != latestSelected) latestSelect(chosen)
                            dragging = false
                        }
                        if (lensOn) lift.settle()
                    }
                },
            lens = {
                Box(Modifier.fillMaxSize().padding(TrackPadding)) {
                    Box(
                        thumb.lens(
                            lift = lift,
                            shape = ThumbShape,
                            color = lift.lensColor(colors.background),
                            lifted = MotionScale.LensIndicator,
                            beneath = page,
                            velocity = { position.velocity },
                        ),
                    )
                }
            },
        ) {
            // The track is part of what the lens samples, so the lens shows it bent rather than a hole.
            Box(Modifier.fillMaxSize().material(TrackShape, shown.fill(colors.surfaceVariant), shown))
            Box(Modifier.fillMaxSize().padding(TrackPadding)) {
                Box(
                    thumb
                        .graphicsLayer { alpha = if (lensOn) lift.restAlpha else 1f }
                        .shadow(Sizes.Elevation.XS, ThumbShape)
                        .background(colors.background, ThumbShape),
                )
                Row(Modifier.fillMaxSize().selectableGroup()) {
                    labels.forEachIndexed { index, label ->
                        val isSelected = index == selected
                        val color by animateColorAsState(
                            targetValue = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                            animationSpec = Motion.fade(Duration.Short),
                            label = "segmentLabel",
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = isSelected,
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = { latestSelect(index) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                color = color,
                                fontSize = TextSize.MD,
                                fontWeight = TextWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
