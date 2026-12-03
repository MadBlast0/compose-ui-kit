package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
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
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.Material
import com.example.designsystem.material.lens
import com.example.designsystem.material.rememberLensLift
import com.example.designsystem.material.restAlpha
import com.example.designsystem.material.thumbColor
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * An on/off switch. Tap it, or drag the thumb across and let go. The thumb slides on a spring; on, the track is
 * [AppTheme.colors] success, so on and off read apart even in a monochrome theme. Give it a label by merging semantics
 * with its row.
 *
 * In a [material] (the user's, by default) the thumb lifts into a glass lens while held, swelling past the track and
 * bending what is under it, and stretches as it slides. With [Material.None] it stays solid and only widens a little
 * while held, as if leaning toward where it will go.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    material: Material = LocalMaterial.current,
) {
    val lensOn = !material.isNone
    val page = LocalBackdrop.current
    val lift = rememberLensLift(LensKind.Thumb)
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val slop = LocalViewConfiguration.current.touchSlop
    val latestChecked by rememberUpdatedState(checked)
    val haptics = rememberHaptics()
    val latestChange by rememberUpdatedState<(Boolean) -> Unit> { haptics.toggle(it); onCheckedChange(it) }
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val track by animateColorAsState(
        if (checked) AppTheme.colors.success else MaterialTheme.colorScheme.onSurface.copy(alpha = OFF_TRACK_ALPHA),
        Motion.fade(Duration.Short),
        label = "switchTrack",
    )
    val stretch by animateDpAsState(
        if (pressed && !lensOn) ThumbStretch else Spacing.None,
        Motion.Snappy.spec(),
        label = "switchStretch",
    )
    // 0 with the thumb at the start, 1 at the end.
    val travel = remember { Animatable(if (checked) 1f else 0f) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(checked, dragging) {
        if (!dragging) travel.animateTo(if (checked) 1f else 0f, Motion.Bouncy.spec())
    }
    val thumbWidth = ThumbSize + stretch
    val reach = TrackWidth - ThumbInset * 2 - thumbWidth
    val reachPx = with(LocalDensity.current) { reach.toPx() }.coerceAtLeast(1f)
    val thumbPx = with(LocalDensity.current) { thumbWidth.toPx() }
    val thumb = Modifier
        .offset { IntOffset((reachPx * travel.value).toInt(), 0) }
        .size(thumbWidth, ThumbSize)

    LensScope(
        enabled = lensOn,
        modifier = modifier
            .alpha(if (enabled) 1f else Opacity.Disabled)
            .size(TrackWidth, TrackHeight)
            .then(
                if (enabled) {
                    Modifier.pointerInput(rtl, reachPx, lensOn) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            val start = travel.value
                            if (lensOn) lift.lift()
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                    .firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val moved = (change.position.x - down.position.x).let { if (rtl) -it else it }
                                if (!dragging && abs(moved) > slop) dragging = true
                                if (dragging) {
                                    // Taken here, so the switch does not also count the drag as a tap.
                                    change.consume()
                                    scope.launch { travel.snapTo((start + moved / reachPx).coerceIn(0f, 1f)) }
                                }
                            }
                            if (dragging) {
                                val on = travel.value >= HALFWAY
                                if (on != latestChecked) latestChange(on)
                                dragging = false
                            }
                            if (lensOn) lift.settle()
                        }
                    }
                } else {
                    Modifier
                },
            )
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { latestChange(it) },
            ),
        lens = {
            Box(Modifier.fillMaxSize().padding(ThumbInset), contentAlignment = Alignment.CenterStart) {
                Box(
                    thumb
                        .shadow(Sizes.Elevation.XS * lift.restAlpha, AppCorners.Selection.Switch)
                        .lens(
                            lift = lift,
                            shape = AppCorners.Selection.Switch,
                            color = lift.thumbColor(Palette.White),
                            lifted = MotionScale.LensThumb,
                            beneath = page,
                            velocity = { travel.velocity * reachPx / thumbPx.coerceAtLeast(1f) },
                        ),
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize().background(track, AppCorners.Selection.Switch))
        if (!lensOn) {
            Box(Modifier.fillMaxSize().padding(ThumbInset), contentAlignment = Alignment.CenterStart) {
                Box(
                    thumb
                        .shadow(Sizes.Elevation.XS, AppCorners.Selection.Switch)
                        .background(Palette.White, AppCorners.Selection.Switch),
                )
            }
        }
    }
}

private val TrackWidth = Sizes.Control.XL + Spacing.XS
private val TrackHeight = Sizes.Control.XS + Spacing.XXS
private val ThumbInset = Spacing.XXS
private val ThumbSize = TrackHeight - Spacing.XS
private val ThumbStretch = Spacing.SM

/** Let go past this share of the way across, the switch ends up on. */
private const val HALFWAY = 0.5f

/** Off, the track is a light tint of the ink, so it shows on any surface, a card included. */
private const val OFF_TRACK_ALPHA = Opacity.Light
