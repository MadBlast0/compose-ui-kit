package com.example.designsystem.material

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialTest {
    private val density = Density(2f)

    @Test
    fun `no frost and no refraction is no material`() {
        assertTrue(Material.None.isNone)
        assertTrue(Material(dispersion = 1f).isNone)
        assertFalse(Material.Frosted.isNone)
        assertFalse(Material(refraction = 0.1f).isNone)
    }

    @Test
    fun `fill is solid with no material and lets the material through otherwise`() {
        val red = Color.Red
        assertEquals(red, Material.None.fill(red))
        assertEquals(0.5f, Material.Glass.fill(red, alpha = 0.5f).alpha, 0.005f) // alpha is stored in 8 bits
    }

    @Test
    fun `frost alone blurs without bending or a rim`() {
        val look = Material.Frosted.lookFor(64.dp, density)
        assertTrue(look.blur > 0f)
        assertEquals(0f, look.height)
        assertEquals(0f, look.amount)
        assertEquals(0f, look.rim)
    }

    @Test
    fun `clear glass bends its edges about as far as a measured clear glass bar`() {
        // A 64 dp bar: the lens reaches about 19 dp in and pulls about 32 dp, with almost no frost.
        val look = Material.ClearGlass.lookFor(64.dp, Density(1f))
        assertEquals(19.2f, look.height, 0.01f)
        assertEquals(32f, look.amount, 0.01f)
        assertTrue(look.blur < 1f)
    }

    @Test
    fun `frost grows faster toward the top of the slider`() {
        val quarter = Material(frost = 0.25f).frostRadius.value
        val half = Material(frost = 0.5f).frostRadius.value
        assertEquals(4f, half / quarter, 0.001f)
    }
}
