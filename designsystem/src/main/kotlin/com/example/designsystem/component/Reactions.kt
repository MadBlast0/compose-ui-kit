package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.motion.rememberHaptics
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/** One reaction: its [emoji], how many gave it, and whether you did. */
data class ReactionCount(val emoji: String, val count: Int, val mine: Boolean)

/**
 * Reactions under a post. Tap one to add or take back yours: its pill fills with the theme's colour, the emoji
 * bounces, and the count rolls up or down.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Reactions(reactions: List<ReactionCount>, onToggle: (Int) -> Unit, modifier: Modifier = Modifier) {
    val haptics = rememberHaptics()
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.XSPlus), verticalArrangement = Arrangement.spacedBy(Spacing.XSPlus)) {
        reactions.forEachIndexed { index, reaction ->
            ReactionPill(reaction) {
                haptics.toggle(!reaction.mine)
                onToggle(index)
            }
        }
    }
}

@Composable
private fun ReactionPill(reaction: ReactionCount, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        if (reaction.mine) colors.primary.copy(alpha = 0.16f) else colors.secondaryContainer,
        Motion.fade(Duration.Short),
        label = "reactionFill",
    )
    val edge by animateColorAsState(
        if (reaction.mine) colors.primary.copy(alpha = 0.55f) else Color.Transparent,
        Motion.fade(Duration.Short),
        label = "reactionEdge",
    )
    val bounce = remember { Animatable(1f) }
    var taps by remember { mutableIntStateOf(0) }
    LaunchedEffect(taps) {
        if (taps == 0) return@LaunchedEffect
        bounce.snapTo(if (reaction.mine) 1.35f else 0.8f)
        bounce.animateTo(1f, Motion.LikeBurst.spec())
    }
    Row(
        Modifier
            .height(Sizes.Control.SM)
            .background(fill, AppCorners.Capsule)
            .border(Sizes.Stroke.Thin, edge, AppCorners.Capsule)
            .semantics { contentDescription = "${reaction.emoji} ${reaction.count}" }
            .toggleable(reaction.mine, interactionSource = null, indication = null, role = Role.Checkbox) {
                taps++
                onClick()
            }
            .padding(horizontal = Spacing.SMPlus),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.XS),
    ) {
        Text(
            reaction.emoji,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.graphicsLayer {
                scaleX = bounce.value
                scaleY = bounce.value
            },
        )
        AnimatedCounter(
            reaction.count.toLong(),
            MaterialTheme.typography.labelLarge.copy(
                color = if (reaction.mine) colors.primary else colors.onSurfaceVariant,
                fontWeight = TextWeight.Semibold,
                fontFeatureSettings = "tnum",
            ),
        )
    }
}
