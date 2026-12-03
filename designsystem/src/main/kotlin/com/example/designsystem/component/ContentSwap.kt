package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion

/**
 * Shows [target] through [content], fading from one to the next when what is shown changes, such as a placeholder
 * giving way to what it stood for, so nothing pops in. Changes within one [kind] update in place with no fade, so a
 * list that keeps loading stays put. The one place every screen does this, so the app changes in one way.
 */
@Composable
fun <T> ContentSwap(
    target: T,
    modifier: Modifier = Modifier,
    kind: (T) -> Any? = { it },
    label: String = "contentSwap",
    content: @Composable (T) -> Unit,
) {
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        transitionSpec = {
            fadeIn(Motion.fade(Duration.Medium)) togetherWith fadeOut(Motion.fade(Duration.Short)) using
                null
        },
        contentKey = kind,
        label = label,
    ) { content(it) }
}
