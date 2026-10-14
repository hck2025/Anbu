package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class ThresholdTest {
    @Test fun ut04_singleAndSmallLists() {
        assertEquals(42, percentile(listOf(42), 0.95))
        assertEquals(20, percentile(listOf(10, 20), 0.95))
    }

    @Test fun ut04_nearestRankAndEndpointClamping() {
        val samples = (1..20).toList()
        assertEquals(19, percentile(samples, 0.95))
        assertEquals(1, percentile(samples, 0.0))
        assertEquals(20, percentile(samples, 1.0))
    }
}
