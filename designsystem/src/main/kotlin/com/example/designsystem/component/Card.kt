package com.example.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.pressGlow
import com.example.designsystem.material.rememberPressGlow
import com.example.designsystem.theme.ContinuousCornerShape
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.ProvideContainer
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.nestedRadius

/**
 * A flat surface. Presses scale when [onClick] is set. Solid by default; in a [material] it is glass with a light wash
 * of its colour, which shows only where something is recorded behind the card, such as a card floating over a page.
 *
 * Its content sits [contentPadding] in from every edge. Its corners are concentric with whatever it sits in: alone it
 * has the container radius, inside another card (or any surface that has said its radius) it takes that surface's
 * inner radius, and it tells its own content its radius less [contentPadding], so cards nest evenly at any depth.
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    material: Material = Material.None,
    contentPadding: Dp = Spacing.LG,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val glow = if (onClick != null) rememberPressGlow(shown) else null
    val radius = nestedRadius(Radii.Tier.Container)
    val depth = LocalCardDepth.current
    // Each card inside another steps a little toward the ink, so it reads against the one around it.
    val surface = lerp(colors.surfaceContainer, colors.onSurface, NEST_STEP * depth)
    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressable(onClick, pressedScale = 0.97f) else Modifier)
            .pressGlow(glow)
            .material(
                ContinuousCornerShape(radius),
                if (shown.isNone) surface else shown.fill(surface, Opacity.Quiet),
                shown,
                glow = glow,
            ),
    ) {
        ProvideContainer(radius, contentPadding) {
            CompositionLocalProvider(LocalCardDepth provides depth + 1) {
                Box(Modifier.padding(contentPadding), content = content)
            }
        }
    }
}

/** How many cards this one sits inside. */
private val LocalCardDepth = compositionLocalOf { 0 }

/** How far each level of nesting moves a card's colour toward the ink. */
private const val NEST_STEP = 0.05f
