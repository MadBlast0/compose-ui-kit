package com.example.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight
import java.text.NumberFormat

private val CardPadding = Spacing.MDPlus
private val ChipPadding = Spacing.XSPlus

/** A number grouped the way the person's language writes it: 12,480. */
fun groupedNumber(value: Long): String = NumberFormat.getIntegerInstance().format(value)

/**
 * A number whose digits roll: on first view it rolls up from zero, and later each
 * digit turns in the direction the number moved, up for a rise and down for a fall, while the width springs to fit.
 */
@Composable
fun AnimatedCounter(
    value: Long,
    style: TextStyle,
    modifier: Modifier = Modifier,
    format: (Long) -> String = ::groupedNumber,
) {
    var shown by remember { mutableLongStateOf(0L) }
    var previous by remember { mutableLongStateOf(0L) }
    LaunchedEffect(value) {
        previous = shown
        shown = value
    }
    val rising = shown >= previous
    val text = format(shown)
    Row(modifier.clearAndSetSemantics { contentDescription = format(value) }) {
        text.forEachIndexed { index, char ->
            // Keyed from the right, so units stay units as the number grows a digit.
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        val enter = slideInVertically(Motion.Soft.spec()) { if (rising) it else -it } +
                            fadeIn(Motion.fade(Duration.Short))
                        val exit = slideOutVertically(Motion.Soft.spec()) { if (rising) -it else it } +
                            fadeOut(Motion.fade(Duration.Short))
                        (enter togetherWith exit).using(SizeTransform(clip = true) { _, _ -> Motion.Soft.spec() })
                    },
                    label = "counterDigit",
                ) { digit -> Text(digit.toString(), style = style) }
            }
        }
    }
}

/**
 * A figure with what it measures: the label, the number rolling in, a line of context
 * under it, and an optional change chip in the corner that says its direction in words ("+12%"), not by colour.
 */
@Composable
fun MetricCard(
    label: String,
    value: Long,
    context: String,
    modifier: Modifier = Modifier,
    change: String? = null,
    suffix: String = "",
) {
    val colors = MaterialTheme.colorScheme
    Card(modifier.semantics(mergeDescendants = true) {}) {
        Column(Modifier.fillMaxWidth().padding(CardPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.weight(1f),
                )
                change?.let {
                    AnimatedLabel(
                        it,
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.onSurface),
                        modifier = Modifier
                            .background(colors.surfaceVariant, AppCorners.Pills.Tag)
                            .padding(horizontal = ChipPadding, vertical = Spacing.XXS),
                    )
                }
            }
            Spacer(Modifier.height(Spacing.SM))
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedCounter(
                    value,
                    MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = TextWeight.Bold,
                        color = colors.onSurface,
                    ),
                )
                if (suffix.isNotEmpty()) {
                    Text(
                        suffix,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(start = Spacing.XXS, bottom = Spacing.XS),
                    )
                }
            }
            AnimatedLabel(
                context,
                style = MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant),
                alignment = Alignment.CenterStart,
            )
        }
    }
}
