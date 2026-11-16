package com.kghc4232.anbu.logic

import kotlin.math.*

/** D-22 unvalidated assumptions. Not a medical or proven walking classifier. */
object MovementPolicy {
    const val SAMPLE_HZ = 25
    const val WINDOW_MS = 8_000L
    const val INTERVAL_MS = 60_000L
    const val MIN_WINDOW_MS = 6_000L
    const val MAX_WINDOW_MS = 10_000L
    const val MAX_SAMPLE_GAP_MS = 200L
    const val MAX_SAMPLES = 250
    const val MIN_SAMPLES = 150
    const val MIN_VARIANCE = 0.15
    const val MAX_VARIANCE = 12.0
    const val MIN_HZ = 0.8
    const val MAX_HZ = 2.5
    const val MIN_CORRELATION = 0.65
    const val MAX_PEAK_SHARE = 0.15
    const val UNITS_PER_WINDOW = 10
    const val UNITS_PER_STEP = 1
}
data class MovementSample(val at: Long, val magnitude: Double)
fun walkingLikeWindow(samples: List<MovementSample>): Boolean {
    if (samples.size < MovementPolicy.MIN_SAMPLES || samples.any { !it.magnitude.isFinite() }) return false
    val duration = (samples.last().at - samples.first().at) / 1000.0
    if (duration * 1000 < MovementPolicy.MIN_WINDOW_MS || duration * 1000 > MovementPolicy.MAX_WINDOW_MS || samples.zipWithNext().any { (a,b) -> b.at <= a.at || b.at - a.at > MovementPolicy.MAX_SAMPLE_GAP_MS }) return false
    val mean = samples.map { it.magnitude }.average()
    val values = samples.map { it.magnitude - mean }
    val energy = values.sumOf { it * it }
    val variance = energy / values.size
    if (variance !in MovementPolicy.MIN_VARIANCE..MovementPolicy.MAX_VARIANCE || energy == 0.0) return false
    if (values.maxOf { it * it } / energy > MovementPolicy.MAX_PEAK_SHARE) return false
    val crossings = values.zipWithNext().count { (a,b) -> a <= 0 && b > 0 }
    if (crossings / duration !in MovementPolicy.MIN_HZ..MovementPolicy.MAX_HZ) return false
    val rate = (samples.size - 1) / duration
    val from = ceil(rate / MovementPolicy.MAX_HZ).toInt()
    val to = floor(rate / MovementPolicy.MIN_HZ).toInt().coerceAtMost(values.size / 2)
    return (from..to).any { lag ->
        val a = values.dropLast(lag); val b = values.drop(lag)
        val denominator = sqrt(a.sumOf { it*it } * b.sumOf { it*it })
        denominator > 0 && a.zip(b).sumOf { (x,y) -> x*y } / denominator >= MovementPolicy.MIN_CORRELATION
    }
}
