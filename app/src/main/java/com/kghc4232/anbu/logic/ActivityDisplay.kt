package com.kghc4232.anbu.logic

fun minutesAgo(at: Long, now: Long): Long = ((now - at) / 60_000L).coerceAtLeast(0)

/** The live total includes its persisted baseline, so a flush must never add it twice. */
fun displayedMovementUnits(saved: Int, today: Int, liveDay: Int, liveUnits: Int, running: Boolean): Int =
    if (running && liveDay == today) maxOf(saved, liveUnits) else saved
