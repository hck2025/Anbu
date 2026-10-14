package com.kghc4232.anbu.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertLadderTest {
    @Test fun ut09_ladderPlansAllApprovedWaitOptions() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val now = clock.nowMillis()
        assertEquals(LadderPlan(now + 90_000, now + 180_000), planLadder(now, 3))
        assertEquals(LadderPlan(now + 150_000, now + 300_000), planLadder(now, 5))
        assertEquals(LadderPlan(now + 300_000, now + 600_000), planLadder(now, 10))
    }

    @Test fun ut09_stageZeroBeforeAtAndBetweenDeadlines() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val plan = planLadder(clock.nowMillis(), 3)
        assertEquals(emptyList<LadderAction>(), reconcile(0, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
        clock.time = plan.plannedSoundAt - 1
        assertEquals(emptyList<LadderAction>(), reconcile(0, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
        clock.time += 1
        assertEquals(listOf(LadderAction.EscalateToSound), reconcile(0, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
        clock.time = plan.plannedSmsAt - 1
        assertEquals(listOf(LadderAction.EscalateToSound), reconcile(0, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
    }

    @Test fun ut09_lateAlarmCatchesUpInOrder() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val plan = planLadder(clock.nowMillis(), 3)
        clock.time = plan.plannedSmsAt
        assertEquals(listOf(LadderAction.EscalateToSound, LadderAction.SendSms),
            reconcile(0, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
        clock.advanceMinutes(120)
        assertEquals(listOf(LadderAction.EscalateToSound, LadderAction.SendSms),
            reconcile(0, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
    }

    @Test fun ut09_stageOneAndCompletedStagesAvoidDuplicateActions() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val plan = planLadder(clock.nowMillis(), 3)
        clock.time = plan.plannedSmsAt - 1
        assertEquals(emptyList<LadderAction>(), reconcile(1, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
        clock.time += 1
        assertEquals(listOf(LadderAction.SendSms), reconcile(1, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
        for (stage in listOf(2, 3)) {
            assertEquals(emptyList<LadderAction>(), reconcile(stage, plan.plannedSoundAt, plan.plannedSmsAt, clock.nowMillis()))
        }
    }

    @Test fun ut10_dailyBudgetIncludesNullResolutionCase() {
        val clock = FakeClock("2026-10-14T08:00:00")
        assertTrue(canStartAlert(0, null, clock.nowMillis()))
        assertTrue(canStartAlert(2, null, clock.nowMillis()))
        assertFalse(canStartAlert(3, null, clock.nowMillis()))
        assertFalse(canStartAlert(4, null, clock.nowMillis()))
    }

    @Test fun ut10_cooldownBoundaryAndFutureResolution() {
        val clock = FakeClock("2026-10-14T08:00:00")
        val resolved = clock.nowMillis()
        assertFalse(canStartAlert(0, resolved, clock.nowMillis() - 1))
        clock.advanceMinutes(60)
        assertFalse(canStartAlert(0, resolved, clock.nowMillis() - 1))
        assertTrue(canStartAlert(0, resolved, clock.nowMillis()))
        assertTrue(canStartAlert(0, resolved, clock.nowMillis() + 1))
        assertFalse(canStartAlert(3, resolved, clock.nowMillis()))
    }
}
