package com.example.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.icon.IconSwap
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.pressGlow
import com.example.designsystem.material.rememberPressGlow
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.InkOver
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Palette
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing

/**
 * A round button holding an [IconAsset]. Bare by default; give it a [material] for a circle of glass behind the icon,
 * as for buttons floating over images.
 */
@Composable
fun IconButton(
    icon: IconAsset,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    size: Dp = Sizes.Control.Default,
    iconSize: Dp = Sizes.Icon.XL,
    bold: Boolean = false,
    material: Material = Material.None,
) {
    IconButton(contentDescription, onClick, modifier, enabled, size, material) {
        Icon(icon, contentDescription = null, filled = filled, size = iconSize, bold = bold)
    }
}

/** A round button with custom content, such as [com.example.designsystem.icon.PlayPauseMorph]. See [IconButton]. */
@Composable
fun IconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = Sizes.Control.Default,
    material: Material = Material.None,
    content: @Composable () -> Unit,
) {
    val shown = material.over()
    val glow = rememberPressGlow(shown)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .pressable(onClick = onClick, enabled = enabled, pressedScale = 0.9f)
            .pressGlow(glow)
            .then(
                if (shown.isNone) {
                    Modifier
                } else {
                    val fill = shown.fill(MaterialTheme.colorScheme.surfaceVariant)
                    Modifier.material(AppCorners.Circle, fill, shown, glow = glow)
                },
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
    }
}

private const val INACTIVE_TOGGLE_ALPHA = Opacity.Muted
private val ToggleDotSize = Sizes.Indicator.TinyDot
private val ToggleDotGap = Spacing.XXS

/**
 * A button for a setting with states, such as shuffle or repeat. Each state shows its own [icon], morphing between
 * them. When [active] the icon brightens and a dot settles under it. When not, it dims, so off never looks broken.
 */
@Composable
fun ToggleIconButton(
    icon: IconAsset,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.Control.Default,
    iconSize: Dp = Sizes.Icon.XL,
) {
    val colors = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        if (active) colors.onSurface else colors.onSurface.copy(alpha = INACTIVE_TOGGLE_ALPHA),
        Motion.fade(Duration.Standard),
        label = "toggleTint",
    )
    val dot by animateFloatAsState(
        if (active) 1f else 0f,
        if (active) Motion.MorphIn.spec() else Motion.morphOut(),
        label = "toggleDot",
    )
    IconButton(contentDescription, onClick, modifier.semantics { selected = active }, size = size) {
        Box(contentAlignment = Alignment.Center) {
            IconSwap(icon, contentDescription = null, size = iconSize, tint = tint)
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = ToggleDotSize + ToggleDotGap)
                    .size(ToggleDotSize)
                    .graphicsLayer {
                        alpha = dot.coerceIn(0f, 1f)
                        scaleX = dot
                        scaleY = dot
                    }
                    .background(tint, AppCorners.Circle),
            )
        }
    }
}

/**
 * A bare icon over a picture, such as Back and More over a page's image: no circle behind it. Its colour follows
 * [lightInk], light over dark parts of the picture and dark over light ones, and the theme's own where there is no
 * picture to judge. A soft halo in the opposite colour keeps it readable over busy parts of a picture.
 */
@Composable
fun OverlayIconButton(
    icon: IconAsset,
    contentDescription: String,
    onClick: () -> Unit,
    lightInk: () -> Boolean?,
    modifier: Modifier = Modifier,
    size: Dp = OverlayButtonSize,
    iconSize: Dp = OverlayIconSize,
) {
    InkOver(lightInk) {
        IconButton(contentDescription, onClick, modifier, size = size) {
            val tint = LocalContentColor.current
            val halo = if (tint.luminance() > HALO_LUMINANCE) HaloOnLight else HaloOnDark
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    size = iconSize,
                    bold = true,
                    tint = halo.copy(alpha = HALO_ALPHA),
                    modifier = Modifier.blur(HaloBlur, BlurredEdgeTreatment.Unbounded),
                )
                Icon(icon, contentDescription = null, size = iconSize, bold = true, tint = tint)
            }
        }
    }
}

private val OverlayButtonSize = Sizes.TouchTarget.Minimum
private val OverlayIconSize = Sizes.Icon.XL
private val HaloBlur = Sizes.Blur.SM
private const val HALO_ALPHA = Opacity.Half
private const val HALO_LUMINANCE = 0.5f

/** The halo is the ink's opposite: dark under a light icon, light under a dark one. */
private val HaloOnLight = Palette.Black
private val HaloOnDark = Palette.White
