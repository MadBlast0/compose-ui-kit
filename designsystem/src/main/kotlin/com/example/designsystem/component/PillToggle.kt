package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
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
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val PillHeight = Sizes.Control.XS
private val PillInset = Spacing.XXS
private val SegmentPadding = Spacing.SMPlus
private const val TRACK_ALPHA = Opacity.Light
private const val PRESSED_SCALE = MotionScale.Press

/**
 * A small two-or-more way switch in a capsule, sized to its words, such as Photo and Video.
 *
 * The thumb moves like a drop: its leading edge springs ahead quickly and its trailing edge follows on a looser
 * spring, so it stretches toward the choice and settles back into shape there. The words swap colours as it passes,
 * the whole switch dips a little under the finger, and a choice ticks the phone's haptics.
 *
 * Its track is solid by default and glass in a [material]. In glass over a recorded page, the thumb lifts into a lens
 * while the switch is held, swelling and magnifying the words under it.
 */
@Composable
fun PillToggle(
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
    val track = if (shown.isNone) colors.onSurface.copy(alpha = TRACK_ALPHA) else shown.fill(colors.surfaceVariant)
    val haptics = LocalHapticFeedback.current
    // Each segment's left and right edge, in px, as laid out.
    val edges = remember(labels.size) {
        mutableStateListOf<Pair<Float, Float>>().apply { repeat(labels.size) { add(0f to 0f) } }
    }
    val left = remember { Animatable(0f) }
    val right = remember { Animatable(0f) }
    val placed = edges.getOrNull(selected)?.takeIf { it.second > 0f }
    LaunchedEffect(selected, placed) {
        val (toLeft, toRight) = placed ?: return@LaunchedEffect
        if (right.value == 0f) {
            left.snapTo(toLeft)
            right.snapTo(toRight)
            return@LaunchedEffect
        }
        val goingRight = toRight > right.value
        // The edge in front runs ahead; the one behind is pulled after it.
        launch { left.animateTo(toLeft, if (goingRight) Motion.Bouncy.spec() else Motion.Snappy.spec()) }
        launch { right.animateTo(toRight, if (goingRight) Motion.Snappy.spec() else Motion.Bouncy.spec()) }
    }
    val thumb = colors.onSurface
    LensScope(
        enabled = lensOn,
        modifier = modifier
            .height(PillHeight)
            .then(
                if (lensOn) {
                    Modifier.pointerInput(lift) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            lift.lift()
                            waitForUpOrCancellation(PointerEventPass.Initial)
                            lift.settle()
                        }
                    }
                } else {
                    Modifier
                },
            ),
        lens = {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(PillInset)
                    .layout { measurable, constraints ->
                        val width = (right.value - left.value).roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(left.value.roundToInt(), 0)
                        }
                    }
                    .lens(
                        lift = lift,
                        shape = AppCorners.Circle,
                        color = lift.lensColor(thumb),
                        lifted = MotionScale.LensIndicator,
                        beneath = page,
                        velocity = {
                            val width = (right.value - left.value).coerceAtLeast(1f)
                            (left.velocity + right.velocity) / 2f / width
                        },
                    ),
            )
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .material(AppCorners.Circle, track, shown)
                .padding(PillInset)
                .drawBehind {
                    if (right.value <= left.value) return@drawBehind
                    drawRoundRect(
                        color = thumb.copy(alpha = if (lensOn) lift.restAlpha else 1f),
                        topLeft = Offset(left.value, 0f),
                        size = Size(right.value - left.value, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(Spacing.None),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { index, label ->
                val chosen = index == selected
                val faded by animateColorAsState(
                    if (chosen) colors.surface else colors.onSurface,
                    Motion.fade(Duration.Short),
                    label = "pillInk",
                )
                // As the thumb under the chosen word fades for the lens, the word takes the track's ink.
                val ink = if (chosen && lensOn) lerp(faded, colors.onSurface, lift.progress) else faded
                Box(
                    Modifier
                        .onPlaced { coordinates ->
                            val x = coordinates.positionInParent().x
                            edges[index] = x to x + coordinates.size.width
                        }
                        .semantics {
                            role = Role.Tab
                            this.selected = chosen
                        }
                        .pressable(
                            onClick = {
                                if (!chosen) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            },
                            pressedScale = PRESSED_SCALE,
                        )
                        .padding(horizontal = SegmentPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = ink,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = TextWeight.Semibold),
                    )
                }
            }
        }
    }
}
