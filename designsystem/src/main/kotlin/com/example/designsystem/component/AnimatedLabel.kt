package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

private val ChangeBlur = Sizes.Blur.XS
private const val FADE_OUT_MILLIS = Duration.Instant

/** Text whose changes rise in out of a short blur while its size springs to fit. */
@Composable
fun AnimatedLabel(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    animateSize: Boolean = true,
    alignment: Alignment = Alignment.Center,
) {
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        contentAlignment = alignment,
        transitionSpec = {
            val change =
                (fadeIn(tween(Duration.Short)) + slideInVertically(Motion.Soft.spec()) { it / 3 }) togetherWith
                    (fadeOut(tween(FADE_OUT_MILLIS)) + slideOutVertically(Motion.Soft.spec()) { -it / 3 })
            change.using(
                if (animateSize) {
                    SizeTransform(clip = false) { _, _ -> Motion.Soft.spec() }
                } else {
                    null
                },
            )
        },
        label = "animatedLabel",
    ) { value ->
        val blur by transition.animateDp(label = "labelBlur") { state ->
            if (state == EnterExitState.Visible) Spacing.None else ChangeBlur
        }
        Text(
            text = value,
            style = style,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.blur(blur, BlurredEdgeTreatment.Unbounded),
        )
    }
}
