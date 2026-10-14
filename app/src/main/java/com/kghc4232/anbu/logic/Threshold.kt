package com.kghc4232.anbu.logic

import kotlin.math.ceil

enum class ThresholdSource { FIXED, PERSONAL_BLEND }
data class Threshold(val minutes: Int, val source: ThresholdSource)

/** Nearest-rank percentile of a non-empty list that is already sorted. */
fun percentile(sortedList: List<Int>, p: Double): Int {
    val index = (ceil(p * sortedList.size).toInt() - 1).coerceIn(0, sortedList.lastIndex)
    return sortedList[index]
}
