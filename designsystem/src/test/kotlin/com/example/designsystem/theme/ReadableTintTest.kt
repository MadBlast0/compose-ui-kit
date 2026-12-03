package com.example.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadableTintTest {
    @Test
    fun `a gold tint is deepened until light ink reads on it`() {
        val gold = Color(0xFFAA820E)
        val tint = readableTint(gold)
        assertTrue(inkContrast(true, tint) >= 4.5f)
        assertTrue(lightInkReads(tint))
        // Only as far as needed: it stays well short of black.
        assertTrue(inkContrast(true, tint) < 5f)
    }

    @Test
    fun `a deep tint is left as it is`() {
        val crimson = Color(0xFF8A0F2A)
        assertEquals(crimson, readableTint(crimson))
    }

    @Test
    fun `an artwork scheme always takes light ink`() {
        listOf(Color(0xFFAA820E), Color(0xFF9BC21E), Color(0xFF4FB0C0), Color(0xFF8A0F2A)).forEach { source ->
            assertEquals(Color.White, artworkColorScheme(source).onSurface)
        }
    }
}
