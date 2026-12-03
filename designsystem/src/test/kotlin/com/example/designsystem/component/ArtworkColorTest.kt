package com.example.designsystem.component

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkColorTest {
    private fun lightness(color: Color) =
        (maxOf(color.red, color.green, color.blue) + minOf(color.red, color.green, color.blue)) / 2f

    @Test
    fun `a bright image is deepened enough for white text`() {
        assertTrue(lightness(surfaceTint(Color.White)) <= 0.37f)
        assertTrue(lightness(surfaceTint(Color.Yellow)) <= 0.37f)
    }

    @Test
    fun `a black image is lifted off the background`() {
        assertTrue(lightness(surfaceTint(Color.Black)) >= 0.19f)
    }

    @Test
    fun `the hue survives, so red stays red`() {
        val tint = surfaceTint(Color(0xFFE0103A))
        assertTrue(tint.red > tint.green * 3f)
        assertTrue(tint.red > tint.blue * 2f)
    }

    @Test
    fun `a gray image stays gray`() {
        val tint = surfaceTint(Color(0xFF808080))
        assertEquals(tint.red, tint.green, 0.01f)
        assertEquals(tint.green, tint.blue, 0.01f)
    }
}
