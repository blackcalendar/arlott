package com.example.tamagochi_kr

import org.junit.Assert.assertEquals
import org.junit.Test

class BartenderTimerTest {
    @Test
    fun timerAllowsTheLastMillisecondAndStopsAtTheDeadline() {
        val startedAt = 1_000L
        val deadline = startedAt + BartenderTimer.ROUND_MS
        assertEquals(10_000L, BartenderTimer.remainingMs(deadline, startedAt))
        assertEquals(1L, BartenderTimer.remainingMs(deadline, deadline - 1))
        assertEquals(0L, BartenderTimer.remainingMs(deadline, deadline))
        assertEquals(0L, BartenderTimer.remainingMs(deadline, deadline + 1))
    }

    @Test
    fun secondsRoundUpUntilTheTimerExpires() {
        assertEquals(10, BartenderTimer.displaySeconds(9_999L))
        assertEquals(2, BartenderTimer.displaySeconds(1_001L))
        assertEquals(1, BartenderTimer.displaySeconds(1L))
        assertEquals(0, BartenderTimer.displaySeconds(0L))
    }
}
