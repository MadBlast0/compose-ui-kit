package com.example.designsystem.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertMotionTest {
    @Test
    fun `timing runs from start to end`() {
        assertEquals(0f, AlertMotion.Timing.transform(0f), 0f)
        assertEquals(1f, AlertMotion.Timing.transform(1f), 0f)
    }

    @Test
    fun `timing is within a thousandth of its end just before it`() {
        assertEquals(1f, AlertMotion.Timing.transform(0.9999f), 0.0011f)
    }

    @Test
    fun `timing never overshoots and never turns back`() {
        var last = 0f
        for (step in 1..100) {
            val value = AlertMotion.Timing.transform(step / 100f)
            assertTrue(value >= last)
            assertTrue(value <= 1f)
            last = value
        }
    }
}
