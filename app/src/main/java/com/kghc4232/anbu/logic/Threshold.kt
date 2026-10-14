package com.kghc4232.anbu.logic

import kotlin.math.ceil
import kotlin.math.roundToInt

enum class ThresholdSource { FIXED, PERSONAL_BLEND }
data class Threshold(val minutes: Int, val source: ThresholdSource)

/** Nearest-rank percentile of a non-empty list that is already sorted. */
fun percentile(sortedList: List<Int>, p: Double): Int {
    require(sortedList.isNotEmpty())
    require(p in 0.0..1.0)
    val index = (ceil(p * sortedList.size).toInt() - 1).coerceIn(0, sortedList.lastIndex)
    return sortedList[index]
}

fun computeThreshold(
    baseThresholdMin: Int,
    samples: List<Int>,
    feedbackAdjustMin: Int,
    signalLevel: SignalLevel
): Threshold {
    val floor = Params.MIN_THRESHOLD_BY_LEVEL.getValue(signalLevel)
    if (samples.size < Params.MIN_SAMPLES_TO_START) {
        return Threshold(baseThresholdMin.coerceIn(floor, Params.HARD_CAP_MIN), ThresholdSource.FIXED)
    }
    val personal = percentile(samples.sorted(), Params.PERCENTILE) * Params.MARGIN + feedbackAdjustMin
    val weight = minOf(1.0, samples.size.toDouble() / Params.FULL_TRUST_SAMPLES)
    val blended = weight * personal + (1.0 - weight) * baseThresholdMin
    return Threshold(
        blended.coerceIn(floor.toDouble(), Params.HARD_CAP_MIN.toDouble()).roundToInt(),
        ThresholdSource.PERSONAL_BLEND
    )
}
