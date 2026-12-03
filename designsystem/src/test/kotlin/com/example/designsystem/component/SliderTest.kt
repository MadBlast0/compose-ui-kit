package com.example.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SliderTest {
    @Test
    fun noOverflowMeansNoStretch() {
        assertEquals(0f, rubberBand(0f, 40f), 0.001f)
    }

    @Test
    fun stretchKeepsDirectionAndNeverPassesTheLimit() {
        assertTrue(rubberBand(100f, 40f) > 0f)
        assertTrue(rubberBand(-100f, 40f) < 0f)
        assertTrue(rubberBand(1_000_000f, 40f) < 40f)
    }

    @Test
    fun pullingFurtherStretchesLessPerPixel() {
        val first = rubberBand(20f, 40f)
        val second = rubberBand(40f, 40f) - first
        assertTrue(second < first)
    }
}
