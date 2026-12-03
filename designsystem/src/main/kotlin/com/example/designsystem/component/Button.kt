package com.example.designsystem.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.example.designsystem.icon.Icon
import com.example.designsystem.icon.IconAsset
import com.example.designsystem.material.Material
import com.example.designsystem.material.fill
import com.example.designsystem.material.material
import com.example.designsystem.material.over
import com.example.designsystem.material.pressGlow
import com.example.designsystem.material.rememberPressGlow
import com.example.designsystem.motion.Motion
import com.example.designsystem.theme.AppCorners
import com.example.designsystem.theme.AppTheme
import com.example.designsystem.theme.ContinuousCornerShape
import com.example.designsystem.theme.Opacity
import com.example.designsystem.theme.Radii
import com.example.designsystem.theme.Sizes
import com.example.designsystem.theme.Spacing
import com.example.designsystem.theme.TextSize
import com.example.designsystem.theme.TextWeight

enum class ButtonVariant { Primary, Secondary, Outline, Ghost, Danger }

enum class ButtonSize(
    internal val height: Dp,
    internal val horizontalPadding: Dp,
    internal val radius: Dp,
    internal val fontSize: TextUnit,
    internal val iconSize: Dp,
) {
    Small(Sizes.Control.SM, Spacing.MD, Radii.SMPlus, TextSize.SM, Sizes.Icon.SM),
    Medium(Sizes.Control.Default, Spacing.LGPlus, Radii.MDPlus, TextSize.MD, Sizes.Icon.MD),
    Large(Sizes.Control.XL, Spacing.XXL, Radii.LG, TextSize.LG, Sizes.Icon.Default),
}

internal const val DISABLED_ALPHA = Opacity.Disabled

/** How much of its own colour a tinted glass button (Primary, Danger) keeps over the glass. */
internal const val TINTED_GLASS_ALPHA = Opacity.Secondary

/**
 * A button. Solid by default. In a [material], Primary and Danger are glass tinted with their colour, and the other
 * variants are clear glass with the theme's ink; the glass rim takes the place of Outline's border.
 *
 * Buttons are capsules. An [icon] sits at [iconPosition], either end, with the label; the content stays centred
 * and together whichever end it is, and a stretched button keeps it in the middle.
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Medium,
    icon: IconAsset? = null,
    iconPosition: IconPosition = IconPosition.Start,
    enabled: Boolean = true,
    loading: Boolean = false,
    material: Material = Material.None,
) {
    val colors = MaterialTheme.colorScheme
    val shown = material.over()
    val glow = rememberPressGlow(shown)
    val solid = when (variant) {
        ButtonVariant.Primary -> colors.primary
        ButtonVariant.Secondary -> colors.secondaryContainer
        ButtonVariant.Danger -> AppTheme.colors.danger
        ButtonVariant.Outline, ButtonVariant.Ghost -> Color.Transparent
    }
    val tinted = variant == ButtonVariant.Primary || variant == ButtonVariant.Danger
    val background = when {
        shown.isNone -> solid
        tinted -> solid.copy(alpha = TINTED_GLASS_ALPHA)
        else -> shown.fill(colors.surfaceVariant)
    }
    val content = when (variant) {
        ButtonVariant.Primary -> colors.onPrimary
        ButtonVariant.Danger -> colors.background
        else -> colors.onSurface
    }
    val shape = AppCorners.Buttons.Primary
    val labelStyle = MaterialTheme.typography.labelLarge.copy(color = content, fontSize = size.fontSize, fontWeight = TextWeight.Medium)
    val mark: (@Composable () -> Unit)? = when {
        loading -> { { Spinner(color = content, size = size.iconSize) } }
        icon != null -> { { Icon(icon, contentDescription = null, size = size.iconSize, tint = content) } }
        else -> null
    }
    val atEnd = iconPosition == IconPosition.End && !loading
    ContentRow(
        firstLine = labelStyle,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(size.height)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .pressable(onClick = onClick, enabled = enabled && !loading)
            .pressGlow(glow)
            .material(shape, background, shown, glow = glow)
            .then(
                if (variant == ButtonVariant.Outline && shown.isNone) {
                    Modifier.border(Sizes.Stroke.Thin, colors.outlineVariant, shape)
                } else {
                    Modifier
                },
            )
            .animateContentSize(Motion.Soft.spec())
            .padding(PaddingValues(horizontal = size.horizontalPadding)),
        leading = if (atEnd) null else mark,
        trailing = if (atEnd) mark else null,
        spacing = Spacing.XSPlus,
        fill = false,
    ) {
        AnimatedLabel(text = text, style = labelStyle, animateSize = false)
    }
}
