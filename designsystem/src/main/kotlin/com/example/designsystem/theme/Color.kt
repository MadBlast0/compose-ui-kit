package com.example.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

// The values are in ColorTokens.kt: change them there, or pass your own tokens to AppTheme.

/** The current theme's colour roles. Read them through `AppTheme.colors`. */
internal val LocalColorTokens = staticCompositionLocalOf { ColorTokens.Light }

/** The default light and dark schemes, the reference the ink helpers measure contrast against. */
internal val LightColors = ColorTokens.Light.toColorScheme(dark = false)
internal val DarkColors = ColorTokens.Dark.toColorScheme(dark = true)

private const val TINT_LABEL_ALPHA = Opacity.Secondary
private const val TINT_FILL_ALPHA = Opacity.Light
private const val TINT_GRADIENT_DARKEN = 0.58f

/** How clearly light ink must read on a tint: WCAG AA for text. The gradient only darkens from there. */
private const val LIGHT_INK_CONTRAST = 4.5f
private const val TINT_SEARCH_STEPS = 12

/**
 * [tint] taken toward black, keeping its hue, just far enough that light ink reads on it at [LIGHT_INK_CONTRAST].
 * A deep tint is left as it is. A bright one, such as a gold or yellow image, becomes its deep shade, so a surface tinted with it has
 * one light ink on every image, from the top of its gradient to the bottom.
 */
fun readableTint(tint: Color): Color {
    if (inkContrast(true, tint) >= LIGHT_INK_CONTRAST) return tint
    var enough = 1f
    var short = 0f
    repeat(TINT_SEARCH_STEPS) {
        val mid = (enough + short) / 2f
        if (inkContrast(true, lerp(tint, Palette.Black, mid)) >= LIGHT_INK_CONTRAST) enough = mid else short = mid
    }
    return lerp(tint, Palette.Black, enough)
}

/**
 * Colours for content on a surface tinted from image art. The tint is first deepened by [readableTint], so the ink is
 * light on every image; it is still chosen by [lightInkReads], which then always picks light.
 */
fun artworkColorScheme(source: Color): ColorScheme {
    val tint = readableTint(source)
    val light = lightInkReads(tint)
    val ink = if (light) Palette.White else LightColors.onSurface
    return DarkColors.copy(
        background = tint,
        surface = tint,
        surfaceContainer = tint,
        surfaceContainerHigh = tint,
        surfaceVariant = ink.copy(alpha = TINT_FILL_ALPHA),
        secondaryContainer = ink.copy(alpha = TINT_FILL_ALPHA),
        onSurface = ink,
        onBackground = ink,
        onSurfaceVariant = ink.copy(alpha = TINT_LABEL_ALPHA),
        outline = ink.copy(alpha = TINT_FILL_ALPHA),
        outlineVariant = ink.copy(alpha = TINT_FILL_ALPHA),
        primary = ink,
        onPrimary = if (light) DarkColors.onPrimary else LightColors.onPrimary,
    )
}

/** How far the top corners sit below the tint, so the glow behind the image is the brightest part of the view. */
private const val TINT_TOP_DARKEN = 0.14f

/** Where the image's centre sits down a full-screen view, as a share of its height, and at most of its width. */
private const val GLOW_CENTRE_HEIGHT = 0.31f
private const val GLOW_CENTRE_WIDTH_CAP = 0.6f

/** How far the glow reaches, as a share of the view's width, and how strong it still is half way out. */
private const val GLOW_RADIUS = 0.95f
private const val GLOW_HALF_WAY = 0.45f

/**
 * A full-screen background: the tint sinking toward black on an eased curve, so the controls at the bottom sit on a
 * calm, even depth rather than a hard band. Nothing in it is lighter than the tint, so light ink reads everywhere.
 */
fun artworkGradient(tint: Color): Brush {
    fun deep(share: Float) = lerp(tint, Palette.Black, share)
    return Brush.verticalGradient(
        0f to deep(TINT_TOP_DARKEN),
        0.3f to deep(TINT_TOP_DARKEN + (TINT_GRADIENT_DARKEN - TINT_TOP_DARKEN) * 0.15f),
        0.55f to deep(TINT_TOP_DARKEN + (TINT_GRADIENT_DARKEN - TINT_TOP_DARKEN) * 0.5f),
        0.8f to deep(TINT_TOP_DARKEN + (TINT_GRADIENT_DARKEN - TINT_TOP_DARKEN) * 0.85f),
        1f to deep(TINT_GRADIENT_DARKEN),
    )
}

/**
 * A soft glow of the tint from behind the image, laid over [artworkGradient]: the colour gathers around the picture
 * and falls away toward the edges and the controls. It is the tint itself, never lighter, so ink still reads on it.
 */
fun artworkGlow(tint: Color): Brush = object : ShaderBrush() {
    override fun createShader(size: Size): Shader = RadialGradientShader(
        center = Offset(size.width / 2f, minOf(size.height * GLOW_CENTRE_HEIGHT, size.width * GLOW_CENTRE_WIDTH_CAP)),
        radius = (size.width * GLOW_RADIUS).coerceAtLeast(1f),
        colors = listOf(tint, tint.copy(alpha = GLOW_HALF_WAY), Color.Transparent),
        colorStops = listOf(0f, 0.5f, 1f),
    )
}
