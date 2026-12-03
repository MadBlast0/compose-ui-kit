package com.example.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * A palette of flat named colours for tiles and badges. Each carries a feeling, so a category can arrive in a colour that
 * suits it. Their values are below (`Tone.color` and `Tone.ink`).
 */
enum class Tone {
    Coral,
    Crimson,
    Magenta,
    Violet,
    Indigo,
    Azure,
    Teal,
    Emerald,
    Forest,
    Amber,
    Saffron,
    Rose,
    Slate,
    Plum,
    Navy,
    Olive,

    // Pale tones, which carry dark text.
    Lime,
    Mint,
    Pink,
    Salmon,
    Butter,
    Lilac,
    Aqua,
    Peach,
    Sky,
}

/** The deep tones hold white text and the pale ones dark text. */
val Tone.color: Color
    get() = when (this) {
        Tone.Coral -> Color(0xFFE2543D)
        Tone.Crimson -> Color(0xFFC21E3A)
        Tone.Magenta -> Color(0xFFC4187F)
        Tone.Violet -> Color(0xFF7A3FE0)
        Tone.Indigo -> Color(0xFF3B3FC9)
        Tone.Azure -> Color(0xFF1570C9)
        Tone.Teal -> Color(0xFF0E8A86)
        Tone.Emerald -> Color(0xFF12894F)
        Tone.Forest -> Color(0xFF2B6B3B)
        Tone.Amber -> Color(0xFFC96A06)
        Tone.Saffron -> Color(0xFFD9820F)
        Tone.Rose -> Color(0xFFD63F72)
        Tone.Slate -> Color(0xFF4A5C78)
        Tone.Plum -> Color(0xFF6E2A73)
        Tone.Navy -> Color(0xFF1B3A6B)
        Tone.Olive -> Color(0xFF6D7A1F)
        Tone.Lime -> Color(0xFFCFF56A)
        Tone.Mint -> Color(0xFF9BF0C2)
        Tone.Pink -> Color(0xFFF7A1D0)
        Tone.Salmon -> Color(0xFFFF8A75)
        Tone.Butter -> Color(0xFFFFE27A)
        Tone.Lilac -> Color(0xFFBBB0F7)
        Tone.Aqua -> Color(0xFF8EEBDD)
        Tone.Peach -> Color(0xFFFFD29A)
        Tone.Sky -> Color(0xFF9CCBFF)
    }

/** Text on a [Tone]: near-black on the pale tones, white on the deep ones. */
val Tone.ink: Color
    get() = if (color.luminance() > PALE_TONE) ToneInkDark else ToneInkLight

private val ToneInkDark = Color(0xFF121212)
private val ToneInkLight = Color(0xFFFFFFFF)
private const val PALE_TONE = 0.45f
