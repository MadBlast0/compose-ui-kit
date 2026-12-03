package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.MotionScale
import com.example.designsystem.motion.Stagger

/**
 * A label that morphs into its next value letter by letter: letters that stay in the same place stay still, the rest
 * rise out while the new ones rise in, one a beat after another, and the width springs to fit. For short labels that
 * change state, such as Follow to Following or Save to Saved.
 */
@Composable
fun TextMorph(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    Row(modifier.clearAndSetSemantics { contentDescription = text }) {
        text.forEachIndexed { index, letter ->
            key(index) {
                AnimatedContent(
                    targetState = letter,
                    transitionSpec = {
                        val wait = (index * Stagger.Tight).toInt()
                        val enter = fadeIn(tween(Duration.Short, wait, Ease.Out)) +
                            slideInVertically(tween(Duration.Medium, wait, Ease.Out)) { it / 2 } +
                            scaleIn(tween(Duration.Medium, wait, Ease.Out), initialScale = MotionScale.Appear)
                        val exit = fadeOut(tween(Duration.Instant, wait, Ease.Out)) +
                            slideOutVertically(tween(Duration.Short, wait, Ease.Out)) { -it / 2 } +
                            scaleOut(tween(Duration.Short, wait, Ease.Out), targetScale = MotionScale.Appear)
                        (enter togetherWith exit).using(SizeTransform(clip = false) { _, _ -> Motion.Soft.spec() })
                    },
                    label = "textMorphLetter",
                ) { shown -> Text(shown.toString(), style = style) }
            }
        }
    }
}
