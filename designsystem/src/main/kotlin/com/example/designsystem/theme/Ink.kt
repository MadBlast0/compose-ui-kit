package com.example.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.designsystem.motion.Duration
import com.example.designsystem.motion.Ease
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** How strong secondary words and icons are over a picture, as a share of the main ink. */
private const val SECONDARY_INK = Opacity.Secondary

/** WCAG's flare term, added to both sides of a contrast ratio. */
private const val FLARE = 0.05f

/**
 * Whether the theme's light words read better on [background] than its dark ones: whichever pair has the higher WCAG
 * contrast ratio wins. Words laid over a picture use this rather than the theme, since the picture decides.
 */
fun lightInkReads(background: Color): Boolean {
    val behind = background.luminance() + FLARE
    val light = (DarkColors.onSurface.luminance() + FLARE) / behind
    val dark = behind / (LightColors.onSurface.luminance() + FLARE)
    return light >= dark
}

/**
 * The surface [ink] is made to be read on: the light theme's under its dark ink, the dark theme's under its light ink,
 * and in between while [InkOver] blends one into the other. A control drawn under words or icons in an ink chosen by
 * the picture, such as a round button over an image, fills with this, so icon and fill never take the same tone.
 */
fun inkSurface(ink: Color): Color {
    val dark = LightColors.onSurface.luminance()
    val light = DarkColors.onSurface.luminance()
    val t = ((ink.luminance() - dark) / (light - dark)).coerceIn(0f, 1f)
    return lerp(LightColors.surfaceVariant, DarkColors.surfaceVariant, t)
}

/** The WCAG contrast ratio of the theme's light ([light]) or dark ink on [background]. */
fun inkContrast(light: Boolean, background: Color): Float {
    val behind = background.luminance() + FLARE
    return if (light) {
        (DarkColors.onSurface.luminance() + FLARE) / behind
    } else {
        behind / (LightColors.onSurface.luminance() + FLARE)
    }
}

/**
 * Words and icons in [content] drawn in the ink that reads on what lies behind them, rather than the theme's.
 *
 * [lightInk] says which: true for the dark theme's light ink, false for the light theme's dark ink, and null for the
 * theme's own. It is read inside a derived state, so content whose ink comes from scrolling or layout recomposes only
 * when the answer itself changes. The first answer is taken at once, so nothing fades in on arrival; a later change
 * blends over [Duration.Brief], as the theme does. Only the colours for words and icons change: text, icons,
 * active indicators and filled buttons, never the surfaces.
 */
@Composable
fun InkOver(lightInk: () -> Boolean?, content: @Composable () -> Unit) {
    val current by rememberUpdatedState(lightInk)
    val wanted by remember { derivedStateOf { current() } }
    val light = remember { Animatable(if (wanted == true) 1f else 0f) }
    val dark = remember { Animatable(if (wanted == false) 1f else 0f) }
    val answered = remember { booleanArrayOf(wanted != null) }
    LaunchedEffect(wanted) {
        if (!answered[0] && wanted != null) {
            // The first answer, such as once an image has been read, is not a change, so it does not fade.
            answered[0] = true
            light.snapTo(if (wanted == true) 1f else 0f)
            dark.snapTo(if (wanted == false) 1f else 0f)
            return@LaunchedEffect
        }
        val spec = tween<Float>(Duration.Brief, easing = Ease.Out)
        coroutineScope {
            launch { light.animateTo(if (wanted == true) 1f else 0f, spec) }
            launch { dark.animateTo(if (wanted == false) 1f else 0f, spec) }
        }
    }
    val l = light.value
    val d = dark.value
    // Always the same wrapper, so the content keeps its state when the ink changes.
    val base = MaterialTheme.colorScheme
    fun ink(theme: Color, onLight: Color, onDark: Color) = lerp(lerp(theme, onLight, l), onDark, d)
    val scheme = base.copy(
        onBackground = ink(base.onBackground, DarkColors.onBackground, LightColors.onBackground),
        onSurface = ink(base.onSurface, DarkColors.onSurface, LightColors.onSurface),
        // Secondary words over a picture are the main ink, lighter, not the theme's flat grey, which sinks into a
        // mid-toned backdrop.
        onSurfaceVariant = ink(
            base.onSurfaceVariant,
            DarkColors.onSurface.copy(alpha = SECONDARY_INK),
            LightColors.onSurface.copy(alpha = SECONDARY_INK),
        ),
        primary = ink(base.primary, DarkColors.primary, LightColors.primary),
        onPrimary = ink(base.onPrimary, DarkColors.onPrimary, LightColors.onPrimary),
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content)
    }
}
