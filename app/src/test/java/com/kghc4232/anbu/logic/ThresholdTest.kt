package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ThresholdTest {
    @Test fun ut03_underEightSamplesUsesFixedAndIgnoresFeedback() {
        assertEquals(Threshold(360, ThresholdSource.FIXED), computeThreshold(360, emptyList(), 90, SignalLevel.FULL))
        assertEquals(Threshold(360, ThresholdSource.FIXED), computeThreshold(360, List(7) { 500 }, 90, SignalLevel.FULL))
    }

    @Test fun ut03_twentyOrMoreSamplesUsesPersonalAndAddsFeedback() {
        assertEquals(Threshold(390, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(20) { 300 }, 0, SignalLevel.FULL))
        assertEquals(Threshold(405, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(20) { 300 }, 15, SignalLevel.FULL))
        assertEquals(Threshold(390, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(21) { 300 }, 0, SignalLevel.FULL))
    }

    @Test fun ut03_eightThroughNineteenBlendFractionally() {
        assertEquals(Threshold(516, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(8) { 300 }, 0, SignalLevel.FULL))
        assertEquals(Threshold(401, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(19) { 300 }, 0, SignalLevel.FULL))
        assertEquals(Threshold(522, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(8) { 300 }, 15, SignalLevel.FULL))
    }

    @Test fun ut03_clampsFixedAndLearnedByLevelAndHardCap() {
        val floors = mapOf(SignalLevel.FULL to 180, SignalLevel.BASIC to 240, SignalLevel.MINIMAL to 360)
        floors.forEach { (level, floor) ->
            assertEquals(Threshold(floor, ThresholdSource.FIXED), computeThreshold(0, emptyList(), 90, level))
            assertEquals(Threshold(720, ThresholdSource.FIXED), computeThreshold(900, List(7) { 300 }, 0, level))
            assertEquals(Threshold(floor, ThresholdSource.PERSONAL_BLEND), computeThreshold(0, List(20) { 60 }, 0, level))
            assertEquals(Threshold(720, ThresholdSource.PERSONAL_BLEND), computeThreshold(360, List(20) { 600 }, 90, level))
        }
    }

    @Test fun ut03_sortsCopyWithoutMutatingInput() {
        val samples = ((1..19).map { it * 10 } + 700).reversed().toMutableList()
        val original = samples.toList()
        assertEquals(Threshold(247, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, samples, 0, SignalLevel.FULL))
        assertEquals(original, samples)
    }

    @Test fun ut03_exactHalfMinuteRoundsUpAfterClamping() {
        assertEquals(Threshold(202, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(20) { 155 }, 0, SignalLevel.FULL))
        assertEquals(Threshold(720, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(20) { 555 }, 0, SignalLevel.FULL))
        assertEquals(Threshold(240, ThresholdSource.PERSONAL_BLEND), computeThreshold(600, List(20) { 155 }, 0, SignalLevel.BASIC))
    }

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

    @Test fun ut04_rejectsEmptyListAndOutOfRangePercentile() {
        assertThrows(IllegalArgumentException::class.java) { percentile(emptyList(), 0.95) }
        assertThrows(IllegalArgumentException::class.java) { percentile(listOf(42), -0.01) }
        assertThrows(IllegalArgumentException::class.java) { percentile(listOf(42), 1.01) }
        assertThrows(IllegalArgumentException::class.java) { percentile(listOf(42), Double.NaN) }
    }
}
