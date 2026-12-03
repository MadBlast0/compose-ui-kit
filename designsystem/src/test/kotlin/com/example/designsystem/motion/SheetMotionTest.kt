package com.example.designsystem.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetMotionTest {
    private val density = 3f

    @Test
    fun `rubber band resists more the further it is pulled and never passes its extent`() {
        val near = SheetMotion.rubberBand(20f, 300f)
        val far = SheetMotion.rubberBand(2000f, 300f)
        assertTrue(near < 20f)
        assertTrue(far < 300f)
        assertTrue(far / 2000f < near / 20f)
        assertEquals(-near, SheetMotion.rubberBand(-20f, 300f), 0.0001f)
    }

    @Test
    fun `unconstrained excess undoes the rubber band`() {
        val pulled = 180f
        val moved = SheetMotion.rubberBand(pulled, 300f)
        assertEquals(pulled, SheetMotion.unconstrainedExcess(moved, 300f), 0.01f)
    }

    @Test
    fun `a slow release is not projected`() {
        val slow = SheetMotion.MinimumProjectionSpeed * density * 0.9f
        assertEquals(500f, SheetMotion.projectedOffset(500f, slow, density), 0.0001f)
    }

    @Test
    fun `a release settles on the rest nearest where it would coast`() {
        val rests = listOf(0f, 1000f)
        assertEquals(0, SheetMotion.closestRest(300f, 0f, rests, density))
        assertEquals(1, SheetMotion.closestRest(700f, 0f, rests, density))
        // Downward at speed from a third of the way: it coasts past halfway.
        assertEquals(1, SheetMotion.closestRest(300f, 2000f * density, rests, density))
    }

    @Test
    fun `a fast flick past its nearest rest carries on to the next`() {
        val rests = listOf(0f, 400f, 1500f)
        val flick = SheetMotion.HighSpeedThreshold * density
        // Just below the middle rest, flicked down: fast, yet it would coast only to 707, still nearest the middle.
        val coasted = SheetMotion.projectedOffset(410f, flick, density)
        assertEquals(1, rests.indices.minBy { kotlin.math.abs(rests[it] - coasted) })
        assertEquals(2, SheetMotion.closestRest(410f, flick, rests, density))
    }

    @Test
    fun `settling ends exactly on its target`() {
        val spec = SheetMotion.springSpec()
        val end = spec.getDurationNanos(0f, 1000f, 0f)
        assertTrue(end > 0L)
        assertEquals(1000f, spec.getValueFromNanos(end, 0f, 1000f, 0f), 0f)
        // Almost all of the way in the first half of its time: a critically damped spring front-loads its travel.
        assertTrue(spec.getValueFromNanos(end / 2, 0f, 1000f, 0f) > 900f)
    }

    @Test
    fun `the fast-flick spring overshoots a little`() {
        val spec = SheetMotion.springSpec(highSpeed = true)
        val end = spec.getDurationNanos(0f, 1000f, 0f)
        val peak = (1..200).maxOf { spec.getValueFromNanos(end * it / 200, 0f, 1000f, 0f) }
        assertTrue(peak > 1000f)
    }

    @Test
    fun `asked to open, a sheet takes half a second`() {
        assertEquals(500_000_000L, SheetPresentationSpec.getDurationNanos(1000f, 0f, 0f))
        assertEquals(0f, SheetPresentationSpec.getValueFromNanos(500_000_000L, 1000f, 0f, 0f), 0f)
    }
}
