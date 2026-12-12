package com.slate.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class MindfulCooldownsTest {
    @Test
    fun positiveTimeRoundsUpToTheNextMinute() {
        assertEquals(5, cooldownMinutesRemaining(deadlineElapsed = 300_000, nowElapsed = 0))
        assertEquals(5, cooldownMinutesRemaining(deadlineElapsed = 300_000, nowElapsed = 59_999))
        assertEquals(4, cooldownMinutesRemaining(deadlineElapsed = 300_000, nowElapsed = 60_000))
        assertEquals(1, cooldownMinutesRemaining(deadlineElapsed = 300_000, nowElapsed = 299_999))
    }

    @Test
    fun reachingOrPassingTheDeadlineUnblocksImmediately() {
        assertEquals(0, cooldownMinutesRemaining(deadlineElapsed = 35, nowElapsed = 35))
        assertEquals(0, cooldownMinutesRemaining(deadlineElapsed = 35, nowElapsed = 38))
    }
}
