package com.example.designsystem.material

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorphMotionTest {
    private val density = 2f
    private val button = Rect(Offset(600f, 100f), Size(88f, 88f))
    private val menu = Rect(Offset(300f, 210f), Size(400f, 500f))
    private val radius = 52f

    /** Runs the motion at 120 frames a second until it settles, and says how long that took. */
    private fun MorphMotion.run(): Float {
        var seconds = 0f
        while (!advanceBy(FRAME)) {
            seconds += FRAME
            check(seconds < 5f) { "never settled" }
        }
        return seconds
    }

    @Test
    fun `opening starts as a droplet inside the control`() {
        val motion = MorphMotion()
        motion.initialize(button, menu, radius, density)
        val frame = motion.frame
        assertEquals(0f, frame.contentProgress)
        assertEquals(1f, frame.sourceOpacity)
        assertTrue(frame.bounds.width < menu.width)
        assertEquals(frame.bounds.width, frame.bounds.height, 0.01f)
    }

    @Test
    fun `opening lands on the panel with its content in`() {
        val motion = MorphMotion()
        motion.initialize(button, menu, radius, density)
        motion.retarget(true)
        val seconds = motion.run()
        val frame = motion.frame
        assertEquals(menu.left, frame.bounds.left, 0.5f)
        assertEquals(menu.top, frame.bounds.top, 0.5f)
        assertEquals(menu.width, frame.bounds.width, 0.5f)
        assertEquals(menu.height, frame.bounds.height, 0.5f)
        assertEquals(radius, frame.radiusX, 0.5f)
        assertEquals(1f, frame.contentProgress, 0.01f)
        assertEquals(0f, frame.sourceOpacity, 0.01f)
        assertEquals(0f, frame.portalBlur, 0.05f)
        assertTrue(motion.isExpandedSettled)
        assertTrue("took $seconds s", seconds in 0.2f..1.5f)
    }

    @Test
    fun `closing draws back into the control exactly`() {
        val motion = MorphMotion()
        motion.initialize(button, menu, radius, density)
        motion.retarget(true)
        motion.run()
        motion.retarget(false)
        motion.run()
        val shell = motion.frame.sourceLobe!!
        assertEquals(button.left, shell.left, 0.25f)
        assertEquals(button.top, shell.top, 0.25f)
        assertEquals(button.right, shell.right, 0.25f)
        assertEquals(button.bottom, shell.bottom, 0.25f)
        assertEquals(0f, motion.frame.contentProgress, 0.02f)
        assertEquals(1f, motion.frame.sourceOpacity, 0.02f)
    }

    @Test
    fun `turning back mid-opening keeps going from where it is`() {
        val motion = MorphMotion()
        motion.initialize(button, menu, radius, density)
        motion.retarget(true)
        repeat(12) { motion.advanceBy(FRAME) }
        val before = motion.frame.bounds
        motion.retarget(false)
        // Retargeting changes where it is heading, never where it is.
        assertEquals(before, motion.frame.bounds)
    }

    @Test
    fun `a long frame adds no energy`() {
        val spring = MorphSpring()
        spring.reset(0f)
        spring.target(100f, MorphSpringSpec(0.75f, 0.35f))
        spring.advance(10f)
        assertEquals(100f, spring.value, 0.001f)
    }

    private companion object {
        const val FRAME = 1f / 120f
    }
}
