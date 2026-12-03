package com.example.designsystem.theme

import android.graphics.Region
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ContinuousCornerShapeTest {
    private val density = Density(1f)

    private fun outline(shape: ContinuousCornerShape, size: Size) =
        shape.createOutline(size, LayoutDirection.Ltr, density)

    @Test
    fun `no radius is a plain rectangle`() {
        assertTrue(outline(ContinuousCornerShape(0.dp), Size(100f, 50f)) is Outline.Rectangle)
    }

    @Test
    fun `a rounded shape fills its box exactly`() {
        listOf(ContinuousCornerShape(20.dp), ContinuousCornerShape(percent = 50), ContinuousCornerShape(200.dp)).forEach {
            val bounds = (outline(it, Size(120f, 48f)) as Outline.Generic).path.getBounds()
            assertEquals(0f, bounds.left, 0.01f)
            assertEquals(0f, bounds.top, 0.01f)
            assertEquals(120f, bounds.right, 0.01f)
            assertEquals(48f, bounds.bottom, 0.01f)
        }
    }

    @Test
    fun `smoothing eases the corner in from further along the edges`() {
        // Same radius, same circle across the corner's diagonal, but the smooth corner leaves the edges earlier, so it
        // trims a little more of the box than a circular corner does.
        val circular = region(ContinuousCornerShape(30.dp, smoothing = 0f))
        val smooth = region(ContinuousCornerShape(30.dp))
        assertTrue(area(smooth) < area(circular))
        // On the edge, between where the smooth corner starts and where a circular one would, only the circular shape
        // is still at full height.
        assertTrue(circular.contains(35, 0))
        assertFalse(smooth.contains(35, 0))
        assertTrue(smooth.contains(50, 50))
    }

    private fun area(region: Region): Int = (0 until 100).sumOf { x -> (0 until 100).count { y -> region.contains(x, y) } }

    private fun region(shape: ContinuousCornerShape): Region {
        val path = (outline(shape, Size(100f, 100f)) as Outline.Generic).path
        return Region().apply { setPath(path.asAndroidPath(), Region(0, 0, 100, 100)) }
    }

    @Test
    fun `shapes with the same corners are equal`() {
        assertEquals(ContinuousCornerShape(12.dp), ContinuousCornerShape(12.dp))
        assertTrue(ContinuousCornerShape(12.dp) != ContinuousCornerShape(12.dp, smoothing = 0f))
    }
}
