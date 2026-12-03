package com.example.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkPosterTest {
    @Test
    fun hueMatchesTheMockFormula() {
        assertEquals(350f, ArtworkPoster(0).hue, 0.001f)
        assertEquals(33f, ArtworkPoster(1).hue, 0.001f)
    }

    @Test
    fun hueStaysInRangeForAnySeed() {
        listOf(-1000, -1, 0, 7, 123456).forEach { seed ->
            assertTrue(ArtworkPoster(seed).hue in 0f..360f)
        }
    }
}
