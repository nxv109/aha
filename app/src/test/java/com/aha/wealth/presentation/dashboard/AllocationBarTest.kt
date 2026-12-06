package com.aha.wealth.presentation.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class AllocationBarTest {
    @Test
    fun segmentsShareTheWidthByTheirFractions() {
        val widths = segmentWidths(listOf(0.6f, 0.3f, 0.1f), usable = 100f, min = 4f)

        listOf(60f, 30f, 10f).forEachIndexed { i, expected -> assertEquals(expected, widths[i], 0.001f) }
    }

    @Test
    fun aTinySegmentKeepsTheMinimumAndTheOthersGiveUpTheDifference() {
        val widths = segmentWidths(listOf(0.99f, 0.01f), usable = 100f, min = 4f)

        assertEquals(4f, widths[1], 0.001f)
        assertEquals(96f, widths[0], 0.001f)
        assertEquals(100f, widths.sum(), 0.001f)
    }

    @Test
    fun severalTinySegmentsTakeTheMinimumFromTheLargeOnesInProportion() {
        val widths = segmentWidths(listOf(0.5f, 0.3f, 0.1f, 0.1f, 0f), usable = 200f, min = 30f)

        widths.drop(2).forEach { assertEquals(30f, it, 0.001f) }
        assertEquals(110f, widths.take(2).sum(), 0.001f)
        assertEquals(200f, widths.sum(), 0.001f)
        assertEquals(widths[0] / widths[1], 5f / 3f, 0.001f)
    }
}
