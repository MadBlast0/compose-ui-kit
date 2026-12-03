package com.example.designsystem.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.lerp
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import com.example.designsystem.motion.LocalReducedMotion
import com.example.designsystem.motion.rememberSystemReducedMotion

/**
 * The design system's colours, type and shapes, around [content]. Switching between light and dark blends every colour
 * over [Duration.Brief] rather than snapping, and the first frame starts on the right theme.
 *
 * Everything has a default, so `AppTheme { ... }` is enough. To restyle, pass your own values, usually a copy of a
 * default with a few changes: `lightColors = ColorTokens.Light.copy(primary = brandBlue)`, or
 * `typography = defaultTypography(fontFamily = myFont)`.
 *
 * [reducedMotion] follows the system's Remove animations setting unless it is given.
 */
@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    lightColors: ColorTokens = ColorTokens.Light,
    darkColors: ColorTokens = ColorTokens.Dark,
    typography: Typography = DefaultTypography,
    reducedMotion: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val reduced = reducedMotion ?: rememberSystemReducedMotion()
    val dark by animateFloatAsState(
        if (darkTheme) 1f else 0f,
        tween(Duration.Brief, easing = Ease.Out),
        label = "theme",
    )
    val lightScheme = remember(lightColors) { lightColors.toColorScheme(dark = false) }
    val darkScheme = remember(darkColors) { darkColors.toColorScheme(dark = true) }
    val colorScheme = when (dark) {
        0f -> lightScheme
        1f -> darkScheme
        else -> lightScheme.blend(darkScheme, dark)
    }
    val colors = when (dark) {
        0f -> lightColors
        1f -> darkColors
        else -> lightColors.blend(darkColors, dark)
    }
    CompositionLocalProvider(LocalColorTokens provides colors, LocalReducedMotion provides reduced) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground, content = content)
        }
    }
}

object AppTheme {
    /** Every colour role of the current theme, including those Material has no slot for. */
    val colors: ColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalColorTokens.current
}

private fun ColorScheme.blend(to: ColorScheme, fraction: Float) = copy(
    primary = lerp(primary, to.primary, fraction),
    onPrimary = lerp(onPrimary, to.onPrimary, fraction),
    primaryContainer = lerp(primaryContainer, to.primaryContainer, fraction),
    onPrimaryContainer = lerp(onPrimaryContainer, to.onPrimaryContainer, fraction),
    inversePrimary = lerp(inversePrimary, to.inversePrimary, fraction),
    secondary = lerp(secondary, to.secondary, fraction),
    onSecondary = lerp(onSecondary, to.onSecondary, fraction),
    secondaryContainer = lerp(secondaryContainer, to.secondaryContainer, fraction),
    onSecondaryContainer = lerp(onSecondaryContainer, to.onSecondaryContainer, fraction),
    tertiary = lerp(tertiary, to.tertiary, fraction),
    onTertiary = lerp(onTertiary, to.onTertiary, fraction),
    tertiaryContainer = lerp(tertiaryContainer, to.tertiaryContainer, fraction),
    onTertiaryContainer = lerp(onTertiaryContainer, to.onTertiaryContainer, fraction),
    background = lerp(background, to.background, fraction),
    onBackground = lerp(onBackground, to.onBackground, fraction),
    surface = lerp(surface, to.surface, fraction),
    onSurface = lerp(onSurface, to.onSurface, fraction),
    surfaceVariant = lerp(surfaceVariant, to.surfaceVariant, fraction),
    onSurfaceVariant = lerp(onSurfaceVariant, to.onSurfaceVariant, fraction),
    surfaceTint = lerp(surfaceTint, to.surfaceTint, fraction),
    inverseSurface = lerp(inverseSurface, to.inverseSurface, fraction),
    inverseOnSurface = lerp(inverseOnSurface, to.inverseOnSurface, fraction),
    error = lerp(error, to.error, fraction),
    onError = lerp(onError, to.onError, fraction),
    errorContainer = lerp(errorContainer, to.errorContainer, fraction),
    onErrorContainer = lerp(onErrorContainer, to.onErrorContainer, fraction),
    outline = lerp(outline, to.outline, fraction),
    outlineVariant = lerp(outlineVariant, to.outlineVariant, fraction),
    scrim = lerp(scrim, to.scrim, fraction),
    surfaceBright = lerp(surfaceBright, to.surfaceBright, fraction),
    surfaceDim = lerp(surfaceDim, to.surfaceDim, fraction),
    surfaceContainer = lerp(surfaceContainer, to.surfaceContainer, fraction),
    surfaceContainerHigh = lerp(surfaceContainerHigh, to.surfaceContainerHigh, fraction),
    surfaceContainerHighest = lerp(surfaceContainerHighest, to.surfaceContainerHighest, fraction),
    surfaceContainerLow = lerp(surfaceContainerLow, to.surfaceContainerLow, fraction),
    surfaceContainerLowest = lerp(surfaceContainerLowest, to.surfaceContainerLowest, fraction),
)
