package com.example.designsystem.motion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4MotionTest {
    @Test
    fun `a reaction bar arrives and leaves in full`() {
        val end = ReactionMotion.EnterDurationMillis * 1_000_000
        val gone = ReactionMotion.ExitRetentionMillis * 1_000_000
        ReactionMotion.Channel.entries.forEach { channel ->
            assertEquals(1f, ReactionMotion.value(channel, end, entering = true), 0f)
            assertEquals(0f, ReactionMotion.value(channel, gone, entering = false), 0f)
            assertEquals(1f, ReactionMotion.value(channel, 0, entering = false), 0.0001f)
        }
        // The pill waits 0.11 s before it starts to grow.
        assertEquals(0f, ReactionMotion.value(ReactionMotion.Channel.Pill, 100_000_000, entering = true), 0f)
    }

    @Test
    fun `the tabs morph into the sidebar by way of a middle capsule`() {
        val tabs = Rect(200f, 1800f, 880f, 1960f)
        val sidebar = Rect(0f, 0f, 400f, 2200f)
        val motion = SidebarMotion(initialExpanded = false)
        motion.updateGeometry(tabs, sidebar, density = 3f)
        assertEquals(tabs.left, motion.bounds.left, 0.5f)
        assertEquals(tabs.bottom, motion.bounds.bottom, 0.5f)
        motion.retarget(true)
        assertTrue(motion.running)
        // Far apart on both axes, it goes by way of the middle capsule.
        assertEquals(0, motion.phase)
        var seconds = 0f
        while (motion.running && seconds < 5f) {
            motion.advance(1f / 120f)
            seconds += 1f / 120f
        }
        assertFalse(motion.running)
        assertEquals(sidebar.left, motion.bounds.left, 0.5f)
        assertEquals(sidebar.bottom, motion.bounds.bottom, 0.5f)
        assertEquals(0f, motion.cornerRadius, 0.01f)
        assertEquals(1f, motion.sidebarPreviewProgress, 0f)
        assertEquals(0f, motion.tabsPreviewProgress, 0f)
    }

    @Test
    fun `the soft clamp is exact inside and levels off a third of the range outside`() {
        assertEquals(1f, loupeSoftClamp(1f, 0.75f, 1.15f), 0f)
        val far = loupeSoftClamp(100f, 0.75f, 1.15f)
        assertTrue(far > 1.15f)
        assertTrue(far <= 1.15f + (1.15f - 0.75f) / 3f)
        val low = loupeSoftClamp(-100f, 0.75f, 1.15f)
        assertTrue(low < 0.75f)
        assertTrue(low >= 0.75f - (1.15f - 0.75f) / 3f)
    }

    @Test
    fun `a steady drag leaves the lens round`() {
        val flex = loupeFlex(Offset.Zero, Offset(500f, 0f), 115f, 85f, LoupeFlexMotion())
        assertEquals(LoupeFlex(), flex)
        val speeding = loupeFlex(Offset(2500f, 0f), Offset(500f, 0f), 115f, 85f, LoupeFlexMotion())
        assertTrue(speeding.scale.x > 1f)
        assertTrue(speeding.scale.y < 1f)
    }

    @Test
    fun `the lens catches up with a still finger`() {
        var position = Offset.Zero
        var velocity = Offset.Zero
        var model = Offset.Zero
        val target = Offset(300f, 120f)
        repeat(240) {
            val frame = loupeFollowStep(position, velocity, model, target, LoupeMotion(), 1f / 120f)
            position = frame.position
            velocity = frame.velocity
            model = frame.model
        }
        assertEquals(target.x, position.x, 0.1f)
        assertEquals(target.y, position.y, 0.1f)
    }
}
