package com.kghc4232.anbu.logic

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ActivityLogPolicyTest {
    @Test fun retentionCutoffsKeepTheirExactBoundaryAndUseLocalDayForSlots() {
        val clock = FakeClock("2026-11-29T00:00:00")
        val now = clock.nowMillis()
        val cutoffs = ActivityLogPolicy.cutoffs(now, TEST_ZONE)
        assertEquals(now - 28 * 86_400_000L, cutoffs.events)
        assertEquals(dayKey(now, TEST_ZONE) - 90, cutoffs.slots)
        assertEquals(now - 56 * 86_400_000L, cutoffs.gaps)
        assertEquals(now - 90 * 86_400_000L, cutoffs.alerts)
        assertTrue(shouldPurgeAlert(cutoffs.alerts - 1, cutoffs.alerts - 1, cutoffs.alerts))
        assertFalse(shouldPurgeAlert(cutoffs.alerts, cutoffs.alerts - 1, cutoffs.alerts))
        assertFalse(shouldPurgeAlert(cutoffs.alerts - 1, cutoffs.alerts, cutoffs.alerts))
        assertFalse(shouldPurgeAlert(0, null, cutoffs.alerts))
    }

    @Test fun purgingOldAlertsDoesNotChangeDailyLimitOrCooldownDecisions() {
        val clock = FakeClock("2026-11-29T12:00:00")
        val now = clock.nowMillis()
        val cutoff = ActivityLogPolicy.cutoffs(now, TEST_ZONE).alerts
        val old = AlertRetentionEntry(1, cutoff - 60_000, cutoff - 30_000)
        for (todayCount in 0..3) for (resolvedAgoMinutes in listOf(0, 59, 60, 61)) {
            val recent = AlertRetentionEntry(2, now - 120 * 60_000, now - resolvedAgoMinutes * 60_000)
            val today = List(todayCount) { AlertRetentionEntry(10L + it, now - 60_000, null) }
            val rows = listOf(old, recent) + today
            val retained = rows.filterNot { shouldPurgeAlert(it.triggeredAt, it.resolvedAt, cutoff) }
            fun decision(entries: List<AlertRetentionEntry>) = canStartAlert(
                entries.count { dayKey(it.triggeredAt, TEST_ZONE) == dayKey(now, TEST_ZONE) },
                entries.mapNotNull { it.resolvedAt }.maxOrNull(), now)
            assertEquals(decision(rows), decision(retained))
            assertTrue(retained.containsAll(today))
        }
        assertEquals(canStartAlert(0, old.resolvedAt, now), canStartAlert(0, null, now))
        assertFalse(shouldPurgeAlert(old.triggeredAt, now, cutoff)) // Old alert answered today.
    }

    @Test fun historyGroupsByLocalDateAndOrdersNewestFirstAcrossMidnight() {
        val clock = FakeClock("2026-11-28T23:59:59")
        val before = clock.nowMillis()
        clock.time += 1_000
        val after = clock.nowMillis()
        val groups = groupActivityByDate(listOf(before, after, before - 60_000), TEST_ZONE) { it }
        assertEquals(listOf(LocalDate.parse("2026-11-29"), LocalDate.parse("2026-11-28")), groups.keys.toList())
        assertEquals(listOf(after), groups.values.first())
        assertEquals(listOf(before, before - 60_000), groups.values.last())
        assertTrue(groupActivityByDate(emptyList<Long>(), TEST_ZONE) { it }.isEmpty())
    }

    @Test fun serviceStatusRequiresLiveServiceAndRecentHeartbeat() {
        val clock = FakeClock("2026-11-29T12:00:00")
        val now = clock.nowMillis()
        assertTrue(detectionServiceRunning(true, now, now))
        assertTrue(detectionServiceRunning(true, now - 40 * 60_000, now))
        assertFalse(detectionServiceRunning(true, now - 40 * 60_000 - 1, now))
        assertFalse(detectionServiceRunning(false, now, now))
        assertFalse(detectionServiceRunning(true, 0, now))
    }
}
