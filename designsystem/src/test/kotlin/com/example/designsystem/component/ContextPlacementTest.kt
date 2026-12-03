package com.example.designsystem.component

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextPlacementTest {
    private val density = 3f
    private val viewport = Rect(0f, 0f, 1080f, 2340f)
    private val item = Rect(600f, 1000f, 1040f, 1160f)

    private fun place(area: Rect, reactions: Boolean) =
        placeContextMenu(item, area, 600f, 714f, reactions = reactions, tailOnRight = true, density = density)

    @Test
    fun `everything stays on screen, the bar above the item and the menu below`() {
        val placed = place(viewport, reactions = true)
        val bar = placed.reactions
        assertNotNull(bar)
        assertTrue(placed.preview.top >= viewport.top && placed.menu.bottom <= viewport.bottom)
        assertTrue(bar!!.top >= viewport.top)
        assertTrue(bar.top < placed.preview.top)
        assertTrue(placed.menu.top > placed.preview.bottom)
        // Lined up with the item's end.
        assertTrue(kotlin.math.abs(placed.menu.right - placed.preview.right) < 1f)
    }

    @Test
    fun `the lifted item grows a little and never past 15 percent`() {
        val placed = place(viewport, reactions = false)
        assertTrue(placed.previewScale > 1f)
        assertTrue(placed.previewScale <= 1.15f)
    }

    @Test
    fun `with little room the bar is left out so the actions stay reachable`() {
        val short = Rect(0f, 0f, 1080f, 240f)
        val placed = place(short, reactions = true)
        assertNull(placed.reactions)
    }
}
