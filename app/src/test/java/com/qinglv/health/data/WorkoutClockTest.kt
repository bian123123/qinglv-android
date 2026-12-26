package com.qinglv.health.data

import org.junit.Assert.*
import org.junit.Test

class WorkoutClockTest {
    private val preset = HealthPresets.workouts.first()
    private val queue = listOf(
        GuidedExercise("a", "热身", "慢慢活动", WorkoutCategory.STRETCH, 30, 10),
        GuidedExercise("b", "稳定训练", "保持呼吸", WorkoutCategory.STRENGTH, 40, 15)
    )

    private fun free() = WorkoutTimerState(
        mode = WorkoutTimerMode.FREE, preset = preset, phaseAnchorMs = 1_000,
        sessionDate = "2026-12-27", createdAt = 100, bootCount = 7
    )

    private fun guided() = free().copy(mode = WorkoutTimerMode.GUIDED, exercises = queue, phaseRemainingMs = 30_000)

    @Test fun stopwatchUsesElapsedTimeEvenAfterDelayedTick() {
        val first = WorkoutClock.advance(free(), 2_500)
        val second = WorkoutClock.advance(first, 62_500)
        assertEquals(61_500L, second.activeMs)
        assertEquals(62_500L, second.phaseAnchorMs)
    }

    @Test fun monotonicClockNeverNegative() {
        assertEquals(0L, WorkoutClock.advance(free(), 900).activeMs)
    }

    @Test fun pauseDoesNotAccrueTime() {
        val snapshot = WorkoutClock.advance(free(), 2_000).copy(running = false)
        assertEquals(snapshot, WorkoutClock.advance(snapshot, 180_000))
    }

    @Test fun guidedDelayedTickTraversesWorkAndRest() {
        val state = WorkoutClock.advance(guided(), 46_000)
        assertEquals(1, state.index)
        assertFalse(state.isRest)
        assertEquals(35_000L, state.phaseRemainingMs)
        assertEquals(35_000L, state.activeMs)
    }

    @Test fun guidedCompletionExcludesRest() {
        val state = WorkoutClock.advance(guided(), 100_000)
        assertEquals(70_000L, state.activeMs)
        assertEquals(listOf(30_000L, 40_000L), state.exerciseWorkMs)
        assertTrue(state.completed)
        assertFalse(state.running)
        assertEquals(0, state.remainingSeconds)
    }

    @Test fun skipDoesNotCountUnperformedWork() {
        val skipped = WorkoutClock.skip(guided(), 2_000)
        assertTrue(skipped.isRest)
        assertEquals(1_000L, skipped.activeMs)
        assertEquals(listOf(1_000L, 0L), skipped.exerciseWorkMs)
    }

    @Test fun allExercisePlanFieldsRoundTrip() {
        val plan = WorkoutPlan(id = "p1", name = "晚间舒展", exercises = queue)
        val raw = WorkoutPlanCodec.encode(listOf(plan))
        WorkoutPlanCodec.validate(raw)
        assertEquals(listOf(plan), WorkoutPlanCodec.decode(raw))
    }

    @Test(expected = IllegalArgumentException::class)
    fun durationStringCannotBeCoerced() {
        val plan = WorkoutPlan(id = "p1", name = "晚间舒展", exercises = queue)
        WorkoutPlanCodec.validate(WorkoutPlanCodec.encode(listOf(plan)).replace("\"workSeconds\":30", "\"workSeconds\":\"30\""))
    }

    @Test(expected = IllegalArgumentException::class)
    fun trailingJunkRejected() {
        WorkoutPlanCodec.validate("[] unexpected")
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicatePlanIdsRejected() {
        val plan = WorkoutPlan(id = "p1", name = "晚间舒展", exercises = queue)
        WorkoutPlanCodec.validate(WorkoutPlanCodec.encode(listOf(plan, plan)))
    }
}
