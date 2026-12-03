package com.example.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ThemeTokensTest {
    @Test
    fun `colour tokens fill the Material scheme`() {
        val brand = Color(0xFF2255EE)
        val scheme = ColorTokens.Light.copy(primary = brand).toColorScheme(dark = false)
        assertEquals(brand, scheme.primary)
        assertEquals(ColorTokens.Light.danger, scheme.error)
        assertEquals(ColorTokens.Dark.background, ColorTokens.Dark.toColorScheme(dark = true).background)
    }

    @Test
    fun `blending halfway lands between light and dark`() {
        val mid = ColorTokens.Light.blend(ColorTokens.Dark, 0f)
        assertEquals(ColorTokens.Light, mid)
        assertEquals(ColorTokens.Dark, ColorTokens.Light.blend(ColorTokens.Dark, 1f))
    }

    @Test
    fun `a custom font reaches every text style`() {
        val family = FontFamily.Serif
        val type = defaultTypography(fontFamily = family)
        listOf(
            type.displayLarge, type.displayMedium, type.displaySmall, type.headlineLarge, type.headlineMedium,
            type.headlineSmall, type.titleLarge, type.titleMedium, type.titleSmall, type.bodyLarge, type.bodyMedium,
            type.bodySmall, type.labelLarge, type.labelMedium, type.labelSmall,
        ).forEach { assertSame(family, it.fontFamily) }
    }

    @Test
    fun `the default typography uses the bundled font for body text`() {
        assertSame(AppFont, DefaultTypography.bodyMedium.fontFamily)
    }
}
