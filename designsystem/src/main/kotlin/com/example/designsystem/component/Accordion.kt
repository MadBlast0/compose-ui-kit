package com.example.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.Icons
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextWeight

/** A row that expands to show more. Toggling mid-flight reverses from the current height. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun Accordion(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val rotation by animateFloatAsState(if (expanded) 270f else 90f, Motion.Snappy.spec(), label = "accordionChevron")
    val noInteraction = remember { MutableInteractionSource() }
    val slide = with(LocalDensity.current) { Spacing.XSPlus.roundToPx() }
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.Control.XL)
                .clickable(noInteraction, indication = null, role = Role.Button, onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = colors.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = TextWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Icon(
                icon = Icons.Chevron,
                contentDescription = null,
                size = Sizes.Icon.MD,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(Motion.Smooth.spec()) + fadeIn(),
            exit = shrinkVertically(Motion.Smooth.spec()) + fadeOut(),
        ) {
            Box(
                Modifier
                    .animateEnterExit(enter = slideInVertically(Motion.Smooth.spec()) { -slide })
                    .padding(bottom = Spacing.MD),
            ) {
                content()
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.Stroke.Thin)
                .background(colors.outlineVariant),
        )
    }
}
