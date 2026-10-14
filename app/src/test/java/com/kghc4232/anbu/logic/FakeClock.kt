package com.kghc4232.anbu.logic

import java.time.LocalDateTime
import java.time.ZoneId

internal val TEST_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
internal const val MINUTE_MS = 60_000L

internal class FakeClock(var time: Long) : Clock {
    constructor(localDateTime: String) : this(
        LocalDateTime.parse(localDateTime).atZone(TEST_ZONE).toInstant().toEpochMilli()
    )

    override fun nowMillis(): Long = time

    fun advanceMinutes(minutes: Int) {
        time += minutes * MINUTE_MS
    }
}
