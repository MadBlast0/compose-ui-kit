package com.example.designsystem.motion

import org.junit.Assert.assertEquals
import org.junit.Test

class MotionTest {
    @Test
    fun dampingRatioConvertsFromMotionUnits() {
        assertEquals(0.605f, Motion.Snappy.dampingRatio, 0.001f)
        assertEquals(0.732f, Motion.Soft.dampingRatio, 0.001f)
        assertEquals(0.462f, Motion.Bouncy.dampingRatio, 0.001f)
        assertEquals(1f, Motion.PaneSettled.dampingRatio, 0.01f)
    }

    @Test
    fun shapeMorphMatchesMotionVisualDuration() {
        assertEquals(155.4f, Motion.ShapeMorph.stiffness, 0.1f)
        assertEquals(24.93f, Motion.ShapeMorph.damping, 0.01f)
        assertEquals(1f, Motion.ShapeMorph.dampingRatio, 0.001f)
    }

    @Test
    fun lensAndGlowSpringsKeepTheirDamping() {
        assertEquals(0.625f, Motion.LensLift.dampingRatio, 0.005f)
        assertEquals(0.7f, Motion.LensSettle.dampingRatio, 0.005f)
        assertEquals(1f, Motion.IndicatorLift.dampingRatio, 0.005f)
        assertEquals(1f, Motion.IndicatorSlide.dampingRatio, 0.005f)
        assertEquals(1f, Motion.GlowIn.dampingRatio, 0.005f)
        assertEquals(1f, Motion.GlowOut.dampingRatio, 0.005f)
    }

    @Test
    fun durationScaleRunsShortestToLongest() {
        val scale = listOf(
            Duration.Flash, Duration.Instant, Duration.Short, Duration.Brief, Duration.Standard, Duration.Moderate,
            Duration.Medium, Duration.Slow, Duration.Long, Duration.Slower, Duration.Spin, Duration.Sweep,
            Duration.Shimmer, Duration.Melt, Duration.MeltLongest, Duration.StoryPage,
        )
        assertEquals(scale.sorted(), scale)
        assertEquals(scale.size, scale.toSet().size)
    }

    @Test
    fun pageArrivesAfterThePageBeforeHasGone() {
        assertEquals(Duration.Flash, Motion.pageIn<Float>().delay)
        assertEquals(Duration.Flash, Motion.pageOut<Float>().durationMillis)
    }
}
