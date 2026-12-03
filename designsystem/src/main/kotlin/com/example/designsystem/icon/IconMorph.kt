package com.example.designsystem.icon

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.theme.Sizes

private const val HIDDEN_SCALE = MotionScale.Collapsed
private const val HIDDEN_ROTATION = 60f

/**
 * Morphs between any two icons: [from] when [morphed] is false, [to] when it is true.
 * The outgoing icon shrinks and turns away while the incoming one springs in, and a quick toggle reverses mid-flight.
 */
@Composable
fun IconMorph(
    from: IconAsset,
    to: IconAsset,
    morphed: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = Sizes.Icon.XL,
    tint: Color = LocalContentColor.current,
) {
    Box(
        modifier = modifier.semantics { contentDescription?.let { this.contentDescription = it } },
        contentAlignment = Alignment.Center,
    ) {
        MorphLayer(from, shown = !morphed, hiddenRotation = -HIDDEN_ROTATION, filled, size, tint)
        MorphLayer(to, shown = morphed, hiddenRotation = HIDDEN_ROTATION, filled, size, tint)
    }
}

@Composable
private fun MorphLayer(
    icon: IconAsset,
    shown: Boolean,
    hiddenRotation: Float,
    filled: Boolean,
    size: Dp,
    tint: Color,
) {
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (shown) Motion.MorphIn.spec() else Motion.morphOut(),
        label = "iconMorph",
    )
    Icon(
        icon = icon,
        contentDescription = null,
        filled = filled,
        size = size,
        tint = tint,
        modifier = Modifier.graphicsLayer {
            alpha = progress.coerceIn(0f, 1f)
            val scale = HIDDEN_SCALE + (1f - HIDDEN_SCALE) * progress
            scaleX = scale
            scaleY = scale
            rotationZ = hiddenRotation * (1f - progress)
        },
    )
}

/**
 * Shows [icon], morphing to each new one the same way [IconMorph] does. For controls with more than two states, such
 * as repeat, where every state has its own icon.
 */
@Composable
fun IconSwap(
    icon: IconAsset,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.Icon.XL,
    tint: Color = LocalContentColor.current,
    bold: Boolean = false,
) {
    AnimatedContent(
        targetState = icon,
        modifier = modifier.semantics { contentDescription?.let { this.contentDescription = it } },
        contentAlignment = Alignment.Center,
        transitionSpec = {
            (scaleIn(Motion.MorphIn.spec(), initialScale = HIDDEN_SCALE) + fadeIn(Motion.fade(Duration.Short)))
                .togetherWith(scaleOut(Motion.morphOut(), targetScale = HIDDEN_SCALE) + fadeOut(Motion.morphOut()))
                .using(null)
        },
        label = "iconSwap",
    ) { shown ->
        val turn by transition.animateFloat(
            transitionSpec = {
                if (targetState ==
                    EnterExitState.Visible
                ) {
                    Motion.MorphIn.spec()
                } else {
                    Motion.morphOut()
                }
            },
            label = "iconSwapTurn",
        ) { state ->
            when (state) {
                EnterExitState.PreEnter -> -HIDDEN_ROTATION
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> HIDDEN_ROTATION
            }
        }
        Icon(
            icon = shown,
            contentDescription = null,
            size = size,
            tint = tint,
            bold = bold,
            modifier = Modifier.graphicsLayer { rotationZ = turn },
        )
    }
}
