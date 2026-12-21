package org.polyfrost.compose.effect

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PolyGlassTest {
    @Test
    fun asymmetricCornerKeepsFullRadius() {
        val inset = 0.5f
        val rim = perimeter(100f, 40f, listOf(0f, 30f, 0f, 0f), inset, 8f, 3f)
        val topEdgeEnd = (rim.points.indices step 2).filter { rim.points[it + 1] == inset }.maxOf { rim.points[it] }
        assertEquals(100f - 30f, topEdgeEnd, 0.01f)
    }

    @Test
    fun adjacentCornersScaleToFitEdge() {
        val inset = 0.5f
        val rim = perimeter(40f, 100f, listOf(40f, 40f, 0f, 0f), inset, 8f, 3f)
        val r = 39.5f * 39f / 79f
        assertEquals(inset + r, rim.points[0], 0.01f)
    }

    @Test
    fun clipRadiusUsesFittedCorners() {
        val inset = 0.5f
        val fitted = perimeter(100f, 100f, listOf(45f, 85f, 15f, 45f), inset, 8f, 3f)
        assertEquals(14.5f * 99f / 129f + inset, fitted.shape[4], 0.01f)
        val uniform = perimeter(100f, 100f, listOf(20f, 20f, 20f, 20f), inset, 8f, 3f)
        assertEquals(20f, uniform.shape[4], 0.01f)
    }
}
