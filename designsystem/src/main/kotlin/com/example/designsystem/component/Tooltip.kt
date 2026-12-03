package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.material.LocalBackdrop
import com.example.designsystem.material.LocalMaterial
import com.example.designsystem.material.LocalWindowBackdrop
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Hold
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight
import kotlinx.coroutines.delay

private const val VISIBLE_MILLIS = Hold.Brief
private val TooltipShape = AppCorners.Menus.Tooltip
private val ArrowWidth = Sizes.Indicator.ArrowWidth
private val ArrowHeight = Sizes.Indicator.ArrowHeight

/**
 * Shows [text] after a long press on [content], which is the touch equivalent of hover. In [material] the bubble is
 * glass and has no arrow, since a solid arrow would not match it; with none it is solid with an arrow.
 */
@Composable
fun Tooltip(
    text: String,
    modifier: Modifier = Modifier,
    material: Material = LocalMaterial.current,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val longPress = LocalViewConfiguration.current.longPressTimeoutMillis
    LaunchedEffect(visible) {
        if (visible) {
            delay(VISIBLE_MILLIS)
            visible = false
        }
    }
    Box(
        modifier = modifier
            .pointerInput(longPress) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val released = withTimeoutOrNull(longPress) {
                        waitForUpOrCancellation(PointerEventPass.Initial)
                    }
                    if (released == null) {
                        haptics.longPress()
                        visible = true
                    }
                }
            }
            .semantics {
                onLongClick(label = text) {
                    visible = true
                    true
                }
            },
    ) {
        content()
        TooltipPopup(text, visible, material)
    }
}

@Composable
private fun TooltipPopup(text: String, visible: Boolean, material: Material) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    if (!state.currentState && !state.targetState) return

    val backdrop = LocalWindowBackdrop.current ?: LocalBackdrop.current
    val shown = material.over(backdrop)
    val colors = MaterialTheme.colorScheme
    val gap = with(LocalDensity.current) { Spacing.XS.roundToPx() }
    var below by remember { mutableStateOf(false) }
    val position = remember(gap) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset {
                val top = anchorBounds.top - gap - popupContentSize.height
                below = top < 0
                val x = anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2
                return IntOffset(
                    x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
                    if (below) anchorBounds.bottom + gap else top,
                )
            }
        }
    }
    Popup(popupPositionProvider = position) {
        AnimatedVisibility(
            visibleState = state,
            enter = fadeIn(tween(Duration.Short)) + scaleIn(Motion.Overlay.spec(), initialScale = MotionScale.AppearSubtle),
            exit = fadeOut(tween(Duration.Short)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (below && shown.isNone) TooltipArrow(pointsUp = true)
                Box(
                    Modifier
                        .padding(horizontal = Spacing.XS)
                        .shadow(Sizes.Elevation.MD, TooltipShape)
                        .material(TooltipShape, shown.fill(colors.surfaceContainerHigh, Opacity.Quiet), shown, backdrop)
                        .padding(horizontal = Spacing.SMPlus, vertical = Spacing.XSPlus),
                ) {
                    AnimatedLabel(
                        text,
                        MaterialTheme.typography.labelMedium.copy(color = colors.onSurface, fontSize = TextSize.XS, fontWeight = TextWeight.Medium),
                    )
                }
                if (!below && shown.isNone) TooltipArrow(pointsUp = false)
            }
        }
    }
}

@Composable
private fun TooltipArrow(pointsUp: Boolean) {
    val color = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(Modifier.size(ArrowWidth, ArrowHeight)) {
        val tipY = if (pointsUp) 0f else size.height
        val baseY = size.height - tipY
        val path = Path().apply {
            moveTo(0f, baseY)
            lineTo(size.width, baseY)
            lineTo(size.width / 2f, tipY)
            close()
        }
        drawPath(path, color)
    }
}
