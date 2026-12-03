package com.example.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Every raw colour value in the design system. [ColorTokens] gives them roles; components never use these directly
 * except where a colour must not change with the theme.
 *
 * The neutrals are pure grays named by lightness: `Gray0` is black, `Gray100` white, `Gray45` 45% light.
 */
object Palette {
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF000000)
    val Transparent = Color.Transparent

    val Gray0 = gray(0f)
    val Gray4 = gray(0.04f)
    val Gray6 = gray(0.06f)
    val Gray8 = gray(0.08f)
    val Gray9 = gray(0.09f)
    val Gray10 = gray(0.10f)
    val Gray12 = gray(0.12f)
    val Gray15 = gray(0.15f)
    val Gray16 = gray(0.16f)
    val Gray17 = gray(0.17f)
    val Gray22 = gray(0.22f)
    val Gray31 = gray(0.31f)
    val Gray34 = gray(0.34f)
    val Gray42 = gray(0.42f)
    val Gray45 = gray(0.45f)
    val Gray52 = gray(0.52f)
    val Gray56 = gray(0.56f)
    val Gray64 = gray(0.64f)
    val Gray66 = gray(0.66f)
    val Gray74 = gray(0.74f)
    val Gray78 = gray(0.78f)
    val Gray87 = gray(0.87f)
    val Gray90 = gray(0.90f)
    val Gray92 = gray(0.92f)
    val Gray93 = gray(0.93f)
    val Gray95 = gray(0.95f)
    val Gray96 = gray(0.96f)
    val Gray98 = gray(0.98f)
    val Gray100 = gray(1f)

    /** Status colours, a deeper shade for light backgrounds and a brighter one for dark. */
    val GreenDeep = Color.hsl(142f, 0.72f, 0.33f)
    val GreenBright = Color.hsl(142f, 0.69f, 0.58f)
    val AmberDeep = Color.hsl(32f, 0.95f, 0.44f)
    val AmberBright = Color.hsl(43f, 0.96f, 0.56f)
    val RedDeep = Color.hsl(0f, 0.72f, 0.51f)
    val RedBright = Color.hsl(0f, 0.91f, 0.71f)

    private fun gray(lightness: Float) = Color.hsl(0f, 0f, lightness)
}

/**
 * How opaque a colour is drawn, from barely there to nearly solid. Components take every alpha from here, so a
 * whole family of tints (pressed fills, disabled content, scrims) changes in one place.
 */
object Opacity {
    const val Faint = 0.06f
    const val Subtle = 0.08f
    const val Soft = 0.12f
    const val Light = 0.16f
    const val Quiet = 0.3f
    const val Scrim = 0.4f
    const val Disabled = 0.45f
    const val Half = 0.5f
    const val Muted = 0.55f
    const val Medium = 0.6f
    const val Secondary = 0.74f
    const val Strong = 0.86f
    const val Near = 0.95f
}

/**
 * Every colour role, for one theme. [Light] and [Dark] are the defaults; pass your own to `AppTheme` (usually a
 * `copy` of a default with a few roles changed) to re-colour every component.
 *
 * The roles named as in Material 3 fill the Material colour scheme; the rest are read through `AppTheme.colors`.
 */
@Immutable
data class ColorTokens(
    /** The page itself. */
    val background: Color,
    val onBackground: Color,
    /** Cards, sheets and menus. */
    val surface: Color,
    val onSurface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    /** Quiet fills: tracks, placeholders, unselected chips. */
    val surfaceVariant: Color,
    /** Secondary text and icons. */
    val onSurfaceVariant: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val outline: Color,
    val outlineVariant: Color,
    /** Filled buttons, selected states and anything that leads. */
    val primary: Color,
    val onPrimary: Color,
    /** A pressed or hovered fill. */
    val accent: Color,
    /** Focus rings. */
    val ring: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    /** What shows behind cards, where a page sets them on a tinted ground. */
    val backdrop: Color,
    /** Chart series, strongest first. */
    val series: List<Color>,
    /** Dims what is behind a sheet or dialog, or darkens an image under text. Drawn at [Opacity] alphas. */
    val scrim: Color,
    /** Shadows. */
    val shadow: Color,
    /** Text and lines drawn over images and video, whatever the theme. */
    val onMedia: Color,
) {
    companion object {
        val Light = ColorTokens(
            background = Palette.Gray100,
            onBackground = Palette.Gray9,
            surface = Palette.Gray100,
            onSurface = Palette.Gray9,
            surfaceContainer = Palette.Gray98,
            surfaceContainerHigh = Palette.Gray100,
            surfaceVariant = Palette.Gray95,
            onSurfaceVariant = Palette.Gray45,
            secondaryContainer = Palette.Gray96,
            onSecondaryContainer = Palette.Gray9,
            outline = Palette.Gray90,
            outlineVariant = Palette.Gray90,
            primary = Palette.Gray9,
            onPrimary = Palette.Gray100,
            accent = Palette.Gray93,
            ring = Palette.Gray9,
            success = Palette.GreenDeep,
            warning = Palette.AmberDeep,
            danger = Palette.RedDeep,
            backdrop = Palette.Gray92,
            series = listOf(
                Palette.Gray9,
                Palette.Gray34,
                Palette.Gray52,
                Palette.Gray66,
                Palette.Gray78,
                Palette.Gray87,
            ),
            scrim = Palette.Black,
            shadow = Palette.Black,
            onMedia = Palette.White,
        )

        val Dark = ColorTokens(
            background = Palette.Gray4,
            onBackground = Palette.Gray98,
            surface = Palette.Gray4,
            onSurface = Palette.Gray98,
            surfaceContainer = Palette.Gray8,
            surfaceContainerHigh = Palette.Gray10,
            surfaceVariant = Palette.Gray15,
            onSurfaceVariant = Palette.Gray64,
            secondaryContainer = Palette.Gray12,
            onSecondaryContainer = Palette.Gray98,
            outline = Palette.Gray16,
            outlineVariant = Palette.Gray16,
            primary = Palette.Gray98,
            onPrimary = Palette.Gray6,
            accent = Palette.Gray17,
            ring = Palette.Gray98,
            success = Palette.GreenBright,
            warning = Palette.AmberBright,
            danger = Palette.RedBright,
            backdrop = Palette.Gray0,
            series = listOf(
                Palette.Gray98,
                Palette.Gray74,
                Palette.Gray56,
                Palette.Gray42,
                Palette.Gray31,
                Palette.Gray22,
            ),
            scrim = Palette.Black,
            shadow = Palette.Black,
            onMedia = Palette.White,
        )
    }
}

/** The Material colour scheme these tokens fill, so Material components follow them too. */
fun ColorTokens.toColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        primary = primary,
        onPrimary = onPrimary,
        error = danger,
        scrim = scrim,
    )
}

/** Every role [fraction] of the way from this to [to], for the blend between light and dark. */
internal fun ColorTokens.blend(to: ColorTokens, fraction: Float) = ColorTokens(
    background = lerp(background, to.background, fraction),
    onBackground = lerp(onBackground, to.onBackground, fraction),
    surface = lerp(surface, to.surface, fraction),
    onSurface = lerp(onSurface, to.onSurface, fraction),
    surfaceContainer = lerp(surfaceContainer, to.surfaceContainer, fraction),
    surfaceContainerHigh = lerp(surfaceContainerHigh, to.surfaceContainerHigh, fraction),
    surfaceVariant = lerp(surfaceVariant, to.surfaceVariant, fraction),
    onSurfaceVariant = lerp(onSurfaceVariant, to.onSurfaceVariant, fraction),
    secondaryContainer = lerp(secondaryContainer, to.secondaryContainer, fraction),
    onSecondaryContainer = lerp(onSecondaryContainer, to.onSecondaryContainer, fraction),
    outline = lerp(outline, to.outline, fraction),
    outlineVariant = lerp(outlineVariant, to.outlineVariant, fraction),
    primary = lerp(primary, to.primary, fraction),
    onPrimary = lerp(onPrimary, to.onPrimary, fraction),
    accent = lerp(accent, to.accent, fraction),
    ring = lerp(ring, to.ring, fraction),
    success = lerp(success, to.success, fraction),
    warning = lerp(warning, to.warning, fraction),
    danger = lerp(danger, to.danger, fraction),
    backdrop = lerp(backdrop, to.backdrop, fraction),
    series = series.zip(to.series) { from, target -> lerp(from, target, fraction) },
    scrim = lerp(scrim, to.scrim, fraction),
    shadow = lerp(shadow, to.shadow, fraction),
    onMedia = lerp(onMedia, to.onMedia, fraction),
)
