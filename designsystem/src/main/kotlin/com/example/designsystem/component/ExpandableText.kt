package com.example.designsystem.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/**
 * Long text clamped to [collapsedLines] with a soft fade over the last line. A Read more link opens it on a spring
 * and Show less closes it. When the text fits, nothing is clamped and no link shows.
 */
@Composable
fun ExpandableText(
    text: String,
    modifier: Modifier = Modifier,
    collapsedLines: Int = 3,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    moreLabel: String = "Read more",
    lessLabel: String = "Show less",
) {
    var expanded by rememberSaveable(text) { mutableStateOf(false) }
    var overflows by remember(text, collapsedLines) { mutableStateOf(false) }
    val fade by animateFloatAsState(if (overflows && !expanded) 1f else 0f, Motion.fade(), label = "expandFade")
    Column(modifier) {
        Box(Modifier.fillMaxWidth().animateContentSize(Motion.Expand.spec())) {
            Text(
                text = text,
                style = style,
                color = color,
                maxLines = if (expanded) Int.MAX_VALUE else collapsedLines,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        if (fade > 0f) {
                            // The last line fades out toward its end, so the cut reads as "more below".
                            val line = size.height / collapsedLines
                            drawRect(
                                Brush.verticalGradient(
                                    0f to Color.Black,
                                    1f to Color.Black.copy(alpha = 1f - FADE_DEPTH * fade),
                                    startY = size.height - line,
                                    endY = size.height,
                                ),
                                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - line),
                                size = androidx.compose.ui.geometry.Size(size.width, line),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    },
            )
        }
        if (overflows || expanded) {
            Spacer(Modifier.height(Spacing.XS))
            AnimatedLabel(
                text = if (expanded) lessLabel else moreLabel,
                style = style.copy(color = MaterialTheme.colorScheme.onSurface, fontWeight = TextWeight.Semibold),
                alignment = Alignment.CenterStart,
                modifier = Modifier
                    .pressable(onClick = { expanded = !expanded }, role = Role.Button)
                    .padding(vertical = Spacing.XS),
            )
        }
    }
}

private const val FADE_DEPTH = 0.85f
