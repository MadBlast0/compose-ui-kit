package com.example.designsystem.component

import android.graphics.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ImageFocusTest {
    @Test
    fun `a page with no image has no focus instead of failing`() {
        // Local folders and empty collections have no image. Looking one up used to crash on opening them.
        assertEquals(ImageFocus.None, cachedFocus(null))
    }

    @Test
    fun `an image not read yet has no focus`() {
        assertFalse(cachedFocus("https://example.test/never-read.jpg").found)
    }

    @Test
    fun `a group is framed together, from above the highest head`() {
        val focus = frameFaces(listOf(Rect(100, 200, 160, 260), Rect(300, 260, 360, 320)), 500, 500)
        assertNotNull(focus)
        focus!!
        assertEquals(0.46f, focus.x, 0.01f)
        assertEquals(0.496f, focus.y, 0.01f)
        // Hair room above the highest face: 200 less 45% of a 60 high face.
        assertEquals(0.346f, focus.top, 0.01f)
    }

    @Test
    fun `faces far smaller than the main one are left out`() {
        val focus = frameFaces(listOf(Rect(200, 300, 400, 500), Rect(10, 10, 30, 30)), 500, 500)!!
        assertEquals(0.6f, focus.x, 0.01f)
        assertEquals(0.76f, focus.y, 0.01f)
    }

    @Test
    fun `no faces gives nothing to frame`() {
        assertNull(frameFaces(emptyList(), 500, 500))
    }

    @Test
    fun `a figure on a plain background is found at its head, not its middle`() {
        val size = 100
        // A plain light wall, with a dark figure standing in the lower right, its foot on the bottom edge.
        val pixels = IntArray(size * size) { WALL }
        for (y in 40 until size) for (x in 60 until 80) pixels[y * size + x] = FIGURE
        val focus = subjectFocus(pixels, size, size)
        assertTrue(focus.found)
        assertEquals(0.7f, focus.x, 0.02f)
        assertEquals(0.4f, focus.top, 0.02f)
        assertEquals(0.6f, focus.y, 0.03f)
    }

    @Test
    fun `a face the detector missed is found by its skin, near the top of it`() {
        val size = 100
        // A dark blue backdrop; a face from row 50 to 70 above a neck to row 90.
        val pixels = IntArray(size * size) { BACKDROP }
        for (y in 50 until 70) for (x in 40 until 60) pixels[y * size + x] = SKIN
        for (y in 70 until 90) for (x in 45 until 55) pixels[y * size + x] = SKIN
        val focus = skinFocus(pixels, size, size)!!
        assertEquals(0.5f, focus.x, 0.02f)
        assertEquals(0.55f, focus.y, 0.03f)
        assertTrue(focus.top < 0.5f)
    }

    @Test
    fun `a skin-coloured backdrop is not taken for a face`() {
        assertNull(skinFocus(IntArray(64 * 64) { SKIN }, 64, 64))
    }

    @Test
    fun `a plain picture has no focus`() {
        assertFalse(subjectFocus(IntArray(64 * 64) { WALL }, 64, 64).found)
    }

    private companion object {
        const val WALL = 0xFFE0E0E0.toInt()
        const val FIGURE = 0xFF202020.toInt()
        const val SKIN = 0xFFE0AC8C.toInt()
        const val BACKDROP = 0xFF1A2A50.toInt()
    }
}
